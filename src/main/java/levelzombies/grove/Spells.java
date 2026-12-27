package levelzombies.grove;

import levelzombies.LevelZombies;
import levelzombies.myth.Foes;
import levelzombies.relic.Friend;
import levelzombies.relic.RelicEvents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** 적에게 걸린 약 오름, 홀림, 떠오름, 잠, 재채기, 불씨. 저장하지 않으므로 나갔다 오면 풀린다. 보스에게는 걸리지 않는다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class Spells {
    private static final class State {
        private int age;
        private int ticks;
        @Nullable
        private Beast beast;
        private Player owner;
        private float power;
        /** 떠오르기 시작한 높이 */
        private double floor;
        @Nullable
        private LivingEntity prey;
    }

    static final int SLEEP_TICKS = 100;
    static final int SNEEZE_EVERY = 25;
    static final int SNEEZES = 4;
    static final int SPARK_TICKS = 45;
    static final float SPARK_DAMAGE = 3;
    static final int FLOAT_TICKS = 80;
    private static final int LIFT_AT = 9;
    private static final double LIFT = 1.7;
    private static final int CHARM_EVERY = 20;
    private static final double CHARM_SIGHT = 9;
    /** 풀린 뒤 이만큼은 다시 홀리거나 떠오르지 않는다. */
    private static final int REST_TICKS = 80;

    private static final Map<LivingEntity, Map<Spell, State>> ALL = new WeakHashMap<>();
    private static final Map<LivingEntity, Map<Spell, Integer>> RESTING = new WeakHashMap<>();
    private static final List<Goal.Flag> FLAGS = List.of(Goal.Flag.values());

    private Spells() {
    }

    public static boolean has(LivingEntity entity, Spell spell) {
        Map<Spell, State> states = ALL.get(entity);
        return states != null && states.containsKey(spell);
    }

    private static State put(LivingEntity victim, Spell spell, Player owner, @Nullable Beast beast, int ticks) {
        State state = new State();
        state.ticks = ticks;
        state.owner = owner;
        state.beast = beast;
        state.power = beast == null ? 1 : beast.might();
        state.floor = victim.getY();
        ALL.computeIfAbsent(victim, key -> new EnumMap<>(Spell.class)).put(spell, state);
        return state;
    }

    private static boolean rests(LivingEntity victim, Spell spell) {
        Map<Spell, Integer> resting = RESTING.get(victim);
        return has(victim, spell) || resting != null && victim.tickCount < resting.getOrDefault(spell, 0);
    }

    // ---- 걸기 ----

    static void taunt(Mob mob, Beast deer, int ticks) {
        // 잠들거나 떠 있는 적은 그대로 둔다.
        if (has(mob, Spell.SLEEP) || has(mob, Spell.FLOAT) || has(mob, Spell.CHARM)) return;
        put(mob, Spell.TAUNT, deer.owner(), deer, ticks);
        mob.setTarget(deer);
        GroveCue.TAUNTED.show(mob, deer, ticks / 20.0);
    }

    static boolean charm(Mob mob, Beast fox, int ticks) {
        if (rests(mob, Spell.CHARM) || has(mob, Spell.SLEEP) || has(mob, Spell.FLOAT)) return false;
        end(mob, Spell.TAUNT);
        put(mob, Spell.CHARM, fox.owner(), fox, ticks);
        GroveCue.CHARMED.show(mob, fox, ticks / 20.0);
        return true;
    }

    static boolean lift(Mob mob, Beast owl) {
        if (rests(mob, Spell.FLOAT)) return false;
        end(mob, Spell.TAUNT);
        end(mob, Spell.CHARM);
        put(mob, Spell.FLOAT, owl.owner(), owl, FLOAT_TICKS);
        GroveCue.FLOATED.show(mob, owl, FLOAT_TICKS / 20.0);
        return true;
    }

    /** 꽃가루 구름에 닿았다. 이미 걸린 것은 다시 걸지 않는다. */
    static void dust(LivingEntity victim, Player owner, Dust dust) {
        Spell spell = dust.spell;
        if (rests(victim, spell) || spell == Spell.SLEEP && has(victim, Spell.FLOAT)) return;
        if (Foes.isBoss(victim)) {
            // 보스는 잠들지 않고 느려지기만 한다.
            if (spell == Spell.SLEEP) victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
            if (spell != Spell.SPARK) return;
        } else if (!(victim instanceof Mob)) return;
        switch (spell) {
            case SLEEP -> {
                end(victim, Spell.TAUNT);
                end(victim, Spell.CHARM);
                put(victim, spell, owner, null, SLEEP_TICKS);
                GroveCue.ASLEEP.show(victim, null, SLEEP_TICKS / 20.0);
            }
            case SNEEZE -> put(victim, spell, owner, null, SNEEZE_EVERY * SNEEZES);
            case SPARK -> {
                put(victim, spell, owner, null, SPARK_TICKS);
                GroveCue.SPARK.show(victim, null, SPARK_TICKS / 20.0);
            }
            default -> { }
        }
    }

    // ---- 풀기 ----

    static void end(LivingEntity victim, Spell spell) {
        Map<Spell, State> states = ALL.get(victim);
        State state = states == null ? null : states.remove(spell);
        if (state == null) return;
        if (states.isEmpty()) ALL.remove(victim);
        if (spell == Spell.CHARM || spell == Spell.FLOAT || spell == Spell.SLEEP) RESTING.computeIfAbsent(victim, key -> new EnumMap<>(Spell.class)).put(spell, victim.tickCount + REST_TICKS);
        if (!(victim instanceof Mob mob)) return;
        if (spell.holds() || spell == Spell.CHARM) for (Goal.Flag flag : FLAGS) mob.goalSelector.enableControlFlag(flag);
        if (spell.holds() || spell == Spell.CHARM) for (Goal.Flag flag : FLAGS) mob.targetSelector.enableControlFlag(flag);
        if (spell == Spell.TAUNT && mob.getTarget() == state.beast) mob.setTarget(null);
    }

    // ---- 매 틱 ----

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingUpdateEvent event) {
        LivingEntity victim = event.getEntityLiving();
        if (victim.level.isClientSide || ALL.isEmpty()) return;
        Map<Spell, State> states = ALL.get(victim);
        if (states == null) return;
        if (!victim.isAlive()) {
            ALL.remove(victim);
            return;
        }
        for (Spell spell : List.copyOf(states.keySet())) {
            State state = states.get(spell);
            if (state == null) continue;
            state.age++;
            boolean on = switch (spell) {
                case TAUNT -> taunted((Mob) victim, state);
                case CHARM -> charmed((Mob) victim, state);
                case FLOAT -> floating((Mob) victim, state);
                case SLEEP -> asleep((Mob) victim, state);
                case SNEEZE -> sneezing((Mob) victim, state);
                case SPARK -> burning(victim, state);
            };
            if (!on) end(victim, spell);
        }
    }

    /** 스스로 움직이거나 노리지 못하게 한다. 게임이 다섯 틱마다 다시 켜므로 매 틱 끈다. */
    private static void hold(Mob mob) {
        for (Goal.Flag flag : FLAGS) {
            mob.goalSelector.disableControlFlag(flag);
            mob.targetSelector.disableControlFlag(flag);
        }
        mob.setTarget(null);
    }

    private static boolean taunted(Mob mob, State state) {
        if (state.age >= state.ticks || !state.beast.isAlive()) return false;
        if (mob.getTarget() != state.beast) mob.setTarget(state.beast);
        return true;
    }

    private static boolean charmed(Mob mob, State state) {
        if (state.age >= state.ticks) return false;
        hold(mob);
        if (state.prey == null || !state.prey.isAlive() || state.age % 20 == 0) {
            state.prey = Foes.around(state.owner, mob.position().add(0, 1, 0), CHARM_SIGHT).stream()
                    .filter(foe -> foe != mob && !has(foe, Spell.CHARM) && mob.hasLineOfSight(foe)).findFirst().orElse(null);
        }
        LivingEntity prey = state.prey;
        if (prey == null) {
            // 때릴 상대가 없으면 여우만 바라본다.
            mob.getNavigation().stop();
            if (state.beast.isAlive()) mob.getLookControl().setLookAt(state.beast, 30, 30);
            return true;
        }
        mob.getLookControl().setLookAt(prey, 30, 30);
        double reach = (mob.getBbWidth() + prey.getBbWidth()) / 2 + 1.1;
        if (mob.distanceToSqr(prey) > reach * reach) {
            if (state.age % 5 == 0) mob.getNavigation().moveTo(prey, 1.2);
            return true;
        }
        mob.getNavigation().stop();
        if (state.age % CHARM_EVERY != 0) return true;
        mob.swing(InteractionHand.MAIN_HAND, true);
        float damage = BeastKind.FOX.damage * state.power;
        if (state.beast.isAlive()) state.beast.hit(prey);
        else RelicEvents.strike(state.owner, prey, damage);
        prey.knockback(0.3, mob.getX() - prey.getX(), mob.getZ() - prey.getZ());
        GroveCue.CHARM_HIT.show(prey, mob, damage);
        return true;
    }

    private static boolean floating(Mob mob, State state) {
        hold(mob);
        mob.getNavigation().stop();
        mob.fallDistance = 0;
        if (state.age < state.ticks) {
            double goal = state.floor + (state.age < LIFT_AT ? 0 : LIFT * Math.min(1, (state.age - LIFT_AT) / 22.0));
            mob.setDeltaMovement(0, Mth.clamp((goal - mob.getY()) * 0.3, -0.2, 0.2), 0);
            mob.hasImpulse = true;
            return true;
        }
        if (state.age == state.ticks) GroveCue.FLOAT_END.show(mob, null, 0);
        if (!mob.isOnGround() && state.age < state.ticks + 30) return true;
        mob.playSound(SoundEvents.PLAYER_SMALL_FALL, 1, 0.8F);
        float damage = BeastKind.OWL.damage * state.power;
        if (state.beast.isAlive()) state.beast.hit(mob);
        else RelicEvents.strike(state.owner, mob, damage);
        return false;
    }

    private static boolean asleep(Mob mob, State state) {
        hold(mob);
        mob.getNavigation().stop();
        mob.setDeltaMovement(mob.getDeltaMovement().multiply(0.3, 1, 0.3));
        return state.age < state.ticks;
    }

    private static boolean sneezing(Mob mob, State state) {
        if (state.age % SNEEZE_EVERY == 10) {
            Vec3 away = mob.position().subtract(state.owner.position()).multiply(1, 0, 1);
            Beast.push(mob, (away.lengthSqr() < 0.01 ? mob.getLookAngle().scale(-1) : away.normalize()).multiply(0.55, 0, 0.55).add(0, 0.25, 0));
            mob.level.playSound(null, mob, SoundEvents.PANDA_SNEEZE, mob.getSoundSource(), 1.3F, 1.2F);
            GroveCue.SNEEZE.show(mob, null, 0);
        }
        return state.age < state.ticks;
    }

    private static boolean burning(LivingEntity victim, State state) {
        if (state.age < state.ticks) return true;
        GroveCue.BOOM.show(victim, null, 0);
        victim.level.playSound(null, victim, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, victim.getSoundSource(), 1.4F, 1.1F);
        if (!Foes.isBoss(victim)) Beast.push(victim, victim.getDeltaMovement().add(0, 0.35, 0));
        RelicEvents.strike(state.owner, victim, SPARK_DAMAGE);
        return false;
    }

    // ---- 때리고 맞기 ----

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(LivingAttackEvent event) {
        LivingEntity victim = event.getEntityLiving();
        if (victim.level.isClientSide) return;
        if (event.getSource().getEntity() instanceof LivingEntity attacker && ALL.containsKey(attacker) && ALL.get(attacker).keySet().stream().anyMatch(Spell::disarms)) {
            // 홀린 적은 플레이어 쪽을 다치게 하지 못한다.
            if (victim instanceof Player || victim instanceof Friend || !has(attacker, Spell.CHARM)) event.setCanceled(true);
            if (event.isCanceled()) return;
        }
        DamageSource source = event.getSource();
        if (!(victim instanceof Player player) || source.isBypassInvul() || source.isMagic() || source.getEntity() == null || source.getEntity() == player) return;
        if (player.invulnerableTime > 10 || player.isDamageSourceBlocked(source) || player.getAbilities().invulnerable) return;
        Beast turtle = Herd.guardian(player);
        if (turtle == null || source.getEntity() instanceof Friend) return;
        event.setCanceled(true);
        player.invulnerableTime = 20;
        turtle.guard(player, source, event.getAmount());
    }

    /** 자는 적은 처음 맞을 때 두 배로 다치고 깬다. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntityLiving();
        if (victim.level.isClientSide || event.getAmount() <= 0 || !has(victim, Spell.SLEEP)) return;
        event.setAmount(event.getAmount() * 2);
        end(victim, Spell.SLEEP);
        GroveCue.AWAKE.show(victim, null, 0);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ALL.clear();
        RESTING.clear();
    }

}
