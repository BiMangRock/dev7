package levelzombies.gametest;

import levelzombies.LevelZombies;
import levelzombies.data.Kind;
import levelzombies.data.ZombieData;
import levelzombies.lord.DeadLord;
import levelzombies.lord.Form;
import levelzombies.lord.LordProp;
import levelzombies.lord.Lords;
import levelzombies.lord.Mutant;
import levelzombies.lord.Rise;
import levelzombies.lord.Skill;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static levelzombies.gametest.HighTests.dummy;
import static levelzombies.gametest.ZombieTests.FLOOR;
import static levelzombies.gametest.ZombieTests.MIDDLE;
import static levelzombies.gametest.ZombieTests.area;
import static levelzombies.gametest.ZombieTests.check;
import static levelzombies.gametest.ZombieTests.near;

/** 망자의 군주. 스킬이 멀리까지 닿으므로 하나씩 따로 돌린다. */
@GameTestHolder(LevelZombies.ID)
@PrefixGameTestTemplate(false)
public class LordTests {
    private static final int TRIES = 5;
    private static final BlockPos FAR = new BlockPos(3, 2, 6);
    private static final List<Kind> KINDS = List.of(Kind.KILLER, Kind.HEALER, Kind.TRIDENT);
    /** 직접 때리지 않는 스킬 */
    private static final Set<Skill> HELPS = EnumSet.of(Skill.MEND, Skill.ROAR, Skill.COCOON, Skill.GATHER, Skill.BANNER, Skill.REVIVAL);

    private static DeadLord lord(GameTestHelper helper, int count, List<Kind> kinds, Mutant mutant) {
        EvolvedTests.clean(helper);
        helper.getLevel().getEntitiesOfClass(LordProp.class, area(helper).inflate(80)).forEach(LordProp::discard);
        DeadLord lord = Lords.summon(helper.getLevel(), Vec3.atBottomCenterOf(helper.absolutePos(MIDDLE)), 0, count, kinds, mutant);
        // 시험이 정한 상대만 노리고, 스스로 움직이지 않는다.
        lord.targetSelector.removeAllGoals();
        lord.goalSelector.removeAllGoals();
        return lord;
    }

    private static void wound(DeadLord lord, double damage) {
        lord.invulnerableTime = 0;
        // 방어력에 깎이지 않는 피해
        lord.hurt(DamageSource.indirectMagic(lord, null), (float) damage);
    }

    private static List<Zombie> loose(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(Zombie.class, area(helper).inflate(16), zombie -> zombie.isAlive() && ZombieData.get(zombie).kind() != Kind.NECROMANCER);
    }

    @GameTest(template = FLOOR, batch = "levelzombies_lord_forms")
    public static void countDecidesForm(GameTestHelper helper) {
        int[] counts = {3, 5, 6, 9, 11, 12};
        Form[] forms = {Form.THREE, Form.THREE, Form.SPIDER, Form.GIANT, Form.GIANT, Form.KING};
        for (int i = 0; i < counts.length; i++) {
            DeadLord lord = lord(helper, counts[i], KINDS, Mutant.NONE);
            check(lord.form() == forms[i], counts[i] + "마리의 모습: " + lord.form());
            near(lord.mix().total(), counts[i], "뭉친 수");
            check(lord.mix().most().get(0).kind() == Kind.KILLER, "가장 많은 종류: " + lord.mix().most());
            check((lord.getFirstPassenger() != null) == (forms[i] == Form.KING), "왕좌");
        }
        EvolvedTests.clean(helper);
        helper.succeed();
    }

    @GameTest(template = FLOOR, batch = "levelzombies_lord_shed")
    public static void woundsBreakItApart(GameTestHelper helper) {
        DeadLord lord = lord(helper, 12, List.of(Kind.KILLER, Kind.TRIDENT), Mutant.NONE);
        Zombie king = (Zombie) lord.getFirstPassenger();
        float share = lord.getMaxHealth() / 12;
        check(king != null && !king.hurt(DamageSource.GENERIC, 5) && lord.getHealth() < lord.getMaxHealth(), "왕좌가 대신 맞음");
        wound(lord, share * 2);
        near(lord.mix().total(), 10, "둘이 떨어짐");
        check(lord.form() == Form.KING, "셋이 떨어지기 전에는 그대로");
        near(loose(helper).size(), 2, "떨어져 나온 좀비");
        wound(lord, share);
        check(lord.form() == Form.GIANT && king.getVehicle() == null, "거인으로 줄고 왕이 내려옴");
        wound(lord, share * 5);
        check(lord.form() == Form.THREE || lord.form() == Form.SPIDER, "더 줄어듦 " + lord.form());
        wound(lord, share * 12);
        check(!lord.isAlive(), "흩어짐");
        near(loose(helper).size(), 12, "모두 돌아옴");
        helper.succeed();
    }

    @GameTest(template = FLOOR, batch = "levelzombies_lord_rejoin")
    public static void healerTakesThemBack(GameTestHelper helper) {
        DeadLord lord = lord(helper, 6, List.of(Kind.HEALER), Mutant.NONE);
        wound(lord, lord.getMaxHealth() / 6 * 1.5);
        near(lord.mix().total(), 5, "하나가 떨어짐");
        helper.succeedWhen(() -> check(lord.mix().total() == 6 && loose(helper).isEmpty(), "다시 붙음"));
    }

    @GameTest(template = FLOOR, batch = "levelzombies_lord_save")
    public static void savesEverything(GameTestHelper helper) {
        DeadLord lord = lord(helper, 9, KINDS, Mutant.JUMBLED);
        wound(lord, lord.getMaxHealth() / 9);
        CompoundTag tag = new CompoundTag();
        check(lord.save(tag), "저장");
        DeadLord copy = (DeadLord) EntityType.create(tag, helper.getLevel()).orElseThrow();
        check(copy.form() == lord.form() && copy.mix().equals(lord.mix()) && copy.mutant() == Mutant.JUMBLED, "모습과 섞인 좀비");
        near(copy.getHealth(), lord.getHealth(), "체력");
        near(copy.getMaxHealth(), lord.getMaxHealth(), "최대 체력");
        EvolvedTests.clean(helper);
        helper.succeed();
    }

    @GameTest(template = FLOOR, batch = "levelzombies_lord_mutants")
    public static void mutantsDiffer(GameTestHelper helper) {
        lord(helper, 12, KINDS, Mutant.MIRROR);
        List<DeadLord> twins = helper.getLevel().getEntitiesOfClass(DeadLord.class, area(helper).inflate(16));
        near(twins.size(), 2, "둘로 갈라짐");
        for (DeadLord twin : twins) check(twin.form() == Form.KING && twin.mix().total() == 12, "둘 다 같은 모습");

        DeadLord rage = lord(helper, 6, KINDS, Mutant.RAMPAGE);
        float size = rage.size();
        wound(rage, rage.getMaxHealth() * 0.45);
        check(rage.rage() == 2 && rage.size() > size && rage.mix().total() == 6, "맞을수록 커지고 흩어지지 않음");
        LivingEntity near = dummy(helper, EntityType.VILLAGER, FAR);
        wound(rage, rage.getMaxHealth());
        check(!rage.isAlive() && near.getHealth() < near.getMaxHealth(), "터짐");

        DeadLord flipped = lord(helper, 6, KINDS, Mutant.FLIPPED);
        flipped.setTarget(dummy(helper, EntityType.VILLAGER, FAR));
        helper.succeedWhen(() -> check(flipped.isHanging(), "거꾸로 매달림"));
    }

    @GameTest(template = FLOOR, batch = "levelzombies_lord_chase", timeoutTicks = 400)
    public static void fightsByItself(GameTestHelper helper) {
        EvolvedTests.clean(helper);
        DeadLord lord = Lords.summon(helper.getLevel(), Vec3.atBottomCenterOf(helper.absolutePos(MIDDLE)), 0, 9, KINDS, Mutant.NONE);
        LivingEntity villager = sturdy(helper, FAR);
        Set<Skill> used = EnumSet.noneOf(Skill.class);
        helper.onEachTick(() -> {
            if (lord.skill() != null) used.add(lord.skill());
        });
        helper.succeedWhen(() -> check(used.size() >= 3 && villager.getHealth() < villager.getMaxHealth(), "쓴 스킬 " + used));
    }

    @GameTest(template = FLOOR, batch = "levelzombies_lord_climb", timeoutTicks = 400)
    public static void spiderClimbsWalls(GameTestHelper helper) {
        EvolvedTests.clean(helper);
        for (int x = 1; x <= 5; x++) for (int y = 2; y <= 5; y++) helper.setBlock(x, y, 5, Blocks.STONE);
        DeadLord lord = Lords.summon(helper.getLevel(), Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(3, 2, 2))), 0, 6, List.of(Kind.NORMAL), Mutant.NONE);
        sturdy(helper, new BlockPos(3, 6, 5));
        // 뛰어올라 덮치지 못하게 한다.
        helper.onEachTick(() -> lord.breathe(20));
        double floor = lord.getY();
        helper.succeedWhen(() -> check(lord.getY() > floor + 2.5, "벽을 오름 " + (lord.getY() - floor)));
    }

    @GameTest(template = FLOOR, batch = "levelzombies_lord_three", timeoutTicks = 1200)
    public static void threeSkills(GameTestHelper helper) {
        everySkill(helper, Form.THREE);
    }

    @GameTest(template = FLOOR, batch = "levelzombies_lord_spider", timeoutTicks = 2400)
    public static void spiderSkills(GameTestHelper helper) {
        everySkill(helper, Form.SPIDER);
    }

    @GameTest(template = FLOOR, batch = "levelzombies_lord_giant", timeoutTicks = 2400)
    public static void giantSkills(GameTestHelper helper) {
        everySkill(helper, Form.GIANT);
    }

    @GameTest(template = FLOOR, batch = "levelzombies_lord_king", timeoutTicks = 800)
    public static void kingSkills(GameTestHelper helper) {
        everySkill(helper, Form.KING);
    }

    /** 세 장면 모두 3초 동안 모였다가 합쳐지고, 일어서는 동안에는 싸우지 않는다. */
    @GameTest(template = FLOOR, batch = "levelzombies_lord_gather", timeoutTicks = 500)
    public static void everySceneEndsInLord(GameTestHelper helper) {
        for (int i = 0; i < Rise.values().length; i++) {
            Rise rise = Rise.values()[i];
            helper.runAfterDelay(1 + i * 150L, () -> {
                EvolvedTests.clean(helper);
                call(helper, 6, rise);
                check(loose(helper).size() == 6, rise + " 모이는 수: " + loose(helper).size());
            });
            helper.runAfterDelay(50 + i * 150L, () -> check(lords(helper).isEmpty(), rise + " 너무 일찍 합쳐짐"));
            helper.runAfterDelay(70 + i * 150L, () -> {
                check(loose(helper).isEmpty(), rise + " 합쳐지지 않은 좀비: " + loose(helper).size());
                check(lords(helper).size() == 1, rise + " 망자의 군주: " + lords(helper).size());
                DeadLord lord = lords(helper).get(0);
                near(lord.mix().total(), 6, rise + " 뭉친 수");
                sturdy(helper, FAR);
            });
            helper.runAfterDelay(88 + i * 150L, () -> check(lords(helper).get(0).skill() == null, rise + " 일어서면서 스킬을 씀"));
        }
        helper.runAfterDelay(100 + 2 * 150L, () -> {
            EvolvedTests.clean(helper);
            helper.succeed();
        });
    }

    /** 말을 탄 좀비도 빠짐없이 합쳐진다. 상대가 있어도 하던 돌진을 멈추고 끌려온다. */
    @GameTest(template = FLOOR, batch = "levelzombies_lord_gather_riders", timeoutTicks = 700)
    public static void ridersJoinToo(GameTestHelper helper) {
        List<String> left = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            Rise rise = Rise.values()[i % 3];
            helper.runAfterDelay(1 + i * 100L, () -> {
                EvolvedTests.clean(helper);
                Lords.call(helper.getLevel(), Vec3.atBottomCenterOf(helper.absolutePos(MIDDLE)), 0, 9, List.of(Kind.HORSEMAN, Kind.COMMANDER, Kind.TRIDENT), Mutant.NONE, rise);
                LivingEntity villager = sturdy(helper, FAR);
                loose(helper).forEach(zombie -> zombie.setTarget(villager));
            });
            helper.runAfterDelay(66 + i * 100L, () -> {
                for (Zombie zombie : loose(helper)) left.add(rise + " " + ZombieData.get(zombie).kind());
            });
        }
        helper.runAfterDelay(600, () -> {
            check(left.isEmpty(), "남은 좀비: " + left);
            EvolvedTests.clean(helper);
            helper.succeed();
        });
    }

    /** 모이다가 둘만 남으면 합쳐지지 않고, 남은 좀비는 그대로 살아 있다. */
    @GameTest(template = FLOOR, batch = "levelzombies_lord_gather_fail", timeoutTicks = 200)
    public static void tooFewLeftStayZombies(GameTestHelper helper) {
        EvolvedTests.clean(helper);
        call(helper, 3, Rise.GRAVE);
        helper.runAfterDelay(30, () -> loose(helper).get(0).discard());
        helper.runAfterDelay(80, () -> {
            check(lords(helper).isEmpty(), "둘이서 합쳐짐");
            check(loose(helper).size() == 2, "남은 좀비: " + loose(helper).size());
            EvolvedTests.clean(helper);
            helper.succeed();
        });
    }

    /** 왕은 다 일어선 뒤에 왕좌에 앉는다. */
    @GameTest(template = FLOOR, batch = "levelzombies_lord_gather_king", timeoutTicks = 200)
    public static void kingSitsAfterRising(GameTestHelper helper) {
        EvolvedTests.clean(helper);
        call(helper, 12, Rise.HEAP);
        helper.runAfterDelay(75, () -> check(lords(helper).get(0).getFirstPassenger() == null, "일어서기 전에 앉음"));
        helper.runAfterDelay(100, () -> {
            check(lords(helper).get(0).getFirstPassenger() instanceof Zombie, "왕좌가 비어 있음");
            EvolvedTests.clean(helper);
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_lord_pick")
    public static void sceneIsRandom(GameTestHelper helper) {
        Set<Rise> seen = EnumSet.noneOf(Rise.class);
        for (int i = 0; i < 200; i++) seen.add(Rise.pick(helper.getLevel().random));
        check(seen.size() == Rise.values().length, "나온 장면: " + seen);
        helper.succeed();
    }

    private static void call(GameTestHelper helper, int count, Rise rise) {
        Lords.call(helper.getLevel(), Vec3.atBottomCenterOf(helper.absolutePos(MIDDLE)), 0, count, KINDS, Mutant.NONE, rise);
    }

    private static List<DeadLord> lords(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(DeadLord.class, area(helper).inflate(24), DeadLord::isAlive);
    }

    private static LivingEntity sturdy(GameTestHelper helper, BlockPos pos) {
        LivingEntity villager = dummy(helper, EntityType.VILLAGER, pos);
        villager.setSilent(true);
        return villager;
    }

    /** 이 모습의 스킬을 하나씩 쓰고, 가만히 있는 상대가 맞는지 본다. */
    private static void everySkill(GameTestHelper helper, Form form) {
        List<Skill> skills = List.of(Skill.values());
        List<String> misses = new ArrayList<>();
        DeadLord lord = lord(helper, form.most(), KINDS, Mutant.NONE);
        LivingEntity villager = sturdy(helper, FAR);
        Vec3 home = lord.position(), spot = villager.position();
        int[] state = {-1, 0, 0};
        helper.onEachTick(() -> {
            if (state[0] >= skills.size()) return;
            if (lord.skill() != null) return;
            if (state[0] >= 0 && state[1]++ < 25) return;
            if (state[0] >= 0) {
                Skill last = skills.get(state[0]);
                boolean missed = !HELPS.contains(last) && villager.getHealth() >= 1000;
                // 아무 데나 떨어지는 스킬은 빗나갈 때가 있어서 몇 번 더 써 본다.
                if (missed && ++state[2] < TRIES) state[0]--;
                else {
                    if (missed) misses.add(last.id());
                    state[2] = 0;
                }
            }
            check(lord.isAlive() && lord.form() == form, "모습이 그대로임");
            villager.setHealth(1000);
            villager.moveTo(spot);
            villager.setDeltaMovement(Vec3.ZERO);
            lord.moveTo(home);
            lord.setDeltaMovement(Vec3.ZERO);
            lord.setTarget(villager);
            state[1] = 0;
            do state[0]++; while (state[0] < skills.size() && !lord.cast(skills.get(state[0]), villager));
            if (state[0] < skills.size()) return;
            check(misses.isEmpty(), "맞지 않은 스킬: " + misses);
            EvolvedTests.clean(helper);
            helper.succeed();
        });
    }
}
