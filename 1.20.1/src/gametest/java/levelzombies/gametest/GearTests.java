package levelzombies.gametest;

import levelzombies.LevelZombies;
import levelzombies.ability.Abilities;
import levelzombies.ability.GearPowers;
import levelzombies.data.ZombieData;
import levelzombies.enchant.GearEnchantment;
import levelzombies.enchant.GearEnchantments;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Map;

import static levelzombies.gametest.HighTests.dummy;
import static levelzombies.gametest.HighTests.zombies;
import static levelzombies.gametest.ZombieTests.FLOOR;
import static levelzombies.gametest.ZombieTests.area;
import static levelzombies.gametest.ZombieTests.check;
import static levelzombies.gametest.ZombieTests.give;
import static levelzombies.gametest.ZombieTests.near;
import static levelzombies.gametest.ZombieTests.plain;
import static levelzombies.gametest.ZombieTests.spawn;

/** 모드 마법부여 */
@GameTestHolder(LevelZombies.ID)
@PrefixGameTestTemplate(false)
public class GearTests {
    private static final BlockPos BESIDE = new BlockPos(1, 2, 1);

    /** 레벨업하지 않고, 이 마법부여 하나만 가진 좀비 */
    private static Zombie wearing(GameTestHelper helper, Enchantment enchantment, int lv) {
        Zombie zombie = plain(helper, 0);
        zombie.getAttribute(Attributes.ARMOR).setBaseValue(0);
        ItemStack stack = new ItemStack(Items.STICK);
        EnchantmentHelper.setEnchantments(Map.of(enchantment, lv), stack);
        zombie.setItemSlot(EquipmentSlot.OFFHAND, stack);
        ZombieData data = ZombieData.get(zombie);
        data.makeMinion(null, 0);
        GearEnchantments.update(zombie, data);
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
    public static void gradeFiveAlwaysHasOne(GameTestHelper helper) {
        int[] levels = new int[6];
        int gears = 0;
        for (int i = 0; i < 200; i++) {
            Zombie zombie = spawn(helper, 5);
            int own = 0;
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                for (var entry : EnchantmentHelper.getEnchantments(zombie.getItemBySlot(slot)).entrySet()) {
                    if (!(entry.getKey() instanceof GearEnchantment)) continue;
                    own++;
                    levels[entry.getValue()]++;
                }
            }
            check(own >= 1 && own <= 5, "모드 마법부여 수 " + own);
            gears += own;
            zombie.discard();
        }
        // 하나는 반드시, 나머지 넷은 절반씩: 평균 3개
        check(gears > 520 && gears < 680, "200마리의 합계 " + gears);
        check(levels[1] > levels[2] && levels[2] > levels[3] && levels[3] > levels[4], "높은 단계일수록 드묾");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void onlyHighestOfSameKind(GameTestHelper helper) {
        Zombie zombie = wearing(helper, GearEnchantments.TAUNT, 1);
        ItemStack boots = new ItemStack(Items.IRON_BOOTS);
        EnchantmentHelper.setEnchantments(Map.of(GearEnchantments.TAUNT, 4), boots);
        zombie.setItemSlot(EquipmentSlot.FEET, boots);
        helper.runAfterDelay(2, () -> {
            ZombieData data = ZombieData.get(zombie);
            near(data.level(GearPowers.TAUNT), 4, "가장 높은 하나");
            check(data.abilities().isEmpty(), "능력 목록에는 안 섞임");
            zombie.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        });
        helper.runAfterDelay(4, () -> {
            near(ZombieData.get(zombie).level(GearPowers.TAUNT), 1, "장비를 벗으면 다시 계산");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void coweringWeakensAndHeals(GameTestHelper helper) {
        Zombie zombie = wearing(helper, GearEnchantments.COWERING, 5);
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, BESIDE);
        hit(zombie, golem);
        check(golem.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "감속");
        zombie.hurt(golem.damageSources().mobAttack(golem), 10);
        near(lost(zombie), 6, "주는 피해 -40%");
        helper.runAfterDelay(2, () -> {
            near(lost(zombie), 0, "그만큼 회복");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void overchargeOrbBounces(GameTestHelper helper) {
        Zombie zombie = wearing(helper, GearEnchantments.OVERCHARGE, 5);
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, new BlockPos(5, 2, 5));
        LivingEntity villager = dummy(helper, EntityType.VILLAGER, BESIDE);
        hit(zombie, golem);
        double first = lost(golem);
        helper.runAfterDelay(30, () -> {
            near(lost(golem), first + 7, "마법구 피해");
            near(lost(villager), 7, "튕긴 피해");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void hungryBladeGrows(GameTestHelper helper) {
        Zombie zombie = wearing(helper, GearEnchantments.HUNGRY_BLADE, 1);
        double attack = zombie.getAttributeValue(Attributes.ATTACK_DAMAGE);
        for (int i = 1; i <= 6; i++) {
            LivingEntity cow = helper.spawn(EntityType.COW, BESIDE);
            cow.setHealth(0.1F);
            hit(zombie, cow);
            near(zombie.getAttributeValue(Attributes.ATTACK_DAMAGE), attack + Math.min(2, i * 0.5), i + "번 처치");
        }
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void totemHealsUntilBroken(GameTestHelper helper) {
        Zombie zombie = wearing(helper, GearEnchantments.EMERGENCY_TOTEM, 3);
        zombie.setHealth(5);
        helper.runAfterDelay(65, () -> {
            var totems = helper.getLevel().getEntitiesOfClass(ArmorStand.class, area(helper));
            near(totems.size(), 1, "토템 수");
            check(zombie.getHealth() > 6, "회복 " + zombie.getHealth());
            helper.makeMockPlayer().attack(totems.get(0));
            check(totems.get(0).isRemoved(), "한 대에 부서짐");
            float now = zombie.getHealth();
            helper.runAfterDelay(25, () -> {
                near(zombie.getHealth(), now, "부서지면 회복이 멈춤");
                check(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area(helper)).isEmpty(), "아이템은 안 떨어짐");
                helper.succeed();
            });
        });
    }

    @GameTest(template = FLOOR)
    public static void armorAnswersAttackers(GameTestHelper helper) {
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, BESIDE);
        Zombie hive = wearing(helper, GearEnchantments.HIVE_ARMOR, 4);
        hive.hurt(golem.damageSources().mobAttack(golem), 1);
        near(helper.getLevel().getEntitiesOfClass(Bee.class, area(helper)).size(), 3, "벌 3마리");
        helper.getLevel().getEntitiesOfClass(Bee.class, area(helper)).forEach(Bee::discard);
        LivingEntity villager = dummy(helper, EntityType.VILLAGER, new BlockPos(5, 2, 1));
        Zombie alchemist = wearing(helper, GearEnchantments.ALCHEMY, 5);
        alchemist.hurt(villager.damageSources().mobAttack(villager), 1);
        helper.runAfterDelay(30, () -> {
            check(!villager.getActiveEffects().isEmpty(), "물약 효과");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_taunt")
    public static void tauntReducesAndSpreads(GameTestHelper helper) {
        Zombie zombie = wearing(helper, GearEnchantments.TAUNT, 5);
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, BESIDE);
        LivingEntity villager = dummy(helper, EntityType.VILLAGER, new BlockPos(5, 2, 1));
        zombie.hurt(golem.damageSources().mobAttack(golem), 10);
        near(lost(zombie), 5, "피해 -50%");
        near(lost(villager), 0.75, "받은 피해의 30%를 둘에게 나눔");
        near(lost(golem), 1.75, "나눈 피해 + 줄어든 피해의 20% 반사");
        Zombie other = plain(helper, 0);
        IronGolem angry = helper.spawn(EntityType.IRON_GOLEM, new BlockPos(5, 2, 5));
        angry.setNoAi(true);
        angry.setTarget(other);
        helper.runAfterDelay(25, () -> {
            check(angry.getTarget() == zombie, "골렘이 도발한 좀비를 노림");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void helmetGivesHaste(GameTestHelper helper) {
        wearing(helper, GearEnchantments.COMMANDERS_HELMET, 4);
        wearing(helper, GearEnchantments.COMMANDERS_HELMET, 1);
        Zombie other = plain(helper, 0);
        helper.runAfterDelay(45, () -> {
            near(ZombieData.get(other).haste, 0.3, "가장 높은 공격 속도");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void decoyLooksSameButVanishes(GameTestHelper helper) {
        Zombie zombie = wearing(helper, GearEnchantments.DECOY, 3);
        give(zombie, Abilities.ATTACK, 2);
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, ZombieTests.MIDDLE);
        zombie.hurt(golem.damageSources().mobAttack(golem), 3);
        helper.runAfterDelay(3, () -> {
            near(zombies(helper).size(), 2, "분신 하나");
            Zombie decoy = zombies(helper).stream().filter(other -> other != zombie).findFirst().orElseThrow();
            ZombieData data = ZombieData.get(decoy);
            near(decoy.getHealth(), zombie.getHealth(), "보이는 체력");
            check(data.abilities().equals(ZombieData.get(zombie).abilities()), "보이는 능력");
            near(data.level(Abilities.ATTACK), 0, "능력은 작동하지 않음");
            hit(decoy, golem);
            near(lost(golem), 0, "3단계 분신은 피해를 못 줌");
            decoy.hurt(golem.damageSources().mobAttack(golem), 1);
            helper.runAfterDelay(3, () -> {
                check(decoy.isRemoved(), "맞으면 사라짐");
                near(lost(golem), 6, "사라질 때 터짐");
                helper.succeed();
            });
        });
    }
}
