package levelzombies.gametest;

import levelzombies.Harm;
import levelzombies.LevelZombies;
import levelzombies.gametest.MedusaTests.Tester;
import levelzombies.jack.CircusTent;
import levelzombies.jack.HardJack;
import levelzombies.jack.Jack;
import levelzombies.jack.Jack.Action;
import levelzombies.jack.Jack.Phase;
import levelzombies.jack.Jack.Skin;
import levelzombies.jack.Jack.Tint;
import levelzombies.jack.JackClone;
import levelzombies.jack.JackProp;
import levelzombies.jack.TrickBox;
import levelzombies.jack.Tricks;
import levelzombies.mob.ModMobs;
import levelzombies.net.Trick;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static levelzombies.gametest.MedusaTests.clean;
import static levelzombies.gametest.MedusaTests.join;
import static levelzombies.gametest.MedusaTests.leave;
import static levelzombies.gametest.ZombieTests.FLOOR;
import static levelzombies.gametest.ZombieTests.MIDDLE;
import static levelzombies.gametest.ZombieTests.check;
import static levelzombies.gametest.ZombieTests.near;

/** 미친 광대 잭. 무대가 시험장보다 넓어서 하늘에 천막을 세우고 하나씩 따로 돌린다. */
@GameTestHolder(LevelZombies.ID)
@PrefixGameTestTemplate(false)
public class JackTests {
    private static final int SKY = 40;

    private static BlockPos center(GameTestHelper helper) {
        return helper.absolutePos(MIDDLE).above(SKY);
    }

    private static CircusTent tent(GameTestHelper helper) {
        clean(helper);
        // 낮이면 천막이 사라진다.
        helper.getLevel().setDayTime(18000);
        CircusTent tent = CircusTent.of(helper.getLevel());
        tent.remove(helper.getLevel());
        tent.build(helper.getLevel(), center(helper));
        return tent;
    }

    private static <T extends Jack> T jack(GameTestHelper helper, EntityType<T> type) {
        T jack = type.create(helper.getLevel());
        Vec3 stage = Vec3.atBottomCenterOf(center(helper));
        jack.enterTent(stage);
        jack.moveTo(stage.x, stage.y, stage.z, 0, 0);
        jack.start(Action.BOW);
        helper.getLevel().addFreshEntity(jack);
        return jack;
    }

    /** 잭에게서 남쪽으로 떨어진 곳에 선 튼튼한 골렘 */
    private static LivingEntity golem(GameTestHelper helper, double away) {
        Mob golem = (Mob) HighTests.dummy(helper, EntityType.IRON_GOLEM, MIDDLE);
        Vec3 stage = Vec3.atBottomCenterOf(center(helper));
        golem.moveTo(stage.x, stage.y, stage.z + away, 180, 0);
        return golem;
    }

    private static <T extends Entity> List<T> around(GameTestHelper helper, Class<T> type) {
        return helper.getLevel().getEntitiesOfClass(type, new AABB(center(helper)).inflate(24));
    }

    private static void finish(GameTestHelper helper) {
        clean(helper);
        CircusTent.of(helper.getLevel()).remove(helper.getLevel());
        helper.succeed();
    }

    /** 스킬을 차례로 모두 쓰게 하고 지나간 동작을 모은다. */
    private static Set<Action> show(GameTestHelper helper, Jack jack, LivingEntity target, Deque<String> skills) {
        Set<Action> seen = EnumSet.noneOf(Action.class);
        helper.onEachTick(() -> {
            if (jack.isRemoved() || !target.isAlive()) return;
            jack.setTarget(target);
            target.setHealth(target.getMaxHealth());
            seen.add(jack.action());
            if (jack.action() == Action.NONE && !skills.isEmpty()) {
                jack.useNext(skills.peek());
                // 뽑아 둔 스킬이 시작되면 다음 것으로 넘어간다.
                helper.runAfterDelay(1, () -> {
                    if (jack.action() != Action.NONE && jack.action() != Action.SLAP) skills.poll();
                });
            }
        });
        return seen;
    }

    @GameTest(template = FLOOR, batch = "levelzombies_jack_phases", timeoutTicks = 500)
    public static void splitsThenGoesMadThenDies(GameTestHelper helper) {
        tent(helper);
        Jack jack = jack(helper, ModMobs.JACK.get());
        LivingEntity golem = golem(helper, 6);
        helper.onEachTick(() -> jack.setTarget(golem));
        helper.runAfterDelay(30, () -> check(!jack.hurt(jack.damageSources().generic(), 50), "인사하는 동안은 다치지 않음"));
        helper.runAfterDelay(65, () -> {
            jack.start(Action.NONE);
            jack.hurt(jack.damageSources().generic(), 5000);
            near(jack.getHealth(), 130, "한 번에 큰 피해를 받아도 절반에서 멈춤");
        });
        helper.runAfterDelay(125, () -> {
            check(jack.phase() == Phase.SPLIT && jack.skin() == Skin.LAUGH, "빨강으로 갈라짐 " + jack.phase());
            List<JackClone> clones = around(helper, JackClone.class);
            near(clones.size(), 1, "파랑 잭 하나");
            JackClone blue = clones.get(0);
            near(blue.getHealth(), 39, "파랑 잭의 체력");
            blue.start(Action.NONE);
            blue.hurt(blue.damageSources().generic(), 5000);
        });
        helper.runAfterDelay(130, () -> {
            near(around(helper, JackClone.class).size(), 0, "파랑 잭이 쓰러짐");
            check(jack.isGrown(), "남은 쪽이 커짐");
            near(jack.getHealth(), 91, "막대에서 파랑의 몫이 빠짐");
            jack.start(Action.NONE);
            jack.invulnerableTime = 0;
            jack.hurt(jack.damageSources().generic(), 5000);
            near(jack.getHealth(), 52, "5분의 1에서 멈춤");
        });
        helper.runAfterDelay(180, () -> {
            check(jack.phase() == Phase.MAD && jack.skin() == Skin.MAD && !jack.isGrown(), "광폭화 " + jack.phase());
            jack.start(Action.NONE);
            jack.invulnerableTime = 0;
            jack.hurt(jack.damageSources().generic(), 5000);
            check(jack.isDeadOrDying(), "광폭화한 다음에는 쓰러짐");
        });
        helper.runAfterDelay(215, () -> {
            Item invitation = ModMobs.TORN_INVITATION.get();
            check(around(helper, ItemEntity.class).stream().anyMatch(item -> item.getItem().is(invitation)), "찢어진 초대장을 떨어뜨림");
            finish(helper);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_jack_blue", timeoutTicks = 400)
    public static void blueTakesOverWhenRedFallsFirst(GameTestHelper helper) {
        tent(helper);
        Jack jack = jack(helper, ModMobs.JACK.get());
        LivingEntity golem = golem(helper, 6);
        helper.onEachTick(() -> jack.setTarget(golem));
        helper.runAfterDelay(65, () -> {
            jack.start(Action.NONE);
            jack.hurt(jack.damageSources().generic(), 5000);
        });
        helper.runAfterDelay(125, () -> {
            jack.start(Action.NONE);
            jack.invulnerableTime = 0;
            jack.hurt(jack.damageSources().generic(), 5000);
            near(jack.getHealth(), 91, "빨강의 몫까지만 줄어듦");
        });
        helper.runAfterDelay(130, () -> {
            check(jack.skin() == Skin.WEEP && jack.isGrown() && jack.phase() == Phase.SPLIT, "파랑이 커져서 이어 싸움 " + jack.skin());
            near(around(helper, JackClone.class).size(), 0, "하나만 남음");
            finish(helper);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_jack_skills", timeoutTicks = 1600)
    public static void easyJackUsesEverySkill(GameTestHelper helper) {
        tent(helper);
        Jack jack = jack(helper, ModMobs.JACK.get());
        LivingEntity golem = golem(helper, 6);
        Tester player = join(helper, jack, false);
        player.moveTo(golem.getX() + 2, golem.getY(), golem.getZ(), 180, 0);
        Deque<String> skills = new ArrayDeque<>(List.of("JUGGLE", "CARDS", "BOX", "VANISH", "HAT", "ROULETTE", "RAIN"));
        Set<Action> seen = show(helper, jack, golem, skills);
        Set<JackProp.Type> thrown = EnumSet.noneOf(JackProp.Type.class);
        boolean[] boxes = {false}, hat = {false};
        helper.onEachTick(() -> {
            if (player.isAlive()) player.setHealth(player.getMaxHealth());
            around(helper, JackProp.class).forEach(prop -> thrown.add(prop.type()));
            boxes[0] |= around(helper, TrickBox.class).size() == 3;
            hat[0] |= Tricks.hat(golem) != null;
        });
        helper.succeedWhen(() -> {
            check(skills.isEmpty() && jack.action() == Action.NONE, "남은 스킬 " + skills + ", " + jack.action());
            for (Action action : List.of(Action.JUGGLE, Action.THROW, Action.CARDS, Action.BOX, Action.HIDDEN, Action.APPEAR, Action.HAT, Action.ROULETTE, Action.WIND, Action.SPIN, Action.TIRED)) {
                check(seen.contains(action), action + "을 하지 않음");
            }
            check(thrown.containsAll(List.of(JackProp.Type.POTION, JackProp.Type.CARD, JackProp.Type.HAT, JackProp.Type.ROULETTE)), "던진 것 " + thrown);
            check(boxes[0], "깜짝 상자 셋");
            check(hat[0], "모자를 씌움");
            leave(player);
            finish(helper);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_jack_hat", timeoutTicks = 200)
    public static void sameColorHurtsMore(GameTestHelper helper) {
        tent(helper);
        Jack jack = jack(helper, ModMobs.JACK.get());
        LivingEntity golem = golem(helper, 1.8);
        helper.onEachTick(() -> jack.setTarget(golem));
        helper.runAfterDelay(5, () -> {
            Tricks.wear(golem, Tint.RED);
            check(Tricks.hat(golem) == Tint.RED, "빨강 모자");
            jack.start(Action.SLAP);
        });
        helper.runAfterDelay(20, () -> {
            near(golem.getMaxHealth() - golem.getHealth(), 9, "같은 색이면 1.5배");
            golem.setHealth(golem.getMaxHealth());
            Tricks.wear(golem, Tint.BLUE);
            check(Tricks.hat(golem) == Tint.BLUE, "파랑으로 바꿔 씀");
            jack.start(Action.SLAP);
        });
        helper.runAfterDelay(35, () -> {
            near(golem.getMaxHealth() - golem.getHealth(), 3, "다른 색이면 절반");
            finish(helper);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_jack_hard", timeoutTicks = 2600)
    public static void hardJackUsesEverySkill(GameTestHelper helper) {
        tent(helper);
        HardJack jack = jack(helper, ModMobs.HARD_JACK.get());
        LivingEntity golem = golem(helper, 6);
        Tester player = join(helper, jack, false);
        player.moveTo(golem.getX() + 2, golem.getY(), golem.getZ(), 180, 0);
        Deque<String> skills = new ArrayDeque<>(List.of("HOOP", "BALL", "MIRRORS", "PUPPET", "CLONES", "RAIN", "CROWD", "JUGGLE", "CARDS", "VANISH"));
        Set<Action> seen = show(helper, jack, golem, skills);
        Set<JackProp.Type> thrown = EnumSet.noneOf(JackProp.Type.class);
        List<Integer> clones = new ArrayList<>(List.of(0));
        float[] before = {0};
        helper.onEachTick(() -> {
            if (player.isAlive()) player.setHealth(player.getMaxHealth());
            int age = jack.tickCount - jack.actionStart();
            around(helper, JackProp.class).forEach(prop -> thrown.add(prop.type()));
            // 거울은 하나씩 때리다 보면 진짜가 나온다.
            if (jack.action() == Action.MIRRORS && age > 70 && age % 10 == 0) {
                around(helper, JackProp.class).stream().filter(prop -> prop.type() == JackProp.Type.MIRROR).findFirst()
                        .ifPresent(mirror -> mirror.hurt(player.damageSources().playerAttack(player), 1));
            }
            if (jack.action() != Action.CLONES) return;
            List<JackClone> now = around(helper, JackClone.class);
            clones.set(0, Math.max(clones.get(0), now.size()));
            if (age == 1) before[0] = jack.getHealth();
            if (age > 150 && age % 5 == 0 && !now.isEmpty()) {
                now.get(0).start(Action.NONE);
                now.get(0).hurt(player.damageSources().playerAttack(player), 500);
            }
        });
        helper.succeedWhen(() -> {
            check(skills.isEmpty() && jack.action() == Action.NONE, "남은 스킬 " + skills + ", " + jack.action());
            for (Action action : List.of(Action.HOOP, Action.BALL_READY, Action.BALL, Action.MIRRORS, Action.PULL, Action.CLONES, Action.SPIN, Action.TIRED, Action.CROWD, Action.CARDS, Action.APPEAR)) {
                check(seen.contains(action), action + "을 하지 않음");
            }
            check(thrown.containsAll(List.of(JackProp.Type.HOOP, JackProp.Type.MIRROR, JackProp.Type.PUPPET, JackProp.Type.PUDDLE, JackProp.Type.CARD)), "던진 것 " + thrown);
            near(clones.get(0), 3, "분신 셋");
            near(around(helper, JackClone.class).size(), 0, "분신이 모두 사라짐");
            check(jack.getHealth() < before[0], "분신이 쓰러지면 본체도 다침 " + jack.getHealth());
            check(jack.cheer() >= 0 && jack.cheer() <= 100, "환호 " + jack.cheer());
            leave(player);
            finish(helper);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_jack_giant", timeoutTicks = 900)
    public static void hardJackReturnsAsGiantAndDiesOnce(GameTestHelper helper) {
        CircusTent tent = tent(helper);
        HardJack jack = jack(helper, ModMobs.HARD_JACK.get());
        LivingEntity golem = golem(helper, 8);
        Set<Action> seen = EnumSet.noneOf(Action.class);
        helper.onEachTick(() -> {
            jack.setTarget(golem);
            seen.add(jack.action());
        });
        helper.runAfterDelay(65, () -> {
            jack.start(Action.NONE);
            jack.hurt(jack.damageSources().generic(), 5000);
            check(!jack.isDeadOrDying(), "쓰러진 척만 함");
        });
        helper.runAfterDelay(300, () -> {
            check(jack.isGiant() && seen.containsAll(List.of(Action.FAKE_DEATH, Action.BOX_DROP, Action.BOX_SHAKE, Action.POP)), "거대 잭 " + seen);
            near(jack.getMaxHealth(), 168, "거대 잭의 체력");
            golem.setHealth(golem.getMaxHealth());
            jack.start(Action.LUNGE);
        });
        helper.runAfterDelay(328, () -> {
            check(golem.getHealth() < golem.getMaxHealth(), "머리에 물림");
            List<JackProp> neck = around(helper, JackProp.class).stream().filter(prop -> prop.type() == JackProp.Type.NECK).toList();
            check(neck.size() >= 4, "목을 때릴 수 있음 " + neck.size());
            float before = jack.getHealth();
            neck.get(0).hurt(Harm.mob(golem, golem), 10);
            check(before - jack.getHealth() > 7, "목은 크게 다침 " + (before - jack.getHealth()));
            golem.setHealth(golem.getMaxHealth());
            golem.moveTo(jack.getX(), jack.getY(), jack.getZ() + 2.8);
            jack.start(Action.SLAM);
        });
        helper.runAfterDelay(356, () -> {
            check(golem.getHealth() < golem.getMaxHealth(), "내려치기에 맞음");
            jack.start(Action.NONE);
            jack.invulnerableTime = 0;
            jack.hurt(jack.damageSources().generic(), 5000);
            check(jack.isDeadOrDying(), "거대 잭은 진짜로 쓰러짐");
        });
        helper.runAfterDelay(390, () -> {
            int boxes = around(helper, ItemEntity.class).stream().filter(item -> item.getItem().is(ModMobs.TRICK_BOX_ITEM.get())).mapToInt(item -> item.getItem().getCount()).sum();
            check(boxes >= 5 && boxes <= 7, "보상은 한 번만 " + boxes);
            check(tent.stands(), "천막은 아침까지 남음");
            finish(helper);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_jack_tent", timeoutTicks = 100)
    public static void tentRestoresGround(GameTestHelper helper) {
        clean(helper);
        ServerLevel level = helper.getLevel();
        CircusTent tent = CircusTent.of(level);
        tent.remove(level);
        BlockPos middle = center(helper);
        BlockPos rock = middle.offset(4, 1, 4), flower = middle.offset(-3, 0, 2);
        level.setBlockAndUpdate(rock, Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(middle.offset(2, 3, 2), Blocks.CAVE_AIR.defaultBlockState());
        level.setBlockAndUpdate(flower.below(), Blocks.GRASS_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(flower, Blocks.POPPY.defaultBlockState());
        List<BlockState> before = blocks(level, middle);
        tent.build(level, middle);
        check(tent.stands() && !blocks(level, middle).equals(before), "천막이 섬");
        check(CircusTent.covers(level, middle) && !CircusTent.covers(level, middle.offset(16, 0, 0)), "천막 안의 블록을 지킴");
        check(level.getBlockState(middle).isAir() && level.getBlockState(middle.below()).is(Blocks.SMOOTH_SANDSTONE), "모래 무대");
        tent.remove(level);
        check(blocks(level, middle).equals(before), "땅이 원래대로 돌아옴");
        check(!CircusTent.covers(level, middle), "더는 지키지 않음");
        for (BlockPos pos : List.of(flower, flower.below(), rock)) level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        helper.succeed();
    }

    private static List<BlockState> blocks(ServerLevel level, BlockPos middle) {
        List<BlockState> blocks = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-17, -6, -17), middle.offset(17, 22, 17))) blocks.add(level.getBlockState(pos));
        return blocks;
    }

    @GameTest(template = FLOOR, batch = "levelzombies_trick_box", timeoutTicks = 200)
    public static void placedBoxScaresZombies(GameTestHelper helper) {
        clean(helper);
        ServerLevel level = helper.getLevel();
        TrickBox box = TrickBox.placed(level, Vec3.atBottomCenterOf(helper.absolutePos(MIDDLE)), 0, 2);
        level.addFreshEntity(box);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, MIDDLE.offset(2, 0, 0));
        double start = zombie.distanceTo(box);
        helper.runAfterDelay(26, () -> {
            check(Tricks.has(zombie, Trick.Kind.SCARED), "좀비가 겁먹음");
            near(box.usesLeft(), 1, "한 번 씀");
        });
        helper.runAfterDelay(60, () -> {
            check(zombie.distanceTo(box) > start + 1, "멀리 달아남 " + zombie.distanceTo(box));
            LivingEntity villager = HighTests.dummy(helper, EntityType.VILLAGER, MIDDLE.offset(0, 0, 2));
            box.hurt(Harm.mob(villager, villager), 1);
            check(box.isRemoved(), "때리면 거두어들임");
            check(level.getEntitiesOfClass(ItemEntity.class, box.getBoundingBox().inflate(2)).stream().anyMatch(item -> item.getItem().is(ModMobs.TRICK_BOX_ITEM.get())), "아이템으로 돌아옴");
            clean(helper);
            helper.succeed();
        });
    }
}
