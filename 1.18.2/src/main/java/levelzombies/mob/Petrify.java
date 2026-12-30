package levelzombies.mob;

import levelzombies.LevelZombies;
import levelzombies.ModSounds;
import levelzombies.ability.CrowdControl;
import levelzombies.myth.MedusaShield;
import levelzombies.net.Network;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.EntityDamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import levelzombies.net.Scene;
import levelzombies.net.Stage;

/** 석화. 30%와 60%에서 느려지고 100%가 되면 2초 동안 석상으로 굳는다. 저장하지 않는다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class Petrify {
    public static final int STATUE_TICKS = 40;
    private static final int IMMUNE_TICKS = 160;
    /** 몸부림쳐도 이만큼은 굳어 있는다. */
    private static final int MIN_STATUE_TICKS = 12;
    private static final int TICKS_PER_PRESS = 2;
    /** 더 쌓이지 않으면 1초 뒤부터 초당 10%씩 풀린다. */
    private static final int KEEP_TICKS = 20;
    private static final float FADE_PER_TICK = 0.5F;
    /** 굳기가 끝나기 전 이 시간 안에 이만한 공격을 맞으면 깨진다. */
    private static final int SHATTER_TICKS = 20;
    private static final float SHATTER_DAMAGE = 6;
    private static final float STATUE_DAMAGE = 1.3F;
    private static final float SHATTERED_DAMAGE = 1.5F;
    /** 하드 메두사가 만든 석상은 최대 체력의 이만큼씩 깎이고, 큰 공격 두 대에 깨지며 풀린다. */
    private static final float HARD_BLOW = 0.4F;
    private static final float HARD_SNAKE_BLOW = 0.1F;
    private static final int HARD_BLOWS = 2;
    private static final UUID SPEED_ID = UUID.fromString("8c1b61b4-5c55-44a5-9b4f-3d1d6d0b7a11");
    private static final Map<LivingEntity, State> STATES = new WeakHashMap<>();

    private static final class State {
        private float amount;
        private long gainedAt;
        private int statueLeft;
        private int statueAge;
        private long immuneUntil;
        private long pressedAt;
        private int stage;
        private int sent = -1;
        /** 이 석화를 쌓은 하드 메두사. 이지가 쌓았으면 null */
        @Nullable
        private HardMedusa hard;
        private int blows;
        /** 굳어 있는 동안 깨지면 할 일. 저절로 풀리면 하지 않는다. */
        @Nullable
        private Runnable broken;
    }

    private Petrify() {
    }

    public static float amount(LivingEntity entity) {
        State state = STATES.get(entity);
        return state == null ? 0 : state.statueLeft > 0 ? 100 : state.amount;
    }

    public static boolean isStatue(LivingEntity entity) {
        State state = STATES.get(entity);
        return state != null && state.statueLeft > 0;
    }

    /** 뱀독이 1중첩 쌓일 때마다 10% 빨리 굳는다. 풀린 뒤 8초 동안은 쌓이지 않는다. */
    public static void gain(LivingEntity victim, float percent) {
        gain(victim, percent, null);
    }

    public static void gain(LivingEntity victim, float percent, @Nullable Medusa by) {
        long now = victim.level.getGameTime();
        State state = STATES.computeIfAbsent(victim, key -> new State());
        if (LongStone.is(victim)) return;
        if (state.statueLeft > 0 || now < state.immuneUntil || !victim.isAlive() || percent <= 0 || MedusaShield.blocksPetrify(victim)) return;
        state.amount += percent * (1 + 0.1F * VenomEffect.stacks(victim));
        state.gainedAt = now;
        state.hard = by instanceof HardMedusa medusa ? medusa : null;
        if (state.amount >= 100 && by != null && LongStone.canFreeze(victim)) {
            // 몬스터는 잠깐 굳는 것이 아니라 오래 굳어 석상이 되어 간다.
            state.amount = 0;
            setStage(victim, state, 0);
            LongStone.freeze(victim, by);
        } else if (state.amount >= 100) turn(victim, state, true);
        else setStage(victim, state, state.amount >= 60 ? 2 : state.amount >= 30 ? 1 : 0);
    }

    private static void turn(LivingEntity victim, State state, boolean shown) {
        state.amount = 100;
        state.statueLeft = STATUE_TICKS;
        state.statueAge = 0;
        state.blows = 0;
        setStage(victim, state, 3);
        victim.stopUsingItem();
        CrowdControl.hold(victim, STATUE_TICKS);
        if (victim instanceof ServerPlayer player) Network.stun(player, STATUE_TICKS);
        dust(victim, 30);
        if (shown) Stage.show(Scene.PETRIFIED, victim);
    }

    /** 쌓인 양과 면역에 상관없이 ticks 동안 바로 굳힌다. broken은 그동안 깨지거나 죽으면 할 일 */
    public static void freeze(LivingEntity victim, int ticks, @Nullable Runnable broken) {
        freeze(victim, ticks, broken, true);
    }

    /** shown이 거짓이면 굳는 장면을 보이지 않는다. 제 장면이 따로 있는 기술이 쓴다. */
    public static void freeze(LivingEntity victim, int ticks, @Nullable Runnable broken, boolean shown) {
        if (!victim.isAlive() || isStatue(victim) || LongStone.is(victim)) return;
        State state = STATES.computeIfAbsent(victim, key -> new State());
        turn(victim, state, shown);
        state.hard = null;
        state.broken = broken;
        state.statueLeft = ticks;
        CrowdControl.hold(victim, ticks);
    }

    /** 굳은 몹이 이만큼 더 오래 굳어 있게 한다. */
    public static void harden(LivingEntity victim, int ticks) {
        State state = STATES.get(victim);
        if (state == null || state.statueLeft <= 0) return;
        state.statueLeft = Math.max(state.statueLeft, ticks);
        CrowdControl.hold(victim, state.statueLeft);
    }

    private static void setStage(LivingEntity victim, State state, int stage) {
        if (state.stage == stage) return;
        if (stage > state.stage) {
            if (stage == 3) ModSounds.playAt(victim.level, victim.position(), ModSounds.MEDUSA, 1.2F, 1);
            else ModSounds.playAt(victim.level, victim.position(), ModSounds.PETRIFY_CRACK, 1.2F, stage == 1 ? 1.15F : 0.85F);
        }
        state.stage = stage;
        AttributeInstance speed = victim.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        speed.removeModifier(SPEED_ID);
        if (stage > 0) speed.addTransientModifier(new AttributeModifier(SPEED_ID, "levelzombies.petrify", stage == 1 ? -0.3 : -0.6, Operation.MULTIPLY_TOTAL));
    }

    private static void free(LivingEntity victim, State state) {
        state.broken = null;
        state.statueLeft = 0;
        state.amount = 0;
        state.immuneUntil = victim.level.getGameTime() + IMMUNE_TICKS;
        setStage(victim, state, 0);
        CrowdControl.hold(victim, 0);
        if (victim instanceof ServerPlayer player) Network.stun(player, 0);
        Stage.show(Scene.SHATTER, victim);
    }

    /** 굳은 플레이어가 움직이는 키를 누를 때마다 조금 빨리 풀린다. */
    public static void struggle(ServerPlayer player) {
        State state = STATES.get(player);
        long now = player.level.getGameTime();
        if (state == null || state.statueLeft <= 0 || now - state.pressedAt < 2) return;
        state.pressedAt = now;
        state.statueLeft = Math.max(Math.max(1, MIN_STATUE_TICKS - state.statueAge), state.statueLeft - TICKS_PER_PRESS);
        CrowdControl.hold(player, state.statueLeft);
        Network.stun(player, state.statueLeft);
        dust(player, 3);
    }

    /** 하드에서는 굳은 몹이 풀려나지 못하고 돌 병사로 일어난다. 플레이어는 죽었을 때만 그렇다. */
    private static void rise(LivingEntity victim, HardMedusa medusa) {
        victim.invulnerableTime = 0;
        victim.hurt(new EntityDamageSource("mob", medusa).bypassArmor().bypassMagic().bypassInvul(), Float.MAX_VALUE);
    }

    private static void dust(LivingEntity entity, int count) {
        ((ServerLevel) entity.level).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()),
                entity.getX(), entity.getY(0.5), entity.getZ(), count, entity.getBbWidth() / 2, entity.getBbHeight() / 3, entity.getBbWidth() / 2, 0.05);
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingUpdateEvent event) {
        LivingEntity entity = event.getEntityLiving();
        if (entity.level.isClientSide || STATES.isEmpty()) return;
        State state = STATES.get(entity);
        if (state == null) return;
        long now = entity.level.getGameTime();
        if (state.statueLeft > 0) {
            state.statueAge++;
            if (--state.statueLeft == 0) {
                if (state.hard != null && state.hard.isAlive() && entity instanceof Mob) rise(entity, state.hard);
                if (!entity.isAlive()) return;
                free(entity, state);
                ModSounds.playAt(entity.level, entity.position(), ModSounds.PETRIFY_FREE, 1, 1);
            }
        } else if (state.amount > 0 && now - state.gainedAt > KEEP_TICKS) {
            state.amount = Math.max(0, state.amount - FADE_PER_TICK);
            setStage(entity, state, state.amount >= 60 ? 2 : state.amount >= 30 ? 1 : 0);
        }
        int shown = state.statueLeft > 0 ? 100 : Math.min(99, (int) state.amount);
        // 새로 보이게 된 사람도 알 수 있게 가끔 다시 보낸다.
        if (shown != state.sent && (entity.tickCount % 2 == 0 || shown == 100 || shown == 0) || shown > 0 && entity.tickCount % 20 == 0) {
            state.sent = shown;
            Network.petrify(entity, shown);
        }
        if (shown == 0 && now > state.immuneUntil) STATES.remove(entity);
    }

    /** 석상은 더 아프게 맞고, 풀리기 직전의 강한 공격에는 깨져서 크게 다친다. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntityLiving();
        if (victim.level.isClientSide || !isStatue(victim) || event.getSource().isBypassInvul()) return;
        State state = STATES.get(victim);
        if (state.hard != null && hardShare(event.getSource()) > 0) return;
        if (state.statueLeft > SHATTER_TICKS || event.getAmount() < SHATTER_DAMAGE) {
            event.setAmount(event.getAmount() * STATUE_DAMAGE);
            return;
        }
        event.setAmount(event.getAmount() * SHATTERED_DAMAGE);
        shatter(victim, state);
    }

    private static void shatter(LivingEntity victim, State state) {
        if (state.broken != null) state.broken.run();
        free(victim, state);
        dust(victim, 60);
        ModSounds.playAt(victim.level, victim.position(), ModSounds.PETRIFY_SHATTER, 1.5F, 1);
    }

    /** 하드의 석상이 그 공격 한 대에 잃는 최대 체력의 비율. 메두사의 편이 아니면 0 */
    private static float hardShare(DamageSource source) {
        Entity attacker = source.getEntity();
        if (attacker instanceof HardMedusa || attacker instanceof StoneSoldier) return HARD_BLOW;
        return attacker instanceof SmallSnake || attacker instanceof HeadSnake ? HARD_SNAKE_BLOW : 0;
    }

    /** 방어구로 줄어든 뒤에 정하므로 무엇을 입어도 똑같이 깎인다. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent event) {
        LivingEntity victim = event.getEntityLiving();
        if (victim.level.isClientSide || !isStatue(victim) || event.getSource().isBypassInvul()) return;
        State state = STATES.get(victim);
        float share = state.hard == null ? 0 : hardShare(event.getSource());
        if (share == 0) return;
        event.setAmount(victim.getMaxHealth() * share);
        if (share == HARD_BLOW && ++state.blows >= HARD_BLOWS) shatter(victim, state);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntityLiving();
        if (victim.level.isClientSide) return;
        State state = STATES.remove(victim);
        if (state != null) {
            if (state.statueLeft > 0 && state.broken != null) state.broken.run();
            // 플레이어는 죽어도 접속해 있으므로 화면과 속도를 되돌린다.
            setStage(victim, state, 0);
            CrowdControl.hold(victim, 0);
            if (victim instanceof ServerPlayer player) Network.stun(player, 0);
            Network.petrify(victim, 0);
        }
        Entity killer = event.getSource().getEntity();
        HardMedusa hard = killer instanceof HardMedusa medusa ? medusa : state != null && state.statueLeft > 0 ? state.hard : null;
        if (hard != null && StoneSoldier.raise(victim, hard)) return;
        if (killer instanceof Medusa) Statue.leave(victim);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        STATES.clear();
    }
}
