package levelzombies.gametest;

import levelzombies.LevelZombies;
import levelzombies.gametest.MedusaTests.Tester;
import levelzombies.mob.HardMedusa;
import levelzombies.mob.HeadSnake;
import levelzombies.mob.Medusa;
import levelzombies.mob.MedusaForm;
import levelzombies.mob.ModMobs;
import levelzombies.mob.Petrify;
import levelzombies.mob.ShadeMedusa;
import levelzombies.mob.SnakeEgg;
import levelzombies.mob.StonePillar;
import levelzombies.mob.StoneSoldier;
import levelzombies.mob.StoneSpear;
import levelzombies.mob.VenomEffect;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static levelzombies.gametest.HighTests.dummy;
import static levelzombies.gametest.MedusaTests.HERE;
import static levelzombies.gametest.MedusaTests.THERE;
import static levelzombies.gametest.MedusaTests.clean;
import static levelzombies.gametest.MedusaTests.join;
import static levelzombies.gametest.MedusaTests.leave;
import static levelzombies.gametest.ZombieTests.FLOOR;
import static levelzombies.gametest.ZombieTests.area;
import static levelzombies.gametest.ZombieTests.check;
import static levelzombies.gametest.ZombieTests.near;

/** 하드 메두사의 세 모습과 기술, 돌 병사의 창 던지기 */
@GameTestHolder(LevelZombies.ID)
@PrefixGameTestTemplate(false)
public class MedusaFormTests {
    private static final int WIDE = 13;

    private static HardMedusa medusa(GameTestHelper helper, MedusaForm form) {
        clean(helper);
        List.of(StonePillar.class, SnakeEgg.class, StoneSpear.class, ItemEntity.class, ExperienceOrb.class).forEach(type -> all(helper, type).forEach(Entity::discard));
        HardMedusa medusa = helper.spawn(ModMobs.HARD_MEDUSA.get(), HERE);
        medusa.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        medusa.setYRot(0);
        medusa.yBodyRot = medusa.yHeadRot = 0;
        medusa.targetSelector.removeAllGoals();
        medusa.skipTo(form);
        return medusa;
    }

    private static <T extends Entity> List<T> all(GameTestHelper helper, Class<T> type) {
        return helper.getLevel().getEntitiesOfClass(type, area(helper).inflate(24), Entity::isAlive);
    }

    private static LivingEntity golem(GameTestHelper helper) {
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, THERE);
        // 등을 돌려서 시선에 굳지 않는다.
        golem.setYRot(0);
        golem.yBodyRot = golem.yHeadRot = 0;
        return golem;
    }

    /** 시험장 둘레까지 바닥을 넓힌다. 돌려준 것을 부르면 되돌린다. */
    private static Runnable widen(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = helper.absolutePos(new BlockPos(3, 1, 3));
        Map<BlockPos, BlockState> before = new HashMap<>();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-WIDE, 0, -WIDE), center.offset(WIDE, 6, WIDE))) {
            BlockPos kept = pos.immutable();
            before.put(kept, level.getBlockState(kept));
            level.setBlock(kept, (kept.getY() == center.getY() ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 18);
        }
        return () -> before.forEach((pos, state) -> level.setBlock(pos, state, 18));
    }

    private static void hit(Entity entity, LivingEntity by) {
        entity.invulnerableTime = 0;
        entity.hurt(DamageSource.mobAttack(by), 5);
    }

    private static void smash(HardMedusa medusa) {
        medusa.invulnerableTime = 0;
        medusa.hurt(DamageSource.GENERIC, 100000);
    }

    private static float left(HardMedusa medusa) {
        return medusa.getHealth() / medusa.getMaxHealth() * 100;
    }

    // ---- 허물 벗기 ----

    @GameTest(template = FLOOR, batch = "levelzombies_form_order", timeoutTicks = 600)
    public static void strongestHitStillMeetsEveryForm(GameTestHelper helper) {
        HardMedusa medusa = medusa(helper, MedusaForm.OBSIDIAN);
        smash(medusa);
        near(left(medusa), 70, "흑요석은 70%에서 멈춤");
        smash(medusa);
        near(left(medusa), 70, "허물을 벗기 전에는 안 다침");
        helper.runAfterDelay(10, () -> check(medusa.action() == Medusa.Action.SLOUGH, "허물을 벗음 " + medusa.action()));
        helper.runAfterDelay(60, () -> {
            check(medusa.form() == MedusaForm.EMERALD, "에메랄드가 됨");
            near(medusa.hairCount(), 24, "머리 뱀 스물넷");
            smash(medusa);
            near(left(medusa), 70, "빠져나오는 동안에도 안 다침");
        });
        helper.runAfterDelay(75, () -> check(medusa.said() == null || medusa.said() == HardMedusa.Line.EMERALD, "말"));
        helper.runAfterDelay(120, () -> {
            check(medusa.action() == Medusa.Action.NONE, "다 벗음 " + medusa.action());
            float before = medusa.getHealth();
            medusa.hurt(DamageSource.GENERIC.bypassArmor(), 10);
            near(before - medusa.getHealth(), 15, "갓 벗은 피부는 1.5배로 아픔");
            smash(medusa);
            near(left(medusa), 40, "에메랄드는 40%에서 멈춤");
        });
        helper.runAfterDelay(245, () -> {
            check(medusa.form() == MedusaForm.MARBLE, "대리석이 됨");
            smash(medusa);
            near(left(medusa), 20, "대리석은 20%에서 멈춤");
        });
        helper.runAfterDelay(255, () -> {
            check(medusa.action() == Medusa.Action.DENIED, "기둥이 없어 못 되살아남 " + medusa.action());
            smash(medusa);
            near(left(medusa), 20, "비틀거리는 동안은 20%에서 버팀");
        });
        helper.runAfterDelay(350, () -> {
            smash(medusa);
            check(!medusa.isAlive(), "마지막에는 죽음");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_form_save", timeoutTicks = 300)
    public static void savedInTheMiddleOfShedding(GameTestHelper helper) {
        HardMedusa medusa = medusa(helper, MedusaForm.OBSIDIAN);
        smash(medusa);
        HardMedusa[] loaded = new HardMedusa[1];
        helper.runAfterDelay(20, () -> {
            CompoundTag tag = new CompoundTag();
            medusa.saveWithoutId(tag);
            medusa.discard();
            loaded[0] = ModMobs.HARD_MEDUSA.get().create(helper.getLevel());
            loaded[0].load(tag);
            loaded[0].setUUID(java.util.UUID.randomUUID());
            helper.getLevel().addFreshEntity(loaded[0]);
            near(left(loaded[0]), 70, "체력 그대로");
        });
        helper.runAfterDelay(200, () -> {
            check(loaded[0].form() == MedusaForm.EMERALD, "다시 벗어서 다음 모습 " + loaded[0].form());
            CompoundTag tag = new CompoundTag();
            loaded[0].saveWithoutId(tag);
            HardMedusa again = ModMobs.HARD_MEDUSA.get().create(helper.getLevel());
            again.load(tag);
            check(again.form() == MedusaForm.EMERALD, "모습이 저장됨");
            near(again.hairCount(), 24, "머리카락도 저장됨");
            loaded[0].discard();
            helper.succeed();
        });
    }

    // ---- 흑요석 ----

    @GameTest(template = FLOOR, batch = "levelzombies_form_shades", timeoutTicks = 300)
    public static void breakingBothShadesDazesHer(GameTestHelper helper) {
        Runnable restore = widen(helper);
        HardMedusa medusa = medusa(helper, MedusaForm.OBSIDIAN);
        LivingEntity golem = golem(helper);
        medusa.start(Medusa.Action.SPLIT);
        helper.runAfterDelay(30, () -> near(all(helper, ShadeMedusa.class).size(), 2, "가짜 둘"));
        for (int i = 0; i < 3; i++) {
            helper.runAfterDelay(50 + i * 10, () -> all(helper, ShadeMedusa.class).forEach(shade -> hit(shade, golem)));
            if (i == 1) helper.runAfterDelay(65, () -> near(all(helper, ShadeMedusa.class).size(), 2, "두 번으로는 안 깨짐"));
        }
        helper.runAfterDelay(73, () -> {
            check(all(helper, ShadeMedusa.class).isEmpty(), "세 번이면 깨짐");
            check(medusa.action() == Medusa.Action.DAZE, "진짜가 멈춤 " + medusa.action());
            check(all(helper, ItemEntity.class).isEmpty() && all(helper, ExperienceOrb.class).isEmpty(), "가짜는 보상이 없음");
            restore.run();
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_form_beam", timeoutTicks = 300)
    public static void beamSweepsTwice(GameTestHelper helper) {
        Runnable restore = widen(helper);
        HardMedusa medusa = medusa(helper, MedusaForm.OBSIDIAN);
        LivingEntity golem = golem(helper);
        medusa.setTarget(golem);
        float full = golem.getHealth();
        medusa.start(Medusa.Action.BEAM);
        helper.runAfterDelay(19, () -> near(golem.getHealth(), full, "쏘기 전 1초는 안전함"));
        helper.runAfterDelay(68, () -> {
            near(full - golem.getHealth(), 16, "가며 한 번, 오며 한 번");
            restore.run();
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_form_step", timeoutTicks = 300)
    public static void walksThroughShadow(GameTestHelper helper) {
        Runnable restore = widen(helper);
        HardMedusa medusa = medusa(helper, MedusaForm.OBSIDIAN);
        LivingEntity golem = golem(helper);
        medusa.setTarget(golem);
        medusa.readySkill(2);
        helper.runAfterDelay(3, () -> check(medusa.action() == Medusa.Action.STEP, "그림자 걸음 " + medusa.action()));
        helper.runAfterDelay(40, () -> {
            float before = medusa.getHealth();
            hit(medusa, golem);
            near(medusa.getHealth(), before, "그림자 속에서는 안 맞음");
        });
        helper.runAfterDelay(64, () -> {
            check(medusa.distanceTo(golem) < 5, "가까이에서 솟음 " + medusa.distanceTo(golem));
            restore.run();
            helper.succeed();
        });
    }

    // ---- 에메랄드 ----

    @GameTest(template = FLOOR, batch = "levelzombies_form_hair", timeoutTicks = 500)
    public static void allTwentyFourSnakesMustFall(GameTestHelper helper) {
        Runnable restore = widen(helper);
        HardMedusa medusa = medusa(helper, MedusaForm.EMERALD);
        float[] falls = {0.62F, 0.54F, 0.46F};
        for (int i = 0; i < 3; i++) {
            int count = i + 1;
            helper.runAfterDelay(1 + i * 70, () -> medusa.setHealth(medusa.getMaxHealth() * falls[count - 1]));
            helper.runAfterDelay(50 + i * 70, () -> {
                near(medusa.hairCount(), 24 - 8 * count, "머리카락이 줄어듦");
                near(medusa.headSnakes().size(), 8, "여덟 마리씩");
                check(medusa.headSnakes().stream().allMatch(snake -> snake.look() == MedusaForm.EMERALD), "뱀도 에메랄드 빛깔");
                medusa.headSnakes().forEach(snake -> snake.hurt(DamageSource.GENERIC, 1000));
            });
            if (i < 2) helper.runAfterDelay(65 + i * 70, () -> check(medusa.action() != Medusa.Action.BALD, "아직 남았음"));
        }
        helper.runAfterDelay(215, () -> check(medusa.action() == Medusa.Action.BALD, "모두 잡으면 기절 " + medusa.action()));
        helper.runAfterDelay(340, () -> check(medusa.action() == Medusa.Action.BALD, "여덟 초 동안"));
        helper.runAfterDelay(385, () -> {
            near(medusa.hairCount(), 24, "다시 자람");
            restore.run();
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_form_eggs", timeoutTicks = 400)
    public static void brokenEggNeverHatches(GameTestHelper helper) {
        Runnable restore = widen(helper);
        HardMedusa medusa = medusa(helper, MedusaForm.EMERALD);
        LivingEntity golem = golem(helper);
        medusa.setTarget(golem);
        medusa.start(Medusa.Action.EGGS);
        helper.runAfterDelay(46, () -> {
            medusa.setTarget(null);
            near(all(helper, SnakeEgg.class).size(), 6, "알 여섯");
        });
        for (int i = 0; i < 3; i++) helper.runAfterDelay(60 + i * 10, () -> all(helper, SnakeEgg.class).stream().limit(4).forEach(egg -> hit(egg, golem)));
        helper.runAfterDelay(90, () -> near(all(helper, SnakeEgg.class).stream().filter(SnakeEgg::isWhole).count(), 2, "넷은 깨짐"));
        helper.runAfterDelay(170, () -> check(all(helper, HeadSnake.class).isEmpty(), "아직 안 깨어남"));
        helper.runAfterDelay(260, () -> {
            List<HeadSnake> snakes = all(helper, HeadSnake.class);
            near(snakes.size(), 6, "남은 알마다 세 마리");
            check(snakes.stream().allMatch(HeadSnake::isSmall) && medusa.headSnakes().isEmpty(), "새끼는 머리 뱀으로 세지 않음");
            restore.run();
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_form_rain", timeoutTicks = 300)
    public static void poolsSoakAndHatchOneSnakeEach(GameTestHelper helper) {
        Runnable restore = widen(helper);
        HardMedusa medusa = medusa(helper, MedusaForm.EMERALD);
        LivingEntity golem = golem(helper);
        medusa.setTarget(golem);
        medusa.start(Medusa.Action.RAIN);
        helper.runAfterDelay(20, () -> medusa.setTarget(null));
        helper.runAfterDelay(40, () -> near(VenomEffect.stacks(golem), 0, "떨어지기 전에는 안전함"));
        helper.runAfterDelay(66, () -> check(VenomEffect.stacks(golem) >= 1 && VenomEffect.stacks(golem) <= 2, "웅덩이는 두 겹까지 " + VenomEffect.stacks(golem)));
        helper.runAfterDelay(95, () -> {
            near(all(helper, HeadSnake.class).size(), 5, "웅덩이마다 한 마리");
            restore.run();
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_form_giant", timeoutTicks = 300)
    public static void giantSnakeBitesWhereTargetStood(GameTestHelper helper) {
        Runnable restore = widen(helper);
        HardMedusa medusa = medusa(helper, MedusaForm.EMERALD);
        LivingEntity golem = golem(helper);
        medusa.setTarget(golem);
        float full = golem.getHealth();
        medusa.start(Medusa.Action.GIANT);
        helper.runAfterDelay(90, () -> near(golem.getHealth(), full, "내리꽂히기 전"));
        helper.runAfterDelay(98, () -> {
            check(full - golem.getHealth() >= 12, "물림 " + (full - golem.getHealth()));
            check(VenomEffect.stacks(golem) >= 2, "독 두 겹 " + VenomEffect.stacks(golem));
            restore.run();
            helper.succeed();
        });
    }

    // ---- 대리석 ----

    @GameTest(template = FLOOR, batch = "levelzombies_form_garden", timeoutTicks = 600)
    public static void pillarsArmAndReviveHer(GameTestHelper helper) {
        Runnable restore = widen(helper);
        HardMedusa medusa = medusa(helper, MedusaForm.MARBLE);
        LivingEntity golem = golem(helper);
        medusa.setTarget(golem);
        medusa.start(Medusa.Action.GARDEN);
        helper.runAfterDelay(50, () -> {
            near(all(helper, StonePillar.class).size(), 5, "기둥 다섯");
            medusa.start(Medusa.Action.ARISE);
        });
        helper.runAfterDelay(100, () -> {
            medusa.setTarget(null);
            near(all(helper, StoneSoldier.class).size(), 5, "기둥마다 병사 하나");
            near(all(helper, StonePillar.class).size(), 5, "기둥은 남음");
            all(helper, StoneSoldier.class).forEach(Entity::discard);
            golem.discard();
        });
        helper.runAfterDelay(140, () -> smash(medusa));
        helper.runAfterDelay(150, () -> check(medusa.action() == Medusa.Action.REVIVE, "돌가루로 무너짐 " + medusa.action()));
        helper.runAfterDelay(215, () -> {
            near(left(medusa), 35, "기둥이 많아도 15%까지");
            near(all(helper, StonePillar.class).stream().filter(StonePillar::isStanding).count(), 4, "나온 기둥은 사라짐");
        });
        helper.runAfterDelay(250, () -> {
            check(medusa.action() == Medusa.Action.NONE, "일어남 " + medusa.action());
            smash(medusa);
            check(!medusa.isAlive(), "한 번만 되살아남");
        });
        helper.runAfterDelay(330, () -> {
            check(all(helper, StonePillar.class).isEmpty(), "기둥도 함께 무너짐");
            restore.run();
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_form_denied", timeoutTicks = 400)
    public static void brokenPillarsDenyRevival(GameTestHelper helper) {
        Runnable restore = widen(helper);
        HardMedusa medusa = medusa(helper, MedusaForm.MARBLE);
        LivingEntity golem = golem(helper);
        medusa.setTarget(golem);
        medusa.start(Medusa.Action.GARDEN);
        helper.runAfterDelay(45, () -> medusa.setTarget(null));
        for (int i = 0; i < 3; i++) helper.runAfterDelay(50 + i * 10, () -> all(helper, StonePillar.class).forEach(pillar -> hit(pillar, golem)));
        helper.runAfterDelay(75, () -> {
            check(all(helper, StonePillar.class).stream().noneMatch(StonePillar::isStanding), "세 번이면 깨짐");
            smash(medusa);
        });
        helper.runAfterDelay(120, () -> {
            check(medusa.action() == Medusa.Action.DENIED, "되살아나지 못함 " + medusa.action());
            restore.run();
            helper.succeed();
        });
    }

    // ---- 돌 병사 ----

    @GameTest(template = FLOOR, batch = "levelzombies_soldier_throw", timeoutTicks = 200)
    public static void soldierThrowsSpear(GameTestHelper helper) {
        Runnable restore = widen(helper);
        medusa(helper, MedusaForm.OBSIDIAN).discard();
        StoneSoldier soldier = helper.spawn(ModMobs.STONE_SOLDIER.get(), new BlockPos(3, 2, -3));
        soldier.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        soldier.targetSelector.removeAllGoals();
        LivingEntity golem = golem(helper);
        soldier.setTarget(golem);
        soldier.readyThrow();
        float full = golem.getHealth();
        boolean[] thrown = {false};
        for (int i = 1; i < 60; i++) helper.runAfterDelay(i, () -> thrown[0] |= soldier.action() == StoneSoldier.Action.THROW);
        helper.runAfterDelay(60, () -> {
            check(thrown[0], "던짐");
            near(full - golem.getHealth(), 6, "창에 맞음");
            restore.run();
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_form_reflect", timeoutTicks = 200)
    public static void reflectedGazeBreaksShade(GameTestHelper helper) {
        Runnable restore = widen(helper);
        HardMedusa medusa = medusa(helper, MedusaForm.OBSIDIAN);
        medusa.start(Medusa.Action.SPLIT);
        // 돌아다니면 몸이 걷는 쪽을 봐서 시선이 빗나간다.
        helper.runAfterDelay(25, () -> all(helper, ShadeMedusa.class).forEach(shade -> shade.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0)));
        helper.runAfterDelay(45, () -> {
            List<ShadeMedusa> shades = all(helper, ShadeMedusa.class);
            near(shades.size(), 2, "가짜 둘");
            ShadeMedusa shade = shades.get(0);
            Tester player = join(helper, shade, false);
            player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
            player.startUsingItem(InteractionHand.OFF_HAND);
            player.blocking = true;
            shade.setYRot(player.getYRot() + 180);
            shade.yBodyRot = shade.yHeadRot = shade.getYRot();
            medusa.setTarget(player);
            shade.setTarget(player);
            shade.start(Medusa.Action.GAZE);
            helper.runAfterDelay(12, () -> {
                near(all(helper, ShadeMedusa.class).size(), 1, "시선을 되돌리면 가짜가 깨짐");
                near(Petrify.amount(player), 0, "막은 사람은 안 굳음");
                leave(player);
                restore.run();
                helper.succeed();
            });
        });
    }
}
