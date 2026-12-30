package levelzombies.relic;

import levelzombies.Harm;
import levelzombies.ModSounds;
import levelzombies.ability.CrowdControl;
import levelzombies.growth.TickEndQueue;
import levelzombies.myth.Foes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** 부하 열네 종류가 싸우는 방법. 종류마다 1, 5, 10레벨에 하나씩 배운다. */
final class FollowerSkills {
    private static final int MELEE_TICKS = 20;
    private static final int GONE_TICKS = 100;
    private static final double AURA_RANGE = 14;
    private static final int INFECTED_TICKS = 400;
    private static final int MOST_INFECTED = 3;
    /** [마지막 기도]로 살아난 주인의 체력 */
    private static final float PRAYER_HEALTH = 0.3F;

    private final Follower self;
    /** 능력마다 다시 쓸 수 있는 틱. 0은 기본 공격이다. */
    private final int[] ready = new int[4];
    private int swellTicks;
    private int goneUntil;
    /** [호령], [철벽 대형], [복수 명령], 깃발을 받고 있는 틱까지 */
    private int braveUntil;
    private int guardedUntil;
    private int revengeUntil;
    private int bannerUntil;
    /** 돌진하는 방향과 끝나는 틱 */
    private Vec3 dash = Vec3.ZERO;
    private int dashUntil;

    FollowerSkills(Follower self) {
        this.self = self;
    }

    private boolean use(int which, int ticks) {
        if (self.tickCount < ready[which]) return false;
        ready[which] = self.tickCount + ticks;
        return true;
    }

    // ---- 받는 강화 ----

    float boost() {
        int now = self.tickCount;
        return (now < braveUntil ? 1.2F : 1) * (now < revengeUntil ? 1.5F : 1) * (now < bannerUntil ? 1.3F : 1);
    }

    float guard(DamageSource source) {
        return self.tickCount < guardedUntil && !Harm.isAbsolute(source) ? 0.75F : 1;
    }

    /** 지휘관의 영혼이 세운 깃발 */
    void rally(int ticks) {
        bannerUntil = self.tickCount + ticks;
    }

    private static List<Follower> crew(Player owner) {
        return owner.level().getEntitiesOfClass(Follower.class, owner.getBoundingBox().inflate(AURA_RANGE), follower -> follower.isOwnedBy(owner) && follower.isAlive());
    }

    // ---- 싸우지 않아도 하는 일 ----

    void support(Player owner) {
        if (self.tickCount < dashUntil) dashOn();
        switch (self.breed()) {
            case HEALER -> heal(owner);
            case COMMANDER -> command(owner);
            case CREEPER -> {
                if (self.isGone() && self.tickCount >= goneUntil) comeBack(owner);
            }
            case ENDERMAN -> {
                if (self.knows(1)) sendAway(owner);
            }
            default -> { }
        }
    }

    private void heal(Player owner) {
        if (owner.getHealth() < owner.getMaxHealth() && self.distanceToSqr(owner) < 144 && use(1, 60)) {
            owner.heal(2 + self.rank() / 10F);
            RelicCue.HEAL.show(owner, self, 0, List.of(self.position()));
            Crown.sound(owner, ModSounds.HEAL, 0.5F, 1.3F);
        }
        if (!self.knows(1) || self.tickCount < ready[2]) return;
        List<Follower> hurt = crew(owner).stream().filter(other -> other.getHealth() < other.getMaxHealth() * 0.9F).toList();
        if (hurt.isEmpty() || !use(2, 100)) return;
        for (Follower other : hurt) {
            other.heal(4 + self.rank() / 4F);
            RelicCue.HEAL.show(other, self, 0, List.of(self.position()));
        }
    }

    /** [마지막 기도] 주인이 죽을 때 힐러가 대신 쓰러진다. */
    static boolean pray(Player owner) {
        for (Follower healer : crew(owner)) {
            if (healer.breed() != Breed.HEALER || !healer.knows(2)) continue;
            owner.setHealth(owner.getMaxHealth() * PRAYER_HEALTH);
            owner.invulnerableTime = 40;
            RelicCue.PRAYER.show(owner, healer, 0, List.of(healer.position()));
            Crown.sound(owner, ModSounds.RESURRECT, 1, 1.1F);
            healer.hurt(healer.damageSources().fellOutOfWorld(), Float.MAX_VALUE);
            return true;
        }
        return false;
    }

    private void command(Player owner) {
        if (self.tickCount % 20 != 0) return;
        List<Follower> crew = crew(owner);
        for (Follower other : crew) {
            other.skills.braveUntil = other.tickCount + 30;
            if (self.knows(1)) other.skills.guardedUntil = other.tickCount + 30;
        }
        LivingEntity attacker = owner.getLastHurtByMob();
        boolean hurt = attacker != null && attacker.isAlive() && owner.tickCount - owner.getLastHurtByMobTimestamp() < 25 && self.isPrey(attacker);
        if (hurt && self.knows(2) && use(3, 200)) {
            for (Follower other : crew) {
                other.skills.revengeUntil = other.tickCount + 100;
                other.setTarget(attacker);
            }
            RelicCue.COMMAND.show(self, attacker, AURA_RANGE, List.of());
            Crown.sound(self, ModSounds.COMMAND, 1, 1);
        } else if (self.getTarget() != null && use(1, 160)) {
            RelicCue.COMMAND.show(self, null, AURA_RANGE, List.of());
            Crown.sound(self, ModSounds.BATTLE_CRY, 0.8F, 1);
        }
    }

    /** [적 옮기기] 주인에게 붙은 적을 멀리 보낸다. */
    private void sendAway(Player owner) {
        if (self.tickCount % 10 != 0 || self.tickCount < ready[2]) return;
        for (LivingEntity foe : Foes.around(owner, owner.position(), 4)) {
            if (Foes.isBoss(foe) || foe.isPassenger() || !self.isPrey(foe)) continue;
            Vec3 from = foe.position();
            Vec3 away = from.subtract(owner.position()).multiply(1, 0, 1).normalize();
            if (!foe.randomTeleport(from.x + away.x * 12, from.y + 1, from.z + away.z * 12, false)) continue;
            use(2, 160);
            foe.ejectPassengers();
            RelicCue.SWAP.showFrom(self, from, foe.position(), 0);
            foe.playSound(SoundEvents.ENDERMAN_TELEPORT, 1, 0.8F);
            return;
        }
    }

    // ---- 싸움 ----

    private boolean isNear(LivingEntity target, double more) {
        double reach = (self.getBbWidth() + target.getBbWidth()) / 2 + more;
        Vec3 gap = target.position().subtract(self.position());
        return gap.x * gap.x + gap.z * gap.z <= reach * reach && gap.y < self.getBbHeight() + 1 && gap.y > -target.getBbHeight() - 1;
    }

    void fight(LivingEntity target) {
        if (self.isGone() || self.tickCount < dashUntil) return;
        self.getLookControl().setLookAt(target, 40, 40);
        double range = self.breed().range;
        boolean sees = self.getSensing().hasLineOfSight(target);
        boolean there = range == 0 ? isNear(target, 0.6) : sees && self.distanceToSqr(target) < range * range;
        if (there) self.getNavigation().stop();
        else if (self.tickCount % 5 == 0) self.getNavigation().moveTo(target, isBloodhound(target) ? 1.5 : 1.2);
        if (!sees) return;
        switch (self.breed()) {
            case ZOMBIE -> {
                if (self.knows(1)) leap(target, 100);
                if (melee(target, 1)) self.heal(1);
            }
            case SKELETON -> {
                if (there && use(0, 32)) shoot(target);
            }
            case SPIDER -> {
                leap(target, 60);
                melee(target, 1);
                if (self.knows(1) && self.distanceToSqr(target) < 100 && !Foes.isBoss(target) && use(2, 160)) web(target);
            }
            case CREEPER -> creep(target);
            case TRIDENT -> {
                if (self.knows(1) && self.distanceToSqr(target) < 64 && use(2, 140)) dash(target, 8);
                else if (there && use(0, 44)) throwTrident(target, self.knows(2) ? 3 : 1);
            }
            case KILLER -> {
                if (melee(target, isBloodhound(target) ? 1.3F : 1) && self.knows(1)) Bleed.add(target, self);
            }
            case HEALER -> melee(target, 1);
            case HORSEMAN -> ride(target, there);
            case COMMANDER -> melee(target, 1);
            case STORM_TRIDENT -> storm(target, there);
            case ENDERMAN -> {
                if (!isNear(target, 1.2) && use(1, 50)) blink(target);
                if (melee(target, 1) && self.knows(2) && use(3, 80)) slash(1);
            }
            case BLAZE -> {
                if (self.knows(2) && use(3, 260)) fireRain(target);
                else if (there && use(0, 60)) for (int i = 0; i < 3; i++) TickEndQueue.add(i * 5, () -> fireball(target));
            }
            case WITHER_SKELETON -> {
                if (melee(target, 1)) {
                    target.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, self.knows(2) ? 1 : 0), self);
                    if (self.knows(2) && use(3, 80)) slash(0.9F);
                } else if (self.knows(1) && !isNear(target, 3) && use(2, 90)) {
                    skull(target);
                }
            }
            case LORD -> lord(target);
        }
    }

    /** 닿으면 때린다. 맞았으면 true */
    private boolean melee(LivingEntity target, float share) {
        if (!isNear(target, 1) || !use(0, MELEE_TICKS)) return false;
        self.swing(InteractionHand.MAIN_HAND);
        if (!self.strike(target, self.power() * share)) return false;
        target.knockback(0.3, self.getX() - target.getX(), self.getZ() - target.getZ());
        return true;
    }

    /** 멀리 있는 적에게 뛰어든다. */
    private void leap(LivingEntity target, int ticks) {
        double far = self.distanceTo(target);
        if (far < 3 || far > 9 || !self.onGround() || !use(1, ticks)) return;
        Vec3 gap = target.position().subtract(self.position());
        self.setDeltaMovement(gap.x * 0.16, 0.42 + Math.max(0, gap.y) * 0.09, gap.z * 0.16);
        self.hasImpulse = true;
        self.playSound(ModSounds.LEAP, 0.6F, 1.1F);
    }

    // ---- 스켈레톤 ----

    private void shoot(LivingEntity target) {
        int count = self.knows(1) ? 2 : 1;
        for (int i = 0; i < count; i++) {
            TickEndQueue.add(i * 5, () -> {
                if (!self.isAlive() || !target.isAlive()) return;
                Arrow arrow = new Arrow(self.level(), self);
                if (self.knows(2)) arrow.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
                fire(arrow, target, 1.7F);
                self.playSound(SoundEvents.SKELETON_SHOOT, 1, 1);
            });
        }
        self.swing(InteractionHand.MAIN_HAND);
    }

    private void fire(AbstractArrow shot, LivingEntity target, float speed) {
        double x = target.getX() - self.getX(), z = target.getZ() - self.getZ(), y = target.getY(0.4) - shot.getY();
        shot.shoot(x, y + Math.sqrt(x * x + z * z) * 0.18 / speed / speed * 2, z, speed, 2);
        shot.pickup = AbstractArrow.Pickup.DISALLOWED;
        self.level().addFreshEntity(shot);
        // 박힌 화살이 쌓이지 않게 한다.
        TickEndQueue.add(100, shot::discard);
    }

    // ---- 거미 ----

    private void web(LivingEntity target) {
        CrowdControl.hold(target, 40);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1), self);
        RelicCue.WEB.show(target);
        self.playSound(ModSounds.LORD_WEB, 0.7F, 1.2F);
    }

    // ---- 크리퍼 ----

    private void creep(LivingEntity target) {
        boolean near = isNear(target, 2);
        if (!near && swellTicks == 0) return;
        if (!near && !isNear(target, 5)) {
            swellTicks = 0;
            self.swell(false);
            return;
        }
        if (swellTicks++ == 0) {
            self.swell(true);
            self.playSound(SoundEvents.CREEPER_PRIMED, 1, 0.6F);
        }
        self.getNavigation().stop();
        if (swellTicks < 28) return;
        swellTicks = 0;
        self.swell(false);
        Vec3 place = self.position();
        blast(place, 1);
        if (self.knows(2)) TickEndQueue.add(14, () -> blast(place, 0.7F));
        // 터져도 죽지 않고 잠시 뒤 주인 곁에서 다시 나온다.
        self.setGone(true);
        self.setTarget(null);
        goneUntil = self.tickCount + GONE_TICKS;
    }

    private void blast(Vec3 place, float share) {
        Player owner = self.owner();
        if (owner == null || self.isRemoved()) return;
        boolean charged = self.knows(1);
        double reach = charged ? 4.5 : 3.5;
        if (charged) RelicCue.LIGHTNING.showAt(self, place, 0);
        RelicCue.SLAM.showAt(self, place, reach);
        self.level().playSound(null, place.x, place.y, place.z, SoundEvents.GENERIC_EXPLODE, self.getSoundSource(), 1.5F, 1.1F);
        for (LivingEntity foe : Foes.around(owner, place.add(0, 0.8, 0), reach)) {
            self.strike(foe, self.power() * share * (charged ? 1.4F : 1), Harm.by(self, Harm.MOB_BLAST));
            foe.knockback(0.8, place.x - foe.getX(), place.z - foe.getZ());
        }
    }

    private void comeBack(Player owner) {
        self.moveTo(owner.getX(), owner.getY(), owner.getZ(), self.getYRot(), 0);
        self.setGone(false);
        RelicCue.CALLED.show(self);
        self.playSound(ModSounds.RAISE_DEAD, 0.5F, 1.4F);
    }

    // ---- 삼지창 ----

    private void throwTrident(LivingEntity target, int count) {
        self.swing(InteractionHand.MAIN_HAND);
        for (int i = 0; i < count; i++) {
            ThrownTrident trident = new ThrownTrident(self.level(), self, new ItemStack(Items.TRIDENT));
            fire(trident, target, 1.8F);
            trident.setDeltaMovement(trident.getDeltaMovement().yRot((i - (count - 1) / 2F) * 0.22F));
        }
        self.playSound(SoundEvents.DROWNED_SHOOT, 1, 1);
    }

    private void storm(LivingEntity target, boolean there) {
        Player owner = self.owner();
        if (owner == null) return;
        if (self.knows(2) && !isNear(target, 3) && self.distanceToSqr(target) < 256 && use(3, 120)) {
            Vec3 from = self.position();
            if (self.randomTeleport(target.getX(), target.getY(), target.getZ(), false)) {
                lightning(target, 1);
                RelicCue.LIGHTNING.showAt(self, from, 0);
                return;
            }
        }
        if (self.knows(1) && use(2, 200)) {
            for (LivingEntity foe : Foes.around(owner, target.position(), 7)) if (self.isPrey(foe)) lightning(foe, 0.7F);
        } else if (there && use(0, 44)) {
            throwTrident(target, 1);
        }
    }

    /** 삼지창이 맞은 자리에 번개가 친다. */
    void onTridentHit(LivingEntity victim) {
        if (self.breed() == Breed.STORM_TRIDENT) lightning(victim, 0.5F);
    }

    private void lightning(LivingEntity victim, float share) {
        RelicCue.LIGHTNING.showAt(self, victim.position(), 0);
        ModSounds.playAt(self.level(), victim.position(), ModSounds.BOLT, 0.8F, 1);
        TickEndQueue.add(() -> self.strike(victim, self.power() * share, Harm.by(self, Harm.MOB_MAGIC)));
    }

    // ---- 돌진 ----

    private void dash(LivingEntity target, int ticks) {
        dash = target.position().subtract(self.position()).multiply(1, 0, 1).normalize();
        dashUntil = self.tickCount + ticks;
        self.getNavigation().stop();
        RelicCue.DASH.show(self, null, ticks / 20.0, List.of());
        self.playSound(self.breed() == Breed.TRIDENT ? SoundEvents.TRIDENT_RIPTIDE_1 : ModSounds.WARN_CHARGE_B, 1, 1);
    }

    private void dashOn() {
        self.setDeltaMovement(dash.x * 0.85, self.horizontalCollision ? 0.4 : self.getDeltaMovement().y, dash.z * 0.85);
        self.hasImpulse = true;
        self.setYRot((float) Math.toDegrees(Math.atan2(-dash.x, dash.z)));
        self.yBodyRot = self.getYRot();
        if (self.tickCount % 2 != 0) return;
        for (LivingEntity foe : self.level().getEntitiesOfClass(LivingEntity.class, self.getBoundingBox().inflate(0.7), self::isPrey)) {
            if (foe.invulnerableTime > 10 || !self.strike(foe, self.power() * 1.2F)) continue;
            foe.knockback(0.9, -dash.x, -dash.z);
        }
    }

    private void ride(LivingEntity target, boolean there) {
        if (self.knows(2) && use(3, 300)) {
            riders(target);
        } else if (self.distanceToSqr(target) < 100 && use(1, 90)) {
            dash(target, 12);
        } else if (self.knows(1) && use(0, 30)) {
            fire(new Arrow(self.level(), self), target, 1.8F);
            self.playSound(SoundEvents.SKELETON_SHOOT, 1, 0.9F);
        } else if (!self.knows(1)) {
            melee(target, 1);
        }
        // 달리면서 쏘므로 멈추지 않는다.
        if (there && self.knows(1) && self.tickCount % 20 == 0) {
            Vec3 side = target.position().subtract(self.position()).multiply(1, 0, 1).normalize().yRot((float) Math.PI / 2).scale(self.tickCount / 100 % 2 == 0 ? 6 : -6);
            self.getNavigation().moveTo(self.getX() + side.x, self.getY(), self.getZ() + side.z, 1.2);
        }
    }

    /** [유령 기마대] 유령 말 셋이 적을 뚫고 지나간다. */
    private void riders(LivingEntity target) {
        Player owner = self.owner();
        if (owner == null) return;
        Vec3 way = target.position().subtract(self.position()).multiply(1, 0, 1).normalize(), from = target.position().subtract(way.scale(7));
        RelicCue.RIDERS.showFrom(self, from, target.position(), 14);
        self.playSound(ModSounds.GHOST_RIDERS, 1, 1);
        TickEndQueue.add(12, () -> {
            for (LivingEntity foe : Foes.around(owner, from.add(way.scale(7)).add(0, 1, 0), 7)) {
                Vec3 gap = foe.position().subtract(from);
                if (Math.abs(gap.x * way.z - gap.z * way.x) > 3.2) continue;
                self.strike(foe, self.power() * 1.6F);
                foe.knockback(0.8, -way.x, -way.z);
            }
        });
    }

    // ---- 엔더맨, 위더 스켈레톤 ----

    private void blink(LivingEntity target) {
        Vec3 from = self.position(), behind = target.position().subtract(Vec3.directionFromRotation(0, target.yBodyRot).scale(1.4));
        if (!self.randomTeleport(behind.x, behind.y, behind.z, false)) return;
        self.playSound(SoundEvents.ENDERMAN_TELEPORT, 1, 1);
        RelicCue.SWAP.showFrom(self, from, self.position(), 0);
    }

    /** 앞을 넓게 벤다. */
    private void slash(float share) {
        Vec3 look = Vec3.directionFromRotation(0, self.yHeadRot), front = self.position().add(look);
        RelicCue.SLASH_WIDE.showFrom(self, self.position(), front, 4);
        self.playSound(ModSounds.SLASH, 1, 0.9F);
        for (LivingEntity foe : self.level().getEntitiesOfClass(LivingEntity.class, self.getBoundingBox().inflate(4, 1, 4), self::isPrey)) {
            Vec3 gap = foe.position().subtract(self.position()).multiply(1, 0, 1);
            if (gap.lengthSqr() > 0.5 && gap.normalize().dot(look) < 0.3) continue;
            self.strike(foe, self.power() * share);
            if (self.breed() == Breed.WITHER_SKELETON) foe.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1), self);
        }
    }

    private void skull(LivingEntity target) {
        Vec3 from = self.getEyePosition(), way = target.position().add(0, target.getBbHeight() / 2, 0).subtract(from);
        WitherSkull skull = new WitherSkull(self.level(), self, way.x, way.y, way.z);
        skull.setPos(from.x, from.y, from.z);
        self.level().addFreshEntity(skull);
        self.swing(InteractionHand.MAIN_HAND);
        self.playSound(SoundEvents.WITHER_SHOOT, 0.5F, 1.2F);
    }

    // ---- 블레이즈 ----

    private void fireball(LivingEntity target) {
        if (!self.isAlive() || !target.isAlive()) return;
        Vec3 from = self.getEyePosition(), way = target.position().add(0, target.getBbHeight() / 2, 0).subtract(from);
        SmallFireball ball = new SmallFireball(self.level(), self, way.x, way.y, way.z);
        ball.setPos(from.x, from.y, from.z);
        self.level().addFreshEntity(ball);
        self.playSound(SoundEvents.BLAZE_SHOOT, 0.8F, 1);
    }

    private void fireRain(LivingEntity target) {
        Player owner = self.owner();
        if (owner == null) return;
        Vec3 place = target.position();
        RelicCue.FIRE_RAIN.showAt(self, place, 5);
        self.playSound(ModSounds.WARN_EXPLODE, 0.8F, 1.2F);
        for (int i = 0; i < 4; i++) {
            TickEndQueue.add(16 + i * 8, () -> {
                if (self.isRemoved()) return;
                ModSounds.playAt(self.level(), place, ModSounds.EXPLODE, 0.5F, 1.4F);
                for (LivingEntity foe : Foes.around(owner, place.add(0, 1, 0), 5)) {
                    self.strike(foe, self.power() * 0.6F);
                    foe.setSecondsOnFire(4);
                }
            });
        }
    }

    // ---- 망자의 군주 ----

    private void lord(LivingEntity target) {
        Player owner = self.owner();
        if (owner == null) return;
        if (self.knows(2) && isNear(target, 7) && use(3, 260)) {
            RelicCue.ROAR.show(self, null, 9, List.of());
            Crown.sound(self, ModSounds.LORD_ROAR, 1.2F, 1.1F);
            for (LivingEntity foe : Foes.around(owner, self.position(), 9)) {
                if (Foes.isBoss(foe)) continue;
                foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 1), self);
                foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1), self);
            }
            for (Follower other : crew(owner)) other.skills.braveUntil = other.tickCount + 120;
        } else if (self.knows(1) && isNear(target, 2) && use(2, 110)) {
            Vec3 place = self.position();
            self.swing(InteractionHand.MAIN_HAND);
            TickEndQueue.add(12, () -> {
                if (!self.isAlive()) return;
                RelicCue.SLAM.showAt(self, place, 5);
                Crown.sound(self, ModSounds.LORD_SLAM, 1, 1.1F);
                for (LivingEntity foe : Foes.around(owner, place.add(0, 1, 0), 5)) {
                    if (!self.strike(foe, self.power() * 1.2F) || Foes.isBoss(foe)) continue;
                    foe.setDeltaMovement(foe.getDeltaMovement().add(0, 0.55, 0));
                    foe.hurtMarked = true;
                }
            });
        } else {
            melee(target, 1);
        }
    }

    // ---- 그 밖 ----

    /** [피 냄새] 체력이 절반도 안 남은 적에게 더 빠르고 세다. */
    private boolean isBloodhound(LivingEntity target) {
        return self.breed() == Breed.KILLER && self.knows(2) && target.getHealth() < target.getMaxHealth() / 2;
    }

    /** 이 부하가 적을 잡았을 때 */
    void onKill(Player owner, LivingEntity victim) {
        if (self.breed() != Breed.ZOMBIE || self.captive() == null || !self.knows(2)) return;
        long infected = crew(owner).stream().filter(other -> other.captive() == null).count();
        if (infected < MOST_INFECTED) Follower.raise(owner, Math.max(1, self.rank() / 2), victim.position(), INFECTED_TICKS);
    }

    /** [불의 방패] 붙어서 때린 적이 불탄다. */
    void onHurtBy(LivingEntity attacker) {
        if (self.breed() == Breed.BLAZE && self.knows(1) && self.isPrey(attacker)) attacker.setSecondsOnFire(5);
    }
}
