package levelzombies.gametest;

import levelzombies.LevelZombies;
import levelzombies.dawn.Chapel;
import levelzombies.dawn.DawnItems;
import levelzombies.dawn.DawnPriest;
import levelzombies.dawn.DawnPriest.Phase;
import levelzombies.dawn.DawnPriest.Skill;
import levelzombies.dawn.DawnPriest.Tune;
import levelzombies.dawn.DawnProp;
import levelzombies.dawn.Follower;
import levelzombies.gametest.MedusaTests.Tester;
import levelzombies.mob.ModMobs;
import levelzombies.myth.MythItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static levelzombies.gametest.MedusaTests.clean;
import static levelzombies.gametest.MedusaTests.join;
import static levelzombies.gametest.MedusaTests.leave;
import static levelzombies.gametest.ZombieTests.FLOOR;
import static levelzombies.gametest.ZombieTests.MIDDLE;
import static levelzombies.gametest.ZombieTests.check;
import static levelzombies.gametest.ZombieTests.near;

/** 보스 여명 교단. 무대가 시험장보다 넓어서 하늘에 바닥을 깔고 하나씩 따로 돌린다. */
@GameTestHolder(LevelZombies.ID)
@PrefixGameTestTemplate(false)
public class DawnTests {
    /** 산보다 높아서 몸이 흙에 묻히지 않는다. */
    private static final int SKY = 190;
    private static final int WIDE = 17;

    private static BlockPos center(GameTestHelper helper) {
        return helper.absolutePos(MIDDLE).atY(SKY);
    }

    private static Vec3 stage(GameTestHelper helper) {
        return Vec3.atBottomCenterOf(center(helper));
    }

    private static void floor(GameTestHelper helper, boolean on) {
        clean(helper);
        around(helper, LivingEntity.class).forEach(Entity::discard);
        BlockPos under = center(helper).below();
        for (BlockPos pos : BlockPos.betweenClosed(under.offset(-WIDE, 0, -WIDE), under.offset(WIDE, 0, WIDE))) {
            helper.getLevel().setBlock(pos, (on ? Blocks.QUARTZ_BLOCK : Blocks.AIR).defaultBlockState(), 2);
        }
    }

    /** 이미 싸우고 있는 교주 */
    private static DawnPriest priest(GameTestHelper helper, Phase phase) {
        floor(helper, true);
        DawnPriest priest = ModMobs.DAWN_PRIEST.get().create(helper.getLevel());
        Vec3 stage = stage(helper);
        priest.moveTo(stage.x, stage.y, stage.z, 180, 0);
        priest.finalizeSpawn(helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(center(helper)), MobSpawnType.EVENT, null, null);
        if (phase != Phase.OPENING) {
            CompoundTag tag = new CompoundTag();
            priest.addAdditionalSaveData(tag);
            tag.putString("Phase", phase.name());
            priest.moveTo(stage.x, stage.y, stage.z, 180, 0);
            priest.readAdditionalSaveData(tag);
        }
        helper.getLevel().addFreshEntity(priest);
        return priest;
    }

    private static LivingEntity golem(GameTestHelper helper, double x, double z) {
        Mob golem = (Mob) HighTests.dummy(helper, EntityType.IRON_GOLEM, MIDDLE);
        Vec3 stage = stage(helper);
        golem.moveTo(stage.x + x, stage.y, stage.z + z, 0, 0);
        return golem;
    }

    private static <T extends Entity> List<T> around(GameTestHelper helper, Class<T> type) {
        return helper.getLevel().getEntitiesOfClass(type, new AABB(center(helper)).inflate(26));
    }

    private static void finish(GameTestHelper helper) {
        floor(helper, false);
        helper.succeed();
    }

    /** 스킬을 차례로 쓰게 하고 지나간 것과 상대를 다치게 한 것을 모은다. */
    private static Set<Skill> show(GameTestHelper helper, DawnPriest priest, LivingEntity target, Deque<Skill> skills, Set<Skill> hurt) {
        Set<Skill> seen = EnumSet.noneOf(Skill.class);
        helper.onEachTick(() -> {
            if (priest.isRemoved() || !priest.isAlive()) return;
            priest.setTarget(target);
            if (target.getHealth() < target.getMaxHealth() && priest.skill() != null) hurt.add(priest.skill());
            target.setHealth(target.getMaxHealth());
            if (priest.skill() != null) {
                seen.add(priest.skill());
                if (priest.skill() == skills.peek()) skills.poll();
            } else if (!skills.isEmpty()) priest.useNext(skills.peek());
        });
        return seen;
    }

    @GameTest(template = FLOOR, batch = "levelzombies_dawn_story", timeoutTicks = 2400)
    public static void unmasksThenAscends(GameTestHelper helper) {
        DawnPriest priest = priest(helper, Phase.OPENING);
        LivingEntity golem = golem(helper, 0, -6);
        Set<Integer> done = new HashSet<>();
        int[] prisms = {0};
        helper.onEachTick(() -> {
            if (priest.isRemoved()) return;
            priest.setTarget(golem);
            golem.setHealth(golem.getMaxHealth());
            Phase phase = priest.phase();
            if (phase == Phase.OPENING && priest.tickCount == 100) {
                check(!priest.hurt(DamageSource.GENERIC, 50), "내려오는 동안은 다치지 않음");
                check(priest.tune() == Tune.OPEN, "여는 곡");
            }
            if (phase == Phase.LAW && priest.skill() == null && done.add(1)) {
                check(!priest.isTitan() && priest.tune() == Tune.LAW, "1페이즈");
                priest.hurt(DamageSource.GENERIC, 9000);
                near(priest.getHealth(), 1, "가면을 벗기 전에는 쓰러지지 않음");
            }
            if (phase == Phase.RISING) done.add(2);
            if (phase != Phase.PURGE) return;
            if (done.add(3)) {
                check(done.contains(2) && priest.isTitan() && priest.tune() == Tune.PURGE, "거신이 됨");
                near(priest.getHealth(), 620, "거신의 체력");
            }
            if (priest.skill() == null) {
                priest.invulnerableTime = 0;
                priest.hurt(DamageSource.GENERIC, 9000);
                // 굴절의 제단과 천지개벽을 거치기 전에는 여기서 멈춘다.
                if (!done.contains(4)) near(priest.getHealth(), 620 * 0.55, "보호막 앞에서 멈춤");
                else if (!done.contains(5)) near(priest.getHealth(), 620 * 0.25, "천지개벽 앞에서 멈춤");
            }
            if (priest.skill() == Skill.PRISMS) {
                done.add(4);
                List<DawnProp> all = around(helper, DawnProp.class);
                all.removeIf(prop -> prop.type() != DawnProp.Type.PRISM);
                prisms[0] = Math.max(prisms[0], all.size());
                all.forEach(prop -> prop.hurt(DamageSource.mobAttack(golem), 1));
                if (priest.riteAge() == 30) check(!priest.hurt(DamageSource.mobAttack(golem), 50), "보호막이 막음");
            }
            if (priest.skill() == Skill.GENESIS && done.add(5)) check(priest.tune() == Tune.GENESIS, "천지개벽의 곡");
        });
        helper.succeedWhen(() -> {
            check(priest.isRemoved(), "아직 싸우는 중 " + priest.phase() + " " + priest.skill());
            near(prisms[0], 4, "프리즘 기둥");
            check(done.containsAll(List.of(1, 2, 3, 4, 5)), "지나온 장면 " + done);
            near(around(helper, DawnProp.class).size(), 0, "남은 기둥");
            near(around(helper, Follower.class).size(), 0, "남은 신도");
            List<ItemEntity> left = around(helper, ItemEntity.class);
            check(left.stream().filter(item -> item.getItem().is(DawnItems.SHARD.get())).count() == 1, "결백의 파편이 남음 " + left);
            check(left.stream().allMatch(item -> item.getItem().is(DawnItems.SHARD.get()) || item.getItem().is(Items.EMERALD)), "그 밖에는 풀려난 상인의 선물뿐 " + left);
            left.forEach(Entity::discard);
            finish(helper);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_dawn_law", timeoutTicks = 1800)
    public static void firstPhaseUsesEverySkill(GameTestHelper helper) {
        DawnPriest priest = priest(helper, Phase.LAW);
        LivingEntity golem = golem(helper, 0, -6);
        Deque<Skill> skills = new ArrayDeque<>(List.of(Skill.HUBRIS, Skill.TOTEM, Skill.VOW, Skill.BLOOD, Skill.SOULS, Skill.SPEARS));
        Set<Skill> hurt = EnumSet.noneOf(Skill.class), seen = show(helper, priest, golem, skills, hurt);
        boolean[] orb = {false};
        helper.onEachTick(() -> orb[0] |= around(helper, DawnProp.class).stream().anyMatch(prop -> prop.type() == DawnProp.Type.ORB));
        helper.succeedWhen(() -> {
            check(skills.isEmpty() && priest.skill() != Skill.SPEARS, "남은 스킬 " + skills + ", " + priest.skill());
            check(seen.containsAll(EnumSet.range(Skill.HUBRIS, Skill.SPEARS)), "쓴 스킬 " + seen);
            check(hurt.containsAll(List.of(Skill.HUBRIS, Skill.VOW, Skill.BLOOD, Skill.SOULS, Skill.SPEARS)), "맞은 스킬 " + hurt);
            check(orb[0], "쫓아오는 빛");
            near(around(helper, Follower.class).size(), 6, "모인 신도");
            finish(helper);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_dawn_purge", timeoutTicks = 1200)
    public static void secondPhaseUsesEverySkill(GameTestHelper helper) {
        DawnPriest priest = priest(helper, Phase.PURGE);
        LivingEntity golem = golem(helper, 0, -5);
        Tester player = join(helper, priest, false);
        Vec3 stage = stage(helper);
        player.moveTo(stage.x, stage.y, stage.z - 4, 0, 0);
        // 마지막 거울을 보고 방패를 든다.
        float yaw = (float) Math.toDegrees(Math.atan2(2.95, 6.16));
        player.setYRot(yaw);
        player.yHeadRot = yaw;
        player.blocking = true;
        Deque<Skill> skills = new ArrayDeque<>(List.of(Skill.MIRRORS, Skill.GLASS, Skill.BLIND));
        Set<Skill> seen = show(helper, priest, golem, skills, EnumSet.noneOf(Skill.class));
        boolean[] parried = {false};
        helper.onEachTick(() -> {
            if (player.isAlive()) player.setHealth(player.getMaxHealth());
            if (priest.skill() == Skill.MIRRORS && priest.getHealth() < priest.getMaxHealth()) parried[0] = true;
        });
        helper.succeedWhen(() -> {
            check(skills.isEmpty() && priest.skill() == null, "남은 스킬 " + skills + ", " + priest.skill());
            check(seen.containsAll(List.of(Skill.MIRRORS, Skill.GLASS, Skill.BLIND)), "쓴 스킬 " + seen);
            check(parried[0], "방패로 받아친 빛에 다침");
            leave(player);
            finish(helper);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_dawn_echo", timeoutTicks = 200)
    public static void farArrowsComeBack(GameTestHelper helper) {
        DawnPriest priest = priest(helper, Phase.PURGE);
        LivingEntity golem = golem(helper, 0, -16);
        helper.onEachTick(() -> priest.setTarget(golem));
        // 유리창이 떨어지기 전에 다 끝난다.
        priest.useNext(Skill.GLASS);
        helper.runAfterDelay(5, () -> {
            Arrow arrow = new Arrow(helper.getLevel(), golem);
            check(!priest.hurt(DamageSource.arrow(arrow, golem), 12) && arrow.isRemoved(), "화살이 거울에 멈춤");
            near(priest.getHealth(), priest.getMaxHealth(), "다치지 않음");
        });
        helper.runAfterDelay(32, () -> check(golem.getHealth() == golem.getMaxHealth(), "겨누는 동안은 안 맞음 " + golem.getLastDamageSource()));
        helper.runAfterDelay(38, () -> {
            check(golem.getHealth() < golem.getMaxHealth(), "빛의 창이 되어 돌아옴");
            finish(helper);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_dawn_flock", timeoutTicks = 400)
    public static void pushingIsNoSinButKillingIs(GameTestHelper helper) {
        DawnPriest priest = priest(helper, Phase.LAW);
        LivingEntity golem = golem(helper, 0, -6);
        Tester player = join(helper, priest, false);
        Vec3 stage = stage(helper);
        player.moveTo(stage.x + 3, stage.y, stage.z - 6, 0, 0);
        helper.onEachTick(() -> {
            priest.setTarget(golem);
            if (player.isAlive()) player.setHealth(player.getMaxHealth());
        });
        helper.runAfterDelay(90, () -> {
            Follower candle = one(helper, Follower.Kind.CANDLE), martyr = one(helper, Follower.Kind.MARTYR);
            candle.interact(player, InteractionHand.MAIN_HAND);
            check(candle.doing() == Follower.Act.PUSHED && candle.getHealth() == candle.getMaxHealth(), "밀려날 뿐 다치지 않음 " + candle.doing() + candle.getLastDamageSource());
            near(priest.sin(player), 0, "밀치기는 죄가 아님");
            candle.hurt(DamageSource.playerAttack(player), 500);
            near(priest.sin(player), 1, "베면 죄가 쌓임");
            martyr.hurt(DamageSource.playerAttack(player), 500);
            near(priest.sin(player), 3, "순교자는 두 배");
            check(candle.doing() == Follower.Act.FLOAT, "영혼이 되어 올라감");
        });
        helper.runAfterDelay(200, () -> {
            check(around(helper, Follower.class).stream().noneMatch(one -> one.kind() == Follower.Kind.CANDLE), "촛불지기가 떠남");
            leave(player);
            finish(helper);
        });
    }

    private static Follower one(GameTestHelper helper, Follower.Kind kind) {
        return around(helper, Follower.class).stream().filter(follower -> follower.kind() == kind).findFirst().orElseThrow();
    }

    @GameTest(template = FLOOR, batch = "levelzombies_dawn_kneel", timeoutTicks = 900)
    public static void bowingAndHidingTheTotemSave(GameTestHelper helper) {
        DawnPriest priest = priest(helper, Phase.LAW);
        Tester player = join(helper, priest, false);
        Vec3 stage = stage(helper);
        player.moveTo(stage.x, stage.y, stage.z - 5, 0, 60);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        int[] souls = {0}, totem = {0};
        float[] burnt = {0};
        helper.onEachTick(() -> {
            priest.setTarget(player);
            if (priest.skill() == null) {
                player.setHealth(player.getMaxHealth());
                if (totem[0] > 0 && souls[0] == 0) priest.useNext(Skill.SOULS);
                return;
            }
            if (priest.skill() == Skill.TOTEM) {
                totem[0]++;
                if (priest.riteAge() == 44) {
                    burnt[0] = player.getMaxHealth() - player.getHealth();
                    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                }
            }
            if (priest.skill() == Skill.SOULS) {
                souls[0]++;
                player.setShiftKeyDown(true);
            }
        });
        helper.succeedWhen(() -> {
            check(souls[0] > 0 && priest.skill() != Skill.SOULS, "아직 진행 중 " + priest.skill());
            check(burnt[0] >= 1, "토템이 생명을 태움 " + burnt[0]);
            check(totem[0] < 100, "치우면 일찍 끝남 " + totem[0]);
            check(souls[0] > 40, "영혼들이 에워쌈 " + souls[0]);
            check(souls[0] < 110, "고개를 숙이면 일찍 풀림 " + souls[0]);
            leave(player);
            finish(helper);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_dawn_chapel", timeoutTicks = 200)
    public static void bellOpensTheChapel(GameTestHelper helper) {
        floor(helper, true);
        ServerLevel level = helper.getLevel();
        Chapel chapel = Chapel.of(level);
        chapel.remove(level);
        Tester player = join(helper, golem(helper, 0, 0), false);
        Vec3 stage = stage(helper);
        player.moveTo(stage.x, stage.y, stage.z, 0, 0);
        ItemStack bell = new ItemStack(DawnItems.BELL.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, bell);
        bell.use(level, player, InteractionHand.MAIN_HAND);
        check(chapel.stands() && bell.isEmpty(), "예배당이 열리고 종은 사라짐");
        BlockPos floor = new BlockPos(stage.x, 239, stage.z);
        check(!level.isEmptyBlock(floor), "바닥이 있음");
        check(Chapel.covers(level, floor), "부술 수 없음");
        helper.runAfterDelay(20, () -> {
            chapel.remove(level);
            check(!chapel.stands() && level.isEmptyBlock(floor), "흔적 없이 사라짐");
            leave(player);
            finish(helper);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_dawn_shard")
    public static void shardBreaksOnlyWhenSneaking(GameTestHelper helper) {
        Tester player = join(helper, golem(helper, 0, 0), false);
        ItemStack shard = new ItemStack(DawnItems.SHARD.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, shard);
        player.setHealth(3);
        shard.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        near(shard.getCount(), 1, "그냥 쓰면 그대로");
        player.setShiftKeyDown(true);
        shard.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        check(shard.isEmpty() && player.getHealth() == player.getMaxHealth(), "깨지며 상처가 나음");
        int essence = player.getInventory().countItem(MythItems.ESSENCE.get());
        check(essence >= 24 && essence <= 32 && player.getInventory().countItem(MythItems.CUBE.get()) == 4, "정수 " + essence);
        leave(player);
        helper.succeed();
    }
}
