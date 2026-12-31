package levelzombies.growth;

import levelzombies.ModSounds;
import levelzombies.ability.Ability;
import levelzombies.ability.AbilityDraw;
import levelzombies.ability.Boost;
import levelzombies.ability.HighAbilities;
import levelzombies.ability.Minions;
import levelzombies.ability.Mount;
import levelzombies.ability.SpecialAbilities;
import levelzombies.ability.Tier;
import levelzombies.data.KeptZombies;
import levelzombies.data.Kind;
import levelzombies.data.ZombieData;
import levelzombies.myth.MythConfig;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import net.minecraft.util.RandomSource;

/** 태어나기, 경험치, 레벨업, 승급 */
public final class Growth {
    /** 등급별 등장 확률 %. 날짜를 보지 않을 때도 이것을 쓴다. */
    private static final double[] GRADE_CHANCES = {40, 25, 15, 10, 7, 3};
    /** 이 등급부터 센 좀비로 친다. */
    private static final int HIGH = 3;
    private static final int[] DAYS = {1, 30, 100};
    /** 그 날의 등급별 비율. 사이의 날은 고르게 이어진다. */
    private static final double[][] BY_DAY = {{60, 25, 10, 4, 1, 0}, GRADE_CHANCES, {10, 25, 15, 20, 17, 13}};

    private Growth() {
    }

    /** 처음 한 번만 등급, 장비, 시작 능력을 정한다. */
    public static void initialize(Zombie zombie, ZombieData data) {
        int grade = data.forcedGrade() >= 0 ? data.forcedGrade() : roll(zombie.level(), zombie.getRandom());
        data.start(grade, zombie.getMaxHealth());
        chooseKind(zombie, data, grade);
        Gear.equip(zombie, grade);
        for (int i = 0; i < grade; i++) drawAbility(zombie, data, false);
        ZombieStats.refresh(zombie, data);
        zombie.setHealth(zombie.getMaxHealth());
    }

    private static void chooseKind(Zombie zombie, ZombieData data, int grade) {
        // 다른 몹을 탄 좀비와 허스크 같은 다른 계열은 바뀌지 않는다.
        boolean natural = data.forcedGrade() < 0 && zombie.getType() == EntityType.ZOMBIE && !zombie.isPassenger();
        Kind kind = data.forcedKind() != null ? data.forcedKind() : natural ? Kind.roll(grade, zombie.getRandom()) : Kind.NORMAL;
        data.setKind(kind);
        if (kind == Kind.NORMAL) return;
        zombie.setBaby(false);
        Gear.giveWeapon(zombie, kind);
        for (Ability ability : SpecialAbilities.innate(kind)) {
            // 불려 나온 살인자는 제물을 부르지 않는다.
            if (ability != SpecialAbilities.OFFERING || !data.isMinion()) data.setAbility(ability, startLevel(kind, grade, zombie.getRandom()));
        }
    }

    /** 낚시꾼은 등급이 높을수록 좋은 낚싯대를 들고, 보물 좀비는 레벨이 오르지 않아서 태어날 때 보물의 크기를 정한다. */
    private static int startLevel(Kind kind, int grade, RandomSource random) {
        return switch (kind) {
            case FISHER -> Mth.clamp(grade - 2, 1, 5);
            case TREASURE -> Mth.clamp(grade - 2 + random.nextInt(3), 1, 5);
            default -> 1;
        };
    }

    /** 그 세계의 날짜로 뽑는다. */
    public static int roll(Level level, RandomSource random) {
        if (!MythConfig.STRONGER_BY_DAY.get()) return rollGrade(random);
        return pick(oddsOn(1 + level.getDayTime() / 24000 * MythConfig.DAY_SPEED.get()), GRADE_CHANCES.length, random);
    }

    /** limit보다 낮은 등급 가운데 비율대로. 설정에서 모두 0으로 했으면 0등급 */
    private static int pick(double[] odds, int limit, RandomSource random) {
        double all = 0;
        for (int grade = 0; grade < limit; grade++) all += odds[grade] * MythConfig.grade(grade);
        // 첫날에는 5등급이 원래 없다. 설정에서 5등급만 남겼으면 날짜를 보지 않는 비율로 뽑는다.
        if (all <= 0) return odds == GRADE_CHANCES ? 0 : pick(GRADE_CHANCES, limit, random);
        double roll = random.nextDouble() * all;
        for (int grade = 0; grade < limit; grade++) {
            roll -= odds[grade] * MythConfig.grade(grade);
            if (roll < 0) return grade;
        }
        return 0;
    }

    /** day일째의 등급별 등장 확률 %. 3등급 이상의 합은 설정에 적힌 값을 따른다. */
    public static double[] oddsOn(double day) {
        double at = Math.max(DAYS[0], Math.min(DAYS[2], day));
        int from = at < DAYS[1] ? 0 : 1;
        double k = (at - DAYS[from]) / (DAYS[from + 1] - DAYS[from]);
        double[] odds = new double[GRADE_CHANCES.length];
        double low = 0, high = 0;
        for (int grade = 0; grade < odds.length; grade++) {
            odds[grade] = Mth.lerp(k, BY_DAY[from][grade], BY_DAY[from + 1][grade]);
            if (grade < HIGH) low += odds[grade];
            else high += odds[grade];
        }
        double wanted = Mth.lerp(k, highOn(from), highOn(from + 1));
        for (int grade = 0; grade < odds.length; grade++) odds[grade] *= grade < HIGH ? (100 - wanted) / low : wanted / high;
        return odds;
    }

    private static double highOn(int index) {
        return (index == 0 ? MythConfig.HIGH_FIRST_DAY : index == 1 ? MythConfig.HIGH_DAY_30 : MythConfig.HIGH_DAY_100).get();
    }

    static int rollGrade(RandomSource random) {
        return pick(GRADE_CHANCES, GRADE_CHANCES.length, random);
    }

    /** 부르는 좀비보다 낮은 등급을 등장 확률의 비율대로 */
    public static int rollGradeBelow(int limit, RandomSource random) {
        return pick(GRADE_CHANCES, Math.max(1, Math.min(limit, GRADE_CHANCES.length)), random);
    }

    /** 버프를 준 지휘관과 소환수를 부른 좀비도 일부를 받는다. 번 좀비의 몫은 줄지 않는다. */
    public static void addExperience(Zombie zombie, ZombieData data, float amount) {
        amount *= MythConfig.ZOMBIE_EXPERIENCE.get().floatValue();
        if (amount <= 0 || !zombie.isAlive()) return;
        if (data.boostGiver(Boost.BANNER) != null
                && ((ServerLevel) zombie.level()).getEntity(data.boostGiver(Boost.BANNER)) instanceof Zombie commander) {
            grant(commander, ZombieData.ready(commander), amount * 0.2F);
        }
        if (data.isRaised()) {
            Zombie owner = Minions.ownerOf(zombie, data);
            grant(owner, ZombieData.ready(owner), amount * 0.3F);
        }
        grant(zombie, data, amount);
    }

    private static void grant(@Nullable Zombie zombie, @Nullable ZombieData data, float amount) {
        if (data == null || !zombie.isAlive() || data.isMinion()) return;
        data.setExperience(data.experience() + amount);
        while (data.experience() >= data.experienceToNext()) {
            data.setExperience(data.experience() - data.experienceToNext());
            levelUp(zombie, data);
        }
    }

    public static void levelUp(Zombie zombie, ZombieData data) {
        boolean stacking = data.level(HighAbilities.STACKING) > 0;
        data.addLevel();
        // 승급을 먼저 하고 새 등급의 확률표로 뽑는다.
        int newGrade = Math.min(ZombieData.MAX_GRADE, data.level() / 5);
        boolean promoted = data.level() % 5 == 0 && newGrade > data.grade();
        if (promoted) {
            data.promote(newGrade);
            Gear.equip(zombie, newGrade);
            Mount.onPromote(zombie, data);
        }
        drawAbility(zombie, data, true);
        if (data.level(SpecialAbilities.RAISE_DEAD) > 0) Minions.growRaised(zombie);
        // 중첩을 뽑은 레벨업에서는 얻지 않고 다음 레벨업부터 얻는다.
        if (stacking) Gear.addEnchantment(zombie);
        ZombieStats.refresh(zombie, data);
        KeptZombies.get(zombie.getServer()).update(zombie, data);
        // 명령어나 소환 알로 레벨을 올려 부르는 동안에는 장면을 보이지 않는다.
        if (zombie.tickCount > 0) Stage.show(promoted ? Scene.PROMOTE : Scene.LEVEL_UP, zombie, 0, data.grade());
        cue(zombie, data, promoted ? ModSounds.PROMOTE : ModSounds.LEVELUP_A);
    }

    /** 얻은 능력을 돌려준다. 더 얻을 것이 없으면 null */
    @Nullable
    public static Ability drawAbility(Zombie zombie, ZombieData data, boolean atLevelUp) {
        Ability ability = AbilityDraw.draw(zombie, data, atLevelUp);
        if (ability != null) gain(zombie, data, ability);
        return ability;
    }

    /** 능력 하나를 얻거나 한 레벨 올린다. */
    public static void gain(Zombie zombie, ZombieData data, Ability ability) {
        data.setAbility(ability, data.ownLevel(ability) + 1);
        ability.onGain(zombie, data, data.ownLevel(ability));
        if (data.ownLevel(ability) == 1 && zombie.isAddedToWorld()) {
            if (ability.tier == Tier.EVOLVED) {
                if (zombie.tickCount > 0) Stage.show(Scene.EVOLVE, zombie);
                cue(zombie, data, ModSounds.EVOLVE);
            } else if (ability.tier == Tier.MYTHIC) {
                cue(zombie, data, ModSounds.MYTHIC);
            }
        }
        // 다음 뽑기가 새 수치(넉백 저항 등)를 보고 고르게 한다.
        ZombieStats.refresh(zombie, data);
    }

    /** 한 틱에 여러 일이 겹치면 가장 특별한 소리 하나만 낸다. 뒤로 갈수록 특별하다. */
    private static final List<SoundEvent> SOUNDS = List.of(ModSounds.LEVELUP_A, ModSounds.PROMOTE, ModSounds.EVOLVE, ModSounds.MYTHIC);

    private static void cue(Zombie zombie, ZombieData data, SoundEvent sound) {
        if (data.growthSound == null) {
            TickEndQueue.add(() -> {
                zombie.playSound(data.growthSound, data.growthSound == ModSounds.LEVELUP_A ? 0.7F : 2, 1);
                data.growthSound = null;
            });
        }
        if (data.growthSound == null || SOUNDS.indexOf(sound) > SOUNDS.indexOf(data.growthSound)) data.growthSound = sound;
    }

    /** 명령어나 소환 알로 정해진 등급, 레벨, 종류의 좀비를 부른다. */
    @Nullable
    public static Zombie summon(ServerLevel world, Vec3 place, float yaw, int grade, int level, Kind kind, MobSpawnType reason) {
        Zombie zombie = EntityType.ZOMBIE.create(world);
        if (zombie == null) return null;
        zombie.moveTo(place.x, place.y, place.z, yaw, 0);
        zombie.finalizeSpawn(world, world.getCurrentDifficultyAt(zombie.blockPosition()), reason, null, null);
        ZombieData data = ZombieData.get(zombie);
        data.forceGrade(grade);
        data.forceKind(kind);
        initialize(zombie, data);
        world.addFreshEntityWithPassengers(zombie);
        for (int i = 1; i < level; i++) levelUp(zombie, data);
        zombie.setHealth(zombie.getMaxHealth());
        return zombie;
    }
}
