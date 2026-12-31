package levelzombies.gametest;

import com.mojang.authlib.GameProfile;
import levelzombies.LevelZombies;
import levelzombies.ability.Dooms;
import levelzombies.ability.GrimAbilities;
import levelzombies.ability.MidAbilities;
import levelzombies.ability.Seals;
import levelzombies.data.ZombieData;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

import static levelzombies.gametest.HighTests.dummy;
import static levelzombies.gametest.ZombieTests.FLOOR;
import static levelzombies.gametest.ZombieTests.check;
import static levelzombies.gametest.ZombieTests.give;
import static levelzombies.gametest.ZombieTests.near;
import static levelzombies.gametest.ZombieTests.plain;

/** 적응, 영역 전개, 복사, 사망 선고, 봉인 */
@GameTestHolder(LevelZombies.ID)
@PrefixGameTestTemplate(false)
public class GrimTests {
    /** 접속만 가짜인 진짜 서버 플레이어. 세계에 넣어서 다른 플레이어처럼 찾을 수 있다. */
    private static ServerPlayer join(GameTestHelper helper, int x, int z) {
        GameProfile profile = new GameProfile(UUID.randomUUID(), "grim");
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), profile);
        player.connection = new FakePlayer(helper.getLevel(), profile).connection;
        player.connection.player = player;
        Vec3 place = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(x, 2, z)));
        player.moveTo(place.x, place.y, place.z, 0, 0);
        // 막 들어온 플레이어는 3초 동안 다치지 않는다.
        for (int i = 0; i < 60; i++) player.tick();
        helper.getLevel().addNewPlayer(player);
        return player;
    }

    private static void leave(ServerPlayer player) {
        player.getLevel().removePlayerImmediately(player, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
    }

    /** 가만히 서서 상대만 노린다. */
    private static Zombie hunter(GameTestHelper helper, LivingEntity target) {
        Zombie zombie = plain(helper, 0);
        zombie.setTarget(target);
        return zombie;
    }

    private static float hit(Zombie zombie, Player player, ItemStack weapon) {
        player.getInventory().setItem(player.getInventory().selected, weapon);
        zombie.invulnerableTime = 0;
        zombie.setHealth(zombie.getMaxHealth());
        zombie.hurt(DamageSource.playerAttack(player), 10);
        return zombie.getMaxHealth() - zombie.getHealth();
    }

    @GameTest(template = FLOOR)
    public static void adaptsToTheSameWeapon(GameTestHelper helper) {
        Zombie zombie = plain(helper, 0);
        zombie.getAttribute(Attributes.ARMOR).setBaseValue(0);
        give(zombie, GrimAbilities.ADAPT, 5);
        Player player = helper.makeMockPlayer();
        ItemStack sword = new ItemStack(Items.IRON_SWORD), axe = new ItemStack(Items.IRON_AXE);
        for (int wanted : new int[]{10, 8, 6, 4, 2, 2}) near(hit(zombie, player, sword), wanted, "같은 검");
        near(ZombieData.get(zombie).adapting.count(), 5, "다 굳음");
        near(hit(zombie, player, axe), 10, "처음 맞는 도끼");
        near(ZombieData.get(zombie).adapting.count(), 1, "판이 깨지고 다시 하나부터");
        near(hit(zombie, player, sword), 2, "5레벨은 검도 기억함");
        zombie.discard();

        Zombie young = plain(helper, 0);
        young.getAttribute(Attributes.ARMOR).setBaseValue(0);
        give(young, GrimAbilities.ADAPT, 1);
        for (double wanted : new double[]{10, 9, 8, 7, 6, 6}) near(hit(young, player, sword), wanted, "1레벨 검");
        near(hit(young, player, axe), 10, "1레벨 도끼");
        near(hit(young, player, sword), 10, "1레벨은 하나만 기억함");
        helper.succeed();
    }

    @GameTest(template = FLOOR, batch = "levelzombies_grim_domain", timeoutTicks = 200)
    public static void domainHoldsPlayersUntilTheZombieDies(GameTestHelper helper) {
        ServerPlayer player = join(helper, 1, 1);
        Zombie zombie = hunter(helper, player);
        give(zombie, GrimAbilities.DOMAIN, 1);
        ZombieData data = ZombieData.get(zombie);
        double attack = zombie.getAttributeValue(Attributes.ATTACK_DAMAGE);
        GrimAbilities.DOMAIN.onSecond(zombie, data, 1);
        check(data.domain != null, "돔이 솟음");
        near(data.domain.radius, 8, "1레벨 반지름");
        near(data.domain.left(helper.getLevel().getGameTime()), 332, "15초와 닫히는 시간");
        Vec3 inside = player.position();
        helper.runAfterDelay(20, () -> check(!data.domain.isTrapped(player), "닫히기 전에는 나갈 수 있음"));
        helper.runAfterDelay(45, () -> {
            check(data.domain.isTrapped(player), "갇힘");
            near(zombie.getAttributeValue(Attributes.ATTACK_DAMAGE), attack * 1.2, "안에서는 공격력 20% 늘어남");
            player.setPos(inside.x + 12, inside.y, inside.z);
        });
        helper.runAfterDelay(48, () -> {
            near(player.position().distanceTo(inside), 0, "벽 밖으로 못 나감");
            zombie.kill();
        });
        helper.runAfterDelay(52, () -> {
            check(data.domain == null, "좀비가 죽으면 깨짐");
            player.setPos(inside.x + 12, inside.y, inside.z);
        });
        helper.runAfterDelay(55, () -> {
            check(player.position().distanceTo(inside) > 11, "이제 나갈 수 있음");
            leave(player);
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, timeoutTicks = 500)
    public static void copiesTakeTurnsForever(GameTestHelper helper) {
        LivingEntity target = dummy(helper, EntityType.IRON_GOLEM, new BlockPos(1, 2, 1));
        Zombie first = hunter(helper, target), second = hunter(helper, target), source = plain(helper, 0);
        first.setNoAi(true);
        second.setNoAi(true);
        give(first, GrimAbilities.COPY, 2);
        give(second, GrimAbilities.COPY, 2);
        give(source, MidAbilities.FROST, 3);
        give(source, MidAbilities.VAMPIRIC, 2);
        ZombieData one = ZombieData.get(first), two = ZombieData.get(second);
        GrimAbilities.COPY.onSecond(first, one, 2);
        near(one.level(MidAbilities.FROST), 3, "냉기를 베낌");
        near(one.level(MidAbilities.VAMPIRIC), 2, "흡혈을 베낌");
        near(one.ownLevel(MidAbilities.FROST), 0, "제 것은 아님");
        near(two.copied().size(), 0, "둘째는 기다림");
        source.discard();
        helper.runAfterDelay(200, () -> {
            GrimAbilities.COPY.onSecond(second, two, 2);
            near(two.copied().size(), 0, "첫째가 가진 동안에는 기다림");
        });
        helper.runAfterDelay(320, () -> {
            GrimAbilities.COPY.onSecond(second, two, 2);
            near(two.level(MidAbilities.FROST), 3, "베낀 능력을 다시 베낌");
        });
        helper.runAfterDelay(410, () -> {
            near(one.level(MidAbilities.FROST), 0, "20초 뒤에 사라짐");
            near(two.level(MidAbilities.FROST), 3, "둘째에게는 남음");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_grim_doom", timeoutTicks = 200)
    public static void doomFallsUnlessTheZombieDies(GameTestHelper helper) {
        ServerPlayer player = join(helper, 1, 1);
        Zombie zombie = hunter(helper, player);
        give(zombie, GrimAbilities.DOOM, 1);
        ZombieData data = ZombieData.get(zombie);
        GrimAbilities.DOOM.onSecond(zombie, data, 1);
        check(data.doom != null && data.doom.victim() == player, "선고를 받음");
        near(Dooms.left(player), 1200, "60초");
        Zombie other = hunter(helper, player);
        give(other, GrimAbilities.DOOM, 5);
        GrimAbilities.DOOM.onSecond(other, ZombieData.get(other), 5);
        check(ZombieData.get(other).doom == null, "한 사람은 하나만 받음");
        data.doom.hurry(5);
        helper.runAfterDelay(12, () -> {
            near(player.getHealth(), 12, "최대 체력의 40%");
            check(data.doom == null && !Dooms.isMarked(player), "끝남");
            GrimAbilities.DOOM.onSecond(other, ZombieData.get(other), 5);
            check(Dooms.isMarked(player), "다른 좀비의 선고");
            other.kill();
        });
        helper.runAfterDelay(16, () -> {
            check(!Dooms.isMarked(player), "잡으면 풀림");
            near(player.getHealth(), 12, "다치지 않음");
            leave(player);
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_grim_seal", timeoutTicks = 300)
    public static void sealLocksSlotsAndEnchantments(GameTestHelper helper) {
        ServerPlayer player = join(helper, 1, 1);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD), bow = new ItemStack(Items.BOW);
        sword.enchant(Enchantments.SHARPNESS, 5);
        bow.enchant(Enchantments.POWER_ARROWS, 3);
        player.getInventory().setItem(0, sword);
        player.getInventory().setItem(4, bow);
        Zombie zombie = hunter(helper, player);
        give(zombie, GrimAbilities.SEAL, 3);
        ZombieData data = ZombieData.get(zombie);
        zombie.doHurtTarget(player);
        near(Integer.bitCount(Seals.slots(player)), 3, "3레벨은 세 칸");
        check((Seals.slots(player) & 0b10001) == 0b10001, "든 칸과 무기가 있는 칸부터");
        check(Seals.isSealed(sword) && Seals.isSealed(bow), "무기가 묶임");
        near(EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SHARPNESS, sword), 0, "날카로움이 안 나옴");
        check(MinecraftForge.EVENT_BUS.post(new AttackEntityEvent(player, zombie)), "잠긴 칸으로 때리지 못함");
        player.getInventory().selected = 8;
        boolean free = (Seals.slots(player) & 1 << 8) == 0;
        check(!free || !MinecraftForge.EVENT_BUS.post(new AttackEntityEvent(player, zombie)), "다른 칸으로는 때릴 수 있음");
        player.getInventory().selected = 0;
        // 묶인 동안 새로 붙인 마법부여도 남아야 한다.
        sword.enchant(Enchantments.MOB_LOOTING, 2);
        helper.runAfterDelay(205, () -> {
            Seals.tick(player);
            near(Seals.slots(player), 0, "10초 뒤 칸이 풀림");
            check(!MinecraftForge.EVENT_BUS.post(new AttackEntityEvent(player, zombie)), "다시 때릴 수 있음");
            near(EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SHARPNESS, sword), 0, "추가 효과는 아직 묶임");
            zombie.kill();
            player.tickCount = 10;
            Seals.tick(player);
            check(!Seals.isSealed(sword) && !Seals.isSealed(bow), "좀비를 잡으면 풀림");
            near(EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SHARPNESS, sword), 5, "날카로움이 돌아옴");
            near(EnchantmentHelper.getItemEnchantmentLevel(Enchantments.MOB_LOOTING, sword), 2, "새로 붙인 것도 남음");
            near(EnchantmentHelper.getItemEnchantmentLevel(Enchantments.POWER_ARROWS, bow), 3, "활도 돌아옴");
            leave(player);
            helper.succeed();
        });
    }
}
