package dev.clarity.bots;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.Random;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class HumanBody implements Body {
    private final Body body;
    private final Random random = new Random();
    private final ArrayDeque<HumanBody.Moment> memory = new ArrayDeque<>();
    private final HashMap<Integer, Integer> spotted = new HashMap<>();
    private Skill skill = Skill.BEST;
    private LivingEntity last;
    private double offYaw;
    private double offPitch;
    private int swing = -1;
    private int slip;
    private int check;
    private int ticks;
    private int bare;

    public HumanBody(Body body) {
        this.body = body;
    }

    public HumanBody skill(Skill skill) {
        this.skill = skill;
        return this;
    }

    public void begin() {
        LivingEntity livingEntity = this.body.foe();
        if (livingEntity != this.last) {
            this.memory.clear();
            this.swing = -1;
            this.slip = 0;
            this.last = livingEntity;
        }

        if (livingEntity != null) {
            this.ticks++;
            this.bare = this.body.covered() ? 0 : this.bare + 1;
            List<Body.Gem> list = this.body.gems();
            this.spotted
                    .keySet()
                    .removeIf(integer -> list.stream().noneMatch(gem1 -> gem1.id() == integer));

            for (Body.Gem gem : (Iterable<Body.Gem>) list) {
                this.spotted.putIfAbsent(gem.id(), this.ticks);
            }

            this.memory.addLast(
                    new HumanBody.Moment(
                            this.body.foePos(), this.body.foeRaw(), this.body.foeSeen()));

            while (this.memory.size() > this.skill.reaction() + 1) {
                this.memory.pollFirst();
            }

            this.offYaw =
                    this.offYaw * 0.85 + this.random.nextGaussian() * this.skill.error() * 0.527;
            this.offPitch =
                    this.offPitch * 0.85 + this.random.nextGaussian() * this.skill.error() * 0.3;
            if (this.slip > 0) {
                this.slip--;
            } else if (++this.check >= 10) {
                this.check = 0;
                if (this.random.nextDouble() < this.skill.mistakes()) {
                    this.slip = 6 + this.random.nextInt(9);
                }
            }

            if (this.swing > 0 && --this.swing == 0) {
                this.swing = -1;
                if (this.body.aimed(3.0) instanceof EntityHitResult entityHitResult
                        && entityHitResult.getEntity() == livingEntity) {
                    this.body.attack();
                }
            }
        }
    }

    @Override
    public void look(final Body.Aim aim) {
        this.body.turnLimit(this.skill.turn());
        this.body.look(
                new Body.Aim() {
                    private Vec3 shift(Vec3 vec3, Vec3 vec31) {
                        Vec3 vec32 = vec31.subtract(vec3);
                        double d = Math.sqrt(vec32.x * vec32.x + vec32.z * vec32.z);
                        double e = Math.toRadians(HumanBody.this.offYaw);
                        double f = vec32.x * Math.cos(e) - vec32.z * Math.sin(e);
                        double g = vec32.x * Math.sin(e) + vec32.z * Math.cos(e);
                        return new Vec3(
                                f - vec32.x,
                                -d * Math.tan(Math.toRadians(HumanBody.this.offPitch)),
                                g - vec32.z);
                    }

                    @Override
                    public Vec3 point(Vec3 vec3) {
                        Vec3 vec31 = aim.point(vec3);
                        return vec31.add(this.shift(vec3, vec31));
                    }

                    @Override
                    public AABB box() {
                        AABB aABB = aim.box();
                        return aABB == null
                                ? null
                                : aABB.move(
                                        this.shift(
                                                HumanBody.this.body.me().getEyePosition(),
                                                aABB.getCenter()));
                    }
                });
    }

    @Override
    public void move(int i, int j, boolean bl, boolean bl1, boolean bl2) {
        if (this.slip > 0) {
            this.body.move(1, 0, false, false, true);
        } else {
            this.body.move(i, j, bl, bl1, bl2);
        }
    }

    @Override
    public void attack() {
        if (this.skill.late() == 0) {
            this.body.attack();
        } else if (this.swing <= 0) {
            int i = this.random.nextInt(this.skill.late() + 1);
            if (i == 0) {
                this.body.attack();
            } else {
                this.swing = i;
            }
        }
    }

    @Override
    public void strike(double d) {
        this.body.strike(d);
    }

    @Override
    public void jab() {
        this.body.jab();
    }

    @Override
    public List gems() {
        return this.skill.reaction() == 0
                ? this.body.gems()
                : this.body.gems().stream()
                        .filter(
                                gem ->
                                        this.ticks - this.spotted.getOrDefault(gem.id(), this.ticks)
                                                >= this.skill.reaction())
                        .toList();
    }

    @Override
    public int shotLag() {
        return this.body.shotLag() + this.skill.reaction();
    }

    @Override
    public List<Body.Shot> shots() {
        return this.body.shots();
    }

    @Override
    public float hp() {
        return this.body.hp();
    }

    @Override
    public boolean covered() {
        return this.body.covered() || this.bare > 0 && this.bare <= this.skill.reaction();
    }

    @Override
    public Player me() {
        return this.body.me();
    }

    @Override
    public LivingEntity foe() {
        return this.body.foe();
    }

    @Override
    public Vec3 foePos() {
        return this.skill.reaction() != 0 && !this.memory.isEmpty()
                ? ((HumanBody.Moment) this.memory.peekFirst()).pos()
                : this.body.foePos();
    }

    @Override
    public Vec3 foeRaw() {
        return this.skill.reaction() != 0 && !this.memory.isEmpty()
                ? ((HumanBody.Moment) this.memory.peekFirst()).raw()
                : this.body.foeRaw();
    }

    @Override
    public Body.Seen foeSeen() {
        return this.memory.isEmpty()
                ? this.body.foeSeen()
                : ((HumanBody.Moment) this.memory.peekFirst()).seen();
    }

    @Override
    public int trip() {
        return this.body.trip();
    }

    @Override
    public int mySafe() {
        return this.body.mySafe();
    }

    @Override
    public float yaw() {
        return this.body.yaw();
    }

    @Override
    public float pitch() {
        return this.body.pitch();
    }

    @Override
    public HitResult aimed(double d) {
        return this.body.aimed(d);
    }

    @Override
    public void toss() {
        this.body.toss();
    }

    @Override
    public void use() {
        this.body.use();
    }

    @Override
    public void holdUse(boolean bl) {
        this.body.holdUse(bl);
    }

    @Override
    public void slot(int i) {
        this.body.slot(i);
    }

    @Override
    public void swapHands() {
        this.body.swapHands();
    }

    @Override
    public boolean still() {
        return this.body.still();
    }

    @Override
    public void swapInventory(int i, int j) {
        this.body.swapInventory(i, j);
    }

    @Override
    public int lag() {
        return this.body.lag() + this.skill.reaction();
    }

    private record Moment(Vec3 pos, Vec3 raw, Body.Seen seen) {}
}
