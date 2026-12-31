package levelzombies.gametest;

import com.mojang.authlib.GameProfile;
import levelzombies.LevelZombies;
import levelzombies.ability.HighAbilities;
import levelzombies.bounty.BountyBoard;
import levelzombies.bounty.BountyEvents;
import levelzombies.bounty.Guide;
import levelzombies.bounty.Rank;
import levelzombies.myth.MythGear;
import levelzombies.myth.MythItems;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.entity.player.PlayerEvent;
import levelzombies.data.ZombieData;
import levelzombies.growth.Devouring;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

import static levelzombies.gametest.ZombieTests.FLOOR;
import static levelzombies.gametest.ZombieTests.area;
import static levelzombies.gametest.ZombieTests.check;
import static levelzombies.gametest.ZombieTests.give;
import static levelzombies.gametest.ZombieTests.near;
import static levelzombies.gametest.ZombieTests.plain;

/** [흡수] 플레이어를 죽인 좀비가 단계에 맞게 복사하고 가져가고, 죽으면 돌려주는지. 흩어진 구슬이 옆 시험에 섞이지 않게 하나씩 따로 돌린다. */
@GameTestHolder(LevelZombies.ID)
@PrefixGameTestTemplate(false)
public class FeastTests {
    /** 10레벨이 죽으면 70을 떨어뜨린다. */
    private static final int LEVEL = 10, DROPPED = 70;

    private static Zombie eater(GameTestHelper helper, int stage) {
        Zombie zombie = plain(helper, 0);
        zombie.setNoAi(true);
        if (stage > 0) give(zombie, HighAbilities.ABSORPTION, stage);
        return zombie;
    }

    /** 핫바에 철 검, 인벤토리에 다이아몬드 5개, 몸에 철 흉갑, 왼손에 방패 */
    private static Player victim(GameTestHelper helper) {
        // makeMockPlayer는 아이템을 떨어뜨리지 않고 두 번 죽는다. 접속만 가짜인 진짜 서버 플레이어를 쓴다.
        GameProfile profile = new GameProfile(UUID.randomUUID(), "victim");
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), profile);
        player.connection = new FakePlayer(helper.getLevel(), profile).connection;
        Vec3 place = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 1)));
        player.moveTo(place.x, place.y, place.z, 0, 0);
        player.experienceLevel = LEVEL;
        player.getInventory().setItem(0, new ItemStack(Items.IRON_SWORD));
        player.getInventory().setItem(20, new ItemStack(Items.DIAMOND, 5));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
        // 가짜 플레이어는 틱이 돌지 않아서 장비의 수치를 직접 붙인다.
        player.getAttributes().addTransientAttributeModifiers(player.getMainHandItem().getAttributeModifiers(EquipmentSlot.MAINHAND));
        player.getAttributes().addTransientAttributeModifiers(player.getItemBySlot(EquipmentSlot.CHEST).getAttributeModifiers(EquipmentSlot.CHEST));
        return player;
    }

    /** 때려서 얻은 경험치가 섞이지 않게, 때린 기록만 남기고 다른 것으로 죽인다. */
    private static void kill(Player player, LivingEntity killer) {
        player.setLastHurtByMob(killer);
        player.hurt(player.damageSources().fellOutOfWorld(), 10000);
        check(player.isDeadOrDying(), "플레이어가 죽음");
    }

    /** 1레벨부터 얻은 경험치를 모두 합친 것 */
    private static float gained(Zombie zombie) {
        ZombieData data = ZombieData.get(zombie);
        float sum = data.experience();
        for (int level = 1; level < data.level(); level++) sum += 10 + 5 * (level - 1);
        return sum;
    }

    private static List<ExperienceOrb> orbs(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, area(helper));
    }

    private static int experience(GameTestHelper helper) {
        return orbs(helper).stream().mapToInt(orb -> orb.getValue() * orb.saveWithoutId(new CompoundTag()).getInt("Count")).sum();
    }

    private static int dropped(GameTestHelper helper, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, area(helper)).stream().map(ItemEntity::getItem)
                .filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static void items(GameTestHelper helper, int hotbar, int others, String when) {
        near(dropped(helper, Items.IRON_SWORD), hotbar, when + " 철 검");
        near(dropped(helper, Items.DIAMOND), others * 5, when + " 다이아몬드");
        near(dropped(helper, Items.IRON_CHESTPLATE), others, when + " 흉갑");
        near(dropped(helper, Items.SHIELD), others, when + " 방패");
    }

    /** 사라지지 않는 좀비와 아이템이 뒤에 도는 시험에 섞이지 않게 치운다. */
    private static void finish(GameTestHelper helper) {
        for (Zombie zombie : helper.getLevel().getEntitiesOfClass(Zombie.class, area(helper).inflate(16))) {
            if (ZombieData.ready(zombie) != null) ZombieData.ready(zombie).stomach().empty();
            zombie.discard();
        }
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, area(helper).inflate(16)).forEach(ItemEntity::discard);
        helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, area(helper).inflate(16)).forEach(ExperienceOrb::discard);
        helper.succeed();
    }

    private static int stage(Zombie zombie) {
        return ZombieData.get(zombie).level(HighAbilities.ABSORPTION);
    }

    @GameTest(template = FLOOR, batch = "levelzombies_feast_1")
    public static void lowStagesOnlyCopy(GameTestHelper helper) {
        Zombie zombie = eater(helper, 1);
        ZombieData data = ZombieData.get(zombie);
        double health = zombie.getMaxHealth(), attack = zombie.getAttributeValue(Attributes.ATTACK_DAMAGE), armor = zombie.getAttributeValue(Attributes.ARMOR);
        kill(victim(helper), zombie);
        near(zombie.getMaxHealth(), health + 20, "1단계 체력");
        near(zombie.getAttributeValue(Attributes.ATTACK_DAMAGE), attack, "1단계 공격력은 그대로");
        near(stage(zombie), 2, "한 단계 오름");
        kill(victim(helper), zombie);
        near(zombie.getMaxHealth(), health + 40, "2단계 체력");
        near(zombie.getAttributeValue(Attributes.ATTACK_DAMAGE), attack + 6, "2단계 공격력");
        near(zombie.getAttributeValue(Attributes.ARMOR), armor + 6, "2단계 방어력");
        near(gained(zombie), 0, "2단계까지 경험치 없음");
        kill(victim(helper), zombie);
        near(gained(zombie), DROPPED, "3단계는 경험치 복사");
        near(experience(helper), 3 * DROPPED, "플레이어의 경험치도 떨어짐");
        items(helper, 3, 3, "3단계까지");
        near(stage(zombie), 4, "4단계가 됨");
        check(data.stomach().isEmpty() && data.stomach().victims().values().stream().noneMatch(one -> one.robbed()), "빼앗은 것이 없음");
        check(zombie.isPersistenceRequired(), "저절로 사라지지 않음");
        finish(helper);
    }

    @GameTest(template = FLOOR, batch = "levelzombies_feast_2", timeoutTicks = 200)
    public static void fourthStageTakesExperienceAndGivesItBack(GameTestHelper helper) {
        Zombie zombie = eater(helper, 4);
        kill(victim(helper), zombie);
        near(experience(helper), DROPPED, "먼저 땅에 떨어짐");
        items(helper, 1, 1, "4단계");
        Player thief = helper.makeMockPlayer();
        orbs(helper).forEach(orb -> orb.playerTouch(thief));
        near(thief.totalExperience, 0, "가로채지 못함");
        helper.runAfterDelay(110, () -> {
            near(experience(helper), 0, "땅에 남지 않음");
            near(gained(zombie), DROPPED, "모두 먹음");
            near(ZombieData.get(zombie).stomach().experience(), DROPPED, "뱃속에 기억");
            ZombieData.get(zombie).makeRewardless();
            zombie.hurt(zombie.damageSources().fellOutOfWorld(), 10000);
            near(experience(helper), DROPPED, "잡으면 되찾음");
            finish(helper);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_feast_3")
    public static void fifthTakesHotbarSixthTakesAll(GameTestHelper helper) {
        Zombie zombie = eater(helper, 5);
        kill(victim(helper), zombie);
        items(helper, 0, 1, "5단계는 핫바만");
        near(stage(zombie), 6, "6단계가 됨");
        kill(victim(helper), zombie);
        items(helper, 0, 1, "6단계는 모두");
        near(stage(zombie), 6, "6단계가 끝");
        // 껐다 켜도 남는다.
        ZombieData data = ZombieData.get(zombie), loaded = new ZombieData();
        loaded.load(data.save());
        near(loaded.stomach().items().size(), data.stomach().items().size(), "저장한 아이템");
        near(loaded.stomach().health(), 40, "저장한 체력");
        check(loaded.stomach().last().equals(data.stomach().last()) && !loaded.stomach().last().isEmpty(), "저장한 이름");
        zombie.hurt(zombie.damageSources().fellOutOfWorld(), 10000);
        items(helper, 2, 2, "잡으면 되찾음");
        check(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area(helper)).stream().filter(item -> item.getItem().is(Items.IRON_SWORD))
                .allMatch(item -> item.isInvulnerable()), "용암에 타지 않음");
        helper.runAfterDelay(30, () -> {
            // 흩어져서 세는 곳 밖으로 굴러가기도 한다.
            check(dropped(helper, Items.IRON_SWORD) <= 2 && dropped(helper, Items.DIAMOND) <= 10, "두 번 나오지 않음");
            finish(helper);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_feast_4", timeoutTicks = 100)
    public static void vanishingGivesBackAndTwinsHaveNothing(GameTestHelper helper) {
        Zombie zombie = eater(helper, 6);
        kill(victim(helper), zombie);
        items(helper, 0, 0, "모두 가져감");
        give(zombie, HighAbilities.TWIN, 1);
        HighAbilities.TWIN.onGain(zombie, ZombieData.get(zombie), 1);
        helper.runAfterDelay(5, () -> {
            Zombie twin = helper.getLevel().getEntitiesOfClass(Zombie.class, area(helper)).stream().filter(other -> other != zombie).findAny().orElse(null);
            check(twin != null, "쌍둥이가 나옴");
            check(ZombieData.get(twin).stomach().isEmpty(), "쌍둥이는 아이템이 없음");
            near(ZombieData.get(twin).stomach().health(), 20, "쌍둥이도 힘은 같음");
            twin.discard();
            zombie.discard();
            helper.runAfterDelay(3, () -> {
                items(helper, 1, 1, "사라져도 돌려줌");
                finish(helper);
            });
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_feast_5", timeoutTicks = 100)
    public static void drownedKeepsTheLoot(GameTestHelper helper) {
        Zombie zombie = eater(helper, 6);
        kill(victim(helper), zombie);
        Zombie drowned = zombie.convertTo(net.minecraft.world.entity.EntityType.DROWNED, true);
        net.minecraftforge.event.ForgeEventFactory.onLivingConvert(zombie, drowned);
        helper.runAfterDelay(5, () -> {
            items(helper, 0, 0, "변할 때 흘리지 않음");
            near(ZombieData.get(drowned).stomach().items().size(), 4, "새 몸이 넘겨받음");
            drowned.hurt(drowned.damageSources().fellOutOfWorld(), 10000);
            items(helper, 1, 1, "잡으면 되찾음");
            finish(helper);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_feast_6", timeoutTicks = 200)
    public static void summonerEatsForItsMinion(GameTestHelper helper) {
        Zombie owner = eater(helper, 4), minion = eater(helper, 0);
        ZombieData.get(minion).makeMinion(owner.getUUID(), Long.MAX_VALUE);
        check(!HighAbilities.ABSORPTION.canDraw(minion, ZombieData.get(minion)), "소환수는 뽑지 않음");
        kill(victim(helper), minion);
        helper.runAfterDelay(110, () -> {
            near(gained(owner), DROPPED, "부른 좀비가 먹음");
            near(gained(minion), 0, "소환수는 안 먹음");
            finish(helper);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_feast_7", timeoutTicks = 100)
    public static void orbsStayWhenTheEaterDies(GameTestHelper helper) {
        Zombie zombie = eater(helper, 4);
        kill(victim(helper), zombie);
        helper.runAfterDelay(5, () -> {
            zombie.discard();
            helper.runAfterDelay(5, () -> {
                near(experience(helper), DROPPED, "땅에 남음");
                finish(helper);
            });
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_feast_8", timeoutTicks = 100)
    public static void othersDoNotAbsorb(GameTestHelper helper) {
        Zombie plain = eater(helper, 0), idle = eater(helper, 6);
        kill(victim(helper), plain);
        kill(victim(helper), null);
        near(experience(helper), 2 * DROPPED, "그대로 떨어짐");
        items(helper, 2, 2, "그대로 떨어진");
        helper.runAfterDelay(60, () -> {
            near(gained(plain) + gained(idle), 0, "안 먹음");
            finish(helper);
        });
    }

    /** 게임 규칙은 모두에게 걸리므로 따로 돌린다. */
    @GameTest(template = FLOOR, batch = "levelzombies_keep_inventory")
    public static void keepInventoryOnlyCopies(GameTestHelper helper) {
        GameRules.BooleanValue rule = helper.getLevel().getGameRules().getRule(GameRules.RULE_KEEPINVENTORY);
        rule.set(true, helper.getLevel().getServer());
        try {
            Zombie zombie = eater(helper, 6);
            Player player = victim(helper);
            kill(player, zombie);
            near(gained(zombie), DROPPED, "경험치는 복사");
            check(ZombieData.get(zombie).stomach().isEmpty(), "아무것도 안 가져감");
            check(player.getInventory().getItem(0).is(Items.IRON_SWORD), "아이템은 그대로");
        } finally {
            rule.set(false, helper.getLevel().getServer());
        }
        finish(helper);
    }

    @GameTest(template = FLOOR, batch = "levelzombies_feast_10")
    public static void samePersonCountsOnceAndArrowPoints(GameTestHelper helper) {
        Zombie zombie = eater(helper, 6);
        Player player = victim(helper);
        kill(player, zombie);
        check(Devouring.arrow(new Vec3(0, 0, 5), 0).equals("↑"), "앞");
        check(Devouring.arrow(new Vec3(-5, 0, 0), 0).equals("→"), "오른쪽");
        check(Devouring.arrow(new Vec3(5, 0, 0), 0).equals("←"), "왼쪽");
        check(Devouring.arrow(new Vec3(0, 0, 5), 180).equals("↓"), "뒤");
        helper.runAfterDelay(2, () -> {
            player.setHealth(20);
            player.invulnerableTime = 0;
            kill(player, zombie);
            near(ZombieData.get(zombie).stomach().health(), 20, "같은 사람은 한 번만 더함");
            finish(helper);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_feast_11")
    public static void savedByTheScytheIsNotSwallowed(GameTestHelper helper) {
        Zombie zombie = eater(helper, 6);
        ZombieData data = ZombieData.get(zombie);
        Player player = victim(helper);
        ItemStack scythe = new ItemStack(MythItems.HADES_SCYTHE.get());
        MythGear.edit(scythe).putInt("Souls", 5);
        player.getInventory().setItem(0, scythe);
        player.setLastHurtByMob(zombie);
        check(ForgeHooks.onLivingDeath(player, player.damageSources().mobAttack(zombie)), "죽음을 막음");
        near(MythGear.data(scythe).getInt("Souls"), 0, "영혼을 씀");
        check(data.stomach().victims().isEmpty() && !data.bounty.hasKilled(player.getUUID()), "살아난 사람은 삼키지 않음");
        check(!ForgeHooks.onLivingDeath(player, player.damageSources().mobAttack(zombie)), "두 번째는 못 막음");
        check(data.stomach().victims().size() == 1 && data.bounty.hasKilled(player.getUUID()), "정말 죽으면 삼킴");
        finish(helper);
    }

    @GameTest(template = FLOOR, batch = "levelzombies_feast_12")
    public static void lootComesBackFromTheVoid(GameTestHelper helper) {
        Zombie zombie = eater(helper, 6);
        zombie.setOnGround(true);
        kill(victim(helper), zombie);
        items(helper, 0, 0, "모두 가져감");
        // 껐다 켜도 땅을 기억한다.
        ZombieData loaded = new ZombieData();
        loaded.load(ZombieData.get(zombie).save());
        check(loaded.stomach().ground() != null && loaded.stomach().ground().equals(ZombieData.get(zombie).stomach().ground()), "디딘 땅을 저장");
        zombie.setOnGround(false);
        zombie.setPos(zombie.getX(), helper.getLevel().getMinBuildHeight() - 70, zombie.getZ());
        zombie.hurt(zombie.damageSources().fellOutOfWorld(), 10000);
        items(helper, 1, 1, "공허에서 죽어도 되찾음");
        helper.runAfterDelay(5, () -> {
            items(helper, 1, 1, "그 자리에 남음");
            finish(helper);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_feast_13", timeoutTicks = 100)
    public static void weakThiefIsWantedAndTracked(GameTestHelper helper) {
        Zombie zombie = eater(helper, 6);
        zombie.setCustomName(zombie.getType().getDescription());
        ZombieData data = ZombieData.get(zombie);
        BountyBoard board = BountyBoard.get(helper.getLevel().getServer());
        BountyEvents.onSecond(zombie, data);
        check(data.level() < 10 && board.find(zombie.getUUID()) == null, "아직은 수배되지 않음");
        ServerPlayer player = (ServerPlayer) victim(helper);
        kill(player, zombie);
        BountyEvents.onSecond(zombie, data);
        check(data.bounty.rank() == Rank.WANTED && board.find(zombie.getUUID()).posted(), "레벨이 낮아도 게시판에 붙음");
        check(Guide.chosen(player) == null, "죽어 있는 동안은 안내하지 않음");
        Guide.onRespawn(new PlayerEvent.PlayerRespawnEvent(player, false));
        check(zombie.getUUID().equals(Guide.chosen(player)), "되살아나면 길을 안내");
        Guide.choose(player, zombie.getUUID());
        BountyEvents.onSecond(zombie, data);
        Guide.onRespawn(new PlayerEvent.PlayerRespawnEvent(player, false));
        check(Guide.chosen(player) == null, "직접 끄면 다시 켜지 않음");
        zombie.hurt(zombie.damageSources().fellOutOfWorld(), 10000);
        items(helper, 1, 1, "잡으면 되찾음");
        check(board.find(zombie.getUUID()) == null, "죽으면 전단이 내려감");
        finish(helper);
    }
}
