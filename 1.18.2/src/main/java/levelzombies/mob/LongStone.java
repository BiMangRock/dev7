package levelzombies.mob;

import levelzombies.LevelZombies;
import levelzombies.ModSounds;
import levelzombies.growth.TickEndQueue;
import levelzombies.myth.Foes;
import levelzombies.net.Network;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import levelzombies.relic.RelicDrops;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 메두사의 눈길에 걸린 몬스터. 맞은 순간의 자세로 굳어서 오래될수록 단단해진다.
 * 3초까지는 때리면 풀리고, 10초부터는 곡괭이로만 깨지고, 30초가 지나면 풀리지 않는 석상이 된다.
 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class LongStone {
    /** 이때까지는 아직 다 굳지 않아서 맞으면 풀린다. */
    public static final int SOFT_TICKS = 60;
    /** 이때부터는 곡괭이로만 깰 수 있다. */
    public static final int HARD_TICKS = 200;
    public static final int OLD_TICKS = 600;
    private static final float PICKAXE_DAMAGE = 2.5F;
    private static final int SEND_TICKS = 20;
    private static final int IMMUNE_TICKS = 160;
    private static final String KEY = "LevelZombiesStone";
    private static final String FREE_UNTIL = "LevelZombiesStoneFree";

    private LongStone() {
    }

    public static boolean is(Entity entity) {
        return entity.getPersistentData().contains(KEY);
    }

    /** 굳은 뒤 지난 틱 */
    public static int age(Entity entity) {
        return entity.getPersistentData().getCompound(KEY).getInt("Age");
    }

    /** 시험에서 시간을 건너뛴다. */
    public static void setAge(Entity entity, int age) {
        entity.getPersistentData().getCompound(KEY).putInt("Age", age);
    }

    static boolean canFreeze(LivingEntity entity) {
        return entity instanceof Mob && entity instanceof Enemy && entity.isAlive() && !Foes.isBoss(entity) && !SmallSnake.isKin(entity) && !is(entity)
                && entity.level.getGameTime() >= entity.getPersistentData().getLong(FREE_UNTIL);
    }

    static void freeze(LivingEntity victim, Medusa medusa) {
        CompoundTag tag = StonePose.of(victim).save();
        tag.putInt("Age", 0);
        tag.putUUID("By", medusa.getUUID());
        victim.stopRiding();
        victim.stopUsingItem();
        victim.clearFire();
        // 불꽃 표시는 다음 틱에 꺼지는데 그 틱이 오지 않는다.
        victim.setSharedFlagOnFire(false);
        victim.setDeltaMovement(Vec3.ZERO);
        ((Mob) victim).getNavigation().stop();
        victim.getPersistentData().put(KEY, tag);
        send(victim);
        ModSounds.playAt(victim.level, victim.position(), ModSounds.PETRIFY_CRACK, 1.2F, 0.8F);
        dust(victim, 20);
    }

    private static void send(LivingEntity victim) {
        CompoundTag tag = victim.getPersistentData().getCompound(KEY);
        Network.stoned(victim, is(victim) ? tag.getInt("Age") : -1, StonePose.load(tag));
    }

    private static void free(LivingEntity victim) {
        victim.getPersistentData().remove(KEY);
        victim.getPersistentData().putLong(FREE_UNTIL, victim.level.getGameTime() + IMMUNE_TICKS);
        send(victim);
        ModSounds.playAt(victim.level, victim.position(), ModSounds.PETRIFY_FREE, 1, 1);
        Stage.show(Scene.SHATTER, victim);
        dust(victim, 40);
    }

    private static void dust(LivingEntity entity, int count) {
        ((ServerLevel) entity.level).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()),
                entity.getX(), entity.getY(0.5), entity.getZ(), count, entity.getBbWidth() / 2, entity.getBbHeight() / 3, entity.getBbWidth() / 2, 0.05);
    }

    /** 굳은 몹은 시간이 멈춘다. 공중에 있었으면 그 자세 그대로 떨어지기만 한다. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTick(LivingEvent.LivingUpdateEvent event) {
        LivingEntity victim = event.getEntityLiving();
        if (victim.level.isClientSide || !is(victim) || victim.isDeadOrDying()) return;
        event.setCanceled(true);
        CompoundTag tag = victim.getPersistentData().getCompound(KEY);
        int age = tag.getInt("Age") + 1;
        tag.putInt("Age", age);
        StonePose.load(tag).hold(victim);
        stopTime(victim);
        fall(victim);
        if (victim instanceof Creeper creeper) creeper.setSwellDir(0);
        if (age == SOFT_TICKS || age == HARD_TICKS) {
            ModSounds.playAt(victim.level, victim.position(), ModSounds.PETRIFY_CRACK, 1, age == SOFT_TICKS ? 0.7F : 0.55F);
            dust(victim, 12);
        }
        if (age >= OLD_TICKS) {
            OldStatue.replace((Mob) victim, StonePose.load(tag));
            return;
        }
        if (age % SEND_TICKS != 0) return;
        Entity medusa = ((ServerLevel) victim.level).getEntity(tag.getUUID("By"));
        if (medusa == null || !medusa.isAlive()) free(victim);
        else send(victim);
    }

    /** 틱이 멈춘 몹도 다시 맞을 수 있게 한다. 화면 쪽에서도 쓴다. */
    public static void stopTime(LivingEntity victim) {
        if (victim.invulnerableTime > 0) victim.invulnerableTime--;
        if (victim.hurtTime > 0) victim.hurtTime--;
    }

    public static void fall(LivingEntity victim) {
        double speed = victim.isOnGround() ? -0.08 : Math.max(-1.5, victim.getDeltaMovement().y - 0.08);
        victim.move(MoverType.SELF, new Vec3(0, speed, 0));
        victim.setDeltaMovement(0, victim.isOnGround() ? 0 : speed, 0);
        victim.fallDistance = 0;
    }

    // ---- 깨기 ----

    private static boolean isPickaxe(DamageSource source) {
        return source.getDirectEntity() instanceof Player player && player.getMainHandItem().canPerformAction(ToolActions.PICKAXE_DIG);
    }

    /** 돌은 불이나 독에 다치지 않고, 단단해진 뒤에는 칼이 튕겨 나온다. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(LivingAttackEvent event) {
        LivingEntity victim = event.getEntityLiving();
        DamageSource source = event.getSource();
        if (victim.level.isClientSide || !is(victim) || source.isBypassInvul()) return;
        if (source.getEntity() == null) {
            event.setCanceled(true);
            return;
        }
        if (age(victim) < HARD_TICKS || isPickaxe(source)) return;
        event.setCanceled(true);
        ModSounds.playAt(victim.level, victim.position(), ModSounds.STATUE_CLINK, 1, 1);
        if (source.getDirectEntity() instanceof Player player) {
            player.displayClientMessage(new TranslatableComponent("levelzombies.statue.need_pickaxe"), true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntityLiving();
        if (victim.level.isClientSide || !is(victim) || event.getSource().isBypassInvul()) return;
        if (age(victim) < SOFT_TICKS) {
            free(victim);
            return;
        }
        ModSounds.playAt(victim.level, victim.position(), ModSounds.STATUE_CHIP, 1, 0.9F);
        dust(victim, 14);
        if (isPickaxe(event.getSource())) event.setAmount(event.getAmount() * PICKAXE_DAMAGE);
    }

    /** 단단한 돌을 곡괭이로 깨면 전리품이 두 배다. 몸은 쓰러지지 않고 바로 산산이 부서진다. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntityLiving();
        if (victim.level.isClientSide || !is(victim)) return;
        if (age(victim) >= HARD_TICKS && isPickaxe(event.getSource())) RelicDrops.doubleLoot(victim);
        ModSounds.playAt(victim.level, victim.position(), ModSounds.PETRIFY_SHATTER, 1.5F, 1);
        Stage.show(Scene.SHATTER, victim);
        dust(victim, 60);
        TickEndQueue.add(victim::discard);
    }

    /** 굳은 채로 멀어져도 사라지지 않는다. */
    @SubscribeEvent
    public static void onDespawn(LivingSpawnEvent.AllowDespawn event) {
        if (is(event.getEntityLiving())) event.setResult(Event.Result.DENY);
    }
}
