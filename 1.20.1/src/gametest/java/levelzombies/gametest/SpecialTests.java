package levelzombies.gametest;

import levelzombies.LevelZombies;
import levelzombies.ability.Abilities;
import levelzombies.ability.Ability;
import levelzombies.ability.AbilityDraw;
import levelzombies.ability.HighAbilities;
import levelzombies.ability.SpecialAbilities;
import levelzombies.ability.Tier;
import levelzombies.data.Kind;
import levelzombies.data.ZombieData;
import levelzombies.growth.Growth;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.RandomSource;
import java.util.Set;

import static levelzombies.gametest.HighTests.dummy;
import static levelzombies.gametest.KindTests.born;
import static levelzombies.gametest.ZombieTests.FLOOR;
import static levelzombies.gametest.ZombieTests.MIDDLE;
import static levelzombies.gametest.ZombieTests.area;
import static levelzombies.gametest.ZombieTests.check;
import static levelzombies.gametest.ZombieTests.give;
import static levelzombies.gametest.ZombieTests.near;

/** 네크로맨서, 살인자, 힐러, 지휘관. 효과 범위가 옆 시험장까지 닿으므로 하나씩 따로 돌린다. */
@GameTestHolder(LevelZombies.ID)
@PrefixGameTestTemplate(false)
public class SpecialTests {
    private static final BlockPos CORNER = new BlockPos(1, 2, 1);
    private static final BlockPos FAR = new BlockPos(5, 2, 5);

    /** 앞 시험에서 남은 몹을 치운다. */
    private static void clean(GameTestHelper helper) {
        helper.getLevel().getEntitiesOfClass(LivingEntity.class, area(helper).inflate(80), entity -> !(entity instanceof Player))
                .forEach(LivingEntity::discard);
    }

    private static Zombie normal(GameTestHelper helper, BlockPos pos) {
        return born(helper, Kind.NORMAL, 0, pos);
    }

    private static List<Zombie> raisedBy(GameTestHelper helper, Zombie owner) {
        return helper.getLevel().getEntitiesOfClass(Zombie.class, area(helper).inflate(16), zombie -> {
            ZombieData data = ZombieData.get(zombie);
            return zombie.isAlive() && data.isRaised() && owner.getUUID().equals(data.owner());
        });
    }

    private static double lost(LivingEntity entity) {
        return entity.getMaxHealth() - entity.getHealth();
    }

    @GameTest(template = FLOOR)
    public static void specialKindsFollowTable(GameTestHelper helper) {
        RandomSource random = RandomSource.create(3);
        for (int grade = 3; grade <= 5; grade++) {
            Map<Kind, Integer> counts = new EnumMap<>(Kind.class);
            for (int i = 0; i < 50000; i++) counts.merge(Kind.roll(grade, random), 1, Integer::sum);
            check(Math.abs(counts.get(Kind.NORMAL) - 30000) < 700, "일반 60%: " + counts);
            int commander = counts.getOrDefault(Kind.COMMANDER, 0);
            int gambler = counts.getOrDefault(Kind.GAMBLER, 0);
            check(Math.abs(gambler - 20000 * (grade == 3 ? 14 : 13) / 116) < 300, grade + "등급 도박사 " + gambler);
            check(grade == 3 ? commander == 0 : Math.abs(commander - 20000 * 13 / 116) < 300, grade + "등급 지휘관 " + commander);
        }
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void crossDrawOnlyAtLevelUp(GameTestHelper helper) {
        Zombie healer = born(helper, Kind.HEALER, 5, CORNER);
        Zombie normal = born(helper, Kind.NORMAL, 5, CORNER);
        ZombieData data = ZombieData.get(healer);
        near(data.level(SpecialAbilities.HEAL) + data.level(SpecialAbilities.OVERHEAL)
                + data.level(SpecialAbilities.SHARING) + data.level(SpecialAbilities.LAST_PRAYER), 4, "타고난 능력");
        Set<Ability> notForHealer = Set.of(Abilities.ATTACK, Abilities.HUNTER, SpecialAbilities.OFFERING, SpecialAbilities.BLOOD_SCENT,
                HighAbilities.MAGNET_PULL, SpecialAbilities.PURIFY, SpecialAbilities.MASS_HEAL, SpecialAbilities.FAST_RAISE);
        int cross = 0;
        for (int i = 0; i < 4000; i++) {
            check(AbilityDraw.draw(healer, data, false).tier != Tier.CROSS, "시작 능력으로는 안 나옴");
            Ability ability = AbilityDraw.draw(healer, data, true);
            check(!notForHealer.contains(ability), "힐러가 뽑음: " + ability.id);
            if (ability.tier == Tier.CROSS && ability != SpecialAbilities.HEAL) cross++;
            Tier tier = AbilityDraw.draw(normal, ZombieData.get(normal), true).tier;
            check(tier != Tier.CROSS && tier != Tier.SPECIAL, "일반은 못 뽑음");
        }
        // 자기 기본 스킬(치유)을 빼면 후보마다 5.2%로 뽑히고, 셋 가운데 골라지는 것은 그보다 드물 수 있다.
        check(cross > 40 && cross < 500, "다른 특수 능력 " + cross);
        helper.succeed();
    }

    @GameTest(template = FLOOR, batch = "levelzombies_raise", timeoutTicks = 500)
    public static void necromancerRaisesAndMinionsFall(GameTestHelper helper) {
        clean(helper);
        Zombie zombie = born(helper, Kind.NECROMANCER, 3, MIDDLE);
        zombie.setNoAi(false);
        LivingEntity villager = dummy(helper, EntityType.VILLAGER, FAR);
        villager.setInvulnerable(true);
        zombie.setTarget(villager);
        // 1레벨 1마리 + 3등급 1마리
        helper.runAfterDelay(70, () -> {
            List<Zombie> raised = raisedBy(helper, zombie);
            near(raised.size(), 2, "소환 수");
            Zombie minion = raised.get(0);
            int before = ZombieData.get(minion).abilities().values().stream().mapToInt(Integer::intValue).sum();
            Growth.levelUp(zombie, ZombieData.get(zombie));
            int after = ZombieData.get(minion).abilities().values().stream().mapToInt(Integer::intValue).sum();
            near(after, before + 1, "함께 성장");
            // 무작위로 뽑힌 능력이 최대 체력 계산에 섞이지 않게 비운다.
            ZombieTests.clear(minion);
            Ability bone = SpecialAbilities.HARD_BONE;
            // 레벨업에서 단단한 뼈를 이미 뽑았을 수 있다.
            ZombieData.get(zombie).setAbility(bone, 0);
            bone.onGain(zombie, ZombieData.get(zombie), 0);
            double health = minion.getMaxHealth();
            ZombieData.get(zombie).setAbility(bone, 5);
            bone.onGain(zombie, ZombieData.get(zombie), 5);
            near(minion.getMaxHealth(), health * 1.5, "단단한 뼈");
            float experience = ZombieData.get(zombie).experience();
            Growth.addExperience(minion, ZombieData.get(minion), 1);
            near(ZombieData.get(zombie).experience(), experience + 0.3, "소환수 경험치의 30%");
            zombie.kill();
            helper.runAfterDelay(100, () -> check(!raisedBy(helper, zombie).isEmpty(), "바로 쓰러지지는 않음"));
            helper.runAfterDelay(245, () -> {
                near(raisedBy(helper, zombie).size(), 0, "10초 뒤 쓰러짐");
                helper.succeed();
            });
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_interrupt")
    public static void raisingIsInterrupted(GameTestHelper helper) {
        clean(helper);
        Zombie zombie = born(helper, Kind.NECROMANCER, 3, MIDDLE);
        zombie.setNoAi(false);
        LivingEntity villager = dummy(helper, EntityType.VILLAGER, FAR);
        villager.setInvulnerable(true);
        zombie.setTarget(villager);
        helper.runAfterDelay(25, () -> {
            check(ZombieData.get(zombie).casting == SpecialAbilities.RAISE_DEAD, "시전 중");
            zombie.hurt(zombie.damageSources().generic(), 1);
            check(ZombieData.get(zombie).casting == null, "맞으면 끊김");
        });
        helper.runAfterDelay(80, () -> {
            near(raisedBy(helper, zombie).size(), 0, "아무도 안 나옴");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_sacrifice")
    public static void minionTakesPartOfDamage(GameTestHelper helper) {
        clean(helper);
        Zombie zombie = born(helper, Kind.NECROMANCER, 3, CORNER);
        zombie.getAttribute(Attributes.ARMOR).setBaseValue(-30);
        zombie.setInvulnerable(false);
        give(zombie, SpecialAbilities.SACRIFICE, 5);
        give(zombie, SpecialAbilities.SOUL_HARVEST, 5);
        Zombie minion = normal(helper, MIDDLE);
        ZombieData.get(minion).makeMinion(zombie.getUUID(), 0);
        // 장비의 방어력을 피하려고 방어를 무시하는 피해를 쓴다.
        DamageSource source = helper.getLevel().damageSources().generic();
        zombie.hurt(source, 10);
        near(lost(zombie), 4, "본인");
        near(lost(minion), 6, "소환수");
        zombie.invulnerableTime = 0;
        minion.setHealth(2);
        zombie.setHealth(zombie.getMaxHealth());
        zombie.hurt(source, 10);
        near(lost(zombie), 8, "소환수의 남은 체력까지만");
        check(!minion.isAlive(), "소환수가 죽음");
        helper.runAfterDelay(2, () -> {
            near(lost(zombie), 8 - zombie.getMaxHealth() * 0.12, "영혼 수확");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_heal", timeoutTicks = 200)
    public static void healerHealsWeakest(GameTestHelper helper) {
        clean(helper);
        // 약한 좀비가 햇빛에 타지 않게
        helper.getLevel().setDayTime(18000);
        Zombie healer = born(helper, Kind.HEALER, 3, CORNER);
        healer.setNoAi(false);
        give(healer, SpecialAbilities.SHARING, 5);
        Zombie weak = normal(helper, FAR);
        Zombie better = normal(helper, new BlockPos(5, 2, 1));
        weak.setHealth(5);
        better.setHealth(15);
        weak.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 1000));
        give(healer, SpecialAbilities.PURIFY, 1);
        healer.setHealth(healer.getMaxHealth() - 5);
        float health = healer.getHealth();
        helper.succeedWhen(() -> {
            near(weak.getHealth(), 9, "가장 약한 좀비를 치유");
            near(better.getHealth(), 15, "다른 좀비는 그대로");
            check(!weak.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "정화");
            near(ZombieData.get(healer).experience(), 4, "치유한 만큼 경험치");
            near(healer.getHealth(), health + 2, "나눔");
        });
    }

    /** 가만히 있는 좀비에게 준 보호막은 경험치가 아니고, 근처에서 싸우면 경험치다. 보호막은 10초 뒤 사라진다. */
    @GameTest(template = FLOOR, batch = "levelzombies_overheal_fight", timeoutTicks = 900)
    public static void shieldGivesExperienceOnlyInFight(GameTestHelper helper) {
        clean(helper);
        helper.getLevel().setDayTime(18000);
        Zombie healer = born(helper, Kind.HEALER, 0, CORNER);
        healer.setNoAi(false);
        Zombie friend = normal(helper, FAR);
        ZombieData data = ZombieData.get(friend);
        int[] given = {0, 0};
        helper.onEachTick(() -> {
            if (data.barrier() > 0) given[0]++;
            else if (given[0] > 0) given[1]++;
        });
        helper.runAfterDelay(500, () -> {
            check(given[0] > 0, "보호막을 줌");
            check(given[1] > 0, "10초 뒤 사라짐");
            near(ZombieData.get(healer).experience(), 0, "안 싸우면 경험치 없음");
            helper.onEachTick(() -> friend.setLastHurtMob(healer));
            helper.succeedWhen(() -> check(ZombieData.get(healer).experience() > 0 || ZombieData.get(healer).level() > 1, "싸우면 경험치"));
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_overheal", timeoutTicks = 200)
    public static void overhealMakesShieldAndPrayerHeals(GameTestHelper helper) {
        clean(helper);
        Zombie healer = born(helper, Kind.HEALER, 3, CORNER);
        healer.setNoAi(false);
        Zombie other = normal(helper, MIDDLE);
        give(healer, SpecialAbilities.MASS_HEAL, 5);
        give(healer, SpecialAbilities.LAST_PRAYER, 5);
        helper.runAfterDelay(80, () -> {
            near(ZombieData.get(other).barrier(), 2, "최대 체력의 10%까지 보호막");
            other.setHealth(1);
            healer.kill();
            near(other.getHealth(), 1 + 20 * 0.35, "마지막 기도");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_offering", timeoutTicks = 200)
    public static void killerOffersVillager(GameTestHelper helper) {
        clean(helper);
        Zombie killer = born(helper, Kind.KILLER, 3, CORNER);
        near(ZombieData.get(killer).experienceToNext(), 9, "살육 본능");
        Zombie other = normal(helper, FAR);
        // 시험장에는 진짜 플레이어가 없어서 시전이 끝난 순간부터 확인한다.
        ZombieData data = ZombieData.get(killer);
        data.castPlaces = List.of(killer.position());
        data.casting = SpecialAbilities.OFFERING;
        helper.runAfterDelay(2, () -> {
            List<Villager> villagers = helper.getLevel().getEntitiesOfClass(Villager.class, area(helper).inflate(4));
            near(villagers.size(), 1, "제물 하나");
            Villager villager = villagers.get(0);
            near(villager.getMaxHealth(), 10, "제물 체력");
            check(villager.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "느려짐");
            check(killer.getTarget() == villager, "자기 제물을 노림");
            other.setTarget(villager);
            check(other.getTarget() == null, "다른 좀비는 못 노림");
            check(!villager.wantsToSpawnGolem(helper.getLevel().getGameTime()), "골렘을 안 부름");
            villager.setHealth(5);
        });
        helper.runAfterDelay(10, () -> {
            check(data.smellsBlood, "피 냄새");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_offering_flees", timeoutTicks = 200)
    public static void offeringRunsFromKiller(GameTestHelper helper) {
        clean(helper);
        Zombie killer = born(helper, Kind.KILLER, 3, CORNER);
        killer.setNoAi(true);
        ZombieData data = ZombieData.get(killer);
        data.castPlaces = List.of(killer.position().add(1.5, 0, 1.5));
        data.casting = SpecialAbilities.OFFERING;
        killer.setNoAi(false);
        helper.runAfterDelay(2, () -> {
            killer.setNoAi(true);
            offerings(helper).get(0).setInvulnerable(true);
        });
        helper.runAfterDelay(80, () -> {
            check(offerings(helper).get(0).distanceTo(killer) > 3.2, "제물이 달아남: " + offerings(helper).get(0).distanceTo(killer));
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_hook", timeoutTicks = 900)
    public static void hookDragsOffering(GameTestHelper helper) {
        clean(helper);
        Zombie killer = born(helper, Kind.KILLER, 3, CORNER);
        killer.setNoAi(false);
        killer.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        ZombieData data = ZombieData.get(killer);
        data.castPlaces = List.of(killer.position().add(4, 0, 4));
        data.casting = SpecialAbilities.OFFERING;
        // 빗나갈 수도 있으므로 한 번 끌려올 때까지 기다린다.
        helper.succeedWhen(() -> {
            List<Villager> villagers = offerings(helper);
            check(!villagers.isEmpty(), "제물");
            villagers.get(0).setInvulnerable(true);
            check(villagers.get(0).distanceTo(killer) < 2, "갈고리에 끌려옴: " + villagers.get(0).distanceTo(killer));
        });
    }

    private static List<Villager> offerings(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(Villager.class, area(helper).inflate(12));
    }

    @GameTest(template = FLOOR, batch = "levelzombies_banner", timeoutTicks = 500)
    public static void commanderStrengthensPack(GameTestHelper helper) {
        clean(helper);
        Zombie commander = born(helper, Kind.COMMANDER, 4, CORNER);
        commander.setNoAi(false);
        give(commander, SpecialAbilities.IRON_FORMATION, 5);
        give(commander, SpecialAbilities.AVENGE_ORDER, 5);
        Zombie one = normal(helper, MIDDLE);
        normal(helper, FAR);
        normal(helper, new BlockPos(5, 2, 1));
        double attack = one.getAttributeValue(Attributes.ATTACK_DAMAGE);
        helper.runAfterDelay(45, () -> {
            near(one.getMaxHealth(), 22, "최대 체력 +10%");
            near(one.getHealth(), 20, "현재 체력은 그대로");
            near(ZombieData.get(one).formation, 5, "철벽 대형");
            Growth.addExperience(one, ZombieData.get(one), 5);
            near(ZombieData.get(commander).experience(), 1, "번 경험치의 20%");
            near(ZombieData.get(one).experience(), 5, "좀비의 몫은 그대로");
            commander.kill();
            near(one.getAttributeValue(Attributes.ATTACK_DAMAGE), attack * 1.5, "복수 명령");
        });
        helper.runAfterDelay(320, () -> {
            near(one.getMaxHealth(), 20, "깃발이 끝남");
            near(one.getAttributeValue(Attributes.ATTACK_DAMAGE), attack, "분노가 끝남");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_escort")
    public static void escortReducesDamage(GameTestHelper helper) {
        clean(helper);
        Zombie commander = born(helper, Kind.COMMANDER, 4, CORNER);
        give(commander, SpecialAbilities.ESCORT, 5);
        for (int i = 0; i < 7; i++) normal(helper, MIDDLE);
        commander.hurt(helper.getLevel().damageSources().generic(), 10);
        near(lost(commander), 5, "다섯 마리까지 50%");
        helper.succeed();
    }
}
