package levelzombies.gametest;

import levelzombies.LevelZombies;
import levelzombies.child.Act;
import levelzombies.child.Age;
import levelzombies.child.Child;
import levelzombies.child.ChildActions;
import levelzombies.child.ChildData;
import levelzombies.child.ChildItems;
import levelzombies.child.Children;
import levelzombies.child.FlowerMerchant;
import levelzombies.child.Form;
import levelzombies.gametest.MythGearTests.Tester;
import levelzombies.mob.ModMobs;
import levelzombies.net.ChildAction;
import levelzombies.scroll.Engraving;
import levelzombies.scroll.ScrollItem;
import levelzombies.scroll.ScrollItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static levelzombies.gametest.HighTests.dummy;
import static levelzombies.gametest.MythGearTests.THERE;
import static levelzombies.gametest.MythGearTests.foe;
import static levelzombies.gametest.MythGearTests.join;
import static levelzombies.gametest.MythGearTests.leave;
import static levelzombies.gametest.ZombieTests.FLOOR;
import static levelzombies.gametest.ZombieTests.area;
import static levelzombies.gametest.ZombieTests.check;
import static levelzombies.gametest.ZombieTests.near;

/** 아기 클로리스: 자라기, 배우기, 스스로 싸우기, 떠나기. 기술이 옆 시험장까지 닿으므로 하나씩 따로 돌린다. */
@GameTestHolder(LevelZombies.ID)
@PrefixGameTestTemplate(false)
public class ChildTests {
    // ---- 도구 ----

    private static Tester parent(GameTestHelper helper, String sprout) {
        Tester player = join(helper, Items.STICK, 1);
        order(player, "begin " + sprout);
        check(Children.of(player) != null, "아이가 태어난다");
        return player;
    }

    /** 다 자란 아이가 있는 사람 */
    private static Tester grown(GameTestHelper helper, Form form, int points, boolean fire) {
        Tester player = parent(helper, fire ? "fire" : "flower");
        order(player, "form " + form.id());
        order(player, "grow 600");
        order(player, "points " + points);
        Children.of(player).setTarget(null);
        return player;
    }

    private static void order(Tester player, String line) {
        var source = player.createCommandSourceStack().withPermission(2).withSuppressedOutput();
        check(player.getServer().getCommands().performPrefixedCommand(source, "/levelzombies child " + line) == 1, "명령어 " + line);
    }

    private static ChildData data(Tester player) {
        return ChildData.of(player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound("LevelZombiesChild"));
    }

    /** 아이에게 준다. 받았으면 참이다. */
    private static boolean give(Tester player, ItemStack stack) {
        order(player, "ready");
        return offer(player, stack);
    }

    private static boolean offer(Tester player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        Children.of(player).interact(player, InteractionHand.MAIN_HAND);
        return player.getMainHandItem().isEmpty();
    }

    private static ItemStack scroll(Engraving kind, int chance) {
        for (Item item : ForgeRegistries.ITEMS) if (item instanceof ScrollItem scroll && scroll.rune.kind() == kind && scroll.rune.chance() == chance) return new ItemStack(item);
        throw new IllegalStateException(kind + " " + chance);
    }

    // ---- 자라기 ----

    @GameTest(template = FLOOR, batch = "levelzombies_child_grow")
    public static void growsWithKills(GameTestHelper helper) {
        Tester player = parent(helper, "flower");
        double before = 0;
        for (Age age : Age.values()) {
            order(player, "grow " + age.kills);
            check(data(player).age() == age, age + "이 된다");
            check(Children.of(player).getMaxHealth() > before, age + "의 체력이 는다");
            before = Children.of(player).getMaxHealth();
        }
        check(Children.of(player).flies(), "어른은 난다");
        leave(helper, player);
    }

    @GameTest(template = FLOOR, batch = "levelzombies_child_food")
    public static void foodShapesTheChild(GameTestHelper helper) {
        Tester player = parent(helper, "flower");
        order(player, "grow 100");
        for (int i = 0; i < 3; i++) check(give(player, new ItemStack(Items.POPPY)), "양귀비를 먹는다");
        check(data(player).form() == Form.RED, "빨간 꽃은 장미 전사");
        for (int i = 0; i < 4; i++) check(give(player, new ItemStack(Items.OAK_SAPLING)), "묘목을 먹는다");
        check(data(player).form() == Form.TREE, "나무는 나무 수호자");
        check(give(player, new ItemStack(ScrollItems.BLOOD_FLOWER.get())), "핏빛 꽃을 먹는다");
        check(data(player).form() == Form.RAGE, "핏빛 꽃은 한 송이로도 화난 여신");
        check(!give(player, new ItemStack(Items.STICK)), "막대기는 안 먹는다");
        leave(helper, player);
    }

    @GameTest(template = FLOOR, batch = "levelzombies_child_full", timeoutTicks = 300)
    public static void eatsThreeTimesADay(GameTestHelper helper) {
        Tester player = parent(helper, "flower");
        order(player, "ready");
        for (int i = 0; i < 4; i++) {
            int turn = i;
            helper.runAfterDelay(1 + 80L * i, () -> check(offer(player, new ItemStack(Items.DANDELION)) == turn < 3, "하루에 세 번: " + turn));
        }
        helper.runAfterDelay(250, () -> leave(helper, player));
    }

    // ---- 배우기 ----

    @GameTest(template = FLOOR, batch = "levelzombies_child_learn")
    public static void scrollsNeverFail(GameTestHelper helper) {
        Tester player = parent(helper, "flower");
        order(player, "grow 300");
        check(!give(player, scroll(Engraving.STONE, 10)), "어리면 못 배운다");
        order(player, "grow 600");
        for (int i = 0; i <= ChildData.TOP_LEVEL; i++) {
            check(give(player, scroll(Engraving.STONE, 10)), "10% 주문서도 늘 배운다");
            near(data(player).level(Act.STONE), i, "단계");
        }
        check(!give(player, scroll(Engraving.STONE, 100)), "끝까지 익히면 받지 않는다");
        check(data(player).used().contains(Act.STONE), "빈 칸에 바로 들어간다");
        check(data(player).undecided() == Act.STONE, "길을 골라야 한다");
        ChildActions.run(player, new ChildAction(ChildAction.Kind.PATH, Act.STONE.ordinal(), 2));
        near(data(player).path(Act.STONE), 2, "넓게");
        ChildActions.run(player, new ChildAction(ChildAction.Kind.PATH, Act.STONE.ordinal(), 1));
        near(data(player).path(Act.STONE), 2, "길은 한 번만 고른다");
        leave(helper, player);
    }

    @GameTest(template = FLOOR, batch = "levelzombies_child_room")
    public static void memoryScrollWidensSlots(GameTestHelper helper) {
        Tester player = grown(helper, Form.RED, 3000, false);
        near(data(player).used().size(), 4, "제 솜씨 네 가지");
        order(player, "learn stone");
        check(data(player).used().contains(Act.STONE) && data(player).used().size() == 4, "칸이 차 있어도 배운 기술이 먼저 들어간다");
        for (int room = 5; room <= ChildData.MOST_ROOM; room++) {
            check(give(player, new ItemStack(ChildItems.SCROLL_MEMORY.get())), "기억의 주문서");
            near(data(player).room(), room, "칸");
        }
        check(!give(player, new ItemStack(ChildItems.SCROLL_MEMORY.get())), "일곱 칸이 끝이다");
        near(data(player).used().size(), 5, "빈 칸을 아는 기술로 채운다");
        ChildActions.run(player, new ChildAction(ChildAction.Kind.SLOT, Act.STONE.ordinal(), 0));
        check(!data(player).used().contains(Act.STONE), "칸에서 뺀다");
        leave(helper, player);
    }

    // ---- 스스로 싸우기 ----

    /** 주인이 아무것도 하지 않아도 히든 기술, 배운 기술, 제 기술 차례로 쓰고, 다시 쓸 수 있게 되면 또 쓴다. */
    @GameTest(template = FLOOR, batch = "levelzombies_child_auto", timeoutTicks = 1400)
    public static void usesSkillsByItself(GameTestHelper helper) {
        Tester player = grown(helper, Form.RED, 3000, false);
        order(player, "learn stone");
        order(player, "learn moon");
        order(player, "ready");
        LivingEntity foe = foe(helper, THERE);
        Child child = Children.of(player);
        List<Act> used = new ArrayList<>();
        int[] last = {child.actAt};
        Act[] now = {Act.NONE};
        helper.onEachTick(() -> {
            Act act = child.act();
            if (act == now[0] && child.actAt == last[0]) return;
            now[0] = act;
            last[0] = child.actAt;
            if (act.group != Act.Group.MOOD) used.add(act);
        });
        helper.runAfterDelay(1100, () -> {
            check(used.size() > 6, "계속 싸운다: " + used);
            check(used.get(0) == Act.MOON, "히든 기술이 먼저다: " + used);
            check(used.get(1) == Act.STONE, "그다음은 배운 기술이다: " + used);
            check(used.stream().filter(act -> act == Act.STONE).count() >= 3, "다시 쓸 수 있을 때마다 배운 기술을 쓴다: " + used);
            check(used.stream().filter(act -> act == Act.MOON).count() == 1, "히든 기술은 5분에 한 번이다: " + used);
            check(used.containsAll(Set.of(Act.MASTER, Act.ATTACK)), "솜씨로 얻은 기술도 쓴다: " + used);
            check(foe.getHealth() < 800, "적이 다친다: " + foe.getHealth());
            leave(helper, player);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_child_heal", timeoutTicks = 200)
    public static void healerHealsWithoutFoes(GameTestHelper helper) {
        Tester player = grown(helper, Form.YELLOW, 0, false);
        player.setHealth(6);
        helper.runAfterDelay(160, () -> {
            check(player.getHealth() > 8, "주인을 고친다: " + player.getHealth());
            leave(helper, player);
        });
    }

    /** 그 모습의 기술을 하나씩 써 본다. 모습과 상관없는 것은 장미 전사만 쓴다. */
    private static void tryAll(GameTestHelper helper, Form form) {
        Tester player = grown(helper, form, 3000, true);
        LivingEntity foe = foe(helper, THERE), other = foe(helper, THERE.east(1));
        List<Act> acts = java.util.Arrays.stream(Act.values()).filter(act -> act != Act.NONE && act != Act.PETAL && (form == Form.RED || !act.id(form).equals(act.id()))).toList();
        long when = 2;
        for (Act act : acts) {
            long start = when;
            when += act.group == Act.Group.HIDDEN ? 125 : 75;
            float[] before = new float[1];
            helper.runAfterDelay(start, () -> {
                foe.setHealth(1000);
                foe.invulnerableTime = 0;
                Children.of(player).moveTo(player.getX(), player.getY(), player.getZ() + 1.5, 0, 0);
                order(player, "cast " + act.id());
                before[0] = foe.getHealth() + other.getHealth();
                check(Children.of(player).act() == act, form + "의 " + act);
            });
            boolean harms = Set.of(Act.SKILLED, Act.BLOOM, Act.STONE, Act.WRAITH, Act.ARROW, Act.GODDESS, Act.MOON, Act.TOGETHER).contains(act) && form != Form.YELLOW || act == Act.ATTACK && form != Form.YELLOW;
            if (harms) helper.runAfterDelay(when - 5, () -> check(foe.getHealth() + other.getHealth() < before[0], form + "의 " + act + "에 적이 다친다"));
        }
        helper.runAfterDelay(when, () -> {
            check(Children.of(player) != null, "아이가 그대로 있다");
            leave(helper, player);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_child_red", timeoutTicks = 2400)
    public static void redUsesEverySkill(GameTestHelper helper) {
        tryAll(helper, Form.RED);
    }

    @GameTest(template = FLOOR, batch = "levelzombies_child_yellow", timeoutTicks = 2400)
    public static void yellowUsesEverySkill(GameTestHelper helper) {
        tryAll(helper, Form.YELLOW);
    }

    @GameTest(template = FLOOR, batch = "levelzombies_child_tree", timeoutTicks = 2400)
    public static void treeUsesEverySkill(GameTestHelper helper) {
        tryAll(helper, Form.TREE);
    }

    @GameTest(template = FLOOR, batch = "levelzombies_child_wither", timeoutTicks = 2400)
    public static void witherUsesEverySkill(GameTestHelper helper) {
        tryAll(helper, Form.WITHER);
    }

    @GameTest(template = FLOOR, batch = "levelzombies_child_rainbow", timeoutTicks = 2400)
    public static void rainbowUsesEverySkill(GameTestHelper helper) {
        tryAll(helper, Form.RAINBOW);
    }

    @GameTest(template = FLOOR, batch = "levelzombies_child_rage", timeoutTicks = 2400)
    public static void rageUsesEverySkill(GameTestHelper helper) {
        tryAll(helper, Form.RAGE);
    }

    // ---- 히든 기술 ----

    @GameTest(template = FLOOR, batch = "levelzombies_child_time", timeoutTicks = 200)
    public static void stoppedTimeGathersDamage(GameTestHelper helper) {
        Tester player = grown(helper, Form.RED, 0, false);
        LivingEntity foe = foe(helper, THERE), boss = dummy(helper, ModMobs.MEDUSA.get(), THERE.east(2));
        order(player, "cast time");
        helper.runAfterDelay(50, () -> {
            foe.invulnerableTime = 0;
            foe.hurt(player.damageSources().playerAttack(player), 50);
            near(foe.getHealth(), 1000, "멈춘 동안에는 다치지 않는다");
            boss.invulnerableTime = 0;
            boss.hurt(player.damageSources().playerAttack(player), 50);
            check(boss.getHealth() < 1000 && boss.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "보스는 느려지기만 한다");
        });
        helper.runAfterDelay(140, () -> {
            check(foe.getHealth() <= 945, "풀리면 한꺼번에 다친다: " + foe.getHealth());
            leave(helper, player);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_child_petal")
    public static void lastPetalSavesOnceADay(GameTestHelper helper) {
        Tester player = grown(helper, Form.RED, 0, false);
        order(player, "learn petal");
        order(player, "ready");
        player.setHealth(1);
        check(MinecraftForge.EVENT_BUS.post(new LivingDeathEvent(player, player.damageSources().generic())), "쓰러질 주인을 살린다");
        near(player.getHealth(), player.getMaxHealth() / 2, "체력 절반");
        check(!MinecraftForge.EVENT_BUS.post(new LivingDeathEvent(player, player.damageSources().generic())), "하루에 한 번");
        leave(helper, player);
    }

    // ---- 떠나기 ----

    @GameTest(template = FLOOR, batch = "levelzombies_child_safe")
    public static void onlyFoesHurtIt(GameTestHelper helper) {
        Tester player = grown(helper, Form.RED, 0, false);
        Child child = Children.of(player);
        LivingEntity foe = foe(helper, THERE);
        for (DamageSource source : List.of(player.damageSources().lava(), player.damageSources().fall(), player.damageSources().inFire(), player.damageSources().drown(), player.damageSources().playerAttack(player), player.damageSources().fellOutOfWorld())) {
            child.invulnerableTime = 0;
            check(!child.hurt(source, 1000) && child.isAlive(), source.getMsgId() + "에는 다치지 않는다");
        }
        child.invulnerableTime = 0;
        check(child.hurt(foe.damageSources().mobAttack(foe), 5) && child.getHealth() < child.getMaxHealth(), "적에게는 다친다");
        leave(helper, player);
    }

    @GameTest(template = FLOOR, batch = "levelzombies_child_leave", timeoutTicks = 400)
    public static void leavesAFlowerForTheNext(GameTestHelper helper) {
        Tester player = grown(helper, Form.RED, 3000, false);
        LivingEntity foe = foe(helper, THERE);
        check(give(player, new ItemStack(ScrollItems.MERCY_FLOWER.get())), "용서의 꽃을 받는다");
        Child child = Children.of(player);
        child.invulnerableTime = 0;
        child.hurt(foe.damageSources().mobAttack(foe), 1000);
        check(child.isAlive() && child.getHealth() == child.getMaxHealth(), "한 번은 다시 일어난다");
        check(!give(player, new ItemStack(ScrollItems.MERCY_FLOWER.get())), "두 송이는 안 받는다");
        child.invulnerableTime = 0;
        child.hurt(foe.damageSources().mobAttack(foe), 1000);
        check(!child.isAlive() && Children.of(player) == null, "두 번째는 떠난다");
        helper.runAfterDelay(130, () -> {
            List<ItemEntity> left = helper.getLevel().getEntitiesOfClass(ItemEntity.class, area(helper).inflate(8), item -> item.getItem().is(ChildItems.FLOWER_LEFT.get()));
            near(left.size(), 1, "남겨진 꽃");
            ItemStack flower = left.get(0).getItem().copy();
            check(ChildItems.formOf(flower) == Form.RED, "떠난 아이의 꽃이다");
            order(player, "begin flower");
            near(data(player).kills(), 0, "처음부터 다시");
            check(give(player, flower), "다음 아이가 받는다");
            check(data(player).canDo(Act.GHOST), "명인이었으면 떠난 친구를 배운다");
            leave(helper, player);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_child_shop")
    public static void merchantBringsTheCart(GameTestHelper helper) {
        Tester player = grown(helper, Form.RED, 0, false);
        // 시험장은 땅속이라 땅 위로 올라가야 상인이 찾아온다.
        BlockPos ground = helper.getLevel().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, player.blockPosition());
        player.setPos(player.getX(), ground.getY(), player.getZ());
        // 시험 월드의 땅은 돌릴 때마다 달라서 바다일 수도 있다.
        BlockPos.betweenClosed(ground.offset(-14, 0, -14), ground.offset(14, 3, 14)).forEach(pos -> helper.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
        BlockPos.betweenClosed(ground.offset(-14, -1, -14), ground.offset(14, -1, 14)).forEach(pos -> helper.getLevel().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
        for (int i = 0; i < 20 && merchants(player) == 0; i++) player.getServer().getCommands().performPrefixedCommand(player.createCommandSourceStack().withPermission(2).withSuppressedOutput(), "/levelzombies child merchant");
        near(merchants(player), 1, "상인이 한 명 온다");
        leave(helper, player);
    }

    private static int merchants(Tester player) {
        return player.level().getEntitiesOfClass(FlowerMerchant.class, player.getBoundingBox().inflate(40)).size();
    }
}
