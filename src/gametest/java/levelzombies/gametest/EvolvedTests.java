package levelzombies.gametest;

import com.mojang.authlib.GameProfile;
import levelzombies.LevelZombies;
import levelzombies.ability.Abilities;
import levelzombies.ability.Ability;
import levelzombies.ability.AbilityDraw;
import levelzombies.ability.Archery;
import levelzombies.ability.Boost;
import levelzombies.ability.EvolvedAbilities;
import levelzombies.ability.GhostHorse;
import levelzombies.ability.KindAbilities;
import levelzombies.ability.MythicAbilities;
import levelzombies.ability.SpecialAbilities;
import levelzombies.ability.Tier;
import levelzombies.data.Kind;
import levelzombies.data.ZombieData;
import levelzombies.growth.Growth;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static levelzombies.gametest.HighTests.dummy;
import static levelzombies.gametest.KindTests.born;
import static levelzombies.gametest.ZombieTests.FLOOR;
import static levelzombies.gametest.ZombieTests.MIDDLE;
import static levelzombies.gametest.ZombieTests.area;
import static levelzombies.gametest.ZombieTests.check;
import static levelzombies.gametest.ZombieTests.clear;
import static levelzombies.gametest.ZombieTests.give;
import static levelzombies.gametest.ZombieTests.near;
import static levelzombies.gametest.ZombieTests.plain;

/** 상위 스킬, 매혹, 아이온. 효과 범위가 넓어서 하나씩 따로 돌린다. */
@GameTestHolder(LevelZombies.ID)
@PrefixGameTestTemplate(false)
public class EvolvedTests {
    private static final BlockPos CORNER = new BlockPos(1, 2, 1);
    private static final BlockPos FAR = new BlockPos(5, 2, 5);
    private static final Map<Ability, Ability> EVOLUTIONS = Map.of(
            SpecialAbilities.RAISE_DEAD, EvolvedAbilities.DEAD_LORD, SpecialAbilities.OFFERING, EvolvedAbilities.BLOOD_FEAST,
            SpecialAbilities.HEAL, EvolvedAbilities.REVIVAL_LIGHT, SpecialAbilities.BANNER, EvolvedAbilities.ALL_OUT_ATTACK,
            KindAbilities.RAPID_VOLLEY, EvolvedAbilities.GHOST_CAVALRY, KindAbilities.LIGHTNING, EvolvedAbilities.STORM_EYE);

    static void clean(GameTestHelper helper) {
        helper.getLevel().getEntitiesOfClass(LivingEntity.class, area(helper).inflate(80), entity -> !(entity instanceof Player))
                .forEach(LivingEntity::discard);
    }

    /** 월드에 정말로 들어와 있는 플레이어. 다치지는 않는다. */
    private static FakePlayer join(GameTestHelper helper, BlockPos pos) {
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "tester"));
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(pos)));
        helper.getLevel().addNewPlayer(player);
        return player;
    }

    private static void leave(FakePlayer player) {
        player.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
    }

    private static Zombie evolved(GameTestHelper helper, Kind kind, int grade, Ability ability, int lv) {
        clean(helper);
        Zombie zombie = born(helper, kind, grade, MIDDLE);
        clear(zombie);
        zombie.setNoAi(false);
        zombie.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        give(zombie, ability, lv);
        return zombie;
    }

    /** 살아 움직이지만 제자리에 서 있는 동물. NoAi면 홀리지 않는다. */
    private static LivingEntity animal(GameTestHelper helper, EntityType<? extends Mob> type, BlockPos pos) {
        LivingEntity mob = dummy(helper, type, pos);
        ((Mob) mob).setNoAi(false);
        mob.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        return mob;
    }

    private static CompoundTag charm(Entity entity) {
        return entity.getPersistentData().getCompound("LevelZombiesCharm");
    }

    private static boolean isCharmed(Entity entity) {
        return entity.getPersistentData().contains("LevelZombiesCharm");
    }

    @GameTest(template = FLOOR)
    public static void everyAbilityHasIconAndNames(GameTestHelper helper) throws Exception {
        ClassLoader loader = LevelZombies.class.getClassLoader();
        for (Ability ability : Abilities.all()) {
            check(loader.getResource("assets/levelzombies/textures/ability/" + ability.id + ".png") != null, "그림 없음: " + ability.id);
        }
        for (String language : List.of("ko_kr", "en_us")) {
            String text = new String(loader.getResourceAsStream("assets/levelzombies/lang/" + language + ".json").readAllBytes(), "UTF-8");
            for (Ability ability : Abilities.all()) {
                check(text.contains("\"levelzombies.ability." + ability.id + "\""), language + " 이름 없음: " + ability.id);
            }
        }
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void evolvesOnceWhenBaseIsFull(GameTestHelper helper) {
        Zombie zombie = plain(helper, 5);
        ZombieData data = ZombieData.get(zombie);
        EVOLUTIONS.forEach((base, evolved) -> {
            clear(zombie);
            data.setAbility(base, 4);
            for (int i = 0; i < 200; i++) check(AbilityDraw.draw(zombie, data, true).tier != Tier.EVOLVED, "4레벨에는 안 나옴");
            data.setAbility(base, 5);
            check(AbilityDraw.draw(zombie, data, true) == evolved, base.id + " 다음은 " + evolved.id);
            data.setAbility(evolved, 1);
            for (Ability other : EVOLUTIONS.keySet()) data.setAbility(other, 5);
            for (int i = 0; i < 200; i++) {
                Ability drawn = AbilityDraw.draw(zombie, data, true);
                check(drawn.tier != Tier.EVOLVED || drawn == evolved, "상위 스킬은 하나만");
            }
        });
        clear(zombie);
        data.setAbility(MythicAbilities.APHRODITE, 3);
        check(AbilityDraw.draw(zombie, data, true) == EvolvedAbilities.MASS_CHARM, "매혹은 3레벨부터");
        helper.succeed();
    }

    /** 특수 좀비가 상위 스킬을 얻는 레벨 */
    @GameTest(template = FLOOR, batch = "levelzombies_evolve_level", timeoutTicks = 200)
    public static void evolvesAroundLevelFifteen(GameTestHelper helper) {
        clean(helper);
        for (Kind kind : List.of(Kind.NECROMANCER, Kind.KILLER, Kind.HEALER, Kind.COMMANDER, Kind.HORSEMAN, Kind.STORM_TRIDENT)) {
            int sum = 0;
            int tries = 40;
            for (int i = 0; i < tries; i++) {
                Zombie zombie = born(helper, kind, 4, CORNER);
                ZombieData data = ZombieData.get(zombie);
                int level = 0;
                while (level < 80 && data.abilities().keySet().stream().noneMatch(ability -> ability.tier == Tier.EVOLVED)) {
                    Ability ability = AbilityDraw.draw(zombie, data, true);
                    data.setAbility(ability, data.ownLevel(ability) + 1);
                    level++;
                }
                sum += level;
                zombie.discard();
            }
            System.out.println("EVOLVE " + kind + " " + sum / (float) tries);
            check(sum / tries >= 7 && sum / tries <= 25, kind + "이 상위 스킬을 얻는 레벨 " + sum / tries);
        }
        helper.succeed();
    }

    @GameTest(template = FLOOR, batch = "levelzombies_aion", timeoutTicks = 200)
    public static void aionLevelsUpNearPlayer(GameTestHelper helper) {
        Zombie zombie = evolved(helper, Kind.NORMAL, 0, MythicAbilities.AION, 5);
        ZombieData data = ZombieData.get(zombie);
        int before = data.level();
        for (int i = 0; i < 300; i++) MythicAbilities.AION.onSecond(zombie, data, 5);
        near(data.level(), before, "플레이어가 없으면 안 오름");
        FakePlayer player = join(helper, FAR);
        for (int i = 0; i < 119; i++) MythicAbilities.AION.onSecond(zombie, data, 5);
        ZombieData loaded = new ZombieData();
        loaded.load(data.save());
        check(loaded.save().equals(data.save()), "쌓인 시간이 저장됨");
        near(data.level(), before, "2분 전");
        MythicAbilities.AION.onSecond(zombie, data, 5);
        near(data.level(), before + 1, "2분마다 1레벨");
        leave(player);
        helper.succeed();
    }

    @GameTest(template = FLOOR, batch = "levelzombies_charm_golem", timeoutTicks = 500)
    public static void stolenGolemStaysUntilZombieDies(GameTestHelper helper) {
        Zombie zombie = evolved(helper, Kind.NORMAL, 0, MythicAbilities.APHRODITE, 5);
        LivingEntity golem = animal(helper, EntityType.IRON_GOLEM, FAR);
        LivingEntity cow = animal(helper, EntityType.COW, CORNER);
        FakePlayer player = join(helper, new BlockPos(5, 2, 1));
        MythicAbilities.APHRODITE.onHit(zombie, ZombieData.get(zombie), player, 1, 5);
        check(isCharmed(golem) && isCharmed(cow), "둘 다 홀림");
        check(charm(golem).getBoolean("Stolen") && !charm(cow).getBoolean("Stolen"), "골렘만 빼앗김");
        helper.runAfterDelay(200, () -> {
            check(isCharmed(golem), "시간이 지나도 골렘은 그대로");
            check(!isCharmed(cow), "소는 9초 뒤 풀림");
            zombie.kill();
        });
        helper.runAfterDelay(205, () -> {
            check(!isCharmed(golem), "좀비가 죽으면 풀림");
            leave(player);
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_charm_free")
    public static void giftsFreeCharmedMobs(GameTestHelper helper) {
        Zombie zombie = evolved(helper, Kind.NORMAL, 0, MythicAbilities.APHRODITE, 5);
        LivingEntity golem = animal(helper, EntityType.IRON_GOLEM, FAR);
        LivingEntity cow = animal(helper, EntityType.COW, CORNER);
        FakePlayer player = join(helper, new BlockPos(5, 2, 1));
        MythicAbilities.APHRODITE.onHit(zombie, ZombieData.get(zombie), player, 1, 5);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_INGOT, 2));
        player.interactOn(cow, InteractionHand.MAIN_HAND);
        check(isCharmed(cow), "소는 철괴로 안 풀림");
        player.interactOn(golem, InteractionHand.MAIN_HAND);
        check(!isCharmed(golem), "골렘은 철괴로 풀림");
        near(player.getMainHandItem().getCount(), 1, "하나만 씀");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT));
        player.interactOn(cow, InteractionHand.MAIN_HAND);
        check(!isCharmed(cow), "소는 밀로 풀림");
        MythicAbilities.APHRODITE.onHit(zombie, ZombieData.get(zombie), player, 1, 5);
        check(!isCharmed(golem) && !isCharmed(cow), "바로 다시 홀리지 않음");
        leave(player);
        helper.succeed();
    }

    @GameTest(template = FLOOR, batch = "levelzombies_charm_spread", timeoutTicks = 200)
    public static void charmSpreadsOnceAndShields(GameTestHelper helper) {
        Zombie zombie = evolved(helper, Kind.NORMAL, 0, MythicAbilities.APHRODITE, 1);
        zombie.getAttribute(Attributes.ARMOR).setBaseValue(0);
        // 1레벨은 둘까지 직접 홀리므로 셋째는 옮아야만 홀린다.
        LivingEntity first = animal(helper, EntityType.PIG, new BlockPos(3, 2, 2));
        LivingEntity second = animal(helper, EntityType.PIG, new BlockPos(4, 2, 3));
        FakePlayer player = join(helper, new BlockPos(3, 2, 0));
        MythicAbilities.APHRODITE.onHit(zombie, ZombieData.get(zombie), player, 1, 1);
        check(isCharmed(first) && isCharmed(second), "둘 홀림");
        LivingEntity third = animal(helper, EntityType.PIG, new BlockPos(4, 2, 2));
        helper.runAfterDelay(25, () -> {
            check(isCharmed(third) && charm(third).getBoolean("Infected"), "셋째에게 옮음");
            LivingEntity guard = ZombieData.get(zombie).guard;
            check(guard != null, "앞을 막는 동물이 있음");
            guard.setPos(zombie.getX(), zombie.getY(), zombie.getZ() - 1);
            float health = guard.getHealth();
            zombie.hurt(DamageSource.playerAttack(player), 4);
            near(guard.getHealth(), health - 4, "동물이 대신 맞음");
            near(zombie.getHealth(), zombie.getMaxHealth(), "좀비는 안 다침");
            leave(player);
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_mass_charm", timeoutTicks = 200)
    public static void massCharmWarnsThenTakesAll(GameTestHelper helper) {
        Zombie zombie = evolved(helper, Kind.NORMAL, 0, EvolvedAbilities.MASS_CHARM, 1);
        give(zombie, MythicAbilities.APHRODITE, 3);
        for (int i = 0; i < 6; i++) animal(helper, EntityType.SHEEP, new BlockPos(1 + i % 3 * 2, 2, 1 + i / 3 * 2));
        FakePlayer player = join(helper, FAR);
        zombie.setTarget(player);
        helper.onEachTick(() -> zombie.setTarget(player));
        helper.runAfterDelay(75, () -> {
            long charmed = helper.getLevel().getEntitiesOfClass(LivingEntity.class, area(helper).inflate(4), EvolvedTests::isCharmed).size();
            near(charmed, 6, "원 안의 양 모두");
            leave(player);
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_dead_lord", timeoutTicks = 400)
    public static void deadLordMergesThree(GameTestHelper helper) {
        Zombie zombie = evolved(helper, Kind.NECROMANCER, 5, SpecialAbilities.RAISE_DEAD, 5);
        LivingEntity villager = dummy(helper, EntityType.VILLAGER, FAR);
        villager.setInvulnerable(true);
        helper.onEachTick(() -> zombie.setTarget(villager));
        helper.runAfterDelay(80, () -> {
            check(raisedBy(helper, zombie).size() >= 3, "셋 이상 부름: " + raisedBy(helper, zombie).size());
            give(zombie, EvolvedAbilities.DEAD_LORD, 1);
        });
        helper.runAfterDelay(200, () -> {
            List<Zombie> giants = raisedBy(helper, zombie).stream().filter(other -> ZombieData.get(other).mergedLevel() > 0).toList();
            near(giants.size(), 1, "거대한 좀비 하나");
            check(ZombieData.get(giants.get(0)).bodyScale() >= 1.6, "몸집");
            // 소환수의 능력은 무작위라서, 체력이 절반인 [가벼운]이 나올 수 있다.
            double least = ZombieData.get(giants.get(0)).level(Abilities.LIGHT) > 0 ? 50 : 60;
            check(giants.get(0).getMaxHealth() >= least, "체력 " + giants.get(0).getMaxHealth());
            helper.succeed();
        });
    }

    private static List<Zombie> raisedBy(GameTestHelper helper, Zombie owner) {
        return helper.getLevel().getEntitiesOfClass(Zombie.class, area(helper).inflate(16),
                zombie -> zombie.isAlive() && ZombieData.get(zombie).isRaised() && owner.getUUID().equals(ZombieData.get(zombie).owner()));
    }

    @GameTest(template = FLOOR, batch = "levelzombies_blood_feast", timeoutTicks = 600)
    public static void bloodFeastKeepsVillagersComing(GameTestHelper helper) {
        Zombie zombie = evolved(helper, Kind.KILLER, 3, EvolvedAbilities.BLOOD_FEAST, 1);
        FakePlayer player = join(helper, FAR);
        ZombieData data = ZombieData.get(zombie);
        int[] killed = {0};
        helper.runAfterDelay(120, () -> {
            check(data.feastUntil > 0, "축제가 열림");
            List<Villager> villagers = helper.getLevel().getEntitiesOfClass(Villager.class, area(helper).inflate(16), LivingEntity::isAlive);
            check(villagers.size() + data.feastStacks >= 2, "주민이 계속 나옴");
            for (Villager villager : villagers) {
                villager.invulnerableTime = 0;
                villager.hurt(DamageSource.mobAttack(zombie), 100);
                killed[0]++;
            }
            check(data.feastStacks >= 2, "잡을 때마다 쌓임: " + data.feastStacks);
        });
        helper.runAfterDelay(370, () -> {
            check(data.feastUntil == 0, "15초 뒤 끝남");
            leave(player);
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_revival", timeoutTicks = 400)
    public static void revivalLightWorksOncePerZombie(GameTestHelper helper) {
        Zombie healer = evolved(helper, Kind.HEALER, 3, EvolvedAbilities.REVIVAL_LIGHT, 5);
        // 능력을 가지고 태어나면 부하를 부르거나 나뉘어 수가 달라질 수 있어서 0등급으로 한다.
        Zombie fallen = born(helper, Kind.NORMAL, 0, CORNER);
        int level = ZombieData.get(fallen).level();
        fallen.hurt(DamageSource.GENERIC, 10000);
        helper.runAfterDelay(70, () -> {
            List<Zombie> back = helper.getLevel().getEntitiesOfClass(Zombie.class, area(helper).inflate(4), zombie -> zombie != healer && zombie.isAlive());
            near(back.size(), 1, "하나 되살아남");
            Zombie zombie = back.get(0);
            ZombieData data = ZombieData.get(zombie);
            near(data.level(), level, "레벨 그대로");
            check(data.isResurrected() && zombie.getHealth() <= zombie.getMaxHealth() * 0.6, "절반 체력");
            ZombieData.get(healer).useCooldown(EvolvedAbilities.REVIVAL_LIGHT, 0, 0);
            zombie.hurt(DamageSource.GENERIC, 10000);
        });
        helper.runAfterDelay(170, () -> {
            check(helper.getLevel().getEntitiesOfClass(Zombie.class, area(helper).inflate(4), zombie -> zombie != healer && zombie.isAlive()).isEmpty(),
                    "두 번은 안 살아남");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_revival_fall", timeoutTicks = 200)
    public static void fallenZombieStaysAlive(GameTestHelper helper) {
        Zombie healer = evolved(helper, Kind.HEALER, 3, EvolvedAbilities.REVIVAL_LIGHT, 5);
        Zombie fallen = born(helper, Kind.NORMAL, 0, CORNER);
        fallen.fallDistance = 60;
        fallen.hurt(DamageSource.FALL, 10000);
        helper.runAfterDelay(100, () -> {
            check(helper.getLevel().getEntitiesOfClass(Zombie.class, area(helper).inflate(4), zombie -> zombie != healer && zombie.isAlive()).size() == 1,
                    "떨어져 죽었어도 되살아난 뒤 살아 있음");
            helper.succeed();
        });
    }

    /** 홀렸다 풀린 철골렘은 다시 좀비와 싸운다. */
    @GameTest(template = FLOOR, batch = "levelzombies_charm_after", timeoutTicks = 600)
    public static void freedGolemFightsAgain(GameTestHelper helper) {
        Zombie zombie = evolved(helper, Kind.NORMAL, 3, MythicAbilities.APHRODITE, 1);
        LivingEntity golem = animal(helper, EntityType.IRON_GOLEM, FAR);
        FakePlayer player = join(helper, CORNER);
        MythicAbilities.APHRODITE.onHit(zombie, ZombieData.get(zombie), player, 1, 1);
        check(isCharmed(golem), "홀림");
        helper.runAfterDelay(10, () -> {
            leave(player);
            zombie.discard();
        });
        helper.runAfterDelay(20, () -> {
            check(!isCharmed(golem), "풀림");
            born(helper, Kind.NORMAL, 0, new BlockPos(3, 2, 5));
        });
        helper.succeedWhen(() -> check(!isCharmed(golem) && ((Mob) golem).getTarget() instanceof Zombie, "다시 좀비를 노림"));
    }

    @GameTest(template = FLOOR, batch = "levelzombies_all_out", timeoutTicks = 200)
    public static void allOutAttackSharesTarget(GameTestHelper helper) {
        Zombie commander = evolved(helper, Kind.COMMANDER, 5, EvolvedAbilities.ALL_OUT_ATTACK, 1);
        Zombie one = born(helper, Kind.NORMAL, 0, CORNER);
        Zombie two = born(helper, Kind.NORMAL, 0, new BlockPos(1, 2, 5));
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, FAR);
        helper.onEachTick(() -> commander.setTarget(golem));
        double speed = one.getAttributeValue(Attributes.MOVEMENT_SPEED);
        helper.runAfterDelay(55, () -> {
            check(one.getTarget() == golem && two.getTarget() == golem, "모두 같은 상대");
            check(one.getAttributeValue(Attributes.MOVEMENT_SPEED) > speed * 1.2, "빨라짐");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_cavalry", timeoutTicks = 200)
    public static void ghostCavalryHitsOnceThroughWalls(GameTestHelper helper) {
        clean(helper);
        Zombie rider = born(helper, Kind.HORSEMAN, 3, CORNER);
        rider.setNoAi(false);
        give(rider, EvolvedAbilities.GHOST_CAVALRY, 1);
        // 틈이 어디든 하나는 맞도록 넓게 세운다.
        List<LivingEntity> golems = List.of(dummy(helper, EntityType.IRON_GOLEM, FAR), dummy(helper, EntityType.IRON_GOLEM, new BlockPos(1, 2, 5)),
                dummy(helper, EntityType.IRON_GOLEM, new BlockPos(5, 2, 1)));
        helper.onEachTick(() -> rider.setTarget(golems.get(0)));
        int[] most = {0};
        helper.onEachTick(() -> most[0] = Math.max(most[0], helper.getLevel().getEntitiesOfClass(GhostHorse.class, area(helper).inflate(40)).size()));
        helper.runAfterDelay(100, () -> {
            near(most[0], 5, "유령 말 다섯");
            check(golems.stream().anyMatch(golem -> golem.getHealth() < golem.getMaxHealth()), "누군가는 맞음");
            near(helper.getLevel().getEntitiesOfClass(GhostHorse.class, area(helper).inflate(40)).size(), 0, "다 사라짐");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_storm_eye", timeoutTicks = 300)
    public static void stormEyeKeepsStriking(GameTestHelper helper) {
        Zombie zombie = evolved(helper, Kind.TRIDENT, 3, EvolvedAbilities.STORM_EYE, 1);
        zombie.setNoAi(true);
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, FAR);
        Archery.throwTridents(zombie, ZombieData.get(zombie), golem);
        float[] health = {0};
        helper.runAfterDelay(15, () -> health[0] = golem.getHealth());
        helper.runAfterDelay(160, () -> {
            float lost = health[0] - golem.getHealth();
            check(lost >= 12 && lost <= 24, "구름이 여러 번 침: " + lost);
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void rushBoostEnds(GameTestHelper helper) {
        Zombie zombie = plain(helper, 0);
        ZombieData data = ZombieData.get(zombie);
        data.boost(Boost.RUSH, 1, helper.getLevel().getGameTime() + 20, zombie.getUUID());
        Growth.levelUp(zombie, data);
        zombie.setNoAi(false);
        helper.runAfterDelay(50, () -> {
            int[] left = {0};
            data.forEachBoost((boost, lv) -> left[0]++);
            near(left[0], 0, "강화가 끝남");
            helper.succeed();
        });
    }
}
