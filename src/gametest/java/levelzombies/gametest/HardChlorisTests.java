package levelzombies.gametest;

import levelzombies.LevelZombies;
import levelzombies.mob.Chloris.Action;
import levelzombies.mob.ChlorisMirage;
import levelzombies.mob.ChlorisPillar;
import levelzombies.mob.ChlorisSeed;
import levelzombies.mob.ChlorisSeed.Plant;
import levelzombies.mob.ChlorisSeed.Stage;
import levelzombies.mob.HardChloris;
import levelzombies.mob.ModMobs;
import levelzombies.mob.PollenCloud;
import levelzombies.mob.PollenPouch;
import levelzombies.mob.Powder;
import levelzombies.mob.Sneezing;
import levelzombies.myth.MythEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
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

/** 하드 클로리스와 하드의 꽃가루. 스킬이 옆 시험장까지 닿으므로 하나씩 따로 돌린다. */
@GameTestHolder(LevelZombies.ID)
@PrefixGameTestTemplate(false)
public class HardChlorisTests {
    private static final BlockPos HERE = new BlockPos(3, 2, 1);
    private static final BlockPos THERE = new BlockPos(3, 2, 5);

    private static void grass(GameTestHelper helper) {
        clean(helper);
        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 7; z++) helper.setBlock(new BlockPos(x, 1, z), Blocks.GRASS_BLOCK);
        }
    }

    /** 풀밭 위에서 남쪽(+Z)을 보고 제자리에 서 있는, 이미 깨어난 하드 클로리스 */
    private static HardChloris chloris(GameTestHelper helper) {
        grass(helper);
        HardChloris chloris = helper.spawn(ModMobs.HARD_CHLORIS.get(), HERE);
        chloris.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        chloris.setYRot(0);
        chloris.yBodyRot = 0;
        chloris.yHeadRot = 0;
        chloris.targetSelector.removeAllGoals();
        chloris.start(Action.NONE);
        return chloris;
    }

    /** 시험장보다 넓은 자리가 필요할 때 물 밖의 높은 곳에 까는 풀밭. 가운데를 돌려준다. */
    private static BlockPos field(GameTestHelper helper, Block block) {
        BlockPos high = helper.absolutePos(new BlockPos(3, 2, 3)).atY(200);
        BlockPos.betweenClosed(high.offset(-9, -1, -9), high.offset(9, -1, 9)).forEach(pos -> helper.getLevel().setBlock(pos, block.defaultBlockState(), 2));
        return high;
    }

    private static Vec3 at(GameTestHelper helper, BlockPos pos) {
        return Vec3.atBottomCenterOf(helper.absolutePos(pos));
    }

    private static ChlorisSeed seed(GameTestHelper helper, HardChloris chloris, Plant plant, BlockPos pos, boolean mixed) {
        ChlorisSeed seed = chloris.dropSeed(at(helper, pos));
        check(seed != null, "씨앗이 떨어짐");
        seed.plant(chloris, plant, 30);
        seed.harden(mixed);
        return seed;
    }

    private static InteractionResult plantBlackSeed(GameTestHelper helper, Player player, BlockPos ground) {
        BlockPos pos = helper.absolutePos(ground);
        return player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
    }

    private static List<PollenCloud> clouds(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(PollenCloud.class, area(helper).inflate(8));
    }

    @GameTest(template = FLOOR, batch = "levelzombies_hard_chloris_seed", timeoutTicks = 200)
    public static void blackSeedCallsOnlyOne(GameTestHelper helper) {
        grass(helper);
        Player player = helper.makeMockPlayer();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModMobs.BLACK_SEED.get(), 1));
        helper.setBlock(new BlockPos(0, 1, 0), Blocks.STONE);
        check(plantBlackSeed(helper, player, new BlockPos(0, 1, 0)) == InteractionResult.PASS, "돌에는 못 심음");
        check(plantBlackSeed(helper, player, new BlockPos(3, 1, 3)).consumesAction(), "풀에 심음");
        List<HardChloris> born = helper.getLevel().getEntitiesOfClass(HardChloris.class, area(helper));
        near(born.size(), 1, "하드 클로리스");
        check(born.get(0).action() == Action.BLOOM, "바로 피어남");
        check(player.getMainHandItem().isEmpty(), "씨앗을 씀");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModMobs.BLACK_SEED.get(), 1));
        check(plantBlackSeed(helper, player, new BlockPos(6, 1, 6)) == InteractionResult.FAIL && player.getMainHandItem().getCount() == 1, "둘은 못 부름");
        helper.runAfterDelay(5, () -> {
            check(born.get(0).getMaxHealth() >= 480 * 0.7 - 1, "하드의 체력 " + born.get(0).getMaxHealth());
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_hard_chloris_wither", timeoutTicks = 400)
    public static void risesWitheredOnceThenDies(GameTestHelper helper) {
        HardChloris chloris = chloris(helper);
        DamageSource punch = DamageSource.playerAttack(helper.makeMockPlayer());
        helper.runAfterDelay(3, () -> {
            float full = chloris.getMaxHealth();
            chloris.hurt(punch, 100000);
            check(chloris.isAlive() && chloris.action() == Action.RISE && !chloris.isWithered(), "죽지 않고 오그라듦");
            chloris.invulnerableTime = 0;
            check(!chloris.hurt(punch, 100000), "다시 피는 동안은 안 다침");
            helper.runAfterDelay(135, () -> {
                check(chloris.isWithered() && chloris.action() == Action.NONE, "시든 채 일어남 " + chloris.action());
                near(chloris.getMaxHealth(), full / 2, "최대 체력은 절반");
                near(chloris.getHealth(), chloris.getMaxHealth(), "가득 찬 채 일어남");
                CompoundTag saved = new CompoundTag();
                chloris.addAdditionalSaveData(saved);
                HardChloris loaded = ModMobs.HARD_CHLORIS.get().create(helper.getLevel());
                loaded.readAdditionalSaveData(saved);
                check(loaded.isWithered(), "저장해도 시든 채");
                List<ItemEntity> drops = new ArrayList<>();
                MythEvents.addDrops(chloris, drops, 0);
                near(drops.size(), 3, "조각, 정수, 큐브");
                check(drops.stream().noneMatch(drop -> drop.getItem().is(ModMobs.BLACK_SEED.get())), "검은 꽃씨는 이지만 줌");
                chloris.invulnerableTime = 0;
                chloris.hurt(punch, 100000);
                check(!chloris.isAlive(), "두 번째는 죽음");
                helper.succeed();
            });
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_hard_chloris_bud", timeoutTicks = 300)
    public static void healsInBudAndRaisesTwice(GameTestHelper helper) {
        HardChloris chloris = chloris(helper);
        chloris.goalSelector.removeAllGoals();
        chloris.moveTo(Vec3.atBottomCenterOf(field(helper, Blocks.GRASS_BLOCK)));
        helper.runAfterDelay(3, () -> {
            chloris.setHealth(200);
            chloris.start(Action.GUARD);
        });
        helper.runAfterDelay(100, () -> {
            check(chloris.getHealth() >= 250 && chloris.getHealth() <= 262, "꽃봉오리 안에서 회복 " + chloris.getHealth());
            chloris.start(Action.RAISE);
        });
        helper.runAfterDelay(170, () -> chloris.seeds().forEach(ChlorisSeed::discard));
        helper.runAfterDelay(183, () -> {
            check(chloris.seeds().size() >= 3, "새 씨앗을 뿌림 " + chloris.seeds().size());
            check(chloris.seeds().stream().allMatch(seed -> seed.stage() != Stage.SLEEP), "한 번 더 피어남");
            chloris.seeds().forEach(ChlorisSeed::discard);
            chloris.discard();
            field(helper, Blocks.AIR);
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_hard_chloris_walk", timeoutTicks = 300)
    public static void plantsWalkAndMixedSeedsGrowTwo(GameTestHelper helper) {
        HardChloris chloris = chloris(helper);
        LivingEntity golem = dummy(helper, EntityType.VILLAGER, new BlockPos(6, 2, 6));
        ChlorisSeed trap = seed(helper, chloris, Plant.TRAP, new BlockPos(0, 2, 6), false);
        trap.grow();
        double before = trap.distanceTo(golem);
        helper.runAfterDelay(10, () -> check(!trap.isRoaming() && Math.abs(trap.distanceTo(golem) - before) < 0.1, "뿌리를 뽑기 전에는 제자리"));
        helper.runAfterDelay(110, () -> {
            check(trap.isHolding() || trap.distanceTo(golem) < before - 2, "걸어가서 묾 " + trap.distanceTo(golem));
            chloris.seeds().forEach(ChlorisSeed::discard);
            golem.discard();
            ChlorisSeed mixed = seed(helper, chloris, Plant.VINE, new BlockPos(3, 2, 4), true);
            check(mixed.isMixed(), "두 색 씨앗");
            mixed.wake();
        });
        helper.runAfterDelay(155, () -> {
            check(chloris.seeds().stream().filter(seed -> seed.stage() == Stage.GROWN).map(ChlorisSeed::plant).toList().containsAll(List.of(Plant.VINE, Plant.POISON)), "넝쿨과 독초가 함께 자람");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_hard_chloris_tickle", timeoutTicks = 300)
    public static void tickleMakesSneezeAndHop(GameTestHelper helper) {
        HardChloris chloris = chloris(helper);
        LivingEntity golem = dummy(helper, EntityType.VILLAGER, THERE);
        ((Mob) golem).setNoAi(false);
        golem.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        PollenCloud.release(helper.getLevel(), golem.position(), Powder.TICKLE, chloris);
        double[] top = {golem.getY()};
        int[] busy = {0};
        double ground = golem.getY();
        helper.onEachTick(() -> {
            top[0] = Math.max(top[0], golem.getY());
            if (Sneezing.isBusy(golem)) busy[0]++;
        });
        helper.runAfterDelay(40, () -> {
            check(top[0] > ground + 0.5, "폴짝 뛰어오름 " + (top[0] - ground));
            check(busy[0] >= 10, "손이 멈춤 " + busy[0]);
        });
        helper.runAfterDelay(140, () -> {
            clouds(helper).forEach(PollenCloud::discard);
            busy[0] = 0;
        });
        helper.runAfterDelay(240, () -> {
            check(Sneezing.left(golem) == 0 && !Sneezing.isBusy(golem), "세 번 하고 그침");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_hard_chloris_ember", timeoutTicks = 200)
    public static void emberBurstsOnlyWithFire(GameTestHelper helper) {
        HardChloris chloris = chloris(helper);
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, new BlockPos(3, 2, 4));
        PollenCloud.release(helper.getLevel(), at(helper, new BlockPos(3, 2, 3)), Powder.EMBER, chloris);
        PollenCloud.release(helper.getLevel(), at(helper, new BlockPos(5, 2, 3)), Powder.EMBER, chloris);
        float full = chloris.getMaxHealth();
        helper.runAfterDelay(20, () -> {
            near(golem.getHealth(), 1000, "불이 없으면 괜찮음");
            near(clouds(helper).size(), 2, "구름 둘");
            golem.setRemainingFireTicks(40);
            golem.setSharedFlagOnFire(true);
        });
        helper.runAfterDelay(30, () -> {
            check(golem.getHealth() < 996, "불이 붙으면 터짐 " + golem.getHealth());
            check(chloris.getHealth() < full - 5, "클로리스도 함께 다침 " + chloris.getHealth());
            check(clouds(helper).isEmpty(), "옆 구름까지 이어서 터짐");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_hard_chloris_mirage", timeoutTicks = 400)
    public static void mirageLooksLikeThreeAndPops(GameTestHelper helper) {
        HardChloris chloris = chloris(helper);
        BlockPos high = field(helper, Blocks.GRASS_BLOCK);
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, THERE);
        golem.moveTo(Vec3.atBottomCenterOf(high));
        chloris.moveTo(Vec3.atBottomCenterOf(high.north(5)));
        // 갓 켜진 세계는 새로 부른 몹이 몇 틱 뒤에야 움직인다.
        helper.runAfterDelay(20, () -> PollenCloud.release(helper.getLevel(), golem.position(), Powder.MIRAGE, chloris));
        helper.runAfterDelay(30, () -> {
            List<ChlorisMirage> fakes = helper.getLevel().getEntitiesOfClass(ChlorisMirage.class, chloris.getBoundingBox().inflate(24));
            near(fakes.size(), 2, "가짜 둘");
            for (ChlorisMirage fake : fakes) near(Math.round(fake.distanceTo(golem)), 5, "상대 둘레에 섬");
            chloris.start(Action.WHIP);
            helper.runAfterDelay(2, () -> {
                check(fakes.stream().allMatch(fake -> fake.action() == Action.WHIP), "진짜를 따라 함");
                check(fakes.get(0).hurt(DamageSource.mobAttack(golem), 1) && fakes.get(0).isRemoved(), "때리면 사라짐");
                check(helper.getLevel().getEntitiesOfClass(PollenCloud.class, fakes.get(0).getBoundingBox().inflate(1)).size() == 1, "그 자리에서 가루가 터짐");
                check(!fakes.get(1).isRemoved(), "다른 가짜는 그대로");
            });
            helper.runAfterDelay(210, () -> {
                check(fakes.get(1).isRemoved(), "10초 뒤 사라짐");
                chloris.discard();
                field(helper, Blocks.AIR);
                helper.succeed();
            });
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_hard_chloris_drain", timeoutTicks = 300)
    public static void witheredDrainsPlants(GameTestHelper helper) {
        HardChloris chloris = chloris(helper);
        chloris.goalSelector.removeAllGoals();
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, THERE);
        helper.runAfterDelay(3, () -> chloris.hurt(DamageSource.mobAttack(golem), 100000));
        helper.runAfterDelay(136, () -> {
            chloris.seeds().forEach(ChlorisSeed::discard);
            chloris.setHealth(100);
            for (BlockPos pos : List.of(new BlockPos(0, 2, 0), new BlockPos(6, 2, 0), new BlockPos(0, 2, 3), new BlockPos(6, 2, 3))) seed(helper, chloris, Plant.TREE, pos, false);
            chloris.readyAll();
            chloris.setTarget(golem);
        });
        helper.runAfterDelay(139, () -> check(chloris.action() == Action.DRAIN, "식물이 셋 이상이면 빨아들임 " + chloris.action()));
        helper.runAfterDelay(195, () -> {
            check(chloris.getHealth() >= 130, "그만큼 회복 " + chloris.getHealth());
            check(chloris.seeds().size() <= 1, "식물이 시듦 " + chloris.seeds().size());
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_hard_chloris_pouch", timeoutTicks = 1600)
    public static void throwsEveryPowder(GameTestHelper helper) {
        HardChloris chloris = chloris(helper);
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, THERE);
        List<Powder> thrown = new ArrayList<>();
        helper.onEachTick(() -> {
            chloris.setTarget(golem);
            if (chloris.action() != Action.POWDER) chloris.start(Action.POWDER);
            for (PollenPouch pouch : helper.getLevel().getEntitiesOfClass(PollenPouch.class, area(helper).inflate(16))) {
                if (!thrown.isEmpty()) check(thrown.get(thrown.size() - 1) != pouch.powder(), "같은 가루를 이어서 안 던짐");
                thrown.add(pouch.powder());
                pouch.discard();
            }
            if (thrown.containsAll(List.of(Powder.values()))) helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_hard_chloris_dodge", timeoutTicks = 200)
    public static void stepAsideFromWalkingPlant(GameTestHelper helper) {
        HardChloris chloris = chloris(helper);
        LivingEntity golem = dummy(helper, EntityType.VILLAGER, new BlockPos(3, 2, 6));
        ChlorisSeed vine = seed(helper, chloris, Plant.VINE, new BlockPos(3, 2, 4), false);
        vine.grow();
        int[] struck = {-1};
        helper.onEachTick(() -> {
            int age = vine.tickCount - vine.moodStart();
            if (struck[0] < 0 && vine.mood() == ChlorisSeed.Mood.ACT && age == Plant.VINE.strikeAt - 3) {
                golem.moveTo(at(helper, new BlockPos(0, 2, 6)));
                struck[0] = vine.tickCount + 3;
            }
            if (struck[0] < 0) return;
            check(!vine.isHolding(), "비켜서면 안 잡힘");
            if (vine.tickCount > struck[0] + 10) helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_hard_chloris_pillar", timeoutTicks = 400)
    public static void treeRaisesPillars(GameTestHelper helper) {
        HardChloris chloris = chloris(helper);
        BlockPos high = field(helper, Blocks.GRASS_BLOCK);
        chloris.moveTo(Vec3.atBottomCenterOf(high.offset(-8, 0, -8)));
        LivingEntity golem = dummy(helper, EntityType.VILLAGER, THERE);
        golem.moveTo(Vec3.atBottomCenterOf(high));
        ChlorisSeed tree = chloris.dropSeed(Vec3.atBottomCenterOf(high.north(6)));
        tree.plant(chloris, Plant.TREE, 30);
        tree.harden(false);
        tree.grow();
        double ground = golem.getY();
        double[] top = {ground};
        int[] pillars = {0};
        helper.onEachTick(() -> {
            top[0] = Math.max(top[0], golem.getY());
            pillars[0] = Math.max(pillars[0], pillars(helper, golem).size());
        });
        helper.runAfterDelay(80, () -> {
            near(pillars[0], 6, "발밑 하나와 담 다섯");
            check(top[0] > ground + 2, "기둥이 들어 올림 " + (top[0] - ground));
            check(golem.getHealth() < golem.getMaxHealth(), "솟는 기둥에 다침");
            tree.discard();
            pillars(helper, golem).get(0).hurt(DamageSource.playerAttack(helper.makeMockPlayer()), 20);
        });
        helper.runAfterDelay(82, () -> check(pillars(helper, golem).size() == 5, "때리면 부서짐"));
        helper.runAfterDelay(190, () -> {
            check(pillars(helper, golem).isEmpty(), "도로 들어감");
            chloris.discard();
            field(helper, Blocks.AIR);
            helper.succeed();
        });
    }

    private static List<ChlorisPillar> pillars(GameTestHelper helper, LivingEntity golem) {
        return helper.getLevel().getEntitiesOfClass(ChlorisPillar.class, golem.getBoundingBox().inflate(9));
    }

    @GameTest(template = FLOOR, batch = "levelzombies_hard_chloris_crowd", timeoutTicks = 100)
    public static void onlySoManyWalkAtOnce(GameTestHelper helper) {
        HardChloris chloris = chloris(helper);
        for (int i = 0; i < 12; i++) seed(helper, chloris, Plant.SUN, new BlockPos(i % 4 * 2, 2, 2 + i / 4 * 2), false).wake();
        near(chloris.seeds().stream().filter(seed -> seed.stage() != Stage.SLEEP).count(), ChlorisSeed.MAX_WALKERS, "깨어난 식물");
        helper.succeed();
    }

    @GameTest(template = FLOOR, batch = "levelzombies_hard_chloris_gown", timeoutTicks = 400)
    public static void gownThrowsArrowsBack(GameTestHelper helper) {
        HardChloris chloris = chloris(helper);
        chloris.goalSelector.removeAllGoals();
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, new BlockPos(3, 2, 6));
        float[] full = {0};
        helper.runAfterDelay(5, () -> {
            full[0] = chloris.getHealth();
            chloris.readyGown();
            chloris.setTarget(golem);
        });
        helper.runAfterDelay(8, () -> {
            check(chloris.isGowned(), "드레스를 두름");
            Arrow arrow = new Arrow(helper.getLevel(), golem);
            arrow.setPos(golem.position().add(0, 1.4, -1.2));
            arrow.setBaseDamage(4);
            arrow.shoot(0, 0, -1, 1.5F, 0);
            helper.getLevel().addFreshEntity(arrow);
        });
        helper.runAfterDelay(35, () -> {
            near(chloris.getHealth(), full[0], "화살에 안 다침");
            float lost = golem.getMaxHealth() - golem.getHealth();
            check(lost >= 2 && lost <= 4, "절반의 피해로 되돌아옴 " + lost);
            chloris.invulnerableTime = 0;
            check(chloris.hurt(DamageSource.mobAttack(golem), 5), "가까이서 때리면 다침");
        });
        helper.runAfterDelay(180, () -> {
            check(!chloris.isGowned(), "8초 뒤 벗음");
            int before = chloris.gownCooldown();
            check(before > 500, "재사용 대기 " + before);
            HardChloris.onDamage(new LivingDamageEvent(helper.makeMockPlayer(), DamageSource.mobAttack(chloris), 3));
            near(chloris.gownCooldown(), before - 40, "맞힐 때마다 2초 빨라짐");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_hard_chloris_ring", timeoutTicks = 200)
    public static void unbrokenBudSendsRootsAllAround(GameTestHelper helper) {
        HardChloris chloris = chloris(helper);
        chloris.goalSelector.removeAllGoals();
        BlockPos high = field(helper, Blocks.GRASS_BLOCK);
        chloris.moveTo(Vec3.atBottomCenterOf(high));
        LivingEntity near = dummy(helper, EntityType.VILLAGER, THERE), back = dummy(helper, EntityType.VILLAGER, THERE), far = dummy(helper, EntityType.VILLAGER, THERE);
        near.moveTo(Vec3.atBottomCenterOf(high.south(3)));
        back.moveTo(Vec3.atBottomCenterOf(high.north(6)));
        far.moveTo(Vec3.atBottomCenterOf(high.east(9)));
        helper.runAfterDelay(3, () -> chloris.start(Action.BURST));
        helper.runAfterDelay(8, () -> check(near.getHealth() == near.getMaxHealth(), "꽃이 솟기 전에는 괜찮음"));
        helper.runAfterDelay(40, () -> {
            near(near.getMaxHealth() - near.getHealth(), 9, "앞의 피해");
            near(back.getMaxHealth() - back.getHealth(), 9, "뒤의 피해");
            near(far.getHealth(), far.getMaxHealth(), "일곱 칸 밖은 괜찮음");
            chloris.seeds().forEach(ChlorisSeed::discard);
            chloris.discard();
            field(helper, Blocks.AIR);
            helper.succeed();
        });
    }
}
