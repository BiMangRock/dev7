package levelzombies.gametest;

import levelzombies.LevelZombies;
import levelzombies.ability.AbilityDraw;
import levelzombies.ability.CrowdControl;
import levelzombies.ability.HighAbilities;
import levelzombies.ability.MidAbilities;
import levelzombies.ability.MythicAbilities;
import levelzombies.ability.Tier;
import levelzombies.data.ZombieData;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static levelzombies.gametest.HighTests.dummy;
import static levelzombies.gametest.HighTests.zombies;
import static levelzombies.gametest.ZombieTests.FLOOR;
import static levelzombies.gametest.ZombieTests.check;
import static levelzombies.gametest.ZombieTests.clear;
import static levelzombies.gametest.ZombieTests.give;
import static levelzombies.gametest.ZombieTests.near;
import static levelzombies.gametest.ZombieTests.plain;

/** 신화 능력 */
@GameTestHolder(LevelZombies.ID)
@PrefixGameTestTemplate(false)
public class MythicTests {
    private static final BlockPos BESIDE = new BlockPos(1, 2, 1);

    /** 많이 때려도 레벨업해서 수치가 바뀌지 않는 좀비 */
    private static Zombie steady(GameTestHelper helper) {
        Zombie zombie = plain(helper, 0);
        ZombieData.get(zombie).makeMinion(null, 0);
        return zombie;
    }

    private static void hit(Zombie zombie, LivingEntity victim) {
        victim.invulnerableTime = 0;
        zombie.doHurtTarget(victim);
    }

    private static double lost(LivingEntity entity) {
        return entity.getMaxHealth() - entity.getHealth();
    }

    @GameTest(template = FLOOR)
    public static void zeusFifthHitStrikesAfterWarning(GameTestHelper helper) {
        Zombie zombie = steady(helper);
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, BESIDE);
        hit(zombie, golem);
        double normal = lost(golem);
        golem.setHealth(1000);
        give(zombie, MythicAbilities.ZEUS, 5);
        for (int i = 0; i < 5; i++) hit(zombie, golem);
        near(lost(golem), 5 * (normal + 3), "약한 번개 +3씩");
        double before = lost(golem);
        helper.runAfterDelay(15, () -> near(lost(golem), before, "표시가 뜬 동안은 안 떨어짐"));
        helper.runAfterDelay(26, () -> {
            near(lost(golem), before + 16, "강한 번개");
            near(zombie.getHealth(), zombie.getMaxHealth(), "좀비는 안 맞음");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void zeusStrikeCanBeDodged(GameTestHelper helper) {
        Zombie zombie = steady(helper);
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, BESIDE);
        give(zombie, MythicAbilities.ZEUS, 1);
        for (int i = 0; i < 5; i++) hit(zombie, golem);
        double before = lost(golem);
        helper.runAfterDelay(10, () -> golem.teleportTo(golem.getX() + 4, golem.getY(), golem.getZ() + 4));
        helper.runAfterDelay(26, () -> {
            near(lost(golem), before, "벗어나면 피함");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, timeoutTicks = 250)
    public static void medusaStunsWithImmunity(GameTestHelper helper) {
        Zombie zombie = steady(helper);
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, BESIDE);
        give(zombie, MythicAbilities.MEDUSA, 5);
        hit(zombie, golem);
        check(CrowdControl.isStunned(golem), "굳음");
        zombie.hurt(DamageSource.mobAttack(golem), 5);
        near(lost(zombie), 0, "굳은 동안은 공격 못 함");
        helper.runAfterDelay(32, () -> {
            check(!CrowdControl.isStunned(golem), "1.5초 뒤 풀림");
            hit(zombie, golem);
            check(!CrowdControl.isStunned(golem), "8초 동안 다시 안 걸림");
        });
        helper.runAfterDelay(165, () -> {
            hit(zombie, golem);
            check(CrowdControl.isStunned(golem), "8초 뒤에는 걸림");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void hadesRevivesOnce(GameTestHelper helper) {
        Zombie zombie = plain(helper, 0);
        ZombieData data = ZombieData.get(zombie);
        give(zombie, MythicAbilities.HADES, 4);
        give(zombie, HighAbilities.SPLITTING, 1);
        DamageSource punch = DamageSource.playerAttack(helper.makeMockPlayer());
        zombie.addEffect(new MobEffectInstance(MobEffects.POISON, 1000));
        zombie.hurt(punch, 10000);
        check(zombie.isAlive() && data.revived(), "죽지 않고 쓰러짐");
        helper.runAfterDelay(20, () -> {
            zombie.hurt(punch, 10000);
            check(zombie.isAlive(), "쓰러진 동안은 피해 없음");
            near(zombies(helper).size(), 1, "아직 분열하지 않음");
        });
        helper.runAfterDelay(45, () -> {
            near(data.fallenUntil(), 0, "일어남");
            near(zombie.getHealth(), zombie.getMaxHealth() * 0.5, "부활 체력");
            check(!zombie.hasEffect(MobEffects.POISON), "나쁜 효과가 사라짐");
            check(!MythicAbilities.HADES.canDraw(zombie, data), "다시 안 뽑힘");
            zombie.invulnerableTime = 0;
            zombie.hurt(punch, 10000);
            check(!zombie.isAlive(), "두 번째는 죽음");
        });
        helper.runAfterDelay(50, () -> {
            near(zombies(helper).size(), 2, "진짜로 죽으면 분열");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void poseidonThirdHit(GameTestHelper helper) {
        Zombie zombie = steady(helper);
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, BESIDE);
        LivingEntity villager = dummy(helper, EntityType.VILLAGER, new BlockPos(1, 2, 3));
        give(zombie, MythicAbilities.POSEIDON, 5);
        hit(zombie, golem);
        hit(zombie, golem);
        helper.runAfterDelay(3, () -> {
            near(lost(villager), 0, "두 번째까지는 없음");
            hit(zombie, golem);
        });
        helper.runAfterDelay(6, () -> {
            near(lost(villager), 6, "파도 피해");
            near(lost(zombie), 0, "같은 편은 안 맞음");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void midasWearsArmor(GameTestHelper helper) {
        Zombie zombie = steady(helper);
        LivingEntity wearer = dummy(helper, EntityType.VILLAGER, BESIDE);
        wearer.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        give(zombie, MythicAbilities.MIDAS, 5);
        ItemStack chest = wearer.getItemBySlot(EquipmentSlot.CHEST);
        hit(zombie, wearer);
        near(chest.getDamageValue(), Math.round(chest.getMaxDamage() * 0.06), "최대 내구도의 6%");
        for (int i = 0; i < 16; i++) hit(zombie, wearer);
        check(wearer.getItemBySlot(EquipmentSlot.CHEST).isEmpty(), "17번이면 부서짐");
        helper.succeed();
    }

    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void chronosSlowsButNotTooMuch(GameTestHelper helper) {
        Zombie zombie = plain(helper, 0);
        LivingEntity villager = dummy(helper, EntityType.VILLAGER, BESIDE);
        double speed = villager.getAttributeValue(Attributes.MOVEMENT_SPEED);
        give(zombie, MythicAbilities.CHRONOS, 5);
        zombie.setTarget(villager);
        helper.runAfterDelay(25, () -> {
            near(villager.getEffect(MobEffects.MOVEMENT_SLOWDOWN).getAmplifier(), 2, "느려짐 3단계");
            near(villager.getEffect(MobEffects.WEAKNESS).getAmplifier(), 0, "나약함");
            near(villager.getEffect(MobEffects.DIG_SLOWDOWN).getAmplifier(), 2, "채굴 피로");
            villager.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 5));
        });
        helper.runAfterDelay(30, () -> near(villager.getAttributeValue(Attributes.MOVEMENT_SPEED), speed * 0.4, "감속 합계는 60%까지"));
        helper.runAfterDelay(150, () -> {
            check(!villager.hasEffect(MobEffects.WEAKNESS), "5초 뒤 쉼");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "nyx")
    public static void nyxNightAbilities(GameTestHelper helper) {
        Zombie zombie = plain(helper, 3);
        ZombieData data = ZombieData.get(zombie);
        give(zombie, MythicAbilities.NYX, 3);
        give(zombie, HighAbilities.FLYING, 1);
        for (int i = 0; i < 12; i++) data.addLevel();
        helper.getLevel().setDayTime(18000);
        helper.runAfterDelay(25, () -> {
            near(data.night().size(), 5, "3 + 1개와 비행");
            near(data.level(HighAbilities.FLYING), 3, "비행은 닉스 레벨");
            near(data.ownLevel(HighAbilities.FLYING), 1, "원래 레벨은 그대로");
            check(data.night().keySet().stream().allMatch(ability -> ability.tier != Tier.MYTHIC && ability != HighAbilities.TWIN), "신화와 쌍둥이는 안 나옴");
            check(data.dark, "어두우면 강해짐");
            CompoundTag saved = data.save();
            ZombieData loaded = new ZombieData();
            loaded.load(saved);
            check(loaded.save().equals(saved) && loaded.abilities().equals(data.abilities()), "저장해도 밤 능력이 구분됨");
            helper.getLevel().setDayTime(6000);
        });
        helper.runAfterDelay(60, () -> {
            check(data.night().isEmpty(), "낮에는 사라짐");
            near(data.abilities().size(), 2, "원래 능력만 남음");
            check(zombie.isAlive(), "그 때문에 죽지 않음");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void aphroditeWeakensWhenNothingToCharm(GameTestHelper helper) {
        Zombie zombie = plain(helper, 0);
        zombie.getAttribute(Attributes.ARMOR).setBaseValue(0);
        give(zombie, MythicAbilities.APHRODITE, 5);
        Player player = helper.makeMockPlayer();
        player.setPos(helper.absolutePos(BESIDE).getX(), helper.absolutePos(BESIDE).getY(), helper.absolutePos(BESIDE).getZ());
        MythicAbilities.APHRODITE.onHit(zombie, ZombieData.get(zombie), player, 1, 5);
        zombie.hurt(DamageSource.playerAttack(player), 10);
        near(lost(zombie), 5, "주는 피해 -50%");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void titanDoublesHealth(GameTestHelper helper) {
        Zombie zombie = plain(helper, 0);
        ZombieData data = ZombieData.get(zombie);
        double before = zombie.getMaxHealth();
        zombie.setHealth(7);
        give(zombie, MythicAbilities.TITAN, 1);
        near(zombie.getMaxHealth(), before * 2, "2배");
        near(zombie.getHealth(), 7, "현재 체력은 그대로");
        give(zombie, MythicAbilities.TITAN, 9);
        near(zombie.getMaxHealth(), before * 8, "3번이면 8배");
        check(!MythicAbilities.TITAN.canDraw(zombie, data), "3번까지만");
        give(zombie, MidAbilities.GIANT, 5);
        near(data.bodyScale(), 1.95, "거대한과 곱한 몸집");
        clear(zombie);
        near(data.bodyScale(), 1, "원래 몸집");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void mythicNeedsGradeThree(GameTestHelper helper) {
        Zombie low = plain(helper, 2);
        for (int i = 0; i < 300; i++) {
            check(AbilityDraw.draw(low, ZombieData.get(low), true).tier != Tier.MYTHIC, "2등급은 신화를 못 뽑음");
        }
        Zombie high = plain(helper, 5);
        int mythic = 0;
        for (int i = 0; i < 2000; i++) {
            if (AbilityDraw.draw(high, ZombieData.get(high), true).tier == Tier.MYTHIC) mythic++;
        }
        check(mythic > 180 && mythic < 340, "5등급 13%: 2000번 중 " + mythic);
        helper.succeed();
    }
}
