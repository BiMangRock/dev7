package levelzombies.relic;

import levelzombies.Harm;
import levelzombies.ModSounds;
import levelzombies.growth.TickEndQueue;
import levelzombies.myth.Foes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** [분신 쇼]의 잭. 빨강은 물약과 카드를 던지고, 파랑은 상자를 깔고 끌어당기고, 검정은 조커를 뿌린다. */
public final class JackClone extends Friend {
    public static final int RED = 0;
    public static final int BLUE = 1;
    public static final int BLACK = 2;
    private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(JackClone.class, EntityDataSerializers.INT);
    private static final double RANGE = 11;

    private int ticksLeft;
    private float power = 5;
    private int nextAct = 20;
    private int acts;

    public JackClone(EntityType<? extends JackClone> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.MOVEMENT_SPEED, 0.33);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(COLOR, RED);
    }

    static void call(Player player, int color, float turn, int ticks, float power) {
        JackClone clone = RelicItems.JACK_CLONE.get().create(player.level());
        if (clone == null) return;
        Vec3 place = player.position().add(Vec3.directionFromRotation(0, player.getYRot() + turn).scale(2.2));
        if (!player.level().noCollision(clone.getDimensions(clone.getPose()).makeBoundingBox(place))) place = player.position();
        clone.setOwner(player);
        clone.entityData.set(COLOR, color);
        clone.ticksLeft = ticks;
        clone.power = power;
        clone.nextAct += color * 8;
        clone.moveTo(place.x, place.y, place.z, player.getYRot(), 0);
        clone.yHeadRot = clone.yBodyRot = player.getYRot();
        player.level().addFreshEntity(clone);
        // 주변의 적이 분신에게 속는다.
        for (LivingEntity foe : Foes.around(player, place, 10)) if (foe instanceof Mob mob && !Foes.isBoss(foe) && mob.getTarget() == player && player.getRandom().nextInt(3) == 0) mob.setTarget(clone);
    }

    public int color() {
        return entityData.get(COLOR);
    }

    @Override
    protected void support(Player owner) {
        if (--ticksLeft <= 0) leave();
    }

    @Override
    protected void leave() {
        if (isRemoved()) return;
        RelicCue.JACK_LEFT.showAt(this, position(), 0);
        playSound(ModSounds.VANISH, 0.7F, 1.3F);
        discard();
    }

    /** 진짜가 아니어서 맞아도 다치지 않는다. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        return Harm.isAbsolute(source) && super.hurt(source, amount);
    }

    @Override
    protected void fight(LivingEntity target) {
        getLookControl().setLookAt(target, 60, 40);
        boolean near = distanceToSqr(target) < RANGE * RANGE && getSensing().hasLineOfSight(target);
        if (near) getNavigation().stop();
        else if (tickCount % 8 == 0) getNavigation().moveTo(target, 1.2);
        if (!near || tickCount < nextAct) return;
        acts++;
        nextAct = tickCount + 26;
        switch (color()) {
            case RED -> {
                if (acts % 2 == 0) cards(target);
                else potion(target);
            }
            case BLUE -> {
                if (acts % 3 == 0) pull();
                else trick(target);
            }
            default -> cards(target);
        }
    }

    private void potion(LivingEntity target) {
        Vec3 goal = target.position();
        RelicCue.POTION.show(this, null, 0.6, List.of(goal));
        TickEndQueue.add(12, () -> {
            Player owner = owner();
            if (owner == null) return;
            level().playSound(null, goal.x, goal.y, goal.z, SoundEvents.SPLASH_POTION_BREAK, getSoundSource(), 0.8F, 1);
            for (LivingEntity foe : Foes.around(owner, goal.add(0, 0.8, 0), 3)) {
                strike(foe, power);
                foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), this);
                foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60), this);
            }
        });
    }

    /** 검정은 옆의 적까지 셋에게 던진다. */
    private void cards(LivingEntity target) {
        Player owner = owner();
        if (owner == null) return;
        List<LivingEntity> foes = Foes.around(owner, target.position(), 6);
        foes.removeIf(foe -> !isPrey(foe));
        List<LivingEntity> hit = List.copyOf(foes.subList(0, Math.min(color() == BLACK ? 3 : 1, foes.size())));
        RelicCue.CARD.show(this, null, 0.35, hit.stream().map(LivingEntity::position).toList());
        playSound(ModSounds.SLASH, 0.6F, 1.6F);
        for (int i = 0; i < 3; i++) {
            TickEndQueue.add(7 + i * 3, () -> hit.forEach(foe -> {
                if (strike(foe, power * 0.6F) && color() == BLACK) foe.setSecondsOnFire(3);
            }));
        }
    }

    private void trick(LivingEntity target) {
        Vec3 goal = target.position();
        RelicCue.TRICK.showAt(this, goal, 0);
        playSound(ModSounds.WARN_HEAL, 0.6F, 1.5F);
        TickEndQueue.add(26, () -> {
            Player owner = owner();
            if (owner == null) return;
            ModSounds.playAt(level(), goal, ModSounds.EXPLODE, 0.7F, 1.4F);
            for (LivingEntity foe : Foes.around(owner, goal.add(0, 0.8, 0), 3)) {
                strike(foe, power * 1.5F);
                foe.knockback(0.9, goal.x - foe.getX(), goal.z - foe.getZ());
            }
        });
    }

    private void pull() {
        Player owner = owner();
        if (owner == null) return;
        RelicCue.PULL.show(this, null, 9, List.of());
        playSound(ModSounds.PULL, 1, 1.2F);
        for (LivingEntity foe : Foes.around(owner, position(), 9)) {
            if (Foes.isBoss(foe) || !isPrey(foe)) continue;
            Vec3 gap = position().subtract(foe.position());
            foe.setDeltaMovement(gap.x * 0.18, 0.3, gap.z * 0.18);
            foe.hurtMarked = true;
        }
    }
}
