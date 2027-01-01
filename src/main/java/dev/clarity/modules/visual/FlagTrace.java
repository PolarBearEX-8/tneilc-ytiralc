package dev.clarity.modules.visual;

import java.util.ArrayList;
import java.util.stream.Stream;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.lang.StackWalker.Option;
import java.lang.StackWalker.StackFrame;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import dev.clarity.PerPacketEvents;
import dev.clarity.PerPacketSendEvents;
import dev.clarity.config.ClarityConfig;
import dev.clarity.event.EventPacketReceive;
import dev.clarity.event.EventPacketSend;
import dev.clarity.hud.HudCards;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.ModuleRegistry;
import dev.clarity.modules.combat.AimAssist;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundChatCommandPacket;
import net.minecraft.network.protocol.game.ServerboundChatCommandSignedPacket;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.network.protocol.game.ServerboundPickItemFromBlockPacket;
import net.minecraft.network.protocol.game.ServerboundPickItemFromEntityPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;

public class FlagTrace extends ModuleBase {
    public static FlagTrace INSTANCE;
    public static volatile boolean on;
    public static boolean inSendPosition;
    public static final StackWalker CALLER = StackWalker.getInstance(Option.RETAIN_CLASS_REFERENCE);
    public static final String DEFAULT_PATTERN = "(?<player>[A-Za-z0-9_]{1,16}) failed (?<check>.+?) \\(x(?<vl>[0-9.,]+)\\)\\s*(?<verbose>.*)";
    static final int TICKS = 100;
    static final int KINDS = 8;
    static final int SEQ = 24;
    static final int WINDOW = 2;
    static final int GRACE = 6;
    static final int QUIET = 40;
    static final int LOOKBACK = 20;
    static final int MOVE = 0;
    static final int ROTATE = 1;
    static final int ATTACK = 2;
    static final int USE = 3;
    static final int SWING = 4;
    static final int SLOT = 5;
    static final int CLICK = 6;
    static final int SPRINT = 7;
    static final int ALL = 255;
    static final String[] KIND =
            new String[] {
                "move", "rotate", "attack", "use", "swing", "slot", "click", "sprint"
            };
    static final String[] NOUN =
            new String[] {
                "movement", "rotation", "attack", "use", "swing", "slot change", "click", "sprint toggle"
            };
    static final int[] ROW_BITS = new int[] {1, 2, 4, 248};
    private final long[] tickOf = new long[100];
    private final int[] mask = new int[100];
    private final short[] owner = new short[800];
    private final byte[] count = new byte[800];
    private final byte[] seqKind = new byte[2400];
    private final short[] seqOwner = new short[2400];
    private final byte[] seqLen = new byte[100];
    private final double[] px = new double[100];
    private final double[] py = new double[100];
    private final double[] pz = new double[100];
    private final float[] yaw = new float[100];
    private final float[] pitch = new float[100];
    private final byte[] moveBits = new byte[100];
    private final short[] silent = new short[100];
    private final byte[] setback = new byte[100];
    private long[] onBits = new long[0];
    private int words;
    private long tick = -1L;
    private int slot;
    private int ticksSinceAdvance;
    private long quietUntil;
    private long lastCommandTick = -4611686018427387904L;
    private long pendingSetback = -1L;
    private Object lastPlayer;
    private Object lastLevel;
    private Object lastConnection;
    private short lastSilentOwner;
    private short pendingAttack;
    private short pendingUse;
    private long pendingAttackUntil;
    private long pendingUseUntil;
    private long lastFullRecord = -4611686018427387904L;
    private String session;
    private final ConcurrentLinkedQueue<String> chat = new ConcurrentLinkedQueue<>();
    private final AtomicInteger teleports = new AtomicInteger();
    private final List<FlagTrace.Flag> pending = new ArrayList<>();
    private String patternSrc;
    private Pattern pattern;
    private static volatile ModuleBase[] MODS = new ModuleBase[0];
    private static short aimAssistOwner;
    private static ExecutorService writer;
    private static final ClassValue<Short> OWNER =
            new ClassValue<Short>() {
                protected Short computeValue(Class<?> class_) {
                    Class<?> class_x = class_;

                    try {
                        class_x = class_x.getNestHost();
                    } catch (Throwable throwable) {
                    }

                    while (class_x.getEnclosingClass() != null) {
                        class_x = class_x.getEnclosingClass();
                    }

                    ModuleBase[] moduleBases = FlagTrace.MODS;

                    for (int i = 0; i < moduleBases.length; i++) {
                        if (moduleBases[i].getClass() == class_x
                                && !(moduleBases[i] instanceof FlagTrace)) {
                            return (short) (i + 1);
                        }
                    }

                    return (short) 0;
                }
            };
    private static final Function<Stream<StackFrame>, Short> FIND =
            stream -> {
                Iterator iterator = stream.iterator();

                for (int i = 0; i < 72 && iterator.hasNext(); i++) {
                    short s = (Short) OWNER.get(((StackFrame) iterator.next()).getDeclaringClass());
                    if (s != 0) {
                        return s;
                    }
                }

                return (short) 0;
            };
    private static final int B_MOVE = 1;
    private static final int B_ROT = 2;
    private static final int B_ATK = 4;
    private static final int B_USE = 8;
    private static final int B_SWING = 16;
    private static final int B_SLOT = 32;
    private static final int B_CLICK = 64;
    private static final int B_SPRINT = 128;
    private static final FlagTrace.Family[] FAMILIES =
            new FlagTrace.Family[] {
                fam(4, "Combat", "^reach"),
                fam(6, "Combat", "hitbox"),
                fam(28, "Combat", "multiinteract", "killaura"),
                fam(2, "Combat", "^aim"),
                fam(10, null, "rotationplace", "duplicaterotplace", "rotationbreak"),
                fam(28, null, "noswing"),
                fam(
                        24,
                        null,
                        "place",
                        "break",
                        "airliquid",
                        "fabricated",
                        "ghostblock",
                        "scaffold",
                        "tower"),
                fam(129, "Movement", "sprint"),
                fam(9, "Movement", "noslow"),
                fam(96, null, "inventory"),
                fam(
                        1,
                        "Movement",
                        "simulation",
                        "prediction",
                        "offset",
                        "timer",
                        "phase",
                        "nofall",
                        "groundspoof",
                        "antikb",
                        "antiexplosion",
                        "velocity",
                        "knockback",
                        "elytra",
                        "entitycontrol",
                        "vehicle",
                        "setback"),
                fam(255, null, "badpackets", "packetorder", "^post", "multiactions", "crash", "exploit", "transaction")
            };
    private static final FlagTrace.Family OTHER = fam(255, null);
    private static final Set<String> SAFE = Set.of("sprint", "movefix", "parkour", "antibot", "hitselect");
    public static final long SWAP_NANOS = 340000000L;
    private static final long HOLD_NANOS = 1040000000L;
    private static final long EXIT_NANOS = 330000000L;
    private FlagTrace.Card card;
    private HudCards.Flag queued;
    private String pendingTag;
    private static FlagTrace.Card PREVIEW;
    private static final Gson GSON = new Gson();

    public FlagTrace() {
        super("Flag Trace", "HUD");
        INSTANCE = this;
        PerPacketSendEvents.register(this::onSend);
        PerPacketEvents.register(this::onReceive);
    }

    public boolean showSetbacks() {
        return (Boolean) this.getSetting("Show Setbacks", true);
    }

    public float duration() {
        return Math.max(1.0F, Math.min(30.0F, (Float) this.getSetting("Duration", 5.0F)));
    }

    public boolean saveLog() {
        return (Boolean) this.getSetting("Save Log", true);
    }

    public String anchor() {
        return (String) this.getSetting("Anchor", "Bottom Right");
    }

    public int offsetX() {
        return (Integer) this.getSetting("X Offset", 12);
    }

    public int offsetY() {
        return (Integer) this.getSetting("Y Offset", 64);
    }

    @Override
    public void onEnable() {
        List<ModuleBase> list = ModuleRegistry.all();
        if (list.size() != MODS.length) {
            MODS = list.toArray(new ModuleBase[0]);
        }

        aimAssistOwner = (Short) OWNER.get(AimAssist.class);
        this.words = MODS.length + 63 >>> 6;
        if (this.onBits.length != 100 * this.words) {
            this.onBits = new long[100 * this.words];
        }

        Arrays.fill(this.tickOf, -1L);
        this.tick = -1L;
        this.slot = 0;
        this.pending.clear();
        this.chat.clear();
        this.teleports.set(0);
        this.pendingSetback = -1L;
        this.card = null;
        this.queued = null;
        this.pendingTag = null;
        this.advance();
        on = true;
    }

    @Override
    public void onDisable() {
        on = false;
        inSendPosition = false;

        for (FlagTrace.Flag flag : (Iterable<FlagTrace.Flag>) this.pending) {
            this.finish(flag);
        }

        this.pending.clear();
        this.chat.clear();
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.level != null) {
            if (++this.ticksSinceAdvance > 2) {
                this.advance();
            }

            ClientPacketListener clientPacketListener = minecraft.getConnection();
            if (clientPacketListener != this.lastConnection) {
                this.lastConnection = clientPacketListener;
                this.session = null;
            }

            if (minecraft.player != this.lastPlayer || minecraft.level != this.lastLevel) {
                this.lastPlayer = minecraft.player;
                this.lastLevel = minecraft.level;
                this.quietUntil = this.tick + 40L;
            }

            if (this.teleports.getAndSet(0) > 0) {
                this.onTeleport(minecraft);
            }

            String string;
            while ((string = (String) this.chat.poll()) != null) {
                this.onChat(minecraft, string);
            }

            if (this.pendingSetback >= 0L && this.tick - this.pendingSetback > 6L) {
                long l = this.pendingSetback;
                this.pendingSetback = -1L;
                this.raise(minecraft, "Setback", "", "", "", l, false, true, this.showSetbacks());
            }

            for (int i = this.pending.size() - 1; i >= 0; i--) {
                FlagTrace.Flag flag1 = (FlagTrace.Flag) this.pending.get(i);
                if (this.tick - flag1.tick >= 6L) {
                    this.pending.remove(i);
                    this.finish(flag1);
                }
            }
        } else {
            this.lastPlayer = null;

            for (FlagTrace.Flag flag : (Iterable<FlagTrace.Flag>) this.pending) {
                this.finish(flag);
            }

            this.pending.clear();
            this.chat.clear();
            this.teleports.set(0);
            this.pendingSetback = -1L;
        }
    }

    private void advance() {
        this.ticksSinceAdvance = 0;
        this.tick++;
        this.slot = (int) (this.tick % 100L);
        int i = this.slot;
        this.tickOf[i] = this.tick;
        this.mask[i] = 0;
        this.seqLen[i] = 0;
        this.moveBits[i] = 0;
        this.silent[i] = 0;
        this.setback[i] = 0;
        int j = i * 8;

        for (int k = 0; k < 8; k++) {
            this.owner[j + k] = 0;
            this.count[j + k] = 0;
        }

        ModuleBase[] moduleBases = MODS;
        int l = i * this.words;

        for (int m = 0; m < this.words; m++) {
            this.onBits[l + m] = 0L;
        }

        for (int n = 0; n < moduleBases.length; n++) {
            if (moduleBases[n].isEnabled()) {
                this.onBits[l + (n >>> 6)] = this.onBits[l + (n >>> 6)] | 1L << (n & 63);
            }
        }

        inSendPosition = false;
    }

    private void onSend(EventPacketSend eventPacketSend) {
        if (on && !eventPacketSend.isCancelled()) {
            Packet packet = eventPacketSend.getPacket();
            if (packet instanceof ServerboundClientTickEndPacket) {
                this.advance();
            } else if (packet instanceof ServerboundMovePlayerPacket serverboundMovePlayerPacket) {
                short t = inSendPosition ? 0 : walk();
                int j = this.slot;
                boolean bl = serverboundMovePlayerPacket.hasPosition();
                boolean bl1 = serverboundMovePlayerPacket.hasRotation();
                if (bl || !bl1) {
                    this.add(0, t);
                }

                if (bl1) {
                    this.add(1, t != 0 ? t : this.silent[j]);
                }

                if (bl) {
                    this.px[j] = serverboundMovePlayerPacket.getX(0.0);
                    this.py[j] = serverboundMovePlayerPacket.getY(0.0);
                    this.pz[j] = serverboundMovePlayerPacket.getZ(0.0);
                }

                if (bl1) {
                    this.yaw[j] = serverboundMovePlayerPacket.getYRot(0.0F);
                    this.pitch[j] = serverboundMovePlayerPacket.getXRot(0.0F);
                }

                this.moveBits[j] =
                        (byte)
                                (this.moveBits[j]
                                        | (byte)
                                                ((bl ? 1 : 0)
                                                        | (bl1 ? 2 : 0)
                                                        | (serverboundMovePlayerPacket.isOnGround()
                                                                ? 4
                                                                : 0)
                                                        | (t != 0 ? 8 : 0)));
            } else if (packet instanceof ServerboundMoveVehiclePacket) {
                this.add(0, (short) 0);
            } else if (!(packet instanceof ServerboundChatCommandPacket)
                    && !(packet instanceof ServerboundChatCommandSignedPacket)) {
                int i = kindOf(packet);
                if (i >= 0) {
                    short s = walk();
                    if (s == 0) {
                        if ((i == 2 || i == 4)
                                && this.pendingAttack != 0
                                && this.tick <= this.pendingAttackUntil) {
                            s = this.pendingAttack;
                        } else if ((i == 3 || i == 4)
                                && this.pendingUse != 0
                                && this.tick <= this.pendingUseUntil) {
                            s = this.pendingUse;
                        }
                    }

                    this.add(i, s);
                }
            } else {
                this.lastCommandTick = this.tick;
            }
        }
    }

    private static int kindOf(Packet packet) {
        if (packet instanceof ServerboundAttackPacket) {
            return 2;
        } else if (packet instanceof ServerboundPunchPacket) {
            return 4;
        } else if (packet instanceof ServerboundInteractPacket
                || packet instanceof ServerboundUseItemOnPacket
                || packet instanceof ServerboundUseItemPacket
                || packet instanceof ServerboundPlayerActionPacket
                || packet instanceof ServerboundPickItemFromBlockPacket
                || packet instanceof ServerboundPickItemFromEntityPacket) {
            return 3;
        } else if (packet instanceof ServerboundSetCarriedItemPacket) {
            return 5;
        } else if (packet instanceof ServerboundContainerClickPacket
                || packet instanceof ServerboundContainerClosePacket
                || packet instanceof ServerboundContainerButtonClickPacket) {
            return 6;
        } else {
            return !(packet instanceof ServerboundPlayerCommandPacket)
                            && !(packet instanceof ServerboundPlayerInputPacket)
                    ? -1
                    : 7;
        }
    }

    private static short walk() {
        try {
            return CALLER.<Short>walk(FIND);
        } catch (Throwable throwable) {
            return 0;
        }
    }

    private void add(int i, short s) {
        int j = this.slot;
        int k = j * 8 + i;
        this.mask[j] = this.mask[j] | 1 << i;
        if (this.count[k] < 127) {
            this.count[k]++;
        }

        if (s != 0 && this.owner[k] == 0) {
            this.owner[k] = s;
        }

        byte b = this.seqLen[j];
        if (b < 24) {
            this.seqKind[j * 24 + b] = (byte) i;
            this.seqOwner[j * 24 + b] = s;
            this.seqLen[j] = (byte) (b + 1);
        }
    }

    public static void silentFrom(Class class_) {
        FlagTrace flagTrace = INSTANCE;
        if (flagTrace != null && class_ != null) {
            flagTrace.lastSilentOwner = (Short) OWNER.get(class_);
        }
    }

    public static void silentApplied() {
        FlagTrace flagTrace = INSTANCE;
        if (flagTrace != null && flagTrace.tick >= 0L) {
            flagTrace.silent[flagTrace.slot] =
                    AimAssist.ownsSilentRotation() ? aimAssistOwner : flagTrace.lastSilentOwner;
        }
    }

    public static void clicked(KeyMapping keyMapping, Class class_) {
        FlagTrace flagTrace = INSTANCE;
        if (flagTrace != null && class_ != null) {
            short s = (Short) OWNER.get(class_);
            if (s != 0) {
                Minecraft minecraft = Minecraft.getInstance();
                if (keyMapping == minecraft.options.keyAttack) {
                    flagTrace.pendingAttack = s;
                    flagTrace.pendingAttackUntil = flagTrace.tick + 2L;
                } else if (keyMapping == minecraft.options.keyUse) {
                    flagTrace.pendingUse = s;
                    flagTrace.pendingUseUntil = flagTrace.tick + 2L;
                }
            }
        }
    }

    private void onReceive(EventPacketReceive eventPacketReceive) {
        if (on) {
            Packet packet = eventPacketReceive.getPacket();
            if (packet instanceof ClientboundSystemChatPacket clientboundSystemChatPacket) {
                if (clientboundSystemChatPacket.overlay()) {
                    return;
                }

                String string = clientboundSystemChatPacket.content().getString();
                if (string.length() <= 512) {
                    this.chat.add(string);
                }
            } else if (packet instanceof ClientboundPlayerPositionPacket) {
                this.teleports.incrementAndGet();
            }
        }
    }

    private Pattern pattern() {
        String string = (String) this.getSetting("Alert Pattern", "(?<player>[A-Za-z0-9_]{1,16}) failed (?<check>.+?) \\(x(?<vl>[0-9.,]+)\\)\\s*(?<verbose>.*)");
        if (string == null || string.isBlank()) {
            string = "(?<player>[A-Za-z0-9_]{1,16}) failed (?<check>.+?) \\(x(?<vl>[0-9.,]+)\\)\\s*(?<verbose>.*)";
        }

        if (!string.equals(this.patternSrc)) {
            this.patternSrc = string;

            try {
                this.pattern = Pattern.compile(string);
            } catch (PatternSyntaxException patternSyntaxException) {
                this.pattern = Pattern.compile("(?<player>[A-Za-z0-9_]{1,16}) failed (?<check>.+?) \\(x(?<vl>[0-9.,]+)\\)\\s*(?<verbose>.*)");
            }
        }

        return this.pattern;
    }

    private static String group(Matcher matcher, String string) {
        try {
            String string1 = matcher.group(string);
            return string1 == null ? "" : string1.trim();
        } catch (IllegalArgumentException illegalArgumentException) {
            return "";
        }
    }

    private void onChat(Minecraft minecraft, String string) {
        Matcher matcher = this.pattern().matcher(string);
        if (matcher.find()) {
            String string1 = group(matcher, "player");
            String string2 = minecraft.player.getGameProfile().name();
            if (string1.isEmpty() || string1.equalsIgnoreCase(string2)) {
                String string3 = group(matcher, "check");

                while (string3.endsWith("*")) {
                    string3 = string3.substring(0, string3.length() - 1).trim();
                }

                if (!string3.isEmpty()) {
                    String string4 = group(matcher, "vl");
                    if (string4.endsWith(".0")) {
                        string4 = string4.substring(0, string4.length() - 2);
                    }

                    boolean bl = this.pendingSetback >= 0L && this.tick - this.pendingSetback <= 6L;
                    if (bl) {
                        this.pendingSetback = -1L;
                    }

                    this.raise(
                            minecraft,
                            string3,
                            string4,
                            group(matcher, "verbose"),
                            string,
                            this.tick - 1L,
                            true,
                            bl,
                            true);
                }
            }
        }
    }

    private void onTeleport(Minecraft minecraft) {
        int i = this.slot;
        boolean bl =
                this.tick < this.quietUntil
                        || !minecraft.player.isAlive()
                        || this.tick - this.lastCommandTick < 100L;
        this.setback[i] = (byte) (bl ? 2 : 1);
        if (!bl) {
            for (FlagTrace.Flag flag : (Iterable<FlagTrace.Flag>) this.pending) {
                if (flag.alert && this.tick - flag.tick <= 6L) {
                    flag.setback = true;
                    if (this.queued != null) {
                        if (this.queued.check().equals(flag.check)) {
                            this.queued = withSetback(this.queued);
                        } else if (this.card != null && this.card.cur.check().equals(flag.check)) {
                            this.pendingTag = flag.check;
                        }
                    } else if (this.card != null
                            && this.card.cur.check().equals(flag.check)
                            && !this.card.cur.setback()) {
                        this.show(withSetback(this.card.cur));
                    }

                    return;
                }
            }

            this.pendingSetback = this.tick;
        }
    }

    private static FlagTrace.Family fam(int i, String string, String... strings) {
        return new FlagTrace.Family(strings, i, string);
    }

    private static String norm(String string) {
        StringBuilder stringBuilder = new StringBuilder(string.length());

        for (int i = 0; i < string.length(); i++) {
            char c = Character.toLowerCase(string.charAt(i));
            if (c >= 'a' && c <= 'z' || c >= '0' && c <= '9') {
                stringBuilder.append(c);
            }
        }

        return stringBuilder.toString();
    }

    private static FlagTrace.Family family(String string) {
        for (FlagTrace.Family family : FAMILIES) {
            for (String string1 : family.keys) {
                if (string1.charAt(0) == '^'
                        ? string.startsWith(string1.substring(1))
                        : string.contains(string1)) {
                    return family;
                }
            }
        }

        return OTHER;
    }

    private static String stem(String string) {
        int i = string.length();
        if (i > 2
                && Character.isUpperCase(string.charAt(i - 1))
                && Character.isLowerCase(string.charAt(i - 2))) {
            string = string.substring(0, i - 1);
        }

        return norm(string);
    }

    private boolean valid(long l) {
        return l >= 0L
                && l <= this.tick
                && l > this.tick - 100L
                && this.tickOf[(int) (l % 100L)] == l;
    }

    private FlagTrace.Lead attribute(String string, long l, boolean bl) {
        String string1 = norm(string);
        FlagTrace.Family family = bl ? family(string1) : fam(255, null);
        String string2 = stem(string);
        ModuleBase[] moduleBases = MODS;
        long m = -1L;
        long n = -1L;
        int i = -1;
        int j = Integer.MAX_VALUE;
        int k = Integer.MAX_VALUE;
        short s = 0;
        boolean bl1 = false;

        for (long o = l - 2L; o <= l + 2L; o++) {
            if (this.valid(o)) {
                int p = (int) (o % 100L);
                int q = (int) Math.abs(o - l);
                int r = this.mask[p] & family.kinds;
                if (r != 0) {
                    if (q < k) {
                        k = q;
                        n = o;
                    }

                    for (int t = 0; t < 8; t++) {
                        if ((r & 1 << t) != 0) {
                            short u = this.owner[p * 8 + t];
                            if (u != 0 && q < j) {
                                j = q;
                                m = o;
                                i = t;
                                s = u;
                                bl1 = t == 1 && this.silent[p] == u && (this.moveBits[p] & 8) == 0;
                            }
                        }
                    }
                }
            }
        }

        if (bl) {
            for (int v = 0; v < moduleBases.length; v++) {
                ModuleBase moduleBase = moduleBases[v];
                if (!(moduleBase instanceof FlagTrace)
                        && !passive(moduleBase)
                        && this.wasOn(v, l - 2L, l + 2L)) {
                    String string8 = norm(moduleBase.getName());
                    if (string8.equals(string2)
                            || string8.length() >= 5 && string2.contains(string8)
                            || string2.length() >= 6 && string8.startsWith(string2)) {
                        return new FlagTrace.Lead(
                                List.of(moduleBase.getName()), "matches this check", m >= 0L ? m : n, true);
                    }
                }
            }
        }

        if (s != 0 && s <= moduleBases.length) {
            String string10;
            if (bl1) {
                string10 = "rotated silently here";
            } else {
                String string3 = String.valueOf(NOUN[i]);
                string10 = "sent this " + string3;
            }

            String string7 = string10;
            return new FlagTrace.Lead(List.of(moduleBases[s - 1].getName()), string7, m, true);
        } else {
            if (bl && family.category != null) {
                ArrayList<String> arrayList = new ArrayList<>();
                ArrayList<String> arrayList1 = new ArrayList<>();

                for (int w = 0; w < moduleBases.length; w++) {
                    ModuleBase moduleBase1 = moduleBases[w];
                    if (family.category.equalsIgnoreCase(moduleBase1.getCategory())
                            && !(moduleBase1 instanceof FlagTrace)
                            && !SAFE.contains(norm(moduleBase1.getName()))) {
                        if (this.wasOn(w, l - 2L, l + 2L)) {
                            arrayList.add(moduleBase1.getName());
                        } else if (this.wasOn(w, l - 20L, l - 2L - 1L)) {
                            arrayList1.add(moduleBase1.getName());
                        }
                    }
                }

                String string9 = family.category.toLowerCase(Locale.ROOT);
                if (!arrayList.isEmpty()) {
                    arrayList.addAll(arrayList1);
                    String string11;
                    if (arrayList.size() == 1) {
                        String string4 = String.valueOf(string9);
                        string11 = "only " + string4 + " module on";
                    } else {
                        String string5 = String.valueOf(string9);
                        string11 = string5 + " modules on";
                    }

                    FlagTrace.Lead lead = new FlagTrace.Lead(arrayList, string11, n, true);
                    return lead;
                }

                if (!arrayList1.isEmpty()) {
                    String string12;
                    if (arrayList1.size() == 1) {
                        string12 = "was on just before";
                    } else {
                        String string6 = String.valueOf(string9);
                        string12 = string6 + " modules on just before";
                    }

                    FlagTrace.Lead lead1 = new FlagTrace.Lead(arrayList1, string12, n, true);
                    return lead1;
                }
            }

            return new FlagTrace.Lead(List.of(), "", n, false);
        }
    }

    private boolean wasOn(int i, long l, long m) {
        if (this.words == 0) {
            return MODS[i].isEnabled();
        }

        int j = i >>> 6;
        long n = 1L << (i & 63);
        boolean bl = false;

        for (long o = Math.max(0L, l); o <= m; o++) {
            if (this.valid(o)) {
                bl = true;
                if ((this.onBits[(int) (o % 100L) * this.words + j] & n) != 0L) {
                    return true;
                }
            }
        }

        return !bl && MODS[i].isEnabled();
    }

    private static boolean passive(ModuleBase moduleBase) {
        String string = moduleBase.getCategory();
        return "Visual".equalsIgnoreCase(string)
                || "HUD".equalsIgnoreCase(string)
                || "Client".equalsIgnoreCase(string);
    }

    private static String leadText(List<String> list) {
        if (list.isEmpty()) {
            return "";
        } else if (list.size() == 1) {
            return (String) list.get(0);
        } else if (list.size() == 2) {
            String string5 = (String) list.get(0);
            String string1 = String.valueOf((String) list.get(1));
            String string = String.valueOf(string5);
            return string + " or " + string1;
        } else {
            String string6 = (String) list.get(0);
            String string7 = (String) list.get(1);
            String string4 = String.valueOf(list.size() - 2);
            String string3 = String.valueOf(string7);
            String string2 = String.valueOf(string6);
            return string2 + ", " + string3 + " +" + string4;
        }
    }

    private int pingMs(Minecraft minecraft) {
        ClientPacketListener clientPacketListener = minecraft.getConnection();
        if (clientPacketListener == null) {
            return 0;
        }

        PlayerInfo playerInfo = clientPacketListener.getPlayerInfo(minecraft.player.getUUID());
        return playerInfo == null ? 0 : Math.max(0, playerInfo.getLatency());
    }

    private void raise(
            Minecraft minecraft,
            String string,
            String string1,
            String string2,
            String string3,
            long l,
            boolean bl,
            boolean bl1,
            boolean bl2) {
        int i = this.pingMs(minecraft);
        long m = Math.max(0L, l - Math.round(i / 50.0));
        FlagTrace.Lead lead = this.attribute(string, m, bl);
        FlagTrace.Flag flag = new FlagTrace.Flag();
        flag.check = string;
        flag.vl = string1;
        flag.verbose = string2;
        flag.raw = string3;
        flag.tick = l;
        flag.center = m;
        flag.matched = lead.tick;
        flag.pingMs = i;
        flag.alert = bl;
        flag.setback = bl1;
        flag.known = bl && lead.known;
        flag.leads = flag.known ? lead.names : List.of();
        flag.lead = leadText(flag.leads);
        flag.why = lead.why;
        this.pending.add(flag);
        if (bl2) {
            boolean bl3 = bl && lead.known;
            String string4 = !bl ? "No Grim alert · may be a normal teleport" : (bl3 ? lead.why : "No module fits this check");
            long n = !bl ? l : (lead.tick >= 0L ? lead.tick : m);
            long o = Math.min(this.tick, n + 6L);
            long p = o - 23L;
            byte[] b = new byte[96];

            for (int j = 0; j < 24; j++) {
                long q = p + j;
                if (this.valid(q)) {
                    int k = (int) (q % 100L);

                    for (int r = 0; r < 4; r++) {
                        int s = this.mask[k] & ROW_BITS[r];
                        if (s != 0) {
                            byte c = 1;

                            for (int t = 0; t < 8; t++) {
                                if ((s & 1 << t) != 0 && this.owner[k * 8 + t] != 0) {
                                    c = 2;
                                    break;
                                }
                            }

                            b[r * 24 + j] = c;
                        }
                    }
                }
            }

            int u = (int) (n - p);
            if (u < 0 || u >= 24) {
                u = -1;
            }

            HudCards.Flag flag1 =
                    new HudCards.Flag(
                            string,
                            string1,
                            string2,
                            bl3 ? flag.lead : "",
                            string4,
                            bl3,
                            bl,
                            bl1,
                            b,
                            u,
                            p);
            this.show(flag1);
        }
    }

    private static HudCards.Flag withSetback(HudCards.Flag flag) {
        return new HudCards.Flag(
                flag.check(),
                flag.vl(),
                flag.verbose(),
                flag.lead(),
                flag.why(),
                flag.known(),
                flag.alert(),
                true,
                flag.cells(),
                flag.hit(),
                flag.start());
    }

    private void show(HudCards.Flag flag) {
        long l = System.nanoTime();
        FlagTrace.Card cardx = this.card;
        if (cardx != null && l < cardx.untilNanos && l - cardx.swapNanos < 1040000000L) {
            cardx.untilNanos = Math.max(cardx.untilNanos, l + (long) (this.duration() * 1.0E9));
            if (this.queued == null
                    || this.queued.check().equals(cardx.cur.check())
                    || !flag.check().equals(cardx.cur.check())) {
                if (this.queued != null
                        && this.queued.setback()
                        && !flag.setback()
                        && this.queued.check().equals(flag.check())) {
                    flag = withSetback(flag);
                }

                this.queued = flag;
            }
        } else {
            this.apply(flag, l);
        }
    }

    private void apply(HudCards.Flag flag, long l) {
        FlagTrace.Card cardx = this.card;
        boolean bl = cardx != null && l < cardx.untilNanos + 330000000L;
        if (!flag.setback()
                && (bl && cardx.cur.setback() && cardx.cur.check().equals(flag.check())
                        || flag.check().equals(this.pendingTag))) {
            flag = withSetback(flag);
        }

        this.pendingTag = null;
        FlagTrace.Card card1 = new FlagTrace.Card();
        card1.cur = flag;
        card1.prev = bl ? cardx.cur : null;
        card1.swapNanos = l;
        card1.untilNanos = l + (long) (this.duration() * 1.0E9);
        this.card = card1;
    }

    public static FlagTrace.Card card() {
        FlagTrace flagTrace = INSTANCE;
        if (flagTrace == null) {
            return null;
        }

        long l = System.nanoTime();
        if (flagTrace.queued != null
                && flagTrace.card != null
                && l - flagTrace.card.swapNanos >= 1040000000L) {
            HudCards.Flag flag = flagTrace.queued;
            flagTrace.queued = null;
            flagTrace.apply(flag, l);
        }

        return flagTrace.card;
    }

    public static FlagTrace.Card preview() {
        if (PREVIEW == null) {
            byte[] b = new byte[96];

            for (int i = 0; i < 24; i++) {
                b[i] = (byte) (i >= 15 && i <= 18 ? 2 : 1);
                if (i % 3 != 1 && i > 3 && i < 21) {
                    b[24 + i] = 1;
                }

                if (i == 6) {
                    b[48 + i] = 1;
                }

                if (i == 1 || i == 11) {
                    b[72 + i] = 1;
                }
            }

            FlagTrace.Card cardx = new FlagTrace.Card();
            cardx.cur =
                    new HudCards.Flag(
                            "Simulation",
                            "3",
                            "offset: 0.0312",
                            "Speed",
                            "only movement module on",
                            true,
                            true,
                            false,
                            b,
                            17,
                            0L);
            cardx.untilNanos = Long.MAX_VALUE;
            PREVIEW = cardx;
        }

        return PREVIEW;
    }

    private void finish(FlagTrace.Flag flag) {
        if (this.saveLog()) {
            boolean bl = flag.tick - this.lastFullRecord >= 5L;
            if (bl) {
                this.lastFullRecord = flag.tick;
            }

            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("time", LocalDateTime.now().toString());
            jsonObject.addProperty("type", flag.alert ? "alert" : "setback");
            jsonObject.addProperty("check", flag.check);
            if (!flag.vl.isEmpty()) {
                jsonObject.addProperty("vl", flag.vl);
            }

            if (!flag.verbose.isEmpty()) {
                jsonObject.addProperty("verbose", flag.verbose);
            }

            if (!flag.raw.isEmpty()) {
                jsonObject.addProperty("raw", flag.raw);
            }

            jsonObject.addProperty("setback", flag.setback);
            JsonArray jsonArray = new JsonArray();

            for (String string : flag.leads) {
                jsonArray.add(string);
            }

            jsonObject.add("likely", jsonArray);
            jsonObject.addProperty("reason", flag.known ? flag.why : "unknown");
            jsonObject.addProperty("pingMs", flag.pingMs);
            jsonObject.addProperty("tick", flag.tick);
            jsonObject.addProperty("centerTick", flag.center);
            if (flag.matched >= 0L) {
                jsonObject.addProperty("matchedTick", flag.matched);
            }

            JsonArray jsonArray3 = new JsonArray();
            jsonArray3.add(flag.center - 2L);
            jsonArray3.add(flag.center + 2L);
            jsonObject.add("window", jsonArray3);
            ArrayList<String> arrayList = new ArrayList<>();
            JsonArray jsonArray1 = new JsonArray();
            JsonArray jsonArray2 = new JsonArray();

            for (int i = 0; i < MODS.length; i++) {
                ModuleBase moduleBase = MODS[i];
                if (!(moduleBase instanceof FlagTrace) && !passive(moduleBase)) {
                    boolean bl1 = moduleBase.isEnabled();
                    boolean bl2 = this.wasOn(i, flag.center - 20L, flag.center + 2L);
                    if (bl1) {
                        jsonArray1.add(moduleBase.getName());
                    }

                    if (bl2) {
                        jsonArray2.add(moduleBase.getName());
                    }

                    if (bl1 || bl2) {
                        arrayList.add(moduleBase.getName());
                    }
                }
            }

            jsonObject.add("enabled", jsonArray1);
            jsonObject.add("onAroundFlag", jsonArray2);
            String string2 = null;
            if (bl) {
                jsonObject.add("ticks", this.ticksJson(flag));
                string2 = ClarityConfig.getCurrentJson();
            } else {
                jsonObject.addProperty("compact", true);
            }

            Minecraft minecraft = Minecraft.getInstance();
            if (this.session == null) {
                this.session = newSession(minecraft);
            }

            Path path1 =
                    FabricLoader.getInstance().getGameDir().resolve("clarity").resolve("flags");
            String string1 = String.valueOf(this.session);
            Path path = path1.resolve(string1 + ".jsonl");
            String string3 = string2;
            writer().execute(() -> write(path, jsonObject, string3, arrayList));
        }
    }

    private JsonArray ticksJson(FlagTrace.Flag flag) {
        JsonArray jsonArray = new JsonArray();
        ModuleBase[] moduleBases = MODS;

        for (long l = this.tick - 100L + 1L; l <= this.tick; l++) {
            if (this.valid(l)) {
                int i = (int) (l % 100L);
                JsonObject jsonObject = new JsonObject();
                jsonObject.addProperty("t", l);
                jsonObject.addProperty("rel", l - flag.center);
                JsonObject jsonObject1 = new JsonObject();

                for (int j = 0; j < 8; j++) {
                    if ((this.mask[i] & 1 << j) != 0) {
                        JsonObject jsonObject2 = new JsonObject();
                        jsonObject2.addProperty("n", this.count[i * 8 + j]);
                        jsonObject2.addProperty("by", name(moduleBases, this.owner[i * 8 + j]));
                        jsonObject1.add(KIND[j], jsonObject2);
                    }
                }

                jsonObject.add("actions", jsonObject1);
                byte b = this.seqLen[i];
                if (b > 0) {
                    JsonArray jsonArray1 = new JsonArray();

                    for (int k = 0; k < b; k++) {
                        String string2 = KIND[this.seqKind[i * 24 + k]];
                        String string1 =
                                String.valueOf(name(moduleBases, this.seqOwner[i * 24 + k]));
                        String string = String.valueOf(string2);
                        jsonArray1.add(string + ":" + string1);
                    }

                    jsonObject.add("order", jsonArray1);
                }

                byte c = this.moveBits[i];
                if ((c & 1) != 0) {
                    JsonArray jsonArray2 = new JsonArray();
                    jsonArray2.add(this.px[i]);
                    jsonArray2.add(this.py[i]);
                    jsonArray2.add(this.pz[i]);
                    jsonObject.add("pos", jsonArray2);
                }

                if ((c & 2) != 0) {
                    JsonArray jsonArray3 = new JsonArray();
                    jsonArray3.add(this.yaw[i]);
                    jsonArray3.add(this.pitch[i]);
                    jsonObject.add("rot", jsonArray3);
                }

                if ((this.mask[i] & 1) != 0) {
                    jsonObject.addProperty("ground", (c & 4) != 0);
                }

                if (this.silent[i] != 0) {
                    jsonObject.addProperty("silent", name(moduleBases, this.silent[i]));
                }

                if (this.setback[i] == 1) {
                    jsonObject.addProperty("setback", true);
                }

                if (this.setback[i] == 2) {
                    jsonObject.addProperty("teleport", true);
                }

                jsonArray.add(jsonObject);
            }
        }

        return jsonArray;
    }

    private static String name(ModuleBase[] moduleBases, short s) {
        return s > 0 && s <= moduleBases.length ? moduleBases[s - 1].getName() : "vanilla";
    }

    private static String newSession(Minecraft minecraft) {
        String string = "local";
        ServerData serverData = minecraft.getCurrentServer();
        if (serverData != null && serverData.ip != null && !serverData.ip.isBlank()) {
            string = serverData.ip.replaceAll("[^A-Za-z0-9.-]", "_");
        }

        String string3 =
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss", Locale.ROOT));
        String string2 = String.valueOf(string);
        String string1 = String.valueOf(string3);
        return string1 + "_" + string2;
    }

    private static synchronized ExecutorService writer() {
        if (writer == null) {
            writer =
                    Executors.newSingleThreadExecutor(
                            runnable -> {
                                Thread thread = new Thread(runnable, "Clarity-FlagTrace");
                                thread.setDaemon(true);
                                thread.setPriority(1);
                                return thread;
                            });
        }

        return writer;
    }

    private static void write(Path path, JsonObject jsonObject, String string, List<String> list) {
        try {
            if (string != null) {
                JsonObject jsonObject1 = new JsonObject();
                JsonElement jsonElement = JsonParser.parseString(string);
                if (jsonElement.isJsonObject()) {
                    JsonObject jsonObject2 = jsonElement.getAsJsonObject();

                    for (String string1 : (Iterable<String>) list) {
                        JsonElement jsonElement1 = jsonObject2.get(string1);
                        if (jsonElement1 != null && jsonElement1.isJsonObject()) {
                            JsonElement jsonElement2 = jsonElement1.getAsJsonObject().get("values");
                            if (jsonElement2 != null && jsonElement2.isJsonObject()) {
                                jsonObject1.add(string1, jsonElement2);
                            }
                        }
                    }
                }

                jsonObject.add("settings", jsonObject1);
            }

            Files.createDirectories(path.getParent());
            String string2 = String.valueOf(GSON.toJson(jsonObject));
            Files.writeString(
                    path,
                    string2 + "\n",
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND);
        } catch (Throwable throwable) {
        }
    }

    public static final class Card {
        public HudCards.Flag cur;
        public HudCards.Flag prev;
        public long swapNanos;
        public long untilNanos;
    }

    private record Family(String[] keys, int kinds, String category) {}

    private static final class Flag {
        String check;
        String vl;
        String verbose;
        String raw;
        String lead;
        String why;
        long tick;
        long center;
        long matched;
        int pingMs;
        boolean alert;
        boolean setback;
        boolean known;
        List<String> leads;
    }

    private record Lead(List<String> names, String why, long tick, boolean known) {}
}
