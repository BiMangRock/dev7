package levelzombies.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import levelzombies.LevelZombies;
import levelzombies.gametest.MedusaTests.Tester;
import levelzombies.mob.GardenStatue;
import levelzombies.mob.GardenStatue.Fate;
import levelzombies.mob.GardenStatue.Person;
import levelzombies.mob.GardenStatue.State;
import levelzombies.mob.HardMedusa;
import levelzombies.mob.HeadSnake;
import levelzombies.mob.Medusa;
import levelzombies.mob.ModMobs;
import levelzombies.mob.Petrify;
import levelzombies.mob.StoneSoldier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static levelzombies.gametest.HighTests.dummy;
import static levelzombies.gametest.MedusaTests.HERE;
import static levelzombies.gametest.MedusaTests.THERE;
import static levelzombies.gametest.MedusaTests.clean;
import static levelzombies.gametest.MedusaTests.gaze;
import static levelzombies.gametest.MedusaTests.join;
import static levelzombies.gametest.MedusaTests.leave;
import static levelzombies.gametest.ZombieTests.FLOOR;
import static levelzombies.gametest.ZombieTests.area;
import static levelzombies.gametest.ZombieTests.check;
import static levelzombies.gametest.ZombieTests.near;

/** 하드 메두사, 석상 정원, 돌 병사, 메두사의 눈물 */
@GameTestHolder(LevelZombies.ID)
@PrefixGameTestTemplate(false)
public class HardMedusaTests {
    private static final BlockPos BETWEEN = new BlockPos(3, 2, 3);

    /** 남쪽(+Z)을 보고 제자리에 서 있는 하드 메두사 */
    private static HardMedusa medusa(GameTestHelper helper) {
        clean(helper);
        HardMedusa medusa = helper.spawn(ModMobs.HARD_MEDUSA.get(), HERE);
        medusa.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        medusa.setYRot(0);
        medusa.yBodyRot = 0;
        medusa.yHeadRot = 0;
        medusa.targetSelector.removeAllGoals(goal -> true);
        return medusa;
    }

    private static GardenStatue statue(GameTestHelper helper, BlockPos pos, Person person, Fate fate) {
        GardenStatue statue = helper.spawn(ModMobs.GARDEN_STATUE.get(), pos);
        CompoundTag tag = new CompoundTag();
        statue.addAdditionalSaveData(tag);
        tag.putInt("Person", person.ordinal());
        tag.putInt("Fate", fate.ordinal());
        statue.readAdditionalSaveData(tag);
        return statue;
    }

    private static LivingEntity golem(GameTestHelper helper, BlockPos pos) {
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, pos);
        golem.setYRot(180);
        golem.yHeadRot = 180;
        return golem;
    }

    // ---- 석상 정원 ----

    private static long count(List<GardenStatue> statues, Fate fate) {
        return statues.stream().filter(statue -> statue.fate() == fate).count();
    }

    @GameTest(template = FLOOR, batch = "levelzombies_garden_plant", timeoutTicks = 400)
    public static void gardenGrowsWithMedusa(GameTestHelper helper) {
        clean(helper);
        ServerLevel level = helper.getLevel();
        // 산보다 높은 하늘에 넓은 땅을 띄우고, 그 땅의 청크를 모두 불러온다.
        BlockPos center = helper.absolutePos(HERE).atY(200);
        forceChunks(level, center, true);
        List<BlockPos> ground = BlockPos.betweenClosedStream(center.offset(-15, -1, -15), center.offset(15, -1, 15)).map(BlockPos::immutable).toList();
        helper.startSequence().thenWaitUntil(() -> check(ground.stream().allMatch(level::isPositionEntityTicking), "청크를 불러오는 중")).thenExecute(() -> {
            ground.forEach(pos -> level.setBlock(pos, Blocks.GRASS_BLOCK.defaultBlockState(), 2));
            try {
                checkGarden(level, center, false);
                checkGarden(level, center, true);
            } finally {
                level.getEntitiesOfClass(LivingEntity.class, new AABB(center).inflate(30)).forEach(LivingEntity::discard);
                ground.forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2));
                forceChunks(level, center, false);
            }
        }).thenSucceed();
    }

    private static void forceChunks(ServerLevel level, BlockPos center, boolean on) {
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) level.setChunkForced((center.getX() >> 4) + x, (center.getZ() >> 4) + z, on);
    }

    private static void checkGarden(ServerLevel level, BlockPos center, boolean hard) {
        Medusa medusa = (hard ? ModMobs.HARD_MEDUSA.get() : ModMobs.MEDUSA.get()).spawn(level, center, MobSpawnType.COMMAND);
        AABB around = medusa.getBoundingBox().inflate(20);
        List<GardenStatue> statues = level.getEntitiesOfClass(GardenStatue.class, around);
        near(count(statues, Fate.ALIVE), hard ? 1 : 2, "풀어 줄 수 있는 석상");
        near(count(statues, Fate.OLD), hard ? 0 : 3, "부서지는 석상");
        near(count(statues, Fate.SOLID), hard ? 8 : 0, "깰 수 없는 석상");
        List<StoneSoldier> soldiers = level.getEntitiesOfClass(StoneSoldier.class, around, soldier -> !soldier.isAwake());
        near(soldiers.size(), hard ? 3 : 0, "석상인 척하는 돌 병사");
        check(statues.stream().anyMatch(statue -> statue.person() == Person.GROOM && statue.fate() != Fate.ALIVE), "약혼자는 늘 있음");
        check(medusa.action() == (hard ? Medusa.Action.RISE : Medusa.Action.NONE), "하드는 솟아오름");
        medusa.discard();
        soldiers.forEach(StoneSoldier::discard);
        check(level.getEntitiesOfClass(GardenStatue.class, around).isEmpty(), "싸우지 않고 사라지면 정원도 사라짐");
    }

    @GameTest(template = FLOOR, batch = "levelzombies_garden_mine", timeoutTicks = 400)
    public static void fiveCarefulHitsDecideFate(GameTestHelper helper) {
        clean(helper);
        GardenStatue alive = statue(helper, new BlockPos(1, 2, 1), Person.VETERAN, Fate.ALIVE);
        GardenStatue old = statue(helper, new BlockPos(3, 2, 1), Person.GROOM, Fate.OLD);
        GardenStatue solid = statue(helper, new BlockPos(5, 2, 1), Person.HUNTER, Fate.SOLID);
        Tester player = join(helper, alive, false);
        alive.skipAttackInteraction(player);
        near(alive.hits(), 0, "맨손으로는 안 됨");
        ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
        player.setItemInHand(InteractionHand.MAIN_HAND, pickaxe);
        for (int i = 0; i < 5; i++) {
            helper.runAfterDelay(1 + i * 11, () -> {
                for (GardenStatue statue : List.of(alive, old, solid)) {
                    statue.skipAttackInteraction(player);
                    // 바로 이어서 때린 것은 세지 않는다.
                    statue.skipAttackInteraction(player);
                }
            });
        }
        helper.runAfterDelay(40, () -> near(alive.hits(), 4, "한 번에 한 번만 셈"));
        helper.runAfterDelay(47, () -> {
            check(alive.state() == State.FREEING, "풀려남 " + alive.state());
            check(old.state() == State.CRUMBLING, "부서짐 " + old.state());
            check(solid.state() == State.STANDING && solid.hits() == 0, "깰 수 없음");
            near(pickaxe.getDamageValue(), 10, "곡괭이가 닳음");
            check(!alive.hurt(player.damageSources().playerAttack(player), 100), "공격으로는 안 다침");
        });
        helper.runAfterDelay(200, () -> {
            check(alive.state() == State.FREED, "이야기를 마침 " + alive.state());
            check(drops(helper, Items.EXPERIENCE_BOTTLE), "선물");
            check(old.state() == State.RELIC, "유품이 남음 " + old.state());
            old.interact(player, InteractionHand.MAIN_HAND);
            check(old.isRemoved() && drops(helper, Items.DIAMOND) && drops(helper, Items.PAPER), "유품과 쪽지");
            leave(player);
            helper.succeed();
        });
    }

    private static boolean drops(GameTestHelper helper, Item item) {
        return !helper.getLevel().getEntitiesOfClass(ItemEntity.class, area(helper), drop -> drop.getItem().is(item)).isEmpty();
    }

    @GameTest(template = FLOOR, batch = "levelzombies_garden_cover", timeoutTicks = 200)
    public static void statueBlocksGaze(GameTestHelper helper) {
        HardMedusa medusa = medusa(helper);
        // 어른 키인 상대여야 석상 뒤에 숨는다.
        LivingEntity villager = dummy(helper, EntityType.VILLAGER, THERE);
        villager.setYRot(180);
        villager.yHeadRot = 180;
        GardenStatue statue = statue(helper, new BlockPos(3, 2, 4), Person.HUNTER, Fate.SOLID);
        gaze(medusa, villager);
        helper.runAfterDelay(30, () -> {
            near(Petrify.amount(villager), 0, "석상 뒤는 안전함");
            statue.discard();
        });
        helper.runAfterDelay(40, () -> {
            check(Petrify.amount(villager) > 0, "석상이 없으면 굳음");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_garden_soldier", timeoutTicks = 200)
    public static void soldierWakesWhenMined(GameTestHelper helper) {
        clean(helper);
        StoneSoldier soldier = helper.spawn(ModMobs.STONE_SOLDIER.get(), HERE);
        CompoundTag tag = new CompoundTag();
        soldier.addAdditionalSaveData(tag);
        tag.putBoolean("Sleeping", true);
        soldier.readAdditionalSaveData(tag);
        LivingEntity golem = golem(helper, BETWEEN);
        helper.runAfterDelay(20, () -> {
            check(!soldier.isAwake(), "가만히 있음");
            soldier.hurt(golem.damageSources().mobAttack(golem), 5);
            check(soldier.action() == StoneSoldier.Action.WAKE, "눈을 뜸");
            near(soldier.getHealth(), 40, "석상일 때는 안 다침");
        });
        helper.runAfterDelay(140, () -> {
            check(golem.getHealth() < golem.getMaxHealth(), "덤빔");
            helper.succeed();
        });
    }

    /** 동작이 없는 뼈를 움직이면 게임이 꺼진다. */
    @GameTest(template = FLOOR)
    public static void clipsMoveOnlyExistingBones(GameTestHelper helper) throws IOException {
        for (String name : List.of("medusa", "medusa_hard_a", "medusa_hard_b", "medusa_hard_c", "medusa_egg", "stone_pillar", "stone_spear", "head_snake", "statue_hunter", "statue_bride", "statue_veteran", "statue_groom", "relic",
                "stone_soldier", "stone_golem", "stone_boar", "medusa_tear")) {
            try (InputStream file = LevelZombies.class.getResourceAsStream("/assets/levelzombies/mob_models/" + name + ".json")) {
                JsonObject model = JsonParser.parseReader(new InputStreamReader(file, StandardCharsets.UTF_8)).getAsJsonObject();
                Set<String> bones = new HashSet<>();
                model.getAsJsonArray("groups").forEach(group -> bones.add(group.getAsJsonObject().get("name").getAsString()));
                model.getAsJsonObject("anim").entrySet().forEach(clip -> clip.getValue().getAsJsonObject().getAsJsonObject("tracks").keySet()
                        .forEach(bone -> check(bones.contains(bone), name + " " + clip.getKey() + "의 뼈 " + bone)));
            }
        }
        helper.succeed();
    }

    // ---- 석화 ----

    @GameTest(template = FLOOR, batch = "levelzombies_hard_stone", timeoutTicks = 200)
    public static void statueLosesFortyPercentTwice(GameTestHelper helper) {
        HardMedusa medusa = medusa(helper);
        LivingEntity golem = golem(helper, THERE);
        gaze(medusa, golem);
        helper.runAfterDelay(41, () -> {
            check(Petrify.isStatue(golem), "석상이 됨");
            float full = golem.getMaxHealth();
            HeadSnake snake = ModMobs.HEAD_SNAKE.get().create(helper.getLevel());
            golem.hurt(snake.damageSources().mobAttack(snake), 1);
            near(golem.getHealth(), full * 0.9, "뱀은 10%");
            golem.invulnerableTime = 0;
            golem.hurt(medusa.damageSources().mobAttack(medusa), 1);
            near(golem.getHealth(), full * 0.5, "한 대에 40%");
            check(Petrify.isStatue(golem), "한 대로는 안 풀림");
            golem.invulnerableTime = 0;
            golem.hurt(medusa.damageSources().mobAttack(medusa), 1);
            near(golem.getHealth(), full * 0.1, "두 대에 80%");
            check(!Petrify.isStatue(golem), "두 대째에 깨지며 풀림");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_hard_rise", timeoutTicks = 200)
    public static void petrifiedMobRisesAsSoldier(GameTestHelper helper) {
        HardMedusa medusa = medusa(helper);
        LivingEntity golem = golem(helper, THERE);
        gaze(medusa, golem);
        helper.runAfterDelay(90, () -> {
            check(golem.isRemoved(), "몸은 사라짐");
            List<StoneSoldier> risen = helper.getLevel().getEntitiesOfClass(StoneSoldier.class, area(helper));
            near(risen.size(), 1, "돌 병사");
            check(risen.get(0).shape() == StoneSoldier.Shape.GOLEM, "골렘 모양");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_hard_shut", timeoutTicks = 200)
    public static void closedEyesFoolShield(GameTestHelper helper) {
        HardMedusa medusa = medusa(helper);
        Tester player = join(helper, medusa, false);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
        player.startUsingItem(InteractionHand.OFF_HAND);
        player.blocking = true;
        medusa.setTarget(player);
        medusa.start(Medusa.Action.SHUT);
        helper.runAfterDelay(20, () -> check(!player.getCooldowns().isOnCooldown(Items.SHIELD), "내릴 시간을 줌"));
        helper.runAfterDelay(30, () -> {
            check(player.getCooldowns().isOnCooldown(Items.SHIELD), "방패만 굳음");
            check(medusa.action() == Medusa.Action.SHUT, "메두사는 안 굳음");
            player.blocking = false;
        });
        helper.runAfterDelay(84, () -> {
            check(medusa.action() == Medusa.Action.GAZE_READY, "곧 진짜 시선 " + medusa.action());
            medusa.start(Medusa.Action.GAZE);
            player.blocking = true;
        });
        helper.runAfterDelay(92, () -> {
            check(medusa.action() == Medusa.Action.STONED, "뜬 눈은 반사됨 " + medusa.action());
            leave(player);
            helper.succeed();
        });
    }

    // ---- 머리의 뱀 ----

    @GameTest(template = FLOOR, batch = "levelzombies_hard_snakes", timeoutTicks = 400)
    public static void snakesFallOffAndHeadGoesBare(GameTestHelper helper) {
        HardMedusa medusa = medusa(helper);
        near(medusa.hairCount(), 12, "처음에는 열두 마리");
        medusa.setHealth(medusa.getMaxHealth() * 0.85F);
        helper.runAfterDelay(24, () -> {
            near(medusa.headSnakes().size(), 3, "세 마리가 떨어짐");
            near(medusa.hairCount(), 9, "머리에는 아홉");
        });
        helper.runAfterDelay(60, () -> {
            check(medusa.headSnakes().size() == 3 && medusa.headSnakes().get(0).getMaxHealth() == 30, "계속 살아 있음");
            medusa.headSnakes().forEach(snake -> snake.hurt(snake.damageSources().generic(), 100));
        });
        helper.runAfterDelay(70, () -> {
            check(medusa.action() == Medusa.Action.BALD, "머리를 감쌈 " + medusa.action());
            near(medusa.hairCount(), 0, "머리가 빔");
            float before = medusa.getHealth();
            medusa.hurt(medusa.damageSources().generic(), 10);
            near(before - medusa.getHealth(), 20, "두 배로 아픔");
        });
        helper.runAfterDelay(175, () -> {
            near(medusa.hairCount(), 12, "다시 자람");
            check(medusa.action() != Medusa.Action.BALD, "한 번만");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_hard_owner", timeoutTicks = 200)
    public static void snakesDieWithMedusa(GameTestHelper helper) {
        HardMedusa medusa = medusa(helper);
        medusa.setHealth(medusa.getMaxHealth() * 0.85F);
        helper.runAfterDelay(24, () -> {
            check(!medusa.headSnakes().isEmpty(), "떨어짐");
            medusa.hurt(medusa.damageSources().fellOutOfWorld(), 100000);
        });
        helper.runAfterDelay(100, () -> {
            check(helper.getLevel().getEntitiesOfClass(HeadSnake.class, area(helper).inflate(16)).isEmpty(), "함께 시듦");
            helper.succeed();
        });
    }

    // ---- 눈물 ----

    @GameTest(template = FLOOR, batch = "levelzombies_hard_tear", timeoutTicks = 200)
    public static void tearCallsHardMedusaInSwamp(GameTestHelper helper) {
        clean(helper);
        ServerLevel level = helper.getLevel();
        BlockPos center = helper.absolutePos(BETWEEN);
        Map<BlockPos, BlockState> before = new HashMap<>();
        BlockPos.betweenClosedStream(center.offset(-1, 0, -1), center.offset(1, 0, 1)).map(BlockPos::immutable).forEach(pos -> {
            before.put(pos, level.getBlockState(pos));
            level.setBlock(pos, Blocks.WATER.defaultBlockState(), 2);
        });
        Holder<Biome> old = level.getBiome(center);
        MedusaTests.paint(level, center, level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME).getHolderOrThrow(Biomes.DESERT));
        Vec3 place = Vec3.atCenterOf(center);
        ItemEntity tear = new ItemEntity(level, place.x, place.y, place.z, new ItemStack(ModMobs.MEDUSA_TEAR.get()), 0, 0, 0);
        level.addFreshEntity(tear);
        helper.runAfterDelay(60, () -> {
            check(tear.isAlive(), "늪이 아니면 그대로");
            MedusaTests.paint(level, center, level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME).getHolderOrThrow(Biomes.SWAMP));
        });
        helper.runAfterDelay(110, () -> {
            MedusaTests.paint(level, center, old);
            before.forEach((pos, state) -> level.setBlock(pos, state, 2));
            int called = level.getEntitiesOfClass(HardMedusa.class, area(helper).inflate(4)).size();
            clean(helper);
            check(!tear.isAlive(), "눈물은 사라짐");
            near(called, 1, "하드 메두사가 솟아오름");
            helper.succeed();
        });
    }
}
