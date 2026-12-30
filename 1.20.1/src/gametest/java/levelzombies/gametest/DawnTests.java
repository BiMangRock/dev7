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
import levelzombies.dawn.Vestments;
import levelzombies.gametest.MedusaTests.Tester;
import levelzombies.mob.ModMobs;
import levelzombies.myth.MythItems;
import levelzombies.scroll.ScrollItem;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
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

    @GameTest(template = FLOOR, batch = "levelzombies_dawn_story", timeoutTicks = 4000)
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
                check(!priest.hurt(priest.damageSources().generic(), 50), "내려오는 동안은 다치지 않음");
                check(priest.tune() == Tune.OPEN, "여는 곡");
            }
            if (phase == Phase.LAW && priest.skill() == null && done.add(1)) {
                check(!priest.isTitan() && priest.tune() == Tune.LAW, "1페이즈");
                priest.hurt(priest.damageSources().generic(), 9000);
                near(priest.getHealth(), 1, "가면을 벗기 전에는 쓰러지지 않음");
            }
            if (phase == Phase.RISING) done.add(2);
            if (phase == Phase.OFFER && done.add(6)) {
                near(priest.getHealth(), 62, "마지막 제물을 건너뛰지 않음");
                check(!priest.hurt(priest.damageSources().generic(), 50), "제물을 바치는 동안은 다치지 않음");
            }
            if (phase == Phase.LAST) {
                if (done.add(7)) check(priest.isLast() && priest.saved() == 0 && priest.mask().equals("dawn_titan_0"), "아무도 못 구한 여명");
                if (priest.skill() == null) priest.hurt(priest.damageSources().generic(), 9000);
            }
            if (phase != Phase.PURGE) return;
            if (done.add(3)) {
                check(done.contains(2) && priest.isTitan() && priest.tune() == Tune.PURGE, "거신이 됨");
                near(priest.getHealth(), 620, "거신의 체력");
            }
            if (priest.skill() == null) {
                priest.invulnerableTime = 0;
                priest.hurt(priest.damageSources().generic(), 9000);
                // 굴절의 제단과 천지개벽을 거치기 전에는 여기서 멈춘다.
                if (!done.contains(4)) near(priest.getHealth(), 620 * 0.55, "보호막 앞에서 멈춤");
                else if (!done.contains(5)) near(priest.getHealth(), 620 * 0.25, "천지개벽 앞에서 멈춤");
                else near(priest.getHealth(), 62, "마지막 제물 앞에서 멈춤");
            }
            if (priest.skill() == Skill.PRISMS) {
                done.add(4);
                List<DawnProp> all = around(helper, DawnProp.class);
                all.removeIf(prop -> prop.type() != DawnProp.Type.PRISM);
                prisms[0] = Math.max(prisms[0], all.size());
                all.forEach(prop -> prop.hurt(golem.damageSources().mobAttack(golem), 1));
                if (priest.riteAge() == 30) check(!priest.hurt(golem.damageSources().mobAttack(golem), 50), "보호막이 막음");
            }
            if (priest.skill() == Skill.GENESIS && done.add(5)) check(priest.tune() == Tune.GENESIS, "천지개벽의 곡");
        });
        helper.succeedWhen(() -> {
            check(priest.isRemoved(), "아직 싸우는 중 " + priest.phase() + " " + priest.skill());
            near(prisms[0], 4, "프리즘 기둥");
            check(done.containsAll(List.of(1, 2, 3, 4, 5, 6, 7)), "지나온 장면 " + done);
            near(around(helper, DawnProp.class).size(), 0, "남은 기둥");
            near(around(helper, Follower.class).size(), 0, "남은 신도");
            List<ItemEntity> left = around(helper, ItemEntity.class);
            check(left.stream().filter(item -> item.getItem().is(DawnItems.SHARD.get())).count() == 1, "결백의 파편이 남음 " + left);
            check(left.stream().filter(item -> item.getItem().getItem() instanceof ScrollItem).count() == 1, "보스 주문서 한 장이 남음 " + left);
            check(left.stream().allMatch(item -> item.getItem().is(DawnItems.SHARD.get()) || item.getItem().is(Items.EMERALD) || item.getItem().getItem() instanceof ScrollItem),
                    "그 밖에는 풀려난 상인의 선물뿐 " + left);
            left.forEach(Entity::discard);
            finish(helper);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_dawn_law", timeoutTicks = 3000)
    public static void firstPhaseUsesEverySkill(GameTestHelper helper) {
        DawnPriest priest = priest(helper, Phase.LAW);
        LivingEntity golem = golem(helper, 0, -6);
        Deque<Skill> skills = new ArrayDeque<>(List.of(Skill.HUBRIS, Skill.TOTEM, Skill.VOW, Skill.BLOOD, Skill.SOULS, Skill.GATHER, Skill.SPEARS));
        Set<Skill> hurt = EnumSet.noneOf(Skill.class), seen = show(helper, priest, golem, skills, hurt);
        boolean[] orb = {false};
        helper.onEachTick(() -> orb[0] |= around(helper, DawnProp.class).stream().anyMatch(prop -> prop.type() == DawnProp.Type.ORB));
        helper.succeedWhen(() -> {
            check(skills.isEmpty() && priest.skill() != Skill.SPEARS, "남은 스킬 " + skills + ", " + priest.skill());
            check(seen.containsAll(EnumSet.range(Skill.HUBRIS, Skill.SPEARS)) && seen.contains(Skill.GATHER), "쓴 스킬 " + seen);
            check(hurt.containsAll(List.of(Skill.HUBRIS, Skill.VOW, Skill.BLOOD, Skill.SOULS, Skill.SPEARS)), "맞은 스킬 " + hurt);
            check(orb[0], "쫓아오는 빛");
            near(around(helper, Follower.class).size(), 6, "모인 신도");
            finish(helper);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_dawn_purge", timeoutTicks = 1800)
    public static void secondPhaseUsesEverySkill(GameTestHelper helper) {
        DawnPriest priest = priest(helper, Phase.PURGE);
        LivingEntity golem = golem(helper, 0, -5);
        Tester player = join(helper, priest, false);
        Vec3 stage = stage(helper);
        player.moveTo(stage.x, stage.y, stage.z - 4, 0, 0);
        // 파란 빛을 쏘는 거울을 보고 방패를 든다.
        float yaw = (float) Math.toDegrees(Math.atan2(2.56, -3.19));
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
            check(!priest.hurt(arrow.damageSources().arrow(arrow, golem), 12) && arrow.isRemoved(), "화살이 거울에 멈춤");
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
            candle.hurt(player.damageSources().playerAttack(player), 500);
            near(priest.sin(player), 1, "베면 죄가 쌓임");
            martyr.hurt(player.damageSources().playerAttack(player), 500);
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
        BlockPos floor = BlockPos.containing(stage.x, 239, stage.z);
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

    /** 아직 싸우기 전인 성당 */
    private static DawnPriest vigil(GameTestHelper helper) {
        return priest(helper, Phase.VIGIL);
    }

    private static DawnProp prop(GameTestHelper helper, DawnProp.Type type) {
        return around(helper, DawnProp.class).stream().filter(prop -> prop.type() == type).findFirst().orElseThrow();
    }

    @GameTest(template = FLOOR, batch = "levelzombies_dawn_vigil", timeoutTicks = 300)
    public static void relicStartsTheFight(GameTestHelper helper) {
        DawnPriest priest = vigil(helper);
        Tester player = join(helper, priest, false);
        Vec3 stage = stage(helper);
        player.moveTo(stage.x, stage.y, stage.z - 3, 0, 0);
        helper.runAfterDelay(60, () -> {
            check(priest.phase() == Phase.VIGIL && priest.isHidden() && !priest.hurt(player.damageSources().playerAttack(player), 50), "들어왔다고 싸움이 시작되지는 않음");
            near(around(helper, Follower.class).size(), 6, "돌아다니는 신도");
            List<DawnProp> booths = around(helper, DawnProp.class);
            booths.removeIf(prop -> prop.type() != DawnProp.Type.BOOTH);
            check(booths.size() == 6 && booths.stream().allMatch(prop -> prop.left() == DawnProp.LOCKED), "잠긴 고해소 여섯");
            Follower knight = one(helper, Follower.Kind.KNIGHT);
            knight.interact(player, InteractionHand.MAIN_HAND);
            check(knight.doing() != Follower.Act.PUSHED, "싸움 전에는 말을 걸 뿐 밀지 못함");
        });
        for (int i = 0; i < DawnProp.RELIC_HITS; i++) helper.runAfterDelay(70 + i * 10, () -> prop(helper, DawnProp.Type.RELIC).hurt(player.damageSources().playerAttack(player), 1));
        helper.runAfterDelay(100, () -> check(priest.phase() == Phase.OPENING && !priest.isHidden(), "유물이 깨지면 내려옴 " + priest.phase()));
        helper.runAfterDelay(210, () -> {
            check(around(helper, DawnProp.class).stream().filter(prop -> prop.type() == DawnProp.Type.BOOTH).allMatch(prop -> prop.left() == DawnProp.OPEN), "고해소가 열림");
            check(around(helper, DawnProp.class).stream().noneMatch(prop -> prop.type() == DawnProp.Type.RELIC), "유물은 사라짐");
            leave(player);
            finish(helper);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_dawn_slay", timeoutTicks = 200)
    public static void slayingAFollowerStartsTheFight(GameTestHelper helper) {
        DawnPriest priest = vigil(helper);
        Tester player = join(helper, priest, false);
        Vec3 stage = stage(helper);
        player.moveTo(stage.x, stage.y, stage.z - 3, 0, 0);
        helper.runAfterDelay(60, () -> {
            one(helper, Follower.Kind.BELL).hurt(player.damageSources().playerAttack(player), 500);
            check(priest.phase() == Phase.OPENING, "신도를 베면 내려옴 " + priest.phase());
        });
        helper.runAfterDelay(180, () -> {
            check(around(helper, Follower.class).stream().noneMatch(one -> one.kind() == Follower.Kind.BELL), "벤 신도는 다시 오지 않음");
            near(priest.saved(), 0, "벤 신도는 구한 것이 아님");
            leave(player);
            finish(helper);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_dawn_shelter", timeoutTicks = 400)
    public static void pushingIntoABoothSaves(GameTestHelper helper) {
        DawnPriest priest = priest(helper, Phase.LAW);
        LivingEntity golem = golem(helper, 0, -6);
        Tester player = join(helper, priest, false);
        Vec3 stage = stage(helper);
        helper.onEachTick(() -> priest.setTarget(golem));
        helper.runAfterDelay(100, () -> {
            Follower candle = one(helper, Follower.Kind.CANDLE);
            // 오른쪽 가운데 고해소의 문 앞
            candle.moveTo(stage.x + 7.6, stage.y, stage.z - 1.4, 0, 0);
            player.moveTo(stage.x + 5.6, stage.y, stage.z - 2.4, 0, 0);
            candle.interact(player, InteractionHand.MAIN_HAND);
            near(priest.saved(), 1, "고해소로 밀어 넣으면 구함");
            near(priest.sin(player), 0, "죄가 아님");
        });
        helper.runAfterDelay(200, () -> {
            check(around(helper, Follower.class).stream().noneMatch(one -> one.kind() == Follower.Kind.CANDLE), "구한 신도는 다시 나오지 않음");
            near(around(helper, DawnProp.class).stream().filter(prop -> prop.type() == DawnProp.Type.BOOTH && prop.left() == DawnProp.SHUT).count(), 1, "문이 닫힌 고해소");
            CompoundTag tag = new CompoundTag();
            priest.addAdditionalSaveData(tag);
            priest.setSaved(0);
            priest.readAdditionalSaveData(tag);
            near(priest.saved(), 1, "저장했다가 열어도 그대로");
            leave(player);
            finish(helper);
        });
    }

    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private static void dress(Tester player) {
        ItemStack[] stacks = {new ItemStack(Items.DIAMOND_HELMET), new ItemStack(Items.NETHERITE_CHESTPLATE), new ItemStack(Items.IRON_LEGGINGS), new ItemStack(Items.GOLDEN_BOOTS)};
        stacks[1].setHoverName(Component.literal("아끼는 갑옷"));
        stacks[1].setDamageValue(7);
        for (int i = 0; i < ARMOR.length; i++) player.setItemSlot(ARMOR[i], stacks[i]);
    }

    private static void checkDressed(Tester player, String when) {
        for (EquipmentSlot slot : ARMOR) check(!player.getItemBySlot(slot).isEmpty(), when + ": " + slot + " 없음");
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        check(chest.getHoverName().getString().equals("아끼는 갑옷") && chest.getDamageValue() == 7, when + ": 이름과 닳은 정도까지 그대로");
        check(!Vestments.isKept(player), when + ": 두 벌이 되지 않음");
    }

    private static void undress(DawnPriest priest, Tester player) {
        for (EquipmentSlot slot : ARMOR) check(Vestments.take(priest, player, slot) && player.getItemBySlot(slot).isEmpty(), "맡김 " + slot);
        check(!Vestments.take(priest, player, EquipmentSlot.HEAD), "빈 자리는 맡기지 못함");
    }

    @GameTest(template = FLOOR, batch = "levelzombies_dawn_vestments", timeoutTicks = 100)
    public static void armorAlwaysComesBack(GameTestHelper helper) {
        DawnPriest priest = priest(helper, Phase.LAW);
        Tester player = join(helper, priest, false);
        dress(player);
        undress(priest, player);
        MinecraftForge.EVENT_BUS.post(new LivingDeathEvent(player, player.damageSources().generic()));
        checkDressed(player, "죽음");

        undress(priest, player);
        MinecraftForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedOutEvent(player));
        checkDressed(player, "나감");

        // 서버가 갑자기 꺼지면 맡긴 채로 저장되어 있다. 저장한 것을 새 몸에 옮겨 다시 들어온다.
        undress(priest, player);
        CompoundTag saved = player.saveWithoutId(new CompoundTag());
        Tester again = join(helper, priest, false);
        again.load(saved);
        // 접속한 곳이 없어서 포지의 다른 일은 못 하므로 이것만 부른다.
        Vestments.onLogin(new PlayerEvent.PlayerLoggedInEvent(again));
        checkDressed(again, "서버가 꺼짐");
        leave(again);

        priest.remove(Entity.RemovalReason.DISCARDED);
        player.tickCount = 20;
        MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
        checkDressed(player, "보스가 사라짐");

        // 그사이 다른 투구를 썼으면 가방에 들어간다.
        DawnPriest other = priest(helper, Phase.LAW);
        Vestments.take(other, player, EquipmentSlot.HEAD);
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        Vestments.giveBack(player);
        check(player.getItemBySlot(EquipmentSlot.HEAD).is(Items.LEATHER_HELMET) && player.getInventory().countItem(Items.DIAMOND_HELMET) == 1, "가방에 돌아옴");
        leave(player);
        finish(helper);
    }

    @GameTest(template = FLOOR, batch = "levelzombies_dawn_pads", timeoutTicks = 1600)
    public static void armorReturnsAfterTwoPatterns(GameTestHelper helper) {
        DawnPriest priest = priest(helper, Phase.LAW);
        Tester player = join(helper, priest, false);
        dress(player);
        Vec3 stage = stage(helper);
        Deque<Skill> skills = new ArrayDeque<>(List.of(Skill.HUBRIS, Skill.SPEARS, Skill.VOW));
        Set<Skill> bare = EnumSet.noneOf(Skill.class);
        show(helper, priest, player, skills, EnumSet.noneOf(Skill.class));
        helper.onEachTick(() -> {
            boolean pad = priest.skill() == Skill.HUBRIS && priest.riteAge() < 200;
            player.moveTo(stage.x + (pad ? -4.5 : 0), stage.y, stage.z + (pad ? -3.6 : -8), 0, 0);
            if (priest.skill() != null && player.getItemBySlot(EquipmentSlot.CHEST).isEmpty()) bare.add(priest.skill());
        });
        helper.succeedWhen(() -> {
            check(skills.isEmpty() && priest.skill() == null, "남은 스킬 " + skills + ", " + priest.skill());
            check(bare.containsAll(List.of(Skill.HUBRIS, Skill.SPEARS, Skill.VOW)), "두 패턴 동안 없음 " + bare);
            checkDressed(player, "두 패턴 뒤");
            leave(player);
            finish(helper);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_dawn_stray", timeoutTicks = 1200)
    public static void leavingTheMirrorsEnrages(GameTestHelper helper) {
        DawnPriest priest = priest(helper, Phase.PURGE);
        Tester player = join(helper, priest, false);
        Vec3 stage = stage(helper);
        player.moveTo(stage.x, stage.y, stage.z - 11, 0, 0);
        priest.useNext(Skill.MIRRORS);
        boolean[] raged = {false};
        helper.onEachTick(() -> {
            priest.setTarget(player);
            if (!priest.isEnraged()) return;
            if (!raged[0]) {
                raged[0] = true;
                check(!priest.hurt(player.damageSources().playerAttack(player), 50), "광폭한 동안은 다치지 않음");
            }
            // 안으로 돌아와 파란 빛을 받아친다.
            player.moveTo(stage.x, stage.y, stage.z - 2.75, 0, 0);
            float yaw = (float) Math.toDegrees(Math.atan2(2.56, -4.44));
            player.setYRot(yaw);
            player.yHeadRot = yaw;
            player.blocking = true;
        });
        helper.succeedWhen(() -> {
            check(raged[0] && !priest.isEnraged(), "광폭 " + raged[0] + ", " + priest.isEnraged());
            leave(player);
            finish(helper);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_dawn_last", timeoutTicks = 3600)
    public static void lastPhaseUsesEverySkill(GameTestHelper helper) {
        DawnPriest priest = priest(helper, Phase.PURGE);
        LivingEntity golem = golem(helper, 0, -5);
        priest.setSaved(3);
        priest.skipToLast();
        Deque<Skill> skills = new ArrayDeque<>(List.of(Skill.LAST_GLASS, Skill.LAST_MIRRORS, Skill.LAST_GENESIS, Skill.LAST_BLIND, Skill.PRISMFALL, Skill.LAST_PRISMS));
        Set<Skill> hurt = EnumSet.noneOf(Skill.class), seen = EnumSet.noneOf(Skill.class);
        helper.onEachTick(() -> {
            priest.setTarget(golem);
            if (priest.phase() != Phase.LAST) return;
            if (priest.skill() != null) seen.add(priest.skill());
            if (golem.getHealth() < golem.getMaxHealth() && priest.skill() != null) hurt.add(priest.skill());
            golem.setHealth(golem.getMaxHealth());
            if (priest.skill() == skills.peek()) skills.poll();
            if (priest.skill() == null && !skills.isEmpty()) priest.useNext(skills.peek());
            if (priest.skill() == Skill.LAST_PRISMS) around(helper, DawnProp.class).stream().filter(prop -> prop.type() == DawnProp.Type.PRISM).forEach(prop -> prop.hurt(golem.damageSources().mobAttack(golem), 1));
        });
        helper.succeedWhen(() -> {
            check(skills.isEmpty() && priest.skill() == null, "남은 스킬 " + skills + ", " + priest.phase() + " " + priest.skill());
            near(seen.size(), 6, "쓴 스킬 " + seen);
            check(hurt.containsAll(List.of(Skill.LAST_MIRRORS, Skill.LAST_BLIND, Skill.PRISMFALL)), "맞은 스킬 " + hurt);
            check(priest.mask().equals("dawn_titan_3"), "주황빛 노을 " + priest.mask());
            check(priest.inherits(Follower.Kind.CONFESSOR) && !priest.inherits(Follower.Kind.CANDLE), "제물이 된 신도의 힘만 물려받음");
            finish(helper);
        });
    }

    /** 원 안에 무릎 꿇은 골렘. 무기가 없으니 웅크리기만 하면 된다. */
    private static void genesis(GameTestHelper helper, int saved) {
        DawnPriest priest = priest(helper, Phase.PURGE);
        LivingEntity golem = golem(helper, 0, -4.1);
        Vec3 altar = stage(helper).add(0, 0, -4.1);
        priest.setSaved(saved);
        priest.skipToLast();
        boolean[] used = {false};
        helper.onEachTick(() -> {
            if (!golem.isAlive()) return;
            priest.setTarget(golem);
            golem.moveTo(altar.x, altar.y, altar.z, 0, 0);
            golem.setPose(Pose.CROUCHING);
            if (priest.phase() != Phase.LAST) return;
            if (priest.skill() == Skill.LAST_GENESIS) used[0] = true;
            else {
                golem.setHealth(golem.getMaxHealth());
                if (!used[0]) priest.useNext(Skill.LAST_GENESIS);
            }
        });
        helper.succeedWhen(() -> {
            check(used[0] && (priest.skill() != Skill.LAST_GENESIS || !golem.isAlive()), "아직 " + priest.phase() + " " + priest.skill());
            check(golem.isAlive() == saved > 0, saved + "명을 구하고 무릎 꿇음: " + golem.isAlive());
            finish(helper);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_dawn_genesis_all", timeoutTicks = 1400)
    public static void kneelingSurvivesGenesis(GameTestHelper helper) {
        genesis(helper, 6);
    }

    @GameTest(template = FLOOR, batch = "levelzombies_dawn_genesis_none", timeoutTicks = 1400)
    public static void nobodySurvivesGenesisAlone(GameTestHelper helper) {
        genesis(helper, 0);
    }
}
