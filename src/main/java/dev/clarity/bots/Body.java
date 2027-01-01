package dev.clarity.bots;

import java.util.List;
import dev.clarity.compat.Swings;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.AbstractWindCharge;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public interface Body {
    Player me();

    LivingEntity foe();

    Vec3 foePos();

    Vec3 foeRaw();

    List<Body.Gem> gems();

    default int shotLag() {
        return 0;
    }

    default List<Body.Shot> shots() {
        return this.me()
                .level()
                .getEntitiesOfClass(
                        Projectile.class,
                        this.me().getBoundingBox().inflate(48.0),
                        projectile ->
                                projectile.getOwner() == this.foe()
                                        && projectile.tickCount >= this.shotLag()
                                        && (projectile instanceof ThrownEnderpearl
                                                || projectile instanceof AbstractWindCharge))
                .stream()
                .map(
                        projectile ->
                                new Body.Shot(
                                        projectile instanceof ThrownEnderpearl,
                                        projectile.position(),
                                        projectile.getDeltaMovement()))
                .toList();
    }

    default float hp() {
        return this.me().getHealth() + this.me().getAbsorptionAmount();
    }

    default boolean covered() {
        return this.me().getOffhandItem().is(Items.TOTEM_OF_UNDYING);
    }

    default int trip() {
        return 0;
    }

    default int mySafe() {
        return this.me().getInvulnerableTime();
    }

    default Body.Seen foeSeen() {
        LivingEntity livingEntity = this.foe();
        return new Body.Seen(
                livingEntity.isSwinging(),
                Swings.time(livingEntity),
                livingEntity.isSprinting(),
                livingEntity.getInvulnerableTime());
    }

    default Body.Aim atFoe() {
        return new Body.Aim() {
            @Override
            public Vec3 point(Vec3 vec3) {
                Vec3 vec31 = Body.this.foePos();
                double d = Body.this.foe().getBbHeight();
                return new Vec3(
                        vec31.x,
                        Math.max(vec31.y + d * 0.15, Math.min(vec3.y, vec31.y + d * 0.88)),
                        vec31.z);
            }

            @Override
            public AABB box() {
                return Body.this
                        .foe()
                        .getBoundingBox()
                        .move(Body.this.foePos().subtract(Body.this.foe().position()));
            }
        };
    }

    void look(Body.Aim aim);

    default void turnLimit(double d) {}

    float yaw();

    float pitch();

    void move(int i, int j, boolean bl, boolean bl1, boolean bl2);

    HitResult aimed(double d);

    void attack();

    void strike(double d);

    void jab();

    void use();

    void toss();

    void holdUse(boolean bl);

    void slot(int i);

    void swapHands();

    default boolean still() {
        return true;
    }

    void swapInventory(int i, int j);

    int lag();

    interface Aim {
        Vec3 point(Vec3 vec3);

        AABB box();
    }

    record Gem(int id, Vec3 at) {}

    record Seen(boolean swinging, int swingTime, boolean sprint, int safe) {}

    record Shot(boolean pearl, Vec3 at, Vec3 speed) {}
}
