package dev.clarity.render.gothic.kit;

import java.nio.charset.StandardCharsets;
import java.util.List;
import dev.clarity.render.gothic.kit.GMath.M;
import dev.clarity.render.gothic.kit.GMath.Node;
import dev.clarity.render.gothic.kit.GMath.Q;
import dev.clarity.render.gothic.kit.GMath.V;

public final class GothicDraw {
    public final GothicDraw.Item item;
    public final String mesh;
    public final String part;
    public final String set;
    public final M model;
    public final double glow;
    public final double dissolve;

    GothicDraw(GothicDraw.Item var1, String var2, M var3, double var4, double var6) {
        this.item = var1;
        int var8 = var2.indexOf(47);
        this.mesh = this.set = var2.substring(0, var8);
        this.part = var2.substring(var8 + 1);
        this.model = var3;
        this.glow = var4;
        this.dissolve = var6;
    }

    GothicDraw(String var1, String var2, String var3, M var4, double var5, double var7) {
        this.item = GothicDraw.Item.WEAPON;
        this.mesh = var1;
        this.part = var2;
        this.set = var3;
        this.model = var4;
        this.glow = var5;
        this.dissolve = var7;
    }

    static M scaled(Node var0) {
        return var0.meshScale.x == 1.0 && var0.meshScale.y == 1.0 && var0.meshScale.z == 1.0
                ? var0.world
                : var0.world.mul(M.of(new V(), new Q(), var0.meshScale));
    }

    static void tree(List<GothicDraw> var0, Node var1, GothicDraw.Item var2, double var3, double var5) {
        if (var1.visible) {
            if (var1.mesh != null) {
                var0.add(new GothicDraw(var2, var1.mesh, scaled(var1), var3, var5));
            }

            for (Node var8 : var1.kids) {
                tree(var0, var8, var2, var3, var5);
            }
        }
    }

    public float[] matrix(V var1) {
        float[] var2 = new float[16];

        for (int var3 = 0; var3 < 16; var3++) {
            var2[var3] = (float) this.model.e[var3];
        }

        var2[12] = (float) (this.model.e[12] - var1.x);
        var2[13] = (float) (this.model.e[13] - var1.y);
        var2[14] = (float) (this.model.e[14] - var1.z);
        return var2;
    }

    public enum Item {
        PLAYER,
        AURA,
        TRAIL,
        EMOTE,
        CAR,
        WEAPON;

        private static GothicDraw.Item[] $values() {
            return new GothicDraw.Item[] {PLAYER, AURA, TRAIL, EMOTE, CAR, WEAPON};
        }

    }
}
