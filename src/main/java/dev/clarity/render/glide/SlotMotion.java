package dev.clarity.render.glide;

import java.util.function.Supplier;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import dev.clarity.Clarity;
import dev.clarity.compat.DynamicTexture;
import dev.clarity.compat.Textures;
import dev.clarity.hotbar.HotbarRenderer;
import dev.clarity.modules.visual.CustomInventory;
import dev.clarity.render.GuiItems;
import dev.clarity.render.inventory.InventoryFx;
import dev.clarity.util.AccessorCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;

public final class SlotMotion {
    public static final int OFFHAND = 40;
    public static final int CURSOR = 41;
    private static final int CONT = 42;
    private static final float W = 34.0F;
    private static final float Z = 0.9F;
    private static final float SWAP_AMP = 9.0F;
    private static final float HUD_DOWN = 0.12F;
    private static final long PENDING_NS = 50000000L;
    private static final long STALE_NS = 250000000L;
    private static final int MAX_EVENTS = 96;
    private static final int MAX_FLIGHTS = 64;
    private static final int VIEW_NONE = 0;
    private static final int VIEW_HUD = 1;
    private static final int VIEW_SCREEN = 2;
    private static final Identifier SHADOW_ID =
            Identifier.fromNamespaceAndPath("clarity", "glide-shadow");
    private static boolean shadowReady;
    private static boolean shadowFailed;
    private static int cap;
    private static ItemStack[] ref = new ItemStack[0];
    private static ItemStack[] kind = new ItemStack[0];
    private static Item[] item = new Item[0];
    private static int[] count = new int[0];
    private static boolean[] known = new boolean[0];
    private static float[] posX = new float[0];
    private static float[] posY = new float[0];
    private static boolean[] posOk = new boolean[0];
    private static ItemStack[] cacheRef = new ItemStack[0];
    private static ItemStack[] cacheStack = new ItemStack[0];
    private static int[] cacheLeft = new int[0];
    private static final SlotMotion.Event[] LOSS = new SlotMotion.Event[96];
    private static final SlotMotion.Event[] GAIN = new SlotMotion.Event[96];
    private static int lossN;
    private static int gainN;
    private static final ArrayList<SlotMotion.Flight> FLIGHTS = new ArrayList<>();
    private static final ArrayList<SlotMotion.Flight> POOL = new ArrayList<>();
    private static long frame = Long.MIN_VALUE;
    private static long lastNs;
    private static long hudDrawn = Long.MIN_VALUE;
    private static LocalPlayer owner;
    private static AbstractContainerMenu menu;
    private static int menuPlaces;
    private static int view;
    private static int lastView = -1;
    private static AbstractContainerScreen screen;
    private static AbstractContainerScreen lastScreen;
    private static boolean posValid;
    private static float guiH;
    private static float gs = 2.0F;
    private static long frameCounter;

    private SlotMotion() {}

    private static boolean enabled() {
        CustomInventory customInventory = CustomInventory.INSTANCE;
        return CustomInventory.active() && customInventory.glide();
    }

    public static void nextFrame() {
        frameCounter++;
    }

    public static void update() {
        long l = frameCounter;
        if (l != frame) {
            frame = l;
            Minecraft minecraft = Minecraft.getInstance();
            LocalPlayer localPlayer = minecraft.player;
            if (localPlayer != null && enabled()) {
                long m = System.nanoTime();
                boolean bl = localPlayer != owner || m - lastNs > 250000000L;
                float f = bl ? 0.0F : Math.min(0.05F, (float) (m - lastNs) / 1.0E9F);
                lastNs = m;
                if (bl) {
                    clear();
                    owner = localPlayer;
                }

                screen = null;
                if (minecraft.gui.screen()
                        instanceof AbstractContainerScreen abstractContainerScreen) {
                    if (InventoryFx.applies(abstractContainerScreen)) {
                        view = 2;
                        screen = abstractContainerScreen;
                    } else {
                        view = 0;
                    }
                } else {
                    view = 1;
                }

                guiH = minecraft.getWindow().getGuiScaledHeight();
                gs = (float) Math.max(1.0, minecraft.getWindow().getGuiScale());
                posValid = false;
                if (view != lastView || screen != lastScreen) {
                    for (int p = FLIGHTS.size() - 1; p >= 0; p--) {
                        release(p);
                    }

                    lastView = view;
                    lastScreen = screen;
                }

                AbstractContainerMenu abstractContainerMenu =
                        screen != null && !(screen instanceof CreativeModeInventoryScreen)
                                ? screen.getMenu()
                                : null;
                int q =
                        42
                                + (abstractContainerMenu == null
                                        ? 0
                                        : abstractContainerMenu.slots.size());
                ensureCap(q);
                if (abstractContainerMenu != menu || q != menuPlaces) {
                    for (int i = 42; i < cap; i++) {
                        known[i] = false;
                    }

                    for (int r = FLIGHTS.size() - 1; r >= 0; r--) {
                        if (((SlotMotion.Flight) FLIGHTS.get(r)).dest >= 42) {
                            release(r);
                        }
                    }

                    for (int s = lossN - 1; s >= 0; s--) {
                        if (LOSS[s].place >= 42) {
                            removeEvent(LOSS, s, true);
                        }
                    }

                    for (int t = gainN - 1; t >= 0; t--) {
                        if (GAIN[t].place >= 42) {
                            removeEvent(GAIN, t, false);
                        }
                    }

                    menu = abstractContainerMenu;
                    menuPlaces = q;
                }

                Inventory inventory = localPlayer.getInventory();
                int j = Math.min(41, inventory.getContainerSize());

                for (int k = 0; k < j; k++) {
                    observe(k, inventory.getItem(k), m);
                }

                observe(41, localPlayer.containerMenu.getCarried(), m);
                if (abstractContainerMenu != null) {
                    var nonNullList = abstractContainerMenu.slots;
                    int n = 0;

                    for (int o = nonNullList.size(); n < o; n++) {
                        Slot slot = (Slot) nonNullList.get(n);
                        if (!(slot.container instanceof Inventory)) {
                            observe(42 + slot.index, slot.getItem(), m);
                        }
                    }
                }

                if (lossN > 0 || gainN > 0) {
                    match(m);
                }

                if (!FLIGHTS.isEmpty()) {
                    step(f);
                }
            } else {
                if (owner != null) {
                    clear();
                }
            }
        }
    }

    private static void ensureCap(int i) {
        if (i > cap) {
            int j = Math.max(i, 128);
            ref = Arrays.copyOf(ref, j);
            kind = Arrays.copyOf(kind, j);
            item = Arrays.copyOf(item, j);
            count = Arrays.copyOf(count, j);
            known = Arrays.copyOf(known, j);
            posX = Arrays.copyOf(posX, j);
            posY = Arrays.copyOf(posY, j);
            posOk = Arrays.copyOf(posOk, j);
            cacheRef = Arrays.copyOf(cacheRef, j);
            cacheStack = Arrays.copyOf(cacheStack, j);
            cacheLeft = Arrays.copyOf(cacheLeft, j);
            cap = j;
        }
    }

    private static void observe(int i, ItemStack itemStack, long l) {
        int j = itemStack.getCount();
        Item itemx = itemStack.getItem();
        if (!known[i]) {
            known[i] = true;
            snap(i, itemStack, j, itemx, false);
        } else if (itemStack != ref[i] || j != count[i] || itemx != item[i]) {
            ItemStack itemStack1 = kind[i];
            int k = count[i];
            if (j == 0) {
                snap(i, itemStack, j, itemx, false);
                if (k > 0) {
                    addEvent(LOSS, true, i, itemStack1, k, l);
                }
            } else if (k == 0) {
                snap(i, itemStack, j, itemx, false);
                addEvent(GAIN, false, i, kind[i], j, l);
            } else if (ItemStack.isSameItemSameComponents(itemStack1, itemStack)) {
                snap(i, itemStack, j, itemx, true);
                if (j > k) {
                    addEvent(GAIN, false, i, kind[i], j - k, l);
                } else if (j < k) {
                    addEvent(LOSS, true, i, itemStack1, k - j, l);
                }
            } else {
                snap(i, itemStack, j, itemx, false);
                addEvent(LOSS, true, i, itemStack1, k, l);
                addEvent(GAIN, false, i, kind[i], j, l);
            }
        }
    }

    private static void snap(int i, ItemStack itemStack, int j, Item item, boolean bl) {
        ref[i] = itemStack;
        count[i] = j;
        SlotMotion.item[i] = item;
        if (j == 0) {
            kind[i] = ItemStack.EMPTY;
        } else if (!bl) {
            kind[i] = itemStack.copy();
        }
    }

    private static void addEvent(
            SlotMotion.Event[] events, boolean bl, int i, ItemStack itemStack, int j, long l) {
        int k = bl ? lossN : gainN;
        if (k < 96) {
            SlotMotion.Event event = events[k];
            event.place = i;
            event.kind = itemStack;
            event.n = j;
            event.ns = l;
            if (bl) {
                lossN++;
            } else {
                gainN++;
            }
        }
    }

    private static void removeEvent(SlotMotion.Event[] events, int i, boolean bl) {
        int j = bl ? lossN : gainN;
        SlotMotion.Event event = events[i];
        System.arraycopy(events, i + 1, events, i, j - i - 1);
        events[j - 1] = event;
        event.kind = null;
        if (bl) {
            lossN--;
        } else {
            gainN--;
        }
    }

    private static boolean sameKind(ItemStack itemStack, ItemStack itemStack1, boolean bl) {
        return ItemStack.isSameItemSameComponents(itemStack, itemStack1)
                ? true
                : bl
                        && itemStack.getItem() == itemStack1.getItem()
                        && itemStack.getMaxStackSize() == 1
                        && itemStack1.getMaxStackSize() == 1;
    }

    private static void match(long l) {
        for (int i = 0; i < 2; i++) {
            boolean bl = i == 1;

            for (int j = 0; j < gainN; j++) {
                SlotMotion.Event event = GAIN[j];

                for (int k = 0; k < lossN && event.n > 0; k++) {
                    SlotMotion.Event event1 = LOSS[k];
                    if (event1.n > 0
                            && event1.place != event.place
                            && sameKind(event1.kind, event.kind, bl)) {
                        int m = Math.min(event1.n, event.n);
                        launch(event1.place, event.place, event.kind, m);
                        event1.n -= m;
                        event.n -= m;
                    }
                }
            }
        }

        for (int n = lossN - 1; n >= 0; n--) {
            if (LOSS[n].n <= 0 || l - LOSS[n].ns > 50000000L) {
                removeEvent(LOSS, n, true);
            }
        }

        for (int o = gainN - 1; o >= 0; o--) {
            if (GAIN[o].n <= 0 || l - GAIN[o].ns > 50000000L) {
                removeEvent(GAIN, o, false);
            }
        }
    }

    private static void launch(int i, int j, ItemStack itemStack, int k) {
        if (view != 0) {
            positions();
            SlotMotion.Flight flight = null;
            int l = -1;

            for (int m = 0; m < 2 && flight == null; m++) {
                for (int n = 0; n < FLIGHTS.size(); n++) {
                    SlotMotion.Flight flight1 = (SlotMotion.Flight) FLIGHTS.get(n);
                    if (flight1.dest == i && sameKind(flight1.stack, itemStack, m == 1)) {
                        flight = flight1;
                        l = n;
                        break;
                    }
                }
            }

            boolean bl1 = view == 1;
            boolean bl2 = i < cap && posOk[i];
            boolean bl3 = j < cap && posOk[j];
            if (flight != null && flight.n < k && bl2) {
                int w = flight.n;
                launch(i, j, itemStack, w);
                launch(i, j, itemStack, k - w);
            } else {
                float f;
                float g;
                if (flight != null) {
                    f = flight.x;
                    g = flight.y;
                } else if (bl2) {
                    f = posX[i];
                    g = posY[i];
                } else {
                    if (!bl1 || !bl3 || i >= 41) {
                        return;
                    }

                    f = posX[j];
                    g = guiH + 6.0F;
                }

                boolean bl = bl1 && j < 41 && (flight != null || bl2);
                if (!bl3 && !bl) {
                    if (flight != null) {
                        consume(flight, l, k);
                    }
                } else if (FLIGHTS.size() < 64) {
                    SlotMotion.Flight flight2 =
                            POOL.isEmpty()
                                    ? new SlotMotion.Flight()
                                    : (SlotMotion.Flight) POOL.remove(POOL.size() - 1);
                    flight2.src = i;
                    flight2.dest = j;
                    flight2.n = k;
                    flight2.born = frame;
                    flight2.stack = itemStack.copyWithCount(k);
                    flight2.canHide = bl;
                    flight2.hiddenX = f;
                    flight2.flat = bl1 && (!bl3 || flight == null && !bl2);
                    flight2.under = false;
                    flight2.cont = flight != null;
                    flight2.hideDeco = flight != null && flight.hideDeco;
                    flight2.age = 0.0F;
                    float h = bl3 ? posX[j] : f;
                    float o = bl3 ? posY[j] : guiH + 6.0F;
                    float p = h - f;
                    float q = o - g;
                    float r = (float) Math.sqrt(p * p + q * q);
                    flight2.amp = flight2.flat ? 0.0F : Math.min(13.0F, 4.0F + r * 0.09F);
                    float s = r > 0.001F ? q / r : 0.0F;
                    float t = r > 0.001F ? -p / r : -1.0F;
                    if (Math.abs(p) > Math.abs(q) ? t > 0.0F : s < 0.0F) {
                        s = -s;
                        t = -t;
                    }

                    if (flight != null) {
                        flight2.under = flight.under;
                        if (s * flight.nx + t * flight.ny < 0.0F) {
                            s = -s;
                            t = -t;
                        }
                    }

                    SlotMotion.Flight flight3 = null;
                    SlotMotion.Flight flight4 = null;
                    int u = 0;

                    for (int v = FLIGHTS.size(); u < v; u++) {
                        SlotMotion.Flight flight5 = (SlotMotion.Flight) FLIGHTS.get(u);
                        if (flight5.born == frame) {
                            if (flight5.src == j && flight5.dest == i) {
                                flight3 = flight5;
                            } else if (flight5.src == i && flight4 == null) {
                                flight4 = flight5;
                            }
                        }
                    }

                    if (flight3 != null) {
                        if (!flight2.flat && !flight3.flat) {
                            flight2.amp = Math.max(flight2.amp, 9.0F);
                            flight3.amp = Math.max(flight3.amp, 9.0F);
                        }

                        if (flight2.cont && !flight3.cont) {
                            flight3.nx = -s;
                            flight3.ny = -t;
                            flight3.under = !flight2.under;
                        } else if (!flight2.cont) {
                            s = -flight3.nx;
                            t = -flight3.ny;
                            if (flight3.cont) {
                                flight2.under = !flight3.under;
                            } else if (!(t > 0.001F) && (!(Math.abs(t) <= 0.001F) || !(s < 0.0F))) {
                                flight3.under = true;
                            } else {
                                flight2.under = true;
                            }
                        }
                    } else if (flight4 != null && flight == null && !flight4.cont) {
                        s = -flight4.nx;
                        t = -flight4.ny;
                    }

                    flight2.nx = s;
                    flight2.ny = t;
                    flight2.tx = h;
                    flight2.ty = o;
                    if (flight != null) {
                        flight2.x = flight.x;
                        flight2.y = flight.y;
                        flight2.vx = flight.vx;
                        flight2.vy = flight.vy;
                        flight2.h = flight.h;
                        flight2.hres = flight.h;
                        flight2.dm = flight.dm;
                        flight2.rx = offX(flight);
                        flight2.ry = offY(flight);
                        consume(flight, l, k);
                    } else {
                        flight2.x = f;
                        flight2.y = g;
                        flight2.vx = 0.0F;
                        flight2.vy = 0.0F;
                        flight2.h = 0.0F;
                        flight2.hres = 0.0F;
                        flight2.dm = bl1 ? 0.12F : 1.0F;
                        flight2.rx = 0.0F;
                        flight2.ry = 0.0F;
                    }

                    flight2.ox = flight2.x;
                    flight2.oy = flight2.y;
                    FLIGHTS.add(flight2);
                }
            }
        }
    }

    private static float progress(SlotMotion.Flight flight) {
        float f = flight.tx - flight.ox;
        float g = flight.ty - flight.oy;
        float h = f * f + g * g;
        if (h < 1.0E-6F) {
            return 1.0F;
        }

        float i = ((flight.x - flight.ox) * f + (flight.y - flight.oy) * g) / h;
        return i < 0.0F ? 0.0F : (i > 1.0F ? 1.0F : i);
    }

    private static float lateral(SlotMotion.Flight flight) {
        if (flight.amp <= 0.0F) {
            return 0.0F;
        }

        float f = progress(flight);
        return flight.amp * 4.0F * f * (1.0F - f);
    }

    private static float lift(SlotMotion.Flight flight) {
        if (flight.flat) {
            return 0.0F;
        }

        float f = Math.min(1.0F, progress(flight) / 0.96F);
        float g = flight.tx - flight.ox;
        float h = flight.ty - flight.oy;
        float i = 4.0F * f * (1.0F - f) * Math.min(1.0F, (float) Math.sqrt(g * g + h * h) / 30.0F);
        return flight.under ? i * 0.5F : i;
    }

    private static float offX(SlotMotion.Flight flight) {
        return flight.nx * lateral(flight) + flight.rx;
    }

    private static float offY(SlotMotion.Flight flight) {
        float f = flight.ny * lateral(flight);
        return (f > 0.0F ? f * flight.dm : f) + flight.ry;
    }

    private static void consume(SlotMotion.Flight flight, int i, int j) {
        if (flight.n <= j) {
            release(i);
        } else {
            flight.n -= j;
            flight.stack = flight.stack.copyWithCount(flight.n);
        }
    }

    private static void release(int i) {
        SlotMotion.Flight flight = (SlotMotion.Flight) FLIGHTS.remove(i);
        flight.stack = null;
        POOL.add(flight);
    }

    private static void step(float f) {
        positions();
        boolean bl = view == 1;
        int i = Math.max(1, Math.min(32, (int) Math.ceil(f * 480.0F)));
        float g = f / i;
        float h = 1.0F - (float) Math.exp(-18.0F * f);
        float j = (float) Math.exp(-25.0F * f);
        float k = bl ? 0.12F : 1.0F;

        for (int l = FLIGHTS.size() - 1; l >= 0; l--) {
            SlotMotion.Flight flight = (SlotMotion.Flight) FLIGHTS.get(l);
            float m;
            float n;
            if (flight.dest < cap && posOk[flight.dest]) {
                m = posX[flight.dest];
                n = posY[flight.dest];
            } else {
                if (!bl || !flight.canHide) {
                    release(l);
                    continue;
                }

                m = flight.hiddenX;
                n = guiH + 6.0F;
            }

            if (flight.dest == 41) {
                float o = m - flight.tx;
                float p = n - flight.ty;
                flight.x += o;
                flight.y += p;
                flight.ox += o;
                flight.oy += p;
            }

            flight.tx = m;
            flight.ty = n;

            for (int r = 0; r < i; r++) {
                flight.vx = flight.vx + (1156.0F * (m - flight.x) - 61.199997F * flight.vx) * g;
                flight.vy = flight.vy + (1156.0F * (n - flight.y) - 61.199997F * flight.vy) * g;
                flight.x = flight.x + flight.vx * g;
                flight.y = flight.y + flight.vy * g;
            }

            flight.rx *= j;
            flight.ry *= j;
            if (flight.age > 0.03F) {
                flight.hres *= j;
            }

            flight.dm = flight.dm + (k - flight.dm) * h;
            flight.h = Math.max(lift(flight), flight.hres);
            if (flight.h > 0.35F) {
                flight.hideDeco = true;
            } else if (flight.hideDeco && progress(flight) > 0.85F) {
                flight.hideDeco = false;
            }

            flight.age += f;
            float s = m - flight.x - offX(flight);
            float t = n - flight.y - offY(flight);
            float q = 0.5F / gs;
            boolean bl1 = Math.abs(s) < q && Math.abs(t) < q && Math.abs(flight.h) < 0.01F;
            if (bl1 || flight.age > 2.0F) {
                release(l);
            }
        }
    }

    private static void positions() {
        if (!posValid) {
            posValid = true;
            Arrays.fill(posOk, false);
            Minecraft minecraft = Minecraft.getInstance();
            if (view == 2 && screen != null) {
                int o = AccessorCompat.leftPos(screen);
                int p = AccessorCompat.topPos(screen);
                boolean bl = screen instanceof CreativeModeInventoryScreen;
                var nonNullList = screen.getMenu().slots;
                int q = 0;

                for (int m = nonNullList.size(); q < m; q++) {
                    Slot slot = (Slot) nonNullList.get(q);
                    if (slot.isActive()) {
                        int n = placeOf(slot, bl);
                        if (n >= 0 && n < cap && !posOk[n]) {
                            posOk[n] = true;
                            posX[n] = o + slot.x;
                            posY[n] = p + slot.y;
                        }
                    }
                }

                Window window1 = minecraft.getWindow();
                posOk[41] = true;
                posX[41] = (float) minecraft.mouseHandler.getScaledXPos(window1) - 8.0F;
                posY[41] = (float) minecraft.mouseHandler.getScaledYPos(window1) - 8.0F;
                if (minecraft.getLastInputType().isKeyboard()) {
                    ComponentPath componentPath = screen.getCurrentFocusPath();
                    if (componentPath != null
                            && componentPath.leafComponent()
                                    instanceof AbstractWidget abstractWidget) {
                        posX[41] = abstractWidget.getX() + 2;
                        posY[41] = abstractWidget.getY() - 2;
                    }
                }
            } else if (view == 1) {
                LocalPlayer localPlayer = minecraft.player;
                if (localPlayer == null || localPlayer.isSpectator()) {
                    return;
                }

                if (HotbarRenderer.slotsRecent()) {
                    for (int i = 0; i < 9; i++) {
                        posOk[i] = true;
                        posX[i] = HotbarRenderer.slotItemX(i);
                        posY[i] = HotbarRenderer.slotItemY();
                    }

                    posOk[40] = true;
                    posX[40] = HotbarRenderer.offhandItemX();
                    posY[40] = HotbarRenderer.slotItemY();
                } else {
                    Window window = minecraft.getWindow();
                    int j = window.getGuiScaledWidth() / 2;
                    int k = window.getGuiScaledHeight() - 19;

                    for (int l = 0; l < 9; l++) {
                        posOk[l] = true;
                        posX[l] = j - 90 + l * 20 + 2;
                        posY[l] = k;
                    }

                    posOk[40] = true;
                    posX[40] =
                            localPlayer.getMainArm().getOpposite() == HumanoidArm.LEFT
                                    ? j - 117
                                    : j + 101;
                    posY[40] = k;
                }
            }
        }
    }

    private static int placeOf(Slot slot, boolean bl) {
        Slot slot1 = AccessorCompat.wrappedSlot(slot);
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (localPlayer != null && slot1.container == localPlayer.getInventory()) {
            int i = slot1.getContainerSlot();
            return i >= 0 && i < 41 ? i : -1;
        } else {
            return !bl && !(slot1.container instanceof Inventory) ? 42 + slot.index : -1;
        }
    }

    public static ItemStack shown(int i, ItemStack itemStack) {
        update();
        if (!FLIGHTS.isEmpty() && i >= 0 && i < cap && !itemStack.isEmpty()) {
            int j = 0;
            int k = 0;

            for (int l = FLIGHTS.size(); k < l; k++) {
                SlotMotion.Flight flight = (SlotMotion.Flight) FLIGHTS.get(k);
                if (flight.dest == i
                        && ItemStack.isSameItemSameComponents(flight.stack, itemStack)) {
                    j += flight.n;
                }
            }

            if (j == 0) {
                return itemStack;
            }

            k = itemStack.getCount() - j;
            if (k <= 0) {
                return ItemStack.EMPTY;
            }

            if (cacheRef[i] == itemStack && cacheLeft[i] == k && cacheStack[i] != null) {
                return cacheStack[i];
            }

            ItemStack itemStack1 = itemStack.copyWithCount(k);
            cacheRef[i] = itemStack;
            cacheLeft[i] = k;
            cacheStack[i] = itemStack1;
            return itemStack1;
        } else {
            return itemStack;
        }
    }

    public static ItemStack shownSlot(Object object, Slot slot, ItemStack itemStack) {
        if (!itemStack.isEmpty() && enabled()) {
            update();
            return !FLIGHTS.isEmpty() && object == screen
                    ? shown(placeOf(slot, object instanceof CreativeModeInventoryScreen), itemStack)
                    : itemStack;
        } else {
            return itemStack;
        }
    }

    public static ItemStack shownCarried(Object object, ItemStack itemStack) {
        if (!itemStack.isEmpty() && enabled()) {
            update();
            return !FLIGHTS.isEmpty() && object == screen ? shown(41, itemStack) : itemStack;
        } else {
            return itemStack;
        }
    }

    public static ItemStack shownHud(int i, ItemStack itemStack) {
        return !itemStack.isEmpty() && enabled() ? shown(i, itemStack) : itemStack;
    }

    public static void drawScreen(Object object, GuiGraphicsExtractor guiGraphicsExtractor) {
        if (!FLIGHTS.isEmpty() && object == screen && view == 2) {
            draw(guiGraphicsExtractor);
        }
    }

    public static void drawHud(GuiGraphicsExtractor guiGraphicsExtractor) {
        if (enabled()) {
            update();
            if (!FLIGHTS.isEmpty() && view == 1 && hudDrawn != frame) {
                hudDrawn = frame;
                draw(guiGraphicsExtractor);
            }
        }
    }

    private static void draw(GuiGraphicsExtractor guiGraphicsExtractor) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer localPlayer = minecraft.player;
        if (localPlayer != null && GuiItems.available()) {
            guiGraphicsExtractor.nextStratum();
            Matrix3x2fStack matrix3x2fStack = guiGraphicsExtractor.pose();
            int i = FLIGHTS.size();
            boolean bl = ensureShadow();
            boolean bl1 = false;

            for (int j = 0; j < i; j++) {
                if (((SlotMotion.Flight) FLIGHTS.get(j)).under) {
                    bl1 = true;
                    break;
                }
            }

            for (int r = bl1 ? 0 : 1; r < 2; r++) {
                if (r == 1 && bl1) {
                    guiGraphicsExtractor.nextStratum();
                }

                boolean bl2 = r == 0;
                if (bl) {
                    for (int k = 0; k < i; k++) {
                        SlotMotion.Flight flight = (SlotMotion.Flight) FLIGHTS.get(k);
                        if (flight.under == bl2) {
                            float f = Math.max(0.0F, Math.min(1.0F, flight.h));
                            float g = flight.x + 8.0F + offX(flight) + 3.0F * f;
                            float h = flight.y + 8.0F + offY(flight) + 4.5F * f;
                            float l =
                                    0.4F
                                            * Math.min(1.0F, 4.0F * f)
                                            * (1.0F - 0.35F * f)
                                            * Math.max(
                                                    0.0F, Math.min(1.0F, (guiH - 2.0F - h) / 4.0F));
                            if (!(l < 0.004F)) {
                                float m = 7.0F + 1.5F * f;
                                matrix3x2fStack.pushMatrix();
                                matrix3x2fStack.translate(g, h);
                                matrix3x2fStack.scale(m / 16.0F, m / 16.0F);
                                guiGraphicsExtractor.blit(
                                        GuiPipeline.TEXTURED,
                                        SHADOW_ID,
                                        -16,
                                        -16,
                                        0.0F,
                                        0.0F,
                                        32,
                                        32,
                                        32,
                                        32,
                                        Math.round(l * 255.0F) << 24 | 16777215);
                                matrix3x2fStack.popMatrix();
                            }
                        }
                    }
                }

                for (int s = 0; s < i; s++) {
                    SlotMotion.Flight flight1 = (SlotMotion.Flight) FLIGHTS.get(s);
                    if (flight1.under == bl2) {
                        float t =
                                16.0F
                                        * gs
                                        * (1.0F
                                                + 0.14F
                                                        * Math.min(
                                                                1.0F, Math.max(0.0F, flight1.h)));
                        float u = Math.round(t) / (16.0F * gs);
                        float v = flight1.x + 8.0F + offX(flight1);
                        float w = flight1.y + 8.0F + offY(flight1);
                        float x = Math.round((v - 8.0F * u) * gs) / gs;
                        float n = Math.round((w - 8.0F * u) * gs) / gs;
                        matrix3x2fStack.pushMatrix();
                        matrix3x2fStack.translate(x, n);
                        matrix3x2fStack.scale(u, u);

                        try {
                            GuiItems.draw(
                                    guiGraphicsExtractor,
                                    localPlayer,
                                    flight1.stack,
                                    0,
                                    0,
                                    flight1.dest + 1);
                        } finally {
                            matrix3x2fStack.popMatrix();
                        }

                        int o = flight1.dest;
                        if (landingOnStack(flight1)) {
                            if (posOk[o] && ref[o] != null) {
                                guiGraphicsExtractor.itemDecorations(
                                        minecraft.font,
                                        shown(o, ref[o]),
                                        (int) posX[o],
                                        (int) posY[o]);
                            }
                        } else if (!flight1.hideDeco && !sharesDest(flight1)) {
                            float p = Math.round((v - 8.0F) * gs) / gs;
                            float q = Math.round((w - 8.0F) * gs) / gs;
                            matrix3x2fStack.pushMatrix();
                            matrix3x2fStack.translate(p, q);

                            try {
                                guiGraphicsExtractor.itemDecorations(
                                        minecraft.font, flight1.stack, 0, 0);
                            } finally {
                                matrix3x2fStack.popMatrix();
                            }
                        }
                    }
                }
            }
        }
    }

    private static boolean sharesDest(SlotMotion.Flight flight) {
        int i = 0;

        for (int j = FLIGHTS.size(); i < j; i++) {
            SlotMotion.Flight flight1 = (SlotMotion.Flight) FLIGHTS.get(i);
            if (flight1 != flight && flight1.dest == flight.dest) {
                return true;
            }
        }

        return false;
    }

    private static boolean landingOnStack(SlotMotion.Flight flight) {
        int i = flight.dest;
        if (i < cap && count[i] > 0) {
            ItemStack itemStack = kind[i];
            if (!ItemStack.isSameItemSameComponents(itemStack, flight.stack)) {
                return true;
            }

            int j = 0;
            int k = 0;

            for (int l = FLIGHTS.size(); k < l; k++) {
                SlotMotion.Flight flight1 = (SlotMotion.Flight) FLIGHTS.get(k);
                if (flight1.dest == i
                        && ItemStack.isSameItemSameComponents(flight1.stack, itemStack)) {
                    j += flight1.n;
                }
            }

            return count[i] - j > 0;
        } else {
            return false;
        }
    }

    private static boolean ensureShadow() {
        if (shadowReady) {
            return true;
        }

        if (shadowFailed) {
            return false;
        }

        try {
            NativeImage nativeImage = new NativeImage(32, 32, true);

            for (int i = 0; i < 32; i++) {
                for (int j = 0; j < 32; j++) {
                    float f = (j + 0.5F - 16.0F) / 16.0F;
                    float g = (i + 0.5F - 16.0F) / 16.0F;
                    float h = (float) Math.sqrt(f * f + g * g);
                    float k = Math.max(0.0F, 1.0F - h * h);
                    float l = k * k;
                    nativeImage.setPixel(j, i, Math.round(l * 255.0F) << 24);
                }
            }

            DynamicTexture dynamicTexture =
                    new DynamicTexture(() -> "clarity_glide_shadow", nativeImage) {
                        {
                            this.sampler =
                                    RenderSystem.getSamplerCache()
                                            .getClampToEdge(FilterMode.LINEAR);
                        }
                    };
            Textures.register(SHADOW_ID, dynamicTexture);
            shadowReady = true;
        } catch (Throwable throwable) {
            shadowFailed = true;
            Clarity.LOGGER.warn("[Clarity] Glide shadow turned off", throwable);
        }

        return shadowReady;
    }

    public static void clear() {
        for (int i = FLIGHTS.size() - 1; i >= 0; i--) {
            release(i);
        }

        while (lossN > 0) {
            removeEvent(LOSS, lossN - 1, true);
        }

        while (gainN > 0) {
            removeEvent(GAIN, gainN - 1, false);
        }

        Arrays.fill(known, false);
        Arrays.fill(ref, null);
        Arrays.fill(kind, null);
        Arrays.fill(cacheRef, null);
        Arrays.fill(cacheStack, null);
        owner = null;
        menu = null;
        menuPlaces = 0;
        screen = null;
        lastScreen = null;
        lastView = -1;
    }

    static {
        for (int i = 0; i < 96; i++) {
            LOSS[i] = new SlotMotion.Event();
            GAIN[i] = new SlotMotion.Event();
        }
    }

    private static final class Event {
        int place;
        int n;
        ItemStack kind;
        long ns;
    }

    private static final class Flight {
        int src;
        int dest;
        int n;
        long born;
        ItemStack stack;
        float x;
        float y;
        float vx;
        float vy;
        float h;
        float hres;
        float ox;
        float oy;
        float nx;
        float ny;
        float amp;
        float dm;
        float rx;
        float ry;
        float tx;
        float ty;
        float hiddenX;
        boolean canHide;
        boolean flat;
        boolean under;
        boolean cont;
        boolean hideDeco;
        float age;
    }
}
