package levelzombies.ability;

import levelzombies.data.ZombieData;
import net.minecraft.world.entity.monster.Zombie;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 기본 스킬이 어떤 상위 스킬로 이어지는지와, 좀비가 능력 셋 중 하나를 고르는 점수 */
public final class Evolutions {
    private record Path(Ability base, int level, Ability evolved) {
    }

    private static final List<Path> PATHS = List.of(
            new Path(SpecialAbilities.RAISE_DEAD, 5, EvolvedAbilities.DEAD_LORD),
            new Path(SpecialAbilities.OFFERING, 5, EvolvedAbilities.BLOOD_FEAST),
            new Path(SpecialAbilities.HEAL, 5, EvolvedAbilities.REVIVAL_LIGHT),
            new Path(SpecialAbilities.BANNER, 5, EvolvedAbilities.ALL_OUT_ATTACK),
            new Path(KindAbilities.RAPID_VOLLEY, 5, EvolvedAbilities.GHOST_CAVALRY),
            new Path(KindAbilities.LIGHTNING, 5, EvolvedAbilities.STORM_EYE),
            new Path(MythicAbilities.APHRODITE, 3, EvolvedAbilities.MASS_CHARM));

    /** 함께 있으면 서로 좋아지는 능력 */
    private static final List<Set<String>> SYNERGIES = List.of(
            Set.of("persistent", "barrier"), Set.of("persistent", "giant"), Set.of("persistent", "titan"), Set.of("persistent", "guardian"),
            Set.of("vampiric", "barrier"), Set.of("vampiric", "berserk"), Set.of("swift", "berserk"), Set.of("attack", "berserk"),
            Set.of("venom", "cursed"), Set.of("frost", "medusa"), Set.of("frost", "chronos"), Set.of("medusa", "chronos"),
            Set.of("tough", "thorns"), Set.of("heavy", "giant"), Set.of("explosive", "magnet_pull"), Set.of("explosive", "splitting"),
            Set.of("hunter", "gluttony"), Set.of("gluttony", "soul_siphon"), Set.of("infectious", "hunter"), Set.of("last_stand", "hades"),
            Set.of("hades", "titan"), Set.of("invisible", "stealth"), Set.of("flying", "range"), Set.of("zeus", "swift"),
            Set.of("zeus", "quick_aim"), Set.of("lightning", "quick_aim"), Set.of("trident_volley", "pierce"), Set.of("throw_damage", "pierce"),
            Set.of("precise_shot", "rapid_volley"), Set.of("mending_aura", "overheal"), Set.of("mending_aura", "sharing"),
            Set.of("heal", "overheal"), Set.of("raise_dead", "sacrifice"), Set.of("sacrifice", "fast_raise"), Set.of("sacrifice", "hard_bone"),
            Set.of("offering", "killing_instinct"), Set.of("offering", "hunter"), Set.of("offering", "gluttony"),
            Set.of("banner", "commander"), Set.of("iron_formation", "escort"), Set.of("nyx", "stealth"), Set.of("aion", "persistent"));

    private Evolutions() {
    }

    static boolean hasEvolved(ZombieData data) {
        return data.abilities().keySet().stream().anyMatch(ability -> ability.tier == Tier.EVOLVED);
    }

    /** 조건이 채워졌는데 아직 못 얻은 상위 스킬. 한 마리는 하나만 가진다. */
    @Nullable
    static Ability ready(ZombieData data) {
        if (hasEvolved(data)) return null;
        return PATHS.stream().filter(path -> data.ownLevel(path.base) >= path.level).map(Path::evolved).findFirst().orElse(null);
    }

    /** 상위 스킬을 향해 키우고 있는 기본 스킬. 여럿이면 가장 많이 키운 것 */
    @Nullable
    static Ability growing(ZombieData data) {
        if (hasEvolved(data)) return null;
        Ability best = null;
        for (Path path : PATHS) {
            if (data.ownLevel(path.base) > (best == null ? 0 : data.ownLevel(best))) best = path.base;
        }
        return best;
    }

    /** 뽑힌 능력 가운데 이 좀비에게 가장 어울리는 것 */
    static Ability choose(Zombie zombie, ZombieData data, List<Ability> candidates) {
        Ability growing = growing(data);
        Map<Ability, Float> scores = new LinkedHashMap<>();
        for (Ability ability : candidates) scores.put(ability, score(data, ability, growing) + zombie.getRandom().nextFloat() * 3);
        return scores.entrySet().stream().max(Map.Entry.comparingByValue()).orElseThrow().getKey();
    }

    static int score(ZombieData data, Ability ability, @Nullable Ability growing) {
        int score = 0;
        if (ability == growing && PATHS.stream().anyMatch(path -> path.base == ability && data.ownLevel(ability) == path.level - 1)) score += 5;
        boolean own = ability == growing || ability.tier == Tier.SPECIAL || ability.tier == Tier.EVOLVED
                || Arrays.asList(SpecialAbilities.innate(data.kind())).contains(ability);
        if (own) score += 3;
        boolean fits = data.abilities().keySet().stream()
                .anyMatch(other -> other != ability && SYNERGIES.contains(Set.of(other.id, ability.id)));
        if (fits) score += 2;
        if (ability.tier == Tier.MYTHIC) score += 4;
        return score;
    }
}
