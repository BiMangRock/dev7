package levelzombies.gametest;

import levelzombies.LevelZombies;
import levelzombies.ability.CrowdControl;
import levelzombies.data.StoneLand;
import levelzombies.mob.LongStone;
import levelzombies.mob.Medusa;
import levelzombies.mob.ModMobs;
import levelzombies.mob.OldStatue;
import levelzombies.mob.Petrify;
import levelzombies.mob.SmallSnake;
import levelzombies.mob.SnakeMove;
import levelzombies.mob.SnakeStage;
import levelzombies.mob.StoneBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static levelzombies.gametest.HighTests.dummy;
import static levelzombies.gametest.MedusaTests.HERE;
import static levelzombies.gametest.MedusaTests.THERE;
import static levelzombies.gametest.MedusaTests.clean;
import static levelzombies.gametest.MedusaTests.join;
import static levelzombies.gametest.MedusaTests.medusa;
import static levelzombies.gametest.ZombieTests.FLOOR;
import static levelzombies.gametest.ZombieTests.area;
import static levelzombies.gametest.ZombieTests.check;
import static levelzombies.gametest.ZombieTests.near;

/** 자라는 뱀과 오래 굳는 석화. 서로 멀리까지 닿으므로 하나씩 따로 돌린다. */
@GameTestHolder(LevelZombies.ID)
@PrefixGameTestTemplate(false)
public class SnakeTests {
    private static SmallSnake snake(GameTestHelper helper, BlockPos pos, SnakeStage stage) {
        SmallSnake snake = helper.spawn(ModMobs.SNAKE.get(), pos);
        snake.targetSelector.removeAllGoals(goal -> true);
        snake.setPersistenceRequired();
        snake.setAge(stage.age);
        return snake;
    }

    private static SmallSnake still(GameTestHelper helper, BlockPos pos, SnakeStage stage) {
        SmallSnake snake = snake(helper, pos, stage);
        snake.setNoAi(true);
        return snake;
    }

    private static Zombie zombie(GameTestHelper helper) {
        Zombie zombie = (Zombie) dummy(helper, EntityType.ZOMBIE, THERE);
        zombie.setNoAi(false);
        zombie.setBaby(false);
        return zombie;
    }

    @GameTest(template = FLOOR, batch = "levelzombies_snake_grow")
    public static void growsThroughFourStages(GameTestHelper helper) {
        clean(helper);
        SmallSnake snake = still(helper, HERE, SnakeStage.BABY);
        float[] health = new float[4];
        for (SnakeStage stage : SnakeStage.values()) {
            snake.setAge(stage.age);
            check(snake.stage() == stage, stage + "로 자람 " + snake.stage());
            health[stage.ordinal()] = snake.getMaxHealth();
            near(snake.getHealth(), snake.getMaxHealth(), "자라면 체력도 참");
        }
        check(health[0] < health[1] && health[1] < health[2] && health[2] < health[3], "점점 튼튼해짐");
        SmallSnake second = still(helper, THERE, SnakeStage.COBRA);
        second.setAge(SnakeStage.GIANT.age + 100);
        check(second.stage() == SnakeStage.COBRA, "거대 뱀은 한 마리만");
        snake.discard();
        second.setAge(SnakeStage.GIANT.age + 100);
        check(second.stage() == SnakeStage.GIANT, "자리가 나면 자람");
        helper.succeed();
    }

    @GameTest(template = FLOOR, batch = "levelzombies_snake_revenge")
    public static void turnsOnWhoeverHitsIt(GameTestHelper helper) {
        clean(helper);
        SmallSnake snake = still(helper, HERE, SnakeStage.VIPER);
        LivingEntity villager = dummy(helper, EntityType.VILLAGER, THERE);
        LivingEntity zombie = dummy(helper, EntityType.ZOMBIE, THERE);
        SmallSnake friend = still(helper, THERE, SnakeStage.BABY);
        snake.setTarget(villager);
        snake.hurt(zombie.damageSources().mobAttack(zombie), 1);
        check(snake.getTarget() == zombie, "때린 적과 싸움");
        snake.invulnerableTime = 0;
        snake.hurt(friend.damageSources().mobAttack(friend), 1);
        check(snake.getTarget() == zombie, "같은 편과는 안 싸움");
        helper.succeed();
    }

    @GameTest(template = FLOOR, batch = "levelzombies_snake_bond", timeoutTicks = 320)
    public static void nearbyDeathMakesSnakesFaster(GameTestHelper helper) {
        clean(helper);
        SmallSnake snake = still(helper, HERE, SnakeStage.COBRA);
        still(helper, THERE, SnakeStage.BABY).kill();
        still(helper, THERE, SnakeStage.BABY).kill();
        near(snake.bond(), 2, "동료애가 쌓임");
        helper.runAfterDelay(22, () -> check(snake.rage() >= 2, "코브라는 광폭해짐 " + snake.rage()));
        helper.runAfterDelay(230, () -> {
            near(snake.bond(), 0, "10초 뒤에 풀림");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_snake_drip")
    public static void stalactiteStunsOnlyBelowIt(GameTestHelper helper) {
        clean(helper);
        SmallSnake snake = still(helper, HERE, SnakeStage.GIANT);
        LivingEntity under = dummy(helper, EntityType.VILLAGER, THERE);
        LivingEntity away = dummy(helper, EntityType.VILLAGER, new BlockPos(0, 2, 1));
        snake.dropStalactite(under.position());
        helper.runAfterDelay(8, () -> near(under.getHealth(), 1000, "표시가 먼저 뜸"));
        boolean[] stunned = new boolean[1];
        helper.onEachTick(() -> stunned[0] |= CrowdControl.isStunned(under));
        helper.runAfterDelay(60, () -> {
            check(under.getHealth() < 1000 && stunned[0], "맞으면 다치고 기절함");
            near(away.getHealth(), 1000, "떨어진 곳은 멀쩡함");
            check(!CrowdControl.isStunned(under), "1초 뒤에 풀림");
            check(!CrowdControl.stun(under, 20), "바로 또 기절하지는 않음");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_snake_sweep")
    public static void sweepMissesWhoeverJumps(GameTestHelper helper) {
        clean(helper);
        SmallSnake snake = snake(helper, new BlockPos(3, 2, 3), SnakeStage.GIANT);
        LivingEntity low = dummy(helper, EntityType.VILLAGER, new BlockPos(6, 2, 3));
        LivingEntity high = dummy(helper, EntityType.VILLAGER, new BlockPos(0, 2, 3));
        high.setNoGravity(true);
        high.moveTo(high.getX(), high.getY() + 1.1, high.getZ());
        snake.force(SnakeMove.SWEEP, low);
        helper.runAfterDelay(46, () -> {
            check(low.getHealth() < 1000, "서 있으면 맞음");
            near(high.getHealth(), 1000, "뛰면 피함");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_snake_wall")
    public static void wallStopsTheTail(GameTestHelper helper) {
        clean(helper);
        SmallSnake snake = snake(helper, new BlockPos(3, 2, 3), SnakeStage.GIANT);
        LivingEntity open = dummy(helper, EntityType.VILLAGER, new BlockPos(0, 2, 3));
        LivingEntity hidden = dummy(helper, EntityType.VILLAGER, new BlockPos(6, 2, 3));
        for (int z = 1; z < 6; z++) for (int y = 2; y < 5; y++) helper.setBlock(new BlockPos(5, y, z), Blocks.STONE);
        snake.force(SnakeMove.SWEEP, open);
        helper.runAfterDelay(46, () -> {
            check(open.getHealth() < 1000, "트인 쪽은 맞음");
            near(hidden.getHealth(), 1000, "벽 뒤는 안 맞음");
            helper.succeed();
        });
    }

    /** 가둔 주민과 밖의 거대 뱀. 왼쪽 아래 칸은 상자다. */
    private static LivingEntity hide(GameTestHelper helper, Block block) {
        clean(helper);
        LivingEntity villager = dummy(helper, EntityType.VILLAGER, new BlockPos(3, 2, 5));
        for (BlockPos pos : BlockPos.betweenClosed(1, 2, 3, 5, 5, 6)) {
            if (pos.getX() == 1 || pos.getX() == 5 || pos.getZ() == 3 || pos.getZ() == 6 || pos.getY() == 5) helper.setBlock(pos, block);
        }
        helper.setBlock(new BlockPos(2, 2, 3), Blocks.CHEST);
        SmallSnake snake = snake(helper, new BlockPos(3, 2, 1), SnakeStage.GIANT);
        snake.setTarget(villager);
        return villager;
    }

    @GameTest(template = FLOOR, batch = "levelzombies_snake_ram", timeoutTicks = 300)
    public static void giantBreaksIntoHouse(GameTestHelper helper) {
        LivingEntity villager = hide(helper, Blocks.OAK_PLANKS);
        helper.runAfterDelay(20, () -> check(helper.getBlockState(new BlockPos(3, 2, 3)).is(Blocks.OAK_PLANKS), "바로 부수지는 않음"));
        helper.succeedWhen(() -> {
            check(BlockPos.betweenClosedStream(1, 2, 3, 5, 4, 6).anyMatch(pos -> helper.getBlockState(pos).isAir() && (pos.getX() == 1 || pos.getX() == 5 || pos.getZ() == 3 || pos.getZ() == 6)), "벽이 뚫림");
            check(helper.getBlockState(new BlockPos(2, 2, 3)).is(Blocks.CHEST), "상자는 그대로");
            check(villager.getHealth() < 1000, "안에 있던 상대가 맞음");
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_snake_obsidian", timeoutTicks = 200)
    public static void giantCannotBreakObsidian(GameTestHelper helper) {
        hide(helper, Blocks.OBSIDIAN);
        helper.runAfterDelay(160, () -> {
            check(helper.getBlockState(new BlockPos(3, 2, 3)).is(Blocks.OBSIDIAN) && helper.getBlockState(new BlockPos(1, 3, 4)).is(Blocks.OBSIDIAN), "흑요석은 못 부숨");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_snake_burrow")
    public static void growsOnlyWhereItFits(GameTestHelper helper) {
        clean(helper);
        for (BlockPos pos : BlockPos.betweenClosed(1, 2, 1, 5, 4, 5)) helper.setBlock(pos, Blocks.STONE);
        BlockPos hole = new BlockPos(3, 2, 3);
        helper.setBlock(hole, Blocks.AIR);
        SmallSnake snake = snake(helper, hole, SnakeStage.BABY);
        snake.setAge(SnakeStage.COBRA.age - 3);
        helper.runAfterDelay(20, () -> {
            check(snake.stage() == SnakeStage.VIPER, "좁은 굴에서는 안 자람 " + snake.stage());
            for (BlockPos pos : BlockPos.betweenClosed(1, 2, 1, 5, 4, 5)) helper.setBlock(pos, Blocks.AIR);
        });
        helper.runAfterDelay(30, () -> {
            check(snake.stage() == SnakeStage.COBRA, "트이면 자람 " + snake.stage());
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_snake_swim", timeoutTicks = 200)
    public static void swimsAfterItsPrey(GameTestHelper helper) {
        clean(helper);
        for (BlockPos pos : BlockPos.betweenClosed(0, 2, 0, 6, 3, 6)) {
            boolean edge = pos.getX() == 0 || pos.getX() == 6 || pos.getZ() == 0 || pos.getZ() == 6;
            helper.setBlock(pos, edge || pos.getZ() == 1 || pos.getZ() == 5 ? Blocks.STONE : Blocks.WATER);
        }
        SmallSnake snake = snake(helper, new BlockPos(3, 4, 1), SnakeStage.VIPER);
        LivingEntity villager = dummy(helper, EntityType.VILLAGER, new BlockPos(3, 4, 5));
        snake.moveTo(snake.getX(), snake.getY() - 1, snake.getZ() + 1);
        snake.setTarget(villager);
        helper.succeedWhen(() -> check(villager.getHealth() < 1000, "헤엄쳐 와서 묾"));
    }

    // ---- 석화 ----

    @GameTest(template = FLOOR, batch = "levelzombies_stone_gaze", timeoutTicks = 200)
    public static void gazeFreezesMonstersInPlace(GameTestHelper helper) {
        Medusa medusa = medusa(helper);
        Zombie zombie = zombie(helper);
        medusa.start(Medusa.Action.GAZE);
        helper.runAfterDelay(25, () -> {
            check(LongStone.is(zombie), "굳음");
            check(LongStone.age(zombie) < 25, "막 굳음");
            Vec3 place = zombie.position();
            zombie.hurt(zombie.damageSources().generic(), 1);
            check(LongStone.is(zombie), "주인 없는 피해로는 안 깨짐");
            zombie.hurt(medusa.damageSources().mobAttack(medusa), 1);
            check(!LongStone.is(zombie) && zombie.position().equals(place), "3초 안에 맞으면 풀림");
            Petrify.gain(zombie, 100, medusa);
            check(!LongStone.is(zombie), "잠시는 다시 안 굳음");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_stone_hard", timeoutTicks = 200)
    public static void hardStoneNeedsPickaxe(GameTestHelper helper) {
        Medusa medusa = medusa(helper);
        Zombie zombie = zombie(helper);
        Petrify.gain(zombie, 100, medusa);
        LongStone.setAge(zombie, LongStone.HARD_TICKS);
        var player = join(helper, zombie, false);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
        check(!zombie.hurt(player.damageSources().playerAttack(player), 20), "칼은 튕김");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
        zombie.hurt(player.damageSources().playerAttack(player), 20);
        check(zombie.getHealth() <= 960, "곡괭이는 더 세게 " + zombie.getHealth());
        zombie.invulnerableTime = 0;
        zombie.hurt(player.damageSources().playerAttack(player), 10000);
        helper.runAfterDelay(3, () -> {
            check(zombie.isRemoved(), "쓰러지지 않고 부서짐");
            player.discard();
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_stone_free", timeoutTicks = 100)
    public static void stoneBreaksWhenMedusaIsGone(GameTestHelper helper) {
        Medusa medusa = medusa(helper);
        Zombie zombie = zombie(helper);
        Petrify.gain(zombie, 100, medusa);
        check(LongStone.is(zombie), "굳음");
        medusa.discard();
        helper.runAfterDelay(25, () -> {
            check(!LongStone.is(zombie) && zombie.isAlive(), "풀려남");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_stone_old", timeoutTicks = 100)
    public static void oldStoneBecomesStatueToCarry(GameTestHelper helper) {
        Medusa medusa = medusa(helper);
        Zombie zombie = zombie(helper);
        zombie.setBaby(true);
        Petrify.gain(zombie, 100, medusa);
        LongStone.setAge(zombie, LongStone.OLD_TICKS - 1);
        helper.runAfterDelay(3, () -> {
            List<OldStatue> statues = helper.getLevel().getEntitiesOfClass(OldStatue.class, area(helper));
            near(statues.size(), 1, "석상");
            check(zombie.isRemoved() && statues.get(0).type() == EntityType.ZOMBIE, "좀비 석상");
            check(statues.get(0).shape().getCompound("Looks").getBoolean("IsBaby"), "아기 모습 그대로");
            CompoundTag saved = statues.get(0).saveWithoutId(new CompoundTag());
            OldStatue loaded = ModMobs.OLD_STATUE.get().create(helper.getLevel());
            loaded.load(saved);
            check(loaded.type() == EntityType.ZOMBIE && statues.get(0).getType().canSerialize(), "저장됨");
            medusa.discard();
        });
        for (int i = 0; i < 3; i++) helper.runAfterDelay(10 + i * 8, () -> {
            OldStatue statue = helper.getLevel().getEntitiesOfClass(OldStatue.class, area(helper)).get(0);
            var player = join(helper, statue, false);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
            statue.skipAttackInteraction(player);
            player.discard();
        });
        helper.runAfterDelay(30, () -> {
            check(helper.getLevel().getEntitiesOfClass(OldStatue.class, area(helper)).isEmpty(), "세 번에 캐짐");
            ItemStack stack = helper.getLevel().getEntitiesOfClass(ItemEntity.class, area(helper)).stream().map(ItemEntity::getItem)
                    .filter(item -> item.is(ModMobs.OLD_STATUE_ITEM.get())).findFirst().orElse(ItemStack.EMPTY).copy();
            check(!stack.isEmpty(), "석상 아이템");
            BlockPos floor = helper.absolutePos(new BlockPos(3, 1, 3));
            var player = join(helper, medusa, false);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(floor), Direction.UP, floor, false)));
            player.discard();
            near(helper.getLevel().getEntitiesOfClass(OldStatue.class, area(helper)).size(), 1, "다시 세움");
            clean(helper);
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_stone_land", timeoutTicks = 400)
    public static void landTurnsToStoneAndBack(GameTestHelper helper) {
        Medusa medusa = medusa(helper);
        ServerLevel level = helper.getLevel();
        BlockState leaf = Blocks.OAK_LEAVES.defaultBlockState();
        BlockPos grass = new BlockPos(3, 1, 3), flower = grass.above(), wheat = new BlockPos(2, 2, 3), planks = new BlockPos(4, 1, 3), log = new BlockPos(3, 2, 5), mined = new BlockPos(2, 1, 4);
        // 하나씩 놓으면 서로 반응해서 떨어지므로 조용히 놓는다.
        put(helper, grass, Blocks.GRASS_BLOCK.defaultBlockState());
        put(helper, mined, Blocks.DIRT.defaultBlockState());
        put(helper, flower, Blocks.POPPY.defaultBlockState());
        put(helper, wheat, Blocks.WHEAT.defaultBlockState());
        put(helper, planks, Blocks.OAK_PLANKS.defaultBlockState());
        for (int i = 0; i < 3; i++) put(helper, log.above(i), Blocks.OAK_LOG.defaultBlockState());
        for (Direction side : Direction.Plane.HORIZONTAL) for (int i = 1; i < 3; i++) put(helper, log.above(i).relative(side), leaf.setValue(LeavesBlock.DISTANCE, 1));
        medusa.start(Medusa.Action.GAZE);
        helper.runAfterDelay(55, () -> {
            BlockState ground = helper.getBlockState(grass);
            check(!ground.is(Blocks.GRASS_BLOCK) && !ground.isAir(), "땅이 돌이 됨");
            check(helper.getBlockState(flower).is(StoneBlocks.PLANT.get()), "꽃이 돌이 됨");
            check(helper.getBlockState(wheat).is(Blocks.WHEAT), "농작물은 그대로");
            check(helper.getBlockState(planks).is(Blocks.OAK_PLANKS), "지은 것은 그대로");
            check(helper.getBlockState(log.above(2)).is(StoneBlocks.LOG.get()), "나무가 꼭대기까지 돌이 됨");
            check(helper.getBlockState(log.above(2).north()).is(StoneBlocks.LEAVES.get()), "잎도");
            StoneLand loaded = StoneLand.load(StoneLand.get(level).save(new CompoundTag()));
            near(loaded.size(), StoneLand.get(level).size(), "저장됨");
            put(helper, mined, Blocks.GOLD_BLOCK.defaultBlockState());
            medusa.kill();
        });
        helper.runAfterDelay(240, () -> {
            check(helper.getBlockState(grass).is(Blocks.GRASS_BLOCK) && helper.getBlockState(flower).is(Blocks.POPPY), "땅과 꽃이 돌아옴");
            check(helper.getBlockState(log.above(2)).is(Blocks.OAK_LOG) && helper.getBlockState(log.above(2).north()).is(Blocks.OAK_LEAVES), "나무가 돌아옴");
            check(helper.getBlockState(mined).is(Blocks.GOLD_BLOCK), "새로 놓은 블록은 안 건드림");
            near(StoneLand.get(level).size(), 0, "남은 것이 없음");
            helper.succeed();
        });
    }

    private static void put(GameTestHelper helper, BlockPos pos, BlockState state) {
        helper.getLevel().setBlock(helper.absolutePos(pos), state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }
}
