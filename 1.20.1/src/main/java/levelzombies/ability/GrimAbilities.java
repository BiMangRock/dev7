package levelzombies.ability;

import levelzombies.ModSounds;
import levelzombies.data.Kind;
import levelzombies.data.ZombieData;
import levelzombies.growth.ZombieStats;
import levelzombies.net.GrimCue;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static levelzombies.ability.Abilities.add;

/** 적응, 영역 전개, 복사, 사망 선고, 봉인. 상급 가운데서도 싸우는 방법을 바꾸게 하는 능력 */
public final class GrimAbilities {
    /** 같은 무기로 맞을수록 덜 아프다. */
    public static final Ability ADAPT = add(new Ability("adapt", Tier.HIGH, 5) {
        @Override
        public float hurtMultiplier(Zombie zombie, DamageSource source, int lv) {
            WeaponKind kind = WeaponKind.of(source);
            return kind == null ? 1 : 1 - ZombieData.get(zombie).adapting.reduction(kind, lv);
        }

        @Override
        public void onHurt(Zombie zombie, ZombieData data, DamageSource source, float damage, int lv) {
            WeaponKind kind = WeaponKind.of(source);
            if (kind == null) return;
            int before = data.adapting.count(), blocked = Math.round(100 * data.adapting.reduction(kind, lv));
            boolean broken = data.adapting.learn(kind, lv);
            data.dirty = true;
            if (broken) {
                GrimCue.ADAPT_BREAK.show(zombie, source.getEntity(), 0, before);
                ModSounds.playRarely(zombie, SoundEvents.SHIELD_BREAK, 5, 1, 0.7F);
            } else if (blocked > 0) {
                GrimCue.ADAPT_BLOCK.show(zombie, source.getEntity(), 0, blocked);
                ModSounds.playRarely(zombie, SoundEvents.ANVIL_LAND, 5, 0.25F, 1.6F + blocked / 200F);
            }
        }
    });

    /** 돔이 솟은 뒤의 일은 Domains에 있다. */
    public static final Ability DOMAIN = add(new Ability("domain", Tier.HIGH, 5) {
        private static final int REST = 1200;

        @Override
        public void onSecond(Zombie zombie, ZombieData data, int lv) {
            LivingEntity target = zombie.getTarget();
            double radius = Domains.radius(lv);
            if (data.domain != null || target == null || zombie.isPassenger() || zombie.distanceToSqr(target) > radius * radius * 0.36
                    || !zombie.hasLineOfSight(target) || Domains.overlaps(zombie, radius)) return;
            int ticks = (int) (20 * at(lv, 15, 18, 20, 25, 30));
            if (data.useCooldown(this, zombie.level().getGameTime(), Domains.CLOSING + ticks + REST)) Domains.open(zombie, data, lv, ticks);
        }
    });

    /** 둘레의 좀비에게서 잠깐 능력을 베낀다. 복사 좀비 둘이 번갈아 베끼면 끝나지 않는다. */
    public static final Ability COPY = add(new Ability("copy", Tier.HIGH, 5) {
        private static final int TICKS = 400;
        private static final int REST = 600;
        private static final double RANGE = 10;
        /** 다른 복사 좀비의 능력이 이만큼 남을 때까지는 기다린다. 둘이 한꺼번에 베끼면 함께 잃는다. */
        private static final int HANDOVER = 110;

        @Override
        public void onSecond(Zombie zombie, ZombieData data, int lv) {
            long now = zombie.level().getGameTime();
            if (zombie.getTarget() == null || !data.copied().isEmpty() || data.isOnCooldown(this, now)) return;
            Map<Ability, Zombie> found = new LinkedHashMap<>();
            boolean[] wait = {false};
            Nearby.zombies(zombie, RANGE, (other, otherData) -> {
                if (other == zombie) return;
                wait[0] |= otherData.copyLeft(now) > HANDOVER;
                otherData.abilities().forEach((ability, level) -> {
                    if (canCopy(ability, otherData) && level > data.level(ability) && (!found.containsKey(ability) || ZombieData.get(found.get(ability)).level(ability) < level)) found.put(ability, other);
                });
            });
            if (wait[0] || found.isEmpty() || !data.useCooldown(this, now, REST)) return;
            List<Ability> chosen = new ArrayList<>(found.keySet());
            Collections.shuffle(chosen, new Random(zombie.getRandom().nextLong()));
            Map<Ability, Integer> copied = new LinkedHashMap<>();
            for (Ability ability : chosen.subList(0, Math.min(lv, chosen.size()))) {
                Zombie from = found.get(ability);
                GrimCue.COPY.show(zombie, from, 0.15 * copied.size(), copied.size());
                copied.put(ability, ZombieData.get(from).level(ability));
            }
            data.setCopied(copied, now + TICKS);
            ZombieStats.refresh(zombie, data);
            ModSounds.playRarely(zombie, SoundEvents.AMETHYST_CLUSTER_BREAK, 5, 1.6F, 0.6F);
        }
    });

    /** 낫이 떨어지는 일은 Dooms에 있다. */
    public static final Ability DOOM = add(new Ability("doom", Tier.HIGH, 5) {
        private static final int REST = 1200;
        private static final double RANGE = 16;

        @Override
        public void onSecond(Zombie zombie, ZombieData data, int lv) {
            if (data.doom != null || !(zombie.getTarget() instanceof Player player) || zombie.distanceToSqr(player) > RANGE * RANGE
                    || !Sides.isFoe(player) || Dooms.isMarked(player) || !zombie.hasLineOfSight(player)) return;
            if (data.useCooldown(this, zombie.level().getGameTime(), Dooms.SECONDS * 20 + REST)) Dooms.mark(zombie, data, player, lv);
        }
    });

    /** 플레이어를 때리면 들고 있던 칸을 잠근다. 잠긴 뒤의 일은 Seals에 있다. */
    public static final Ability SEAL = add(new Ability("seal", Tier.HIGH, 5) {
        /** 풀린 다음 다시 잠글 때까지 10초는 쉰다. */
        private static final int REST = Seals.TICKS * 2;

        @Override
        public void onHit(Zombie zombie, ZombieData data, LivingEntity victim, float damage, int lv) {
            if (!(victim instanceof Player player) || !Seals.canSeal(player)) return;
            if (data.useCooldown(this, zombie.level().getGameTime(), REST)) Seals.seal(zombie, player, lv);
        }
    });

    /** 베껴도 뜻이 없거나, 얻는 순간이나 남긴 기록이 있어야 하는 것 */
    private static final Set<String> NOT_COPIED = Set.of("copy", "absorption", "twin", "summoner", "stacking", "max_health", "hunter", "gluttony", "soul_siphon");

    private GrimAbilities() {
    }

    static void init() {
    }

    /** 종류마다의 전용 스킬과 신화 능력은 베끼지 못한다. */
    static boolean canCopy(Ability ability, ZombieData from) {
        return ability.tier.ordinal() <= Tier.HIGH.ordinal() && !NOT_COPIED.contains(ability.id) && Kind.NORMAL.allows(ability);
    }
}
