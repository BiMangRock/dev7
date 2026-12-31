package levelzombies.gametest;

import com.mojang.authlib.GameProfile;
import levelzombies.LevelZombies;
import levelzombies.ability.CrowdControl;
import levelzombies.ability.Fishing;
import levelzombies.ability.Treasure;
import levelzombies.data.Kind;
import levelzombies.data.ZombieData;
import levelzombies.growth.Growth;
import levelzombies.myth.MythItems;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

import static levelzombies.gametest.HighTests.dummy;
import static levelzombies.gametest.KindTests.born;
import static levelzombies.gametest.ZombieTests.FLOOR;
import static levelzombies.gametest.ZombieTests.area;
import static levelzombies.gametest.ZombieTests.check;
import static levelzombies.gametest.ZombieTests.give;
import static levelzombies.gametest.ZombieTests.near;

/** 낚시꾼과 보물 좀비. 바늘이 옆 시험장에 닿지 않게 하나씩 따로 돌린다. */
@GameTestHolder(LevelZombies.ID)
@PrefixGameTestTemplate(false)
public class FisherTreasureTests {
    private static final BlockPos CORNER = new BlockPos(1, 2, 1);
    private static final BlockPos FAR = new BlockPos(5, 2, 5);

    private static Zombie fisher(GameTestHelper helper, int lv, LivingEntity target) {
        // 낮이면 햇빛에 타 죽는다.
        helper.getLevel().setDayTime(18000);
        Zombie zombie = born(helper, Kind.FISHER, 3, CORNER);
        give(zombie, Fishing.FISHING, lv);
        zombie.setNoAi(false);
        zombie.targetSelector.removeAllGoals();
        zombie.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        zombie.setTarget(target);
        return zombie;
    }

    private static FakePlayer join(GameTestHelper helper) {
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "angler")) {
            // 1.18.2의 가짜 플레이어는 늘 0, 0, 0에 있다고 답한다.
            @Override
            public Vec3 position() {
                return new Vec3(getX(), getY(), getZ());
            }

            @Override
            public BlockPos blockPosition() {
                return new BlockPos(position());
            }
        };
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(FAR)));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        helper.getLevel().addNewPlayer(player);
        return player;
    }

    private static void leave(FakePlayer player) {
        player.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
    }

    private static int dropped(GameTestHelper helper, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, area(helper).inflate(6)).stream().map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    @GameTest(template = FLOOR, batch = "levelzombies_fisher_pull", timeoutTicks = 200)
    public static void fisherReelsIn(GameTestHelper helper) {
        LivingEntity prey = dummy(helper, EntityType.VILLAGER, FAR);
        ((Mob) prey).setNoAi(false);
        prey.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        Zombie zombie = fisher(helper, 1, prey);
        check(zombie.getMainHandItem().is(Items.FISHING_ROD), "낚싯대를 듦");
        double before = zombie.distanceTo(prey);
        helper.succeedWhen(() -> {
            check(zombie.distanceTo(prey) < 3 && before > 5, "발밑까지 끌려옴 " + zombie.distanceTo(prey));
            check(prey.getHealth() < prey.getMaxHealth(), "뜰채에 맞음");
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_fisher_shield", timeoutTicks = 200)
    public static void hookMissesWhoeverMoved(GameTestHelper helper) {
        LivingEntity prey = dummy(helper, EntityType.VILLAGER, FAR);
        Zombie zombie = fisher(helper, 1, prey);
        Vec3 aside = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 5)));
        // 던질 자리가 정해진 뒤 바늘이 떨어지기 전에 비킨다.
        helper.onEachTick(() -> {
            ZombieData data = ZombieData.get(zombie);
            if (data.isOnCooldown(Fishing.FISHING, helper.getLevel().getGameTime()) && zombie.getTags().add("cast")) {
                helper.runAfterDelay(14, () -> prey.moveTo(aside.x, aside.y, aside.z));
                helper.runAfterDelay(80, () -> {
                    near(prey.getHealth(), prey.getMaxHealth(), "비키면 안 걸림");
                    near(prey.distanceToSqr(aside), 0, "끌려가지 않음");
                    helper.succeed();
                });
            }
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_fisher_cut", timeoutTicks = 200)
    public static void swingingCutsTheLine(GameTestHelper helper) {
        FakePlayer player = join(helper);
        Zombie zombie = fisher(helper, 1, player);
        helper.onEachTick(() -> {
            player.lookAt(EntityAnchorArgument.Anchor.EYES, zombie.getEyePosition());
            player.swing(InteractionHand.MAIN_HAND);
        });
        helper.succeedWhen(() -> {
            check(CrowdControl.isStunned(zombie), "줄이 끊어지면 넘어짐");
            check(player.getMainHandItem().is(Items.IRON_SWORD), "무기는 그대로");
            leave(player);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_fisher_steal", timeoutTicks = 2400)
    public static void stolenWeaponComesBack(GameTestHelper helper) {
        FakePlayer player = join(helper);
        Zombie zombie = fisher(helper, 3, player);
        ZombieData data = ZombieData.get(zombie);
        Vec3 place = player.position();
        helper.onEachTick(() -> {
            if (!player.getMainHandItem().isEmpty()) player.setPos(place);
            helper.getLevel().setDayTime(18000);
            // 빼앗을 확률은 40%라서 될 때까지 바로 다시 던지게 한다.
            if (zombie.tickCount % 70 == 0) data.useCooldown(Fishing.FISHING, helper.getLevel().getGameTime(), 0);
        });
        helper.succeedWhen(() -> {
            check(player.getMainHandItem().isEmpty(), "아직 안 빼앗김");
            check(Fishing.loot(data) == Items.IRON_SWORD, "바구니에 꽂힘");
            check(zombie.isPersistenceRequired(), "무기를 든 채 사라지지 않음");
            zombie.hurt(DamageSource.playerAttack(helper.makeMockPlayer()), 100000);
            near(dropped(helper, Items.IRON_SWORD), 1, "잡으면 되찾음");
            leave(player);
        });
    }

    private static Zombie treasure(GameTestHelper helper, int lv) {
        Zombie zombie = born(helper, Kind.TREASURE, 5, new BlockPos(3, 2, 3));
        give(zombie, Treasure.TREASURE, lv);
        return zombie;
    }

    @GameTest(template = FLOOR, batch = "levelzombies_treasure_burst")
    public static void treasureBursts(GameTestHelper helper) {
        for (int lv = 1; lv <= 5; lv++) {
            helper.getLevel().getEntitiesOfClass(ItemEntity.class, area(helper).inflate(6)).forEach(Entity::discard);
            Zombie zombie = treasure(helper, lv);
            zombie.hurt(DamageSource.playerAttack(helper.makeMockPlayer()), 100000);
            int essence = dropped(helper, MythItems.ESSENCE.get()), cubes = dropped(helper, MythItems.CUBE.get());
            check(essence >= Treasure.ESSENCE[lv - 1], lv + "레벨 정수 " + essence);
            check(cubes >= Treasure.CUBES[lv - 1], lv + "레벨 큐브 " + cubes);
        }
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, area(helper).inflate(6)).forEach(Entity::discard);
        treasure(helper, 5).kill();
        near(dropped(helper, MythItems.CUBE.get()), 0, "사람이 잡지 않으면 보물이 없음");
        helper.succeed();
    }

    @GameTest(template = FLOOR, batch = "levelzombies_treasure_spill", timeoutTicks = 400)
    public static void treasureSpillsWhenHit(GameTestHelper helper) {
        Zombie zombie = treasure(helper, 1);
        ZombieData data = ZombieData.get(zombie);
        Player player = helper.makeMockPlayer();
        near(Treasure.seconds(data), -1, "들키기 전에는 세지 않음");
        helper.onEachTick(() -> {
            zombie.invulnerableTime = 0;
            zombie.setHealth(zombie.getMaxHealth());
            zombie.hurt(DamageSource.playerAttack(player), 1);
        });
        helper.runAfterDelay(200, () -> {
            check(Treasure.seconds(data) < 30 && Treasure.seconds(data) > 15, "남은 초 " + Treasure.seconds(data));
            near(dropped(helper, MythItems.ESSENCE.get()), Treasure.MAX_SPILLS, "흘리는 정수의 최대");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_treasure_escape", timeoutTicks = 200)
    public static void treasureEscapes(GameTestHelper helper) {
        Zombie zombie = treasure(helper, 5);
        ZombieData data = ZombieData.get(zombie), loaded = new ZombieData();
        data.clock = Treasure.ESCAPE + 5;
        loaded.load(data.save());
        near(loaded.clock, data.clock, "남은 시간이 저장됨");
        helper.runAfterDelay(20, () -> check(zombie.hurt(DamageSource.playerAttack(helper.makeMockPlayer()), 1), "상자에 들어가기 전에는 다침"));
        helper.runAfterDelay(50, () -> check(!zombie.hurt(DamageSource.playerAttack(helper.makeMockPlayer()), 1000), "상자 속에서는 안 다침"));
        helper.runAfterDelay(90, () -> {
            check(zombie.isRemoved(), "사라짐");
            near(dropped(helper, MythItems.CUBE.get()), 0, "보물도 함께 사라짐");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_treasure_calm", timeoutTicks = 200)
    public static void treasureNeverFights(GameTestHelper helper) {
        LivingEntity prey = dummy(helper, EntityType.VILLAGER, FAR);
        Zombie zombie = treasure(helper, 3);
        zombie.setNoAi(false);
        helper.onEachTick(() -> check(zombie.getTarget() == null, "표적을 고르지 않음"));
        helper.runAfterDelay(100, () -> {
            near(prey.getHealth(), prey.getMaxHealth(), "때리지 않음");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_fisher_block", timeoutTicks = 200)
    public static void shieldStopsTheHook(GameTestHelper helper) {
        LivingEntity prey = dummy(helper, EntityType.VILLAGER, FAR);
        prey.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
        prey.startUsingItem(InteractionHand.OFF_HAND);
        Zombie zombie = fisher(helper, 1, prey);
        double before = zombie.distanceTo(prey);
        helper.runAfterDelay(100, () -> {
            check(prey.isBlocking(), "방패를 들고 있음");
            check(ZombieData.get(zombie).isOnCooldown(Fishing.FISHING, helper.getLevel().getGameTime()), "바늘을 던짐");
            near(prey.getHealth(), prey.getMaxHealth(), "막으면 안 다침");
            near(zombie.distanceTo(prey), before, "막으면 안 끌려감");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_treasure_flee", timeoutTicks = 200)
    public static void treasureRunsAway(GameTestHelper helper) {
        BlockPos middle = helper.absolutePos(new BlockPos(3, 1, 3));
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-24, 0, -24), middle.offset(24, 0, 24))) helper.getLevel().setBlock(pos, Blocks.STONE.defaultBlockState(), 2);
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-24, 1, -24), middle.offset(24, 3, 24))) helper.getLevel().setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        FakePlayer player = join(helper);
        helper.getLevel().setDayTime(18000);
        Zombie zombie = treasure(helper, 3);
        zombie.setNoAi(false);
        double before = zombie.distanceTo(player);
        helper.runAfterDelay(120, () -> {
            double after = zombie.distanceTo(player);
            int left = Treasure.seconds(ZombieData.get(zombie));
            leave(player);
            check(before < 4 && after > 8, "사람에게서 달아남 " + before + " " + after);
            check(left > 0 && left < 30, "눈에 띄어 초를 셈 " + left);
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void treasureJoinsNoCrew(GameTestHelper helper) {
        for (Kind kind : Kind.values()) check(kind.inCrew() != Kind.TREASURE, "무리에 끼지 않음");
        for (int i = 0; i < 40; i++) {
            int lv = level(Growth.summon(helper.getLevel(), Vec3.atBottomCenterOf(helper.absolutePos(CORNER)), 0, 5, 1, Kind.TREASURE, MobSpawnType.COMMAND));
            check(lv >= 3 && lv <= 5, "5등급의 보물 크기 " + lv);
        }
        helper.succeed();
    }

    private static int level(Zombie zombie) {
        int lv = ZombieData.get(zombie).level(Treasure.TREASURE);
        zombie.discard();
        return lv;
    }
}
