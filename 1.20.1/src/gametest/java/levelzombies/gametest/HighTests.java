package levelzombies.gametest;

import levelzombies.Harm;
import levelzombies.LevelZombies;
import levelzombies.ability.Abilities;
import levelzombies.ability.Ability;
import levelzombies.ability.HighAbilities;
import levelzombies.ability.MidAbilities;
import levelzombies.data.ZombieData;
import levelzombies.growth.Gear;
import levelzombies.growth.Growth;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static levelzombies.gametest.ZombieTests.FLOOR;
import static levelzombies.gametest.ZombieTests.MIDDLE;
import static levelzombies.gametest.ZombieTests.area;
import static levelzombies.gametest.ZombieTests.check;
import static levelzombies.gametest.ZombieTests.clear;
import static levelzombies.gametest.ZombieTests.give;
import static levelzombies.gametest.ZombieTests.near;
import static levelzombies.gametest.ZombieTests.plain;

/** 상급 능력 */
@GameTestHolder(LevelZombies.ID)
@PrefixGameTestTemplate(false)
public class HighTests {
    static List<Zombie> zombies(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(Zombie.class, area(helper), Zombie::isAlive);
    }

    /** 움직이지도 죽지도 않는 표적 */
    static LivingEntity dummy(GameTestHelper helper, EntityType<? extends Mob> type, BlockPos pos) {
        Mob mob = helper.spawn(type, pos);
        mob.setNoAi(true);
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        mob.setHealth(1000);
        return mob;
    }

    private static Zombie walker(GameTestHelper helper, BlockPos pos) {
        Zombie zombie = plain(helper, 0);
        BlockPos start = helper.absolutePos(pos);
        zombie.moveTo(start.getX() + 0.5, start.getY(), start.getZ() + 0.5);
        zombie.setNoAi(false);
        zombie.setBaby(false);
        return zombie;
    }

    private static void wall(GameTestHelper helper, Block block, int top) {
        for (int z = 0; z < 7; z++) for (int y = 2; y <= top; y++) helper.setBlock(new BlockPos(3, y, z), block);
    }

    /** 벽 앞에 가둔다. 벽의 끝을 돌아가면 파지 않고도 지나갈 수 있다. */
    private static void pen(GameTestHelper helper) {
        for (int y = 2; y <= 4; y++) {
            for (int x = 0; x < 3; x++) for (int z : new int[]{1, 5}) helper.setBlock(new BlockPos(x, y, z), Blocks.BEDROCK);
            for (int z = 1; z <= 5; z++) helper.setBlock(new BlockPos(0, y, z), Blocks.BEDROCK);
        }
    }

    static void gain(Zombie zombie, Ability ability, int lv) {
        give(zombie, ability, lv);
        ability.onGain(zombie, ZombieData.get(zombie), lv);
    }

    @GameTest(template = FLOOR)
    public static void splitsIntoBabies(GameTestHelper helper) {
        Zombie zombie = plain(helper, 0);
        give(zombie, HighAbilities.SPLITTING, 2);
        give(zombie, Abilities.MAX_HEALTH, 20);
        double wanted = Math.min(20, zombie.getMaxHealth() * 0.1);
        zombie.hurt(zombie.damageSources().fellOutOfWorld(), 10000);
        helper.runAfterDelay(3, () -> {
            List<Zombie> babies = zombies(helper);
            near(babies.size(), 3, "아기 수");
            for (Zombie baby : babies) {
                ZombieData data = ZombieData.ready(baby);
                check(baby.isBaby() && data.grade() == 0 && data.abilities().isEmpty(), "능력 없는 0등급 아기");
                near(baby.getMaxHealth(), wanted, "아기 체력");
                Growth.addExperience(baby, data, 1000);
                near(data.level(), 1, "아기는 레벨업 안 함");
                baby.hurt(Harm.player(helper.makeMockPlayer()), 10000);
            }
        });
        helper.runAfterDelay(28, () -> {
            check(zombies(helper).isEmpty(), "다시 분열하지 않음");
            check(helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, area(helper)).stream()
                    .mapToInt(ExperienceOrb::getValue).sum() <= 7, "아기는 경험치를 안 줌");
            helper.succeed();
        });
    }

    /** 죽자마자 몸이 치워져도(석상이 되거나 명령어로 지워짐) 월드가 닫히지 않고 갈라진다. */
    @GameTest(template = FLOOR, batch = "levelzombies_split_gone")
    public static void splitsEvenIfBodyIsGone(GameTestHelper helper) {
        Zombie zombie = plain(helper, 0);
        give(zombie, HighAbilities.SPLITTING, 2);
        zombie.kill();
        zombie.discard();
        helper.runAfterDelay(3, () -> {
            near(zombies(helper).size(), 3, "바로 갈라짐");
            zombies(helper).forEach(Zombie::discard);
            Zombie bomb = plain(helper, 0);
            give(bomb, HighAbilities.SPLITTING, 1);
            give(bomb, MidAbilities.EXPLOSIVE, 1);
            bomb.kill();
            helper.runAfterDelay(3, bomb::discard);
        });
        helper.runAfterDelay(25, () -> {
            near(zombies(helper).size(), 2, "터진 뒤 갈라짐");
            zombies(helper).forEach(Zombie::discard);
            helper.succeed();
        });
    }

    /** 뽑자마자 지운 쌍둥이는 나타나지 않는다. */
    @GameTest(template = FLOOR)
    public static void removedTwinNeverAppears(GameTestHelper helper) {
        Zombie zombie = plain(helper, 4);
        gain(zombie, HighAbilities.TWIN, 1);
        ZombieTests.clear(zombie);
        helper.runAfterDelay(3, () -> {
            check(ZombieData.get(zombie).twin() == null, "짝이 없음");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void twinAppearsOnceAndRages(GameTestHelper helper) {
        Zombie zombie = plain(helper, 4);
        ZombieData data = ZombieData.get(zombie);
        zombie.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.DIAMOND));
        zombie.setGuaranteedDrop(EquipmentSlot.OFFHAND);
        while (data.level() < 10) data.addLevel();
        levelzombies.bounty.BountyEvents.onSecond(zombie, data);
        give(zombie, Abilities.SWIFT, 2);
        gain(zombie, HighAbilities.TWIN, 5);
        gain(zombie, HighAbilities.TWIN, 5);
        helper.runAfterDelay(3, () -> {
            List<Zombie> all = zombies(helper);
            near(all.size(), 2, "짝은 한 마리만");
            Zombie twin = all.get(0) == zombie ? all.get(1) : all.get(0);
            ZombieData twinData = ZombieData.ready(twin);
            near(twinData.grade(), 4, "짝의 등급");
            near(twinData.level(Abilities.SWIFT), 2, "짝의 능력");
            near(twin.getMaxHealth(), zombie.getMaxHealth(), "짝의 최대 체력");
            check(twin.getItemBySlot(EquipmentSlot.CHEST).is(Items.NETHERITE_CHESTPLATE), "짝의 장비");
            check(!HighAbilities.TWIN.canDraw(twin, twinData), "짝은 쌍둥이를 못 뽑음");
            check(data.bounty.amount() > 0 && twinData.bounty.amount() == 0, "짝에는 현상금이 안 붙음");
            zombie.setHealth(5);
            double attack = zombie.getAttributeValue(Attributes.ATTACK_DAMAGE);
            twin.hurt(Harm.player(helper.makeMockPlayer()), 10000);
            near(zombie.getHealth(), zombie.getMaxHealth(), "분노하면 모두 회복");
            near(zombie.getAttributeValue(Attributes.ATTACK_DAMAGE), attack + 9, "힘 3단계");
        });
        helper.runAfterDelay(26, () -> {
            check(helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, area(helper)).isEmpty(), "짝은 경험치를 안 줌");
            check(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area(helper)).isEmpty(), "짝은 아이템을 안 줌");
            near(zombies(helper).size(), 1, "새 짝은 안 나옴");
            helper.succeed();
        });
    }

    private static long summonedBy(GameTestHelper helper, Zombie owner) {
        return helper.getLevel().getEntitiesOfClass(Zombie.class, area(helper).inflate(20)).stream()
                .filter(other -> owner.getUUID().equals(ZombieData.get(other).owner())).count();
    }

    @GameTest(template = FLOOR, batch = "levelzombies_summon", timeoutTicks = 700)
    public static void summonsUpToLimit(GameTestHelper helper) {
        Zombie zombie = plain(helper, 0);
        give(zombie, HighAbilities.SUMMONER, 2);
        LivingEntity golem = dummy(helper, EntityType.VILLAGER, new BlockPos(1, 2, 1));
        helper.onEachTick(() -> zombie.setTarget(golem));
        helper.runAfterDelay(100, () -> near(summonedBy(helper, zombie), 1, "10초에 한 마리"));
        helper.runAfterDelay(650, () -> {
            near(summonedBy(helper, zombie), 2, "최대 2마리");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void commanderBuffsOnlyOthersInRange(GameTestHelper helper) {
        Zombie other = plain(helper, 0);
        Zombie strong = plain(helper, 0);
        Zombie weak = plain(helper, 0);
        double attack = other.getAttributeValue(Attributes.ATTACK_DAMAGE);
        double strongAttack = strong.getAttributeValue(Attributes.ATTACK_DAMAGE);
        give(strong, HighAbilities.COMMANDER, 4);
        give(weak, HighAbilities.COMMANDER, 1);
        helper.runAfterDelay(45, () -> {
            near(other.getAttributeValue(Attributes.ATTACK_DAMAGE), attack + 4, "가장 높은 지휘관만");
            near(strong.getAttributeValue(Attributes.ATTACK_DAMAGE), strongAttack + 1, "자신의 것은 안 받음");
            clear(strong);
            clear(weak);
        });
        helper.runAfterDelay(90, () -> {
            near(other.getAttributeValue(Attributes.ATTACK_DAMAGE), attack, "사라지면 풀림");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void golemsNoticeLate(GameTestHelper helper) {
        Zombie zombie = plain(helper, 0);
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, new BlockPos(1, 2, 1));
        double range = golem.getAttributeValue(Attributes.FOLLOW_RANGE);
        near(zombie.getVisibilityPercent(golem), 1, "보통 좀비");
        give(zombie, HighAbilities.STEALTH, 5);
        near(zombie.getVisibilityPercent(golem), 0.2, "은신 5");
        give(zombie, HighAbilities.STEALTH, 1);
        give(zombie, HighAbilities.INVISIBLE, 5);
        near(zombie.getVisibilityPercent(golem), 4 / range, "투명한 5는 4블록");
        zombie.hurt(golem.damageSources().mobAttack(golem), 1);
        check(ZombieData.get(zombie).revealed, "맞으면 드러남");
        near(zombie.getVisibilityPercent(golem), 0.8, "드러나면 은신만");
        check(!HighAbilities.COMMANDER.canDraw(zombie, ZombieData.get(zombie)), "은신과 지휘관");
        check(!HighAbilities.BLINK.canDraw(zombie, ZombieData.get(zombie)), "셋 중 둘까지만");
        check(HighAbilities.STEALTH.canDraw(zombie, ZombieData.get(zombie)), "이미 있는 것은 레벨업됨");
        helper.runAfterDelay(45, () -> {
            check(!ZombieData.get(zombie).revealed, "2초 뒤 다시 숨음");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void blinksToFloor(GameTestHelper helper) {
        Zombie zombie = plain(helper, 0);
        give(zombie, HighAbilities.BLINK, 5);
        double x = zombie.getX(), z = zombie.getZ();
        helper.onEachTick(() -> {
            if (zombie.tickCount % 11 != 0 || zombie.getX() != x) return;
            zombie.setHealth(zombie.getMaxHealth());
            zombie.hurt(zombie.damageSources().fellOutOfWorld(), 1);
        });
        helper.succeedWhen(() -> {
            double moved = Math.hypot(zombie.getX() - x, zombie.getZ() - z);
            check(moved > 1.9 && moved <= 8, "옮긴 거리 " + moved);
            check(!helper.getLevel().getBlockState(zombie.blockPosition().below()).isAir(), "땅 위로 가야 함");
        });
    }

    @GameTest(template = FLOOR, timeoutTicks = 300)
    public static void fliesOverWall(GameTestHelper helper) {
        wall(helper, Blocks.STONE, 4);
        Zombie zombie = walker(helper, new BlockPos(1, 2, 3));
        give(zombie, HighAbilities.FLYING, 5);
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, new BlockPos(5, 2, 3));
        double wall = helper.absolutePos(new BlockPos(3, 2, 3)).getX();
        helper.onEachTick(() -> zombie.setTarget(golem));
        helper.succeedWhen(() -> {
            check(zombie.getX() > wall + 1 && zombie.onGround(), "벽을 넘어 내려와야 함");
            near(zombie.getHealth(), zombie.getMaxHealth(), "낙하 피해 없음");
        });
    }

    @GameTest(template = FLOOR, timeoutTicks = 400)
    public static void digsThroughWood(GameTestHelper helper) {
        wall(helper, Blocks.OAK_PLANKS, 4);
        pen(helper);
        Zombie zombie = walker(helper, new BlockPos(1, 2, 3));
        give(zombie, HighAbilities.DIGGER, 1);
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, new BlockPos(5, 2, 3));
        double wall = helper.absolutePos(new BlockPos(3, 2, 3)).getX();
        helper.onEachTick(() -> zombie.setTarget(golem));
        helper.succeedWhen(() -> check(zombie.getX() > wall + 0.5, "나무 벽을 뚫어야 함"));
    }

    @GameTest(template = FLOOR, timeoutTicks = 300)
    public static void lowDiggerCannotBreakStone(GameTestHelper helper) {
        wall(helper, Blocks.STONE, 4);
        pen(helper);
        Zombie zombie = walker(helper, new BlockPos(1, 2, 3));
        give(zombie, HighAbilities.DIGGER, 3);
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, new BlockPos(5, 2, 3));
        helper.onEachTick(() -> zombie.setTarget(golem));
        helper.runAfterDelay(200, () -> {
            for (int z = 0; z < 7; z++) helper.assertBlockPresent(Blocks.STONE, new BlockPos(3, 3, z));
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void proofs(GameTestHelper helper) {
        Zombie zombie = plain(helper, 0);
        zombie.getAttribute(Attributes.ARMOR).setBaseValue(0);
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, new BlockPos(1, 2, 1));
        give(zombie, HighAbilities.ARROW_PROOF, 5);
        check(!HighAbilities.MAGIC_PROOF.canDraw(zombie, ZombieData.get(zombie)), "함께 붙지 않음");
        zombie.hurt(golem.damageSources().thrown(golem, golem), 8);
        near(zombie.getMaxHealth() - zombie.getHealth(), 2, "화살 피해 -75%");
        clear(zombie);
        give(zombie, HighAbilities.MAGIC_PROOF, 2);
        zombie.setHealth(zombie.getMaxHealth());
        zombie.invulnerableTime = 0;
        zombie.hurt(zombie.damageSources().magic(), 10);
        near(zombie.getMaxHealth() - zombie.getHealth(), 7, "마법 피해 -30%");
        zombie.setHealth(zombie.getMaxHealth());
        zombie.invulnerableTime = 0;
        zombie.hurt(golem.damageSources().mobAttack(golem), 10);
        near(zombie.getMaxHealth() - zombie.getHealth(), 10, "때리는 피해는 그대로");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void pullsAfterWarning(GameTestHelper helper) {
        Zombie zombie = plain(helper, 0);
        give(zombie, HighAbilities.MAGNET_PULL, 5);
        LivingEntity villager = helper.spawn(EntityType.VILLAGER, new BlockPos(0, 2, 3));
        villager.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        double start = villager.distanceTo(zombie);
        helper.onEachTick(() -> zombie.setTarget(villager));
        helper.runAfterDelay(12, () -> check(villager.distanceTo(zombie) > start - 0.5, "0.7초 동안은 안 끌림"));
        helper.runAfterDelay(65, () -> {
            double end = villager.distanceTo(zombie);
            check(end < 1.8 && end > 1, "바로 앞까지 끌려옴: " + start + " -> " + end);
            near(villager.getHealth(), villager.getMaxHealth(), "피해는 없음");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void stackingEnchants(GameTestHelper helper) {
        Zombie zombie = plain(helper, 5);
        ZombieData data = ZombieData.get(zombie);
        check(HighAbilities.STACKING.canDraw(zombie, data), "5등급은 뽑음");
        check(!HighAbilities.STACKING.canDraw(zombie, ZombieData.get(plain(helper, 4))), "4등급은 못 뽑음");
        int before = total(zombie);
        Growth.levelUp(zombie, data);
        if (data.level(HighAbilities.STACKING) == 0) near(total(zombie), before, "중첩이 없으면 그대로");
        give(zombie, HighAbilities.STACKING, 1);
        before = total(zombie);
        for (int i = 0; i < 10; i++) Growth.levelUp(zombie, data);
        near(total(zombie), before + 10, "레벨업마다 하나씩");
        for (int i = 0; i < 200; i++) Gear.addEnchantment(zombie);
        ItemStack helmet = zombie.getItemBySlot(EquipmentSlot.HEAD);
        for (var kind : List.of(Enchantments.ALL_DAMAGE_PROTECTION, Enchantments.PROJECTILE_PROTECTION, Enchantments.BLAST_PROTECTION)) {
            near(EnchantmentHelper.getItemEnchantmentLevel(kind, helmet), 5, "보호 세 가지가 함께 5단계");
        }
        ItemStack sword = zombie.getMainHandItem();
        near(EnchantmentHelper.getItemEnchantmentLevel(Enchantments.FIRE_ASPECT, sword), 2, "발화는 2단계까지");
        near(Gear.countEnchantments(zombie), 5 + 4 * 6 + 3, "마법부여 수");
        helper.succeed();
    }

    private static int total(Zombie zombie) {
        int sum = 0;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            for (int lv : EnchantmentHelper.getEnchantments(zombie.getItemBySlot(slot)).values()) sum += lv;
        }
        return sum;
    }

    /** 상급까지 다 섞여서 오래 싸워도 오류가 없어야 한다. 옆 시험장까지 휘말리므로 따로 돌린다. */
    @GameTest(template = FLOOR, batch = "chaos", timeoutTicks = 700)
    public static void everythingTogether(GameTestHelper helper) {
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, MIDDLE);
        for (int i = 0; i < 5; i++) {
            Zombie zombie = walker(helper, new BlockPos(1, 2, 1 + i));
            ZombieData data = ZombieData.get(zombie);
            for (int lv = 0; lv < 60; lv++) Growth.levelUp(zombie, data);
            if (i == 0) for (Ability ability : Abilities.all()) gain(zombie, ability, 5);
        }
        helper.onEachTick(() -> zombies(helper).forEach(zombie -> {
            zombie.setTarget(golem);
            if (zombie.tickCount % 40 == 0) zombie.hurt(golem.damageSources().mobAttack(golem), 5);
        }));
        helper.runAfterDelay(500, () -> {
            helper.getLevel().getEntitiesOfClass(Zombie.class, area(helper).inflate(20))
                    .forEach(zombie -> zombie.hurt(golem.damageSources().mobAttack(golem), 100000));
        });
        helper.runAfterDelay(560, () -> {
            helper.getLevel().getEntitiesOfClass(Zombie.class, area(helper).inflate(20)).forEach(Zombie::discard);
            helper.succeed();
        });
    }
}
