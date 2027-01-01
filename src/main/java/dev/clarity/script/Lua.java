package dev.clarity.script;

import java.util.Set;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import need.clarity.lib.luau.LuaError;
import need.clarity.lib.luau.LuaState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

final class Lua {
    private Lua() {}

    static void push(LuaState luaState, Object object) {
        switch (object) {
            case null:
                luaState.pushNil();
                break;
            case Boolean boolean_:
                luaState.pushBoolean(boolean_);
                break;
            case Number number:
                luaState.pushNumber(number.doubleValue());
                break;
            case String string:
                luaState.pushString(string);
                break;
            case Vec3 vec3:
                luaState.pushVector((float) vec3.x, (float) vec3.y, (float) vec3.z);
                break;
            case Entity entity:
                Types.push(luaState, new Types.Ent(entity));
                break;
            case ItemStack itemStack:
                push(luaState, Types.item(itemStack));
                break;
            case List list:
                luaState.checkStack(4);
                luaState.createTable(list.size(), 0);

                for (int i = 0; i < list.size(); i++) {
                    push(luaState, list.get(i));
                    luaState.rawSetI(-2, i + 1);
                }
                break;
            case Map map:
                luaState.checkStack(4);
                luaState.createTable(0, map.size());

                for (Entry entry : (Set<Map.Entry>) map.entrySet()) {
                    push(luaState, entry.getValue());
                    luaState.rawSetField(-2, String.valueOf(entry.getKey()));
                }
                break;
            default:
                Types.push(luaState, object);
        }
    }

    static Object read(LuaState luaState, int i) {
        return read(luaState, luaState.absIndex(i), 0);
    }

    private static Object read(LuaState luaState, int i, int j) {
        return switch (luaState.type(i)) {
            case BOOLEAN -> luaState.toBoolean(i);
            case NUMBER -> luaState.toNumber(i);
            case STRING -> luaState.toString(i);
            case VECTOR -> {
                float[] f = luaState.toVector(i);
                yield new Vec3(f[0], f[1], f[2]);
            }
            case USERDATA -> luaState.toUserData(i);
            case TABLE -> {
                if (j > 12) {
                    throw new LuaError("The table is nested too deeply");
                }

                luaState.checkStack(6);
                int k = luaState.len(i);
                if (k > 0) {
                    ArrayList arrayList = new ArrayList<>();

                    for (int l = 1; l <= k; l++) {
                        luaState.rawGetI(i, l);
                        arrayList.add(read(luaState, luaState.top(), j + 1));
                        luaState.pop(1);
                    }

                    yield arrayList;
                } else {
                    LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
                    luaState.pushNil();

                    for (; luaState.next(i); luaState.pop(1)) {
                        int m = luaState.top();
                        String string =
                                luaState.isString(m - 1)
                                        ? luaState.toString(m - 1)
                                        : (luaState.isNumber(m - 1)
                                                ? number(luaState.toNumber(m - 1))
                                                : null);
                        if (string != null) {
                            linkedHashMap.put(string, read(luaState, m, j + 1));
                        }
                    }

                    yield linkedHashMap;
                }
            }
            default -> null;
        };
    }

    static String number(double d) {
        return d == Math.rint(d) && Math.abs(d) < 1.0E15
                ? String.valueOf((long) d)
                : String.valueOf(d);
    }

    static JsonElement json(Object object) {
        return (JsonElement)
                (switch (object) {
                    case null -> JsonNull.INSTANCE;
                    case Boolean boolean_ -> new JsonPrimitive(boolean_);
                    case Double double_x when double_x == Math.rint(double_x)
                                    && Math.abs(double_x) < 1.0E15 ->
                            new JsonPrimitive(double_x.longValue());
                    case Double double_ when !Double.isFinite(double_) -> JsonNull.INSTANCE;
                    case Number number -> new JsonPrimitive(number);
                    case String string -> new JsonPrimitive(string);
                    case Vec3 vec3 -> {
                        JsonArray jsonArray = new JsonArray();
                        jsonArray.add(vec3.x);
                        jsonArray.add(vec3.y);
                        jsonArray.add(vec3.z);
                        yield jsonArray;
                    }
                    case List list -> {
                        JsonArray jsonArray1 = new JsonArray();

                        for (Object object1 : list) {
                            jsonArray1.add(json(object1));
                        }

                        yield jsonArray1;
                    }
                    case Map map -> {
                        JsonObject jsonObject = new JsonObject();

                        for (Entry entry : (Set<Map.Entry>) map.entrySet()) {
                            jsonObject.add(String.valueOf(entry.getKey()), json(entry.getValue()));
                        }

                        yield jsonObject;
                    }
                    default -> new JsonPrimitive(String.valueOf(object));
                });
    }

    static Object unjson(JsonElement jsonElement) {
        if (jsonElement == null || jsonElement.isJsonNull()) {
            return null;
        }

        if (jsonElement.isJsonPrimitive()) {
            JsonPrimitive jsonPrimitive = jsonElement.getAsJsonPrimitive();
            return jsonPrimitive.isBoolean()
                    ? jsonPrimitive.getAsBoolean()
                    : (jsonPrimitive.isNumber()
                            ? jsonPrimitive.getAsDouble()
                            : jsonPrimitive.getAsString());
        }

        if (jsonElement.isJsonArray()) {
            ArrayList arrayList = new ArrayList<>();

            for (JsonElement jsonElement1 : jsonElement.getAsJsonArray()) {
                arrayList.add(unjson(jsonElement1));
            }

            return arrayList;
        } else {
            LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();

            for (var entry : jsonElement.getAsJsonObject().entrySet()) {
                linkedHashMap.put((String) entry.getKey(), unjson((JsonElement) entry.getValue()));
            }

            return linkedHashMap;
        }
    }
}
