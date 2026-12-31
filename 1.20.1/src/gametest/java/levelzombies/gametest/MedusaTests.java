package levelzombies.gametest;

import com.mojang.authlib.GameProfile;
import levelzombies.LevelZombies;
import levelzombies.dawn.DawnPriest;
import levelzombies.data.Kind;
import levelzombies.data.ZombieData;
import levelzombies.jack.Jack;
import levelzombies.mob.Chloris;
import levelzombies.mob.HardChloris;
import levelzombies.mob.HardMedusa;
import levelzombies.mob.HeadSnake;
import levelzombies.mob.Medusa;
import levelzombies.mob.MedusaSpawner;
import levelzombies.mob.ModMobs;
import levelzombies.mob.Petrify;
import levelzombies.mob.SmallSnake;
import levelzombies.mob.SnakeMove;
import levelzombies.mob.SnakeStage;
import levelzombies.mob.Statue;
import levelzombies.mob.StoneSoldier;
import levelzombies.mob.VenomEffect;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.UUID;

import static levelzombies.gametest.HighTests.dummy;
import static levelzombies.gametest.ZombieTests.FLOOR;
import static levelzombies.gametest.ZombieTests.area;
import static levelzombies.gametest.ZombieTests.check;
import static levelzombies.gametest.ZombieTests.near;

/** 메두사와 작은 뱀. 시선이 옆 시험장까지 닿으므로 하나씩 따로 돌린다. */
@GameTestHolder(LevelZombies.ID)
@PrefixGameTestTemplate(false)
public class MedusaTests {
    static final BlockPos HERE = new BlockPos(3, 2, 1);
    static final BlockPos THERE = new BlockPos(3, 2, 5);
    private static final List<String> LORDS = List.of("three_headed_zombie", "corpse_spider", "bone_giant", "king_of_dead", "lord_mutant");

    static void clean(GameTestHelper helper) {
        // 앞 시험이 틀려서 남은 플레이어도 내보낸다.
        List.copyOf(helper.getLevel().players()).stream().filter(player -> player instanceof FakePlayer)
                .forEach(player -> helper.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED));
        helper.getLevel().getEntitiesOfClass(LivingEntity.class, area(helper).inflate(80), entity -> !(entity instanceof Player))
                .forEach(LivingEntity::discard);
    }

    /** 남쪽(+Z)을 보고 제자리에 서 있는 메두사 */
    static Medusa medusa(GameTestHelper helper) {
        clean(helper);
        Medusa medusa = helper.spawn(ModMobs.MEDUSA.get(), HERE);
        medusa.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        medusa.setYRot(0);
        medusa.yBodyRot = 0;
        medusa.yHeadRot = 0;
        // 노리는 상대는 시험마다 직접 정한다. 가짜 플레이어는 다치지 않아서 스스로는 노리지 않는다.
        medusa.targetSelector.removeAllGoals(goal -> true);
        medusa.setPersistenceRequired();
        return medusa;
    }

    static final class Tester extends FakePlayer {
        boolean blocking;

        private Tester(ServerLevel level) {
            super(level, new GameProfile(UUID.randomUUID(), "tester"));
        }

        /** FakePlayer는 늘 원점에 있다고 답한다. */
        @Override
        public Vec3 position() {
            return new Vec3(getX(), getY(), getZ());
        }

        @Override
        public BlockPos blockPosition() {
            return BlockPos.containing(getX(), getY(), getZ());
        }

        @Override
        public boolean isBlocking() {
            return blocking;
        }
    }

    static Tester join(GameTestHelper helper, Entity lookAt, boolean away) {
        Tester player = new Tester(helper.getLevel());
        player.setGameMode(GameType.SURVIVAL);
        Vec3 place = Vec3.atBottomCenterOf(helper.absolutePos(THERE));
        Vec3 gap = lookAt.position().subtract(place);
        float yaw = (float) Math.toDegrees(Math.atan2(-gap.x, gap.z)) + (away ? 180 : 0);
        player.moveTo(place.x, place.y, place.z, yaw, 0);
        player.yHeadRot = yaw;
        helper.getLevel().addNewPlayer(player);
        return player;
    }

    static void leave(Tester player) {
        player.serverLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
    }

    /** 준비는 건너뛰고 시선부터 */
    static void gaze(Medusa medusa, LivingEntity target) {
        medusa.setTarget(target);
        medusa.start(Medusa.Action.GAZE);
    }

    @GameTest(template = FLOOR, batch = "levelzombies_medusa_stone", timeoutTicks = 200)
    public static void gazeTurnsLookingMobToStone(GameTestHelper helper) {
        Medusa medusa = medusa(helper);
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, THERE);
        golem.setYRot(180);
        golem.yHeadRot = 180;
        gaze(medusa, golem);
        helper.runAfterDelay(16, () -> check(Petrify.amount(golem) >= 30 && !Petrify.isStatue(golem), "차츰 쌓임 " + Petrify.amount(golem)));
        helper.runAfterDelay(42, () -> {
            check(Petrify.isStatue(golem), "석상이 됨 " + Petrify.amount(golem));
            golem.hurt(golem.damageSources().generic(), 10);
            near(golem.getMaxHealth() - golem.getHealth(), 13, "굳은 동안은 30% 더 아픔");
        });
        helper.runAfterDelay(70, () -> {
            golem.invulnerableTime = 0;
            float before = golem.getHealth();
            golem.hurt(golem.damageSources().generic(), 10);
            near(before - golem.getHealth(), 15, "마지막에 강하게 맞으면 깨짐");
            check(!Petrify.isStatue(golem), "깨지면 풀림");
            Petrify.gain(golem, 100);
            near(Petrify.amount(golem), 0, "8초 동안 다시 안 굳음");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_medusa_look", timeoutTicks = 200)
    public static void lookingAwayIsSafe(GameTestHelper helper) {
        Medusa medusa = medusa(helper);
        Tester player = join(helper, medusa, true);
        gaze(medusa, player);
        helper.runAfterDelay(48, () -> {
            near(Petrify.amount(player), 0, "고개를 돌리면 안 쌓임");
            float yaw = player.getYRot() + 180;
            player.setYRot(yaw);
            player.yHeadRot = yaw;
            gaze(medusa, player);
        });
        helper.runAfterDelay(68, () -> {
            check(Petrify.amount(player) >= 30, "바라보면 쌓임 " + Petrify.amount(player));
            leave(player);
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_medusa_shield", timeoutTicks = 200)
    public static void shieldReflectsOnceThenHalves(GameTestHelper helper) {
        Medusa medusa = medusa(helper);
        Tester player = join(helper, medusa, false);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
        player.startUsingItem(InteractionHand.OFF_HAND);
        player.blocking = true;
        gaze(medusa, player);
        helper.runAfterDelay(8, () -> {
            check(medusa.action() == Medusa.Action.STONED, "메두사가 굳음");
            near(Petrify.amount(player), 0, "막은 사람은 안 굳음");
            check(player.getCooldowns().isOnCooldown(Items.SHIELD), "방패를 못 씀");
            near(player.getOffhandItem().getDamageValue(), 20, "방패가 닳음");
            gaze(medusa, player);
        });
        helper.runAfterDelay(30, () -> {
            check(medusa.action() == Medusa.Action.GAZE, "15초 동안 다시 반사 안 됨");
            check(Petrify.amount(player) >= 20 && Petrify.amount(player) <= 35, "절반만 쌓임 " + Petrify.amount(player));
            leave(player);
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_medusa_venom", timeoutTicks = 200)
    public static void venomStacksAndMilkCures(GameTestHelper helper) {
        Medusa medusa = medusa(helper);
        medusa.setHealth(medusa.getMaxHealth() * 0.35F);
        near(medusa.awakeSnakes(), 9, "아홉 마리 깨어남");
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, new BlockPos(3, 2, 3));
        medusa.setTarget(golem);
        for (int i = 0; i < 3; i++) helper.runAfterDelay(1 + i * 15, () -> medusa.start(Medusa.Action.BITE));
        helper.runAfterDelay(7, () -> near(VenomEffect.stacks(golem), 2, "한 번에 2중첩"));
        helper.runAfterDelay(44, () -> {
            near(VenomEffect.stacks(golem), 5, "최대 5중첩");
            // 그동안 할퀴어서 쌓인 만큼은 빼고 본다.
            float before = Petrify.amount(golem);
            Petrify.gain(golem, 2);
            near(Petrify.amount(golem) - before, 3, "독이 있으면 빨리 굳음");
            golem.curePotionEffects(new ItemStack(Items.MILK_BUCKET));
            near(VenomEffect.stacks(golem), 0, "우유로 풀림");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_medusa_molt", timeoutTicks = 200)
    public static void moltsOnceBelowThirtyPercent(GameTestHelper helper) {
        Medusa medusa = medusa(helper);
        medusa.setTarget(dummy(helper, EntityType.IRON_GOLEM, THERE));
        Vec3 start = medusa.position();
        medusa.setHealth(medusa.getMaxHealth() * 0.29F);
        helper.runAfterDelay(5, () -> {
            float health = medusa.getHealth();
            medusa.hurt(medusa.damageSources().generic(), 50);
            near(medusa.getHealth(), health, "빠져나가는 동안은 안 다침");
        });
        helper.runAfterDelay(45, () -> {
            near(helper.getLevel().getEntitiesOfClass(Statue.class, area(helper).inflate(8)).size(), 1, "껍질이 남음");
            check(medusa.position().distanceTo(start) >= 3, "뒤로 빠짐 " + medusa.position().distanceTo(start));
            check(medusa.action() != Medusa.Action.MOLT, "한 번만");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_medusa_snakes", timeoutTicks = 300)
    public static void snakesBindUntilKilled(GameTestHelper helper) {
        Medusa medusa = medusa(helper);
        LivingEntity villager = dummy(helper, EntityType.VILLAGER, THERE);
        medusa.setTarget(villager);
        medusa.start(Medusa.Action.RELEASE);
        helper.runAfterDelay(25, () -> near(medusa.snakes().size(), 3, "뱀 세 마리"));
        helper.runAfterDelay(26, () -> {
            List<SmallSnake> snakes = medusa.snakes();
            snakes.forEach(snake -> snake.setAge(SnakeStage.COBRA.age));
            snakes.get(0).force(SnakeMove.COIL, villager);
        });
        helper.runAfterDelay(80, () -> {
            SmallSnake cobra = medusa.snakes().stream().filter(SmallSnake::isCoiled).findFirst().orElse(null);
            check(cobra != null, "코브라가 휘감음");
            cobra.hurt(cobra.damageSources().generic(), 9);
        });
        helper.runAfterDelay(83, () -> {
            check(medusa.snakes().stream().noneMatch(SmallSnake::isCoiled), "세게 맞으면 풀림");
            near(medusa.snakes().size(), 3, "세 마리 그대로");
            medusa.discard();
        });
        helper.runAfterDelay(125, () -> {
            check(helper.getLevel().getEntitiesOfClass(SmallSnake.class, area(helper).inflate(16), LivingEntity::isAlive).isEmpty(), "메두사가 없으면 사라짐");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_medusa_kill")
    public static void killedMobBecomesStatue(GameTestHelper helper) {
        Medusa medusa = medusa(helper);
        LivingEntity villager = dummy(helper, EntityType.VILLAGER, THERE);
        villager.hurt(medusa.damageSources().mobAttack(medusa), 10000);
        helper.runAfterDelay(3, () -> {
            List<Statue> statues = helper.getLevel().getEntitiesOfClass(Statue.class, area(helper));
            near(statues.size(), 1, "석상");
            check(statues.get(0).shape() == EntityType.VILLAGER && villager.isRemoved(), "주민 모양이고 시체는 없음");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_eggs")
    public static void everyEggSpawnsItsMob(GameTestHelper helper) {
        clean(helper);
        Tester player = new Tester(helper.getLevel());
        List<Item> eggs = ForgeRegistries.ITEMS.getValues().stream().filter(item -> ForgeRegistries.ITEMS.getKey(item).toString().matches(LevelZombies.ID + ":.*_spawn_egg")).toList();
        near(eggs.size(), 6 + 10 + 8 + 7, "알의 수");
        for (Item egg : eggs) {
            String id = ForgeRegistries.ITEMS.getKey(egg).getPath().replace("_spawn_egg", "");
            check(LevelZombies.class.getClassLoader().getResource("assets/levelzombies/textures/item/" + id + "_spawn_egg.png") != null, "그림 " + id);
            BlockPos floor = helper.absolutePos(new BlockPos(3, 1, 3));
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(egg));
            egg.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(floor), Direction.UP, floor, false)));
            List<Zombie> zombies = helper.getLevel().getEntitiesOfClass(Zombie.class, area(helper), Zombie::isAlive);
            if (id.equals("medusa")) near(helper.getLevel().getEntitiesOfClass(Medusa.class, area(helper)).size(), 1, id);
            else if (id.equals("jack") || id.equals("jack_hard")) near(helper.getLevel().getEntitiesOfClass(Jack.class, area(helper)).size(), 1, id);
            else if (id.equals("dawn_priest")) near(helper.getLevel().getEntitiesOfClass(DawnPriest.class, area(helper).inflate(16)).size(), 1, id);
            else if (id.equals("chloris")) near(helper.getLevel().getEntitiesOfClass(Chloris.class, area(helper)).size(), 1, id);
            else if (id.equals("chloris_hard")) near(helper.getLevel().getEntitiesOfClass(HardChloris.class, area(helper)).size(), 1, id);
            else if (id.equals("medusa_hard")) near(helper.getLevel().getEntitiesOfClass(HardMedusa.class, area(helper)).size(), 1, id);
            else if (id.equals("head_snake")) near(helper.getLevel().getEntitiesOfClass(HeadSnake.class, area(helper)).size(), 1, id);
            else if (id.equals("stone_soldier")) check(helper.getLevel().getEntitiesOfClass(StoneSoldier.class, area(helper)).stream().anyMatch(StoneSoldier::isAwake), id);
            else if (id.equals("small_snake")) near(helper.getLevel().getEntitiesOfClass(SmallSnake.class, area(helper)).size(), 1, id);
            // 망자의 군주는 둘레에 부른 좀비들이 모인 뒤에 나온다.
            else if (LORDS.contains(id)) check(helper.getLevel().getEntitiesOfClass(Zombie.class, area(helper).inflate(8), Zombie::isAlive).size() >= 3, id);
            else {
                check(!zombies.isEmpty(), id);
                ZombieData data = ZombieData.get(zombies.get(0));
                if (id.startsWith("zombie_grade_")) check(data.grade() == id.charAt(id.length() - 1) - '0' && data.kind() == Kind.NORMAL, id);
                else check(data.kind().id().equals(id) && data.grade() >= data.kind().minGrade(), id);
            }
            clean(helper);
        }
        helper.succeed();
    }

    @GameTest(template = FLOOR, batch = "levelzombies_medusa_spawn")
    public static void appearsOnlyInSwampAndAlone(GameTestHelper helper) {
        clean(helper);
        ServerLevel level = helper.getLevel();
        BlockPos center = helper.absolutePos(HERE);
        Holder<Biome> old = level.getBiome(center);
        // 시험 세계의 땅은 매번 달라서 원래 늪일 수도 있다.
        paint(level, center, level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME).getHolderOrThrow(Biomes.DESERT));
        check(!MedusaSpawner.spawnNear(level, center), "늪이 아니면 안 나타남");
        paint(level, center, level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME).getHolderOrThrow(Biomes.SWAMP));
        // 시험장은 바다 밑이라서 물 위에 땅을 깐다.
        List<BlockPos> ground = BlockPos.betweenClosedStream(center.offset(-42, 0, -42), center.offset(42, 0, 42))
                .map(pos -> new BlockPos(pos.getX(), level.getSeaLevel() - 1, pos.getZ())).filter(level::isLoaded).toList();
        ground.forEach(pos -> level.setBlock(pos, Blocks.GRASS_BLOCK.defaultBlockState(), 2));
        boolean first = MedusaSpawner.spawnNear(level, center);
        // 새로 부른 몹은 다음 틱부터 세어진다.
        helper.runAfterDelay(2, () -> {
            boolean second = MedusaSpawner.spawnNear(level, center);
            paint(level, center, old);
            ground.forEach(pos -> level.setBlock(pos, Blocks.WATER.defaultBlockState(), 2));
            clean(helper);
            check(first, "늪에는 나타남");
            check(!second, "한 마리만");
            helper.succeed();
        });
    }

    static void paint(ServerLevel level, BlockPos center, Holder<Biome> biome) {
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) level.getChunk((center.getX() >> 4) + x, (center.getZ() >> 4) + z).fillBiomesFromNoise((a, b, c, sampler) -> biome, null);
        }
    }
}
