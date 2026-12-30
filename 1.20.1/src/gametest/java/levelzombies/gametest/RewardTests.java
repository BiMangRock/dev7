package levelzombies.gametest;

import levelzombies.LevelZombies;
import levelzombies.data.ZombieData;
import levelzombies.gametest.MythGearTests.Tester;
import levelzombies.mob.ModMobs;
import levelzombies.myth.Foes;
import levelzombies.myth.GodsAnvilEntity;
import levelzombies.myth.MythGear;
import levelzombies.myth.MythItems;
import levelzombies.reward.Acolyte;
import levelzombies.reward.Boons;
import levelzombies.reward.DawnRelic;
import levelzombies.reward.DawnWings;
import levelzombies.reward.Powers;
import levelzombies.reward.Rest;
import levelzombies.reward.Rewards;
import levelzombies.reward.SixCandles;
import levelzombies.reward.Spoils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import net.minecraft.util.RandomSource;
import java.util.function.IntToDoubleFunction;

import static levelzombies.gametest.HighTests.dummy;
import static levelzombies.gametest.MythGearTests.HERE;
import static levelzombies.gametest.MythGearTests.THERE;
import static levelzombies.gametest.MythGearTests.join;
import static levelzombies.gametest.MythGearTests.leave;
import static levelzombies.gametest.MythGearTests.tap;
import static levelzombies.gametest.ZombieTests.FLOOR;
import static levelzombies.gametest.ZombieTests.check;
import static levelzombies.gametest.ZombieTests.near;

/** 여명 교단의 보상과 강화. 플레이어가 드나들기 때문에 하나씩 따로 돌린다. */
@GameTestHolder(LevelZombies.ID)
@PrefixGameTestTemplate(false)
public class RewardTests {
    private static final int[] STEPS = {0, 5, 10, 20, 50, 100};

    /** 설명서의 표와 같은가 */
    private static void row(String what, double[] wanted, IntToDoubleFunction power) {
        for (int i = 0; i < STEPS.length; i++) near(power.applyAsDouble(STEPS[i]), wanted[i], what + " " + STEPS[i] + "강");
    }

    @GameTest(template = FLOOR, batch = "levelzombies_reward_table")
    public static void powersFollowTheTable(GameTestHelper helper) {
        row("변신", new double[]{20, 30, 40, 60, 120, 220}, Powers.Heart::time);
        row("장판", new double[]{3, 5.5, 8, 13, 28, 53}, Powers.Heart::floor);
        row("날갯짓", new double[]{5, 6.5, 8, 11, 20, 35}, Powers.Heart::push);
        row("천지개벽", new double[]{6, 7.5, 9, 12, 21, 36}, Powers.Sword::wide);
        row("깎는 체력", new double[]{0.4, 0.45, 0.5, 0.6, 0.9, 1}, Powers.Sword::cut);
        row("즉사", new double[]{0, 0.2, 0.25, 0.35, 0.65, 1}, Powers.Sword::execute);
        row("보스에게", new double[]{0.05, 0.06, 0.07, 0.09, 0.15, 0.25}, Powers.Sword::boss);
        row("다섯을 구한 날개", new double[]{7, 8.5, 10, 13, 22, 37}, n -> Powers.Wings.push(5, n));
        row("신도가 머무는 시간", new double[]{20, 30, 40, 60, 120, 220}, Powers.Candles::stay);
        row("드는 조각", new double[]{1, 2, 3, 5, 11, 21}, n -> Powers.cost(n));
        check(!Powers.Sword.outranks(9, 100, 1), "9강은 레벨로 즉사하지 않음");
        check(Powers.Sword.outranks(10, 10, 9) && !Powers.Sword.outranks(10, 10, 10), "10강은 나보다 낮은 적");
        check(Powers.Sword.outranks(12, 10, 12) && !Powers.Sword.outranks(12, 10, 13), "12강은 두 레벨 높은 적까지");
        helper.succeed();
    }

    // ---- 받기 ----

    @GameTest(template = FLOOR, batch = "levelzombies_reward_spoils")
    public static void rewardFollowsTheSaved(GameTestHelper helper) {
        RandomSource random = RandomSource.create(3);
        boolean heart = false, sword = false;
        for (int i = 0; i < 40; i++) {
            ItemStack stack = Spoils.relic(0, random);
            heart |= stack.is(Rewards.HEART.get());
            sword |= stack.is(Rewards.SWORD.get());
            check(stack.is(Rewards.HEART.get()) || stack.is(Rewards.SWORD.get()), "아무도 못 구하면 심장이나 검");
        }
        check(heart && sword, "심장과 검이 섞여 나옴");
        for (int saved = 1; saved <= 5; saved++) {
            ItemStack stack = Spoils.relic(saved, random);
            check(stack.is(Rewards.WINGS.get()) && DawnWings.saved(stack) == saved, saved + "명을 구한 날개");
        }
        check(Spoils.relic(6, random).is(Rewards.CANDLES.get()), "모두 구하면 여섯 촛불");

        Tester player = join(helper, Items.STICK, 1);
        Vec3 place = Vec3.atBottomCenterOf(helper.absolutePos(THERE));
        Spoils.drop(helper.getLevel(), place, 3, List.of(player.getUUID()));
        List<ItemEntity> found = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(place, place).inflate(4));
        int shards = found.stream().map(ItemEntity::getItem).filter(stack -> stack.is(Rewards.SHARD.get())).mapToInt(ItemStack::getCount).sum();
        check(shards >= 3 && shards <= 5, "여신의 조각 셋에서 다섯: " + shards);
        near(found.stream().filter(item -> item.getItem().is(Rewards.WINGS.get())).count(), 1, "날개 하나");
        check(found.stream().filter(item -> item.getItem().getItem() instanceof DawnRelic).allMatch(item -> player.getUUID().equals(item.saveWithoutId(new net.minecraft.nbt.CompoundTag()).getUUID("Owner"))), "자기 몫만 주움");
        found.forEach(ItemEntity::discard);
        leave(helper, player);
    }

    // ---- 강화 ----

    @GameTest(template = FLOOR, batch = "levelzombies_reward_forge", timeoutTicks = 400)
    public static void anvilUpgrades(GameTestHelper helper) {
        Tester player = join(helper, Rewards.HEART.get(), 1);
        BlockPos place = HERE.south(2);
        helper.setBlock(place, MythItems.GODS_ANVIL.get());
        GodsAnvilEntity anvil = (GodsAnvilEntity) helper.getBlockEntity(place);
        int slot = player.getInventory().selected;
        anvil.upgrade(player, slot, true);
        check(anvil.work() == GodsAnvilEntity.Work.NONE && !player.getInventory().getItem(slot).isEmpty(), "조각이 없으면 안 함");
        player.getInventory().add(new ItemStack(Rewards.SHARD.get(), 4));
        anvil.upgrade(player, slot, true);
        near(player.getInventory().countItem(Rewards.SHARD.get()), 3, "처음에는 조각 하나");
        check(player.getInventory().getItem(slot).isEmpty(), "모루에 올라감");
        helper.runAfterDelay(100, () -> {
            near(DawnRelic.level(player.getInventory().getItem(slot)), 1, "1강");
            player.getInventory().add(new ItemStack(Items.EMERALD, 40));
            anvil.upgrade(player, slot, false);
            near(player.getInventory().countItem(Items.EMERALD), 8, "에메랄드 서른두 개");
        });
        helper.runAfterDelay(200, () -> {
            ItemStack heart = player.getInventory().getItem(slot);
            near(DawnRelic.level(heart), 2, "2강");
            DawnRelic.setLevel(heart, 5);
            anvil.upgrade(player, slot, true);
            near(player.getInventory().countItem(Rewards.SHARD.get()), 1, "5강부터 조각 둘");
        });
        helper.runAfterDelay(300, () -> {
            near(DawnRelic.level(player.getInventory().getItem(slot)), 6, "6강");
            leave(helper, player);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_reward_crush")
    public static void onlyDuplicatesBreak(GameTestHelper helper) {
        Tester player = join(helper, Items.STICK, 1);
        player.getInventory().setItem(10, DawnWings.of(2));
        check(!Boons.canBreak(player, 10), "하나뿐이면 못 부숨");
        ItemStack strong = DawnWings.of(2);
        DawnRelic.setLevel(strong, 3);
        player.getInventory().setItem(11, strong);
        check(!Boons.canBreak(player, 11), "강화한 것은 못 부숨");
        check(!Boons.canBreak(player, -1) && !Boons.canBreak(player, 999), "없는 칸");
        Boons.crush(player, 10);
        check(player.getInventory().getItem(10).getItem() != Rewards.WINGS.get(), "부서짐");
        near(player.getInventory().countItem(Rewards.SHARD.get()), Powers.BROKEN, "조각 셋");
        leave(helper, player);
    }

    // ---- 여명의 날개 ----

    @GameTest(template = FLOOR, batch = "levelzombies_reward_wings", timeoutTicks = 300)
    public static void wingsPushAndSlam(GameTestHelper helper) {
        Tester player = join(helper, Items.STICK, 1);
        LivingEntity zombie = dummy(helper, EntityType.SPIDER, HERE.south(2));
        LivingEntity cow = dummy(helper, EntityType.COW, HERE.south(2).east(2));
        Boons.push(player);
        helper.runAfterDelay(30, () -> {
            near(zombie.getHealth(), 1000, "날개가 없으면 아무 일도 없음");
            player.setItemSlot(EquipmentSlot.CHEST, DawnWings.of(5));
            zombie.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
            Boons.push(player);
        });
        // 몸이 스스로 움직여야 밀려난다. 먼저 뛰어들지 않게 맞기 직전에 깨운다.
        helper.runAfterDelay(44, () -> {
            zombie.setDeltaMovement(Vec3.ZERO);
            ((Mob) zombie).setNoAi(false);
        });
        helper.runAfterDelay(60, () -> {
            check(zombie.getHealth() < 1000, "밀쳐내며 다치게 함");
            check(zombie.distanceTo(player) > 3.2, "밀려남: " + zombie.distanceTo(player));
            near(cow.getHealth(), 1000, "소는 그대로");
            ((Mob) zombie).setNoAi(true);
            zombie.setHealth(1000);
            Vec3 near = player.position().add(0, 0, 2);
            zombie.moveTo(near.x, near.y, near.z);
            Boons.push(player);
        });
        helper.runAfterDelay(90, () -> {
            check(zombie.getHealth() > 996, "쉬는 동안에는 다시 못 씀");
            // 발밑을 겨눈다.
            player.setXRot(38);
            Boons.strike(player);
        });
        helper.runAfterDelay(150, () -> {
            check(zombie.getHealth() < 990, "프리즘과 함께 내려찍음: " + zombie.getHealth());
            near(cow.getHealth(), 1000, "소는 그대로");
            leave(helper, player);
        });
    }

    // ---- 여섯 촛불 ----

    private static List<Acolyte> flock(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(Acolyte.class, new AABB(helper.absolutePos(HERE)).inflate(40));
    }

    private static boolean isBlocked(Tester player, LivingEntity foe) {
        return MinecraftForge.EVENT_BUS.post(new LivingAttackEvent(player, foe.damageSources().mobAttack(foe), 5));
    }

    @GameTest(template = FLOOR, batch = "levelzombies_reward_candles", timeoutTicks = 700)
    public static void flockHelpsThenLeaves(GameTestHelper helper) {
        for (int[] pair : new int[][]{{1, 1}, {4, 1}, {5, 2}, {10, 3}, {15, 4}, {20, 5}, {25, 6}}) {
            ItemStack stack = new ItemStack(Rewards.CANDLES.get());
            MythGear.setLevel(stack, pair[0]);
            near(SixCandles.callers(stack), pair[1], pair[0] + "레벨 촛대");
        }
        Tester player = join(helper, Rewards.CANDLES.get(), 25);
        LivingEntity zombie = dummy(helper, EntityType.SPIDER, THERE);
        double speed = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        player.setHealth(5);
        tap(player);
        near(flock(helper).size(), 6, "신도 여섯");
        tap(player);
        near(flock(helper).size(), 6, "한 번 더 불러도 여섯");
        player.addEffect(new MobEffectInstance(MobEffects.POISON, 400));
        helper.runAfterDelay(45, () -> {
            check(player.getHealth() > 5, "촛불지기가 낫게 함");
            near(player.getAbsorptionAmount(), 10, "성가대의 보호막");
            near(player.getAttributeValue(Attributes.MOVEMENT_SPEED), speed * 1.2, "종지기의 속도");
            check(!player.hasEffect(MobEffects.POISON), "고해 사제가 씻음");
            check(!player.addEffect(new MobEffectInstance(MobEffects.POISON, 400)), "잠시 나쁜 효과를 막음");
        });
        // 성기사가 다섯 번, 순교자가 한 번 막는다.
        for (int i = 0; i < 7; i++) {
            int turn = i;
            helper.runAfterDelay(60 + 15 * i, () -> check(isBlocked(player, zombie) == turn < 6, turn + 1 + "번째 공격"));
        }
        helper.runAfterDelay(430, () -> {
            check(flock(helper).isEmpty(), "때가 되면 돌아감");
            near(player.getAbsorptionAmount(), 0, "보호막을 거둠");
            near(player.getAttributeValue(Attributes.MOVEMENT_SPEED), speed, "속도를 거둠");
            check(Rest.CANDLES.left(player) > 0, "쉬는 시간");
            tap(player);
            check(flock(helper).isEmpty(), "쉬는 동안에는 못 부름");
            ItemStack candles = new ItemStack(Rewards.CANDLES.get());
            player.getInventory().setItem(20, candles);
            player.getInventory().setItem(player.getInventory().selected, ItemStack.EMPTY);
            for (int i = 0; i < 3; i++) MinecraftForge.EVENT_BUS.post(new LivingDeathEvent(zombie, player.damageSources().playerAttack(player)));
            check(MythGear.level(candles) > 1, "가방 속에서 자람");
            leave(helper, player);
        });
    }

    // ---- 붉은 여명의 심장 ----

    @GameTest(template = FLOOR, batch = "levelzombies_reward_heart", timeoutTicks = 700)
    public static void heartTransforms(GameTestHelper helper) {
        Tester player = join(helper, Rewards.HEART.get(), 1);
        LivingEntity zombie = dummy(helper, EntityType.SPIDER, HERE.south(3));
        LivingEntity cow = dummy(helper, EntityType.COW, HERE.south(3).east());
        zombie.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        // 바닥을 겨눈다.
        player.setXRot(28);
        tap(player);
        check(!Boons.isRisen(player), "깨우는 데 시간이 걸림");
        helper.runAfterDelay(35, () -> {
            check(Boons.isRisen(player), "변신");
            Boons.push(player);
        });
        helper.runAfterDelay(65, () -> {
            check(zombie.getHealth() < 1000, "날갯짓");
            put(zombie, player);
            Boons.strike(player);
        });
        helper.runAfterDelay(130, () -> {
            check(zombie.getHealth() < 1000, "단두대");
            put(zombie, player);
            Boons.floor(player);
        });
        helper.runAfterDelay(260, () -> {
            check(zombie.getHealth() < 1000, "장판");
            near(cow.getHealth(), 1000, "소는 그대로");
            check(Boons.isRisen(player), "아직 변신");
        });
        helper.runAfterDelay(445, () -> {
            check(!Boons.isRisen(player), "스무 초 뒤에 풀림");
            check(Rest.HEART.left(player) > 2000, "이 분을 쉼");
            tap(player);
        });
        helper.runAfterDelay(490, () -> {
            check(!Boons.isRisen(player), "쉬는 동안에는 못 씀");
            leave(helper, player);
        });
    }

    private static void put(LivingEntity zombie, Tester player) {
        Vec3 place = player.position().add(0, 0, 3);
        zombie.moveTo(place.x, place.y, place.z);
        zombie.setHealth(1000);
    }

    @GameTest(template = FLOOR, batch = "levelzombies_reward_heart_end", timeoutTicks = 200)
    public static void transformationEndsOnLogout(GameTestHelper helper) {
        Tester player = join(helper, Rewards.HEART.get(), 1);
        // 백 강이어도 멈추지 않아야 한다.
        DawnRelic.setLevel(player.getMainHandItem(), 100);
        tap(player);
        helper.runAfterDelay(35, () -> {
            check(Boons.isRisen(player), "변신");
            Boons.push(player);
            Boons.strike(player);
            Boons.floor(player);
        });
        helper.runAfterDelay(140, () -> {
            MinecraftForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedOutEvent(player));
            check(!Boons.isRisen(player), "나가면 풀림");
            check(Rest.HEART.left(player) > 0, "다시 들어와도 쉬는 시간은 그대로");
            leave(helper, player);
        });
    }

    // ---- 금 간 제단의 검 ----

    @GameTest(template = FLOOR, batch = "levelzombies_reward_sword", timeoutTicks = 300)
    public static void swordCuts(GameTestHelper helper) {
        Tester player = join(helper, Rewards.SWORD.get(), 1);
        LivingEntity zombie = dummy(helper, EntityType.SPIDER, HERE.south(2));
        LivingEntity cow = dummy(helper, EntityType.COW, HERE.south(2).east());
        Mob boss = ModMobs.DAWN_PRIEST.get().create(helper.getLevel());
        check(Foes.isBoss(boss), "여명은 보스");
        boss.discard();
        tap(player);
        helper.runAfterDelay(90, () -> near(zombie.getHealth(), 1000, "5초 동안 모음"));
        helper.runAfterDelay(110, () -> {
            check(Math.abs(zombie.getHealth() - 600) < 1, "남은 체력의 40%: " + zombie.getHealth());
            near(cow.getHealth(), 1000, "소는 그대로");
            check(Rest.SWORD.left(player) > 23000, "하루에 한 번");
            tap(player);
        });
        helper.runAfterDelay(230, () -> {
            check(zombie.getHealth() > 590, "쉬는 동안에는 못 씀");
            leave(helper, player);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_reward_sword_slay", timeoutTicks = 300)
    public static void swordSlaysByLevel(GameTestHelper helper) {
        Tester player = join(helper, Rewards.SWORD.get(), 1);
        DawnRelic.setLevel(player.getMainHandItem(), 11);
        player.experienceLevel = 5;
        Zombie equal = zombie(helper, HERE.south(2), 6), over = zombie(helper, HERE.south(2).east(), 7);
        LivingEntity weak = dummy(helper, EntityType.SPIDER, HERE.south(2).west());
        weak.setHealth(400);
        tap(player);
        helper.runAfterDelay(110, () -> {
            check(!equal.isAlive(), "11강은 한 레벨 높은 적까지 즉사");
            check(over.isAlive() && Math.abs(over.getHealth() - 490) < 10, "두 레벨 높으면 깎기만: " + over.getHealth());
            check(!weak.isAlive(), "26%보다 적게 남으면 즉사");
            leave(helper, player);
        });
    }

    private static Zombie zombie(GameTestHelper helper, BlockPos place, int level) {
        Zombie zombie = (Zombie) dummy(helper, EntityType.ZOMBIE, place);
        while (ZombieData.get(zombie).level() < level) ZombieData.get(zombie).addLevel();
        zombie.getAttribute(Attributes.MAX_HEALTH).removeModifiers();
        zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        zombie.setHealth(1000);
        return zombie;
    }

    @GameTest(template = FLOOR, batch = "levelzombies_reward_sword_break", timeoutTicks = 300)
    public static void heavyHitBreaksGenesis(GameTestHelper helper) {
        Tester player = join(helper, Rewards.SWORD.get(), 1);
        LivingEntity zombie = dummy(helper, EntityType.SPIDER, HERE.south(2));
        tap(player);
        helper.runAfterDelay(30, () -> MinecraftForge.EVENT_BUS.post(new LivingDamageEvent(player, zombie.damageSources().mobAttack(zombie), 1)));
        helper.runAfterDelay(60, () -> {
            near(Rest.SWORD.left(player), 0, "살짝 맞으면 이어짐");
            MinecraftForge.EVENT_BUS.post(new LivingDamageEvent(player, zombie.damageSources().mobAttack(zombie), 6));
        });
        helper.runAfterDelay(130, () -> {
            near(zombie.getHealth(), 1000, "끊겨서 안 터짐");
            check(Rest.SWORD.left(player) > 0 && Rest.SWORD.left(player) <= 600, "잠시만 쉼");
            leave(helper, player);
        });
    }
}
