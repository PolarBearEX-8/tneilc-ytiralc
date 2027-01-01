package dev.clarity.modules.utility;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import dev.clarity.friends.FriendManager;
import dev.clarity.friends.Friends;
import dev.clarity.modules.ModuleBase;
import dev.clarity.util.UiSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class MiddleClickFriend extends ModuleBase {
    private static MiddleClickFriend instance;

    public MiddleClickFriend() {
        super("Middle Click Friend", "Utility");
        instance = this;
    }

    public static boolean onMiddleClick() {
        MiddleClickFriend middleClickFriend = instance;
        if (middleClickFriend != null && middleClickFriend.isEnabled()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null
                    && minecraft.level != null
                    && minecraft.gui.screen() == null) {
                Player player = middleClickFriend.pick(minecraft);
                if (player == null) {
                    return false;
                }

                String string = Friends.uuidOf(player);
                String string1 = Friends.nameOf(player);
                String string2 = (String) middleClickFriend.getSetting("Action", "Toggle");
                boolean bl = FriendManager.get(string, string1) != null;
                if (bl && "Toggle".equals(string2)) {
                    FriendManager.remove(string, string1);
                    if ((Boolean) middleClickFriend.getSetting("Notify", true)) {
                        Friends.alert(string1, "removed from friends", false, UiSounds.Sound.CHIME_DOWN);
                    }
                } else if (!bl) {
                    FriendManager.add(string, string1);
                    if ((Boolean) middleClickFriend.getSetting("Notify", true)) {
                        Friends.alert(string1, "added to friends", true, UiSounds.Sound.SUCCESS);
                    }
                } else if ((Boolean) middleClickFriend.getSetting("Notify", true)) {
                    Friends.alert(string1, "is already a friend", true);
                }

                return (Boolean) middleClickFriend.getSetting("Cancel Pick Block", true);
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private Player pick(Minecraft minecraft) {
        double d = (Double) this.getSetting("Range", 64.0);
        boolean bl = (Boolean) this.getSetting("Through Walls", false);
        if (minecraft.crosshairPickEntity instanceof Player player && player != minecraft.player) {
            return player;
        } else {
            Vec3 vec31 = minecraft.player.getEyePosition();
            Vec3 vec32 = minecraft.player.getViewVector(1.0F);
            Vec3 vec3 = vec31.add(vec32.scale(d));
            if (!bl) {
                BlockHitResult blockHitResult =
                        minecraft.level.clip(
                                new ClipContext(
                                        vec31, vec3, Block.COLLIDER, Fluid.NONE, minecraft.player));
                if (blockHitResult != null && blockHitResult.getType() != Type.MISS) {
                    vec3 = blockHitResult.getLocation();
                }
            }

            Player player2 = null;
            double e = Double.MAX_VALUE;

            for (Player player1 : minecraft.level.players()) {
                if (player1 != minecraft.player
                        && player1.isAlive()
                        && !player1.isSpectator()
                        && !(player1.distanceToSqr(minecraft.player) > (d + 2.0) * (d + 2.0))) {
                    double f = 0.1 + Math.min(0.6, vec31.distanceTo(player1.position()) * 0.01);
                    AABB aABB = player1.getBoundingBox().inflate(f);
                    Optional<Vec3> optional = aABB.clip(vec31, vec3);
                    if (!optional.isEmpty()) {
                        double g = vec31.distanceToSqr((Vec3) optional.get());
                        if (g < e) {
                            e = g;
                            player2 = player1;
                        }
                    }
                }
            }

            return player2;
        }
    }
}
