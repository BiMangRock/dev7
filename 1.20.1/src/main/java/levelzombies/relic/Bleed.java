package levelzombies.relic;

import net.minecraft.world.damagesource.DamageSource;
import levelzombies.Harm;
import levelzombies.LevelZombies;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.WeakHashMap;

/** 살인자의 출혈. 때릴 때마다 겹치고, 겹친 만큼 1초마다 다친다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class Bleed {
    static final int MOST = 5;
    private static final int TICKS = 100;
    private static final Map<LivingEntity, State> STATES = new WeakHashMap<>();

    private static final class State {
        private int stacks;
        private int ticks;
        private LivingEntity by;
    }

    private Bleed() {
    }

    static void add(LivingEntity victim, LivingEntity by) {
        State state = STATES.computeIfAbsent(victim, key -> new State());
        state.stacks = Math.min(MOST, state.stacks + 1);
        state.ticks = TICKS;
        state.by = by;
        RelicCue.BLEED.show(victim, null, state.stacks, java.util.List.of());
    }

    public static int stacks(LivingEntity victim) {
        State state = STATES.get(victim);
        return state == null ? 0 : state.stacks;
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide || STATES.isEmpty()) return;
        State state = STATES.get(victim);
        if (state == null) return;
        if (--state.ticks <= 0 || !victim.isAlive()) {
            STATES.remove(victim);
            return;
        }
        if (state.ticks % 20 != 0) return;
        Player owner = state.by instanceof Friend friend ? friend.owner() : state.by instanceof Player player ? player : null;
        if (owner != null) victim.setLastHurtByPlayer(owner);
        // 방금 맞은 공격의 무적 시간을 지우거나 늘리지 않는다.
        int shield = victim.invulnerableTime;
        victim.invulnerableTime = 0;
        victim.hurt(new DamageSource(Harm.type(victim, Harm.BLEED), state.by), state.stacks);
        victim.invulnerableTime = shield;
        RelicCue.BLEED.show(victim, null, state.stacks, java.util.List.of());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        STATES.clear();
    }
}
