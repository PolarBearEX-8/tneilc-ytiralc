package dev.clarity.script;

import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import dev.clarity.clickgui.ConfigStore;
import dev.clarity.clickgui.GuiData;
import dev.clarity.config.ConfigSchema;
import need.clarity.lib.luau.LuaError;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.ModuleRegistry;
import dev.clarity.modules.visual.Notifications;
import dev.clarity.util.ThemeColors;
import net.minecraft.SharedConstants;

final class LibCore {
    private static final Set<String> HANDS_OFF = Set.of("Self Destruct", "Click GUI");

    private LibCore() {}

    private static ConfigStore store() {
        return new ConfigStore(GuiData.get());
    }

    private static int listen(Args args, Script.Owner owner) {
        String string = args.str();
        Api.Event event = (Api.Event) Api.EVENTS.get(string);
        if (event == null) {
            String string2 = String.valueOf(String.join(", ", Api.EVENTS.keySet()));
            String string1 = String.valueOf(string);
            throw new LuaError("There is no event called " + string1 + ". Events: " + string2);
        }

        if (owner != null || !string.equals("enable") && !string.equals("disable")) {
            Script script = Script.current();
            if (event.perm() != null) {
                script.need(event.perm());
            }

            return args.out(new LibCore.Link(script, script.on(args.L, args.fn(), string, owner)));
        } else {
            String string3 = String.valueOf(string);
            throw new LuaError("Use module:on(\"" + string3 + "\", fn) for this event");
        }
    }

    private static Object plain(Object object) {
        if (object instanceof Args) {
            throw new LuaError("Unsupported value");
        } else if (object instanceof Boolean
                || object instanceof Number
                || object instanceof String) {
            return object;
        } else if (object instanceof List list) {
            return list;
        } else {
            throw new LuaError("A setting can be text, a number, true, false or a list");
        }
    }

    private static LibCore.Adder adder(Object object) {
        return object instanceof Mode mode ? mode::add : ((ScriptModule) object)::add;
    }

    private static void settings(Types.Type type) {
        type.fn(
                        "toggle(name: string, default: boolean?): Setting",
                        "Adds an on and off switch.",
                        (object, args) -> {
                            String string = args.str();
                            boolean bl = args.bool(false);
                            return args.out(adder(object).add(string, "check", bl, bl));
                        })
                .fn(
                        "slider(name: string, min: number, max: number, default: number?, step: number?): Setting",
                        "Adds a number slider.",
                        (object, args) -> {
                            String string = args.str();
                            double d = args.num();
                            double e = args.num();
                            if (e <= d) {
                                throw new LuaError("The max should be bigger than the min");
                            }

                            double f = Math.max(d, Math.min(e, args.num(d)));
                            double g = args.num(e - d > 5.0 ? 1.0 : 0.01);
                            return args.out(
                                    adder(object)
                                            .add(
                                                    string,
                                                    "range",
                                                    f,
                                                    List.of(d, e, f, g <= 0.0 ? 0.01 : g)));
                        })
                .fn(
                        "select(name: string, options: {string}, default: string?): Setting",
                        "Adds a dropdown with one choice.",
                        (object, args) -> {
                            String string = args.str();
                            List<String> list = options(args);
                            String string1 = args.str(String.valueOf(list.get(0)));
                            if (!list.contains(string1)) {
                                String string2 = String.valueOf(string1);
                                throw new LuaError(string2 + " is not one of the options");
                            } else {
                                return args.out(
                                        adder(object)
                                                .add(string, "select", string1, list, string1));
                            }
                        })
                .fn(
                        "multi(name: string, options: {string}, default: {string}?): Setting",
                        "Adds a dropdown with many choices. The value is a table like {Players = true}.",
                        (object, args) -> {
                            String string = args.str();
                            List<String> list = options(args);
                            List list1 =
                                    (args.more() ? args.any() : List.of()) instanceof List list2
                                            ? new ArrayList<>(list2)
                                            : List.of();
                            return args.out(
                                    adder(object).add(string, "multiselect", list1, list, list1));
                        })
                .fn(
                        "color(name: string, default: string?): Setting",
                        "Adds a color picker.",
                        (object, args) -> {
                            String string = args.str();
                            String string1 =
                                    String.format(
                                            "#%06X",
                                            args.color(ThemeColors.getAccentArgb()) & 16777215);
                            return args.out(adder(object).add(string, "color", string1, string1));
                        })
                .fn(
                        "text(name: string, default: string?, hint: string?): Setting",
                        "Adds a text box.",
                        (object, args) -> {
                            String string = args.str();
                            String string1 = args.str("");
                            String string2 = args.str("");
                            return args.out(
                                    adder(object).add(string, "text", string1, string1, string2));
                        })
                .fn(
                        "key(name: string, default: string?): Setting",
                        "Adds a key picker. Check it with input.isDown(setting.value).",
                        (object, args) -> {
                            String string = args.str();
                            String string1 = args.str("NONE");
                            return args.out(adder(object).add(string, "keybind", string1, string1));
                        })
                .fn(
                        "section(name: string)",
                        "Adds a heading above the next settings.",
                        (object, args) -> {
                            adder(object).add(args.str(), "section", "");
                            return 0;
                        });
    }

    static void register() {
        Api.event("tick", "", "Runs 20 times a second. Do game logic here.", null);
        Api.event("frame", "", "Runs every frame before the game draws.", null);
        Api.event("hud", "width: number, height: number", "Runs when the HUD draws. Use draw.* here.", null);
        Api.event("world", "", "Runs when the world draws. Use draw3d.* here.", null);
        Api.event("enable", "", "Runs when the module turns on.", null);
        Api.event("disable", "", "Runs when the module turns off.", null);
        Api.event("unload", "", "Runs when the script stops or reloads.", null);
        Api.event("key", "key: string, down: boolean", "Runs when you press or release a key in the game.", null);
        Api.event("attack", "target: Entity", "Runs just before you hit something.", null);
        Api.event("chat", "text: string, sender: string?", "Runs when a chat message arrives.", null);
        Api.event("join", "", "Runs when you join a world or server.", null);
        Api.event("leave", "", "Runs when you leave a world or server.", null);
        Api.event("move", "input: MoveInput", "Runs 20 times a second right before you move. Change the input to walk, jump, sneak or sprint without touching the keys.", null);
        Api.event("afterMove", "", "Runs after your movement was sent to the server. Do not hit or place here on servers with an anti cheat.", null);
        Api.event("wear", "player: Entity, options: any", "Only for modes. Runs in every world frame for the player who wears it, with the size, color and other settings of the module as options for draw3d.attach.", null);
        Api.event("kill", "entity: Entity, mine: boolean", "Runs when something near you dies, and if you did it.", null);
        Api.event("damage", "entity: Entity, amount: number", "Runs when something near you loses health. Also for you.", null);
        Api.event("jump", "pos: vector", "Runs when you jump.", null);
        Api.event("land", "pos: vector, height: number", "Runs when you land, with how far you fell.", null);
        Api.event("packetSend", "packet: Packet", "Runs before a packet is sent. Return false to stop it.", Perm.PACKETS);
        Api.event("packetReceive", "packet: Packet", "Runs after a packet arrives. Use packets.block to stop one.", Perm.PACKETS);
        Types.Type type =
                Types.add("Module", ScriptModule.class, "A module made by your script. It shows in the menu and saves in configs.")
                        .prop(
                                "name",
                                "string",
                                "Its name.",
                                object -> ((ScriptModule) object).getName())
                        .prop(
                                "category",
                                "string",
                                "Its category.",
                                object -> ((ScriptModule) object).getCategory())
                        .prop(
                                "enabled",
                                "boolean",
                                "If it is on.",
                                object -> ((ScriptModule) object).isOn(),
                                (object, args) -> ((ScriptModule) object).setEnabled(args.bool()))
                        .fn(
                                "on(event: string, fn: (...any) -> any): Connection",
                                "Runs a function on an event while the module is on.",
                                (object, args) -> listen(args, (ScriptModule) object))
                        .fn(
                                "hud(width: number, height: number, draw: (width: number, height: number) -> ())",
                                "Adds a HUD box that can be dragged in the HUD editor. Draw from 0, 0. It shows while the module is on.",
                                (object, args) -> {
                                    float f = args.f();
                                    float g = args.f();
                                    if (!(f < 1.0F)
                                            && !(g < 1.0F)
                                            && !(f > 2000.0F)
                                            && !(g > 2000.0F)) {
                                        ScriptHud.add(
                                                Script.current(),
                                                (ScriptModule) object,
                                                f,
                                                g,
                                                args.L.ref(args.fn()));
                                        return 0;
                                    } else {
                                        throw new LuaError("The HUD size should be 1 to 2000");
                                    }
                                })
                        .fn(
                                "resize(width: number, height: number)",
                                "Changes the size of the module's HUD box.",
                                (object, args) -> {
                                    ScriptHud.resize((ScriptModule) object, args.f(), args.f());
                                    return 0;
                                });
        settings(type);
        LibGfx.wear(type);
        Types.Type type1 =
                Types.add("Mode", Mode.class, "Your own mode in a module that is already in Clarity. It shows in the mode list of that module. While it is picked the code of the built in modes is off and yours runs. Its settings only show while it is picked.")
                        .prop("name", "string", "Its name.", object -> ((Mode) object).name)
                        .prop("module", "string", "The module it is in.", object -> ((Mode) object).module)
                        .prop("active", "boolean", "If the module is on and this mode is picked.", object -> ((Mode) object).live())
                        .fn("on(event: string, fn: (...any) -> any): Connection", "Runs a function on an event while the mode is active. It has every event of a module, and wear for things you wear.", (object, args) -> listen(args, (Mode) object))
                        .fn(
                                "get(setting: string): any",
                                "Reads another setting of the module, like Scale.",
                                (object, args) -> {
                                    String string = ((Mode) object).module;
                                    String string1 = args.str();
                                    if (ConfigSchema.isSecret(string, string1)) {
                                        String string2 = String.valueOf(string1);
                                        throw new LuaError(string2 + " is private");
                                    } else {
                                        return args.out(value(string, string1));
                                    }
                                })
                        .fn(
                                "hide(...: string)",
                                "Hides settings of the module in the menu while this mode is picked. Use it for the ones your mode does not need.",
                                (object, args) -> {
                                    Mode mode = (Mode) object;

                                    while (args.more()) {
                                        String string = args.str();
                                        if (!string.equals(mode.setting)) {
                                            mode.hidden.add(string);
                                        }
                                    }

                                    return 0;
                                })
                        .fn(
                                "pick()",
                                "Picks this mode.",
                                Perm.MODULES,
                                (object, args) -> {
                                    Mode mode = (Mode) object;
                                    store().setValue(mode.module, mode.setting, mode.name);
                                    return 0;
                                });
        settings(type1);
        LibGfx.wear(type1);
        Types.add("Setting", ScriptModule.Setting.class, "A setting of your module. It saves in configs.")
                .prop(
                        "value",
                        "any",
                        "What it is set to now. Colors are text like \"#FF8800\".",
                        object -> ((ScriptModule.Setting) object).get(),
                        (object, args) -> ((ScriptModule.Setting) object).set(args))
                .prop("name", "string", "Its name.", object -> ((ScriptModule.Setting) object).key)
                .fn(
                        "showIf(other: Setting, value: any): Setting",
                        "Only shows it in the menu when another setting has this value.",
                        (object, args) -> {
                            ScriptModule.Setting setting = (ScriptModule.Setting) object;
                            if (args.L.toUserData(args.at) instanceof ScriptModule.Setting setting1
                                    && setting1.module == setting.module) {
                                args.at++;
                                Object object1 = args.any();
                                if (object1 == null) {
                                    throw new LuaError("The value is missing");
                                }

                                ScriptModule.showIf(setting, setting1.key, object1);
                                return args.out(setting);
                            } else {
                                throw new LuaError("The first argument should be a setting of the same module");
                            }
                        });
        Types.add("Connection", LibCore.Link.class, "A running event handler.")
                .fn(
                        "disconnect()",
                        "Stops it.",
                        (object, args) -> {
                            LibCore.Link link = (LibCore.Link) object;
                            if (link.script == Script.current()) {
                                link.script.off(link.handler);
                            }

                            return 0;
                        });
        Types.add("Timer", LibCore.Stop.class, "A running timer.")
                .fn(
                        "cancel()",
                        "Stops it.",
                        (object, args) -> {
                            ((LibCore.Stop) object).run.run();
                            return 0;
                        });
        Types.add("BuiltinModule", LibCore.Other.class, "Any module in Clarity, also from other scripts.")
                .prop("name", "string", "Its name.", object -> ((LibCore.Other) object).name)
                .prop(
                        "category",
                        "string",
                        "Its category.",
                        object -> ((LibCore.Other) object).need().getCategory())
                .prop(
                        "enabled",
                        "boolean",
                        "If it is on. Changing it needs the modules permission.",
                        object -> ((LibCore.Other) object).need().isOn(),
                        (object, args) -> {
                            Script.current().need(Perm.MODULES);
                            guard((LibCore.Other) object).setEnabled(args.bool());
                        })
                .fn(
                        "get(setting: string): any",
                        "Reads one of its settings.",
                        (object, args) -> {
                            String string = ((LibCore.Other) object).name;
                            String string1 = args.str();
                            if (ConfigSchema.isSecret(string, string1)) {
                                String string2 = String.valueOf(string1);
                                throw new LuaError(string2 + " is private");
                            } else {
                                return args.out(value(string, string1));
                            }
                        })
                .fn(
                        "set(setting: string, value: any)",
                        "Changes one of its settings.",
                        Perm.MODULES,
                        (object, args) -> {
                            String string = guard((LibCore.Other) object).getName();
                            String string1 = args.str();
                            if (ConfigSchema.isSecret(string, string1)) {
                                String string2 = String.valueOf(string1);
                                throw new LuaError(string2 + " is private");
                            } else {
                                GuiData.Module module =
                                        (GuiData.Module) GuiData.get().modules.get(string);
                                if (module != null
                                        && !module.settings.stream()
                                                .noneMatch(
                                                        setting -> setting.name.equals(string1))) {
                                    store().setValue(string, string1, plain(args.any()));
                                    return 0;
                                } else {
                                    String string4 = String.valueOf(string1);
                                    String string3 = String.valueOf(string);
                                    throw new LuaError(string3 + " has no setting called " + string4);
                                }
                            }
                        })
                .fn(
                        "addMode(name: string, options: {setting: string?, keep: boolean?}?): Mode",
                        "Adds your own mode to this module. It goes into its main mode setting, or the one you name. With keep the built in code stays on next to yours. This works in every module with a mode list, like Hats, Sky Shaders, Kill Effect, Speed, Fly and Kill Aura.",
                        (object, args) -> {
                            String string = args.str();
                            Map<String, Object> map = args.opts();
                            return args.out(
                                    Modes.add(
                                            Script.current(),
                                            ((LibCore.Other) object).name,
                                            string,
                                            map.get("setting") instanceof String string1
                                                    ? string1
                                                    : null,
                                            Boolean.TRUE.equals(map.get("keep"))));
                        })
                .fn(
                        "settings(): {{name: string, type: string, value: any}}",
                        "Lists its settings.",
                        (object, args) -> args.out(settings(((LibCore.Other) object).name)));
        Api.lib("clarity", "Your script and the modules it makes.");
        Api.fn(
                "clarity",
                "module(name: string, category: string, description: string?): Module",
                "Makes a new module. A new category name makes a new category.",
                args ->
                        args.out(
                                ScriptModule.create(
                                        Script.current(), args.str(), args.str(), args.str(""))));
        Api.fn("clarity", "on(event: string, fn: (...any) -> any): Connection", "Runs a function on an event for as long as the script runs.", args -> listen(args, null));
        Api.fn(
                "clarity",
                "notify(title: string, text: string?)",
                "Shows a notification.",
                args -> {
                    Notifications.push(args.str(), args.str(""), true);
                    return 0;
                });
        Api.fn(
                "clarity",
                "version(): string",
                "The Minecraft version.",
                args -> args.out(SharedConstants.getCurrentVersion().name()));
        Api.fn(
                "clarity",
                "stop()",
                "Stops this script.",
                args -> {
                    Script.current().later();
                    return 0;
                });
        Api.fn(
                "clarity",
                "can(permission: string): boolean",
                "If you allowed this permission.",
                args -> {
                    Perm perm = Perm.of(args.str());
                    return args.out(perm != null && Script.current().allowed(perm));
                });
        Api.lib("task", "Waiting and timers.");
        ((List) Api.FNS.get("task"))
                .add(
                        new Api.Entry(
                                "task",
                                "wait(seconds: number?): number",
                                "Waits without freezing the game. Works in task.spawn and in the main part of the script.",
                                null,
                                args -> {
                                    Script.current().sleep(args.L, args.num(0.0));
                                    return args.L.yield(0);
                                },
                                true));
        Api.fn(
                "task",
                "spawn(fn: (...any) -> (), ...any)",
                "Runs a function on the side. It can use task.wait.",
                args -> {
                    int i = args.fn();
                    Script.current().spawn(args.L, i, 0.0, args.L.top() - i);
                    return 0;
                });
        Api.fn(
                "task",
                "delay(seconds: number, fn: () -> ()): Timer",
                "Runs a function once after some time.",
                args -> {
                    double d = args.num();
                    return args.out(
                            new LibCore.Stop(
                                    (Runnable)
                                            Script.current()
                                                    .timer(args.L, args.fn(), d, false, null)));
                });
        Api.fn(
                "task",
                "every(seconds: number, fn: () -> ()): Timer",
                "Runs a function again and again.",
                args -> {
                    double d = args.num();
                    return args.out(
                            new LibCore.Stop(
                                    (Runnable)
                                            Script.current()
                                                    .timer(args.L, args.fn(), d, true, null)));
                });
        Api.lib("modules", "Every module in Clarity.");
        Api.fn(
                "modules",
                "get(name: string): BuiltinModule?",
                "Finds a module by name.",
                args -> {
                    String string = args.str();

                    for (ModuleBase moduleBase : ModuleRegistry.all()) {
                        if (moduleBase.getName().equalsIgnoreCase(string)) {
                            return args.out(new LibCore.Other(moduleBase.getName()));
                        }
                    }

                    return args.out(null);
                });
        Api.fn(
                "modules",
                "list(category: string?): {string}",
                "Lists module names.",
                args -> {
                    String string = args.str(null);
                    ArrayList<String> arrayList = new ArrayList<>();

                    for (ModuleBase moduleBase : ModuleRegistry.all()) {
                        if (string == null || moduleBase.getCategory().equalsIgnoreCase(string)) {
                            arrayList.add(moduleBase.getName());
                        }
                    }

                    return args.out(arrayList);
                });
        Api.lib("storage", "Saves data for this script between restarts.");
        Api.fn(
                "storage",
                "get(key: string, default: any?): any",
                "Reads saved data.",
                args -> {
                    String string = args.str();
                    Object object = Storage.of(Script.current()).get(string);
                    if (object != null) {
                        return args.out(object);
                    }

                    if (!args.has()) {
                        return args.out(null);
                    }

                    args.L.pushValue(args.at);
                    return 1;
                });
        Api.fn(
                "storage",
                "set(key: string, value: any)",
                "Saves text, numbers, true, false or tables.",
                args -> {
                    Storage.of(Script.current()).set(args.str(), Lua.json(args.any()));
                    return 0;
                });
        Api.lib("json", "Turns tables into text and back.");
        Api.fn("json", "encode(value: any): string", "Turns a value into JSON text.", args -> args.out(Lua.json(args.any()).toString()));
        Api.fn(
                "json",
                "decode(text: string): any",
                "Turns JSON text into a value.",
                args -> {
                    String string = args.str();

                    try {
                        return args.out(Lua.unjson(JsonParser.parseString(string)));
                    } catch (JsonParseException
                            | IllegalStateException
                            | StackOverflowError jsonParseException) {
                        throw new LuaError("That is not valid JSON");
                    }
                });
        Api.lib("color", "Makes colors. A color can also be text like \"#FF8800\" or \"#FF880080\".");
        Api.fn(
                "color",
                "rgb(r: number, g: number, b: number, a: number?): number",
                "Red, green and blue from 0 to 255. Alpha from 0 to 1.",
                args ->
                        args.out(
                                Colors.lua(
                                        Colors.rgba(
                                                args.num(),
                                                args.num(),
                                                args.num(),
                                                args.num(1.0)))));
        Api.fn(
                "color",
                "hsv(h: number, s: number, v: number, a: number?): number",
                "Hue, saturation and brightness from 0 to 1.",
                args ->
                        args.out(
                                Colors.lua(
                                        Colors.hsv(
                                                args.num(),
                                                args.num(),
                                                args.num(),
                                                args.num(1.0)))));
        Api.fn(
                "color",
                "mix(from: Color, to: Color, amount: number): number",
                "Blends two colors.",
                args -> args.out(Colors.lua(Colors.mix(args.color(), args.color(), args.num()))));
        Api.fn(
                "color",
                "alpha(color: Color, a: number): number",
                "The same color with another alpha from 0 to 1.",
                args -> args.out(Colors.lua(Colors.alpha(args.color(), args.num()))));
        Api.fn(
                "color",
                "accent(): number",
                "The first theme color.",
                args -> args.out(Colors.lua(ThemeColors.getAccentArgb())));
        Api.fn(
                "color",
                "accent2(): number",
                "The second theme color.",
                args -> args.out(Colors.lua(ThemeColors.getAccent2Argb())));
        Api.fn(
                "color",
                "surface(): number",
                "The theme's panel color.",
                args -> args.out(Colors.lua(0xFF000000 | ThemeColors.getSurfaceRgb())));
        Api.fn(
                "color",
                "text(): number",
                "The theme's text color.",
                args -> args.out(Colors.lua(0xFF000000 | ThemeColors.getTextRgb())));
        Api.fn(
                "color",
                "muted(): number",
                "The theme's quiet text color.",
                args -> args.out(Colors.lua(0xFF000000 | ThemeColors.getMutedRgb())));
    }

    private static List<String> options(Args args) {
        if (args.any() instanceof List list && !list.isEmpty() && list.size() <= 200) {
            ArrayList<String> arrayList = new ArrayList<>();

            for (Object object : list) {
                arrayList.add(String.valueOf(object));
            }

            return arrayList;
        } else {
            throw new LuaError("The options should be a list like {\"A\", \"B\"}");
        }
    }

    private static ModuleBase guard(LibCore.Other other) {
        if (HANDS_OFF.contains(other.name)) {
            String string = String.valueOf(other.name);
            throw new LuaError("Scripts cannot change " + string);
        } else {
            return other.need();
        }
    }

    static Object value(String string, String string1) {
        Object object = store().value(string, string1);
        if (object != null) {
            return object;
        }

        GuiData.Module module = (GuiData.Module) GuiData.get().modules.get(string);
        if (module != null) {
            for (GuiData.Setting setting : module.settings) {
                if (setting.name.equals(string1)) {
                    return setting.type.equals("section") ? null : setting.defaultValue();
                }
            }
        }

        return null;
    }

    static List<LinkedHashMap<String, Object>> settings(String string) {
        ArrayList<LinkedHashMap<String, Object>> arrayList = new ArrayList<>();
        GuiData.Module module = (GuiData.Module) GuiData.get().modules.get(string);
        if (module == null) {
            return arrayList;
        }

        for (GuiData.Setting setting : module.settings) {
            if (!setting.type.equals("section")) {
                LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
                linkedHashMap.put("name", setting.name);
                linkedHashMap.put("type", setting.type);
                linkedHashMap.put(
                        "value",
                        ConfigSchema.isSecret(string, setting.name)
                                ? "(private)"
                                : value(string, setting.name));
                if (setting.type.equals("select") || setting.type.equals("multiselect")) {
                    linkedHashMap.put("options", new ArrayList<>(setting.options()));
                }

                if (setting.type.equals("range")) {
                    linkedHashMap.put("min", setting.num(0, 0.0));
                    linkedHashMap.put("max", setting.num(1, 0.0));
                }

                arrayList.add(linkedHashMap);
            }
        }

        return arrayList;
    }

    private interface Adder {
        ScriptModule.Setting add(String string, String string1, Object object, Object... object1);
    }

    record Link(Script script, Script.Handler handler) {
        @Override
        public String toString() {
            String string = String.valueOf(this.handler.event);
            return "Connection(" + string + ")";
        }

    }

    record Other(String name) {
        ModuleBase need() {
            ModuleBase moduleBase = ModuleRegistry.get(this.name);
            if (moduleBase == null) {
                String string = String.valueOf(this.name);
                throw new LuaError(string + " is not loaded anymore");
            } else {
                return moduleBase;
            }
        }

        @Override
        public String toString() {
            String string = String.valueOf(this.name);
            return "Module(" + string + ")";
        }

    }

    record Stop(Runnable run) {
        @Override
        public String toString() {
            return "Timer";
        }

    }
}
