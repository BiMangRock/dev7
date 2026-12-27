package levelzombies.gametest;

import levelzombies.LevelZombies;
import levelzombies.gametest.MythGearTests.Tester;
import levelzombies.grove.Beast;
import levelzombies.grove.BeastKind;
import levelzombies.grove.Grove;
import levelzombies.grove.Herd;
import levelzombies.grove.RootHammer;
import levelzombies.grove.Spell;
import levelzombies.grove.Spells;
import levelzombies.mob.ModMobs;
import levelzombies.myth.GodsAnvilEntity;
import levelzombies.myth.MythItems;
import levelzombies.reward.DawnRelic;
import levelzombies.reward.Rewards;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static levelzombies.gametest.HighTests.dummy;
import static levelzombies.gametest.MythGearTests.HERE;
import static levelzombies.gametest.MythGearTests.THERE;
import static levelzombies.gametest.MythGearTests.foe;
import static levelzombies.gametest.MythGearTests.join;
import static levelzombies.gametest.MythGearTests.leave;
import static levelzombies.gametest.MythGearTests.lost;
import static levelzombies.gametest.MythGearTests.tap;
import static levelzombies.gametest.ZombieTests.FLOOR;
import static levelzombies.gametest.ZombieTests.check;
import static levelzombies.gametest.ZombieTests.near;

/** 숲의 신수와 지팡이, 꽃가루 주머니, 뿌리 망치. 플레이어가 드나들기 때문에 하나씩 따로 돌린다. */
@GameTestHolder(LevelZombies.ID)
@PrefixGameTestTemplate(false)
public class GroveTests {
    /** 신수가 나올 때까지 넉넉히 */
    private static final int CALLED = 45;

    private static Tester hold(GameTestHelper helper, Item item, int level, String choice, int chosen) {
        Tester player = join(helper, item, 1);
        ItemStack stack = player.getMainHandItem();
        DawnRelic.setLevel(stack, level);
        stack.getOrCreateTag().putInt(choice, chosen);
        // 접속한 곳이 없는 플레이어는 틱이 돌지 않아 직접 부른다.
        helper.onEachTick(() -> {
            if (!player.isRemoved()) Herd.tick(player);
        });
        return player;
    }

    private static Tester call(GameTestHelper helper, BeastKind kind, int stage) {
        Tester player = hold(helper, kind.isWilt() ? Grove.WILT_STAFF.get() : Grove.SPRING_STAFF.get(), stage - 1, "Beast", kind.ordinal() % 4);
        tap(player);
        return player;
    }

    private static Beast only(Tester player) {
        List<Beast> beasts = Herd.beasts(player);
        near(beasts.size(), 1, "신수 한 마리");
        return beasts.get(0);
    }

    // ---- 지팡이 ----

    @GameTest(template = FLOOR, batch = "levelzombies_grove_stage", timeoutTicks = 200)
    public static void staffCallsByStage(GameTestHelper helper) {
        Tester player = call(helper, BeastKind.FOX, 1);
        near(lost(player), 2, "시든 지팡이는 체력 2");
        helper.runAfterDelay(CALLED, () -> {
            Beast fox = only(player);
            near(fox.getMaxHealth(), 24, "1단계 여우의 체력");
            fox.setHealth(10);
            tap(player);
            near(lost(player), 2, "다 있으면 다시 부르지 않고 체력도 안 듦");
            DawnRelic.setLevel(player.getMainHandItem(), 2);
            tap(player);
            near(fox.getMaxHealth(), 48, "3단계는 체력 두 배");
            near(fox.getHealth(), 34, "늘어난 만큼만 참");
        });
        helper.runAfterDelay(CALLED * 2, () -> {
            near(Herd.beasts(player).size(), 3, "모자란 둘만 더 나옴");
            check(Herd.beasts(player).stream().allMatch(beast -> beast.stage() == 3), "모두 3단계");
            Herd.beasts(player).forEach(beast -> beast.hurt(DamageSource.OUT_OF_WORLD, 1000));
            near(Herd.beasts(player).size(), 0, "쓰러지면 없어짐");
            float before = player.getHealth();
            tap(player);
            near(player.getHealth(), before, "쓰러진 뒤에는 쉬어야 함");
            leave(helper, player);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_grove_price", timeoutTicks = 100)
    public static void wiltStaffNeverKills(GameTestHelper helper) {
        Tester player = hold(helper, Grove.WILT_STAFF.get(), 0, "Beast", 0);
        player.setHealth(2);
        tap(player);
        near(player.getHealth(), 2, "체력이 2면 못 씀");
        helper.runAfterDelay(CALLED, () -> {
            near(Herd.beasts(player).size(), 0, "안 나옴");
            leave(helper, player);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_grove_follow", timeoutTicks = 260)
    public static void beastWarpsAndSurvivesLogout(GameTestHelper helper) {
        Tester player = call(helper, BeastKind.DEER, 1);
        helper.runAfterDelay(CALLED, () -> {
            Beast deer = only(player);
            deer.setHealth(17);
            deer.setPos(deer.getX(), deer.getY() + 40, deer.getZ());
        });
        helper.runAfterDelay(CALLED + 25, () -> {
            Beast deer = only(player);
            check(deer.distanceTo(player) < 5, "멀어지면 곁으로 옴 " + deer.distanceTo(player));
            near(deer.getHealth(), 17, "체력은 그대로");
            Herd.pack(player);
            check(deer.isRemoved() && Herd.beasts(player).isEmpty(), "나가면 거둠");
            Herd.unpack(player);
        });
        helper.runAfterDelay(CALLED + 45, () -> {
            near(only(player).getHealth(), 17, "돌아오면 체력 그대로 다시 나옴");
            Herd.pack(player);
            leave(helper, player);
        });
    }

    // ---- 신수 ----

    @GameTest(template = FLOOR, batch = "levelzombies_grove_turtle", timeoutTicks = 200)
    public static void turtleTakesTheHit(GameTestHelper helper) {
        Tester player = call(helper, BeastKind.TURTLE, 1);
        LivingEntity enemy = foe(helper, THERE);
        helper.runAfterDelay(CALLED + 50, () -> {
            Beast turtle = only(player);
            float shell = turtle.getHealth();
            // 접속한 곳이 없는 플레이어는 다치지 않으므로 다치기 직전의 일만 일으켜 본다.
            player.invulnerableTime = 0;
            check(MinecraftForge.EVENT_BUS.post(new LivingAttackEvent(player, DamageSource.mobAttack(enemy), 6)), "나는 안 다침");
            near(shell - turtle.getHealth(), 6, "거북이 대신 다침");
            leave(helper, player);
        });
    }

    private static void heals(GameTestHelper helper, BeastKind kind, double least) {
        Tester player = call(helper, kind, 1);
        player.setHealth(8);
        helper.runAfterDelay(CALLED + 90, () -> {
            check(player.getHealth() >= 8 + least, kind.id() + "가 체력을 채움 " + player.getHealth());
            leave(helper, player);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_grove_rabbit", timeoutTicks = 200)
    public static void rabbitHeals(GameTestHelper helper) {
        heals(helper, BeastKind.RABBIT, 6);
    }

    @GameTest(template = FLOOR, batch = "levelzombies_grove_koi", timeoutTicks = 200)
    public static void koiHeals(GameTestHelper helper) {
        heals(helper, BeastKind.KOI, 2);
    }

    /** 적만 다치고 나와 소는 그대로인가 */
    private static void attacks(GameTestHelper helper, BeastKind kind, int ticks) {
        Tester player = call(helper, kind, 1);
        LivingEntity enemy = foe(helper, THERE), cow = dummy(helper, EntityType.COW, THERE.west(2));
        float before = player.getHealth();
        helper.runAfterDelay(CALLED + ticks, () -> {
            check(lost(enemy) > 0, kind.id() + "가 적을 때림");
            near(lost(cow), 0, "소는 그대로");
            near(player.getHealth(), before, "나도 그대로");
            leave(helper, player);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_grove_butterfly", timeoutTicks = 300)
    public static void butterflyAttacks(GameTestHelper helper) {
        attacks(helper, BeastKind.BUTTERFLY, 90);
    }

    @GameTest(template = FLOOR, batch = "levelzombies_grove_peacock", timeoutTicks = 300)
    public static void peacockAttacks(GameTestHelper helper) {
        attacks(helper, BeastKind.PEACOCK, 120);
    }

    /** 적에게 state를 걸고, 보스에게는 걸지 않는가 */
    private static void casts(GameTestHelper helper, BeastKind kind, Spell spell) {
        Tester player = call(helper, kind, 1);
        LivingEntity enemy = foe(helper, THERE), boss = dummy(helper, ModMobs.CHLORIS.get(), THERE.east(2));
        boolean[] done = {false, false};
        helper.onEachTick(() -> {
            done[0] |= Spells.has(enemy, spell);
            done[1] |= Spells.has(boss, spell);
        });
        helper.runAfterDelay(CALLED + 170, () -> {
            check(done[0], kind.id() + "의 기술이 걸림");
            check(!done[1], "보스에게는 안 걸림");
            leave(helper, player);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_grove_deer", timeoutTicks = 300)
    public static void deerTaunts(GameTestHelper helper) {
        casts(helper, BeastKind.DEER, Spell.TAUNT);
    }

    @GameTest(template = FLOOR, batch = "levelzombies_grove_fox", timeoutTicks = 300)
    public static void foxCharms(GameTestHelper helper) {
        casts(helper, BeastKind.FOX, Spell.CHARM);
    }

    @GameTest(template = FLOOR, batch = "levelzombies_grove_owl", timeoutTicks = 300)
    public static void owlFloats(GameTestHelper helper) {
        casts(helper, BeastKind.OWL, Spell.FLOAT);
    }

    // ---- 주머니 ----

    @GameTest(template = FLOOR, batch = "levelzombies_grove_sleep", timeoutTicks = 200)
    public static void sleepPollen(GameTestHelper helper) {
        Tester player = hold(helper, Grove.POLLEN_BAG.get(), 0, "Dust", 0);
        player.setXRot(20);
        LivingEntity enemy = foe(helper, THERE);
        Wolf wolf = (Wolf) dummy(helper, EntityType.WOLF, THERE.west());
        wolf.tame(player);
        LivingEntity boss = dummy(helper, ModMobs.CHLORIS.get(), THERE.south());
        tap(player);
        check(!player.getMainHandItem().isEmpty(), "주머니는 없어지지 않음");
        helper.runAfterDelay(35, () -> {
            check(Spells.has(enemy, Spell.SLEEP), "적은 잠듦");
            check(!Spells.has(wolf, Spell.SLEEP) && !Spells.has(player, Spell.SLEEP), "길들인 늑대와 나는 안 잠듦");
            check(!Spells.has(boss, Spell.SLEEP), "보스는 안 잠듦");
            enemy.invulnerableTime = 0;
            enemy.hurt(DamageSource.GENERIC, 5);
            near(lost(enemy), 10, "자는 적은 두 배");
            check(!Spells.has(enemy, Spell.SLEEP), "맞으면 깸");
            leave(helper, player);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_grove_spark", timeoutTicks = 200)
    public static void sparkPollen(GameTestHelper helper) {
        Tester player = hold(helper, Grove.POLLEN_BAG.get(), 0, "Dust", 2);
        player.setXRot(20);
        LivingEntity enemy = foe(helper, THERE);
        tap(player);
        helper.runAfterDelay(35, () -> near(lost(enemy), 0, "바로 터지지는 않음"));
        helper.runAfterDelay(100, () -> {
            check(lost(enemy) > 0, "조금 뒤에 터짐");
            near(lost(player), 0, "나는 안 다침");
            leave(helper, player);
        });
    }

    // ---- 망치 ----

    @GameTest(template = FLOOR, batch = "levelzombies_grove_roots")
    public static void hammerGrowsBranches(GameTestHelper helper) {
        for (int stage = 1; stage < RootHammer.STAGES; stage++) near(RootHammer.roots(stage).stream().mapToDouble(RootHammer.Root::angle).distinct().count(), stage, stage + "단계의 갈래");
        near(RootHammer.roots(RootHammer.STAGES).size(), 64, "5단계는 서른두 개씩 두 번");
        helper.succeed();
    }

    private static void slams(GameTestHelper helper, int stage, boolean behind) {
        Tester player = hold(helper, Grove.ROOT_HAMMER.get(), stage - 1, "None", 0);
        player.moveTo(player.getX(), player.getY(), player.getZ() + 3, 0, 0);
        LivingEntity front = foe(helper, HERE.south(6)), back = foe(helper, HERE), cow = dummy(helper, EntityType.COW, HERE.south(5).east());
        tap(player);
        helper.runAfterDelay(75, () -> {
            near(lost(front), 8, "앞의 적은 한 번만 맞음");
            near(lost(back), behind ? 8 : 0, stage + "단계에 뒤의 적");
            near(lost(cow), 0, "소는 그대로");
            leave(helper, player);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_grove_hammer", timeoutTicks = 200)
    public static void hammerStrikesAhead(GameTestHelper helper) {
        slams(helper, 1, false);
    }

    @GameTest(template = FLOOR, batch = "levelzombies_grove_hammer_round", timeoutTicks = 200)
    public static void hammerStrikesAround(GameTestHelper helper) {
        slams(helper, 5, true);
    }

    // ---- 얻기와 강화 ----

    @GameTest(template = FLOOR, batch = "levelzombies_grove_drops")
    public static void weaponsComeFromChloris(GameTestHelper helper) {
        check(Grove.dropsOf(ModMobs.CHLORIS.get()).equals(List.of(Grove.SPRING_STAFF.get(), Grove.POLLEN_BAG.get())), "쉬운 클로리스");
        check(Grove.dropsOf(ModMobs.HARD_CHLORIS.get()).equals(List.of(Grove.WILT_STAFF.get(), Grove.ROOT_HAMMER.get())), "하드 클로리스");
        check(Grove.dropsOf(EntityType.ZOMBIE).isEmpty(), "좀비는 안 줌");
        near(Grove.chance(ModMobs.CHLORIS.get()), 0.1, "쉬운 쪽 확률");
        near(Grove.chance(ModMobs.HARD_CHLORIS.get()), 0.2, "하드 쪽 확률");
        helper.succeed();
    }

    @GameTest(template = FLOOR, batch = "levelzombies_grove_anvil", timeoutTicks = 200)
    public static void anvilUpgradesTheStaff(GameTestHelper helper) {
        Tester player = hold(helper, Grove.SPRING_STAFF.get(), 0, "Beast", 1);
        BlockPos place = HERE.south(2);
        helper.setBlock(place, MythItems.GODS_ANVIL.get());
        GodsAnvilEntity anvil = (GodsAnvilEntity) helper.getBlockEntity(place);
        int slot = player.getInventory().selected;
        player.getInventory().add(new ItemStack(Rewards.SHARD.get(), 9));
        anvil.upgrade(player, slot, true);
        helper.runAfterDelay(100, () -> {
            ItemStack staff = player.getInventory().getItem(slot);
            near(DawnRelic.level(staff), 1, "2단계가 됨");
            near(staff.getTag().getInt("Beast"), 1, "고른 신수는 그대로");
            DawnRelic.setLevel(staff, 2);
            anvil.upgrade(player, slot, true);
            check(anvil.work() == GodsAnvilEntity.Work.NONE, "3단계가 끝");
            leave(helper, player);
        });
    }
}
