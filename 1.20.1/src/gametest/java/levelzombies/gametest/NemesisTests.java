package levelzombies.gametest;

import com.mojang.authlib.GameProfile;
import levelzombies.LevelZombies;
import levelzombies.ability.Ability;
import levelzombies.ability.HighAbilities;
import levelzombies.ability.MidAbilities;
import levelzombies.bounty.BountyBoard;
import levelzombies.bounty.Rank;
import levelzombies.data.ZombieData;
import levelzombies.moon.RedMoon;
import levelzombies.myth.MythItems;
import levelzombies.nemesis.Fellows;
import levelzombies.nemesis.FlagStyle;
import levelzombies.nemesis.Lesson;
import levelzombies.nemesis.Nemeses;
import levelzombies.nemesis.NemesisEvents;
import levelzombies.nemesis.NemesisFlag;
import levelzombies.nemesis.NemesisItems;
import levelzombies.nemesis.NemesisToken;
import levelzombies.nemesis.Raid;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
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

/** 숙적과 동료애. 습격은 세계의 시각을 바꾸므로 하나씩 따로 돌린다. */
@GameTestHolder(LevelZombies.ID)
@PrefixGameTestTemplate(false)
public class NemesisTests {
    private static ServerPlayer player(GameTestHelper helper, UUID id, Vec3 place) {
        GameProfile profile = new GameProfile(id, "steve");
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), profile);
        player.connection = new FakePlayer(helper.getLevel(), profile).connection;
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(place.x, place.y, place.z, 0, 0);
        return player;
    }

    private static Vec3 spot(GameTestHelper helper, int x, int z) {
        return Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(x, 2, z)));
    }

    private static void kill(ServerPlayer player, LivingEntity killer) {
        player.setLastHurtByMob(killer);
        player.hurt(player.damageSources().fellOutOfWorld(), 10000);
        check(player.isDeadOrDying(), "플레이어가 죽음");
    }

    private static int abilities(Zombie zombie) {
        return ZombieData.get(zombie).abilities().keySet().stream().mapToInt(ability -> ZombieData.get(zombie).ownLevel(ability)).sum();
    }

    // ---- 동료애 ----

    @GameTest(template = FLOOR, batch = "levelzombies_fellow_1", timeoutTicks = 100)
    public static void fellowsInherit(GameTestHelper helper) {
        Zombie zombie = plain(helper, 1), near = plain(helper, 0), called = plain(helper, 0), far = plain(helper, 0);
        give(zombie, MidAbilities.FELLOWSHIP, 1);
        ZombieData data = ZombieData.get(zombie);
        int level = data.level(), had = abilities(zombie);
        double health = zombie.getMaxHealth() * data.healthScale();
        near.setPos(near.getX() + 2, near.getY(), near.getZ());
        far.setPos(far.getX() + 8, far.getY(), far.getZ());
        ZombieData.get(called).makeMinion(zombie.getUUID(), Long.MAX_VALUE);
        for (Zombie one : List.of(near, called, far)) one.hurt(one.damageSources().generic(), 10000);
        near(data.fellows.count(), 0, "넋이 닿기 전");
        helper.runAfterDelay(25, () -> {
            near(data.fellows.count(), 1, "가까이에서 죽은, 불려 나오지 않은 좀비만");
            near(abilities(zombie), had + 1, "능력 하나");
            near(data.level(), level, "레벨은 그대로");
            check(zombie.getMaxHealth() * data.healthScale() >= health + 5 - 0.01, "최대 체력 " + zombie.getMaxHealth());
            for (int i = 0; i < 15; i++) Fellows.inherit(zombie, data);
            near(data.fellows.count(), Fellows.MOST, "열 번까지");
            ZombieData copy = ZombieData.get(plain(helper, 0));
            copy.load(data.save());
            check(copy.fellows.gained().equals(data.fellows.gained()), "저장하고 불러오기");
            helper.getLevel().getEntitiesOfClass(Zombie.class, new AABB(helper.absolutePos(new BlockPos(3, 2, 3))).inflate(12)).forEach(Entity::discard);
            helper.succeed();
        });
    }

    // ---- 숙적 ----

    @GameTest(template = FLOOR, batch = "levelzombies_nemesis_1")
    public static void remembersTheName(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Nemeses nemeses = Nemeses.get(level.getServer());
        UUID id = UUID.randomUUID();
        Zombie first = plain(helper, 0), second = plain(helper, 0), minion = plain(helper, 0);
        ZombieData data = ZombieData.get(first);
        ZombieData.get(minion).makeMinion(first.getUUID(), Long.MAX_VALUE);
        kill(player(helper, id, spot(helper, 1, 1)), minion);
        Nemeses.Feud feud = nemeses.of(id);
        check(feud != null && feud.zombie().equals(first.getUUID()), "소환수가 죽여도 부른 좀비가 기억함");
        near(feud.due(), Nemeses.today(level.getServer()) + 2, "쳐들어오는 날");
        check(data.grudge.isNemesis() && data.grudge.name().equals("steve") && data.grudge.stage() == 0, "이름과 단계");
        check(data.bounty.rank() == Rank.WANTED && first.isPersistenceRequired(), "현상수배되고 사라지지 않음");
        kill(player(helper, id, spot(helper, 1, 1)), second);
        check(!ZombieData.get(second).grudge.isNemesis() && nemeses.of(id) == feud, "한 사람에 한 마리");
        ZombieData copy = ZombieData.get(second);
        copy.load(data.save());
        check(copy.grudge.owner().equals(id), "저장하고 불러오기");
        nemeses.end(feud);
        List.of(first, second, minion).forEach(Entity::discard);
        helper.succeed();
    }

    /** 시험장이 바다여도 좀비가 설 땅이 있어야 한다. */
    private static void floor(ServerLevel level, BlockPos middle, Block block) {
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-40, 0, -40), middle.offset(40, 0, 40))) level.setBlock(pos, block.defaultBlockState(), 2);
    }

    private static int dropped(ServerLevel level, Vec3 place, Item item) {
        return level.getEntitiesOfClass(ItemEntity.class, new AABB(place, place).inflate(8)).stream().map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static void run(ServerLevel level, long day, int hour, int times, ServerPlayer... players) {
        level.setDayTime((day - 1) * RedMoon.DAY + hour);
        for (int i = 0; i < times; i++) NemesisEvents.onSecond(level, List.of(players));
    }

    /** 편지, 습격, 결투, 패배, 다시 습격, 복수까지 */
    @GameTest(template = FLOOR, batch = "levelzombies_nemesis_2", timeoutTicks = 200)
    public static void raidDuelAndRevenge(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Nemeses nemeses = Nemeses.get(level.getServer());
        long before = level.getDayTime();
        UUID id = UUID.randomUUID();
        ServerPlayer steve = player(helper, id, spot(helper, 1, 1));
        BlockPos middle = steve.blockPosition().atY(199);
        Vec3 arena = new Vec3(middle.getX() + 0.5, 200, middle.getZ() + 0.5);
        floor(level, middle, Blocks.STONE);
        Runnable clean = () -> {
            if (nemeses.of(id) != null) nemeses.end(nemeses.of(id));
            NemesisEvents.onSecond(level, List.of());
            level.getEntitiesOfClass(Zombie.class, new AABB(middle).inflate(60)).forEach(Entity::discard);
            level.getEntitiesOfClass(ItemEntity.class, new AABB(middle).inflate(60)).forEach(Entity::discard);
            floor(level, middle, Blocks.AIR);
            level.setDayTime(before);
        };
        try {
            level.setDayTime(18000);
            Zombie zombie = plain(helper, 1);
            zombie.setPos(arena.x + 3, arena.y, arena.z);
            give(zombie, HighAbilities.ABSORPTION, 6);
            steve.setPos(arena.x, arena.y, arena.z);
            zombie.hurt(steve.damageSources().playerAttack(steve), 2);
            steve.getInventory().setItem(5, new ItemStack(Items.DIAMOND, 7));
            kill(steve, zombie);
            Nemeses.Feud feud = nemeses.of(id);
            near(feud.due(), 3, "사흘째");

            steve = player(helper, id, arena);
            run(level, 2, 10000, 1, steve);
            check(!feud.lettered(), "저녁이 되기 전에는 편지가 없음");
            run(level, 2, 11100, 1, steve);
            check(feud.lettered(), "편지");
            near(feud.stage(), 1, "하루 뒤의 단계");
            run(level, 3, 13000, 1, steve);
            check(NemesisEvents.blocksSleep(level, steve) && NemesisEvents.raid(id) == null, "잘 수 없지만 아직 오지 않음");
            run(level, 3, 13600, 1, steve);
            Raid raid = NemesisEvents.raid(id);
            check(raid != null, "습격");
            near(raid.gang().size(), 4, "우두머리의 부하");
            Zombie nemesis = (Zombie) level.getEntity(feud.zombie());
            ZombieData data = ZombieData.get(nemesis);
            near(data.grudge.stage(), 2, "이틀 뒤의 단계");
            check(data.grudge.lessons().equals(List.of(Lesson.THORNS)) && data.level(Lesson.THORNS.ability()) >= 2, "칼에 맞아 배운 능력");
            check(data.level() >= 9, "단계마다 네 레벨 " + data.level());
            run(level, 3, 13700, 30, steve);
            check(!raid.dueling(), "부하가 살아 있으면 결투가 아님");
            float full = nemesis.getHealth();
            nemesis.invulnerableTime = 0;
            nemesis.hurt(steve.damageSources().generic(), 10);
            float guarded = full - nemesis.getHealth();
            raid.gang().forEach(Entity::discard);
            run(level, 3, 13800, 2, steve);
            check(raid.dueling(), "부하가 없으면 결투");
            full = nemesis.getHealth();
            nemesis.invulnerableTime = 0;
            nemesis.hurt(steve.damageSources().generic(), 10);
            near((full - nemesis.getHealth()) / guarded, 2, "부하가 있으면 절반만 다침");

            kill(steve, nemesis);
            near(feud.stage(), 3, "찾아와서 이기면 원한의 왕");
            near(feud.due(), 6, "이틀 쉬고 다시");
            check(NemesisEvents.raid(id) == null, "습격이 끝남");
            helper.runAfterDelay(55, () -> {
                try {
                    check(feud.stored() && nemesis.isRemoved(), "물러남");
                    BlockPos home = BountyBoard.get(level.getServer()).find(feud.zombie()) == null ? null : BountyBoard.get(level.getServer()).find(feud.zombie()).place();
                    check(home != null, "전단은 그대로");
                    ServerPlayer again = player(helper, id, arena);
                    run(level, 5, 11100, 1, again);
                    check(feud.lettered(), "다시 온 편지");
                    // 살던 곳에 사람이 가까이 있어서 다시 나왔다.
                    check(level.getEntity(feud.zombie()) instanceof Zombie, "다시 나옴");
                    run(level, 6, 13600, 1, again);
                    Zombie king = (Zombie) level.getEntity(feud.zombie());
                    near(NemesisEvents.raid(id).gang().size(), 6, "왕의 부하");
                    near(ZombieData.get(king).grudge.stage(), 3, "왕의 단계");
                    near(ZombieData.get(king).grudge.lessons().size(), 2, "배운 능력 둘");
                    check(!ZombieData.get(king).stomach().isEmpty(), "삼킨 짐을 가지고 있음");
                    Vec3 grave = king.position();
                    again.setPos(grave.x + 1, grave.y, grave.z);
                    king.invulnerableTime = 0;
                    king.hurt(again.damageSources().playerAttack(again), 1_000_000);
                    check(king.isDeadOrDying() && nemeses.of(id) == null && NemesisEvents.raid(id) == null, "복수");
                    near(dropped(level, grave, NemesisItems.TOKEN.get()), 1, "증표");
                    near(dropped(level, grave, NemesisItems.FLAG.get()), 1, "깃발");
                    near(dropped(level, grave, NemesisItems.CROWN.get()), 1, "왕관");
                    near(dropped(level, grave, Items.DIAMOND), 7, "돌려받은 짐");
                    int cubes = dropped(level, grave, MythItems.CUBE.get());
                    check(cubes >= 4, "큐브 " + cubes);
                } finally {
                    clean.run();
                }
                helper.succeed();
            });
        } catch (RuntimeException | Error broken) {
            clean.run();
            throw broken;
        }
    }

    /** 가까이에 서면 칼을 내려치고, 칼이 박힌 동안에는 더 다친다. */
    @GameTest(template = FLOOR, batch = "levelzombies_nemesis_3", timeoutTicks = 260)
    public static void slamsAndSticks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        level.setDayTime(18000);
        Nemeses nemeses = Nemeses.get(level.getServer());
        UUID id = UUID.randomUUID();
        Zombie zombie = plain(helper, 0);
        kill(player(helper, id, spot(helper, 1, 1)), zombie);
        Nemeses.Feud feud = nemeses.of(id);
        long day = Nemeses.today(level.getServer());
        LivingEntity golem = EntityType.IRON_GOLEM.create(level);
        Vec3 place = spot(helper, 6, 3);
        golem.moveTo(place.x, place.y, place.z);
        ((net.minecraft.world.entity.Mob) golem).setNoAi(true);
        level.addFreshEntity(golem);
        // 하루가 지난 것으로 친다.
        level.setDayTime(day * RedMoon.DAY + 18000);
        NemesisEvents.onSecond(level, List.of());
        zombie.setNoAi(false);
        float[] health = {golem.getHealth()};
        helper.onEachTick(() -> zombie.setTarget(golem));
        helper.succeedWhen(() -> {
            near(ZombieData.get(zombie).grudge.stage(), 1, "단계");
            check(golem.getHealth() < health[0] - zombie.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) * 1.2, "내려치기 " + golem.getHealth());
            nemeses.end(feud);
            zombie.discard();
            golem.discard();
        });
    }

    // ---- 보상 ----

    @GameTest(template = FLOOR, batch = "levelzombies_nemesis_4", timeoutTicks = 120)
    public static void tokenPowers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = player(helper, UUID.randomUUID(), spot(helper, 2, 2));
        level.addNewPlayer(player);
        Zombie zombie = plain(helper, 0);
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        NemesisToken.carve(sword, NemesisToken.of(3, List.of(Lesson.THORNS, Lesson.MAGIC)));
        check(NemesisToken.powers(sword).equals(List.of(Lesson.THORNS, Lesson.MAGIC)), "새긴 힘");
        player.setItemInHand(InteractionHand.MAIN_HAND, sword);
        // 막 들어온 사람은 3초 동안 다치지 않는다.
        helper.runAfterDelay(70, () -> {
            try {
                player.setHealth(20);
                player.invulnerableTime = 0;
                player.hurt(player.damageSources().magic(), 10);
                near(player.getHealth(), 14, "마법막이");
                player.setHealth(20);
                player.invulnerableTime = 0;
                float health = zombie.getHealth();
                player.hurt(player.damageSources().mobAttack(zombie), 10);
                check(zombie.getHealth() < health, "가시");
            } finally {
                level.removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
                zombie.discard();
            }
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void flagKeepsItsStyle(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(5, 2, 5));
        level.setBlock(pos, NemesisItems.FLAG_BLOCK.get().defaultBlockState(), 3);
        CompoundTag tag = new CompoundTag();
        tag.putInt("Style", FlagStyle.NECRO.ordinal());
        tag.putString("Name", "steve");
        level.getBlockEntity(pos).load(tag);
        List<ItemStack> drops = Block.getDrops(level.getBlockState(pos), level, pos, level.getBlockEntity(pos));
        near(drops.size(), 1, "떨어진 깃발");
        check(NemesisFlag.style(drops.get(0)) == FlagStyle.NECRO, "모양이 그대로");
        level.removeBlock(pos.below(), false);
        check(level.getBlockState(pos).isAir(), "받친 블록이 없어지면 떨어짐");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void everyLessonExists(GameTestHelper helper) {
        for (Lesson lesson : Lesson.values()) {
            Ability ability = lesson.ability();
            check(ability != null, "배울 능력이 없음 " + lesson);
        }
        helper.succeed();
    }
}
