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
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Random;

/** 태어나기, 경험치, 레벨업, 승급 */
public final class Growth {
    /** 등급별 등장 확률 % */
    private static final int[] GRADE_CHANCES = {40, 25, 15, 10, 7, 3};

    private Growth() {
    }

    /** 처음 한 번만 등급, 장비, 시작 능력을 정한다. */
    public static void initialize(Zombie zombie, ZombieData data) {
        int grade = data.forcedGrade() >= 0 ? data.forcedGrade() : rollGrade(zombie.getRandom());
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
            if (ability != SpecialAbilities.OFFERING || !data.isMinion()) data.setAbility(ability, 1);
        }
    }

    static int rollGrade(Random random) {
        int roll = random.nextInt(100);
        for (int grade = 0; grade < GRADE_CHANCES.length; grade++) {
            roll -= GRADE_CHANCES[grade];
            if (roll < 0) return grade;
        }
        throw new IllegalStateException("등장 확률의 합이 100이 아님");
    }

    /** 부르는 좀비보다 낮은 등급을 등장 확률의 비율대로 */
    public static int rollGradeBelow(int limit, Random random) {
        int grade = rollGrade(random);
        while (grade > 0 && grade >= limit) grade = rollGrade(random);
        return grade;
    }

    /** 버프를 준 지휘관과 소환수를 부른 좀비도 일부를 받는다. 번 좀비의 몫은 줄지 않는다. */
    public static void addExperience(Zombie zombie, ZombieData data, float amount) {
        if (amount <= 0 || !zombie.isAlive()) return;
        if (data.boostGiver(Boost.BANNER) != null
                && ((ServerLevel) zombie.level).getEntity(data.boostGiver(Boost.BANNER)) instanceof Zombie commander) {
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
        showEffect(zombie, promoted);
        cue(zombie, data, promoted ? ModSounds.PROMOTE : ModSounds.LEVELUP_A);
    }

    public static void drawAbility(Zombie zombie, ZombieData data, boolean atLevelUp) {
        Ability ability = AbilityDraw.draw(zombie, data, atLevelUp);
        if (ability == null) return;
        data.setAbility(ability, data.ownLevel(ability) + 1);
        ability.onGain(zombie, data, data.ownLevel(ability));
        if (data.ownLevel(ability) == 1 && zombie.isAddedToWorld()) {
            if (ability.tier == Tier.EVOLVED) {
                showEvolution(zombie);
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

    private static void showEffect(Zombie zombie, boolean promoted) {
        ServerLevel level = (ServerLevel) zombie.level;
        if (promoted) {
            for (int i = 0; i < 16; i++) {
                particles(level, ParticleTypes.END_ROD, zombie, i * 0.4, 3, 0.1);
            }
        } else {
            particles(level, ParticleTypes.HAPPY_VILLAGER, zombie, zombie.getBbHeight() * 0.6, 12, 0.4);
        }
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

    /** 상위 스킬을 처음 얻었을 때의 붉은 빛기둥 */
    private static void showEvolution(Zombie zombie) {
        ServerLevel level = (ServerLevel) zombie.level;
        for (int i = 0; i < 24; i++) particles(level, ParticleTypes.FLAME, zombie, i * 0.3, 4, 0.15);
    }

    private static void particles(ServerLevel level, ParticleOptions type, Zombie zombie, double height, int count, double spread) {
        level.sendParticles(type, zombie.getX(), zombie.getY() + height, zombie.getZ(), count, spread, spread, spread, 0);
    }
}
