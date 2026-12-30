package levelzombies.gametest;

import levelzombies.LevelZombies;
import levelzombies.gametest.MythGearTests.Tester;
import levelzombies.mob.Chloris;
import levelzombies.mob.ModMobs;
import levelzombies.mob.Petrify;
import levelzombies.myth.GodsAnvilEntity;
import levelzombies.myth.MythItems;
import levelzombies.scroll.Carving;
import levelzombies.scroll.Engraving;
import levelzombies.scroll.Ghost;
import levelzombies.scroll.Rune;
import levelzombies.scroll.ScrollDrops;
import levelzombies.scroll.ScrollItem;
import levelzombies.scroll.ScrollItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.util.RandomSource;

import static levelzombies.gametest.HighTests.dummy;
import static levelzombies.gametest.MythGearTests.HERE;
import static levelzombies.gametest.MythGearTests.THERE;
import static levelzombies.gametest.MythGearTests.foe;
import static levelzombies.gametest.MythGearTests.join;
import static levelzombies.gametest.MythGearTests.leave;
import static levelzombies.gametest.MythGearTests.lost;
import static levelzombies.gametest.ZombieTests.FLOOR;
import static levelzombies.gametest.ZombieTests.area;
import static levelzombies.gametest.ZombieTests.check;
import static levelzombies.gametest.ZombieTests.near;

/** 보스 주문서와 클로리스의 꽃. 효과가 옆 시험장까지 닿으므로 하나씩 따로 돌린다. */
@GameTestHolder(LevelZombies.ID)
@PrefixGameTestTemplate(false)
public class ScrollTests {
    private static final BlockPos BESIDE = THERE.east(2);

    /** 그 힘을 새긴 철검을 들고, 늘 힘을 끝까지 모은 사람 */
    private static Tester armed(GameTestHelper helper, Engraving kind, int chance, int level) {
        Tester player = join(helper, Items.STICK, 1);
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        new Rune(kind, chance, level).put(sword);
        player.setItemInHand(InteractionHand.MAIN_HAND, sword);
        player.getAttribute(Attributes.ATTACK_SPEED).setBaseValue(1000);
        return player;
    }

    private static void hit(Player player, LivingEntity victim) {
        victim.invulnerableTime = 0;
        player.attack(victim);
    }

    private static void weaken(LivingEntity victim) {
        victim.setHealth(0.5F);
    }

    private static int count(Player player, Item item) {
        return player.getInventory().countItem(item);
    }

    private static List<Ghost> ghosts(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(Ghost.class, area(helper).inflate(30), Entity::isAlive);
    }

    // ---- 새기기 ----

    @GameTest(template = FLOOR, batch = "levelzombies_scroll_carve")
    public static void carvesUpgradesAndFails(GameTestHelper helper) {
        Tester player = join(helper, Items.BOW, 1);
        ItemStack bow = player.getMainHandItem();
        check(Carving.fits(bow) && Carving.fits(new ItemStack(Items.TRIDENT)) && Carving.fits(new ItemStack(Items.CROSSBOW)) && Carving.fits(new ItemStack(Items.IRON_AXE))
                && Carving.fits(new ItemStack(MythItems.HADES_SCYTHE.get())), "활, 삼지창, 쇠뇌, 도끼, 신화 무기에 새김");
        check(!Carving.fits(new ItemStack(Items.DIRT)) && !Carving.fits(new ItemStack(Items.IRON_CHESTPLATE)) && !Carving.fits(new ItemStack(Items.SHIELD)), "무기가 아닌 것에는 못 새김");
        Carving.settle(player, bow, new Rune(Engraving.STONE, 100, 0), true);
        check(new Rune(Engraving.STONE, 100, 0).equals(Rune.in(bow)), "처음에는 0강 " + Rune.in(bow));
        Carving.settle(player, bow, new Rune(Engraving.STONE, 10, 0), true);
        check(new Rune(Engraving.STONE, 10, 1).equals(Rune.in(bow)), "1강이 되고 10%의 세기 " + Rune.in(bow));
        Carving.settle(player, bow, new Rune(Engraving.STONE, 100, 0), true);
        check(new Rune(Engraving.STONE, 10, 2).equals(Rune.in(bow)), "약한 주문서로도 1강, 세기는 그대로 " + Rune.in(bow));
        Carving.settle(player, bow, new Rune(Engraving.JEST, 60, 0), false);
        check(new Rune(Engraving.STONE, 10, 2).equals(Rune.in(bow)), "실패해도 그대로 " + Rune.in(bow));
        near(count(player, ScrollItems.ASH.get()), 1, "실패하면 재 하나");
        Carving.settle(player, bow, new Rune(Engraving.JEST, 60, 0), true);
        check(Rune.all(bow).equals(List.of(new Rune(Engraving.STONE, 10, 2), new Rune(Engraving.JEST, 60, 0))), "다른 보스면 새 줄로 더함 " + Rune.all(bow));
        near(count(player, ScrollItems.ASH.get()), 1, "성공하면 재가 없음");
        Rune bloom = new Rune(Engraving.BLOOM, 60, 3);
        check(bloom.raised(new Rune(Engraving.BLOOD, 60, 0)).equals(new Rune(Engraving.BLOOD, 60, 4)), "개화에 핏빛 개화를 바르면 1강이 오른 핏빛 개화");
        leave(helper, player);
    }

    /** 가방에서 집어 무기에 우클릭하고 2초를 기다린다. */
    @GameTest(template = FLOOR, batch = "levelzombies_scroll_click")
    public static void rightClickThenWaits(GameTestHelper helper) {
        Tester player = join(helper, Items.IRON_SWORD, 1);
        SimpleContainer box = new SimpleContainer(new ItemStack(Items.IRON_AXE));
        Slot slot = new Slot(box, 0, 0, 0);
        ItemStack scrolls = new ItemStack(ScrollItems.scroll(Engraving.HOLY, 100), 2);
        check(!scrolls.getItem().overrideStackedOnOther(scrolls, slot, ClickAction.PRIMARY, player), "왼쪽 클릭은 평소대로");
        check(scrolls.getItem().overrideStackedOnOther(scrolls, slot, ClickAction.SECONDARY, player), "우클릭하면 바름");
        near(scrolls.getCount(), 1, "한 장을 씀");
        scrolls.getItem().overrideStackedOnOther(scrolls, slot, ClickAction.SECONDARY, player);
        near(scrolls.getCount(), 1, "기다리는 동안에는 더 쓰지 않음");
        player.setItemInHand(InteractionHand.MAIN_HAND, box.getItem(0));
        Carving.check(player);
        check(Rune.in(player.getMainHandItem()) == null && Carving.waiting(player.getMainHandItem()) != null, "바로 정해지지 않음");
        helper.runAfterDelay(Carving.WAIT_TICKS + 1, () -> {
            Carving.check(player);
            check(new Rune(Engraving.HOLY, 100, 0).equals(Rune.in(player.getMainHandItem())), "100%는 늘 성공");
            check(Carving.waiting(player.getMainHandItem()) == null, "기다림이 끝남");
            leave(helper, player);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_scroll_flower")
    public static void bloodFlowerTurnsBloomIntoBlood(GameTestHelper helper) {
        Tester player = join(helper, Items.STICK, 1);
        SimpleContainer box = new SimpleContainer(new ItemStack(ScrollItems.scroll(Engraving.STONE, 10)));
        Slot slot = new Slot(box, 0, 0, 0);
        ItemStack flower = new ItemStack(ScrollItems.BLOOD_FLOWER.get());
        check(!flower.getItem().overrideStackedOnOther(flower, slot, ClickAction.SECONDARY, player), "다른 주문서에는 안 됨");
        box.setItem(0, new ItemStack(ScrollItems.scroll(Engraving.BLOOM, 10), 2));
        check(flower.getItem().overrideStackedOnOther(flower, slot, ClickAction.SECONDARY, player), "개화 주문서에 바름");
        ItemStack made = player.containerMenu.getCarried();
        check(made.is(ScrollItems.scroll(Engraving.BLOOD, 10)) && made.getCount() == 1, "같은 확률의 핏빛 개화 한 장 " + made);
        near(box.getItem(0).getCount(), 1, "개화 주문서 한 장을 씀");
        player.containerMenu.setCarried(ItemStack.EMPTY);
        leave(helper, player);
    }

    // ---- 때릴 때 ----

    @GameTest(template = FLOOR, batch = "levelzombies_scroll_holy")
    public static void fifthHitCallsPillar(GameTestHelper helper) {
        Tester player = armed(helper, Engraving.HOLY, 60, 0);
        LivingEntity foe = foe(helper, THERE), undead = dummy(helper, EntityType.HUSK, BESIDE.south());
        undead.getAttribute(Attributes.ARMOR).setBaseValue(0);
        for (int i = 0; i < 4; i++) hit(player, foe);
        float each = lost(foe) / 4;
        helper.runAfterDelay(2, () -> {
            near(lost(foe), each * 4, "네 번까지는 검의 피해뿐");
            hit(player, foe);
        });
        helper.runAfterDelay(4, () -> {
            near(lost(foe), each * 5 + 7, "다섯 번째에 기둥 7");
            // 힘을 모으지 않은 공격은 세지 않는다.
            player.getAttribute(Attributes.ATTACK_SPEED).setBaseValue(0.1);
            float before = lost(foe);
            for (int i = 0; i < 5; i++) hit(player, foe);
            float weak = lost(foe) - before;
            helper.runAfterDelay(2, () -> {
                near(lost(foe) - before, weak, "빠른 연타로는 기둥이 안 나옴");
                near(new Rune(Engraving.HOLY, 60, 0).pillar(true), 10, "언데드에게는 10");
                near(new Rune(Engraving.HOLY, 60, 10).pillar(false), 7 * 1.8, "10강이면 80% 더");
                leave(helper, player);
            });
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_scroll_fallen")
    public static void fallenPillarCostsHealth(GameTestHelper helper) {
        Tester player = armed(helper, Engraving.FALLEN, 60, 0);
        LivingEntity foe = foe(helper, THERE);
        for (int i = 0; i < 5; i++) hit(player, foe);
        helper.runAfterDelay(2, () -> {
            near(player.getHealth(), 19, "체력 1이 깎임");
            player.setHealth(2);
            for (int i = 0; i < 5; i++) hit(player, foe);
        });
        helper.runAfterDelay(4, () -> {
            near(player.getHealth(), 2, "하트 한 칸 밑으로는 안 깎임");
            // 10%는 기둥으로 죽이면 돌려받는다.
            new Rune(Engraving.FALLEN, 10, 0).put(player.getMainHandItem());
            player.setHealth(10);
            LivingEntity weak = foe(helper, BESIDE);
            for (int i = 0; i < 5; i++) hit(player, weak);
            weak.setHealth(5);
            helper.runAfterDelay(2, () -> {
                check(!weak.isAlive(), "기둥에 쓰러짐");
                near(player.getHealth(), 10, "깎인 체력을 돌려받음");
                leave(helper, player);
            });
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_scroll_stone", timeoutTicks = 200)
    public static void stoneHardensAndSplinters(GameTestHelper helper) {
        // 200강이면 확률이 100%다.
        Tester player = armed(helper, Engraving.STONE, 10, 200);
        LivingEntity foe = foe(helper, THERE), beside = foe(helper, BESIDE);
        Chloris boss = helper.spawn(ModMobs.CHLORIS.get(), THERE.west(3));
        boss.setNoAi(true);
        near(new Rune(Engraving.STONE, 60, 0).stoneChance(), 7, "확률");
        near(new Rune(Engraving.STONE, 60, 2).stoneTicks(), 34, "2강이면 0.2초 더");
        hit(player, foe);
        helper.runAfterDelay(2, () -> {
            check(Petrify.isStatue(foe), "굳음");
            check(!Petrify.isStatue(beside), "옆의 적은 아직");
            foe.setHealth(1);
            hit(player, foe);
        });
        helper.runAfterDelay(6, () -> {
            check(!foe.isAlive(), "굳은 적이 깨짐");
            check(Petrify.isStatue(beside), "파편에 옆의 적도 굳음");
            hit(player, boss);
        });
        helper.runAfterDelay(9, () -> {
            check(!Petrify.isStatue(boss) && boss.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "보스는 느려지기만 함");
            boss.discard();
            leave(helper, player);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_scroll_melts", timeoutTicks = 200)
    public static void stoneMeltsByItself(GameTestHelper helper) {
        Tester player = armed(helper, Engraving.STONE, 100, 0);
        LivingEntity foe = foe(helper, THERE);
        Petrify.freeze(foe, 20, () -> check(false, "저절로 풀리면 파편이 튀지 않음"));
        helper.runAfterDelay(10, () -> check(Petrify.isStatue(foe), "1초 동안 굳음"));
        helper.runAfterDelay(30, () -> {
            check(!Petrify.isStatue(foe) && foe.isAlive(), "1초 뒤 풀림");
            leave(helper, player);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_scroll_bloom")
    public static void flowersBurstAndHeal(GameTestHelper helper) {
        Tester player = armed(helper, Engraving.BLOOM, 60, 0);
        player.setHealth(10);
        LivingEntity foe = foe(helper, THERE), beside = foe(helper, BESIDE), cow = dummy(helper, EntityType.COW, THERE.west(2));
        hit(player, foe);
        float swept = lost(beside);
        weaken(foe);
        foe.hurt(foe.damageSources().fellOutOfWorld(), 100);
        helper.runAfterDelay(3, () -> {
            near(lost(beside) - swept, 7, "꽃이 터진 피해");
            near(player.getHealth(), 12, "2 회복");
            near(lost(cow), 0, "동물은 안 다침");
            // 꽃이 터진 피해로 죽은 적은 다시 터지지 않는다.
            LivingEntity next = foe(helper, THERE);
            hit(player, beside);
            hit(player, next);
            beside.setHealth(3);
            player.setHealth(10);
            LivingEntity far = foe(helper, BESIDE.east(2));
            weaken(next);
            next.hurt(next.damageSources().fellOutOfWorld(), 100);
            helper.runAfterDelay(4, () -> {
                check(!beside.isAlive(), "꽃에 쓰러짐");
                near(lost(far), 0, "이어서 터지지 않음");
                near(player.getHealth(), 12, "한 번만 회복");
                leave(helper, player);
            });
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_scroll_blood")
    public static void bloodBloomCostsAndSpreads(GameTestHelper helper) {
        Tester player = armed(helper, Engraving.BLOOD, 10, 0);
        LivingEntity foe = foe(helper, THERE), beside = foe(helper, BESIDE), last = foe(helper, BESIDE.east(3));
        hit(player, foe);
        near(player.getHealth(), 19, "꽃을 심으면 체력 1");
        hit(player, foe);
        near(player.getHealth(), 19, "이미 핀 적에게는 더 안 씀");
        float swept = lost(beside);
        foe.kill();
        helper.runAfterDelay(3, () -> {
            near(lost(beside) - swept, 22, "핏빛 꽃의 피해");
            near(player.getHealth(), 20, "회복하고, 옮겨붙은 꽃에는 체력을 안 씀");
            near(lost(last), 0, "먼 적은 안 맞음");
            beside.kill();
        });
        helper.runAfterDelay(6, () -> {
            near(lost(last), 22, "옮겨붙은 꽃도 터짐");
            leave(helper, player);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_scroll_jest")
    public static void jestRollsThreeTricks(GameTestHelper helper) {
        Tester player = armed(helper, Engraving.JEST, 60, 0);
        List<LivingEntity> foes = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            LivingEntity foe = foe(helper, THERE);
            // 한자리에 겹쳐도 폭죽이 서로 닿지 않게 하나씩 때리고 멀리 보낸다.
            foe.moveTo(foe.position().add(0, 20 + i * 6, 0));
            foe.setNoGravity(true);
            foes.add(foe);
        }
        foes.forEach(foe -> hit(player, foe));
        helper.runAfterDelay(3, () -> {
            int fire = 0, ice = 0, firework = 0;
            for (LivingEntity foe : foes) {
                boolean burns = foe.isOnFire(), slow = foe.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), burst = !burns && lost(foe) > 4;
                check((burns ? 1 : 0) + (slow ? 1 : 0) + (burst ? 1 : 0) == 1, "하나씩만 나옴 " + burns + slow + lost(foe));
                if (burns) fire++;
                if (slow) ice++;
                if (burst) firework++;
            }
            check(fire > 2 && ice > 2 && firework > 2, "세 가지가 고루 나옴 " + fire + " " + ice + " " + firework);
            leave(helper, player);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_scroll_wraith", timeoutTicks = 200)
    public static void slainFoesBecomeGhosts(GameTestHelper helper) {
        Tester player = armed(helper, Engraving.WRAITH, 100, 0);
        LivingEntity target = foe(helper, THERE.west(2));
        for (int i = 0; i < 2; i++) {
            LivingEntity foe = foe(helper, THERE);
            weaken(foe);
            hit(player, foe);
        }
        LivingEntity cow = dummy(helper, EntityType.COW, THERE);
        weaken(cow);
        hit(player, cow);
        helper.runAfterDelay(2, () -> {
            List<Ghost> all = ghosts(helper);
            near(all.size(), 1, "100%는 한 마리까지, 동물은 안 됨");
            Ghost ghost = all.get(0);
            check(ghost.body() == EntityType.VINDICATOR && ghost.isOwnedBy(player), "죽은 적의 모습 " + ghost.body());
            near(ghost.getBbHeight(), EntityType.VINDICATOR.getHeight(), "크기도 같음");
            check(!ghost.hurt(player.damageSources().playerAttack(player), 5) || ghost.isAlive(), "내 유령");
        });
        helper.runAfterDelay(95, () -> check(lost(target) > 0, "유령이 싸움 " + lost(target)));
        helper.runAfterDelay(115, () -> {
            check(ghosts(helper).isEmpty(), "5초 뒤 사라짐");
            leave(helper, player);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_scroll_arrow", timeoutTicks = 100)
    public static void arrowsCarryThePower(GameTestHelper helper) {
        Tester player = join(helper, Items.BOW, 1);
        new Rune(Engraving.BLOOM, 60, 0).put(player.getMainHandItem());
        player.setHealth(10);
        LivingEntity foe = foe(helper, THERE), beside = foe(helper, BESIDE);
        player.startUsingItem(InteractionHand.MAIN_HAND);
        Arrow arrow = new Arrow(helper.getLevel(), player);
        arrow.pickup = Arrow.Pickup.ALLOWED;
        arrow.moveTo(foe.getX(), foe.getY() + 1, foe.getZ() - 1);
        arrow.setDeltaMovement(new Vec3(0, 0, 1.5));
        helper.getLevel().addFreshEntity(arrow);
        player.stopUsingItem();
        // 쏜 뒤에 다른 것을 들어도 화살의 힘은 그대로다.
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.runAfterDelay(6, () -> {
            check(lost(foe) > 0, "화살에 맞음");
            foe.kill();
        });
        helper.runAfterDelay(9, () -> {
            near(lost(beside), 7, "화살로 심은 꽃이 터짐");
            leave(helper, player);
        });
    }

    /** 새긴 힘의 피해가 다시 새긴 힘을 부르지 않는다. 신화 무기의 스킬에도 붙지 않는다. */
    @GameTest(template = FLOOR, batch = "levelzombies_scroll_loop")
    public static void powersDoNotLoop(GameTestHelper helper) {
        Tester player = armed(helper, Engraving.WRAITH, 10, 0);
        LivingEntity foe = foe(helper, THERE), beside = foe(helper, BESIDE);
        // 휩쓸려 맞은 적이나 스킬에 죽은 적은 유령이 되지 않는다.
        weaken(beside);
        beside.hurt(player.damageSources().playerAttack(player), 100);
        check(!beside.isAlive(), "쓰러짐");
        helper.runAfterDelay(2, () -> {
            check(ghosts(helper).isEmpty(), "직접 때린 것이 아니면 유령이 안 됨");
            weaken(foe);
            hit(player, foe);
        });
        helper.runAfterDelay(4, () -> {
            near(ghosts(helper).size(), 1, "직접 때려 잡으면 유령");
            leave(helper, player);
        });
    }

    // ---- 재와 보상 ----

    @GameTest(template = FLOOR, batch = "levelzombies_scroll_trade", timeoutTicks = 200)
    public static void ashesBecomeScroll(GameTestHelper helper) {
        Tester player = join(helper, Items.AIR, 1);
        BlockPos place = HERE.south(2);
        helper.setBlock(place, MythItems.GODS_ANVIL.get());
        GodsAnvilEntity anvil = (GodsAnvilEntity) helper.getBlockEntity(place);
        player.getInventory().add(new ItemStack(ScrollItems.ASH.get(), 9));
        anvil.trade(player, Engraving.WRAITH);
        check(anvil.work() == GodsAnvilEntity.Work.NONE, "아홉 개로는 안 됨");
        near(count(player, ScrollItems.ASH.get()), 9, "재를 안 가져감");
        player.getInventory().add(new ItemStack(ScrollItems.ASH.get(), 3));
        anvil.trade(player, Engraving.WRAITH);
        near(count(player, ScrollItems.ASH.get()), 2, "열 개를 가져감");
        helper.runAfterDelay(80, () -> {
            near(count(player, ScrollItems.scroll(Engraving.WRAITH, 60)), 1, "고른 보스의 60% 주문서");
            leave(helper, player);
        });
    }

    private static List<ItemStack> drops(GameTestHelper helper, LivingEntity boss, Player killer) {
        List<ItemEntity> drops = new ArrayList<>();
        MinecraftForge.EVENT_BUS.post(new LivingDropsEvent(boss, killer.damageSources().playerAttack(killer), drops, 0, true));
        return drops.stream().map(ItemEntity::getItem).filter(stack -> stack.getItem() instanceof ScrollItem || stack.is(ScrollItems.BLOOD_FLOWER.get()) || stack.is(ScrollItems.MERCY_FLOWER.get())).toList();
    }

    @GameTest(template = FLOOR, batch = "levelzombies_scroll_drops")
    public static void bossesDropScrolls(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        Map<String, Engraving> bosses = Map.of("medusa", Engraving.STONE, "medusa_hard", Engraving.STONE, "chloris", Engraving.BLOOM, "chloris_hard", Engraving.BLOOM,
                "jack", Engraving.JEST, "jack_hard", Engraving.JEST, "dead_lord", Engraving.WRAITH);
        bosses.forEach((id, kind) -> {
            EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(LevelZombies.id(id));
            check(type != null && type != EntityType.PIG, id + " 보스가 있다");
            LivingEntity boss = (LivingEntity) type.create(helper.getLevel());
            int found = 0;
            for (int i = 0; i < 300; i++) {
                List<ItemStack> drops = drops(helper, boss, player);
                check(drops.size() <= 1, id + " 한 장까지");
                for (ItemStack stack : drops) check(((ScrollItem) stack.getItem()).rune.kind() == kind, id + "의 주문서 " + stack);
                found += drops.size();
            }
            int wanted = id.endsWith("_hard") || id.equals("dead_lord") ? 150 : 60;
            check(Math.abs(found - wanted) < 45, id + " 확률 " + found + "/300");
        });
        RandomSource random = RandomSource.create(1);
        int[] counts = new int[101];
        for (int i = 0; i < 2000; i++) counts[((ScrollItem) ScrollDrops.roll(random, Engraving.HOLY).getItem()).rune.chance()]++;
        check(Math.abs(counts[100] - 1000) < 100 && Math.abs(counts[60] - 700) < 100 && Math.abs(counts[10] - 300) < 80, "100%, 60%, 10%의 몫 " + counts[100] + " " + counts[60] + " " + counts[10]);
        helper.succeed();
    }

    @GameTest(template = FLOOR, batch = "levelzombies_scroll_dawn")
    public static void dawnGivesHolyOrFallen(GameTestHelper helper) {
        Vec3 place = Vec3.atBottomCenterOf(helper.absolutePos(HERE));
        for (int saved : new int[]{0, 1, 6}) {
            ScrollDrops.dawn(helper.getLevel(), place, saved);
            List<ItemEntity> found = helper.getLevel().getEntitiesOfClass(ItemEntity.class, area(helper), item -> item.getItem().getItem() instanceof ScrollItem);
            near(found.size(), 1, "늘 한 장");
            check(((ScrollItem) found.get(0).getItem().getItem()).rune.kind() == (saved == 0 ? Engraving.FALLEN : Engraving.HOLY), saved + "명을 구함");
            found.forEach(Entity::discard);
        }
        helper.succeed();
    }

    /** 광폭화한 채로 이기면 핏빛 꽃, 잠재우고 이기면 용서의 꽃, 둘 다 아니면 꽃이 없다. */
    @GameTest(template = FLOOR, batch = "levelzombies_scroll_rage")
    public static void chlorisLeavesOneFlower(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        for (EntityType<? extends Chloris> type : List.of(ModMobs.CHLORIS.get(), ModMobs.HARD_CHLORIS.get())) {
            Chloris chloris = type.create(helper.getLevel());
            check(flowers(helper, chloris, player).isEmpty(), "화나지 않았으면 꽃이 없음");
            CompoundTag tag = new CompoundTag();
            chloris.addAdditionalSaveData(tag);
            CompoundTag calmed = tag.copy();
            calmed.putBoolean("Calmed", true);
            chloris.readAdditionalSaveData(calmed);
            check(chloris.wasCalmed(), "잠재운 것을 저장함");
            check(flowers(helper, chloris, player).equals(List.of(ScrollItems.MERCY_FLOWER.get())), "용서의 꽃");
        }
        helper.succeed();
    }

    static List<Item> flowers(GameTestHelper helper, Chloris chloris, Player player) {
        return drops(helper, chloris, player).stream().map(ItemStack::getItem).filter(item -> !(item instanceof ScrollItem)).toList();
    }
}
