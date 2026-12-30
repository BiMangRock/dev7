package levelzombies.scroll;

import levelzombies.LevelZombies;
import levelzombies.ModSounds;
import levelzombies.ability.CrowdControl;
import levelzombies.growth.TickEndQueue;
import levelzombies.mob.Petrify;
import levelzombies.myth.Foes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;

/** 새긴 힘이 하는 일. 무기마다 고치지 않고 모두 여기에 모은다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class ScrollPowers {
    /** 빛기둥이 내리치는 타격 */
    static final int PILLAR_HIT = 5;
    /** 더 때리지 않으면 쌓인 빛이 사라진다. */
    private static final int LIGHT_TICKS = 200;
    private static final double PRISM_RANGE = 2.5;
    private static final int PRISM_TICKS = 60;
    private static final int PRISM_EVERY = 10;
    private static final float PRISM_DAMAGE = 1;
    private static final double SPLINTER_RANGE = 3;
    private static final double BURST_RANGE = 3.5;
    private static final int FLOWER_TICKS = 400;
    /** 꽃씨가 옮겨붙는 적의 수 */
    private static final int SEEDS = 3;
    private static final double FIREWORK_RANGE = 2.5;
    private static final float ALL_CHANCE = 0.2F;
    /** 힘을 쓰느라 깎이는 내 체력. 하트 한 칸 밑으로는 깎지 않는다. */
    private static final float COST = 1;
    private static final float COST_FLOOR = 2;

    private static final class Light {
        private int count;
        private long at;
    }

    private record Flower(Player owner, Rune rune, long until) {
    }

    /** 신성과 타락한 신성은 따로 센다. */
    private static final Map<LivingEntity, Map<Engraving, Light>> LIGHTS = new WeakHashMap<>();
    private static final Map<LivingEntity, Flower> FLOWERS = new WeakHashMap<>();

    private ScrollPowers() {
    }

    // ---- 때렸을 때 ----

    /** full은 힘을 끝까지 모은 공격인가. 맞은 틱의 계산이 끝난 뒤에 힘을 낸다. */
    static void hit(Player player, LivingEntity victim, Rune rune, boolean full) {
        switch (rune.kind()) {
            case HOLY, FALLEN -> {
                if (full) light(player, victim, rune);
            }
            case STONE -> {
                if (player.getRandom().nextFloat() * 100 < rune.stoneChance()) TickEndQueue.add(() -> petrify(player, victim, rune));
            }
            // 이 공격에 죽어도 꽃이 터지도록 바로 심는다.
            case BLOOM, BLOOD -> {
                if (!hasFlower(victim)) plant(player, victim, rune, true);
            }
            case JEST -> {
                if (full) TickEndQueue.add(() -> jest(player, victim, rune));
            }
            case WRAITH -> { }
        }
    }

    /** 이 적을 새긴 무기로 잡았을 때 */
    static void kill(Player player, LivingEntity victim, Rune rune) {
        if (rune.kind() == Engraving.WRAITH && !Foes.isBoss(victim)) TickEndQueue.add(() -> Ghost.raise(player, victim, rune));
    }

    private static void sound(LivingEntity at, SoundEvent sound, float volume, float pitch) {
        at.level().playSound(null, at.getX(), at.getY(), at.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    /** 내 체력을 조금 쓴다. 실제로 깎인 만큼을 돌려준다. */
    static float pay(Player player) {
        if (player.getAbilities().invulnerable) return 0;
        float before = player.getHealth(), after = Math.max(Math.min(before, COST_FLOOR), before - COST);
        if (after < before) player.setHealth(after);
        return before - after;
    }

    // ---- 신성과 타락한 신성 ----

    private static void light(Player player, LivingEntity victim, Rune rune) {
        Light light = LIGHTS.computeIfAbsent(victim, key -> new EnumMap<>(Engraving.class)).computeIfAbsent(rune.kind(), key -> new Light());
        long now = victim.level().getGameTime();
        if (now - light.at > LIGHT_TICKS) light.count = 0;
        light.at = now;
        light.count++;
        ScrollCue.LIGHT.show(victim, ScrollCue.code(rune) + 100 * light.count);
        if (light.count < PILLAR_HIT) return;
        light.count = 0;
        TickEndQueue.add(() -> pillar(player, victim, rune));
    }

    private static void pillar(Player player, LivingEntity victim, Rune rune) {
        boolean fallen = rune.kind() == Engraving.FALLEN;
        Vec3 place = victim.position();
        float paid = fallen ? pay(player) : 0;
        (fallen ? ScrollCue.BLOOD_PILLAR : ScrollCue.HOLY_PILLAR).showAt(victim, place, 0);
        sound(victim, fallen ? ModSounds.LORD_BOLT : ModSounds.BOLT, 0.8F, fallen ? 0.8F : 1.4F);
        if (victim.isAlive()) ScrollDamage.strike(player, rune.kind(), victim, rune.pillar(victim.getMobType() == MobType.UNDEAD));
        if (!rune.isSpecial()) return;
        if (!fallen) prism(player, victim, place);
        else if (!victim.isAlive() && paid > 0 && player.isAlive()) player.heal(paid);
    }

    /** 기둥이 선 자리에 남아 둘레의 적을 태우는 장판 */
    private static void prism(Player player, LivingEntity source, Vec3 place) {
        ScrollCue.PRISM.showAt(source, place, PRISM_TICKS / 20.0);
        for (int i = PRISM_EVERY; i <= PRISM_TICKS; i += PRISM_EVERY) {
            TickEndQueue.add(i, () -> {
                if (player.isRemoved()) return;
                for (LivingEntity foe : near(player, place.add(0, 1, 0), PRISM_RANGE)) {
                    ScrollDamage.strike(player, Engraving.HOLY, foe, PRISM_DAMAGE);
                    burn(foe, 40);
                }
            });
        }
    }

    // ---- 석화 ----

    private static void petrify(Player player, LivingEntity victim, Rune rune) {
        if (!victim.isAlive()) return;
        harden(victim, rune.stoneTicks(), rune.isSpecial() ? () -> TickEndQueue.add(() -> splinter(player, victim, rune)) : null);
    }

    /** 보스는 굳지 않고 느려지기만 한다. */
    private static void harden(LivingEntity victim, int ticks, @Nullable Runnable broken) {
        if (Foes.isBoss(victim)) slow(victim, ticks, 1);
        else Petrify.freeze(victim, ticks, broken);
    }

    /** 굳은 적이 깨지면 파편이 튀어 옆의 적까지 굳힌다. 그 적이 깨져도 다시 튀지는 않는다. */
    private static void splinter(Player player, LivingEntity victim, Rune rune) {
        List<LivingEntity> foes = near(player, Foes.middle(victim), SPLINTER_RANGE);
        foes.remove(victim);
        ScrollCue.SPLINTERS.showAt(victim, victim.position(), SPLINTER_RANGE);
        sound(victim, ModSounds.STONE_BREAK, 1, 1.2F);
        for (LivingEntity foe : foes) harden(foe, rune.stoneTicks(), null);
    }

    private static void slow(LivingEntity victim, int ticks, int amplifier) {
        victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, amplifier));
        CrowdControl.markSlowed(victim, ticks);
    }

    // ---- 개화와 핏빛 개화 ----

    static boolean hasFlower(LivingEntity victim) {
        Flower flower = FLOWERS.get(victim);
        return flower != null && victim.level().getGameTime() < flower.until;
    }

    /** byHand가 거짓이면 옮겨붙은 꽃이라 내 체력을 깎지 않는다. */
    private static void plant(Player player, LivingEntity victim, Rune rune, boolean byHand) {
        boolean blood = rune.kind() == Engraving.BLOOD;
        FLOWERS.put(victim, new Flower(player, rune, victim.level().getGameTime() + FLOWER_TICKS));
        if (blood && byHand) pay(player);
        (blood ? ScrollCue.BLOOD_PLANT : ScrollCue.PLANT).show(victim, byHand ? player : null, FLOWER_TICKS / 20.0);
        sound(victim, ModSounds.SEED_DROP, 0.8F, blood ? 0.9F : 1.3F);
    }

    /** 꽃이 핀 적이 죽었다. 꽃이 터진 피해로 죽었으면 다시 터지지 않는다. */
    static void wither(LivingEntity victim, boolean byFlower) {
        boolean ready = hasFlower(victim);
        Flower flower = FLOWERS.remove(victim);
        if (ready && !byFlower && !flower.owner.isRemoved()) TickEndQueue.add(() -> burst(flower.owner, victim, flower.rune));
    }

    private static void burst(Player player, LivingEntity victim, Rune rune) {
        Vec3 middle = Foes.middle(victim);
        List<LivingEntity> foes = near(player, middle, BURST_RANGE);
        foes.remove(victim);
        boolean blood = rune.kind() == Engraving.BLOOD;
        (blood ? ScrollCue.BLOOD_BURST : ScrollCue.BURST).showAt(victim, victim.position(), BURST_RANGE);
        sound(victim, ModSounds.POLLEN_BLAST, 0.8F, blood ? 0.8F : 1.3F);
        for (LivingEntity foe : foes) ScrollDamage.strike(player, rune.kind(), foe, rune.burst());
        if (player.isAlive() && player.level() == victim.level()) {
            player.heal(rune.heal());
            ScrollCue.HEAL.showFrom(player, middle, rune.kind().ordinal());
        }
        if (!rune.isSpecial()) return;
        List<LivingEntity> next = new ArrayList<>();
        for (LivingEntity foe : foes) if (next.size() < SEEDS && foe.isAlive() && !hasFlower(foe)) next.add(foe);
        for (LivingEntity foe : next) plant(player, foe, rune, false);
    }

    // ---- 광기 ----

    private static void jest(Player player, LivingEntity victim, Rune rune) {
        if (!victim.isAlive()) return;
        boolean all = rune.isSpecial() && player.getRandom().nextFloat() < ALL_CHANCE;
        // 불타지 않는 적에게는 얼음과 폭죽만 나온다.
        int trick = victim.fireImmune() ? 1 + player.getRandom().nextInt(2) : player.getRandom().nextInt(3);
        trick(player, victim, rune, all || trick == 0, all || trick == 1, all || trick == 2);
    }

    static void trick(Player player, LivingEntity victim, Rune rune, boolean fire, boolean ice, boolean firework) {
        if (fire) {
            burn(victim, rune.fireTicks());
            ScrollCue.FIRE.show(victim, 0);
            sound(victim, SoundEvents.FIRECHARGE_USE, 0.6F, 1.2F);
        }
        if (ice) {
            slow(victim, rune.iceTicks(), 2);
            ScrollCue.ICE.show(victim, rune.iceTicks() / 20.0);
            sound(victim, SoundEvents.GLASS_BREAK, 0.6F, 1.4F);
        }
        if (firework) {
            ScrollCue.FIREWORK.showAt(victim, victim.position(), FIREWORK_RANGE);
            sound(victim, ModSounds.JACK_BOOM, 0.5F, 1.4F);
            for (LivingEntity foe : near(player, Foes.middle(victim), FIREWORK_RANGE)) ScrollDamage.strike(player, Engraving.JEST, foe, rune.firework());
        }
    }

    private static void burn(LivingEntity victim, int ticks) {
        if (!victim.fireImmune() && victim.getRemainingFireTicks() < ticks) victim.setRemainingFireTicks(ticks);
    }

    // ---- 도구 ----

    static List<LivingEntity> near(Player player, Vec3 center, double range) {
        return Foes.around(player, center, range);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        LIGHTS.clear();
        FLOWERS.clear();
    }
}
