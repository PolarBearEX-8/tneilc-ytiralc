package dev.clarity.script;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import need.clarity.lib.luau.LuaError;
import need.clarity.lib.luau.LuaState;
import need.clarity.lib.luau.LuaType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

final class Args {
    final LuaState L;
    int at;

    Args(LuaState luaState, int i) {
        this.L = luaState;
        this.at = i;
    }

    boolean more() {
        return this.at <= this.L.top() && !this.L.isNil(this.at);
    }

    boolean has() {
        return this.at <= this.L.top();
    }

    LuaError bad(String string) {
        int i = this.at;
        String string3 = String.valueOf(this.L.typeName(this.at));
        String string2 = String.valueOf(string);
        String string1 = String.valueOf(i);
        return new LuaError("Argument " + string1 + " should be " + string2 + ", got " + string3);
    }

    double num() {
        if (this.L.isNumber(this.at) && this.L.type(this.at) == LuaType.NUMBER) {
            double d = this.L.toNumber(this.at++);
            if (!Double.isFinite(d)) {
                this.at--;
                throw this.bad("a normal number");
            } else {
                return d;
            }
        } else {
            throw this.bad("a number");
        }
    }

    double num(double d) {
        if (!this.more()) {
            this.at++;
            return d;
        } else {
            return this.num();
        }
    }

    float f() {
        return (float) this.num();
    }

    float f(double d) {
        return (float) this.num(d);
    }

    int i() {
        return (int) Math.floor(this.num());
    }

    int i(int i) {
        return (int) Math.floor(this.num(i));
    }

    String str() {
        LuaType luaType = this.L.type(this.at);
        if (luaType != LuaType.STRING && luaType != LuaType.NUMBER) {
            throw this.bad("text");
        } else {
            return this.L.toString(this.at++);
        }
    }

    String str(String string) {
        if (!this.more()) {
            this.at++;
            return string;
        } else {
            return this.str();
        }
    }

    String show() {
        return this.L.toStringRepr(this.at++);
    }

    boolean bool() {
        if (!this.L.isBoolean(this.at)) {
            throw this.bad("true or false");
        } else {
            return this.L.toBoolean(this.at++);
        }
    }

    boolean bool(boolean bl) {
        if (!this.more()) {
            this.at++;
            return bl;
        } else {
            return this.bool();
        }
    }

    int fn() {
        if (!this.L.isFunction(this.at)) {
            throw this.bad("a function");
        } else {
            return this.at++;
        }
    }

    Object any() {
        return this.at > this.L.top() ? null : Lua.read(this.L, this.at++);
    }

    Map<String, Object> opts() {
        if (!this.more()) {
            this.at++;
            return Map.of();
        } else if (!this.L.isTable(this.at)) {
            throw this.bad("a table");
        } else {
            return Lua.read(this.L, this.at++) instanceof Map map ? map : Map.of();
        }
    }

    Vec3 vec() {
        if (this.L.isVector(this.at)) {
            float[] g = this.L.toVector(this.at);
            if (Float.isFinite(g[0]) && Float.isFinite(g[1]) && Float.isFinite(g[2])) {
                this.at++;
                return new Vec3(g[0], g[1], g[2]);
            } else {
                throw this.bad("a normal position");
            }
        } else if (this.L.type(this.at) == LuaType.NUMBER) {
            double f = this.num();
            double d = this.num();
            double e = this.num();
            return new Vec3(f, d, e);
        } else if (this.L.toUserData(this.at) instanceof Types.Ent ent) {
            this.at++;
            return ent.need().position();
        } else {
            throw this.bad("a position");
        }
    }

    BlockPos block() {
        return BlockPos.containing(this.vec());
    }

    Entity entity() {
        if (this.L.toUserData(this.at) instanceof Types.Ent ent) {
            this.at++;
            return ent.need();
        } else {
            throw this.bad("an entity");
        }
    }

    Entity entityOrNull() {
        return this.L.toUserData(this.at) instanceof Types.Ent ent ? ent.get() : null;
    }

    int color() {
        if (this.L.type(this.at) == LuaType.NUMBER) {
            return (int) ((long) this.num());
        }

        if (this.L.type(this.at) == LuaType.STRING) {
            Integer integer = Colors.parse(this.L.toString(this.at));
            if (integer == null) {
                String string = String.valueOf(this.at);
                throw new LuaError("Argument " + string + " is not a color. Use text like \"#FF8800\" or \"#FF880080\"");
            } else {
                this.at++;
                return integer;
            }
        } else {
            throw this.bad("a color");
        }
    }

    int color(int i) {
        if (!this.more()) {
            this.at++;
            return i;
        } else {
            return this.color();
        }
    }

    int out(Object object) {
        Lua.push(this.L, object);
        return 1;
    }
}
