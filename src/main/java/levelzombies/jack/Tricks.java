package levelzombies.jack;

import levelzombies.LevelZombies;
import levelzombies.ModSounds;
import levelzombies.ability.CrowdControl;
import levelzombies.net.Network;
import levelzombies.net.Trick;
import levelzombies.net.Trick.Kind;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.Map;
import java.util.WeakHashMap;

/** 잭이 거는 장난: 모자, 공포, 닭, 인형 줄. 서버가 시간을 세고 화면에는 시작과 끝만 알린다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class Tricks {
    public static final int HAT_TICKS = 500;
    public static final int CHICKEN_TICKS = 80;
    public static final int SCARED_TICKS = 60;
    private static final double RUN_AWAY = 8;

    private record State(long until, Vec3 from) {
    }

    private static final Map<LivingEntity, Map<Kind, State>> STATES = new WeakHashMap<>();

    private Tricks() {
    }

    private static void set(LivingEntity victim, Kind kind, int ticks, Vec3 from) {
        Map<Kind, State> states = STATES.computeIfAbsent(victim, key -> new EnumMap<>(Kind.class));
        if (ticks > 0) states.put(kind, new State(victim.level.getGameTime() + ticks, from));
        else if (states.remove(kind) == null) return;
        Network.trick(victim, new Trick(victim.getId(), kind, ticks, from.x, from.z));
    }

    public static boolean has(LivingEntity victim, Kind kind) {
        State state = STATES.getOrDefault(victim, Map.of()).get(kind);
        return state != null && victim.level.getGameTime() < state.until;
    }

    // ---- 모자 ----

    public static void wear(LivingEntity victim, Jack.Tint tint) {
        set(victim, tint == Jack.Tint.RED ? Kind.HAT_BLUE : Kind.HAT_RED, 0, victim.position());
        set(victim, tint == Jack.Tint.RED ? Kind.HAT_RED : Kind.HAT_BLUE, HAT_TICKS, victim.position());
        victim.level.playSound(null, victim, ModSounds.JACK_COLOR, victim.getSoundSource(), 1, 1);
        if (victim instanceof Player player) player.displayClientMessage(new TranslatableComponent("message.levelzombies.jack.hat_" + (tint == Jack.Tint.RED ? "red" : "blue")), true);
    }

    /** 씌운 모자의 색. 안 썼으면 null */
    @Nullable
    public static Jack.Tint hat(LivingEntity victim) {
        return has(victim, Kind.HAT_RED) ? Jack.Tint.RED : has(victim, Kind.HAT_BLUE) ? Jack.Tint.BLUE : null;
    }

    // ---- 공포, 닭, 인형 줄 ----

    /** 움직임을 막는 효과의 공통 규칙을 따른다. 걸렸으면 true */
    public static boolean scare(LivingEntity victim, Vec3 from, int ticks) {
        if (!CrowdControl.claimBind(victim)) return false;
        victim.stopUsingItem();
        set(victim, Kind.SCARED, ticks, from);
        return true;
    }

    static void chicken(ServerPlayer player) {
        player.stopUsingItem();
        set(player, Kind.CHICKEN, CHICKEN_TICKS, player.position());
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, CHICKEN_TICKS, 1, false, false));
        player.level.playSound(null, player, SoundEvents.CHICKEN_HURT, player.getSoundSource(), 1.5F, 1);
        Jack.puff(player.level, player.position().add(0, 0.8, 0), 20);
    }

    /** 줄에 묶는다. 이미 묶을 수 없는 상태면 false */
    static boolean tie(LivingEntity victim, Vec3 to, int ticks) {
        if (!CrowdControl.claimBind(victim)) return false;
        set(victim, Kind.TIED, ticks, to);
        return true;
    }

    static void untie(LivingEntity victim) {
        set(victim, Kind.TIED, 0, victim.position());
    }

    // ---- 적용 ----

    /** 플레이어는 화면 쪽에서 스스로 움직이고, 몹은 여기서 움직인다. */
    @SubscribeEvent
    public static void onTick(LivingEvent.LivingUpdateEvent event) {
        LivingEntity entity = event.getEntityLiving();
        if (entity.level.isClientSide || STATES.isEmpty() || !(entity instanceof Mob mob)) return;
        Map<Kind, State> states = STATES.get(mob);
        if (states == null) return;
        if (has(mob, Kind.SCARED)) {
            mob.setTarget(null);
            if (mob.tickCount % 10 == 0 || mob.getNavigation().isDone()) {
                Vec3 to = mob.position().add(away(mob.position(), states.get(Kind.SCARED).from).scale(RUN_AWAY));
                mob.getNavigation().moveTo(to.x, to.y, to.z, 1.5);
            }
        }
        if (has(mob, Kind.TIED)) {
            Vec3 pull = away(states.get(Kind.TIED).from, mob.position()).scale(0.12);
            mob.setDeltaMovement(pull.x, mob.getDeltaMovement().y, pull.z);
        }
    }

    private static Vec3 away(Vec3 from, Vec3 danger) {
        Vec3 way = from.subtract(danger).multiply(1, 0, 1);
        return way.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : way.normalize();
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (!event.getPlayer().level.isClientSide && has(event.getPlayer(), Kind.CHICKEN)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent event) {
        if (event.isCancelable() && !event.getPlayer().level.isClientSide && has(event.getPlayer(), Kind.CHICKEN)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onSeen(PlayerEvent.StartTracking event) {
        Entity seen = event.getTarget();
        if (!(seen instanceof LivingEntity victim) || !(event.getPlayer() instanceof ServerPlayer watcher)) return;
        STATES.getOrDefault(victim, Map.of()).forEach((kind, state) -> {
            int left = (int) (state.until - victim.level.getGameTime());
            if (left > 0) Network.trick(watcher, new Trick(victim.getId(), kind, left, state.from.x, state.from.z));
        });
    }
}
