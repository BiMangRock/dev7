package levelzombies.gametest;

import levelzombies.Harm;
import levelzombies.LevelZombies;
import levelzombies.mob.Chloris;
import levelzombies.mob.Chloris.Action;
import levelzombies.mob.ChlorisAsh;
import levelzombies.mob.ChlorisPillar;
import levelzombies.mob.ChlorisSeed;
import levelzombies.mob.ChlorisSeed.Plant;
import levelzombies.mob.DeadBloom;
import levelzombies.mob.Drowsiness;
import levelzombies.mob.EmberMark;
import levelzombies.mob.HardChloris;
import levelzombies.mob.ModMobs;
import levelzombies.mob.PollenCloud;
import levelzombies.mob.Powder;
import levelzombies.mob.WiltMark;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static levelzombies.gametest.HardChlorisTests.after;
import static levelzombies.gametest.HardChlorisTests.cast;
import static levelzombies.gametest.HardChlorisTests.clear;
import static levelzombies.gametest.HardChlorisTests.field;
import static levelzombies.gametest.HardChlorisTests.withered;
import static levelzombies.gametest.ZombieTests.FLOOR;
import static levelzombies.gametest.ZombieTests.check;
import static levelzombies.gametest.ZombieTests.near;

/** 각성한 클로리스와 시든 꽃, 각성한 식물 */
@GameTestHolder(LevelZombies.ID)
@PrefixGameTestTemplate(false)
public class AshenChlorisTests {
    /** 넓은 풀밭과 그 위의 각성한 클로리스, 떨어져 선 주민 하나 */
    private record Stage(GameTestHelper helper, BlockPos middle, HardChloris chloris, Mob villager) {
        static Stage of(GameTestHelper helper, int gap) {
            BlockPos middle = field(helper, Blocks.GRASS_BLOCK);
            HardChloris chloris = withered(helper, middle, 0, -3);
            CompoundTag tag = new CompoundTag();
            chloris.addAdditionalSaveData(tag);
            tag.putBoolean("Ashen", true);
            chloris.readAdditionalSaveData(tag);
            return new Stage(helper, middle, chloris, HardChlorisTests.villager(helper, middle, 0, gap - 3));
        }

        List<ChlorisAsh> ashes(ChlorisAsh.Form form) {
            return chloris.level().getEntitiesOfClass(ChlorisAsh.class, chloris.getBoundingBox().inflate(24), ash -> ash.isAlive() && ash.form() == form);
        }

        List<DeadBloom> blooms() {
            return DeadBloom.of(chloris);
        }

        Vec3 at(double x, double z) {
            return Vec3.atBottomCenterOf(middle).add(x, 0, z);
        }

        double lost() {
            return villager.getMaxHealth() - villager.getHealth();
        }

        ChlorisSeed plant(Plant plant, double x, double z) {
            ChlorisSeed seed = chloris.dropSeed(at(x, z));
            seed.plant(chloris, plant, 30);
            seed.harden(false);
            seed.grow();
            check(seed.isGrim(), "각성한 식물 " + plant);
            return seed;
        }

        /** 식물만 시험할 때 클로리스는 가만히 있는다. */
        Stage still() {
            chloris.goalSelector.removeAllGoals(goal -> true);
            return this;
        }

        void done() {
            clear(chloris, villager);
            helper.succeed();
        }
    }

    // ---- 감싸는 잎 ----

    @GameTest(template = FLOOR, batch = "levelzombies_ashen_swallow", timeoutTicks = 500)
    public static void leavesSwallowWhoeverStays(GameTestHelper helper) {
        Stage stage = Stage.of(helper, 4);
        HardChloris chloris = stage.chloris;
        float[] before = {0};
        after(helper, 0, () -> {
            chloris.setHealth(chloris.getMaxHealth() * 0.2F);
            before[0] = chloris.getHealth();
            cast(chloris, Action.WRAP, stage.villager);
        });
        after(helper, 60, () -> stage.villager.setPos(chloris.position().add(0, 0, 9)));
        after(helper, 64, () -> check(stage.villager.distanceTo(chloris) < 6.2, "잎 밖으로 못 나감 " + stage.villager.distanceTo(chloris)));
        after(helper, 295, () -> near(stage.lost(), 0, "닫히기 전에는 안 다침"));
        after(helper, 330, () -> {
            near(stage.lost(), 14, "삼켜져 다침");
            near(chloris.getHealth() - before[0], chloris.getMaxHealth() * 0.1, "최대 체력의 10%를 회복");
            near(stage.blooms().size(), 4, "시든 꽃 네 송이");
            stage.done();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_ashen_tear", timeoutTicks = 300)
    public static void tornLeavesDaze(GameTestHelper helper) {
        Stage stage = Stage.of(helper, 3);
        HardChloris chloris = stage.chloris;
        after(helper, 0, () -> cast(chloris, Action.WRAP, stage.villager));
        after(helper, 50, () -> {
            float health = chloris.getHealth();
            chloris.hurt(helper.getLevel().damageSources().arrow(new Arrow(helper.getLevel(), stage.villager), stage.villager), 100);
            check(chloris.action() == Action.WRAP, "화살은 튕김");
            for (int i = 0; i < 5; i++) {
                chloris.invulnerableTime = 0;
                chloris.hurt(stage.villager.damageSources().mobAttack(stage.villager), 12);
            }
            near(chloris.getHealth(), health, "꽃잎이 대신 맞음");
        });
        after(helper, 53, () -> {
            check(chloris.action() == Action.DAZED, "꽃잎 다섯 장을 다 뜯으면 기절 " + chloris.action());
            near(stage.lost(), 0, "삼켜지지 않음");
        });
        after(helper, 130, () -> {
            check(chloris.action() == Action.DAZED, "4초 동안 기절");
            stage.done();
        });
    }

    // ---- 시든 꽃을 남기는 스킬 ----

    @GameTest(template = FLOOR, batch = "levelzombies_ashen_quills", timeoutTicks = 300)
    public static void quillsFlyOneByOneAndBloom(GameTestHelper helper) {
        Stage stage = Stage.of(helper, 8);
        after(helper, 0, () -> cast(stage.chloris, Action.QUILLS, stage.villager));
        after(helper, 10, () -> near(stage.ashes(ChlorisAsh.Form.QUILL).size(), 9, "등 뒤의 가시 아홉"));
        after(helper, 45, () -> check(stage.lost() == 4 || stage.lost() == 8, "하나씩 날아와 박힘 " + stage.lost()));
        after(helper, 94, () -> {
            check(stage.lost() >= 12, "가만히 있으면 거듭 박힘 " + stage.lost());
            near(stage.blooms().size(), 3, "셋은 시든 꽃으로 핌");
            stage.done();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_ashen_rain", timeoutTicks = 300)
    public static void dryFlowersFallWhereShadowed(GameTestHelper helper) {
        Stage stage = Stage.of(helper, 3);
        after(helper, 0, () -> cast(stage.chloris, Action.DROUGHT, stage.villager));
        after(helper, 34, () -> {
            check(!stage.ashes(ChlorisAsh.Form.BLOSSOM).isEmpty(), "그늘이 먼저 보임");
            near(stage.lost(), 0, "떨어지기 전에는 안 다침");
        });
        after(helper, 100, () -> {
            // 맞고 밀려난 주민을 따라 풀밭 밖에 떨어지는 것도 있다.
            check(stage.blooms().size() == 3 || stage.blooms().size() == 4, "넷은 시든 꽃으로 핌 " + stage.blooms().size());
            stage.done();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_ashen_scourge", timeoutTicks = 300)
    public static void jumpOverTheDryWhip(GameTestHelper helper) {
        Stage stage = Stage.of(helper, 3);
        Mob jumper = HardChlorisTests.villager(helper, stage.middle, 2, 1);
        jumper.setNoGravity(true);
        jumper.setPos(jumper.position().add(0, 1, 0));
        after(helper, 0, () -> cast(stage.chloris, Action.SCOURGE, stage.villager));
        after(helper, 24, () -> {
            check(stage.lost() >= 8, "발밑을 휩쓸림 " + stage.lost());
            near(jumper.getHealth(), 200, "뛰어오르면 안 맞음");
            near(stage.ashes(ChlorisAsh.Form.FURROW).size(), 9, "지나간 자리마다 갈라진 골");
            stage.villager.setHealth(200);
            stage.villager.invulnerableTime = 0;
            stage.villager.setPos(stage.ashes(ChlorisAsh.Form.FURROW).get(4).position());
        });
        after(helper, 50, () -> check(stage.lost() >= 2, "골의 가시에 찔림 " + stage.lost()));
        after(helper, 100, () -> {
            check(stage.ashes(ChlorisAsh.Form.FURROW).stream().noneMatch(furrow -> furrow.tickCount > 66), "3초 뒤 아묾");
            jumper.discard();
            stage.done();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_ashen_flock", timeoutTicks = 300)
    public static void emberFliesChaseUntilSwatted(GameTestHelper helper) {
        Stage stage = Stage.of(helper, 8);
        after(helper, 0, () -> cast(stage.chloris, Action.FLOCK, stage.villager));
        after(helper, 31, () -> {
            List<ChlorisAsh> flies = stage.ashes(ChlorisAsh.Form.FLY);
            near(flies.size(), 8, "나비 여덟");
            flies.get(0).hurt(stage.villager.damageSources().mobAttack(stage.villager), 1);
            near(stage.ashes(ChlorisAsh.Form.FLY).size(), 7, "한 대에 부서짐");
            // 나비만 남긴다.
            stage.chloris.setNoAi(true);
        });
        after(helper, 170, () -> {
            near(stage.lost(), 14, "일곱 마리가 닿음");
            check(stage.ashes(ChlorisAsh.Form.FLY).isEmpty(), "닿으면 사라짐");
            stage.done();
        });
    }

    // ---- 불씨 ----

    @GameTest(template = FLOOR, batch = "levelzombies_ashen_embers", timeoutTicks = 300)
    public static void fiveEmbersBurstAndWaterPutsOut(GameTestHelper helper) {
        Stage stage = Stage.of(helper, 6);
        BlockPos feet = stage.villager.blockPosition();
        after(helper, 0, () -> cast(stage.chloris, Action.EMBERS, stage.villager));
        after(helper, 36, () -> {
            near(EmberMark.count(stage.villager), 2, "멈출 때마다 둘");
            helper.getLevel().setBlock(feet, Blocks.WATER.defaultBlockState(), 2);
        });
        after(helper, 40, () -> {
            near(EmberMark.count(stage.villager), 0, "물에 꺼짐");
            BlockPos.betweenClosed(feet.offset(-8, 0, -8), feet.offset(8, 0, 8)).forEach(pos -> helper.getLevel().setBlock(pos, Blocks.AIR.defaultBlockState(), 2));
            near(stage.lost(), 0, "터지기 전에는 안 다침");
        });
        after(helper, 125, () -> {
            near(stage.lost(), 6, "다섯이 모이면 터짐");
            stage.done();
        });
    }

    // ---- 시든 꽃과 만개 ----

    @GameTest(template = FLOOR, batch = "levelzombies_ashen_bloom", timeoutTicks = 400)
    public static void deadBloomHurtsUntilBroken(GameTestHelper helper) {
        Stage stage = Stage.of(helper, 8).still();
        after(helper, 0, () -> {
            for (double[] place : new double[][]{{1.4, 5}, {-1.4, 5}, {0, 6.4}, {8, -8}}) DeadBloom.grow(stage.chloris, stage.at(place[0], place[1]));
            near(stage.blooms().size(), 4, "네 송이");
        });
        after(helper, 30, () -> near(stage.lost(), 0, "피는 동안은 안 다침"));
        after(helper, 141, () -> {
            check(stage.lost() >= 8 && stage.lost() <= 12, "세 송이가 겹쳐도 1초에 2 " + stage.lost());
            DeadBloom bloom = stage.blooms().get(0);
            DamageSource punch = Harm.player(helper.makeMockPlayer());
            bloom.hurt(punch, 11);
            check(bloom.isAlive(), "체력 12");
            bloom.hurt(punch, 1);
            check(!bloom.isAlive(), "부서짐");
            near(stage.blooms().size(), 3, "나머지는 그대로");
            for (int i = 0; i < 24; i++) DeadBloom.grow(stage.chloris, stage.at(-8 + i % 6 * 2, -8 + i / 6 * 2));
            check(stage.blooms().size() <= DeadBloom.MOST, "많아도 열여섯");
            stage.chloris.discard();
        });
        after(helper, 230, () -> {
            check(stage.chloris.level().getEntitiesOfClass(DeadBloom.class, stage.villager.getBoundingBox().inflate(24)).isEmpty(), "클로리스가 사라지면 모두 시듦");
            stage.done();
        });
    }

    private static void ring(Stage stage) {
        for (int i = 0; i < 10; i++) DeadBloom.grow(stage.chloris, stage.at(5 * Math.sin(i * 0.6283), 5 * Math.cos(i * 0.6283)));
        near(stage.blooms().size(), 10, "시든 꽃 열 송이");
    }

    @GameTest(template = FLOOR, batch = "levelzombies_ashen_full", timeoutTicks = 500)
    public static void fullBloomBurstsWhatIsLeft(GameTestHelper helper) {
        Stage stage = Stage.of(helper, 3);
        after(helper, 0, () -> {
            ring(stage);
            cast(stage.chloris, Action.FULL_BLOOM, stage.villager);
        });
        after(helper, 25, () -> {
            check(stage.villager.hasEffect(MobEffects.BLINDNESS), "재가 앞을 가림");
            List<ChlorisAsh> white = stage.ashes(ChlorisAsh.Form.WHITE);
            near(white.size(), 3, "하얀 꽃 셋");
            white.get(0).hurt(stage.villager.damageSources().mobAttack(stage.villager), 1);
            check(!stage.villager.hasEffect(MobEffects.BLINDNESS), "하얀 꽃을 때리면 걷힘");
        });
        after(helper, 300, () -> {
            check(stage.chloris.action() == Action.FULL_BLOOM && stage.blooms().size() == 10, "혼자면 12초 동안 벌어짐");
            stage.villager.setHealth(200);
            stage.villager.setPos(stage.at(0, 3));
        });
        after(helper, 345, () -> {
            check(stage.lost() >= 8 && stage.lost() <= 14 + 4, "여러 송이가 터져도 14까지 " + stage.lost());
            check(stage.blooms().isEmpty(), "터진 꽃은 사라짐");
            check(helper.getLevel().getBlockState(stage.middle.below()).is(Blocks.GRASS_BLOCK), "땅은 안 부서짐");
            stage.done();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_ashen_broken", timeoutTicks = 300)
    public static void brokenBloomsDaze(GameTestHelper helper) {
        Stage stage = Stage.of(helper, 3);
        after(helper, 0, () -> {
            ring(stage);
            cast(stage.chloris, Action.FULL_BLOOM, stage.villager);
        });
        after(helper, 100, () -> {
            DamageSource punch = Harm.player(helper.makeMockPlayer());
            stage.blooms().forEach(bloom -> bloom.hurt(punch, 12));
        });
        after(helper, 103, () -> {
            check(stage.chloris.action() == Action.DAZED, "모두 부수면 기절 " + stage.chloris.action());
            stage.done();
        });
    }

    // ---- 나비 ----

    /** 나비 여섯이 모이면 다음 한 대를 맞는 대신 옮겨 간다. */
    @GameTest(template = FLOOR, batch = "levelzombies_ashen_shift", timeoutTicks = 500)
    public static void sixMothsDodgeOneHit(GameTestHelper helper) {
        Stage stage = Stage.of(helper, 4).still();
        HardChloris chloris = stage.chloris;
        DamageSource punch = stage.villager.damageSources().mobAttack(stage.villager);
        after(helper, 200, () -> {
            check(chloris.moths() < HardChloris.MAX_MOTHS, "아직 덜 모임 " + chloris.moths());
            float before = chloris.getHealth();
            check(chloris.hurt(punch, 5) && chloris.getHealth() < before, "덜 모이면 그대로 맞음");
        });
        after(helper, 260, () -> {
            near(chloris.moths(), HardChloris.MAX_MOTHS, "다 모임");
            float before = chloris.getHealth();
            Vec3 from = chloris.position();
            chloris.invulnerableTime = 0;
            chloris.hurt(punch, 5);
            near(chloris.getHealth(), before, "맞는 대신");
            check(chloris.action() == Action.SHIFT, "나비로 흩어짐 " + chloris.action());
            after(helper, 30, () -> {
                check(chloris.position().distanceTo(from) > 5, "옮겨 감 " + chloris.position().distanceTo(from));
                chloris.invulnerableTime = 0;
                check(chloris.hurt(punch, 5) && chloris.getHealth() < before, "나타난 뒤에는 맞음");
                stage.done();
            });
        });
    }

    /** 악몽 속에서 천천히 회복하고, 금빛 나비를 맞히면 깨져 쓰러진다. */
    @GameTest(template = FLOOR, batch = "levelzombies_ashen_dream", timeoutTicks = 400)
    public static void goldenMothBreaksTheNightmare(GameTestHelper helper) {
        Stage stage = Stage.of(helper, 5).still();
        HardChloris chloris = stage.chloris;
        after(helper, 0, () -> {
            chloris.setHealth(chloris.getMaxHealth() * 0.2F);
            cast(chloris, Action.NIGHTMARE, stage.villager);
        });
        float[] low = {0};
        after(helper, 20, () -> low[0] = chloris.getHealth());
        after(helper, 140, () -> {
            check(chloris.action() == Action.NIGHTMARE, "꿈을 꾸는 중 " + chloris.action());
            check(chloris.getHealth() > low[0], "회복함 " + chloris.getHealth());
            List<ChlorisAsh> moths = stage.ashes(ChlorisAsh.Form.GOLD);
            near(moths.size(), 1, "금빛 나비는 하나");
            moths.get(0).hurt(stage.villager.damageSources().mobAttack(stage.villager), 1);
            check(chloris.action() == Action.FALLEN, "꿈이 깨져 쓰러짐 " + chloris.action());
            check(stage.ashes(ChlorisAsh.Form.GOLD).isEmpty(), "금빛 나비가 사라짐");
            stage.done();
        });
    }

    /** 각성하면 시든 때의 큰 스킬은 쓰지 않고, 큰 스킬 사이에 쉰다. 스킬은 그때그때 뽑으므로 다 나올 때까지 넉넉히 기다린다. */
    @GameTest(template = FLOOR, batch = "levelzombies_ashen_choose", timeoutTicks = 12000)
    public static void usesOnlyAshenSkills(GameTestHelper helper) {
        Stage stage = Stage.of(helper, 5);
        HardChloris chloris = stage.chloris;
        Set<Action> used = EnumSet.noneOf(Action.class), old = EnumSet.of(Action.DRAIN, Action.CIRCLE, Action.CHARGE, Action.CAGE, Action.GLOOM, Action.GUST, Action.BURN, Action.DANCE, Action.WHIP, Action.RAISE, Action.TAKEOFF);
        helper.onEachTick(() -> {
            if (chloris.isRemoved()) return;
            chloris.setTarget(stage.villager);
            stage.villager.setHealth(200);
            if (chloris.action() == Action.NONE && !chloris.isInWall()) {
                chloris.setPos(stage.at(0, -3));
                stage.villager.setPos(stage.at(0, 1));
            }
            used.add(chloris.action());
            check(!old.contains(chloris.action()), "시든 때의 스킬 " + chloris.action());
            if (used.containsAll(EnumSet.of(Action.WRAP, Action.SCOURGE, Action.QUILLS, Action.DROUGHT, Action.FLOCK, Action.EMBERS, Action.FULL_BLOOM))) stage.done();
        });
    }

    /** 가루 구름은 이지 3칸, 하드 5칸, 각성 9칸이고, 넓은 구름은 한 칸 턱을 넘어도 높은 벽은 못 지난다. */
    @GameTest(template = FLOOR, batch = "levelzombies_ashen_powder", timeoutTicks = 300)
    public static void powderSpreadsWiderWhenAwakened(GameTestHelper helper) {
        Stage stage = Stage.of(helper, 3).still();
        Mob far = HardChlorisTests.villager(helper, stage.middle, 4, 0), beyond = HardChlorisTests.villager(helper, stage.middle, 6, 0);
        Mob hidden = HardChlorisTests.villager(helper, stage.middle, -4, 0), over = HardChlorisTests.villager(helper, stage.middle, 0, 4);
        HardChloris hard = ModMobs.HARD_CHLORIS.get().create(helper.getLevel());
        Chloris easy = ModMobs.CHLORIS.get().create(helper.getLevel());
        after(helper, 0, () -> {
            for (int side = -2; side <= 2; side++) {
                for (int high = 0; high < 3; high++) helper.getLevel().setBlock(stage.middle.offset(-2, high, side), Blocks.STONE.defaultBlockState(), 2);
                helper.getLevel().setBlock(stage.middle.offset(side, 0, 2), Blocks.STONE.defaultBlockState(), 2);
            }
            near(width(stage, easy), 1.6, "이지");
            near(width(stage, hard), 2.5, "하드");
            near(width(stage, stage.chloris), 4.5, "각성");
            PollenCloud.release(helper.getLevel(), stage.at(0, 0), Powder.SLEEP, stage.chloris);
        });
        after(helper, 14, () -> {
            check(Drowsiness.amount(far) > 0, "네 칸 떨어져도 닿음");
            near(Drowsiness.amount(beyond), 0, "여섯 칸 밖은 괜찮음");
            check(Drowsiness.amount(over) > 0, "한 칸 턱은 넘음");
            near(Drowsiness.amount(hidden), 0, "높은 벽 뒤는 괜찮음");
            for (int side = -2; side <= 2; side++) {
                for (int high = 0; high < 3; high++) helper.getLevel().setBlock(stage.middle.offset(-2, high, side), Blocks.AIR.defaultBlockState(), 2);
                helper.getLevel().setBlock(stage.middle.offset(side, 0, 2), Blocks.AIR.defaultBlockState(), 2);
            }
            List.of(far, beyond, hidden, over).forEach(LivingEntity::discard);
            stage.done();
        });
    }

    private static double width(Stage stage, Chloris owner) {
        PollenCloud.release(stage.helper.getLevel(), stage.at(0, 0), Powder.TICKLE, owner);
        PollenCloud cloud = stage.helper.getLevel().getEntitiesOfClass(PollenCloud.class, new AABB(stage.middle).inflate(2)).get(0);
        cloud.discard();
        return cloud.radius();
    }

    // ---- 각성한 식물 ----

    @GameTest(template = FLOOR, batch = "levelzombies_ashen_vine", timeoutTicks = 400)
    public static void briarSerpentTightens(GameTestHelper helper) {
        Stage stage = Stage.of(helper, 8).still();
        ChlorisSeed[] vine = {null};
        double[] most = {0};
        after(helper, 0, () -> vine[0] = stage.plant(Plant.VINE, 0, 3));
        helper.onEachTick(() -> {
            if (vine[0] == null || !vine[0].isAlive()) return;
            most[0] = Math.max(most[0], stage.lost());
            if (most[0] >= 6 && !vine[0].isHolding()) vine[0].discard();
        });
        after(helper, 170, () -> {
            check(!vine[0].isAlive(), "잡았다가 놓음 " + most[0]);
            near(most[0], 6, "조일수록 아프게 1, 2, 3");
            stage.done();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_ashen_hound", timeoutTicks = 400)
    public static void boneHoundStopsHealing(GameTestHelper helper) {
        Stage stage = Stage.of(helper, 8).still();
        ChlorisSeed[] hound = {null};
        boolean[] marked = {false};
        after(helper, 0, () -> hound[0] = stage.plant(Plant.TRAP, 0, 3));
        helper.onEachTick(() -> {
            if (marked[0] || !WiltMark.isOn(stage.villager)) return;
            marked[0] = true;
            hound[0].discard();
            stage.villager.setHealth(100);
            stage.villager.heal(20);
            near(stage.villager.getHealth(), 100, "시든 자국이 있으면 회복이 안 됨");
            helper.runAfterDelay(165, () -> {
                stage.villager.setHealth(100);
                stage.villager.heal(20);
                near(stage.villager.getHealth(), 120, "8초 뒤에는 회복됨");
                stage.done();
            });
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_ashen_tree", timeoutTicks = 400)
    public static void glowingBranchOpensTheCage(GameTestHelper helper) {
        Stage stage = Stage.of(helper, 9).still();
        after(helper, 0, () -> stage.plant(Plant.TREE, 0, -1));
        boolean[] caged = {false};
        helper.onEachTick(() -> {
            List<ChlorisPillar> cage = helper.getLevel().getEntitiesOfClass(ChlorisPillar.class, stage.villager.getBoundingBox().inflate(9));
            if (caged[0] || cage.isEmpty() || cage.stream().anyMatch(pillar -> pillar.tickCount < 40)) return;
            caged[0] = true;
            check(cage.stream().filter(ChlorisPillar::isKey).count() == 1, "빛나는 가지는 하나");
            DamageSource punch = Harm.player(helper.makeMockPlayer());
            check(stage.lost() >= 1, "안쪽으로 자란 가시에 찔림 " + stage.lost());
            cage.stream().filter(ChlorisPillar::isKey).forEach(key -> key.hurt(punch, 20));
            check(helper.getLevel().getEntitiesOfClass(ChlorisPillar.class, stage.villager.getBoundingBox().inflate(9)).isEmpty(), "그것을 부수면 모두 무너짐");
            stage.done();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_ashen_sun", timeoutTicks = 700)
    public static void blackSunsStrengthen(GameTestHelper helper) {
        Stage stage = Stage.of(helper, 8).still();
        ChlorisSeed[] sun = {null};
        after(helper, 0, () -> sun[0] = stage.plant(Plant.SUN, 3, -3));
        helper.onEachTick(() -> {
            if (sun[0] == null || !sun[0].isAlive() || stage.chloris.suns() < HardChloris.MAX_SUNS) return;
            stage.villager.invulnerableTime = 0;
            stage.villager.hurt(stage.chloris.damageSources().mobAttack(stage.chloris), 10);
            near(stage.lost(), 13.6, "하나마다 12% 세짐");
            sun[0].hurt(stage.villager.damageSources().mobAttack(stage.villager), 1000);
            near(stage.chloris.suns(), 0, "해바라기가 쓰러지면 해도 짐");
            stage.done();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_ashen_melon", timeoutTicks = 500)
    public static void charcoalMelonLeavesSeeds(GameTestHelper helper) {
        Stage stage = Stage.of(helper, 8).still();
        ChlorisSeed[] melon = {null};
        after(helper, 0, () -> melon[0] = stage.plant(Plant.MELON, 0, 2));
        boolean[] burst = {false};
        helper.onEachTick(() -> {
            if (burst[0] || melon[0] == null || melon[0].isAlive()) return;
            burst[0] = true;
            List<ChlorisAsh> seeds = stage.ashes(ChlorisAsh.Form.MINE);
            near(seeds.size(), 6, "불씨 씨앗 여섯");
            stage.villager.setHealth(200);
            helper.runAfterDelay(20, () -> {
                ChlorisAsh left = stage.ashes(ChlorisAsh.Form.MINE).get(0);
                double before = stage.lost();
                stage.villager.setPos(left.position());
                helper.runAfterDelay(3, () -> {
                    check(!left.isAlive() && stage.lost() >= before + 4, "밟으면 터짐 " + stage.lost());
                    stage.done();
                });
            });
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_ashen_mushroom", timeoutTicks = 500)
    public static void ashMushroomBlindsAndLeavesPuddle(GameTestHelper helper) {
        Stage stage = Stage.of(helper, 8).still();
        ChlorisSeed[] mushroom = {null};
        boolean[] blind = {false};
        after(helper, 0, () -> mushroom[0] = stage.plant(Plant.POISON, 0, 3));
        helper.onEachTick(() -> {
            LivingEntity victim = stage.villager;
            blind[0] |= victim.hasEffect(MobEffects.BLINDNESS);
            check(!victim.hasEffect(MobEffects.POISON), "독은 없음");
            if (stage.ashes(ChlorisAsh.Form.PUDDLE).isEmpty()) return;
            check(blind[0], "재 구름이 앞을 가림");
            stage.done();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_ashen_dancer", timeoutTicks = 500)
    public static void witheredDancerDrainsLife(GameTestHelper helper) {
        Stage stage = Stage.of(helper, 8).still();
        float[] before = {0};
        after(helper, 0, () -> {
            stage.chloris.setHealth(50);
            before[0] = stage.chloris.getHealth();
            stage.plant(Plant.CHARM, 0, 0);
        });
        helper.onEachTick(() -> {
            if (before[0] == 0 || stage.chloris.getHealth() < before[0] + 6) return;
            check(stage.lost() >= 3, "생기를 빼앗김 " + stage.lost());
            stage.done();
        });
    }
}
