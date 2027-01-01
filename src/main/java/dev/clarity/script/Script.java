package dev.clarity.script;

import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import dev.clarity.Clarity;
import dev.clarity.clickgui.ConfigStore;
import dev.clarity.clickgui.GuiData;
import need.clarity.lib.luau.LuaError;
import need.clarity.lib.luau.LuaState;
import need.clarity.lib.luau.LuaStatus;
import need.clarity.lib.luau.Sandbox;
import need.clarity.lib.luau.compiler.DebugLevel;
import need.clarity.lib.luau.compiler.LuauCompiler;
import need.clarity.lib.luau.compiler.OptimizationLevel;

public final class Script {
    static final long MEMORY = 100663296L;
    private static final long LOAD_NS = 1500000000L;
    private static final long CALL_NS = 250000000L;
    private static final int MAX_LINES = 400;
    private static final Pattern WHERE = Pattern.compile("(?:^|[\\s\\[\"@])[\\w .\\-()]*?:(\\d+):");
    private static final LuauCompiler COMPILER =
            LuauCompiler.builder()
                    .optimizationLevel(OptimizationLevel.BASELINE)
                    .debugLevel(DebugLevel.BACKTRACE)
                    .build();
    private static Script current;
    public final String id;
    public String source;
    public Header header;
    public Script.State state = Script.State.OFF;
    public String error;
    public int errorLine;
    public final boolean scratch;
    final List<ScriptModule> modules = new ArrayList<>();
    final Map<String, List<Script.Handler>> handlers = new HashMap<>();
    private final List<Script.Timer> timers = new ArrayList<>();
    private final List<Script.Task> tasks = new ArrayList<>();
    private final ArrayDeque<Script.Line> lines = new ArrayDeque<>();
    final Set<String> blockedPackets = ConcurrentHashMap.newKeySet();
    final Aim aim = new Aim();
    final List<Mode> modes = new ArrayList<>();
    final List<Picture> pictures = new ArrayList<>();
    final List<Model> models = new ArrayList<>();
    final List<Effect> effects = new ArrayList<>();
    final List<Gfx.Pane> panes = new ArrayList<>();
    long pixels;
    long vertices;
    Script.Owner acting;
    int sentNow;
    private Sandbox box;
    private LuaState lua;
    private int depth;
    private int errors;
    private double errorsFrom;
    int runs;
    private boolean closing;
    private boolean loading;
    private long startedAt;
    private long spent;
    private long spentShown;
    private long spentFrom = System.nanoTime();
    private long frames;
    private long framesShown;

    Script(String string, String string1, boolean bl) {
        this.id = string;
        this.source = string1;
        this.scratch = bl;
        this.header = Header.parse(string1, string);
    }

    static Script current() {
        Script script = current;
        if (script == null) {
            throw new LuaError("No script is running");
        } else {
            return script;
        }
    }

    public boolean running() {
        return this.state == Script.State.RUNNING && this.box != null;
    }

    public long memory() {
        return this.box == null ? 0L : this.box.used();
    }

    public boolean settled() {
        return System.nanoTime() - this.startedAt > 6000000000L;
    }

    public double msPerFrame() {
        return this.framesShown == 0L ? 0.0 : this.spentShown / 1000000.0 / this.framesShown;
    }

    public List<ScriptModule> modules() {
        return List.copyOf(this.modules);
    }

    public synchronized List<Script.Line> lines() {
        return List.copyOf(this.lines);
    }

    public synchronized void clearLines() {
        this.lines.clear();
    }

    synchronized void log(Script.Level level, String string) {
        if (string.length() > 4000) {
            String string1 = String.valueOf(string.substring(0, 4000));
            string = string1 + "…";
        }

        this.lines.addLast(new Script.Line(System.currentTimeMillis(), level, string));

        while (this.lines.size() > 400) {
            this.lines.removeFirst();
        }
    }

    void grow(int i) {
        this.vertices += i;
        if (this.vertices > 1500000L) {
            throw new LuaError("The script has too many triangles. Make a model once and draw it often, or call clear before you build it again");
        }
    }

    Picture keep(Picture picture) {
        this.pixels = this.pixels + picture.px.length;
        if (this.pixels <= 33554432L && this.pictures.size() < 500) {
            this.pictures.add(picture);
            return picture;
        } else {
            this.pixels = this.pixels - picture.px.length;
            throw new LuaError("The script has too many images. Make an image once and draw it often");
        }
    }

    boolean allowed(Perm perm) {
        return this.header.permissions().contains(perm) && ScriptManager.granted(this, perm);
    }

    void need(Perm perm) {
        if (!this.allowed(perm)) {
            String string2 = perm.id;
            String string1 = String.valueOf(perm.id);
            String string = String.valueOf(string2);
            throw new LuaError("This needs the " + string + " permission. Add this line at the top of the script: --@permission " + string1);
        }
    }

    void start() {
        this.stop();
        this.error = null;
        this.errorLine = 0;
        this.errors = 0;
        this.closing = false;
        this.runs++;
        this.header = Header.parse(this.source, this.id);

        for (String string : this.header.problems()) {
            this.log(Script.Level.WARN, string);
        }

        try {
            byte[] b;
            try {
                b = COMPILER.compile(this.source);
            } catch (RuntimeException runtimeException) {
                throw new LuaError(message(runtimeException));
            }

            this.box = new Sandbox(100663296L);
            this.lua = this.box.state();
            this.state = Script.State.RUNNING;
            this.startedAt = System.nanoTime();
            Api.install(this, this.lua);
            LuaState luaState = this.lua.newThread();
            luaState.sandboxThread();
            String string1 = String.valueOf(this.id);
            luaState.load("@" + string1, b);
            Script.Task task = new Script.Task();
            task.thread = luaState;
            task.ref = this.lua.ref(-1);
            this.lua.pop(1);
            this.tasks.add(task);
            this.loading = true;

            try {
                this.enter(1500000000L, () -> this.step(task, 0));
            } finally {
                this.loading = false;
            }

            if (this.running()) {
                for (ScriptModule scriptModule : List.copyOf(this.modules)) {
                    if (scriptModule.isEnabled()) {
                        this.fire("enable", scriptModule, null);
                    }
                }
            }

            Modes.tick();
        } catch (Throwable throwable) {
            String string4 = message(throwable);
            String string5;
            if (string4.startsWith(":")) {
                string5 = this.id;
                String string3 = String.valueOf(string4);
                String string2 = String.valueOf(string5);
                string5 = string2 + string3;
            } else {
                string5 = string4;
            }

            this.fail(string5);
        }

        this.settle();
    }

    void stop() {
        if (this.depth > 0) {
            this.closing = true;
        } else {
            if (this.box != null && this.state == Script.State.RUNNING) {
                for (ScriptModule scriptModule : List.copyOf(this.modules)) {
                    if (scriptModule.isEnabled()) {
                        this.fire("disable", scriptModule, null);
                    }
                }
            }

            if (this.box != null && this.state == Script.State.RUNNING) {
                for (Mode mode : List.copyOf(this.modes)) {
                    if (mode.live()) {
                        this.fire("disable", mode, null);
                    }
                }
            }

            if (this.box != null && this.state == Script.State.RUNNING) {
                this.fire("unload", null, null);
            }

            this.close();
            if (this.state == Script.State.RUNNING) {
                this.state = Script.State.OFF;
            }
        }
    }

    public void wear() {
        for (Mode mode : List.copyOf(this.modes)) {
            new ConfigStore(GuiData.get()).setValue(mode.module, mode.setting, mode.name);
            if (mode.owner() != null) {
                mode.owner().setEnabled(true);
            }
        }
    }

    private void close() {
        for (ScriptModule scriptModule : List.copyOf(this.modules)) {
            scriptModule.dispose();
        }

        this.modules.clear();

        for (Mode mode : List.copyOf(this.modes)) {
            mode.dispose();
        }

        this.modes.clear();
        Looks.drop(this);

        for (Effect effect : (Iterable<Effect>) this.effects) {
            effect.close();
        }

        for (Model model : (Iterable<Model>) this.models) {
            Gfx.free(model);
        }

        for (Picture picture : (Iterable<Picture>) this.pictures) {
            Gfx.free(picture);
        }

        for (Gfx.Pane pane : (Iterable<Gfx.Pane>) this.panes) {
            Gfx.free(pane);
        }

        this.effects.clear();
        this.models.clear();
        this.pictures.clear();
        this.panes.clear();
        this.pixels = this.vertices = 0L;
        this.handlers.clear();
        this.timers.clear();
        this.tasks.clear();
        this.blockedPackets.clear();
        this.aim.release();
        Keys.release(this);
        ScriptHud.drop(this);
        Sandbox sandbox = this.box;
        this.box = null;
        this.lua = null;
        if (sandbox != null) {
            try {
                sandbox.close();
            } catch (Throwable throwable) {
                Clarity.LOGGER.warn("[Clarity] Could not close script {}", this.id, throwable);
            }
        }
    }

    void block(String string) {
        this.stop();
        if (this.box != null) {
            this.close();
        }

        this.state = Script.State.BLOCKED;
        this.error = string;
    }

    void ask() {
        this.stop();
        this.state = Script.State.ASKING;
    }

    boolean draws() {
        return !this.effects.isEmpty()
                || !this.models.isEmpty()
                || !this.pictures.isEmpty()
                || !this.panes.isEmpty()
                || this.listens("world")
                || this.listens("wear");
    }

    long startedAt() {
        return this.startedAt;
    }

    void crash(String string) {
        this.fail(string);
        this.settle();
    }

    private void fail(String string) {
        this.error = string;
        Matcher matcher = WHERE.matcher(string);
        this.errorLine = matcher.find() ? Integer.parseInt(matcher.group(1)) : 0;
        this.log(Script.Level.ERROR, string);
        this.state = Script.State.ERROR;
        this.closing = true;
    }

    private void settle() {
        if (this.closing && this.depth <= 0) {
            this.closing = false;
            Script.State statex = this.state;
            this.close();
            this.state = statex == Script.State.RUNNING ? Script.State.OFF : statex;
        }
    }

    void later() {
        this.closing = true;
    }

    private boolean enter(long l, Runnable runnable) {
        if (this.box != null && this.depth <= 0) {
            Script script1 = current;
            current = this;
            this.depth++;
            long m = System.nanoTime();
            this.box.deadline(m + l);

            try {
                runnable.run();
                return true;
            } catch (Throwable throwable) {
                this.crashed(throwable);
                return false;
            } finally {
                this.box.deadline(0L);
                this.spent = this.spent + (System.nanoTime() - m);
                this.depth--;
                current = script1;
            }
        } else {
            return false;
        }
    }

    private void crashed(Throwable throwable) {
        String string = message(throwable);
        if (this.box.killed() != null) {
            String string4 = this.box.killed();
            String string5;
            if (string.contains(":")) {
                String string1 = String.valueOf(string);
                string5 = "\n" + string1;
            } else {
                string5 = "";
            }

            String string3 = String.valueOf(string5);
            String string2 = String.valueOf(string4);
            this.fail(string2 + string3);
        } else if (string.contains("not enough memory")) {
            this.fail("It used too much memory and was stopped");
        } else if (this.loading) {
            this.fail(string);
        } else {
            double d = ScriptManager.time();
            if (d - this.errorsFrom > 10.0) {
                this.errorsFrom = d;
                this.errors = 0;
            }

            if (++this.errors >= 20) {
                this.fail(string);
                this.log(Script.Level.ERROR, "It was stopped after 20 errors in 10 seconds");
            } else {
                Script.Line line;
                synchronized (this) {
                    line = (Script.Line) this.lines.peekLast();
                }

                this.error = string;
                Matcher matcher = WHERE.matcher(string);
                this.errorLine = matcher.find() ? Integer.parseInt(matcher.group(1)) : 0;
                if (line == null || !line.text().equals(string)) {
                    this.log(Script.Level.ERROR, string);
                }
            }
        }
    }

    static String message(Throwable throwable) {
        String string = throwable.getMessage();
        if (string == null || string.isBlank()) {
            string = throwable.getClass().getSimpleName();
        }

        return string.replace("[string \"", "").replace("\"]:", ":").strip();
    }

    private void step(Script.Task task, int i) {
        LuaStatus luaStatus;
        try {
            luaStatus = task.thread.resume(this.lua, i);
        } catch (Throwable throwable) {
            this.drop(task);
            throw throwable;
        }

        if (luaStatus != LuaStatus.YIELD) {
            if (luaStatus != LuaStatus.OK) {
                String string =
                        task.thread.top() > 0 ? task.thread.toStringRepr(-1) : luaStatus.toString();
                this.drop(task);
                throw new LuaError(string);
            }

            this.drop(task);
        }
    }

    private void drop(Script.Task task) {
        if (this.tasks.remove(task) && this.lua != null) {
            this.lua.unref(task.ref);
        }
    }

    Script.Handler on(LuaState luaState, int i, String string, Script.Owner owner) {
        List<Script.Handler> list = this.handlers.computeIfAbsent(string, string2 -> new ArrayList<>());
        if (list.size() >= 200) {
            String string1 = String.valueOf(string);
            throw new LuaError("There are too many " + string1 + " handlers");
        } else {
            Script.Handler handler = new Script.Handler(string, luaState.ref(i), owner);
            list.add(handler);
            return handler;
        }
    }

    void off(Script.Handler handler) {
        if (!handler.dead) {
            handler.dead = true;
            List<Script.Handler> arrayList = this.handlers.get(handler.event);
            if (arrayList != null) {
                arrayList = new ArrayList<>(arrayList);
                arrayList.remove(handler);
                this.handlers.put(handler.event, arrayList);
            }

            if (this.lua != null) {
                this.lua.unref(handler.ref);
            }
        }
    }

    Object timer(LuaState luaState, int i, double d, boolean bl, Script.Owner owner) {
        if (this.timers.size() >= 1000) {
            throw new LuaError("There are too many timers");
        }

        Script.Timer timer = new Script.Timer();
        timer.due = ScriptManager.time() + Math.max(0.0, d);
        timer.every = bl ? Math.max(0.05, d) : 0.0;
        timer.ref = luaState.ref(i);
        timer.module = owner;
        this.timers.add(timer);
        return (Runnable) () -> timer.dead = true;
    }

    void spawn(LuaState luaState, int i, double d, int j) {
        if (this.tasks.size() >= 1000) {
            throw new LuaError("There are too many tasks");
        }

        Script.Task task = new Script.Task();
        task.thread = luaState.newThread();
        task.ref = luaState.ref(-1);
        luaState.pop(1);
        luaState.xpush(task.thread, i);

        for (int k = 1; k <= j; k++) {
            luaState.xpush(task.thread, i + k);
        }

        task.due = ScriptManager.time() + Math.max(0.0, d);
        task.since = -1 - j;
        this.tasks.add(task);
    }

    void sleep(LuaState luaState, double d) {
        for (Script.Task task : (Iterable<Script.Task>) this.tasks) {
            if (Sandbox.same(task.thread, luaState)) {
                task.since = ScriptManager.time();
                task.due = task.since + Math.max(0.0, d);
                return;
            }
        }

        throw new LuaError("task.wait only works inside task.spawn or in the main part of the script");
    }

    void tick() {
        if (this.box != null) {
            double d = ScriptManager.time();
            this.sentNow = 0;

            for (Script.Task task : List.copyOf(this.tasks)) {
                if (this.box == null || this.state != Script.State.RUNNING) {
                    break;
                }

                if (!(task.due > d) && this.tasks.contains(task)) {
                    this.enter(
                            250000000L,
                            () -> {
                                int i;
                                if (task.since < 0.0) {
                                    i = (int) (-1.0 - task.since);
                                } else {
                                    task.thread.pushNumber(d - task.since);
                                    i = 1;
                                }

                                task.due = Double.MAX_VALUE;
                                this.step(task, i);
                            });
                }
            }

            if (!this.timers.isEmpty()) {
                for (Script.Timer timer : List.copyOf(this.timers)) {
                    if (this.box == null || this.state != Script.State.RUNNING) {
                        break;
                    }

                    if (!timer.dead && !(timer.due > d)) {
                        if (timer.every > 0.0) {
                            timer.due = Math.max(d, timer.due + timer.every);
                        } else {
                            timer.dead = true;
                        }

                        if (timer.module == null || timer.module.live()) {
                            this.invoke(timer.ref, null, 0, null);
                        }
                    }
                }

                this.timers.removeIf(
                        timer1 -> {
                            if (!timer1.dead) {
                                return false;
                            }

                            if (this.lua != null) {
                                this.lua.unref(timer1.ref);
                            }

                            return true;
                        });
            }

            this.fire("tick", null, null);
            this.aim.tick();
            this.settle();
        }
    }

    void frame() {
        this.frames++;
        long l = System.nanoTime();
        if (l - this.spentFrom > 1000000000L) {
            this.spentShown = this.spent;
            this.framesShown = this.frames;
            this.spent = 0L;
            this.frames = 0L;
            this.spentFrom = l;
        }

        this.aim.frame();
    }

    boolean listens(String string) {
        if (this.box != null && this.state == Script.State.RUNNING) {
            List<Script.Handler> list = (List) this.handlers.get(string);
            if (list == null) {
                return false;
            }

            for (Script.Handler handler : (Iterable<Script.Handler>) list) {
                if (handler.live()) {
                    return true;
                }
            }

            return false;
        } else {
            return false;
        }
    }

    boolean fire(String string, Script.Owner owner, Consumer<LuaState> consumer) {
        if (this.box != null && this.state == Script.State.RUNNING && this.depth <= 0) {
            List<Script.Handler> list = this.handlers.get(string);
            if (list != null && !list.isEmpty()) {
                boolean bl = false;

                for (Script.Handler handler : List.copyOf(list)) {
                    if (this.box == null || this.state != Script.State.RUNNING) {
                        break;
                    }

                    if (owner != null ? !handler.dead && handler.module == owner : handler.live()) {
                        boolean[] bl1 = new boolean[1];
                        this.acting = owner != null ? owner : handler.module;
                        this.invoke(handler.ref, consumer, 1, bl1);
                        this.acting = null;
                        bl |= bl1[0];
                    }
                }

                return bl;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    void call(int i, Consumer<LuaState> consumer) {
        if (this.state == Script.State.RUNNING) {
            this.invoke(i, consumer, 0, null);
            this.settle();
        }
    }

    void unref(int i) {
        if (this.lua != null) {
            this.lua.unref(i);
        }
    }

    private void invoke(int i, Consumer<LuaState> consumer, int j, boolean[] bl) {
        this.enter(
                250000000L,
                () -> {
                    int m = this.lua.top();

                    try {
                        this.lua.checkStack(16);
                        this.lua.getRef(i);
                        int n = this.lua.top();
                        if (consumer != null) {
                            consumer.accept(this.lua);
                        }

                        this.lua.call(this.lua.top() - n, j);
                        if (bl != null) {
                            bl[0] = this.lua.isBoolean(-1) && !this.lua.toBoolean(-1);
                        }
                    } finally {
                        this.lua.top(m);
                    }
                });
    }

    static final class Handler {
        final String event;
        final int ref;
        final Script.Owner module;
        boolean dead;

        Handler(String string, int i, Script.Owner owner) {
            this.event = string;
            this.ref = i;
            this.module = owner;
        }

        boolean live() {
            return !this.dead && (this.module == null || this.module.live());
        }
    }

    public enum Level {
        INFO,
        WARN,
        ERROR;

        private static Script.Level[] $values() {
            return new Script.Level[] {INFO, WARN, ERROR};
        }

    }

    public record Line(long at, Script.Level level, String text) {}

    interface Owner {
        boolean live();
    }

    public enum State {
        OFF,
        RUNNING,
        ERROR,
        ASKING,
        BLOCKED;

        private static Script.State[] $values() {
            return new Script.State[] {OFF, RUNNING, ERROR, ASKING, BLOCKED};
        }

    }

    private static final class Task {
        LuaState thread;
        int ref;
        double due;
        double since;
    }

    private static final class Timer {
        double due;
        double every;
        int ref;
        Script.Owner module;
        boolean dead;
    }
}
