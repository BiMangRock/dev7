package levelzombies.gametest;

import levelzombies.LevelZombies;
import levelzombies.dawn.Chapel;
import levelzombies.dawn.ChapelLetter;
import levelzombies.dawn.DawnItems;
import levelzombies.dawn.DawnPriest;
import levelzombies.dawn.Follower;
import levelzombies.dawn.Pilgrim;
import levelzombies.gametest.MedusaTests.Tester;
import levelzombies.hostage.Hostage;
import levelzombies.hostage.Hostage.State;
import levelzombies.hostage.Hostages;
import levelzombies.mob.Chloris;
import levelzombies.mob.Medusa;
import levelzombies.mob.ModMobs;
import levelzombies.mob.StoneSoldier;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static levelzombies.gametest.MedusaTests.clean;
import static levelzombies.gametest.MedusaTests.join;
import static levelzombies.gametest.MedusaTests.leave;
import static levelzombies.gametest.ZombieTests.FLOOR;
import static levelzombies.gametest.ZombieTests.MIDDLE;
import static levelzombies.gametest.ZombieTests.check;

/** 보스에게 잡힌 상인과 마주쳐서 잡힌 주민. 하늘에 넓은 바닥을 깔고 하나씩 따로 돌린다. */
@GameTestHolder(LevelZombies.ID)
@PrefixGameTestTemplate(false)
public class HostageTests {
    private static final int SKY = 190;
    private static final int WIDE = 14;

    // ---- 무대 ----

    private static BlockPos center(GameTestHelper helper) {
        return helper.absolutePos(MIDDLE).atY(SKY);
    }

    private static Vec3 at(GameTestHelper helper, double x, double z) {
        return Vec3.atBottomCenterOf(center(helper)).add(x, 0, z);
    }

    private static void floor(GameTestHelper helper, Block block) {
        clean(helper);
        all(helper, Entity.class).stream().filter(entity -> entity instanceof LivingEntity || entity instanceof ItemEntity).forEach(Entity::discard);
        BlockPos under = center(helper).below();
        for (BlockPos pos : BlockPos.betweenClosed(under.offset(-WIDE, 0, -WIDE), under.offset(WIDE, 0, WIDE))) helper.getLevel().setBlock(pos, block.defaultBlockState(), 2);
    }

    private static void finish(GameTestHelper helper) {
        floor(helper, Blocks.AIR);
        helper.succeed();
    }

    private static <T extends Entity> List<T> all(GameTestHelper helper, Class<T> type) {
        return helper.getLevel().getEntitiesOfClass(type, new AABB(center(helper)).inflate(30), Entity::isAlive);
    }

    private static <T extends Mob> T boss(GameTestHelper helper, EntityType<T> type) {
        T boss = type.create(helper.getLevel());
        Vec3 place = at(helper, 0, 0);
        boss.moveTo(place.x, place.y, place.z, 0, 0);
        boss.finalizeSpawn(helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(center(helper)), MobSpawnType.EVENT, null, null);
        boss.targetSelector.removeAllGoals(goal -> true);
        helper.getLevel().addFreshEntity(boss);
        return boss;
    }

    private static Tester player(GameTestHelper helper, Entity near, Item tool) {
        Tester player = join(helper, near, false);
        player.moveTo(near.getX() + 1.5, near.getY(), near.getZ(), 90, 0);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(tool));
        return player;
    }

    /** 가까운 사람부터 위험해지게 하는 명령어 */
    private static void start(GameTestHelper helper, Hostage hostage) {
        CommandSourceStack source = helper.getLevel().getServer().createCommandSourceStack().withLevel(helper.getLevel()).withPosition(hostage.position()).withSuppressedOutput();
        check(helper.getLevel().getServer().getCommands().performPrefixedCommand(source, "/levelzombies hostage start") == 1, "명령어");
    }

    private static int count(GameTestHelper helper, Item item) {
        return all(helper, ItemEntity.class).stream().filter(drop -> drop.getItem().is(item)).mapToInt(drop -> drop.getItem().getCount()).sum();
    }

    private static Villager farmer(GameTestHelper helper, double x, double z) {
        Villager villager = EntityType.VILLAGER.create(helper.getLevel());
        Vec3 place = at(helper, x, z);
        villager.moveTo(place.x, place.y, place.z, 0, 0);
        villager.setVillagerData(villager.getVillagerData().setProfession(VillagerProfession.FARMER).setLevel(3));
        villager.setVillagerXp(77);
        helper.getLevel().addFreshEntity(villager);
        return villager;
    }

    /** 잡혔던 그 주민이 직업과 경험까지 그대로 돌아왔는가 */
    private static void checkBack(GameTestHelper helper, Villager before) {
        List<Villager> found = all(helper, Villager.class);
        check(found.size() == 1, "주민이 하나 돌아옴 " + found.size());
        Villager back = found.get(0);
        check(back != before && back.getUUID().equals(before.getUUID()) && back.getVillagerData().getLevel() == 3 && back.getVillagerXp() == 77, "그대로 돌아옴");
    }

    // ---- 처음부터 잡혀 있던 상인 ----

    @GameTest(template = FLOOR, batch = "levelzombies_hostage_medusa", timeoutTicks = 800)
    public static void statuesAreMinedOrBecomeSoldiers(GameTestHelper helper) {
        floor(helper, Blocks.STONE);
        Medusa medusa = boss(helper, ModMobs.MEDUSA.get());
        medusa.setNoAi(true);
        List<Hostage> three = Hostages.of(medusa);
        check(three.size() == Hostages.COUNT && three.stream().allMatch(Hostage::isStatue), "석상 셋 " + three.size());
        Hostage first = three.get(0), second = three.get(1), third = three.get(2);
        Tester player = player(helper, first, Items.IRON_PICKAXE);
        first.skipAttackInteraction(player);
        check(first.hits() == 0, "금이 가기 전에는 깨지지 않음");
        start(helper, first);
        helper.runAfterDelay(5, () -> {
            check(first.state() == State.CRACKING, "금이 감 " + first.state());
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            first.skipAttackInteraction(player);
            check(first.hits() == 0, "맨손으로는 못 깸");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
            first.skipAttackInteraction(player);
            first.skipAttackInteraction(player);
            check(first.hits() == 1, "서두르면 세지 않음");
        });
        helper.runAfterDelay(20, () -> first.skipAttackInteraction(player));
        helper.runAfterDelay(35, () -> {
            first.skipAttackInteraction(player);
            check(first.state() == State.FREED, "세 번에 풀려남");
            start(helper, second);
        });
        helper.runAfterDelay(35 + Hostage.THROW_AT + 2, () -> check(count(helper, Items.EMERALD) == 3, "에메랄드 선물 " + count(helper, Items.EMERALD)));
        helper.runAfterDelay(35 + 180, () -> check(first.isRemoved(), "떠남"));
        helper.runAfterDelay(35 + State.CRACKING.ticks + 10, () -> {
            check(second.isRemoved() && all(helper, StoneSoldier.class).size() == 1, "늦으면 돌 병사가 됨");
            medusa.hurt(medusa.damageSources().fellOutOfWorld(), 9999);
        });
        helper.runAfterDelay(35 + State.CRACKING.ticks + 20, () -> {
            check(third.state() == State.FREED, "메두사를 잡으면 모두 풀려남");
            leave(player);
            finish(helper);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_hostage_chloris", timeoutTicks = 900)
    public static void dollsHealUntilPlucked(GameTestHelper helper) {
        floor(helper, Blocks.GRASS_BLOCK);
        Chloris chloris = boss(helper, ModMobs.CHLORIS.get());
        chloris.setNoAi(true);
        chloris.start(Chloris.Action.NONE);
        chloris.setHealth(50);
        List<Hostage> three = Hostages.of(chloris);
        check(three.size() == Hostages.COUNT, "꽃봉오리 셋 " + three.size());
        Hostage first = three.get(0), second = three.get(1), third = three.get(2);
        Tester player = player(helper, first, Items.AIR);
        start(helper, first);
        int walked = State.OPENING.ticks + 140;
        helper.runAfterDelay(walked, () -> {
            check(first.state() == State.DOLL && first.distanceTo(chloris) < 7, "걸어감 " + first.state() + " " + first.distanceTo(chloris));
            check(chloris.getHealth() >= 58 && chloris.getHealth() <= 64, "1초에 2씩 치료 " + chloris.getHealth());
            first.interact(player, InteractionHand.MAIN_HAND);
            check(first.state() == State.FREED, "꽃을 꺾으면 풀려남");
            start(helper, second);
        });
        helper.runAfterDelay(walked + 5, () -> chloris.setHealth(100));
        helper.runAfterDelay(walked + 30, () -> check(chloris.getHealth() == 100, "치료가 멈춤"));
        int late = walked + State.OPENING.ticks + State.DOLL.ticks + 10;
        helper.runAfterDelay(late, () -> {
            check(second.state() == State.WILTED && count(helper, Items.EMERALD) == 3, "늦으면 지쳐 쓰러지고 선물이 없음 " + second.state());
            chloris.discard();
            check(third.isRemoved(), "떠나면 함께 사라짐");
            leave(player);
            finish(helper);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_hostage_dawn", timeoutTicks = 1800)
    public static void pushingTheGuardBreaksThePrayer(GameTestHelper helper) {
        floor(helper, Blocks.QUARTZ_BLOCK);
        DawnPriest priest = boss(helper, ModMobs.DAWN_PRIEST.get());
        CompoundTag tag = new CompoundTag();
        priest.addAdditionalSaveData(tag);
        tag.putString("Phase", DawnPriest.Phase.LAW.name());
        priest.readAdditionalSaveData(tag);
        LivingEntity golem = HighTests.dummy(helper, EntityType.IRON_GOLEM, MIDDLE);
        Vec3 away = at(helper, 0, -11);
        golem.moveTo(away.x, away.y, away.z);
        helper.onEachTick(() -> {
            if (priest.isAlive()) priest.setTarget(golem);
            golem.setHealth(golem.getMaxHealth());
        });
        List<Hostage> three = Hostages.of(priest);
        check(three.size() == Hostages.COUNT, "기도하는 상인 셋 " + three.size());
        Hostage first = three.stream().filter(one -> one.slot() == 1).findFirst().orElseThrow(), second = three.stream().filter(one -> one.slot() == 2).findFirst().orElseThrow();
        Tester player = player(helper, first, Items.AIR);
        int[] prayed = {0};
        helper.runAfterDelay(150, () -> start(helper, first));
        // 신도가 붙들던 상대를 놓고 돌아와 곁에 서면 기도가 시작된다.
        helper.onEachTick(() -> {
            if (first.state() != State.PRAYING || first.age() < 20) return;
            Follower guard = priest.guardOf(first);
            check(guard.distanceTo(first) < 3.3, "곁을 지킴 " + guard.distanceTo(first));
            guard.interact(player, InteractionHand.MAIN_HAND);
            check(first.state() == State.FREED && guard.isAlive() && priest.sin(player) == 0, "밀쳐내면 풀려나고 죄가 없음");
            start(helper, second);
        });
        helper.onEachTick(() -> {
            if (second.state() == State.PRAYING) prayed[0]++;
            if (second.state() != State.SPENT || golem.isRemoved()) return;
            check(prayed[0] >= State.PRAYING.ticks - 2 && priest.isEmpowered(), "기도가 끝나면 강해짐 " + prayed[0]);
            check(second.isBound(), "아직 풀려나지 않음");
            golem.discard();
            leave(player);
            finish(helper);
        });
    }

    // ---- 마주친 주민 ----

    @GameTest(template = FLOOR, batch = "levelzombies_hostage_meet_medusa", timeoutTicks = 700)
    public static void medusaPetrifiesVillagersInsteadOfHurting(GameTestHelper helper) {
        floor(helper, Blocks.STONE);
        Medusa medusa = boss(helper, ModMobs.MEDUSA.get());
        all(helper, Mob.class).stream().filter(mob -> mob != medusa).forEach(Entity::discard);
        Villager villager = farmer(helper, 0, 5);
        Tester player = player(helper, medusa, Items.IRON_PICKAXE);
        player.moveTo(at(helper, 13, 13));
        helper.succeedWhen(() -> {
            check(villager.isRemoved(), "주민이 잡힘");
            Hostage hostage = Hostages.of(medusa).get(0);
            check(hostage.isVillager() && villager.getHealth() == villager.getMaxHealth(), "다치지 않고 석상이 됨");
            check(hostage.state() == State.HELD, "굳음");
            hostage.free(player);
            medusa.discard();
            hostage.finish();
            checkBack(helper, villager);
            leave(player);
            floor(helper, Blocks.AIR);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_hostage_soldier", timeoutTicks = 700)
    public static void breakingTheSoldierReturnsTheVillager(GameTestHelper helper) {
        floor(helper, Blocks.STONE);
        Medusa medusa = boss(helper, ModMobs.MEDUSA.get());
        medusa.setNoAi(true);
        all(helper, Mob.class).stream().filter(mob -> mob != medusa).forEach(Entity::discard);
        Villager villager = farmer(helper, 0, 5);
        Hostage hostage = Hostages.petrify(medusa, villager);
        check(hostage != null && villager.isRemoved(), "돌이 됨");
        helper.runAfterDelay(State.SEIZED.ticks + 2, () -> start(helper, hostage));
        helper.runAfterDelay(State.SEIZED.ticks + State.CRACKING.ticks + 20, () -> {
            check(all(helper, StoneSoldier.class).size() == 1, "돌 병사");
            all(helper, StoneSoldier.class).get(0).hurt(helper.getLevel().damageSources().fellOutOfWorld(), 9999);
        });
        helper.runAfterDelay(State.SEIZED.ticks + State.CRACKING.ticks + 100, () -> {
            checkBack(helper, villager);
            finish(helper);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_hostage_lure", timeoutTicks = 900)
    public static void flowersLureVillagers(GameTestHelper helper) {
        floor(helper, Blocks.GRASS_BLOCK);
        Chloris chloris = boss(helper, ModMobs.CHLORIS.get());
        all(helper, Hostage.class).forEach(Entity::discard);
        Villager villager = farmer(helper, 8, 0);
        boolean[] lured = {false};
        helper.succeedWhen(() -> {
            lured[0] |= all(helper, Hostage.class).stream().anyMatch(one -> one.state() == State.LURE);
            check(lured[0], "꽃을 피움");
            check(villager.isRemoved(), "향기에 끌려 갇힘");
            List<Hostage> caught = Hostages.of(chloris);
            check(caught.size() == 1 && caught.get(0).isVillager() && caught.get(0).state() == State.HELD, "꽃봉오리가 됨");
            chloris.discard();
            checkBack(helper, villager);
            floor(helper, Blocks.AIR);
        });
    }

    // ---- 교회 밖의 신자 ----

    @GameTest(template = FLOOR, batch = "levelzombies_hostage_pilgrim", timeoutTicks = 1200)
    public static void pilgrimsLeadVillagersToTheChapel(GameTestHelper helper) {
        floor(helper, Blocks.GRASS_BLOCK);
        Chapel chapel = Chapel.of(helper.getLevel().getServer().overworld());
        while (chapel.takeConvert() != null) check(true, "앞 시험에서 남은 주민");
        Pilgrim pilgrim = Pilgrim.at(helper.getLevel(), at(helper, 0, 0));
        check(pilgrim != null, "나타남");
        Villager villager = farmer(helper, 6, 0);
        boolean[] seen = {false, false};
        helper.succeedWhen(() -> {
            seen[0] |= pilgrim.speech() != null;
            seen[1] |= all(helper, Hostage.class).stream().anyMatch(one -> one.state() == State.FOLLOWING);
            check(seen[0] && seen[1] && pilgrim.isRemoved(), "말을 걸고 데려감 " + pilgrim.scene());
            CompoundTag kept = chapel.takeConvert();
            check(kept != null && villager.isRemoved(), "예배당에 가 있음");
            Hostages.restore(helper.getLevel(), kept, null);
            checkBack(helper, villager);
            floor(helper, Blocks.AIR);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_hostage_refuse", timeoutTicks = 900)
    public static void pilgrimsCanBeStoppedAndCarryInvitations(GameTestHelper helper) {
        floor(helper, Blocks.GRASS_BLOCK);
        ServerLevel level = helper.getLevel();
        Pilgrim pilgrim = Pilgrim.at(level, at(helper, 0, 0));
        Villager villager = farmer(helper, 4, 0);
        Tester player = player(helper, pilgrim, Items.AIR);
        int[] refusedAt = {-1};
        helper.onEachTick(() -> {
            if (refusedAt[0] >= 0 || pilgrim.scene() != Pilgrim.Scene.TALK || pilgrim.sceneAge() < 60) return;
            check(Pilgrim.isTalkingTo(villager), "이야기하는 중");
            player.interactOn(villager, InteractionHand.MAIN_HAND);
            check(pilgrim.scene() == Pilgrim.Scene.REFUSED, "말리면 물러남");
            refusedAt[0] = 0;
            helper.runAfterDelay(30, () -> {
                check(villager.isAlive() && all(helper, Hostage.class).isEmpty(), "주민은 남음");
                pilgrim.hurt(player.damageSources().playerAttack(player), 999);
                List<ItemEntity> letters = all(helper, ItemEntity.class).stream().filter(item -> item.getItem().is(DawnItems.INVITATION.get())).toList();
                check(letters.size() == 1, "초대장을 떨어뜨림 " + letters.size());
                BlockPos spot = ChapelLetter.spot(letters.get(0).getItem());
                double far = Math.hypot(spot.getX() - pilgrim.getX(), spot.getZ() - pilgrim.getZ());
                check(far > 140 && far < 310, "예배당이 열릴 자리 " + far);
                leave(player);
                finish(helper);
            });
        });
    }
}
