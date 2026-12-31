package levelzombies.gametest;

import levelzombies.LevelZombies;
import levelzombies.ability.Abilities;
import levelzombies.ability.Ability;
import levelzombies.ability.AbilityDraw;
import levelzombies.ability.Archery;
import levelzombies.ability.KindAbilities;
import levelzombies.ability.Mount;
import levelzombies.ability.SpecialAbilities;
import levelzombies.ability.Tier;
import levelzombies.data.Kind;
import levelzombies.data.ZombieData;
import levelzombies.enchant.GearEnchantments;
import levelzombies.growth.Growth;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.SkeletonHorse;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.HorseArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.util.RandomSource;
import java.util.Set;

import static levelzombies.gametest.HighTests.dummy;
import static levelzombies.gametest.ZombieTests.FLOOR;
import static levelzombies.gametest.ZombieTests.area;
import static levelzombies.gametest.ZombieTests.check;
import static levelzombies.gametest.ZombieTests.give;
import static levelzombies.gametest.ZombieTests.near;

/** 삼지창, 폭풍 삼지창, 기마병 */
@GameTestHolder(LevelZombies.ID)
@PrefixGameTestTemplate(false)
public class KindTests {
    /** 빗나간 화살이 옆 시험장에 닿지 않게 따로 돌린다. */
    private static final String BATCH = "levelzombies_kinds";
    private static final BlockPos CORNER = new BlockPos(1, 2, 1);
    private static final BlockPos FAR = new BlockPos(5, 2, 5);

    /** 레벨업하지 않고 추가 능력도 없는, 움직이지 않는 좀비 */
    static Zombie kind(GameTestHelper helper, Kind kind, int grade) {
        Zombie zombie = born(helper, kind, grade, CORNER);
        ZombieData.get(zombie).makeMinion(null, 0);
        return zombie;
    }

    /** 타고난 능력만 있는, 움직이지 않는 좀비 */
    static Zombie born(GameTestHelper helper, Kind kind, int grade, BlockPos pos) {
        Zombie zombie = EntityType.ZOMBIE.create(helper.getLevel());
        Vec3 place = Vec3.atBottomCenterOf(helper.absolutePos(pos));
        zombie.moveTo(place.x, place.y, place.z);
        zombie.setPersistenceRequired();
        zombie.setNoAi(true);
        ZombieData data = ZombieData.get(zombie);
        data.forceGrade(grade);
        data.forceKind(kind);
        Growth.initialize(zombie, data);
        data.setGear(Map.of());
        ZombieTests.clear(zombie);
        for (Ability ability : SpecialAbilities.innate(kind)) give(zombie, ability, 1);
        zombie.setHealth(zombie.getMaxHealth());
        helper.getLevel().addFreshEntity(zombie);
        return zombie;
    }

    private static double lost(LivingEntity entity) {
        return entity.getMaxHealth() - entity.getHealth();
    }

    private static int count(GameTestHelper helper, Class<? extends AbstractArrow> type) {
        return helper.getLevel().getEntitiesOfClass(type, area(helper).inflate(3)).size();
    }

    @GameTest(template = FLOOR, batch = BATCH)
    public static void kindsFollowTable(GameTestHelper helper) {
        RandomSource random = RandomSource.create(1);
        for (int grade = 0; grade <= 5; grade++) {
            Map<Kind, Integer> counts = new EnumMap<>(Kind.class);
            for (int i = 0; i < 20000; i++) counts.merge(Kind.roll(grade, random), 1, Integer::sum);
            if (grade < 3) {
                near(counts.get(Kind.NORMAL), 20000, "2등급까지는 일반");
                continue;
            }
            int trident = counts.get(Kind.TRIDENT), treasure = counts.get(Kind.TREASURE);
            // 낚시꾼 12와 보물 좀비 4가 더해져 비율의 합은 116이다.
            double wanted = 20000 * 0.4 * (grade == 3 ? 20 : 17) / 116;
            check(treasure > 210 && treasure < 345, grade + "등급 보물 좀비 " + treasure);
            check(Math.abs(trident - wanted) < wanted * 0.12, grade + "등급 삼지창 " + trident);
        }
        helper.succeed();
    }

    @GameTest(template = FLOOR, batch = BATCH)
    public static void drawsOnlyOwnUpgrades(GameTestHelper helper) {
        Zombie rider = born(helper, Kind.HORSEMAN, 5, CORNER);
        Zombie storm = born(helper, Kind.STORM_TRIDENT, 5, CORNER);
        Zombie normal = born(helper, Kind.NORMAL, 5, CORNER);
        int mythic = 0;
        int exclusive = 0;
        for (int i = 0; i < 2000; i++) {
            Ability ability = AbilityDraw.draw(rider, ZombieData.get(rider), false);
            check(!Set.of("leaper", "flying", "digger", "blink", "pierce").contains(ability.id), "기마병이 뽑음: " + ability.id);
            if (ability.tier == Tier.MYTHIC) mythic++;
            if (ability.tier == Tier.SPECIAL) exclusive++;
            Ability other = AbilityDraw.draw(storm, ZombieData.get(storm), i % 2 == 0);
            check(other != KindAbilities.WAR_HORSE && other != KindAbilities.PRECISE_SHOT, "폭풍이 뽑음: " + other.id);
            Ability plain = AbilityDraw.draw(normal, ZombieData.get(normal), i % 2 == 0);
            check(plain.tier != Tier.SPECIAL && plain != KindAbilities.CRUELTY, "일반이 뽑음: " + plain.id);
        }
        check(mythic > 200 && mythic < 320, "신화 13%: " + mythic);
        check(exclusive > 610 && exclusive < 780, "전용 40%: " + exclusive);
        helper.succeed();
    }

    @GameTest(template = FLOOR, batch = BATCH)
    public static void tridentDamageAndPierce(GameTestHelper helper) {
        Zombie zombie = kind(helper, Kind.TRIDENT, 3);
        check(zombie.getMainHandItem().is(Items.TRIDENT), "삼지창을 듦");
        give(zombie, KindAbilities.THROW_DAMAGE, 5);
        give(zombie, KindAbilities.PIERCE, 1);
        LivingEntity first = dummy(helper, EntityType.IRON_GOLEM, new BlockPos(3, 2, 3));
        LivingEntity second = dummy(helper, EntityType.IRON_GOLEM, FAR);
        Archery.throwTridents(zombie, ZombieData.get(zombie), first);
        helper.runAfterDelay(20, () -> {
            near(lost(first), 15, "투척 피해 5레벨");
            near(lost(second), 15, "뚫고 뒤까지");
            boolean left = helper.getLevel().getEntitiesOfClass(ThrownTrident.class, area(helper).inflate(3)).stream()
                    .anyMatch(trident -> trident.getOwner() == zombie);
            check(!left, "다 뚫으면 사라짐");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = BATCH)
    public static void thrownTridentCarriesHitAbilities(GameTestHelper helper) {
        Zombie zombie = kind(helper, Kind.TRIDENT, 3);
        LivingEntity golem = dummy(helper, EntityType.VILLAGER, FAR);
        give(zombie, Abilities.ATTACK, 2);
        give(zombie, KindAbilities.LIGHTNING, 5);
        EnchantmentHelper.setEnchantments(Map.of(GearEnchantments.COWERING, 3), zombie.getMainHandItem());
        GearEnchantments.update(zombie, ZombieData.get(zombie));
        Archery.throwTridents(zombie, ZombieData.get(zombie), golem);
        helper.runAfterDelay(20, () -> {
            check(lost(golem) > 8, "공격력 능력도 더함: " + lost(golem));
            check(golem.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "마법부여 효과");
            helper.succeed();
        });
    }

    /** 떨어질 자리를 표시한 뒤에 비키면 맞지 않는다. */
    @GameTest(template = FLOOR, batch = "levelzombies_trident_mark", timeoutTicks = 200)
    public static void tridentLandsWhereMarked(GameTestHelper helper) {
        // 옆 시험장에서 빗나간 화살과 삼지창이 섞이지 않게 따로 한다.
        EvolvedTests.clean(helper);
        Zombie zombie = kind(helper, Kind.TRIDENT, 3);
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, FAR);
        zombie.setNoAi(false);
        zombie.setTarget(golem);
        // 삼지창이 시험장 끝을 넘어 떨어질 수 있어서 날아가는 동안 센다. 지난 시험에서 남은 것은 세지 않는다.
        int[] most = {0};
        helper.onEachTick(() -> most[0] = Math.max(most[0], helper.getLevel().getEntitiesOfClass(ThrownTrident.class,
                area(helper).inflate(3), trident -> trident.getOwner() == zombie).size()));
        // 처음 20틱을 기다린 뒤 0.9초 동안 겨눈다.
        helper.runAfterDelay(30, () -> {
            near(most[0], 0, "아직 겨누는 중");
            Vec3 aside = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 5)));
            golem.moveTo(aside.x, aside.y, aside.z);
        });
        helper.runAfterDelay(50, () -> {
            zombie.setNoAi(true);
            near(most[0], 1, "던짐");
            near(lost(golem), 0, "비켜서 맞지 않음");
            helper.succeed();
        });
    }

    /** 칼을 들어 올린 0.8초 뒤에 앞에 있는 적만 맞는다. */
    @GameTest(template = FLOOR, batch = "levelzombies_slash", timeoutTicks = 200)
    public static void killerSlashHitsFront(GameTestHelper helper) {
        // 옆 시험장에서 빗나간 화살과 삼지창이 섞이지 않게 따로 한다.
        EvolvedTests.clean(helper);
        Zombie killer = kind(helper, Kind.KILLER, 3);
        Vec3 middle = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(3, 2, 3)));
        killer.moveTo(middle.x, middle.y, middle.z);
        // 다가가서 평소처럼 때리지 못하게 세워 둔다.
        killer.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        LivingEntity front = dummy(helper, EntityType.IRON_GOLEM, new BlockPos(5, 2, 3));
        LivingEntity behind = dummy(helper, EntityType.IRON_GOLEM, new BlockPos(1, 2, 3));
        killer.setNoAi(false);
        // 뒤의 골렘으로 바꿔 노리지 않게 한다.
        killer.targetSelector.removeAllGoals(goal -> true);
        killer.setTarget(front);
        helper.runAfterDelay(10, () -> near(lost(front), 0, "아직 들어 올리는 중"));
        helper.runAfterDelay(24, () -> {
            killer.setNoAi(true);
            check(lost(front) > 0, "앞은 맞음");
            near(lost(behind), 0, "뒤는 맞지 않음");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = BATCH)
    public static void stormThrowsFan(GameTestHelper helper) {
        Zombie zombie = kind(helper, Kind.STORM_TRIDENT, 3);
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, FAR);
        give(zombie, KindAbilities.TRIDENT_VOLLEY, 5);
        Archery.throwTridents(zombie, ZombieData.get(zombie), golem);
        near(count(helper, ThrownTrident.class), 6, "한 번에 6개");
        helper.runAfterDelay(20, () -> {
            near(lost(golem), 4, "기본 피해 4가 한 번");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = BATCH)
    public static void shotsPassAllies(GameTestHelper helper) {
        Zombie zombie = kind(helper, Kind.TRIDENT, 3);
        LivingEntity ally = dummy(helper, EntityType.HUSK, new BlockPos(3, 2, 3));
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, new BlockPos(4, 2, 4));
        Archery.throwTridents(zombie, ZombieData.get(zombie), golem);
        helper.runAfterDelay(20, () -> {
            near(lost(ally), 0, "같은 편은 통과");
            near(lost(golem), 8, "바로 뒤의 적은 맞음");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = BATCH)
    public static void volleyIsCapped(GameTestHelper helper) {
        Zombie zombie = kind(helper, Kind.HORSEMAN, 3);
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, FAR);
        ZombieData data = ZombieData.get(zombie);
        near(data.level(KindAbilities.RAPID_VOLLEY), 1, "타고난 재빠른 사격");
        near(data.level(KindAbilities.PRECISE_SHOT), 1, "타고난 정확한 사격");
        give(zombie, KindAbilities.RAPID_VOLLEY, 5);
        give(zombie, KindAbilities.PRECISE_SHOT, 5);
        give(zombie, Abilities.ATTACK, 0);
        Archery.shootVolley(zombie, data, golem, Vec3.ZERO);
        helper.runAfterDelay(45, () -> {
            near(lost(golem), 12, "15발이어도 12까지");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = BATCH)
    public static void ridesArmoredHorseThenRages(GameTestHelper helper) {
        Zombie zombie = kind(helper, Kind.HORSEMAN, 3);
        ZombieData data = ZombieData.get(zombie);
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, FAR);
        helper.runAfterDelay(3, () -> {
            check(zombie.getVehicle() instanceof SkeletonHorse, "말을 탐");
            SkeletonHorse horse = (SkeletonHorse) zombie.getVehicle();
            near(horse.getMaxHealth(), 15, "말 체력");
            check(Mount.isMount(horse), "표시");
            give(zombie, KindAbilities.WAR_HORSE, 5);
            Mount.refresh(zombie, data);
            near(horse.getMaxHealth(), 40, "군마 5레벨");
            horse.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_HORSE_ARMOR));
            Mount.refresh(zombie, data);
            near(horse.getAttributeValue(Attributes.ARMOR), ((HorseArmorItem) Items.IRON_HORSE_ARMOR).getProtection(), "말 방어력");
            horse.hurt(horse.damageSources().fellOutOfWorld(), 1000);
            zombie.setTarget(golem);
        });
        helper.runAfterDelay(8, () -> check(data.isRaging(), "말이 죽으면 광포화"));
        helper.runAfterDelay(98, () -> {
            check(!KindAbilities.WAR_HORSE.canDraw(zombie, data), "말이 죽으면 군마를 못 뽑음");
            for (int i = 0; i < 1000; i++) data.addRageTick();
            Archery.shootVolley(zombie, data, golem, Vec3.ZERO);
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = BATCH, timeoutTicks = 300)
    public static void lonelyHorseVanishes(GameTestHelper helper) {
        Zombie zombie = kind(helper, Kind.HORSEMAN, 3);
        helper.runAfterDelay(3, () -> {
            SkeletonHorse horse = (SkeletonHorse) zombie.getVehicle();
            zombie.kill();
            helper.runAfterDelay(240, () -> {
                check(horse.isRemoved(), "주인 잃은 말은 사라짐");
                helper.succeed();
            });
        });
    }

    @GameTest(template = FLOOR, batch = BATCH)
    public static void riderSurvivesReload(GameTestHelper helper) {
        Zombie zombie = kind(helper, Kind.HORSEMAN, 4);
        helper.runAfterDelay(3, () -> {
            ZombieData old = ZombieData.get(zombie);
            ZombieData loaded = new ZombieData();
            loaded.load(old.save());
            check(loaded.kind() == Kind.HORSEMAN && old.horse() != null && old.horse().equals(loaded.horse()), "종류와 말");
            helper.succeed();
        });
    }

    private static Zombie archer(GameTestHelper helper, Enchantment enchantment, int lv) {
        Zombie zombie = kind(helper, Kind.HORSEMAN, 3);
        ItemStack bow = new ItemStack(Items.BOW);
        EnchantmentHelper.setEnchantments(Map.of(enchantment, lv), bow);
        zombie.setItemSlot(EquipmentSlot.MAINHAND, bow);
        GearEnchantments.update(zombie, ZombieData.get(zombie));
        return zombie;
    }

    @GameTest(template = FLOOR, batch = "levelzombies_neptune")
    public static void neptunesBowThrowsTrident(GameTestHelper helper) {
        Zombie zombie = archer(helper, GearEnchantments.NEPTUNES_BOW, 5);
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, FAR);
        LivingEntity villager = dummy(helper, EntityType.VILLAGER, new BlockPos(5, 2, 2));
        Archery.shootVolley(zombie, ZombieData.get(zombie), golem, Vec3.ZERO);
        helper.runAfterDelay(2, () -> near(helper.getLevel().getEntitiesOfClass(ThrownTrident.class, area(helper).inflate(3)).stream()
                .filter(trident -> trident.getOwner() == zombie).count(), 1, "연사마다 삼지창 하나"));
        helper.runAfterDelay(45, () -> {
            check(lost(golem) >= 13, "삼지창 8 + 번개 5: " + lost(golem));
            near(lost(villager), 5, "번개가 옮겨 감");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_firework")
    public static void fireworkOnKill(GameTestHelper helper) {
        Zombie zombie = archer(helper, GearEnchantments.CHAIN_FIREWORK, 5);
        LivingEntity villager = dummy(helper, EntityType.VILLAGER, new BlockPos(3, 2, 3));
        villager.setHealth(1);
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, FAR);
        Archery.shootVolley(zombie, ZombieData.get(zombie), villager, Vec3.ZERO);
        helper.runAfterDelay(50, () -> {
            check(!villager.isAlive(), "처치");
            check(lost(golem) > 0, "퍼진 화살이 옆의 적에게");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = BATCH, timeoutTicks = 200)
    public static void streakGrows(GameTestHelper helper) {
        Zombie zombie = archer(helper, GearEnchantments.STREAK, 1);
        ZombieData data = ZombieData.get(zombie);
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, FAR);
        Archery.shootVolley(zombie, data, golem, Vec3.ZERO);
        helper.runAfterDelay(55, () -> {
            near(data.streak, 1, "맞히면 쌓임");
            golem.discard();
            LivingEntity away = dummy(helper, EntityType.IRON_GOLEM, new BlockPos(5, 5, 1));
            Archery.shootVolley(zombie, data, away, new Vec3(30, 0, 30));
            helper.runAfterDelay(55, () -> {
                near(data.streak, 0, "빗나가면 처음부터");
                helper.succeed();
            });
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_cruelty")
    public static void crueltyHuntsAllies(GameTestHelper helper) {
        Zombie zombie = kind(helper, Kind.TRIDENT, 3);
        give(zombie, KindAbilities.CRUELTY, 1);
        zombie.setNoAi(false);
        Zombie prey = (Zombie) dummy(helper, EntityType.HUSK, new BlockPos(4, 2, 4));
        // 다른 시험장에 남은 몹을 먼저 노리지 않게 한다.
        helper.getLevel().getEntitiesOfClass(LivingEntity.class, area(helper).inflate(50), other -> other != zombie && other != prey)
                .forEach(LivingEntity::discard);
        helper.runAfterDelay(90, () -> {
            check(lost(prey) > 0 || !prey.isAlive(), "같은 편을 맞힘");
            helper.succeed();
        });
    }
}
