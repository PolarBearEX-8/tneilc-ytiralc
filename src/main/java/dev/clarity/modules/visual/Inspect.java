package dev.clarity.modules.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;
import java.util.Random;
import dev.clarity.PerFrameEvents;
import dev.clarity.compat.GLFW;
import dev.clarity.keybind.KeybindHandler;
import dev.clarity.modules.ModuleBase;
import dev.clarity.util.InventoryHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class Inspect extends ModuleBase {
    public static Inspect INSTANCE;
    public static final String[] ANIMATIONS =
            new String[] {
                "Karambit",
                "Butterfly",
                "Flip",
                "Twirl",
                "Showcase",
                "Huntsman",
                "Toss",
                "Spin",
                "Gut Knife",
                "Bayonet"
            };
    private final Random random = new Random();
    private boolean keyWasDown = false;
    private long startNanos = 0L;
    private String playing = "";
    private float[][] keys;
    private float duration = 1.6F;
    private boolean settling;
    private final float[] pos = new float[12];
    private final float[] vel = new float[12];
    private final float[] goal = new float[12];
    private final float[] react = new float[6];
    private long stepped;
    private ItemStack inspected = ItemStack.EMPTY;
    private int inspectedSlot = -1;
    private final float[] cur = new float[12];
    private long sampledAt = -1L;
    private int lastSlot = -1;
    private Item lastItem;

    public Inspect() {
        super("Inspect", "Visual");
        INSTANCE = this;
        PerFrameEvents.register(this::onFrame);
    }

    private static float[][] frames(String string) {
        return switch (string) {
            case "Karambit" ->
                    new float[][] {
                        {
                            0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                            0.0F
                        },
                        {
                            0.14F, -0.1F, 0.1F, 0.04F, -10.0F, -25.0F, 18.0F, 0.0F, 0.0F, 0.0F,
                            0.0F, 0.0F, 0.0F
                        },
                        {
                            0.22F, -0.11F, 0.11F, 0.04F, -12.0F, -28.0F, 20.0F, 0.0F, 0.0F, 0.0F,
                            0.0F, 0.0F, -90.0F
                        },
                        {
                            0.5F, -0.12F, 0.12F, 0.04F, -12.0F, -30.0F, 20.0F, 0.0F, 0.0F, 0.0F,
                            0.0F, 0.0F, -540.0F
                        },
                        {
                            0.62F, -0.12F, 0.1F, 0.04F, -8.0F, -30.0F, 18.0F, 0.0F, 0.0F, 0.0F,
                            0.0F, 0.0F, -720.0F
                        },
                        {
                            0.78F, -0.06F, 0.06F, 0.02F, 12.0F, 35.0F, -10.0F, 0.0F, 0.0F, 0.0F,
                            0.0F, 0.0F, -720.0F
                        },
                        {
                            1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                            -720.0F
                        }
                    };
            case "Butterfly" ->
                    new float[][] {
                        {
                            0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                            0.0F
                        },
                        {
                            0.1F, -0.08F, 0.08F, 0.0F, -5.0F, -15.0F, 10.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                            0.0F, 0.0F
                        },
                        {
                            0.2F, -0.08F, 0.09F, 0.0F, -5.0F, -15.0F, 14.0F, 0.0F, 0.0F, 0.0F,
                            180.0F, 0.0F, 0.0F
                        },
                        {
                            0.3F, -0.08F, 0.08F, 0.0F, -5.0F, -15.0F, 6.0F, 0.0F, 0.0F, 0.0F,
                            360.0F, 0.0F, 0.0F
                        },
                        {
                            0.4F, -0.08F, 0.09F, 0.0F, -5.0F, -10.0F, 14.0F, 0.0F, 0.0F, 0.0F,
                            360.0F, 180.0F, 0.0F
                        },
                        {
                            0.5F, -0.08F, 0.08F, 0.0F, -5.0F, -10.0F, 6.0F, 0.0F, 0.0F, 0.0F,
                            540.0F, 180.0F, 0.0F
                        },
                        {
                            0.6F, -0.08F, 0.09F, 0.0F, -5.0F, -10.0F, 14.0F, 0.0F, 0.0F, 0.0F,
                            720.0F, 360.0F, 0.0F
                        },
                        {
                            0.72F, -0.1F, 0.08F, 0.02F, -10.0F, 30.0F, -8.0F, 0.0F, 0.0F, 0.0F,
                            720.0F, 360.0F, 0.0F
                        },
                        {
                            0.86F, -0.04F, 0.04F, 0.0F, 5.0F, -20.0F, 10.0F, 0.0F, 0.0F, 0.0F,
                            720.0F, 360.0F, 0.0F
                        },
                        {
                            1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 720.0F,
                            360.0F, 0.0F
                        }
                    };
            case "Flip" ->
                    new float[][] {
                        {
                            0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                            0.0F
                        },
                        {
                            0.18F, -0.04F, 0.02F, 0.0F, 15.0F, -10.0F, 5.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                            0.0F, 0.0F
                        },
                        {
                            0.3F, -0.04F, 0.08F, 0.0F, -10.0F, -10.0F, 5.0F, 0.0F, 0.1F, 0.0F,
                            -180.0F, 0.0F, 0.0F
                        },
                        {
                            0.42F, -0.04F, 0.04F, 0.0F, 0.0F, -10.0F, 5.0F, 0.0F, 0.02F, 0.0F,
                            -360.0F, 0.0F, 0.0F
                        },
                        {
                            0.7F, -0.1F, 0.08F, 0.03F, -15.0F, -35.0F, 15.0F, 0.0F, 0.0F, 0.0F,
                            -360.0F, 0.0F, 0.0F
                        },
                        {
                            1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -360.0F,
                            0.0F, 0.0F
                        }
                    };
            case "Twirl" ->
                    new float[][] {
                        {
                            0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                            0.0F
                        },
                        {
                            0.2F, -0.08F, 0.08F, 0.03F, -15.0F, -20.0F, 15.0F, 0.0F, 0.0F, 0.0F,
                            0.0F, 90.0F, 0.0F
                        },
                        {
                            0.5F, -0.1F, 0.1F, 0.04F, -20.0F, -25.0F, 18.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                            360.0F, 0.0F
                        },
                        {
                            0.8F, -0.06F, 0.06F, 0.02F, -5.0F, 20.0F, -5.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                            720.0F, 0.0F
                        },
                        {
                            1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                            720.0F, 0.0F
                        }
                    };
            case "Showcase" ->
                    new float[][] {
                        {
                            0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                            0.0F
                        },
                        {
                            0.22F, -0.18F, 0.06F, 0.06F, -8.0F, -40.0F, 22.0F, 0.0F, 0.0F, 0.0F,
                            0.0F, 0.0F, 0.0F
                        },
                        {
                            0.45F, -0.19F, 0.07F, 0.06F, -10.0F, -42.0F, 24.0F, 0.0F, 0.0F, 0.0F,
                            0.0F, 0.0F, 0.0F
                        },
                        {
                            0.68F, -0.05F, 0.1F, 0.04F, -28.0F, 30.0F, -12.0F, 0.0F, 0.0F, 0.0F,
                            0.0F, 0.0F, 0.0F
                        },
                        {
                            0.85F, -0.04F, 0.09F, 0.03F, -30.0F, 32.0F, -14.0F, 0.0F, 0.0F, 0.0F,
                            0.0F, 0.0F, 0.0F
                        },
                        {
                            1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                            0.0F
                        }
                    };
            case "Huntsman" ->
                    new float[][] {
                        {
                            0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                            0.0F
                        },
                        {
                            0.25F, -0.1F, 0.1F, 0.05F, -30.0F, -15.0F, 40.0F, 0.0F, 0.0F, 0.0F,
                            0.0F, 0.0F, 0.0F
                        },
                        {
                            0.5F, -0.1F, 0.1F, 0.05F, -30.0F, -15.0F, 40.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                            180.0F, 0.0F
                        },
                        {
                            0.75F, -0.08F, 0.08F, 0.03F, -15.0F, 20.0F, 10.0F, 0.0F, 0.0F, 0.0F,
                            0.0F, 360.0F, 0.0F
                        },
                        {
                            1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                            360.0F, 0.0F
                        }
                    };
            case "Toss" ->
                    new float[][] {
                        {
                            0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                            0.0F
                        },
                        {
                            0.15F, 0.0F, -0.05F, 0.0F, 10.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                            0.0F, 0.0F
                        },
                        {
                            0.25F, 0.0F, 0.03F, 0.0F, -10.0F, 0.0F, 0.0F, 0.0F, 0.15F, 0.0F,
                            -180.0F, 0.0F, 0.0F
                        },
                        {
                            0.45F, 0.0F, -0.02F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.55F, 0.0F, -540.0F,
                            90.0F, 0.0F
                        },
                        {
                            0.65F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.1F, 0.0F, -900.0F,
                            180.0F, 0.0F
                        },
                        {
                            0.75F, 0.0F, -0.06F, 0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1080.0F,
                            180.0F, 0.0F
                        },
                        {
                            1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1080.0F,
                            360.0F, 0.0F
                        }
                    };
            case "Spin" ->
                    new float[][] {
                        {
                            0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                            0.0F
                        },
                        {
                            0.12F, -0.08F, 0.06F, 0.02F, 0.0F, -10.0F, 10.0F, 0.0F, 0.0F, 0.0F,
                            0.0F, 0.0F, -60.0F
                        },
                        {
                            0.88F, -0.08F, 0.06F, 0.02F, 0.0F, -10.0F, 10.0F, 0.0F, 0.0F, 0.0F,
                            0.0F, 0.0F, -1020.0F
                        },
                        {
                            1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                            -1080.0F
                        }
                    };
            case "Gut Knife" ->
                    new float[][] {
                        {
                            0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                            0.0F
                        },
                        {
                            0.2F, -0.06F, 0.08F, 0.03F, -20.0F, -10.0F, 35.0F, 0.0F, 0.0F, 0.0F,
                            0.0F, 0.0F, 0.0F
                        },
                        {
                            0.45F, -0.06F, 0.08F, 0.03F, -20.0F, 25.0F, -25.0F, 0.0F, 0.0F, 0.0F,
                            0.0F, 0.0F, 0.0F
                        },
                        {
                            0.6F, -0.06F, 0.08F, 0.03F, -15.0F, 0.0F, 10.0F, 0.0F, 0.0F, 0.0F,
                            360.0F, 0.0F, 0.0F
                        },
                        {
                            1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 360.0F,
                            0.0F, 0.0F
                        }
                    };
            case "Bayonet" ->
                    new float[][] {
                        {
                            0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                            0.0F
                        },
                        {
                            0.18F, -0.08F, 0.1F, 0.02F, -10.0F, -30.0F, 20.0F, 0.0F, 0.0F, 0.0F,
                            0.0F, 0.0F, 0.0F
                        },
                        {
                            0.4F, -0.08F, 0.12F, 0.02F, -10.0F, -30.0F, 20.0F, 0.0F, 0.0F, 0.0F,
                            0.0F, 360.0F, 0.0F
                        },
                        {
                            0.62F, -0.14F, 0.06F, 0.08F, 30.0F, -50.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                            0.0F, 360.0F, 0.0F
                        },
                        {
                            0.8F, -0.1F, 0.06F, 0.05F, 20.0F, -40.0F, 5.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                            360.0F, 0.0F
                        },
                        {
                            1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                            360.0F, 0.0F
                        }
                    };
            default ->
                    new float[][] {
                        {
                            0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                            0.0F
                        },
                        {
                            1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                            0.0F
                        }
                    };
        };
    }

    @Override
    public void onDisable() {
        this.startNanos = 0L;
        this.settling = false;
    }

    public static boolean playing() {
        Inspect inspect = INSTANCE;
        return inspect != null
                && inspect.isEnabled()
                && (inspect.startNanos != 0L || inspect.settling);
    }

    private void onFrame() {
        if (this.isEnabled()) {
            Minecraft minecraft = Minecraft.getInstance();
            LocalPlayer localPlayer = minecraft.player;
            if (localPlayer != null && minecraft.level != null) {
                boolean bl =
                        minecraft.gui.screen() == null
                                && isBindDown(
                                        minecraft,
                                        (String) this.getSetting("Inspect Key", "Y"));
                boolean bl1 = bl && !this.keyWasDown;
                this.keyWasDown = bl;
                int i = InventoryHelper.getSelected(localPlayer.getInventory());
                ItemStack itemStack = localPlayer.getMainHandItem();
                boolean bl2 =
                        i != this.lastSlot
                                || this.lastItem != null && itemStack.getItem() != this.lastItem;
                this.lastSlot = i;
                this.lastItem = itemStack.getItem();
                if (this.startNanos != 0L) {
                    boolean bl3 =
                            i != this.inspectedSlot
                                    || itemStack.getItem() != this.inspected.getItem()
                                    || (Boolean) this.getSetting("Cancel On Attack", true)
                                            && (minecraft.options.keyAttack.isDown()
                                                    || minecraft.options.keyUse.isDown());
                    if (bl3) {
                        this.cancel();
                    }
                }

                if (bl1) {
                    this.start(itemStack, i);
                } else if (bl2
                        && (Boolean) this.getSetting("Inspect On Switch", false)
                        && !itemStack.isEmpty()) {
                    this.start(itemStack, i);
                } else if (this.startNanos != 0L
                        && bl
                        && (Boolean) this.getSetting("Loop While Held", false)
                        && this.progress() >= 1.0F) {
                    this.start(itemStack, i);
                }

                if (this.startNanos != 0L || this.settling) {
                    this.sample();
                }
            } else {
                this.startNanos = 0L;
                this.settling = false;
            }
        }
    }

    private void start(ItemStack itemStack, int i) {
        if (!itemStack.isEmpty() || (Boolean) this.getSetting("Empty Hand", false)) {
            String string = (String) this.getSetting("Animation", "Auto");
            if ("Random".equals(string)) {
                string = ANIMATIONS[this.random.nextInt(ANIMATIONS.length)];
            } else if ("Auto".equals(string)) {
                string = this.autoFor(itemStack);
            }

            this.playing = string;
            this.keys = frames(string);
            this.duration =
                    Math.max(
                            0.3F,
                            (Float) this.getSetting("Duration", 1.6F)
                                    / Math.max(0.1F, (Float) this.getSetting("Speed", 1.0F)));
            this.inspected = itemStack.copy();
            this.inspectedSlot = i;
            this.startNanos = System.nanoTime();
            if (!this.settling) {
                Arrays.fill(this.pos, 0.0F);
                Arrays.fill(this.vel, 0.0F);
                Arrays.fill(this.react, 0.0F);
            }

            this.settling = false;
        }
    }

    private void cancel() {
        this.startNanos = 0L;
        this.settle();
    }

    private void settle() {
        for (int i = 0; i < 12; i++) {
            if (i >= 9 || i >= 3 && i < 6) {
                this.pos[i] = this.pos[i] - Math.round(this.pos[i] / 360.0F) * 360.0F;
            }
        }

        this.settling = true;
    }

    private String autoFor(ItemStack itemStack) {
        String string = WeaponModels.inspectFor(itemStack);
        if (string != null) {
            return string;
        } else {
            String string1 =
                    String.valueOf(BuiltInRegistries.ITEM.getKey(itemStack.getItem()))
                            .toLowerCase(Locale.ROOT);
            if (string1.contains("sword")
                    || string1.contains("spear")
                    || string1.contains("dagger")
                    || string1.contains("knife")) {
                return this.random.nextBoolean() ? "Karambit" : "Butterfly";
            } else if (string1.contains("_axe")
                    || string1.contains("mace")
                    || string1.contains("trident")) {
                return this.random.nextBoolean() ? "Huntsman" : "Gut Knife";
            } else if (string1.contains("bow")
                    || string1.contains("crossbow")
                    || string1.contains("shield")) {
                return "Showcase";
            } else if (string1.contains("pickaxe")
                    || string1.contains("shovel")
                    || string1.contains("hoe")) {
                return "Twirl";
            } else {
                return itemStack.getItem() instanceof BlockItem ? "Toss" : "Flip";
            }
        }
    }

    public static String current() {
        Inspect inspect = INSTANCE;
        return inspect != null && inspect.isEnabled() && inspect.startNanos != 0L
                ? inspect.playing
                : null;
    }

    public static String animation() {
        return playing() ? INSTANCE.playing : null;
    }

    public static float inspectProgress() {
        Inspect inspect = INSTANCE;
        return inspect != null && inspect.isEnabled() && inspect.startNanos != 0L
                ? inspect.progress()
                : -1.0F;
    }

    public static float inspectRate() {
        Inspect inspect = INSTANCE;
        return inspect != null && inspect.startNanos != 0L ? 1.6F / inspect.duration : 1.0F;
    }

    private float progress() {
        return this.startNanos == 0L
                ? 1.0F
                : Math.min(
                        1.0F,
                        (float) (System.nanoTime() - this.startNanos) / 1.0E9F / this.duration);
    }

    private float[] sample() {
        long l = System.nanoTime();
        if (l == this.sampledAt) {
            return this.cur;
        }

        float f = this.stepped == 0L ? 0.0F : Math.min(0.05F, (float) (l - this.stepped) / 1.0E9F);
        this.sampledAt = this.stepped = l;
        Arrays.fill(this.goal, 0.0F);
        if (this.startNanos != 0L && this.keys != null) {
            float g = this.progress();
            if (!(g >= 1.0F) || (Boolean) this.getSetting("Loop While Held", false) && this.keyWasDown) {
                interpolate(this.keys, this.ease(g), this.goal);
            } else {
                this.startNanos = 0L;
                this.settle();
            }
        }

        float n = Math.max(0.6F, Math.min(2.5F, 1.6F / this.duration));
        int i = Math.max(1, (int) Math.ceil(f * n / 0.003F));
        float h = f * n / i;

        for (int j = 0; j < i; j++) {
            this.spring(h);
        }

        boolean bl1 = this.settling;
        float k = (Float) this.getSetting("Intensity", 1.0F);

        for (int m = 0; m < 12; m++) {
            this.cur[m] = m < 6 ? (this.pos[m] + this.react[m]) * k : this.pos[m];
            boolean bl = m >= 9 || m >= 3 && m < 6;
            if (Math.abs(this.pos[m]) > (bl ? 0.08F : 6.0E-4F)
                    || Math.abs(this.vel[m]) > (bl ? 1.2F : 0.008F)) {
                bl1 = false;
            }
        }

        if (bl1) {
            this.settling = false;
            Arrays.fill(this.cur, 0.0F);
            Arrays.fill(this.pos, 0.0F);
            Arrays.fill(this.vel, 0.0F);
            Arrays.fill(this.react, 0.0F);
            this.stepped = 0L;
        }

        return this.cur;
    }

    private void spring(float f) {
        for (int i = 0; i < 12; i++) {
            float g = i < 6 ? 170.0F : (i < 9 ? 260.0F : 330.0F);
            float h = i < 6 ? 0.58F : 0.66F;
            float j =
                    (this.goal[i] - this.pos[i]) * g
                            - this.vel[i] * 2.0F * h * (float) Math.sqrt(g);
            this.vel[i] = this.vel[i] + j * f;
            this.pos[i] = this.pos[i] + this.vel[i] * f;
            if (i >= 9) {
                int k = i == 9 ? 3 : (i == 10 ? 4 : 5);
                float l = Math.max(-9.0F, Math.min(9.0F, -j * 0.0011F));
                this.react[k] =
                        this.react[k] + (l - this.react[k]) * (1.0F - (float) Math.exp(-f * 22.0F));
                this.react[1] =
                        this.react[1]
                                + (Math.max(-0.02F, Math.min(0.02F, -Math.abs(j) * 2.2E-6F))
                                                - this.react[1])
                                        * (1.0F - (float) Math.exp(-f * 14.0F));
            }
        }
    }

    private float ease(float f) {
        float g = Math.max(0.0F, Math.min(1.0F, (Float) this.getSetting("Smoothness", 0.5F)));
        return f * (1.0F - g) + smooth(f) * g;
    }

    private static float smooth(float f) {
        return f * f * (3.0F - 2.0F * f);
    }

    private static void interpolate(float[][] f, float g, float[] h) {
        int i = f.length;
        int j = 0;

        while (j < i - 2 && g > f[j + 1][0]) {
            j++;
        }

        float k = f[j][0];
        float l = f[j + 1][0];
        float m = l > k ? Math.max(0.0F, Math.min(1.0F, (g - k) / (l - k))) : 1.0F;
        float[] n = f[j];
        float[] o = f[j + 1];
        float[] p = j > 0 ? f[j - 1] : null;
        float[] q = j + 2 < i ? f[j + 2] : null;
        float r = m * m;
        float s = r * m;
        float t = 2.0F * s - 3.0F * r + 1.0F;
        float u = s - 2.0F * r + m;
        float v = -2.0F * s + 3.0F * r;
        float w = s - r;
        float x = l - k;

        for (int y = 0; y < 12; y++) {
            float z = n[y + 1];
            float ba = o[y + 1];
            float bb = p == null ? 0.0F : (ba - p[y + 1]) / Math.max(1.0E-4F, o[0] - p[0]) * x;
            float bc = q == null ? 0.0F : (q[y + 1] - z) / Math.max(1.0E-4F, q[0] - n[0]) * x;
            h[y] = t * z + u * bb + v * ba + w * bc;
        }
    }

    private static boolean mainHand(InteractionHand interactionHand) {
        return interactionHand == InteractionHand.MAIN_HAND;
    }

    private static float side() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player != null && minecraft.player.getMainArm() == HumanoidArm.LEFT
                ? -1.0F
                : 1.0F;
    }

    public static void applyHand(PoseStack poseStack, InteractionHand interactionHand, float f) {
        Inspect inspect = INSTANCE;
        if (inspect != null && inspect.isEnabled() && mainHand(interactionHand) && playing()) {
            float[] g = inspect.sample();
            if (!allZero(g, 0, 6)) {
                float h = side();
                float i = h * 0.56F;
                float j = -0.52F - f * 0.6F;
                float k = -0.72F;
                poseStack.translate(i + h * g[0], j + g[1], k + g[2]);
                poseStack.rotateDegrees(Axis.YP, h * g[4]);
                poseStack.rotateDegrees(Axis.XP, g[3]);
                poseStack.rotateDegrees(Axis.ZP, h * g[5]);
                poseStack.translate(-i, -j, -k);
            }
        }
    }

    public static void applyItem(PoseStack poseStack, InteractionHand interactionHand) {
        Inspect inspect = INSTANCE;
        if (inspect != null && inspect.isEnabled() && mainHand(interactionHand) && playing()) {
            float[] f = inspect.sample();
            if (!allZero(f, 6, 12)) {
                float g = side();
                poseStack.translate(g * f[6], f[7], f[8]);
                poseStack.rotateDegrees(Axis.ZP, g * f[11]);
                poseStack.rotateDegrees(Axis.XP, f[9]);
                poseStack.rotateDegrees(Axis.YP, g * f[10]);
            }
        }
    }

    public static float[] values() {
        Inspect inspect = INSTANCE;
        if (inspect != null && inspect.isEnabled() && playing()) {
            float[] f = inspect.sample();
            return allZero(f, 0, 12) ? null : (float[]) f.clone();
        } else {
            return null;
        }
    }

    public static boolean hidesOffhand(InteractionHand interactionHand) {
        Inspect inspect = INSTANCE;
        return inspect != null
                && interactionHand == InteractionHand.OFF_HAND
                && playing()
                && (Boolean) inspect.getSetting("Hide Off Hand", true);
    }

    private static boolean allZero(float[] f, int i, int j) {
        for (int k = i; k < j; k++) {
            if (Math.abs(f[k]) > 1.0E-4F) {
                return false;
            }
        }

        return true;
    }

    private static boolean isBindDown(Minecraft minecraft, String string) {
        if (string != null && !string.isEmpty() && !"NONE".equalsIgnoreCase(string)) {
            long l = minecraft.getWindow().handle();
            int i = KeybindHandler.mouseButtonIndex(string);
            if (i >= 0) {
                return GLFW.glfwGetMouseButton(l, i) == 1;
            }

            int j = KeybindHandler.glfwKeyCode(string);
            return j == -1 ? false : GLFW.glfwGetKey(l, j) == 1;
        } else {
            return false;
        }
    }
}
