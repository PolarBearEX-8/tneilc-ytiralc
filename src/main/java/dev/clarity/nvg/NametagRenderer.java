package dev.clarity.nvg;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import dev.clarity.clickgui.NvgCanvas;
import dev.clarity.compat.Nums;
import dev.clarity.friends.Friend;
import dev.clarity.friends.FriendManager;
import dev.clarity.friends.Friends;
import dev.clarity.modules.visual.Nametags;
import dev.clarity.util.ClarityRenderUtils;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class NametagRenderer {
    private static final Map<Integer, NametagRenderer.Tag> TAGS = new HashMap<>();
    private static long lastNanos;
    private static final EquipmentSlot[] ARMOR =
            new EquipmentSlot[] {
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
            };

    private NametagRenderer() {}

    public static void draw(long l, NvgCanvas nvgCanvas, Minecraft minecraft, float f, float g) {
        Nametags nametags = Nametags.INSTANCE;
        if (nametags != null
                && nametags.isEnabled()
                && minecraft.level != null
                && minecraft.player != null) {
            long m = System.nanoTime();
            float h =
                    lastNanos == 0L
                            ? 0.016666668F
                            : Math.min(0.1F, (float) (m - lastNanos) / 1.0E9F);
            lastNanos = m;
            float i = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
            Vec3 vec3 = ClarityRenderUtils.getCameraPos();
            float j = nametags.maxDistance();
            ArrayList<NametagRenderer.Pending> arrayList = new ArrayList<>();

            for (Entity entity : minecraft.level.entitiesForRendering()) {
                if (nametags.shows(entity)) {
                    double d = Math.sqrt(entity.distanceToSqr(vec3));
                    if (!(d > j + 8.0F)) {
                        arrayList.add(new NametagRenderer.Pending(entity, d));
                    }
                }
            }

            arrayList.sort(
                    (pending1, pending2) -> Double.compare(pending2.dist(), pending1.dist()));
            String[] strings = McText.faces(nametags.font());
            float t = 30.0F - 24.0F * nametags.smoothness();
            float u = 1.0F - (float) Math.exp(-t * h);

            for (NametagRenderer.Pending pending :
                    (Iterable<NametagRenderer.Pending>) arrayList) {
                Entity entity1 = pending.e();
                LivingEntity livingEntity = (LivingEntity) entity1;
                NametagRenderer.Tag tag =
                        TAGS.computeIfAbsent(
                                entity1.getId(),
                                integer -> {
                                    NametagRenderer.Tag tag1 = new NametagRenderer.Tag();
                                    tag1.hp = tag1.trail = livingEntity.getHealth();
                                    return tag1;
                                });
                boolean bl = pending.dist() <= j;
                boolean bl1 = nametags.throughWalls() || canSee(minecraft, vec3, entity1);
                float k = bl && bl1 ? 1.0F : 0.0F;
                if (nametags.fadeDistance() && bl) {
                    k *= Nums.clamp((j - (float) pending.dist()) / 8.0F, 0.0F, 1.0F);
                }

                tag.alpha = tag.alpha + (k - tag.alpha) * (1.0F - (float) Math.exp(-14.0F * h));
                tag.seen = m;
                float n = livingEntity.getHealth();
                tag.hp = tag.hp + (n - tag.hp) * u;
                if (n >= tag.trail) {
                    tag.trail = n;
                    tag.trailHold = 0.0F;
                } else if (tag.trailHold < 0.35F) {
                    tag.trailHold += h;
                } else {
                    tag.trail = tag.trail + (n - tag.trail) * (1.0F - (float) Math.exp(-5.0F * h));
                }

                if (!(tag.alpha < 0.01F)) {
                    double e = Mth.lerp(i, entity1.xOld, entity1.getX());
                    double o =
                            Mth.lerp(i, entity1.yOld, entity1.getY())
                                    + entity1.getBbHeight()
                                    + nametags.yOffset()
                                    + (entity1.isCrouching() ? -0.2 : 0.0);
                    double p = Mth.lerp(i, entity1.zOld, entity1.getZ());

                    Vec3 vec31;
                    try {
                        vec31 = minecraft.gameRenderer.projectPointToScreen(new Vec3(e, o, p));
                    } catch (Throwable throwable) {
                        continue;
                    }

                    if (vec31 != null
                            && !(vec31.z <= 0.0)
                            && !(vec31.z >= 1.0)
                            && Double.isFinite(vec31.x)
                            && Double.isFinite(vec31.y)) {
                        float q = (float) ((vec31.x * 0.5 + 0.5) * f);
                        float r = (float) ((1.0 - (vec31.y * 0.5 + 0.5)) * g);
                        if (!(q < -200.0F)
                                && !(q > f + 200.0F)
                                && !(r < -200.0F)
                                && !(r > g + 200.0F)) {
                            float s = nametags.scale();
                            if ("Distance".equals(nametags.sizeMode())) {
                                s *=
                                        Nums.clamp(
                                                10.0F / (float) Math.max(1.0, pending.dist()),
                                                nametags.minScale(),
                                                1.25F);
                            }

                            drawTag(
                                    l,
                                    nvgCanvas,
                                    minecraft,
                                    nametags,
                                    strings,
                                    livingEntity,
                                    tag,
                                    q,
                                    r,
                                    s,
                                    (float) pending.dist());
                        }
                    }
                }
            }

            Iterator<Map.Entry<Integer, NametagRenderer.Tag>> iterator = TAGS.entrySet().iterator();

            while (iterator.hasNext()) {
                if (m - ((NametagRenderer.Tag) (iterator.next()).getValue()).seen
                        > 1000000000L) {
                    iterator.remove();
                }
            }
        } else {
            TAGS.clear();
        }
    }

    private static boolean canSee(Minecraft minecraft, Vec3 vec3, Entity entity) {
        try {
            Vec3 vec31 = new Vec3(entity.getX(), entity.getEyeY(), entity.getZ());
            BlockHitResult blockHitResult =
                    minecraft.level.clip(
                            new ClipContext(
                                    vec3, vec31, Block.COLLIDER, Fluid.NONE, minecraft.player));
            return blockHitResult == null || blockHitResult.getType() == Type.MISS;
        } catch (Throwable throwable) {
            return true;
        }
    }

    private static void drawTag(
            long l,
            NvgCanvas nvgCanvas,
            Minecraft minecraft,
            Nametags nametags,
            String[] strings,
            LivingEntity livingEntity,
            NametagRenderer.Tag tag,
            float f,
            float g,
            float h,
            float i) {
        float j = tag.alpha;
        String string = nametags.style();
        boolean bl = "Minimal".equals(string);
        boolean bl1 = "Classic".equals(string);
        boolean bl2 = "Glass".equals(string);
        int k = ThemeColors.getAccentRgb();
        int m =
                nametags.themeColors()
                        ? ThemeColors.getTextRgb()
                        : ThemeColors.resolveRgb(nametags.textColor(), 15592944, false) & 16777215;
        int n =
                nametags.themeColors()
                        ? ThemeColors.getSurfaceRgb()
                        : ThemeColors.resolveRgb(nametags.bgColor(), 1119260, false) & 16777215;
        int o = mix(m, n, 0.42F);
        if (bl1) {
            m = 16777215;
            n = 0;
            o = 11184810;
        }

        float p = 9.0F * h;
        float q = 7.0F * h;
        float r = (bl ? 2.0F : 6.0F) * h;
        float s = (bl ? 1.0F : 3.5F) * h;
        List list = nameRuns(nametags, livingEntity, m);
        Friend friend = livingEntity instanceof Player ? Friends.of(livingEntity) : null;
        String string1 = friend != null && nametags.friendMark() ? "★ " : "";
        int t = friend != null ? friendColour(friend, k) : k;
        String string2 = nametags.healthMode();
        boolean bl3 = string2.contains("Bar");
        boolean bl4 = string2.contains("Number") || "Hearts".equals(string2);
        float u = Math.max(1.0F, livingEntity.getMaxHealth());
        float v = nametags.absorption() ? livingEntity.getAbsorptionAmount() : 0.0F;
        String string3 = bl4 ? hpText(nametags, tag.hp + v, u, string2) : "";
        int w = healthRgb(nametags, tag.hp / u, k);
        String string4 = "";
        if (livingEntity instanceof Player player) {
            PlayerInfo playerInfo =
                    minecraft.getConnection() == null
                            ? null
                            : minecraft.getConnection().getPlayerInfo(player.getUUID());
            if (nametags.gamemode() && playerInfo != null && playerInfo.getGameMode() != null) {
                String string6 = String.valueOf(gm(playerInfo.getGameMode().name()));
                String string5 = String.valueOf(string4);
                string4 = string5 + string6 + " ";
            }

            if (nametags.ping() && playerInfo != null && !minecraft.isLocalServer()) {
                String string8 = String.valueOf(playerInfo.getLatency());
                String string7 = String.valueOf(string4);
                string4 = string7 + string8 + "ms ";
            }
        }

        if (nametags.distance() && livingEntity != minecraft.player) {
            String string10 =
                    String.valueOf(
                            String.format(Locale.ROOT, i < 10.0F ? "%.1fm" : "%.0fm", i));
            String string9 = String.valueOf(string4);
            string4 = string9 + string10;
        }

        string4 = string4.trim();
        float cf =
                string1.isEmpty() ? 0.0F : ClarityDraw.textWidth(l, strings[2], p, 0.0F, string1);
        float cg = McText.width(l, strings, p, list);
        float x =
                string3.isEmpty()
                        ? 0.0F
                        : ClarityDraw.textWidth(l, strings[2], p, 0.0F, string3) + 4.0F * h;
        float y =
                string4.isEmpty()
                        ? 0.0F
                        : ClarityDraw.textWidth(l, strings[1], q, 0.0F, string4) + 5.0F * h;
        float z = cf + cg + x + y;
        float ba = bl3 ? (bl ? 1.6F : 2.6F) * h : 0.0F;
        float bb = bl3 ? 2.6F * h : 0.0F;
        float bc = Math.max(z, bl3 ? 46.0F * h : 0.0F) + r * 2.0F;
        float bd = s * 2.0F + p * 1.05F + bb + ba;
        float be = f - bc / 2.0F;
        float bf = g - bd;
        if (!bl) {
            float bg = bl1 ? 0.0F : nametags.radius() * h;
            float bh = nametags.bgOpacity() * (bl1 ? 0.35F : 1.0F) * j;
            if (!bl1) {
                ClarityDraw.fillRRect(l, be, bf + 1.2F * h, bc, bd, bg, argb(0, 0.25F * j));
            }

            ClarityDraw.fillRRect(
                    l,
                    be,
                    bf,
                    bc,
                    bd,
                    bg,
                    argb(bl2 ? mix(n, 16777215, 0.08F) : n, bl2 ? bh * 0.55F : bh));
            HudFx.panel(l, "Nametags", be, bf, bc, bd, bg, j);
            if (nametags.border() && !bl1) {
                ClarityDraw.strokeRRect(
                        l,
                        be,
                        bf,
                        bc,
                        bd,
                        bg,
                        Math.max(0.6F, 0.8F * h),
                        argb(
                                bl2 ? 16777215 : mix(ThemeColors.getBorderRgb(), k, 0.15F),
                                (bl2 ? 0.22F : 0.85F) * j));
            }

            if (nametags.accentLine() && !bl1 && !bl2) {
                float bi = Math.min(bc - bg * 2.0F, bc * 0.55F);
                ClarityDraw.fillRRect(
                        l,
                        f - bi / 2.0F,
                        bf,
                        bi,
                        Math.max(1.0F, 1.2F * h),
                        1.0F,
                        argb(friend != null ? t : k, 0.9F * j));
            }
        }

        float ch = bf + s + p * 0.55F;
        float ci = be + r;
        boolean bl6 = nametags.textShadow() || bl || bl1;
        if (!string1.isEmpty()) {
            ClarityDraw.text(l, strings[2], p, 0.0F, argb(t, j), 17, ci, ch, string1);
            ci += cf;
        }

        ci = McText.draw(l, strings, p, list, ci, ch, j, bl6, null);
        if (!string3.isEmpty()) {
            ci += 4.0F * h;
            ClarityDraw.text(l, strings[2], p, 0.0F, argb(w, j), 17, ci, ch, string3);
        }

        if (!string4.isEmpty()) {
            ClarityDraw.text(
                    l, strings[1], q, 0.0F, argb(o, j), 20, be + bc - r, ch + 0.4F * h, string4);
        }

        if (bl3) {
            float bj = be + r;
            float bk = bc - r * 2.0F;
            float bm = ch + p * 0.5F + bb - ba * 0.2F;
            float bn = ba / 2.0F;
            ClarityDraw.fillRRect(
                    l, bj, bm, bk, ba, bn, argb(mix(n, m, 0.14F), (bl ? 0.6F : 0.9F) * j));
            float bo = u + v;
            float bp = Nums.clamp(tag.trail / bo, 0.0F, 1.0F);
            float bq = Nums.clamp(tag.hp / bo, 0.0F, 1.0F);
            float br = Nums.clamp(v / bo, 0.0F, 1.0F);
            if (nametags.damageTrail() && bp > bq + 0.002F) {
                ClarityDraw.fillRRect(l, bj, bm, bk * bp, ba, bn, argb(16777215, 0.55F * j));
            }

            if (bq > 0.002F) {
                ClarityDraw.fillRRect(l, bj, bm, Math.max(ba, bk * bq), ba, bn, argb(w, j));
            }

            if (br > 0.002F) {
                ClarityDraw.fillRRect(
                        l, bj + bk * bq, bm, Math.max(ba, bk * br), ba, bn, argb(16106818, j));
            }
        }

        if ((nametags.armor() || nametags.heldItems()) && j > 0.9F) {
            ArrayList<ItemStack> arrayList1 = new ArrayList<>();
            if (nametags.heldItems()) {
                arrayList1.add(livingEntity.getMainHandItem());
            }

            if (nametags.armor()) {
                for (EquipmentSlot equipmentSlot : ARMOR) {
                    arrayList1.add(livingEntity.getItemBySlot(equipmentSlot));
                }
            }

            if (nametags.heldItems()) {
                arrayList1.add(livingEntity.getOffhandItem());
            }

            arrayList1.removeIf(ItemStack::isEmpty);
            if (!arrayList1.isEmpty()) {
                String string12 = nametags.durability();
                boolean bl7 = string12.contains("Bar");
                boolean bl8 = string12.contains("Percent");
                boolean bl9 = string12.contains("Number");
                boolean bl10 = bl8 || bl9;
                float cj = 12.0F * h;
                float ck = Math.max(4.5F, q * 0.74F);
                float bs = (!bl10 && !nametags.enchants() ? 1.5F : 4.0F) * h;
                boolean bl5 = false;
                ArrayList<List<String[]>> arrayList = new ArrayList<>();
                int bt = 0;

                for (ItemStack itemStack : (Iterable<ItemStack>) arrayList1) {
                    if (itemStack.isDamageableItem() && itemStack.getMaxDamage() > 0) {
                        bl5 = true;
                    }

                    List<String[]> list1 =
                            nametags.enchants()
                                    ? enchantLines(itemStack, nametags.maxEnchants())
                                    : List.of();
                    arrayList.add(list1);
                    bt = Math.max(bt, list1.size());
                }

                float cl = !bl5 ? 0.0F : (bl7 ? 2.4F * h : 0.0F) + (bl10 ? ck * 1.15F : 0.0F);
                float cm = ck * 1.05F;
                float cn = arrayList1.size() * cj + (arrayList1.size() - 1) * bs;
                float bu = f - cn / 2.0F;
                float bv = bf - cj - cl - 2.0F * h;

                for (int bw = 0; bw < arrayList1.size(); bw++) {
                    ItemStack itemStack1 = (ItemStack) arrayList1.get(bw);
                    nvgCanvas.recordStack(itemStack1, null, bu, bv, cj, 0);
                    if (itemStack1.isDamageableItem() && itemStack1.getMaxDamage() > 0) {
                        int bx = itemStack1.getMaxDamage();
                        int by = Math.max(0, bx - itemStack1.getDamageValue());
                        float bz = Nums.clamp((float) by / bx, 0.0F, 1.0F);
                        int ca = healthRgb(nametags, bz, k);
                        float cb = bv + cj + 0.6F * h;
                        if (bl7) {
                            float cc = cj * 0.78F;
                            float cd = bu + (cj - cc) / 2.0F;
                            float ce = Math.max(1.0F, 1.2F * h);
                            ClarityDraw.fillRRect(l, cd, cb, cc, ce, ce / 2.0F, argb(0, 0.55F * j));
                            ClarityDraw.fillRRect(
                                    l, cd, cb, Math.max(ce, cc * bz), ce, ce / 2.0F, argb(ca, j));
                            cb += 2.4F * h - 0.6F * h;
                        }

                        if (bl10) {
                            String string14;
                            if (bl9) {
                                string14 = String.valueOf(by);
                            } else {
                                String string11 = String.valueOf(Math.round(bz * 100.0F));
                                string14 = string11 + "%";
                            }

                            String string13 = string14;
                            if (bl6) {
                                ClarityDraw.text(
                                        l,
                                        strings[2],
                                        ck,
                                        0.0F,
                                        argb(0, 0.6F * j),
                                        10,
                                        bu + cj / 2.0F + 0.5F * h,
                                        cb + 0.5F * h,
                                        string13);
                            }

                            ClarityDraw.text(
                                    l,
                                    strings[2],
                                    ck,
                                    0.0F,
                                    argb(ca, j),
                                    10,
                                    bu + cj / 2.0F,
                                    cb,
                                    string13);
                        }
                    }

                    List<String[]> list2 = arrayList.get(bw);

                    for (int co = 0; co < list2.size(); co++) {
                        String[] strings1 = (String[]) list2.get(co);
                        float cp = bv - 0.8F * h - co * cm;
                        int cq = strings1[1] != null ? 16733525 : mix(13215999, m, 0.25F);
                        if (bl6) {
                            ClarityDraw.text(
                                    l,
                                    strings[2],
                                    ck,
                                    0.0F,
                                    argb(0, 0.6F * j),
                                    34,
                                    bu + cj / 2.0F + 0.5F * h,
                                    cp + 0.5F * h,
                                    strings1[0]);
                        }

                        ClarityDraw.text(
                                l,
                                strings[2],
                                ck,
                                0.0F,
                                argb(cq, j),
                                34,
                                bu + cj / 2.0F,
                                cp,
                                strings1[0]);
                    }

                    bu += cj + bs;
                }
            }
        }
    }

    private static List<String[]> enchantLines(ItemStack itemStack, int i) {
        ArrayList<String[]> arrayList = new ArrayList<>();

        try {
            ItemEnchantments itemEnchantments =
                    (ItemEnchantments) itemStack.get(DataComponents.ENCHANTMENTS);
            if (itemEnchantments == null || itemEnchantments.isEmpty()) {
                itemEnchantments =
                        (ItemEnchantments) itemStack.get(DataComponents.STORED_ENCHANTMENTS);
            }

            if (itemEnchantments == null || itemEnchantments.isEmpty()) {
                return arrayList;
            }

            for (var entry :
                    itemEnchantments.entrySet()) {
                if (arrayList.size() >= i) {
                    break;
                }

                Holder holder = (Holder) entry.getKey();
                int j = entry.getIntValue();
                String string = ((Enchantment) holder.value()).description().getString();
                boolean bl = string.toLowerCase(Locale.ROOT).startsWith("curse");
                int k = 1;

                try {
                    k = ((Enchantment) holder.value()).getMaxLevel();
                } catch (Throwable throwable) {
                }

                String[] strings = new String[2];
                String string3 = abbreviate(string);
                String string2 = String.valueOf(k <= 1 && j <= 1 ? "" : String.valueOf(j));
                String string1 = String.valueOf(string3);
                strings[0] = string1 + string2;
                strings[1] = bl ? "c" : null;
                arrayList.add(strings);
            }
        } catch (Throwable throwable1) {
        }

        return arrayList;
    }

    private static String abbreviate(String string) {
        String string1 = string.replaceFirst("(?i)^curse of ", "").trim();
        String[] strings = string1.split("\\s+");
        if (strings.length >= 2) {
            String string2 = strings[0].length() >= 2 ? strings[0].substring(0, 2) : strings[0];
            String string4 =
                    String.valueOf(Character.toUpperCase(strings[strings.length - 1].charAt(0)));
            String string3 = String.valueOf(string2);
            return string3 + string4;
        } else {
            return string1.length() <= 3 ? string1 : string1.substring(0, 3);
        }
    }

    private static List nameRuns(Nametags nametags, LivingEntity livingEntity, int i) {
        String string = nametags.nameColor();
        if ("Team".equals(string)) {
            try {
                Component component = livingEntity.getDisplayName();
                List list = McText.runs(component, i);
                if (!list.isEmpty()) {
                    return list;
                }
            } catch (Throwable throwable) {
            }
        }
        int j =
                switch (string) {
                    case "Theme" ->
                            ThemeColors.getAccentRgb();
                    case "White" ->
                            16777215;
                    default -> i;
                };
        return McText.runs(Component.literal(livingEntity.getName().getString()), j);
    }

    private static String hpText(Nametags nametags, float f, float g, String string) {
        if ("Hearts".equals(string)) {
            return String.format(Locale.ROOT, "❤ %.1f", f / 2.0F);
        }

        return switch (nametags.healthFormat()) {
            case "Hearts" ->
                    String.format(Locale.ROOT, "%.1f", f / 2.0F);
            case "Percent" -> {
                String string1 = String.valueOf(Math.round(100.0F * f / g));
                yield string1 + "%";
            }
            default ->
                    String.format(
                            Locale.ROOT,
                            !(f >= 10.0F) && f != Math.floor(f) ? "%.1f" : "%.0f",
                            f);
        };
    }

    private static int healthRgb(Nametags nametags, float f, int i) {
        f = Nums.clamp(f, 0.0F, 1.0F);

        return switch (nametags.barColor()) {
            case "Theme" -> i;
            case "Classic" ->
                    f >= 0.8F
                            ? 5635925
                            : (f >= 0.5F ? 16777045 : (f >= 0.25F ? 16755200 : 16733525));
            default -> hsv(f * 0.33F, 0.62F, 0.98F);
        };
    }

    private static int hsv(float f, float g, float h) {
        float i = (f - (float) Math.floor(f)) * 6.0F;
        int j = (int) i;
        float k = i - j;
        float l = h * (1.0F - g);
        float m = h * (1.0F - g * k);
        float n = h * (1.0F - g * (1.0F - k));
        float o;
        float p;
        float q;
        switch (j) {
            case 0:
                o = h;
                p = n;
                q = l;
                break;
            case 1:
                o = m;
                p = h;
                q = l;
                break;
            case 2:
                o = l;
                p = h;
                q = n;
                break;
            case 3:
                o = l;
                p = m;
                q = h;
                break;
            case 4:
                o = n;
                p = l;
                q = h;
                break;
            default:
                o = h;
                p = l;
                q = m;
        }

        return Math.round(o * 255.0F) << 16 | Math.round(p * 255.0F) << 8 | Math.round(q * 255.0F);
    }

    private static int friendColour(Friend friend, int i) {
        try {
            int j = FriendManager.nameColour(friend);
            return j >= 0 ? j & 16777215 : 8188072;
        } catch (Throwable throwable) {
            return i;
        }
    }

    private static String gm(String string) {
        return switch (string) {
            case "CREATIVE" ->
                    "[C]";
            case "SPECTATOR" ->
                    "[SP]";
            case "ADVENTURE" ->
                    "[A]";
            default -> "[S]";
        };
    }

    private static int argb(int i, float f) {
        int j = Math.round(Nums.clamp(f, 0.0F, 1.0F) * 255.0F);
        return j << 24 | i & 16777215;
    }

    private static int mix(int i, int j, float f) {
        int k = i >> 16 & 0xFF;
        int l = i >> 8 & 0xFF;
        int m = i & 0xFF;
        int n = j >> 16 & 0xFF;
        int o = j >> 8 & 0xFF;
        int p = j & 0xFF;
        return Math.round(k + (n - k) * f) << 16
                | Math.round(l + (o - l) * f) << 8
                | Math.round(m + (p - m) * f);
    }

    private static final class Pending {
        final Entity e;
        final double dist;

        Pending(Entity entity, double d) {
            this.e = entity;
            this.dist = d;
        }

        Entity e() {
            return this.e;
        }

        double dist() {
            return this.dist;
        }
    }

    private static final class Tag {
        float alpha;
        float hp;
        float trail;
        float trailHold;
        long seen;
    }
}
