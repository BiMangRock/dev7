package levelzombies.gametest;

import levelzombies.LevelZombies;
import levelzombies.mob.Chloris;
import levelzombies.mob.ChlorisFlower;
import levelzombies.mob.ChlorisSeed;
import levelzombies.mob.ChlorisSeed.Plant;
import levelzombies.mob.ChlorisSeed.Stage;
import levelzombies.mob.ChlorisSpawner;
import levelzombies.mob.ChlorisStalk;
import levelzombies.mob.Drowsiness;
import levelzombies.mob.ModMobs;
import levelzombies.mob.PollenCloud;
import levelzombies.mob.PollenPouch;
import levelzombies.myth.MythEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

import static levelzombies.gametest.HighTests.dummy;
import static levelzombies.gametest.MedusaTests.clean;
import static levelzombies.gametest.ZombieTests.FLOOR;
import static levelzombies.gametest.ZombieTests.area;
import static levelzombies.gametest.ZombieTests.check;
import static levelzombies.gametest.ZombieTests.near;

/** 클로리스와 씨앗, 수면가루. 스킬이 옆 시험장까지 닿으므로 하나씩 따로 돌린다. */
@GameTestHolder(LevelZombies.ID)
@PrefixGameTestTemplate(false)
public class ChlorisTests {
    private static final BlockPos HERE = new BlockPos(3, 2, 1);
    private static final BlockPos THERE = new BlockPos(3, 2, 5);

    /** 풀밭 위에서 남쪽(+Z)을 보고 제자리에 서 있는, 이미 깨어난 클로리스 */
    private static Chloris chloris(GameTestHelper helper) {
        clean(helper);
        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 7; z++) helper.setBlock(new BlockPos(x, 1, z), Blocks.GRASS_BLOCK);
        }
        Chloris chloris = helper.spawn(ModMobs.CHLORIS.get(), HERE);
        chloris.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        chloris.setYRot(0);
        chloris.yBodyRot = 0;
        chloris.yHeadRot = 0;
        chloris.targetSelector.removeAllGoals(goal -> true);
        chloris.setPersistenceRequired();
        chloris.start(Chloris.Action.NONE);
        return chloris;
    }

    private static Vec3 at(GameTestHelper helper, BlockPos pos) {
        return Vec3.atBottomCenterOf(helper.absolutePos(pos));
    }

    private static ChlorisSeed seed(GameTestHelper helper, Chloris chloris, Plant plant, BlockPos pos) {
        ChlorisSeed seed = chloris.dropSeed(at(helper, pos));
        check(seed != null, "씨앗이 떨어짐");
        seed.plant(chloris, plant, 20);
        return seed;
    }

    @GameTest(template = FLOOR, batch = "levelzombies_chloris_wake", timeoutTicks = 900)
    public static void bloomsWhenHurtAndHidesWhenAlone(GameTestHelper helper) {
        Chloris chloris = chloris(helper);
        chloris.start(Chloris.Action.DISGUISE);
        check(!chloris.isAwake() && chloris.getBbHeight() < 1.5F, "꽃인 척하면 낮음");
        chloris.hurt(chloris.damageSources().generic(), 5);
        check(chloris.action() == Chloris.Action.BLOOM && chloris.getBbHeight() > 2, "맞으면 피어남");
        chloris.invulnerableTime = 0;
        check(!chloris.hurt(chloris.damageSources().generic(), 5), "피어나는 동안은 안 다침");
        helper.runAfterDelay(75, () -> check(chloris.action() == Chloris.Action.NONE, "다 피어남"));
        helper.runAfterDelay(800, () -> {
            check(chloris.action() == Chloris.Action.DISGUISE, "혼자 있으면 다시 꽃이 됨 " + chloris.action());
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_chloris_seeds", timeoutTicks = 200)
    public static void seedsNeedSoilAndGrowAfterTwoSeconds(GameTestHelper helper) {
        Chloris chloris = chloris(helper);
        // 메마른 땅에서는 보상이 줄어 큐브가 안 나올 때가 있다.
        chloris.settle(Chloris.Soil.PLAIN);
        helper.setBlock(new BlockPos(6, 1, 6), Blocks.STONE);
        check(chloris.dropSeed(at(helper, new BlockPos(6, 2, 6))) == null, "돌 위에는 안 떨어짐");
        chloris.setHealth(chloris.getMaxHealth() / 2);
        ChlorisSeed strong = chloris.dropSeed(at(helper, new BlockPos(0, 2, 0)));
        near(strong.getMaxHealth(), 30, "체력이 절반이면 씨앗 체력 30");
        ChlorisSeed broken = seed(helper, chloris, Plant.MELON, new BlockPos(0, 2, 6));
        ChlorisSeed grown = seed(helper, chloris, Plant.POISON, new BlockPos(6, 2, 0));
        broken.wake();
        grown.wake();
        helper.runAfterDelay(20, () -> {
            check(grown.stage() == Stage.GROWING, "자라는 중");
            broken.hurt(broken.damageSources().generic(), 25);
            check(!broken.isAlive(), "자라기 전에 부숨");
        });
        helper.runAfterDelay(45, () -> {
            check(grown.stage() == Stage.GROWN, "2초 뒤 자람");
            check(strong.stage() == Stage.SLEEP, "아무도 없으면 계속 잠");
            check(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area(helper), item -> item.getItem().is(Items.MELON_SLICE)).isEmpty(), "자라기 전에는 수박이 없음");
            for (int x = 0; x < 7; x++) {
                for (int z = 0; z < 7; z++) chloris.dropSeed(at(helper, new BlockPos(x, 2, z)));
            }
        });
        helper.runAfterDelay(47, () -> {
            near(chloris.seeds().size(), Chloris.MAX_SEEDS, "최대 개수");
            List<ItemEntity> drops = new ArrayList<>();
            MythEvents.addDrops(chloris, drops, 0);
            near(drops.size(), 4, "검은 꽃씨, 조각, 정수, 큐브");
            chloris.hurt(chloris.damageSources().fellOutOfWorld(), 1000);
            check(chloris.seeds().isEmpty(), "클로리스가 죽으면 모두 시듦");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_chloris_vine", timeoutTicks = 200)
    public static void vineHoldsUntilCut(GameTestHelper helper) {
        Chloris chloris = chloris(helper);
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, THERE);
        ChlorisSeed vine = seed(helper, chloris, Plant.VINE, new BlockPos(4, 2, 5));
        ChlorisSeed trap = seed(helper, chloris, Plant.TRAP, new BlockPos(2, 2, 5));
        vine.grow();
        helper.runAfterDelay(38, () -> {
            check(vine.mood() == ChlorisSeed.Mood.WARN && !vine.isHolding(), "묶기 전에 예고함");
            trap.grow();
        });
        helper.runAfterDelay(95, () -> {
            check(vine.held() == golem, "발을 묶음");
            check(!trap.isHolding(), "함께 묶이지는 않음");
            LivingEntity cutter = dummy(helper, EntityType.VILLAGER, new BlockPos(5, 2, 6));
            vine.hurt(cutter.damageSources().mobAttack(cutter), 1);
            check(vine.isAlive(), "맨손으로는 안 끊김");
            vine.invulnerableTime = 0;
            cutter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
            vine.hurt(cutter.damageSources().mobAttack(cutter), 1);
            check(!vine.isAlive() && !vine.isHolding(), "가위로 끊음");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_chloris_trap", timeoutTicks = 200)
    public static void trapBitesAndLetsGo(GameTestHelper helper) {
        Chloris chloris = chloris(helper);
        LivingEntity villager = dummy(helper, EntityType.VILLAGER, THERE);
        ChlorisSeed trap = seed(helper, chloris, Plant.TRAP, new BlockPos(4, 2, 5));
        trap.grow();
        helper.runAfterDelay(55, () -> {
            check(trap.held() == villager, "덥석 묾");
            check(villager.getHealth() <= 996, "물면 다침");
        });
        helper.runAfterDelay(120, () -> {
            check(!trap.isHolding(), "3초 뒤 놓음");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_chloris_warn", timeoutTicks = 200)
    public static void steppingAwayDuringWarningAvoidsPlants(GameTestHelper helper) {
        Chloris chloris = chloris(helper);
        LivingEntity villager = dummy(helper, EntityType.VILLAGER, THERE);
        ChlorisSeed vine = seed(helper, chloris, Plant.VINE, new BlockPos(4, 2, 5));
        ChlorisSeed trap = seed(helper, chloris, Plant.TRAP, new BlockPos(2, 2, 5));
        vine.grow();
        trap.grow();
        helper.runAfterDelay(40, () -> {
            check(vine.mood() == ChlorisSeed.Mood.WARN && trap.mood() == ChlorisSeed.Mood.WARN, "예고 중");
            villager.moveTo(at(helper, new BlockPos(3, 2, 1)));
        });
        helper.runAfterDelay(80, () -> {
            check(!vine.isHolding() && !trap.isHolding(), "피하면 헛손질");
            near(villager.getHealth(), 1000, "안 다침");
            check(vine.mood() == ChlorisSeed.Mood.IDLE, "헛손질은 일찍 끝남");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_chloris_plants", timeoutTicks = 200)
    public static void poisonMelonAndSun(GameTestHelper helper) {
        Chloris chloris = chloris(helper);
        // 시험 세계의 땅은 매번 달라서 꽃 숲이나 사막일 수도 있다.
        chloris.settle(Chloris.Soil.PLAIN);
        chloris.setHealth(100);
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, THERE);
        LivingEntity villager = dummy(helper, EntityType.VILLAGER, new BlockPos(1, 2, 5));
        ChlorisSeed eaten = seed(helper, chloris, Plant.MELON, new BlockPos(0, 2, 0));
        seed(helper, chloris, Plant.POISON, new BlockPos(2, 2, 4)).grow();
        seed(helper, chloris, Plant.MELON, new BlockPos(5, 2, 5)).grow();
        seed(helper, chloris, Plant.SUN, new BlockPos(6, 2, 0)).grow();
        eaten.grow();
        helper.runAfterDelay(40, () -> check(!villager.hasEffect(MobEffects.POISON), "독도 예고가 먼저"));
        helper.runAfterDelay(57, () -> {
            check(villager.hasEffect(MobEffects.POISON), "독");
            check(golem.getHealth() > 996, "독만 닿고 아직 안 터짐");
            eaten.hurt(eaten.damageSources().generic(), 30);
            // 수박 조각은 튀어서 시험장 밖으로 떨어질 수 있으므로 바로 본다.
            check(!helper.getLevel().getEntitiesOfClass(ItemEntity.class, area(helper), item -> item.getItem().is(Items.MELON_SLICE)).isEmpty(), "먼저 캐면 수박 조각");
        });
        helper.runAfterDelay(70, () -> {
            check(golem.getHealth() < 995, "수박이 터짐 " + golem.getHealth());
            near(helper.getLevel().getEntitiesOfClass(ChlorisSeed.class, area(helper), seed -> seed.isAlive() && seed.plant() == Plant.MELON).size(), 0, "터진 수박은 사라짐");
            near(chloris.getHealth(), 103, "해바라기가 예고한 뒤 치유");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_chloris_tree", timeoutTicks = 300)
    public static void treeLiftsWhoeverStepsOnIt(GameTestHelper helper) {
        Chloris chloris = chloris(helper);
        LivingEntity villager = dummy(helper, EntityType.VILLAGER, THERE);
        villager.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        ((net.minecraft.world.entity.Mob) villager).setNoAi(false);
        ChlorisSeed tree = seed(helper, chloris, Plant.TREE, new BlockPos(5, 2, 5));
        tree.grow();
        helper.runAfterDelay(60, () -> {
            check(tree.mood() == ChlorisSeed.Mood.IDLE, "밟지 않으면 가만히 있음");
            villager.moveTo(tree.position().add(0, 0.7, 0));
        });
        helper.runAfterDelay(110, () -> {
            check(tree.isRaised() && villager.getY() - tree.getY() > 2.5, "솟은 나무 꼭대기에 서 있음 " + villager.position().subtract(tree.position()));
            check(villager.getHealth() < 1000, "솟을 때 다침");
        });
        helper.runAfterDelay(200, () -> {
            check(villager.getY() - tree.getY() < 1, "다시 내려옴 " + villager.position().subtract(tree.position()));
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_chloris_charm", timeoutTicks = 200)
    public static void charmWalksTowardChloris(GameTestHelper helper) {
        Chloris chloris = chloris(helper);
        net.minecraft.world.entity.Mob villager = helper.spawn(EntityType.VILLAGER, new BlockPos(3, 2, 6));
        villager.goalSelector.removeAllGoals(goal -> true);
        // 주민이 제 볼일로 돌아다니면 홀린 걸음과 섞인다.
        villager.getBrain().removeAllBehaviors();
        seed(helper, chloris, Plant.CHARM, new BlockPos(5, 2, 5)).grow();
        double before = villager.distanceTo(chloris);
        helper.runAfterDelay(90, () -> {
            check(villager.distanceTo(chloris) < before - 1, "클로리스 쪽으로 걸어감 " + villager.distanceTo(chloris));
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_chloris_raise", timeoutTicks = 200)
    public static void raiseWakesAll(GameTestHelper helper) {
        Chloris chloris = chloris(helper);
        for (int i = 0; i < 4; i++) seed(helper, chloris, Plant.POISON, new BlockPos(2 * i, 2, 5));
        chloris.start(Chloris.Action.RAISE);
        helper.runAfterDelay(70, () -> {
            near(chloris.seeds().stream().filter(seed -> seed.stage() == Stage.GROWN).count(), 4, "만개하면 모두 핌");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_chloris_slam", timeoutTicks = 200)
    public static void slamCracksForwardAndWakesSeeds(GameTestHelper helper) {
        Chloris chloris = chloris(helper);
        LivingEntity front = dummy(helper, EntityType.IRON_GOLEM, new BlockPos(3, 2, 4));
        LivingEntity side = dummy(helper, EntityType.VILLAGER, new BlockPos(6, 2, 4));
        ChlorisSeed near = seed(helper, chloris, Plant.POISON, new BlockPos(2, 2, 6));
        ChlorisSeed far = seed(helper, chloris, Plant.POISON, new BlockPos(0, 2, 1));
        chloris.start(Chloris.Action.SLAM);
        helper.runAfterDelay(35, () -> {
            near(front.getHealth(), 1000, "금만 가고 아직 꽃은 안 솟음");
            check(near.stage() == Stage.GROWING && far.stage() == Stage.SLEEP, "금에 닿은 씨앗만 깨어남");
        });
        helper.runAfterDelay(65, () -> {
            near(front.getHealth(), 994, "솟는 꽃에 한 번만 맞음");
            near(side.getHealth(), 1000, "금 밖은 안전");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_chloris_guard", timeoutTicks = 300)
    public static void budBlocksArrowsButPetalsTear(GameTestHelper helper) {
        Chloris chloris = chloris(helper);
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, THERE);
        float full = chloris.getHealth();
        chloris.start(Chloris.Action.GUARD);
        Arrow arrow = new Arrow(helper.getLevel(), golem);
        check(!chloris.hurt(arrow.damageSources().arrow(arrow, golem), 10), "화살을 튕겨 냄");
        check(!chloris.isTorn(0) && !chloris.isTorn(1) && !chloris.isTorn(2) && !chloris.isTorn(3) && !chloris.isTorn(4), "화살로는 안 뜯김");
        chloris.hurt(golem.damageSources().mobAttack(golem), 9);
        // 앞(+Z)에서 때렸으므로 앞쪽 두 장 가운데 하나가 뜯긴다.
        check(chloris.isTorn(0) ^ chloris.isTorn(4), "때린 쪽 꽃잎부터 뜯김");
        check(!chloris.isTorn(2), "뒤쪽은 그대로");
        near(chloris.getHealth(), full, "꽃잎이 대신 맞음");
        chloris.hurt(golem.damageSources().mobAttack(golem), 40);
        helper.runAfterDelay(3, () -> {
            check(chloris.action() == Chloris.Action.STAGGER, "다 뜯으면 비틀거림");
            check(chloris.hurt(golem.damageSources().mobAttack(golem), 10), "이때는 다침");
            chloris.start(Chloris.Action.GUARD);
            check(!chloris.isTorn(0), "다시 막으면 새 꽃잎");
        });
        // 맞아서 밀려나면 씨앗 자리가 시험장 밖이거나 걷다 떨어뜨린 씨앗과 겹칠 수 있어, 터지기 전에 제자리로 돌려놓는다.
        helper.runAfterDelay(95, () -> {
            chloris.seeds().forEach(ChlorisSeed::discard);
            chloris.setPos(Vec3.atBottomCenterOf(helper.absolutePos(ZombieTests.MIDDLE)));
        });
        helper.runAfterDelay(110, () -> {
            check(chloris.action() == Chloris.Action.BURST, "못 뜯으면 터짐");
            check(golem.getHealth() < 1000, "밀쳐 내며 다침");
            near(chloris.seeds().stream().filter(seed -> Math.abs(seed.distanceTo(chloris) - 2.5) < 0.1).count(), 3, "둘레에 씨앗 셋");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_chloris_melee", timeoutTicks = 200)
    public static void whipSweepsFrontAndCutEndsAllAround(GameTestHelper helper) {
        Chloris chloris = chloris(helper);
        LivingEntity front = dummy(helper, EntityType.IRON_GOLEM, new BlockPos(3, 2, 4));
        LivingEntity back = dummy(helper, EntityType.VILLAGER, new BlockPos(3, 2, 0));
        chloris.start(Chloris.Action.WHIP);
        helper.runAfterDelay(22, () -> {
            near(front.getHealth(), 1000 - chloris.getAttributeValue(Attributes.ATTACK_DAMAGE), "앞을 휩쓺");
            near(back.getHealth(), 1000, "뒤는 안 맞음");
            chloris.start(Chloris.Action.CUT);
        });
        float[] before = new float[1];
        helper.runAfterDelay(23, () -> before[0] = front.getHealth());
        helper.runAfterDelay(55, () -> {
            near(before[0] - front.getHealth(), 8, "앞은 두 번 베임");
            near(back.getHealth(), 1000, "뒤는 아직");
        });
        helper.runAfterDelay(80, () -> {
            near(back.getHealth(), 995, "마지막에는 둘레를 모두 벰");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_chloris_powder", timeoutTicks = 300)
    public static void powderPutsToSleepUntilHit(GameTestHelper helper) {
        Chloris chloris = chloris(helper);
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, new BlockPos(3, 2, 6));
        chloris.setTarget(golem);
        chloris.start(Chloris.Action.POWDER);
        helper.runAfterDelay(20, () -> check(!helper.getLevel().getEntitiesOfClass(PollenPouch.class, area(helper).inflate(8)).isEmpty(), "주머니를 던짐"));
        helper.runAfterDelay(55, () -> check(!helper.getLevel().getEntitiesOfClass(PollenCloud.class, area(helper).inflate(4)).isEmpty(), "구름이 됨"));
        helper.runAfterDelay(65, () -> check(Drowsiness.amount(golem) > 0 && !Drowsiness.isAsleep(golem), "졸음이 쌓임"));
        helper.succeedWhen(() -> {
            check(Drowsiness.isAsleep(golem), "잠듦");
            check(!chloris.seeds().isEmpty(), "둘레에 씨앗을 심음");
            golem.invulnerableTime = 0;
            golem.hurt(golem.damageSources().generic(), 1);
            check(!Drowsiness.isAsleep(golem), "맞으면 깸");
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_chloris_water", timeoutTicks = 200)
    public static void pouchBurstsOnWater(GameTestHelper helper) {
        Chloris chloris = chloris(helper);
        // 깊이 두 칸짜리 우물. 바람은 시각마다 방향이 달라서, 구름이 떠밀려도 물 위에 있게 세 칸 너비로 판다.
        for (int x = 1; x <= 5; x++) {
            for (int z = 2; z <= 6; z++) {
                boolean water = x >= 2 && x <= 4 && z >= 3 && z <= 5;
                for (int y = 2; y <= 3; y++) helper.setBlock(new BlockPos(x, y, z), water ? Blocks.WATER : Blocks.STONE);
            }
        }
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, new BlockPos(3, 4, 6));
        LivingEntity chicken = dummy(helper, EntityType.CHICKEN, new BlockPos(3, 2, 4));
        chloris.setTarget(chicken);
        chloris.start(Chloris.Action.POWDER);
        helper.runAfterDelay(20, () -> {
            check(!helper.getLevel().getEntitiesOfClass(PollenPouch.class, area(helper).inflate(8)).isEmpty(), "주머니를 던짐");
            // 주머니가 닭이 아니라 물에 닿게 한다.
            chicken.discard();
        });
        // 어느 쪽으로 떠밀렸든 구름 곁에 세운다.
        helper.runAfterDelay(55, () -> {
            golem.setNoGravity(true);
            helper.getLevel().getEntitiesOfClass(PollenCloud.class, area(helper).inflate(4)).forEach(cloud -> golem.moveTo(cloud.position()));
        });
        double surface = helper.absolutePos(new BlockPos(3, 3, 4)).getY() + 0.8;
        helper.runAfterDelay(75, () -> {
            List<PollenCloud> clouds = helper.getLevel().getEntitiesOfClass(PollenCloud.class, area(helper).inflate(4));
            near(clouds.size(), 1, "물 위의 구름");
            check(clouds.get(0).getY() > surface, "수면에 떠 있음");
            check(Drowsiness.amount(golem) > 0, "곁에 있으면 졸음이 쌓임");
            // 물을 부으면 씻긴다.
            BlockPos over = BlockPos.containing(clouds.get(0).getX(), helper.absolutePos(BlockPos.containing(3, 4, 4)).getY(), clouds.get(0).getZ());
            helper.getLevel().setBlockAndUpdate(over, Blocks.WATER.defaultBlockState());
        });
        helper.runAfterDelay(80, () -> {
            check(helper.getLevel().getEntitiesOfClass(PollenCloud.class, area(helper).inflate(4)).isEmpty(), "물을 부으면 없어짐");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_chloris_pouch", timeoutTicks = 200)
    public static void shotPouchBurstsOverItsOwner(GameTestHelper helper) {
        Chloris chloris = chloris(helper);
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, THERE);
        chloris.setTarget(golem);
        chloris.start(Chloris.Action.POWDER);
        helper.runAfterDelay(19, () -> {
            List<PollenPouch> pouches = helper.getLevel().getEntitiesOfClass(PollenPouch.class, area(helper).inflate(8));
            near(pouches.size(), 1, "날아가는 주머니");
            pouches.get(0).hurt(helper.getLevel().damageSources().arrow(new Arrow(helper.getLevel(), golem), golem), 5);
            check(!pouches.get(0).isAlive(), "공중에서 터짐");
            check(chloris.action() == Chloris.Action.STAGGER, "가까이서 터지면 뒤집어씀");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_chloris_soil", timeoutTicks = 100)
    public static void soilDecidesStrengthAndReward(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Chloris chloris = chloris(helper);
        BlockPos center = helper.absolutePos(HERE);
        Holder<Biome> old = level.getBiome(center);
        MedusaTests.paint(level, center, level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME).getHolderOrThrow(Biomes.FLOWER_FOREST));
        helper.runAfterDelay(3, () -> {
            // 저절로 정해진 뒤에는 바이옴이 바뀌어도 그대로다.
            check(chloris.soil() == Chloris.Soil.LUSH, "꽃 숲 " + chloris.soil());
            near(chloris.getHealth(), 312, "체력 +30%");
            near(chloris.maxSeeds(), 24, "씨앗 두 배");
            MedusaTests.paint(level, center, level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME).getHolderOrThrow(Biomes.DESERT));
            Chloris dry = helper.spawn(ModMobs.CHLORIS.get(), THERE);
            helper.runAfterDelay(3, () -> {
                MedusaTests.paint(level, center, old);
                check(chloris.soil() == Chloris.Soil.LUSH, "그대로");
                check(dry.soil() == Chloris.Soil.BARREN && dry.getMaxHealth() == 168, "사막에서는 약함 " + dry.getMaxHealth());
                Chloris copy = ModMobs.CHLORIS.get().create(level);
                copy.load(chloris.saveWithoutId(new net.minecraft.nbt.CompoundTag()));
                check(copy.soil() == Chloris.Soil.LUSH && copy.getMaxHealth() == 312, "저장해도 기억함");
                List<ItemEntity> drops = new ArrayList<>();
                MythEvents.addDrops(chloris, drops, 0);
                int fragments = drops.get(0).getItem().getCount();
                check(fragments >= 6 && fragments <= 10, "조각 두 배 " + fragments);
                drops.clear();
                MythEvents.addDrops(dry, drops, 0);
                check(drops.get(0).getItem().getCount() <= 3, "조각 절반");
                helper.succeed();
            });
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_chloris_face", timeoutTicks = 200)
    public static void facesTargetWhileFighting(GameTestHelper helper) {
        Chloris chloris = chloris(helper);
        chloris.moveTo(at(helper, new BlockPos(3, 2, 3)));
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, new BlockPos(3, 2, 6));
        chloris.setTarget(golem);
        helper.runAfterDelay(20, () -> {
            golem.moveTo(at(helper, new BlockPos(3, 2, 0)));
            chloris.start(Chloris.Action.RAISE);
        });
        helper.runAfterDelay(32, () -> {
            check(Mth.degreesDifferenceAbs(chloris.yBodyRot, 180) < 25, "스킬을 쓰면서 뒤로 돌아섬 " + chloris.yBodyRot);
            // 화면 쪽처럼 고개만 돌아간 때에도 몸이 따라온다.
            chloris.goalSelector.removeAllGoals(goal -> true);
            chloris.yBodyRot = 100;
            chloris.yHeadRot = 180;
        });
        helper.runAfterDelay(38, () -> {
            check(Mth.degreesDifferenceAbs(chloris.yBodyRot, chloris.yHeadRot) < 5, "몸이 고개를 따라감 " + chloris.yBodyRot + " " + chloris.yHeadRot);
            helper.succeed();
        });
    }

    /** 꽃 숲에서 날아올라 있는 클로리스 */
    private static Chloris flying(GameTestHelper helper) {
        Chloris chloris = chloris(helper);
        helper.getLevel().setWeatherParameters(6000, 0, false, false);
        chloris.settle(Chloris.Soil.LUSH);
        chloris.setHealth(150);
        return chloris;
    }

    @GameTest(template = FLOOR, batch = "levelzombies_chloris_fly", timeoutTicks = 500)
    public static void takesOffThrowsFlowersAndTires(GameTestHelper helper) {
        Chloris chloris = flying(helper);
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, THERE);
        helper.runAfterDelay(5, () -> check(chloris.action() == Chloris.Action.TAKEOFF, "체력이 절반 아래면 날아오름"));
        helper.runAfterDelay(75, () -> {
            near(chloris.flowers(), 6, "도는 꽃 여섯");
            check(chloris.isAirborne() && chloris.getY() - golem.getY() > 2.5, "떠 있음 " + (chloris.getY() - golem.getY()));
            float before = chloris.getHealth();
            chloris.hurt(golem.damageSources().mobAttack(golem), 20);
            // 여섯 송이가 60%를 막고, 방어력이 조금 더 줄인다.
            check(before - chloris.getHealth() < 8.1F, "꽃이 막아 줌 " + (before - chloris.getHealth()));
            near(chloris.flowers(), 5, "맞으면 한 송이가 떨어짐");
            chloris.setTarget(golem);
        });
        helper.runAfterDelay(125, () -> {
            check(chloris.getXRot() > 10, "아래의 상대를 내려다봄 " + chloris.getXRot());
            check(chloris.flowers() < 5, "한 송이씩 날림 " + chloris.flowers());
            check(golem.getHealth() < 1000, "날아가 맞음");
        });
        helper.succeedWhen(() -> {
            check(chloris.flowers() == 0 && chloris.action() == Chloris.Action.TIRED, "다 날리면 지침");
            check(chloris.onGround(), "내려앉음");
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_chloris_dash", timeoutTicks = 400)
    public static void dashLeavesBurstingFlowers(GameTestHelper helper) {
        Chloris chloris = flying(helper);
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, THERE);
        LivingEntity[] later = new LivingEntity[1];
        helper.runAfterDelay(70, () -> {
            chloris.setTarget(golem);
            chloris.readyAll();
            chloris.start(Chloris.Action.NONE);
        });
        helper.runAfterDelay(74, () -> {
            // 하늘 꽃이 먼저라서, 하늘 꽃 대신 돌진하게 한다.
            if (chloris.action() == Chloris.Action.SKY) chloris.start(Chloris.Action.NONE);
        });
        helper.succeedWhen(() -> {
            List<ChlorisFlower> path = helper.getLevel().getEntitiesOfClass(ChlorisFlower.class, area(helper).inflate(10), flower -> flower.form() == ChlorisFlower.Form.PATH);
            if (later[0] == null && !path.isEmpty()) {
                later[0] = helper.spawn(EntityType.VILLAGER, THERE);
                later[0].moveTo(path.get(0).position());
                ((net.minecraft.world.entity.Mob) later[0]).setNoAi(true);
            }
            check(golem.getHealth() < 1000, "스쳐 가며 때림");
            check(later[0] != null && later[0].getHealth() < 20, "꽃이 터짐");
        });
    }

    /** 높은 하늘에 깐 넓은 풀밭의 가운데. 시험이 끝나면 {@link #clearMeadow}로 치운다. */
    private static BlockPos meadow(GameTestHelper helper, int length) {
        BlockPos center = helper.absolutePos(HERE).atY(200);
        BlockPos.betweenClosed(center.offset(-10, -1, -5), center.offset(10, -1, length)).forEach(pos -> helper.getLevel().setBlock(pos, Blocks.GRASS_BLOCK.defaultBlockState(), 2));
        return center;
    }

    private static void clearMeadow(GameTestHelper helper, BlockPos center, int length) {
        BlockPos.betweenClosed(center.offset(-10, -1, -5), center.offset(10, 12, length)).forEach(pos -> helper.getLevel().setBlock(pos, Blocks.AIR.defaultBlockState(), 2));
    }

    @GameTest(template = FLOOR, batch = "levelzombies_chloris_warp", timeoutTicks = 400)
    public static void seedCarriesChlorisToFarTarget(GameTestHelper helper) {
        Chloris chloris = chloris(helper);
        chloris.settle(Chloris.Soil.PLAIN);
        BlockPos center = meadow(helper, 32);
        chloris.moveTo(Vec3.atBottomCenterOf(center));
        chloris.setHealth(200);
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, THERE);
        golem.moveTo(Vec3.atBottomCenterOf(center.south(26)));
        chloris.setTarget(golem);
        helper.runAfterDelay(50, () -> check(chloris.action() != Chloris.Action.WARP, "3초는 기다림"));
        helper.runAfterDelay(70, () -> check(chloris.action() == Chloris.Action.WARP, "멀면 씨앗을 던짐 " + chloris.action()));
        helper.runAfterDelay(120, () -> {
            List<ChlorisStalk> stalks = helper.getLevel().getEntitiesOfClass(ChlorisStalk.class, golem.getBoundingBox().inflate(6));
            near(stalks.size(), 1, "곁에 줄기가 자람");
            check(chloris.isHidden() && !chloris.hurt(chloris.damageSources().generic(), 5), "꽃 속에서는 안 다침");
        });
        helper.runAfterDelay(200, () -> {
            clearMeadow(helper, center, 32);
            check(chloris.distanceTo(golem) < 6, "곁에 나타남 " + chloris.distanceTo(golem));
            check(Math.abs(chloris.getY() - 200) < 1.5, "땅에 내려섬 " + chloris.getY());
            near(chloris.getHealth(), 200, "체력은 그대로");
            check(helper.getLevel().getEntitiesOfClass(ChlorisStalk.class, golem.getBoundingBox().inflate(6)).isEmpty(), "줄기는 땅속으로 들어감");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_chloris_stalk", timeoutTicks = 300)
    public static void cuttingTheStalkMakesHerFall(GameTestHelper helper) {
        Chloris chloris = chloris(helper);
        chloris.settle(Chloris.Soil.PLAIN);
        BlockPos center = meadow(helper, 32);
        chloris.moveTo(Vec3.atBottomCenterOf(center));
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, THERE);
        golem.moveTo(Vec3.atBottomCenterOf(center.south(26)));
        chloris.setTarget(golem);
        helper.runAfterDelay(120, () -> {
            ChlorisStalk stalk = helper.getLevel().getEntitiesOfClass(ChlorisStalk.class, golem.getBoundingBox().inflate(6)).get(0);
            stalk.hurt(golem.damageSources().mobAttack(golem), 10);
            check(stalk.isAlive(), "10으로는 안 꺾임");
            stalk.hurt(golem.damageSources().mobAttack(golem), 6);
            check(!stalk.isAlive() && chloris.action() == Chloris.Action.DIZZY && !chloris.isHidden(), "꺾이면 떨어져 비틀거림");
        });
        helper.runAfterDelay(140, () -> {
            clearMeadow(helper, center, 32);
            check(chloris.getY() < 201, "바닥으로 떨어짐 " + chloris.getY());
            check(chloris.hurt(golem.damageSources().mobAttack(golem), 5), "비틀거릴 때는 다침");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_chloris_climb", timeoutTicks = 500)
    public static void soarsToHighTargetAndComesDown(GameTestHelper helper) {
        Chloris chloris = chloris(helper);
        chloris.settle(Chloris.Soil.PLAIN);
        BlockPos center = meadow(helper, 18);
        chloris.moveTo(Vec3.atBottomCenterOf(center));
        for (int y = 0; y < 8; y++) helper.getLevel().setBlock(center.offset(0, y, 8), Blocks.STONE.defaultBlockState(), 2);
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, THERE);
        golem.moveTo(Vec3.atBottomCenterOf(center.offset(0, 8, 8)));
        chloris.setTarget(golem);
        boolean[] thrown = new boolean[1];
        helper.onEachTick(() -> thrown[0] |= chloris.action() == Chloris.Action.VOLLEY);
        helper.runAfterDelay(200, () -> {
            check(chloris.isAirborne() && Math.abs(chloris.getY() - golem.getY()) < 2.5, "비슷한 높이까지 날아오름 " + (chloris.getY() - golem.getY()));
            check(thrown[0] && golem.getHealth() < 1000, "꽃잎을 날림 " + golem.getHealth());
            near(chloris.flowers(), 0, "도는 꽃은 없음");
            chloris.invulnerableTime = 0;
            chloris.hurt(golem.damageSources().mobAttack(golem), 40);
            check(chloris.action() == Chloris.Action.DIZZY, "많이 맞으면 떨어짐");
        });
        helper.runAfterDelay(238, () -> check(chloris.getY() < golem.getY() - 3, "낮게 내려옴 " + (chloris.getY() - golem.getY())));
        helper.runAfterDelay(290, () -> {
            check(chloris.isAirborne(), "다시 날아오름");
            golem.moveTo(Vec3.atBottomCenterOf(center.offset(0, 0, 9)));
        });
        helper.runAfterDelay(380, () -> {
            boolean down = !chloris.isFlying();
            clearMeadow(helper, center, 18);
            check(down, "상대가 내려오면 따라 내려옴");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_chloris_sky", timeoutTicks = 400)
    public static void skyFlowerSparesTheSheltered(GameTestHelper helper) {
        Chloris chloris = flying(helper);
        BlockPos center = helper.absolutePos(HERE);
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, THERE);
        LivingEntity hidden = dummy(helper, EntityType.VILLAGER, new BlockPos(6, 2, 6));
        // 시험장 위에는 물이 있어서 하늘이 보이는 높은 곳에서 한다.
        ServerLevel level = helper.getLevel();
        BlockPos high = center.atY(200);
        BlockPos.betweenClosed(high.offset(-5, -1, -5), high.offset(5, -1, 5)).forEach(pos -> level.setBlock(pos, Blocks.GRASS_BLOCK.defaultBlockState(), 2));
        level.setBlock(high.offset(4, 3, 4), Blocks.OAK_PLANKS.defaultBlockState(), 2);
        chloris.moveTo(Vec3.atBottomCenterOf(high));
        golem.moveTo(Vec3.atBottomCenterOf(high.south(4)));
        hidden.moveTo(Vec3.atBottomCenterOf(high.offset(4, 0, 4)));
        // 날면서 떨어뜨린 씨앗이 골렘 곁에서 나무로 자라면 골렘도 비를 피하므로 바로 치운다.
        helper.onEachTick(() -> chloris.seeds().forEach(ChlorisSeed::discard));
        helper.runAfterDelay(70, () -> {
            chloris.setTarget(golem);
            chloris.start(Chloris.Action.SKY);
        });
        helper.runAfterDelay(110, () -> {
            check(!helper.getLevel().getEntitiesOfClass(ChlorisFlower.class, new net.minecraft.world.phys.AABB(high).inflate(20), flower -> flower.form() == ChlorisFlower.Form.SKY).isEmpty(), "하늘 꽃이 핌");
            chloris.setTarget(null);
            near(golem.getHealth(), 1000, "아직 안 쏟아짐");
        });
        helper.runAfterDelay(260, () -> {
            check(golem.getHealth() <= 980, "빛을 맞음 " + golem.getHealth());
            BlockPos.betweenClosed(high.offset(-5, -1, -5), high.offset(5, 3, 5)).forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2));
            near(hidden.getHealth(), 1000, "지붕 밑은 안전");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_chloris_spawn")
    public static void appearsOnlyInFlowerFields(GameTestHelper helper) {
        clean(helper);
        ServerLevel level = helper.getLevel();
        level.getEntities(ModMobs.CHLORIS.get(), chloris -> true).forEach(Chloris::discard);
        // 원래 지형의 꽃이 섞이지 않게 높은 하늘에 풀밭을 깐다.
        BlockPos center = helper.absolutePos(HERE).atY(200);
        Holder<Biome> old = level.getBiome(center);
        MedusaTests.paint(level, center, level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME).getHolderOrThrow(Biomes.PLAINS));
        List<BlockPos> ground = BlockPos.betweenClosedStream(center.offset(-48, -1, -48), center.offset(48, -1, 48))
                .map(BlockPos::immutable).filter(level::isLoaded).toList();
        ground.forEach(pos -> level.setBlock(pos, Blocks.GRASS_BLOCK.defaultBlockState(), 2));
        boolean bare = ChlorisSpawner.spawnNear(level, center);
        List<BlockPos> flowers = ground.stream().filter(pos -> pos.getX() % 3 == 0 && pos.getZ() % 3 == 0).map(BlockPos::above).toList();
        flowers.forEach(pos -> level.setBlock(pos, Blocks.POPPY.defaultBlockState(), 2));
        boolean first = ChlorisSpawner.spawnNear(level, center);
        helper.runAfterDelay(2, () -> {
            boolean second = ChlorisSpawner.spawnNear(level, center);
            MedusaTests.paint(level, center, old);
            flowers.forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2));
            ground.forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2));
            level.getEntities(ModMobs.CHLORIS.get(), chloris -> true).forEach(Chloris::discard);
            check(!bare, "꽃이 없으면 안 나타남");
            check(first, "꽃밭에는 나타남");
            check(!second, "한 마리만");
            helper.succeed();
        });
    }
}
