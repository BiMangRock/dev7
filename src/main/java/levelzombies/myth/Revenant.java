package levelzombies.myth;

import levelzombies.ModSounds;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import levelzombies.relic.Friend;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.UUID;

/** [저승문]에서 나와 주인 편으로 싸우는 좀비. 레벨업하지 않고 저장되지 않는다. */
public final class Revenant extends Zombie {
    private static final double FOLLOW_RANGE = 6;
    private static final double SIGHT = 20;

    @Nullable
    private UUID owner;
    private int ticksLeft = HadesScythe.GATE_TICKS;

    public Revenant(EntityType<? extends Zombie> type, Level level) {
        super(type, level);
        xpReward = 0;
    }

    /** body는 [하데스의 낫]이 적어 둔 죽은 좀비 */
    static void raise(Player owner, Vec3 place, CompoundTag body, int ticks, int rank) {
        Revenant revenant = MythItems.REVENANT.get().create(owner.level);
        if (revenant == null) return;
        int grade = body.getInt("Grade");
        revenant.owner = owner.getUUID();
        revenant.ticksLeft = ticks;
        revenant.moveTo(place.x, place.y, place.z, owner.getYRot(), 0);
        revenant.yHeadRot = revenant.yBodyRot = owner.getYRot();
        revenant.getAttribute(Attributes.MAX_HEALTH).setBaseValue(24 + 6 * grade + Math.min(20, body.getInt("Level")));
        revenant.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(3 + grade + rank);
        revenant.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.29);
        revenant.setHealth(revenant.getMaxHealth());
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (!body.contains(slot.getName())) continue;
            var item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(body.getString(slot.getName())));
            if (item != null) revenant.setItemSlot(slot, new ItemStack(item));
            revenant.setDropChance(slot, 0);
        }
        owner.level.addFreshEntity(revenant);
        Stage.show(Scene.REVENANT, revenant, ticks / 20.0, 0);
        revenant.playSound(ModSounds.REVENANT, 1, 1);
    }

    @Nullable
    public Player owner() {
        return owner == null ? null : level.getPlayerByUUID(owner);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 5, false, false, this::isPrey));
    }

    private boolean isPrey(LivingEntity entity) {
        Player player = owner();
        return player != null && entity != player && (Foes.isFoe(player, entity) || entity == player.getLastHurtMob() && !(entity instanceof Player));
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return isPrey(target) && super.canAttack(target);
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide) return;
        Player player = owner();
        if (--ticksLeft <= 0 || player == null) {
            leave();
            return;
        }
        // 싸울 상대가 없으면 주인을 따라온다.
        if (tickCount % 10 == 0 && getTarget() == null && distanceToSqr(player) > FOLLOW_RANGE * FOLLOW_RANGE) getNavigation().moveTo(player, 1.15);
        if (distanceToSqr(player) > SIGHT * SIGHT * 2) moveTo(player.getX(), player.getY(), player.getZ(), getYRot(), 0);
    }

    private void leave() {
        Stage.showAt(Scene.REVENANT_LEAVE, this, position(), 0, 0);
        playSound(ModSounds.REVENANT_LEAVE, 0.8F, 1);
        ((ServerLevel) level).sendParticles(ParticleTypes.SOUL, getX(), getY(0.5), getZ(), 8, 0.3, 0.5, 0.3, 0.02);
        discard();
    }

    /** 잡으면 주인이 잡은 것으로 친다. */
    @Override
    public boolean doHurtTarget(Entity target) {
        Player player = owner();
        if (player != null && target instanceof LivingEntity living) living.setLastHurtByPlayer(player);
        return super.doHurtTarget(target);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        Entity attacker = source.getEntity();
        if (attacker instanceof Player || attacker instanceof Revenant || attacker instanceof Friend) return false;
        return super.hurt(source, amount);
    }

    @Override
    public boolean isAlliedTo(Entity other) {
        return other instanceof Revenant || other instanceof Friend || other.getUUID().equals(owner) || super.isAlliedTo(other);
    }

    @Override
    protected boolean isSunSensitive() {
        return false;
    }

    @Override
    protected boolean convertsInWater() {
        return false;
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean byPlayer) {
    }

    @Override
    public boolean canPickUpLoot() {
        return false;
    }

    /** 부른 좀비를 다시 저장하지 않는다. */
    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
