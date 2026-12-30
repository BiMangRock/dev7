package levelzombies.gametest;

import levelzombies.LevelZombies;
import levelzombies.mob.Chloris;
import levelzombies.mob.Chloris.Action;
import levelzombies.mob.Chloris.Temper;
import levelzombies.mob.ChlorisSeed;
import levelzombies.mob.ChlorisSeed.Plant;
import levelzombies.mob.HardChloris;
import levelzombies.mob.ModMobs;
import levelzombies.scroll.ScrollItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static levelzombies.gametest.HardChlorisTests.field;
import static levelzombies.gametest.HighTests.dummy;
import static levelzombies.gametest.ZombieTests.FLOOR;
import static levelzombies.gametest.ZombieTests.check;
import static levelzombies.gametest.ZombieTests.near;

/** 클로리스의 화가 쌓이고, 광폭화하고, 꽃으로 풀리는 규칙. 하나씩 따로 돌린다. */
@GameTestHolder(LevelZombies.ID)
@PrefixGameTestTemplate(false)
public class RageTests {
    private static final BlockPos HERE = new BlockPos(3, 2, 3);
    /** “살인자!!!”를 다 외치기까지 */
    private static final int ROARED = 100;
    /** 서로 3칸 넘게 떨어진 다섯 자리 */
    private static final int[][] SPOTS = {{-6, 0}, {6, 0}, {0, 6}, {-5, -6}, {5, -6}};

    /** 넓은 풀밭 가운데에 깨어 있는 이지 클로리스 */
    private static Chloris easy(GameTestHelper helper) {
        BlockPos middle = field(helper, Blocks.GRASS_BLOCK);
        Chloris chloris = helper.spawn(ModMobs.CHLORIS.get(), HERE);
        chloris.moveTo(Vec3.atBottomCenterOf(middle));
        still(chloris);
        return chloris;
    }

    private static void still(Chloris chloris) {
        chloris.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        chloris.targetSelector.removeAllGoals(goal -> true);
        chloris.goalSelector.removeAllGoals(goal -> true);
        chloris.setPersistenceRequired();
        chloris.start(Action.NONE);
    }

    private static ChlorisSeed plant(Chloris chloris, Plant plant, double x, double z) {
        ChlorisSeed seed = ModMobs.CHLORIS_SEED.get().create(chloris.level());
        seed.moveTo(chloris.position().add(x, 0, z));
        seed.plant(chloris, plant, 20);
        chloris.level().addFreshEntity(seed);
        return seed;
    }

    /** 다 자란 식물 count그루를 player가 죽인다. */
    private static void kill(Chloris chloris, Player player, int count) {
        for (int i = 0; i < count; i++) {
            ChlorisSeed seed = plant(chloris, Plant.POISON, 4, i % 5 - 2);
            seed.grow();
            seed.hurt(player.damageSources().playerAttack(player), 1000);
            check(!seed.isAlive(), "식물을 죽임");
        }
    }

    /** 가져온 꽃을 땅에 놓는다. */
    private static void put(Chloris chloris, Player player, BlockPos pos, Block flower) {
        chloris.level().setBlockAndUpdate(pos, flower.defaultBlockState());
        ForgeEventFactory.onBlockPlace(player, BlockSnapshot.create(chloris.level().dimension(), chloris.level(), pos), Direction.UP);
    }

    private static BlockPos spot(BlockPos middle, int index) {
        return middle.offset(SPOTS[index][0], 0, SPOTS[index][1]);
    }

    private static void finish(GameTestHelper helper, Chloris chloris) {
        chloris.discard();
        field(helper, Blocks.AIR);
        helper.succeed();
    }

    @GameTest(template = FLOOR, batch = "levelzombies_rage_easy", timeoutTicks = 200)
    public static void killingPlantsEnragesHer(GameTestHelper helper) {
        Chloris chloris = easy(helper);
        Player player = helper.makeMockPlayer();
        helper.runAfterDelay(3, () -> {
            plant(chloris, Plant.POISON, 4, 0).hurt(player.damageSources().playerAttack(player), 1000);
            ChlorisSeed burnt = plant(chloris, Plant.POISON, 4, 0);
            burnt.grow();
            burnt.hurt(burnt.damageSources().fellOutOfWorld(), 1000);
            kill(chloris, player, 4);
            check(chloris.temper() == Temper.CALM, "네 그루까지는 평소, 자라기 전의 씨앗과 저절로 죽은 것은 세지 않음");
            kill(chloris, player, 1);
            check(chloris.temper() == Temper.ANGRY, "다섯 그루에 화남");
            chloris.start(Action.GUARD);
            near(chloris.petals(), 6, "화나면 꽃잎 여섯 장");
            chloris.start(Action.NONE);
            kill(chloris, player, 5);
        });
        helper.runAfterDelay(6, () -> {
            check(chloris.action() == Action.MURDER, "열 그루에 외침 " + chloris.action());
            chloris.invulnerableTime = 0;
            check(!chloris.hurt(player.damageSources().playerAttack(player), 10), "외치는 동안은 안 다침");
        });
        helper.runAfterDelay(6 + ROARED, () -> {
            check(chloris.isRaging() && chloris.isFlying(), "광폭화해서 난다");
            chloris.start(Action.STAGGER);
            check(chloris.action() == Action.NONE, "기절하지 않음 " + chloris.action());
            chloris.start(Action.GUARD);
            near(chloris.petals(), 8, "광폭화하면 꽃잎 여덟 장");
            check(!chloris.isAirborne(), "웅크리는 동안은 땅에 있음");
            CompoundTag saved = new CompoundTag();
            chloris.addAdditionalSaveData(saved);
            Chloris loaded = ModMobs.CHLORIS.get().create(helper.getLevel());
            loaded.readAdditionalSaveData(saved);
            check(loaded.isRaging(), "저장해도 광폭화한 채");
            check(ScrollTests.flowers(helper, chloris, player).equals(List.of(ScrollItems.BLOOD_FLOWER.get())), "광폭화한 채로 이기면 핏빛 꽃");
            finish(helper, chloris);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_rage_hard", timeoutTicks = 200)
    public static void hardBearsFifteen(GameTestHelper helper) {
        BlockPos middle = field(helper, Blocks.GRASS_BLOCK);
        HardChloris chloris = helper.spawn(ModMobs.HARD_CHLORIS.get(), HERE);
        chloris.moveTo(Vec3.atBottomCenterOf(middle));
        still(chloris);
        CompoundTag tag = new CompoundTag();
        chloris.addAdditionalSaveData(tag);
        tag.putBoolean("Withered", true);
        chloris.readAdditionalSaveData(tag);
        still(chloris);
        Player player = helper.makeMockPlayer();
        helper.runAfterDelay(3, () -> {
            near(chloris.duration(Action.CHARGE), 3 * 29 + 1, "평소에는 세 번 돌진");
            kill(chloris, player, 14);
            check(chloris.temper() == Temper.ANGRY, "열네 그루에는 아직 화남 " + chloris.temper());
            near(chloris.duration(Action.CHARGE), 4 * 29 + 1, "화나면 네 번 돌진");
            kill(chloris, player, 1);
        });
        helper.runAfterDelay(6, () -> check(chloris.action() == Action.MURDER, "열다섯 그루에 외침 " + chloris.action()));
        helper.runAfterDelay(6 + ROARED, () -> {
            check(chloris.isRaging(), "광폭화함");
            near(chloris.duration(Action.CHARGE), 5 * 29 + 1, "광폭화하면 다섯 번 돌진");
            finish(helper, chloris);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_rage_calm", timeoutTicks = 400)
    public static void fiveFlowersCalmHer(GameTestHelper helper) {
        Chloris chloris = easy(helper);
        BlockPos middle = chloris.blockPosition();
        Player player = helper.makeMockPlayer();
        // 싸울 상대가 없으면 10초 뒤 저절로 풀리므로, 보이지 않는 땅 밑에 상대를 둔다.
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, HERE);
        golem.moveTo(chloris.position().add(0, -8, 0));
        golem.setNoGravity(true);
        helper.onEachTick(() -> {
            chloris.setTarget(golem);
            if (chloris.isFlying()) chloris.setPos(middle.getX() + 0.5, chloris.getY(), middle.getZ() + 0.5);
        });
        helper.runAfterDelay(3, () -> kill(chloris, player, 10));
        int from = 6 + ROARED;
        helper.runAfterDelay(from, () -> {
            check(chloris.isRaging(), "광폭화함");
            for (int i = 0; i < 4; i++) put(chloris, player, spot(middle, i), Blocks.POPPY);
            // 다른 꽃과 너무 가까우면 세지 않는다.
            put(chloris, player, spot(middle, 0).south(2), Blocks.DANDELION);
        });
        helper.runAfterDelay(from + 65, () -> {
            check(chloris.isRaging(), "네 송이로는 안 풀림");
            put(chloris, player, spot(middle, 4), Blocks.CORNFLOWER);
        });
        helper.runAfterDelay(from + 95, () -> check(chloris.isRaging(), "뿌리내리는 데 3초 걸림"));
        helper.runAfterDelay(from + 130, () -> {
            check(chloris.temper() == Temper.CALM && !chloris.isFlying(), "다섯 송이가 뿌리내리면 풀림 " + chloris.temper());
            for (int i = 0; i < 5; i++) check(chloris.level().isEmptyBlock(spot(middle, i)), "심은 꽃은 사라짐");
            check(ScrollTests.flowers(helper, chloris, player).equals(List.of(ScrollItems.MERCY_FLOWER.get())), "잠재우고 이기면 용서의 꽃");
            golem.discard();
            finish(helper, chloris);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_rage_dive", timeoutTicks = 500)
    public static void ragingShootsFromTheAirThenDives(GameTestHelper helper) {
        Chloris chloris = easy(helper);
        Player player = helper.makeMockPlayer();
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, HERE);
        golem.moveTo(chloris.position().add(0, 0, 6));
        boolean[] seen = new boolean[3];
        helper.runAfterDelay(3, () -> kill(chloris, player, 10));
        helper.onEachTick(() -> {
            if (!chloris.isRaging() || chloris.action() == Action.MURDER) return;
            chloris.setTarget(golem);
            golem.setHealth(golem.getMaxHealth());
            if (chloris.isAirborne()) seen[0] = true;
            // 내려오는 방법은 내리꽂기와 꽃길 돌진 둘이고, 꽃길 돌진은 땅 가까이를 스쳐 지나간다.
            if (chloris.action() == Action.DASH) seen[1] = seen[2] = true;
            else if (chloris.action() == Action.DIVE) seen[1] = true;
            else if (seen[1] && !chloris.isAirborne()) seen[2] = true;
            check(chloris.action() != Action.STAGGER && chloris.action() != Action.TIRED, "지치지 않음");
        });
        helper.runAfterDelay(480, () -> {
            check(seen[0], "날면서 싸움");
            check(seen[1], "열 초쯤 뒤 내려옴");
            check(seen[2], "내려와서 공격함");
            golem.discard();
            finish(helper, chloris);
        });
    }
}
