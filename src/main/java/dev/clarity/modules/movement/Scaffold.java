package dev.clarity.modules.movement;

import java.nio.charset.StandardCharsets;
import dev.clarity.LocalPlayerRotationState;
import dev.clarity.PerMovementEvents;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.bots.BotModule;
import dev.clarity.modules.combat.AimAssist;
import dev.clarity.util.RotationGcd;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class Scaffold extends ModuleBase {
    private static final double STILL = 0.003;
    private static final int JUMP_DELAY = 10;
    private static final int TURNS = 4;
    private static final float TURNED_AWAY = 60.0F;
    private static final float SMALL_TURN = 1.9F;
    private static final float SAME_TURN = 0.001F;
    private static final String ANDROMEDA = "Andromeda";
    private static final String TELLY = "Telly";
    private static final String GOD_BRIDGE = "God Bridge";
    private static Scaffold instance;
    private final CeilingBuilder builder = new CeilingBuilder(true);
    private boolean building;
    private boolean waking;
    private int jumpedAt = -10;
    private final float[] turns = new float[4];
    private int turnIndex;
    private float lastYaw;
    private float heldHeading;
    private boolean facingBack;

    public Scaffold() {
        super("Scaffold", "Movement");
        instance = this;
        PerMovementEvents.register(this::onMovementInput);
    }

    static boolean active() {
        return instance != null && instance.isEnabled();
    }

    static boolean building() {
        return active() && instance.building;
    }

    static boolean boosting() {
        return building() && roofing() && (Boolean) instance.getSetting("Grim Boost", true);
    }

    static boolean roofing() {
        String string = (String) instance.getSetting("Mode", "Andromeda");
        return !"Telly".equals(string) && !"God Bridge".equals(string);
    }

    static boolean telly() {
        return building() && "Telly".equals(instance.getSetting("Mode", "Andromeda"));
    }

    static boolean flooring() {
        return building() && !roofing();
    }

    static boolean laying() {
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        return localPlayer != null
                && building()
                && !boosting()
                && instance.builder.laying(localPlayer);
    }

    static boolean holding() {
        return boosting() && instance.builder.holding();
    }

    static boolean sliding() {
        return boosting() && instance.builder.sliding();
    }

    static boolean mayJump() {
        return !boosting() || !instance.waking && instance.builder.mayJump();
    }

    @Override
    public void onDisable() {
        this.stop();
    }

    private void stop() {
        this.facingBack = false;
        if (this.building) {
            this.building = false;
            this.builder.stop(Minecraft.getInstance().player);
        }
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer localPlayer = minecraft.player;
        if (localPlayer != null && minecraft.level != null) {
            this.rememberTurn();
            boolean bl =
                    BotModule.fighting()
                            || AimAssist.getCurrentTarget() != null
                            || AimAssist.hasSilentRotation() && !Sprint.turning();
            if (!bl
                    && minecraft.gui.screen() == null
                    && !minecraft.options.keyUse.isDown()
                    && !minecraft.options.keyAttack.isDown()
                    && !localPlayer.isUsingItem()
                    && Speed.canHop(localPlayer)
                    && CeilingBuilder.hasBlocks(localPlayer)) {
                boolean bl1 = minecraft.options.keyUp.isDown();
                boolean bl2 = minecraft.options.keyDown.isDown();
                boolean bl3 = minecraft.options.keyLeft.isDown();
                boolean bl4 = minecraft.options.keyRight.isDown();
                boolean bl5 = bl1 != bl2 || bl3 != bl4;
                if (!bl5
                        && localPlayer.onGround()
                        && localPlayer.getDeltaMovement().horizontalDistanceSqr() < 9.0E-6) {
                    this.building = false;
                    this.facingBack = false;
                    this.builder.rest(minecraft, localPlayer);
                } else {
                    this.building = true;
                    float f = Speed.wantedYaw(localPlayer.getYRot(), bl1, bl2, bl3, bl4);
                    boolean bl6 =
                            boosting()
                                    ? Speed.leaping(localPlayer)
                                    : !telly() && this.jumps(minecraft, localPlayer);
                    Sprint.takeTurn();
                    float g = bl5 ? f : localPlayer.getYRot();
                    float h = localPlayer.getXRot();
                    boolean bl7 =
                            this.builder.build(
                                    minecraft, localPlayer, bl5 ? f : Float.NaN, bl6, false);
                    if (bl7) {
                        g = AimAssist.getSilentServerYaw();
                        h = AimAssist.getSilentServerPitch();
                    } else if (this.facingBack
                            && laying()
                            && bl5
                            && Math.abs(Mth.wrapDegrees(f - this.heldHeading)) < 60.0F) {
                        bl7 = true;
                        g = LocalPlayerRotationState.sentYaw;
                        h = LocalPlayerRotationState.sentPitch;
                    }

                    if (!this.facingBack || !bl7) {
                        this.heldHeading = f;
                    }

                    this.facingBack = bl7;
                    AimAssist.setSilentRotation(this.freshTurn(g), h);
                }
            } else {
                this.stop();
            }
        }
    }

    private void rememberTurn() {
        float f = LocalPlayerRotationState.sentYaw;
        if (f != this.lastYaw) {
            this.turns[this.turnIndex] = Math.abs(f - this.lastYaw);
            this.turnIndex = (this.turnIndex + 1) % 4;
            this.lastYaw = f;
        }
    }

    private float freshTurn(float f) {
        float g = RotationGcd.step();

        for (int i = 0; i <= 4; i++) {
            float h = Math.abs(RotationGcd.snapYaw(this.lastYaw, f) - this.lastYaw);
            if (h < 1.9F || !this.repeats(h)) {
                break;
            }

            f += g;
        }

        return f;
    }

    private boolean repeats(float f) {
        for (float g : this.turns) {
            if (Math.abs(g - f) < 0.001F) {
                return true;
            }
        }

        return false;
    }

    private boolean jumps(Minecraft minecraft, LocalPlayer localPlayer) {
        int i = localPlayer.tickCount - this.jumpedAt;
        if (!minecraft.options.keyJump.isDown() || i < 0) {
            this.jumpedAt = localPlayer.tickCount - 10;
            return false;
        } else if (localPlayer.onGround() && i >= 10) {
            this.jumpedAt = localPlayer.tickCount;
            return true;
        } else {
            return false;
        }
    }

    private void onMovementInput(MoveFix.EventMovementInput eventMovementInput) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer localPlayer = minecraft.player;
        this.waking = false;
        if (localPlayer != null && minecraft.level != null && active()) {
            if (boosting() && Speed.gliding(localPlayer)) {
                eventMovementInput.sneak = false;
            }

            if (localPlayer.onGround()
                    && localPlayer.getDeltaMovement().horizontalDistanceSqr() < 9.0E-6
                    && this.builder.roofed(minecraft, localPlayer)) {
                this.waking = true;
                eventMovementInput.jump = false;
            }

            if (laying()) {
                eventMovementInput.sprint = false;
            }

            if (telly()) {
                if (localPlayer.onGround()) {
                    eventMovementInput.jump =
                            !eventMovementInput.sneak
                                    && Speed.moving(eventMovementInput)
                                    && this.builder.mayJump();
                }

                eventMovementInput.sprint =
                        eventMovementInput.forward
                                && !eventMovementInput.sneak
                                && !laying()
                                && Sprint.allowed(localPlayer);
            }

            Vec3 vec3 =
                    !eventMovementInput.sneak
                                    && (boosting() || telly())
                                    && (!Speed.gliding(localPlayer) || this.builder.sliding())
                            ? this.builder.brake()
                            : null;
            if (vec3 != null) {
                float[] f =
                        vec3 == Vec3.ZERO
                                ? new float[2]
                                : MoveFix.bestInputFor(
                                        LocalPlayerRotationState.silentActive
                                                ? LocalPlayerRotationState.tickServerYaw
                                                : localPlayer.getYRot(),
                                        MoveFix.yawOf(vec3.x, vec3.z));
                eventMovementInput.forwardAmount = f[0];
                eventMovementInput.sidewaysAmount = f[1];
                eventMovementInput.syncBooleansFromFloats();
                eventMovementInput.sprint = false;
            }
        }
    }
}
