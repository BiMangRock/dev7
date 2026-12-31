package levelzombies.gametest;

import com.mojang.authlib.GameProfile;
import levelzombies.LevelZombies;
import levelzombies.ability.Abilities;
import levelzombies.ability.Ability;
import levelzombies.data.Kind;
import levelzombies.data.ZombieData;
import levelzombies.dex.Dex;
import levelzombies.dex.DexBook;
import levelzombies.dex.DexEvents;
import levelzombies.dex.DexItems;
import levelzombies.dex.DexNotes;
import levelzombies.growth.Growth;
import levelzombies.growth.ZombieStats;
import levelzombies.moon.Horde;
import levelzombies.moon.MoonChest;
import levelzombies.moon.MoonEvents;
import levelzombies.moon.RedMoon;
import levelzombies.myth.MythConfig;
import levelzombies.myth.MythItems;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

import static levelzombies.gametest.ZombieTests.FLOOR;
import static levelzombies.gametest.ZombieTests.check;
import static levelzombies.gametest.ZombieTests.give;
import static levelzombies.gametest.ZombieTests.near;
import static levelzombies.gametest.ZombieTests.plain;

/** 좀비 도감과 붉은 달. 붉은 달은 세계의 시각을 바꾸므로 하나씩 따로 돌린다. */
@GameTestHolder(LevelZombies.ID)
@PrefixGameTestTemplate(false)
public class DexTests {
    private static void floor(ServerLevel level, BlockPos middle, Block block) {
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-36, 0, -36), middle.offset(36, 0, 36))) level.setBlock(pos, block.defaultBlockState(), 2);
    }

    private static final long TENTH = 9L * RedMoon.DAY;

    private static ServerPlayer reader(GameTestHelper helper, String name, double x, double z) {
        GameProfile profile = new GameProfile(UUID.randomUUID(), name);
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), profile);
        player.connection = new FakePlayer(helper.getLevel(), profile).connection;
        player.setGameMode(GameType.SURVIVAL);
        Vec3 place = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(0, 2, 0)));
        player.moveTo(place.x + x, place.y, place.z + z, 0, 0);
        return player;
    }

    private static int count(Player player, Item item) {
        return player.getInventory().items.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    // ---- 도감 ----

    @GameTest(template = FLOOR)
    public static void dexHoldsEverything(GameTestHelper helper) {
        near(Dex.FOES.stream().mapToInt(chapter -> chapter.entries().size()).sum(), 19, "좀비 수");
        near(Dex.size(), 19 + Abilities.all().size(), "좀비와 능력 수");
        for (Ability ability : Abilities.all()) check(Dex.all().containsKey(ability.id), "도감에 없는 능력 " + ability.id);
        for (Dex.Entry entry : Dex.all().values()) {
            check(Language.getInstance().has("levelzombies.dex." + entry.id()), "설명이 없음: " + entry.id());
            check(Language.getInstance().has("levelzombies.dex." + entry.id() + ".size"), "특징이 없음: " + entry.id());
            check(!entry.name().getString().contains("levelzombies."), "이름이 없음: " + entry.id());
            check(DexTests.class.getClassLoader().getResource("assets/levelzombies/" + entry.icon().getPath()) != null, "그림이 없음: " + entry.icon());
        }
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void dexFillsByMeetingAndSlaying(GameTestHelper helper) {
        ServerPlayer player = reader(helper, "reader", 1, 1);
        Zombie zombie = plain(helper, 2);
        give(zombie, Abilities.VENOM, 1);
        near(DexNotes.get(player, "foe_grade_2").met(), 0, "만나기 전");
        DexEvents.look(player);
        DexEvents.look(player);
        near(DexNotes.get(player, "foe_grade_2").met(), 1, "같은 좀비는 한 번만");
        near(DexNotes.get(player, "venom").met(), 1, "가진 능력");
        check(!DexNotes.get(player, "foe_grade_2").known(), "잡기 전에는 설명을 모름");
        give(zombie, Abilities.SWIFT, 1);
        DexEvents.look(player);
        near(DexNotes.get(player, "swift").met(), 1, "나중에 얻은 능력");
        near(DexNotes.get(player, "venom").met(), 1, "이미 본 능력은 더 세지 않음");
        zombie.hurt(DamageSource.playerAttack(player), 10000);
        near(DexNotes.get(player, "foe_grade_2").slain(), 1, "잡은 수");
        near(DexNotes.get(player, "swift").slain(), 1, "잡은 능력");
        check(DexNotes.get(player, "foe_grade_2").known(), "잡으면 설명을 앎");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void dexKnowsEveryFoe(GameTestHelper helper) {
        for (Kind kind : Kind.values()) {
            Zombie zombie = Growth.summon(helper.getLevel(), Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(3, 2, 3))), 0, 4, 1, kind, MobSpawnType.COMMAND);
            check(Dex.all().containsKey(Dex.foe(zombie)), "도감에 없는 좀비 " + Dex.foe(zombie));
            if (zombie.getVehicle() != null) zombie.getVehicle().discard();
            zombie.discard();
        }
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void dexGiftsComeOnce(GameTestHelper helper) {
        ServerPlayer player = reader(helper, "reader", 1, 1);
        DexNotes.fill(player, 24);
        check(!DexEvents.claim(player, 0), "아직 25%가 아님");
        DexNotes.fill(player, 25);
        check(DexEvents.claim(player, 0), "25% 보상");
        near(count(player, MythItems.ESSENCE.get()), 10, "정수");
        check(!DexEvents.claim(player, 0), "두 번 받을 수 없음");
        check(!DexEvents.claim(player, 1) && !DexEvents.claim(player, 9) && !DexEvents.claim(player, -1), "아직 받을 수 없는 보상");
        DexNotes.fill(player, 99);
        check(!DexEvents.claim(player, 3), "하나라도 비면 마지막 보상은 없음");
        DexNotes.fill(player, 100);
        check(DexEvents.claim(player, 3) && DexNotes.isMaster(player), "칭호");
        player.refreshDisplayName();
        check(player.getDisplayName().getString().contains("reader") && player.getDisplayName().getString().startsWith("["), "이름 앞의 칭호");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void dexIsShared(GameTestHelper helper) {
        ServerPlayer one = reader(helper, "one", 1, 1), two = reader(helper, "two", 2, 1);
        DexNotes.fill(one, 10);
        int filled = DexNotes.all(one).size();
        ItemStack book = new ItemStack(DexItems.BOOK.get());
        one.setItemInHand(InteractionHand.MAIN_HAND, book);
        ((DexBook) book.getItem()).interactLivingEntity(book, one, two, InteractionHand.MAIN_HAND);
        near(DexNotes.all(two).size(), 0, "책을 들지 않은 친구");
        two.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(DexItems.BOOK.get()));
        ((DexBook) book.getItem()).interactLivingEntity(book, one, two, InteractionHand.MAIN_HAND);
        near(DexNotes.all(two).size(), filled, "나눠 받은 수");
        check(DexNotes.get(two, "foe_grade_0").known() && DexNotes.get(two, "foe_grade_0").slain() == 0, "설명은 받고 잡은 수는 그대로");
        helper.succeed();
    }

    // ---- 붉은 달 ----

    @GameTest(template = FLOOR)
    public static void moonCalendar(GameTestHelper helper) {
        check(!RedMoon.isDue(3) && !RedMoon.isDue(9) && RedMoon.isDue(10) && !RedMoon.isDue(11) && RedMoon.isDue(17) && RedMoon.isDue(24), "10일째와 그 뒤 7일마다");
        near(RedMoon.next(10), 7, "10일째에서 다음까지");
        near(RedMoon.next(12), 5, "12일째에서 다음까지");
        near(RedMoon.next(1), 9, "첫날에서 다음까지");
        near(RedMoon.day(TENTH + 13000), 10, "열흘째 밤");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void moonChestLoot(GameTestHelper helper) {
        near(MoonChest.loot(0, false, helper.getLevel().getRandom()).get(0).getCount(), 8, "아무것도 못 잡았을 때의 정수");
        near(MoonChest.loot(500, true, helper.getLevel().getRandom()).get(0).getCount(), 32, "정수의 상한");
        near(MoonChest.loot(20, true, helper.getLevel().getRandom()).get(1).getCount(), 4, "대장을 잡은 큐브");
        helper.succeed();
    }

    /** 뜨고, 물결마다 몰려오고, 마지막에 대장이 나오고, 새벽에 흩어지며 상자를 준다. */
    @GameTest(template = FLOOR, batch = "levelzombies_moon_1")
    public static void moonNight(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = level.getDayTime();
        ServerPlayer brave = reader(helper, "brave", 1, 1), weak = reader(helper, "weak", 2, 2);
        List<ServerPlayer> players = List.of(brave, weak);
        RedMoon moon = RedMoon.get(level.getServer());
        // 시험장이 바다여도 좀비가 설 땅이 있어야 한다.
        BlockPos middle = brave.blockPosition().atY(199);
        players.forEach(player -> player.setPos(middle.getX() + 0.5, 200, middle.getZ() + 0.5));
        floor(level, middle, Blocks.STONE);
        try {
            level.setDayTime(TENTH + 12000);
            MoonEvents.onSecond(level, players);
            check(!moon.isUp() && MoonEvents.blocksSleep(level), "낮에는 뜨지 않지만 잘 수 없음");
            level.setDayTime(TENTH + RedMoon.RISE);
            MoonEvents.onSecond(level, players);
            check(moon.isUp(), "밤이 되면 뜸");
            MoonEvents.onSecond(level, players);
            near(horde(level).size(), 0, "첫 물결 전");
            level.setDayTime(TENTH + 13400);
            for (int i = 0; i < 40; i++) MoonEvents.onSecond(level, players);
            int first = horde(level).size();
            check(first >= 10 && first <= 28, "첫 물결의 수 " + first);
            check(horde(level).stream().allMatch(zombie -> ZombieData.get(zombie).grade() <= 3 && zombie.getTarget() != null), "첫 물결의 등급과 표적");

            weak.hurt(DamageSource.OUT_OF_WORLD, 10000);
            check(weak.isDeadOrDying(), "쓰러짐");
            horde(level).forEach(Zombie::discard);
            level.setDayTime(TENTH + 19700);
            for (int i = 0; i < 230; i++) MoonEvents.onSecond(level, players);
            List<Zombie> last = horde(level);
            check(last.size() <= MythConfig.RED_MOON_MOST.get(), "한꺼번에 있는 수 " + last.size());
            List<Zombie> captains = last.stream().filter(zombie -> ZombieData.get(zombie).captain() > 0).toList();
            near(captains.size(), 1, "핏빛 대장");
            captains.get(0).hurt(DamageSource.playerAttack(brave), 1_000_000);
            check(captains.get(0).isDeadOrDying() || ZombieData.get(captains.get(0)).fallenUntil() > 0, "대장이 쓰러짐");

            level.setDayTime(TENTH + RedMoon.DAWN);
            MoonEvents.onSecond(level, players);
            check(!moon.isUp() && !MoonEvents.blocksSleep(level), "새벽");
            near(horde(level).size(), 0, "새벽에 남은 무리");
            near(count(brave, DexItems.CHEST.get()), 1, "버틴 사람의 상자");
            near(count(weak, DexItems.CHEST.get()), 0, "쓰러진 사람의 상자");
            level.setDayTime(TENTH + RedMoon.RISE);
            MoonEvents.onSecond(level, players);
            check(!moon.isUp(), "하룻밤에 한 번만");
        } finally {
            horde(level).forEach(Zombie::discard);
            floor(level, middle, Blocks.AIR);
            level.setDayTime(before);
            MoonEvents.onSecond(level, List.of());
        }
        helper.succeed();
    }

    private static List<Zombie> horde(ServerLevel level) {
        return List.copyOf(level.getEntities(net.minecraft.world.entity.EntityType.ZOMBIE, zombie -> zombie.isAlive() && Horde.nightOf(zombie) > 0));
    }

    /** 고리 안의 사람만 맞는다. */
    @GameTest(template = FLOOR, batch = "levelzombies_moon_2", timeoutTicks = 120)
    public static void captainRoars(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Zombie captain = plain(helper, 5);
        float health = captain.getMaxHealth() * ZombieData.get(captain).healthScale();
        ZombieData.get(captain).crown(1);
        ZombieStats.refresh(captain, ZombieData.get(captain));
        near(captain.getMaxHealth() * ZombieData.get(captain).healthScale() / health, 6, "대장의 체력");
        near(ZombieData.get(captain).bodyScale(), 1.6, "대장의 크기");
        ServerPlayer close = reader(helper, "close", 2, 2), far = reader(helper, "far", 14, 3);
        // 세계에 넣어야 둘레에서 찾을 수 있다.
        for (ServerPlayer player : List.of(close, far)) level.addNewPlayer(player);
        // 막 들어온 사람은 3초 동안 다치지 않는다.
        helper.runAfterDelay(70, () -> {
            close.setHealth(close.getMaxHealth());
            far.setHealth(far.getMaxHealth());
            Horde.roar(captain);
            boolean hurt = close.getHealth() < close.getMaxHealth(), safe = far.getHealth() == far.getMaxHealth();
            for (ServerPlayer player : List.of(close, far)) level.removePlayerImmediately(player, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            captain.discard();
            check(hurt, "고리 안의 사람");
            check(safe, "고리 밖의 사람");
            helper.succeed();
        });
    }
}
