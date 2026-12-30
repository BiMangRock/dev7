package levelzombies.child;

import levelzombies.LevelZombies;
import levelzombies.ModSounds;
import levelzombies.ability.CrowdControl;
import levelzombies.growth.TickEndQueue;
import levelzombies.myth.Foes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;

/** 조건을 스스로 알아내야 배우는 히든 기술 여섯. 하나만 지닐 수 있고, 싸울 때 5분에 한 번씩 아이가 스스로 쓴다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class Secrets {
    private static final double RANGE = 12;
    /** 멈춘 시간의 꽃: 준비, 멈추는 시간 */
    private static final double STOP_AT = 1.9;
    private static final double STOP_SECONDS = 4;
    private static final int FLOWERS = 12;
    private static final int MOON_TICKS = 6000;
    private static final int SAME_TICKS = 8;

    /** 정해진 때에, 한 자리의 둘레를 때린다. */
    interface Sweep {
        void at(double seconds, Vec3 center, double range, double damage);
    }

    /** 멈춘 동안 쌓인 피해 */
    private static final class Held {
        private final Child child;
        private final int until;
        private double damage;

        private Held(Child child) {
            this.child = child;
            until = child.tickCount + (int) (STOP_SECONDS * 20) + 5;
        }
    }

    private static final Map<LivingEntity, Held> HELD = new WeakHashMap<>();
    private static final Map<Player, Integer> TOGETHER_AT = new WeakHashMap<>();

    private Secrets() {
    }

    // ---- 알아내기 ----

    static void find(Player owner, Child child, ChildData data, Act act) {
        if (!data.found.add(act)) return;
        if (data.secret == null) data.secret = act;
        ChildCue.SECRET.show(child, act, List.of(), owner.position());
        child.say(ModSounds.MYTHIC, 1.4F);
        Child.tell(owner, new TranslatableComponent("levelzombies.child.secret_found", child.getDisplayName(), act.title(data.form())));
        Children.save(owner);
    }

    /** 솜씨나 기술이 늘 때마다 */
    static void check(Player owner, Child child, ChildData data) {
        if (data.age() != Age.ADULT || data.rank() < ChildData.RANKS.length) return;
        if (!data.feared) find(owner, child, data, Act.TIME);
        if (Act.LEARNED.stream().filter(act -> act != Act.ARROW && act != Act.GUARD).allMatch(data::knows)) find(owner, child, data, Act.GODDESS);
    }

    /** 1초마다: 보름달이 뜬 밤을 꽃밭에서 함께 보내는가 */
    static void watch(ServerPlayer player, Child child, ChildData data) {
        if (data.found.contains(Act.MOON) || !data.age().isAtLeast(Age.CHILD)) return;
        if (!isMoonlit(player)) {
            data.moonTicks = 0;
            return;
        }
        if (child.isWaiting() || child.distanceToSqr(player) > 144 || !inFlowers(player)) return;
        data.moonTicks += 20;
        if (data.moonTicks >= MOON_TICKS) find(player, child, data, Act.MOON);
    }

    private static boolean isMoonlit(Player player) {
        return player.level.isNight() && player.level.getMoonPhase() == 0 && player.level.dimensionType().hasSkyLight();
    }

    /** 꽃밭에서 자고 일어나도 밤을 함께 보낸 것이다. */
    static void slept(ServerPlayer player) {
        Child child = Children.of(player);
        ChildData data = Children.data(player);
        if (child != null && data.age().isAtLeast(Age.CHILD) && isMoonlit(player) && !child.isWaiting() && child.distanceToSqr(player) < 256 && inFlowers(player)) find(player, child, data, Act.MOON);
    }

    private static boolean inFlowers(Player player) {
        BlockPos here = player.blockPosition();
        return BlockPos.betweenClosedStream(here.offset(-6, -2, -6), here.offset(6, 2, 6)).filter(pos -> player.level.getBlockState(pos).is(BlockTags.FLOWERS)).limit(FLOWERS).count() >= FLOWERS;
    }

    /** 위험해진 아이가 나을 때까지 지켜 주었다. */
    static void guarded(Player owner, Child child) {
        ChildData data = child.data();
        if (data == null) return;
        data.guarded++;
        if (data.guarded >= ChildData.GUARDED) find(owner, child, data, Act.PETAL);
        else Child.tell(owner, new TranslatableComponent("levelzombies.child.thanks", child.getDisplayName()));
    }

    /** 주인과 아이가 같은 적을 거의 동시에 때렸는가. 누가 뒤에 때렸든 한 번으로 센다. */
    static void checkTogether(Player owner, Child child, LivingEntity victim, int otherHit, int otherHitAt) {
        ChildData data = Children.data(owner);
        if (otherHit != victim.getId() || child.tickCount - otherHitAt > SAME_TICKS || !data.age().isAtLeast(Age.TEEN) || data.found.contains(Act.TOGETHER)) return;
        if (child.tickCount - TOGETHER_AT.getOrDefault(owner, -1000) < 10 && child.tickCount >= TOGETHER_AT.getOrDefault(owner, 0)) return;
        TOGETHER_AT.put(owner, child.tickCount);
        if (++data.together >= ChildData.TOGETHER) find(owner, child, data, Act.TOGETHER);
    }

    // ---- 쓰기 ----

    /** 지닌 히든 기술을 지금 쓸 수 있으면 그것. 마지막 꽃잎은 주인이 쓰러질 때만 저절로 나온다. */
    @Nullable
    static Act ready(Child child, ChildData data) {
        return data.age() == Age.ADULT && data.secret != null && data.secret != Act.PETAL && child.level.getGameTime() >= data.secretReady ? data.secret : null;
    }

    static void used(Child child, ChildData data, Player owner, Act act) {
        if (act == Act.PETAL) return;
        data.secretReady = child.level.getGameTime() + (long) (act.rest * 20);
        Children.save(owner);
    }

    static void cast(Child child, Act act, Player owner, List<LivingEntity> foes, Sweep sweep, Vec3 middle) {
        ChildData data = child.data();
        if (data == null) return;
        switch (act) {
            case GHOST -> {
                child.say(ModSounds.CHLORIS_BLOOM, 1.2F);
                child.after(1.5, () -> Child.callGhost(child, owner, data.friend));
            }
            case GODDESS -> {
                child.say(ModSounds.CHLORIS_RISE, 0.8F);
                child.after(2.2, () -> child.say(ModSounds.CHLORIS_SPIN, 0.7F));
                for (double at : new double[]{2.8, 3.4, 4, 4.6}) sweep.at(at, middle, RANGE, 12);
                child.after(5.5, () -> child.say(ModSounds.CHLORIS_BURST, 0.7F));
                sweep.at(5.55, middle, RANGE, 40);
            }
            case TIME -> child.after(STOP_AT, () -> {
                child.say(ModSounds.CHRONOS, 1.3F);
                for (LivingEntity foe : child.foes(middle, RANGE + 2)) {
                    if (Foes.isBoss(foe)) {
                        Fights.slow(foe, 20, 3);
                        continue;
                    }
                    CrowdControl.hold(foe, (int) (STOP_SECONDS * 20));
                    HELD.put(foe, new Held(child));
                    TickEndQueue.add((int) (STOP_SECONDS * 20), () -> release(foe));
                }
            });
            case MOON -> {
                Vec3 center = child.position();
                child.say(ModSounds.CHLORIS_SKY, 1.2F);
                for (int i = 0; i < 10; i++) {
                    child.after(1.5 + i, () -> {
                        for (LivingEntity friend : Fights.friends(child, owner, 9)) friend.heal(2);
                        for (LivingEntity foe : child.foes(center, 9)) Fights.slow(foe, 30, 2);
                        Fights.bless(owner, MobEffects.DAMAGE_RESISTANCE, 30, 0);
                    });
                    sweep.at(1.6 + i, center, 9, 4);
                }
            }
            case TOGETHER -> {
                child.say(ModSounds.CHLORIS_BLOOM, 1.1F);
                child.after(1.5, () -> child.say(ModSounds.SLASH, 1.2F));
                sweep.at(2, middle, RANGE, 16);
                sweep.at(2.6, middle, RANGE, 16);
                child.after(3.25, () -> child.say(ModSounds.CHLORIS_BURST, 0.9F));
                sweep.at(3.33, middle, RANGE, 48);
            }
            default -> { }
        }
    }

    // ---- 멈춘 시간의 꽃 ----

    private static void release(LivingEntity foe) {
        Held held = HELD.remove(foe);
        if (held != null && foe.isAlive() && !held.child.isRemoved()) held.child.strikeFlare(foe, held.damage + 10 * held.child.strength());
    }

    /** 멈춘 적에게 들어간 피해는 쌓였다가 한꺼번에 들어간다. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttack(LivingAttackEvent event) {
        Held held = HELD.get(event.getEntityLiving());
        if (held == null || event.getSource().isBypassInvul()) return;
        // 아이가 사라졌으면 멈춘 시간도 풀린다.
        if (held.child.isRemoved() || held.child.tickCount > held.until) {
            HELD.remove(event.getEntityLiving());
            return;
        }
        held.damage += event.getAmount();
        event.setCanceled(true);
    }

    // ---- 마지막 꽃잎 ----

    /** 쓰러질 주인을 하루에 한 번 살린다. 토템이 먼저 듣는다. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDeath(LivingDeathEvent event) {
        if (event.isCanceled() || !(event.getEntityLiving() instanceof ServerPlayer player) || event.getSource() == DamageSource.OUT_OF_WORLD) return;
        Child child = Children.of(player);
        ChildData data = Children.data(player);
        long day = Care.day(player);
        if (child == null || data.secret != Act.PETAL || data.petalDay == day || child.distanceToSqr(player) > 32 * 32) return;
        event.setCanceled(true);
        data.petalDay = day;
        player.setHealth(player.getMaxHealth() / 2);
        player.invulnerableTime = 60;
        player.clearFire();
        Fights.bless(player, MobEffects.DAMAGE_RESISTANCE, 60, 4);
        child.interrupt();
        Fights.begin(child, Act.PETAL, null);
        child.say(ModSounds.CHLORIS_GUARD, 1.1F);
        child.after(1.45, () -> {
            for (LivingEntity foe : child.foes(player.position(), 6)) Fights.push(foe, player.position(), 1.8);
            child.say(ModSounds.CHLORIS_BURST, 1.1F);
        });
        Child.tell(player, new TranslatableComponent("levelzombies.child.petal_saved", child.getDisplayName()));
        Children.save(player);
    }
}
