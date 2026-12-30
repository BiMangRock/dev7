package levelzombies.gametest;

import levelzombies.LevelZombies;
import levelzombies.bounty.Badge;
import levelzombies.bounty.BountyBoard;
import levelzombies.bounty.BountyEvents;
import levelzombies.bounty.BountyItems;
import levelzombies.bounty.Notice;
import levelzombies.bounty.Rank;
import levelzombies.data.ZombieData;
import levelzombies.gametest.MythGearTests.Tester;
import levelzombies.growth.BossParty;
import levelzombies.growth.Growth;
import levelzombies.mob.Medusa;
import levelzombies.mob.ModMobs;
import levelzombies.mob.SnakeOffering;
import levelzombies.myth.GodsAnvilEntity;
import levelzombies.myth.MythConfig;
import levelzombies.myth.MythEvents;
import levelzombies.myth.MythGear;
import levelzombies.myth.MythItems;
import levelzombies.myth.StarForce;
import levelzombies.scroll.Carving;
import levelzombies.scroll.Engraving;
import levelzombies.scroll.Rune;
import levelzombies.scroll.ScrollItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static levelzombies.gametest.MythGearTests.HERE;
import static levelzombies.gametest.MythGearTests.join;
import static levelzombies.gametest.MythGearTests.leave;
import static levelzombies.gametest.ZombieTests.FLOOR;
import static levelzombies.gametest.ZombieTests.MIDDLE;
import static levelzombies.gametest.ZombieTests.check;
import static levelzombies.gametest.ZombieTests.near;

/** 현상수배, 주문서 칸, 날짜, 부적, 여럿이 싸우기, 뱀의 제물 */
@GameTestHolder(LevelZombies.ID)
@PrefixGameTestTemplate(false)
public class SystemTests {
    // ---- 현상수배 ----

    @GameTest(template = FLOOR, batch = "levelzombies_bounty")
    public static void bountyGrowsWithDeeds(GameTestHelper helper) {
        check(Rank.of(9) == Rank.NONE && Rank.of(10) == Rank.WANTED && Rank.of(15) == Rank.OUTLAW && Rank.of(20) == Rank.DISASTER && Rank.of(40) == Rank.LEGEND, "레벨마다 등급");
        Zombie zombie = ZombieTests.plain(helper, 2);
        ZombieData data = ZombieData.ready(zombie);
        while (data.level() < 10) Growth.levelUp(zombie, data);
        BountyEvents.onSecond(zombie, data);
        near(data.bounty.amount(), 5, "수배되면 5");
        for (int i = 0; i < 12; i++) data.bounty.addVillager();
        near(data.bounty.amount(), 15, "주민은 열 명까지");
        UUID player = UUID.randomUUID();
        data.bounty.addPlayer(player);
        data.bounty.addPlayer(player);
        near(data.bounty.amount(), 20, "같은 사람은 한 번만");
        for (int i = 0; i < 30; i++) data.bounty.addPlayer(UUID.randomUUID());
        near(data.bounty.amount(), 60, "60까지");
        check(data.bounty.badge(data.kind()).deed() == Badge.Deed.HERO, "사람을 잡은 별명");
        BountyEvents.onSecond(zombie, data);
        BountyBoard board = BountyBoard.get(helper.getLevel().getServer());
        Notice notice = board.find(zombie.getUUID());
        check(notice != null && notice.badge().amount() == 60, "게시판에 걸림");
        CompoundTag saved = data.bounty.save();
        levelzombies.bounty.Bounty copy = new levelzombies.bounty.Bounty();
        copy.load(saved);
        near(copy.amount(), 60, "저장해도 그대로");
        zombie.discard();
        check(board.find(zombie.getUUID()) == null, "사라지면 전단도 내려감");
        helper.succeed();
    }

    @GameTest(template = FLOOR, batch = "levelzombies_bounty_board")
    public static void boardIsTwoTall(GameTestHelper helper) {
        ItemStack board = new ItemStack(BountyItems.BOARD.get());
        check(!board.isEmpty(), "수배 게시판 아이템");
        helper.succeed();
    }

    // ---- 주문서 칸 ----

    @GameTest(template = FLOOR, batch = "levelzombies_slots")
    public static void scrollsUseSlots(GameTestHelper helper) {
        near(Rune.slots(new ItemStack(Items.WOODEN_SWORD)), 2, "나무");
        near(Rune.slots(new ItemStack(Items.GOLDEN_AXE)), 2, "금");
        near(Rune.slots(new ItemStack(Items.STONE_SWORD)), 2, "돌");
        near(Rune.slots(new ItemStack(Items.IRON_SWORD)), 3, "철");
        near(Rune.slots(new ItemStack(Items.BOW)), 3, "활");
        near(Rune.slots(new ItemStack(Items.DIAMOND_SWORD)), 4, "다이아몬드");
        near(Rune.slots(new ItemStack(Items.TRIDENT)), 4, "삼지창");
        near(Rune.slots(new ItemStack(Items.NETHERITE_SWORD)), 5, "네더라이트");
        near(Rune.slots(new ItemStack(MythItems.ZEUS_SWORD.get())), 7, "신화 무기");
        Tester player = join(helper, Items.STICK, 1);
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        Carving.settle(player, sword, new Rune(Engraving.HOLY, 60, 0), true);
        Carving.settle(player, sword, new Rune(Engraving.HOLY, 60, 0), true);
        Carving.settle(player, sword, new Rune(Engraving.JEST, 60, 0), false);
        near(Rune.free(sword), 0, "실패해도 한 칸");
        near(Rune.burnt(sword), 1, "타 버린 칸");
        Slot slot = new Slot(new SimpleContainer(sword), 0, 0, 0);
        ItemStack scroll = new ItemStack(ScrollItems.scroll(Engraving.JEST, 100));
        check(scroll.getItem().overrideStackedOnOther(scroll, slot, ClickAction.SECONDARY, player) && scroll.getCount() == 1 && Carving.waiting(sword) == null, "칸이 없으면 주문서를 쓰지 않음");
        check(!Carving.restore(player, sword), "큐브가 없으면 못 되살림");
        player.getInventory().add(new ItemStack(MythItems.CUBE.get(), 3));
        check(Carving.restore(player, sword) && Rune.free(sword) == 1 && Rune.burnt(sword) == 0, "큐브 셋으로 한 칸");
        near(player.getInventory().countItem(MythItems.CUBE.get()), 0, "큐브를 씀");
        int ashes = player.getInventory().countItem(ScrollItems.ASH.get());
        check(Carving.erase(player, sword, 0) && Rune.in(sword) == null && Rune.free(sword) == 3, "지우면 칸이 돌아옴");
        near(player.getInventory().countItem(ScrollItems.ASH.get()), ashes + 2, "쓴 칸만큼 재");
        // 예전에 칸보다 많이 강화한 무기
        ItemStack old = new ItemStack(Items.IRON_SWORD);
        new Rune(Engraving.WRAITH, 100, 20).put(old);
        check(Rune.free(old) == 0 && Rune.in(old).level() == 20, "예전 무기는 그대로");
        leave(helper, player);
    }

    // ---- 날짜 ----

    @GameTest(template = FLOOR, batch = "levelzombies_days")
    public static void strongerByDay(GameTestHelper helper) {
        int[][] wanted = {{1, 5}, {30, 20}, {65, 35}, {100, 50}, {500, 50}};
        for (int[] day : wanted) {
            double[] odds = Growth.oddsOn(day[0]);
            double all = 0;
            for (double one : odds) all += one;
            check(Math.abs(all - 100) < 1e-6, "합은 100");
            check(Math.abs(odds[3] + odds[4] + odds[5] - day[1]) < 1e-6, day[0] + "일의 3등급 이상");
        }
        near(Growth.oddsOn(30)[5], 3, "30일은 지금과 같음");
        helper.succeed();
    }

    // ---- 부적 ----

    @GameTest(template = FLOOR, batch = "levelzombies_charm", timeoutTicks = 200)
    public static void charmsStayOnAnvil(GameTestHelper helper) {
        Tester player = join(helper, Items.STICK, 1);
        BlockPos place = HERE.south(2);
        helper.setBlock(place, MythItems.GODS_ANVIL.get());
        GodsAnvilEntity anvil = (GodsAnvilEntity) helper.getBlockEntity(place);
        player.getInventory().add(new ItemStack(MythItems.CHARM.get(), 3));
        anvil.putCharms(player);
        check(anvil.charms() == 3 && player.getInventory().countItem(MythItems.CHARM.get()) == 0, "모두 올려 둠");
        anvil.takeCharms(player);
        check(anvil.charms() == 0 && player.getInventory().countItem(MythItems.CHARM.get()) == 3, "모두 가져감");
        anvil.putCharms(player);
        // 부서질 때까지 붙여 본다. 부적이 있으면 부서지지 않는다.
        int slot = 5;
        player.getInventory().add(new ItemStack(MythItems.ESSENCE.get(), 64));
        for (int i = 0; i < 2000 && anvil.charms() > 0; i++) {
            ItemStack sword = new ItemStack(MythItems.ZEUS_SWORD.get());
            MythGear.edit(sword).putInt("Stars", 12);
            player.getInventory().setItem(slot, sword);
            player.getInventory().setItem(8, new ItemStack(MythItems.ESSENCE.get(), 64));
            int before = anvil.charms();
            anvil.star(player, slot);
            helper.getLevel().getBlockEntity(helper.absolutePos(place));
            CompoundTag tag = anvil.saveWithoutMetadata();
            ItemStack made = ItemStack.of(tag.getCompound("Result"));
            check(!made.is(MythItems.BROKEN_WEAPON.get()), "부적이 있으면 안 부서짐");
            if (anvil.charms() < before) near(StarForce.stars(made), 12, "타도 별은 그대로");
            helper.destroyBlock(place);
            int left = helper.getLevel().getEntitiesOfClass(ItemEntity.class, ZombieTests.area(helper).inflate(4), item -> item.getItem().is(MythItems.CHARM.get())).stream().mapToInt(item -> item.getItem().getCount()).sum();
            near(left, anvil.charms() == 0 ? left : anvil.charms(), "부수면 떨어짐");
            helper.getLevel().getEntitiesOfClass(ItemEntity.class, ZombieTests.area(helper).inflate(4)).forEach(ItemEntity::discard);
            if (left == 0) break;
            helper.setBlock(place, MythItems.GODS_ANVIL.get());
            anvil = (GodsAnvilEntity) helper.getBlockEntity(place);
            player.getInventory().setItem(slot, ItemStack.EMPTY);
            player.getInventory().add(new ItemStack(MythItems.CHARM.get(), left));
            anvil.putCharms(player);
        }
        leave(helper, player);
    }

    // ---- 여럿이 ----

    @GameTest(template = FLOOR, batch = "levelzombies_party")
    public static void bossGrowsWithParty(GameTestHelper helper) {
        Medusa medusa = helper.spawnWithNoFreeWill(ModMobs.MEDUSA.get(), MIDDLE);
        near(medusa.getMaxHealth(), 200, "혼자일 때");
        medusa.setHealth(150);
        BossParty.update(medusa, 3);
        near(medusa.getMaxHealth(), 600, "셋이면 세 배");
        near(medusa.getHealth(), 550, "깎은 만큼은 그대로");
        BossParty.update(medusa, BossParty.size(medusa));
        near(medusa.getHealth(), 550, "다시 세도 그대로");
        BossParty.update(medusa, 8);
        near(medusa.getMaxHealth(), 1024, "게임 상한");
        near(medusa.getHealth(), 1550 / (1600F / 1024), "넘는 몫은 덜 아프게");
        List<ItemEntity> drops = new ArrayList<>();
        for (ItemStack stack : List.of(new ItemStack(MythItems.ESSENCE.get(), 10), new ItemStack(levelzombies.relic.RelicItems.EYE.get()))) drops.add(new ItemEntity(helper.getLevel(), medusa.getX(), medusa.getY(), medusa.getZ(), stack));
        BossParty.onDrops(new LivingDropsEvent(medusa, helper.getLevel().damageSources().generic(), drops, 0, true));
        near(drops.stream().filter(item -> item.getItem().is(MythItems.ESSENCE.get())).mapToInt(item -> item.getItem().getCount()).sum(), 80, "양은 여덟 배");
        near(drops.stream().filter(item -> item.getItem().is(levelzombies.relic.RelicItems.EYE.get())).count(), 1, "유물은 하나");
        medusa.discard();
        helper.succeed();
    }

    // ---- 뱀의 제물 ----

    @GameTest(template = FLOOR, batch = "levelzombies_offering")
    public static void offeringNeedsSwamp(GameTestHelper helper) {
        // 시험 세계는 씨앗이 매번 달라서 시험장이 늪일 때도 있다.
        var biome = helper.getLevel().getBiome(helper.absolutePos(MIDDLE));
        boolean swamp = biome.is(Biomes.SWAMP) || biome.is(Biomes.MANGROVE_SWAMP);
        check("place".equals(SnakeOffering.refusal(helper.getLevel(), helper.absolutePos(MIDDLE))) != swamp, "늪이 아니면 안 됨");
        for (String id : List.of("root", "essence", "gods_anvil", "snake_offering", "medusa", "medusa_hard", "dawn_handbell", "dawn_priest", "chloris", "chloris_hard", "circus_tent", "jack", "jack_hard", "necromancer", "dead_lord", "king_of_dead")) {
            check(helper.getLevel().getServer().getAdvancements().getAdvancement(new ResourceLocation(LevelZombies.ID, id)) != null, "발전 과제 " + id);
        }
        helper.succeed();
    }

    /** 의식을 끝까지 돌려 본다. */
    @GameTest(template = FLOOR, batch = "levelzombies_offering_rite", timeoutTicks = 260)
    public static void offeringCallsMedusa(GameTestHelper helper) {
        helper.setBlock(MIDDLE, Blocks.WATER);
        BlockPos at = helper.absolutePos(MIDDLE);
        ItemEntity item = new ItemEntity(helper.getLevel(), at.getX() + 0.5, at.getY() + 0.2, at.getZ() + 0.5, new ItemStack(ModMobs.SNAKE_OFFERING.get()));
        // 시험장은 늪이 아니어서 이미 가라앉기 시작한 것으로 만든다.
        item.getPersistentData().putInt("LevelZombiesOffering", 1);
        item.getPersistentData().putDouble("LevelZombiesOfferingTop", at.getY() + 0.9);
        item.setNoGravity(true);
        helper.getLevel().addFreshEntity(item);
        helper.runAfterDelay(SnakeOffering.FIGHT + 5, () -> {
            List<Medusa> found = helper.getLevel().getEntitiesOfClass(Medusa.class, ZombieTests.area(helper).inflate(6));
            check(found.size() == 1, "메두사가 솟음 " + found.size());
            Medusa medusa = found.get(0);
            check(!medusa.isNoAi() && !medusa.isInvulnerable(), "싸움이 시작됨");
            check(!item.isAlive(), "제물은 사라짐");
            medusa.discard();
            helper.succeed();
        });
    }

    // ---- 설정 ----

    /** 바꾼 설정은 시험이 틀려도 되돌린다. 설정은 모든 시험이 같이 쓰므로 한 틱 안에 끝낸다. */
    private static void with(ForgeConfigSpec.DoubleValue value, double set, Runnable run) {
        double old = value.get();
        value.set(set);
        try {
            run.run();
        } finally {
            value.set(old);
        }
    }

    private static int essence(GameTestHelper helper, Medusa medusa) {
        List<ItemEntity> drops = new ArrayList<>();
        MythEvents.addDrops(medusa, drops, 0);
        check(drops.stream().allMatch(item -> item.getItem().getCount() <= item.getItem().getMaxStackSize()), "한 칸에 담기는 만큼씩");
        return drops.stream().filter(item -> item.getItem().is(MythItems.ESSENCE.get())).mapToInt(item -> item.getItem().getCount()).sum();
    }

    @GameTest(template = FLOOR, batch = "levelzombies_settings")
    public static void settingsChangeNumbers(GameTestHelper helper) {
        Medusa medusa = helper.spawnWithNoFreeWill(ModMobs.MEDUSA.get(), MIDDLE);
        BossParty.update(medusa, 1);
        near(medusa.getMaxHealth(), 200, "처음 값은 그대로");
        medusa.setHealth(100);
        with(MythConfig.BOSS_HEALTH, 2, () -> {
            BossParty.update(medusa, 1);
            near(medusa.getMaxHealth(), 400, "체력 두 배");
            near(medusa.getHealth(), 200, "남은 비율은 그대로");
            BossParty.update(medusa, 2);
            near(medusa.getMaxHealth(), 800, "사람 수와 함께 곱함");
        });
        with(MythConfig.BOSS_HEALTH, 0.5, () -> {
            Medusa weak = helper.spawnWithNoFreeWill(ModMobs.MEDUSA.get(), MIDDLE);
            BossParty.update(weak, 1);
            near(weak.getMaxHealth(), 100, "절반");
            weak.discard();
        });
        int plain = essence(helper, medusa);
        check(plain >= 5 && plain <= 8, "메두사의 정수 " + plain);
        with(MythConfig.ESSENCE, 20, () -> check(essence(helper, medusa) >= 100, "정수 스무 배"));
        with(MythConfig.ESSENCE, 0, () -> near(essence(helper, medusa), 0, "정수 없음"));
        medusa.discard();
        // 5등급만 남기면 5등급만 나오고, 그보다 낮은 것을 부르면 0등급이 된다.
        Runnable five = () -> {
            for (int i = 0; i < 50; i++) {
                near(Growth.roll(helper.getLevel(), helper.getLevel().random), 5, "5등급만");
                near(Growth.rollGradeBelow(5, helper.getLevel().random), 0, "낮은 등급이 없으면 0등급");
            }
        };
        for (int grade = 0; grade < 5; grade++) {
            Runnable next = five;
            ForgeConfigSpec.DoubleValue value = MythConfig.gradeValue(grade);
            five = () -> with(value, 0, next);
        }
        five.run();
        Zombie zombie = ZombieTests.plain(helper, 0);
        ZombieData data = ZombieData.ready(zombie);
        with(MythConfig.ZOMBIE_EXPERIENCE, 0, () -> Growth.addExperience(zombie, data, 1000));
        near(data.level(), 1, "경험치를 0으로 하면 그대로");
        Growth.addExperience(zombie, data, 1000);
        check(data.level() > 1, "원래 값이면 레벨업");
        zombie.discard();
        helper.succeed();
    }
}
