package levelzombies.gametest;

import levelzombies.LevelZombies;
import levelzombies.ability.Abilities;
import levelzombies.ability.Ability;
import levelzombies.ability.BodySize;
import levelzombies.ability.Healing;
import levelzombies.ability.MidAbilities;
import levelzombies.ability.MythicAbilities;
import levelzombies.ability.Revenge;
import levelzombies.ability.SpecialAbilities;
import levelzombies.data.KeptZombies;
import levelzombies.data.ZombieData;
import levelzombies.growth.Gear;
import levelzombies.growth.Growth;
import levelzombies.growth.ZombieStats;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Set;
import java.util.UUID;

@GameTestHolder(LevelZombies.ID)
@PrefixGameTestTemplate(false)
public class ZombieTests {
    static final String FLOOR = "floor";
    /** 시험장 바닥은 높이 1에 있다. */
    static final BlockPos MIDDLE = new BlockPos(3, 2, 3);

    /** 앞 묶음이 낮으로 바꿔 놓으면 좀비가 햇빛에 타므로 밤에서 시작한다. */
    @BeforeBatch(batch = "defaultBatch")
    public static void startAtNight(ServerLevel level) {
        level.setDayTime(18000);
    }

    static Zombie spawn(GameTestHelper helper, int grade) {
        Zombie zombie = EntityType.ZOMBIE.create(helper.getLevel());
        BlockPos at = helper.absolutePos(MIDDLE);
        zombie.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        zombie.setNoAi(true);
        ZombieData.get(zombie).forceGrade(grade);
        helper.getLevel().addFreshEntity(zombie);
        Growth.initialize(zombie, ZombieData.get(zombie));
        return zombie;
    }

    /** 시작 능력을 지워서 수치를 정확히 비교할 수 있게 한다. */
    static Zombie plain(GameTestHelper helper, int grade) {
        Zombie zombie = spawn(helper, grade);
        clear(zombie);
        zombie.setHealth(zombie.getMaxHealth());
        return zombie;
    }

    static void clear(Zombie zombie) {
        ZombieData data = ZombieData.get(zombie);
        Set.copyOf(data.abilities().keySet()).forEach(ability -> data.setAbility(ability, 0));
        ZombieStats.refresh(zombie, data);
    }

    static void give(Zombie zombie, Ability ability, int lv) {
        ZombieData.get(zombie).setAbility(ability, lv);
        ZombieStats.refresh(zombie, ZombieData.get(zombie));
    }

    static void check(boolean ok, String message) {
        if (!ok) throw new GameTestAssertException(message);
    }

    static void near(double actual, double wanted, String what) {
        check(Math.abs(actual - wanted) < 0.01, what + ": " + wanted + "이어야 하는데 " + actual);
    }

    @GameTest(template = FLOOR)
    public static void birth(GameTestHelper helper) {
        for (int grade = 0; grade <= 5; grade++) {
            Zombie zombie = spawn(helper, grade);
            ZombieData data = ZombieData.get(zombie);
            int total = data.abilities().values().stream().mapToInt(Integer::intValue).sum();
            near(total, grade, "시작 능력 수");
            near(zombie.getHealth(), zombie.getMaxHealth(), "태어날 때 체력");
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                if (slot == EquipmentSlot.OFFHAND) continue;
                check(zombie.getItemBySlot(slot).isEmpty() == (grade == 0), grade + "등급 장비 " + slot);
                check(zombie.getItemBySlot(slot).isEnchanted() == (grade == 5), grade + "등급 마법부여 " + slot);
            }
            if (grade > 0) check(!zombie.getItemBySlot(EquipmentSlot.HEAD).isDamageableItem(), "투구가 닳으면 안 됨");
            zombie.discard();
        }
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void naturalSpawnGetsGrade(GameTestHelper helper) {
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, MIDDLE);
        Entity pig = helper.spawn(EntityType.ZOMBIFIED_PIGLIN, new BlockPos(1, 2, 1));
        helper.runAfterDelay(3, () -> {
            check(ZombieData.ready(zombie) != null, "첫 틱에 등급이 정해져야 함");
            check(ZombieData.ready(pig) == null, "좀비화 피글린은 대상이 아님");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void levelUpAddsOneHealthWithoutHealing(GameTestHelper helper) {
        Zombie zombie = plain(helper, 0);
        ZombieData data = ZombieData.get(zombie);
        double before = zombie.getMaxHealth();
        // "가벼운"이 뽑혀 최대 체력이 절반이 되어도 잘리지 않을 만큼 낮게 둔다.
        zombie.setHealth(5);
        Growth.addExperience(zombie, data, 9.5F);
        near(data.level(), 1, "레벨");
        Growth.addExperience(zombie, data, 0.5F);
        near(data.level(), 2, "레벨");
        near(data.abilities().size(), 1, "레벨업 능력 수");
        clear(zombie);
        near(zombie.getMaxHealth(), before + 1, "최대 체력");
        near(zombie.getHealth(), 5, "현재 체력");
        Growth.addExperience(zombie, data, 1610);
        near(data.level(), 25, "경험치 1620의 레벨");
        near(data.grade(), 5, "25레벨의 등급");
        clear(zombie);
        near(zombie.getMaxHealth(), (before + 24) * Math.pow(1.5, 5), "5번 승급한 체력");
        check(zombie.getItemBySlot(EquipmentSlot.HEAD).is(Items.NETHERITE_HELMET), "승급 장비");
        check(zombie.getItemBySlot(EquipmentSlot.HEAD).isEnchanted(), "5등급 승급은 마법부여");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void highBornPromotesLater(GameTestHelper helper) {
        Zombie zombie = spawn(helper, 3);
        ZombieData data = ZombieData.get(zombie);
        for (int i = 1; i < 19; i++) Growth.levelUp(zombie, data);
        near(data.grade(), 3, "19레벨 등급");
        Growth.levelUp(zombie, data);
        near(data.grade(), 4, "20레벨 등급");
        near(data.promotions(), 1, "승급 횟수");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void healthAboveGameLimit(GameTestHelper helper) {
        Zombie zombie = plain(helper, 0);
        ZombieData data = ZombieData.get(zombie);
        double birth = data.birthHealth();
        zombie.setHealth(10);
        give(zombie, Abilities.MAX_HEALTH, (int) ((2048 - birth) / 5));
        double wanted = birth + 5 * (int) ((2048 - birth) / 5);
        near(zombie.getMaxHealth(), 1024, "실제 최대 체력");
        near(zombie.getMaxHealth() * data.healthScale(), wanted, "보여 줄 최대 체력");
        near(zombie.getHealth() * data.healthScale(), 10, "보여 줄 현재 체력");
        zombie.heal(20);
        near(zombie.getHealth() * data.healthScale(), 30, "회복도 비율대로");
        zombie.hurt(zombie.damageSources().fellOutOfWorld(), 6);
        near(zombie.getHealth() * data.healthScale(), 24, "피해도 비율대로");
        give(zombie, Abilities.MAX_HEALTH, 0);
        near(zombie.getMaxHealth(), birth, "능력을 지우면 원래대로");
        near(zombie.getHealth(), Math.min(24, birth), "현재 체력은 그대로");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void hitsGiveExperienceAndEffects(GameTestHelper helper) {
        Zombie zombie = plain(helper, 0);
        give(zombie, Abilities.VENOM, 2);
        give(zombie, Abilities.BLAZING, 1);
        LivingEntity victim = helper.spawn(EntityType.IRON_GOLEM, new BlockPos(1, 2, 1));
        float before = victim.getHealth();
        zombie.doHurtTarget(victim);
        float dealt = before - victim.getHealth();
        check(dealt > 0, "피해가 들어가야 함");
        near(ZombieData.get(zombie).experience(), dealt, "경험치는 준 피해만큼");
        check(victim.isOnFire(), "화염");
        LivingEntity villager = helper.spawn(EntityType.VILLAGER, new BlockPos(1, 2, 3));
        zombie.doHurtTarget(villager);
        near(villager.getEffect(MobEffects.POISON).getDuration(), 100, "독니 2레벨 지속 시간");
        float now = ZombieData.get(zombie).experience();
        LivingEntity skeleton = helper.spawn(EntityType.SKELETON, new BlockPos(5, 2, 5));
        zombie.doHurtTarget(skeleton);
        near(ZombieData.get(zombie).experience(), now, "적대적 몹은 경험치 없음");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void statAbilities(GameTestHelper helper) {
        Zombie zombie = plain(helper, 0);
        double speed = zombie.getAttributeValue(Attributes.MOVEMENT_SPEED);
        double base = zombie.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
        double attack = zombie.getAttributeValue(Attributes.ATTACK_DAMAGE);
        double armor = zombie.getAttributeValue(Attributes.ARMOR);
        double health = zombie.getMaxHealth();
        give(zombie, Abilities.SWIFT, 3);
        near(zombie.getAttributeValue(Attributes.MOVEMENT_SPEED) - speed, base * 0.3, "재빠른 3");
        give(zombie, Abilities.SWIFT, 5);
        give(zombie, Abilities.LIGHT, 5);
        near(zombie.getAttributeValue(Attributes.MOVEMENT_SPEED) - speed, base, "속도 합계 상한 +100%");
        near(zombie.getMaxHealth(), health / 2, "가벼운은 체력 절반");
        give(zombie, Abilities.ATTACK, 4);
        near(zombie.getAttributeValue(Attributes.ATTACK_DAMAGE) - attack, 4, "공격력 4");
        give(zombie, Abilities.TOUGH, 5);
        near(zombie.getAttributeValue(Attributes.ARMOR) - armor, 10, "단단한 5");
        give(zombie, Abilities.HEAVY, 5);
        near(zombie.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 1, "묵직한 5");
        check(!Abilities.HEAVY.canDraw(zombie, ZombieData.get(zombie)), "5레벨은 뽑기에서 빠짐");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void persistentHeals(GameTestHelper helper) {
        Zombie with = plain(helper, 0);
        Zombie without = plain(helper, 0);
        give(with, Abilities.PERSISTENT, 5);
        with.setHealth(5);
        without.setHealth(5);
        helper.runAfterDelay(41, () -> {
            check(with.getHealth() >= 11 - 0.01, "2초에 6 회복: " + with.getHealth());
            near(without.getHealth(), 5, "능력이 없으면 회복 안 함");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void infection(GameTestHelper helper) {
        Zombie zombie = plain(helper, 0);
        give(zombie, Abilities.INFECTIOUS, 5);
        LivingEntity villager = helper.spawn(EntityType.VILLAGER, new BlockPos(1, 2, 1));
        villager.setHealth(1);
        zombie.doHurtTarget(villager);
        helper.runAfterDelay(3, () -> {
            var found = helper.getLevel().getEntitiesOfClass(ZombieVillager.class, area(helper));
            near(found.size(), 1, "좀비 주민 수");
            near(ZombieData.ready(found.get(0)).grade(), 2, "새 좀비 등급");
            check(villager.isRemoved(), "주민은 사라져야 함");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void drowningKeepsData(GameTestHelper helper) throws Exception {
        Zombie zombie = plain(helper, 3);
        ZombieData data = ZombieData.get(zombie);
        for (int i = 0; i < 5; i++) Growth.levelUp(zombie, data);
        double max = zombie.getMaxHealth();
        zombie.setHealth((float) max / 2);
        var method = Zombie.class.getDeclaredMethod("doUnderWaterConversion");
        method.setAccessible(true);
        method.invoke(zombie);
        helper.runAfterDelay(2, () -> {
            var found = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Drowned.class, area(helper));
            near(found.size(), 1, "드라운드 수");
            near(ZombieData.ready(found.get(0)).level(), 6, "레벨");
            near(found.get(0).getMaxHealth(), max, "최대 체력");
            check(Gear.isGear(found.get(0).getItemBySlot(EquipmentSlot.HEAD)), "장비");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void saveAndLoad(GameTestHelper helper) {
        Zombie zombie = spawn(helper, 5);
        for (int i = 0; i < 12; i++) Growth.levelUp(zombie, ZombieData.get(zombie));
        zombie.setHealth(zombie.getMaxHealth() - 1);
        CompoundTag tag = new CompoundTag();
        zombie.saveWithoutId(tag);
        Zombie loaded = EntityType.ZOMBIE.create(helper.getLevel());
        loaded.load(tag);
        check(ZombieData.get(loaded).save().equals(ZombieData.get(zombie).save()), "저장한 정보가 같아야 함");
        near(loaded.getHealth(), zombie.getHealth(), "불러온 체력");
        near(loaded.getMaxHealth(), zombie.getMaxHealth(), "불러온 최대 체력");
        zombie.discard();
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void keepsTwentyHighest(GameTestHelper helper) {
        KeptZombies ranking = new KeptZombies();
        UUID[] ids = new UUID[25];
        for (int i = 0; i < 25; i++) ranking.put(ids[i] = UUID.randomUUID(), 10 + i, 2);
        check(!ranking.isKept(ids[4]) && ranking.isKept(ids[5]), "레벨 높은 순서로 20마리");
        ranking.put(ids[0], 99, 2);
        check(ranking.isKept(ids[0]) && !ranking.isKept(ids[5]), "레벨이 오르면 다시 정렬");
        ranking.remove(ids[24]);
        check(ranking.isKept(ids[5]), "빈자리는 다음 순위가 채움");

        Zombie zombie = spawn(helper, 0);
        ZombieData data = ZombieData.get(zombie);
        for (int i = 1; i < 9; i++) Growth.levelUp(zombie, data);
        check(ForgeEventFactory.canEntityDespawn(zombie, helper.getLevel()) == Event.Result.DEFAULT, "9레벨은 원래대로 사라짐");
        for (int i = 0; i < 90; i++) Growth.levelUp(zombie, data);
        check(ForgeEventFactory.canEntityDespawn(zombie, helper.getLevel()) == Event.Result.DENY, "순위 안이면 안 사라짐");
        zombie.discard();
        check(!KeptZombies.get(helper.getLevel().getServer()).isKept(zombie.getUUID()), "없어지면 순위에서 빠짐");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void rewards(GameTestHelper helper) {
        Zombie zombie = plain(helper, 5);
        // 도발이 주변에 피해를 줘서 레벨업하는 일을 막는다.
        ZombieData.get(zombie).setGear(java.util.Map.of());
        Player player = helper.makeMockPlayer();
        zombie.hurt(player.damageSources().playerAttack(player), 10000);
        helper.runAfterDelay(25, () -> {
            // 같은 값의 구슬은 하나로 합쳐지므로 개수도 센다.
            int total = helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, area(helper)).stream()
                    .mapToInt(orb -> orb.getValue() * orb.saveWithoutId(new CompoundTag()).getInt("Count")).sum();
            near(total, 32, "5등급 1레벨 경험치");
            check(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area(helper)).stream()
                    .noneMatch(item -> Gear.isGear(item.getItem())), "장비는 떨어지지 않음");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "day", timeoutTicks = 400)
    public static void sunlight(GameTestHelper helper) {
        helper.getLevel().setDayTime(6000);
        Zombie low = plain(helper, 0);
        Zombie high = plain(helper, 0);
        for (int i = 0; i < 4; i++) Growth.levelUp(high, ZombieData.get(high));
        high.setItemSlot(EquipmentSlot.HEAD, net.minecraft.world.item.ItemStack.EMPTY);
        // 다른 시험에서 남은 골렘이 공격하지 못하고 산에도 묻히지 않게 높은 곳에 띄운다.
        for (Zombie zombie : new Zombie[]{low, high}) {
            zombie.setNoGravity(true);
            zombie.setPos(zombie.getX(), 200, zombie.getZ());
        }
        helper.runAfterDelay(300, () -> {
            check(!low.isAlive() || low.isOnFire(), "0등급 1레벨은 낮에 탐");
            check(high.isAlive() && !high.isOnFire(), "5레벨은 안 탐");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void giantBodyIsHitWhereItIsSeen(GameTestHelper helper) {
        Zombie zombie = plain(helper, 0);
        double birth = zombie.getMaxHealth();
        give(zombie, MidAbilities.GIANT, 5);
        near(zombie.getMaxHealth(), birth * 3.5, "거대한 5 체력");
        check(!Abilities.LIGHT.canDraw(zombie, ZombieData.get(zombie)), "거대한과 가벼운은 함께 안 붙음");
        near(zombie.getBbHeight(), 1.95, "이동 크기는 그대로");
        zombie.setBaby(false);
        // 원래 키(1.95)보다 높고 커진 키(2.92)보다 낮은 곳
        double y = zombie.getY() + 2.6;
        Player player = helper.makeMockPlayer();
        Vec3 from = new Vec3(zombie.getX() - 3, y, zombie.getZ());
        Vec3 to = new Vec3(zombie.getX() + 3, y, zombie.getZ());
        AABB narrow = new AABB(from, to);
        check(ProjectileUtil.getEntityHitResult(player, from, to, narrow, entity -> entity == zombie, 100) != null, "검의 조준");
        check(ProjectileUtil.getEntityHitResult(helper.getLevel(), player, from, to, narrow, entity -> entity == zombie) != null, "화살");
        give(zombie, MidAbilities.GIANT, 0);
        check(ProjectileUtil.getEntityHitResult(helper.getLevel(), player, from, to, narrow, entity -> entity == zombie) == null, "작아지면 안 맞음");

        give(zombie, MidAbilities.GIANT, 5);
        Arrow arrow = new Arrow(helper.getLevel(), from.x, from.y, from.z);
        arrow.shoot(1, 0, 0, 2, 0);
        helper.getLevel().addFreshEntity(arrow);
        float health = zombie.getHealth();
        helper.runAfterDelay(6, () -> {
            check(zombie.getHealth() < health, "실제 화살이 머리에 맞아야 함");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, timeoutTicks = 300)
    public static void barrierFromOverheal(GameTestHelper helper) {
        Zombie zombie = plain(helper, 0);
        ZombieData data = ZombieData.get(zombie);
        check(!MidAbilities.BARRIER.canDraw(zombie, data), "회복 능력이 없으면 안 뽑힘");
        give(zombie, MidAbilities.VAMPIRIC, 5);
        check(MidAbilities.BARRIER.canDraw(zombie, data), "흡혈이 있으면 뽑힘");
        give(zombie, MidAbilities.VAMPIRIC, 0);
        for (Ability healing : new Ability[]{SpecialAbilities.SOUL_HARVEST, SpecialAbilities.SHARING}) {
            give(zombie, healing, 1);
            check(MidAbilities.BARRIER.canDraw(zombie, data), healing.id + "이 있어도 뽑힘");
            give(zombie, healing, 0);
        }
        give(zombie, MidAbilities.BARRIER, 1);
        zombie.setHealth(zombie.getMaxHealth() - 1);
        Healing.healSelf(zombie, data, 2);
        near(zombie.getHealth(), zombie.getMaxHealth(), "먼저 체력");
        near(data.barrier(), 1, "남는 회복은 방어막");
        Healing.healSelf(zombie, data, 100);
        near(data.barrier(), zombie.getMaxHealth() * 0.1, "방어막 상한");
        float full = data.barrier();
        zombie.hurt(zombie.damageSources().fellOutOfWorld(), full + 1);
        near(zombie.getHealth(), zombie.getMaxHealth() - 1, "방어막이 먼저 깎임");
        near(data.barrier(), 0, "남은 방어막");
        Healing.healSelf(zombie, data, 2);
        helper.runAfterDelay(80, () -> check(data.barrier() > 0, "4초 뒤에는 남아 있음"));
        helper.runAfterDelay(225, () -> {
            near(data.barrier(), 0, "10초 뒤 사라짐");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void biggestBodyIsHitAtTheTop(GameTestHelper helper) {
        Zombie zombie = plain(helper, 0);
        zombie.setBaby(false);
        ZombieData data = ZombieData.get(zombie);
        give(zombie, MidAbilities.GIANT, 5);
        give(zombie, MythicAbilities.TITAN, 9);
        double height = BodySize.hitBox(zombie).getYsize();
        check(height - zombie.getBbHeight() < BodySize.MAX_GROWTH, "가장 커진 키 " + height);
        Player player = helper.makeMockPlayer();
        Vec3 from = new Vec3(zombie.getX() - 3, zombie.getY() + height - 0.1, zombie.getZ());
        Vec3 to = from.add(6, 0, 0);
        check(ProjectileUtil.getEntityHitResult(player, from, to, new AABB(from, to), entity -> entity == zombie, 100) != null, "머리 꼭대기");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void midHits(GameTestHelper helper) {
        Zombie zombie = plain(helper, 0);
        LivingEntity golem = helper.spawn(EntityType.IRON_GOLEM, new BlockPos(1, 2, 1));
        zombie.doHurtTarget(golem);
        float normal = golem.getMaxHealth() - golem.getHealth();
        golem.invulnerableTime = 0;
        golem.setHealth(golem.getMaxHealth());
        give(zombie, MidAbilities.WRECKER, 5);
        give(zombie, MidAbilities.FROST, 5);
        give(zombie, MidAbilities.CURSED, 1);
        give(zombie, MidAbilities.VAMPIRIC, 5);
        zombie.setHealth(5);
        zombie.doHurtTarget(golem);
        float dealt = golem.getMaxHealth() - golem.getHealth();
        near(dealt, normal * 2.5, "파괴자 5는 2.5배");
        near(zombie.getHealth(), 5 + dealt / 2, "흡혈하는 5는 절반");
        near(golem.getEffect(MobEffects.MOVEMENT_SLOWDOWN).getAmplifier(), 2, "서리 5 감속");
        check(golem.hasEffect(MobEffects.WEAKNESS) || golem.hasEffect(MobEffects.WITHER), "저주받은");
        LivingEntity villager = helper.spawn(EntityType.VILLAGER, new BlockPos(5, 2, 5));
        zombie.doHurtTarget(villager);
        check(villager.isFullyFrozen(), "서리 5는 한 대에 완전히 얼음");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void lastStandTurnsOnAndOff(GameTestHelper helper) {
        Zombie zombie = plain(helper, 0);
        double attack = zombie.getAttributeValue(Attributes.ATTACK_DAMAGE);
        double base = zombie.getAttributeBaseValue(Attributes.ATTACK_DAMAGE);
        give(zombie, MidAbilities.LAST_STAND, 5);
        zombie.setHealth(3);
        helper.runAfterDelay(2, () -> {
            near(zombie.getAttributeValue(Attributes.ATTACK_DAMAGE), attack + base, "공격력 +100%");
            zombie.setHealth(zombie.getMaxHealth());
        });
        helper.runAfterDelay(5, () -> {
            near(zombie.getAttributeValue(Attributes.ATTACK_DAMAGE), attack, "회복하면 풀림");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void guardianAndThorns(GameTestHelper helper) {
        Zombie zombie = plain(helper, 0);
        Zombie guard = plain(helper, 0);
        Zombie weaker = plain(helper, 0);
        zombie.getAttribute(Attributes.ARMOR).setBaseValue(0);
        give(guard, MidAbilities.GUARDIAN, 5);
        give(weaker, MidAbilities.GUARDIAN, 1);
        give(zombie, MidAbilities.THORNS, 5);
        LivingEntity golem = helper.spawn(EntityType.IRON_GOLEM, new BlockPos(1, 2, 1));
        zombie.hurt(golem.damageSources().mobAttack(golem), 10);
        near(zombie.getMaxHealth() - zombie.getHealth(), 7, "가장 높은 수호자 하나만 -30%");
        near(golem.getMaxHealth() - golem.getHealth(), 3.5, "가시 5는 절반 반사");
        helper.succeed();
    }

    /** 가시 반사 피해로 레벨업해도 오류가 없어야 한다. */
    @GameTest(template = FLOOR)
    public static void levelUpFromThorns(GameTestHelper helper) {
        Zombie zombie = plain(helper, 0);
        give(zombie, MidAbilities.THORNS, 5);
        give(zombie, MidAbilities.TRIDENT_REVENGE, 5);
        ZombieData.get(zombie).setExperience(9.9F);
        LivingEntity golem = helper.spawn(EntityType.IRON_GOLEM, new BlockPos(1, 2, 1));
        zombie.hurt(golem.damageSources().mobAttack(golem), 5);
        near(ZombieData.get(zombie).level(), 2, "레벨");
        helper.succeed();
    }

    @GameTest(template = FLOOR, batch = "explosion")
    public static void explosionSparesAllies(GameTestHelper helper) {
        Zombie zombie = plain(helper, 0);
        Zombie ally = plain(helper, 0);
        LivingEntity golem = helper.spawn(EntityType.IRON_GOLEM, new BlockPos(3, 2, 2));
        ((net.minecraft.world.entity.Mob) golem).setNoAi(true);
        give(zombie, MidAbilities.EXPLOSIVE, 5);
        zombie.hurt(zombie.damageSources().fellOutOfWorld(), 10000);
        near(golem.getHealth(), golem.getMaxHealth(), "0.5초 전에는 안 터짐");
        helper.runAfterDelay(14, () -> {
            check(golem.getHealth() < golem.getMaxHealth(), "적은 다침");
            near(ally.getHealth(), ally.getMaxHealth(), "같은 편은 안 다침");
            helper.assertBlockPresent(Blocks.STONE, new BlockPos(3, 2, 3).below());
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_revenge", timeoutTicks = 400)
    public static void revenge(GameTestHelper helper) {
        Zombie zombie = plain(helper, 0);
        LivingEntity golem = helper.spawn(EntityType.IRON_GOLEM, new BlockPos(0, 2, 0));
        ((net.minecraft.world.entity.Mob) golem).setNoAi(true);
        Revenge.throwTridents(zombie, golem, 1);
        Revenge.releaseBees(zombie, golem, 3, true);
        Revenge.releaseBees(zombie, golem, 3, true);
        var bees = helper.getLevel().getEntitiesOfClass(Bee.class, area(helper));
        near(bees.size(), 5, "벌은 5마리까지");
        bees.forEach(bee -> bee.setNoAi(true));
        helper.runAfterDelay(20, () -> {
            near(golem.getMaxHealth() - golem.getHealth(), 5, "삼지창 피해");
            near(zombie.getHealth(), zombie.getMaxHealth(), "던진 좀비는 안 다침");
            LivingEntity villager = helper.spawn(EntityType.VILLAGER, new BlockPos(1, 2, 1));
            ((net.minecraft.world.entity.Mob) villager).setNoAi(true);
            Revenge.throwPotions(zombie, villager, 1, 3);
            helper.runAfterDelay(30, () -> {
                check(!villager.getActiveEffects().isEmpty(), "물약 효과");
                check(zombie.getActiveEffects().isEmpty(), "같은 편은 물약 효과 없음");
            });
        });
        helper.runAfterDelay(310, () -> {
            check(helper.getLevel().getEntitiesOfClass(Bee.class, area(helper)).isEmpty(), "벌은 15초 뒤 사라짐");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void killsRaiseMaxHealth(GameTestHelper helper) {
        Zombie zombie = plain(helper, 0);
        ZombieData data = ZombieData.get(zombie);
        double before = zombie.getMaxHealth();
        give(zombie, MidAbilities.GLUTTONY, 5);
        give(zombie, MidAbilities.SOUL_SIPHON, 1);
        zombie.setHealth(5);
        LivingEntity cow = helper.spawn(EntityType.COW, new BlockPos(1, 2, 1));
        cow.setHealth(0.1F);
        zombie.doHurtTarget(cow);
        near(zombie.getMaxHealth(), before, "가축은 안 셈");
        LivingEntity villager = helper.spawn(EntityType.VILLAGER, new BlockPos(1, 2, 1));
        villager.setHealth(0.1F);
        zombie.doHurtTarget(villager);
        near(zombie.getMaxHealth(), before + 5 + 4, "주민 하나");
        near(zombie.getHealth(), 5, "회복은 안 함");
        data.absorbHealth(10000);
        near(data.absorbedHealth(), before * 3, "처음 체력의 3배까지");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void auraHealsOthersOnce(GameTestHelper helper) {
        Zombie hurt = plain(helper, 0);
        Zombie healer = plain(helper, 0);
        Zombie weaker = plain(helper, 0);
        give(healer, MidAbilities.MENDING_AURA, 5);
        give(weaker, MidAbilities.MENDING_AURA, 1);
        hurt.setHealth(5);
        healer.setHealth(5);
        helper.runAfterDelay(41, () -> {
            check(hurt.getHealth() >= 6.9 && hurt.getHealth() <= 9.1, "초당 2만 회복: " + hurt.getHealth());
            check(healer.getHealth() < 7, "자신은 약한 오라만 받음: " + healer.getHealth());
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void leapsOverWall(GameTestHelper helper) {
        for (int z = 0; z < 7; z++) for (int y = 2; y <= 3; y++) helper.setBlock(new BlockPos(3, y, z), Blocks.STONE);
        Zombie zombie = plain(helper, 0);
        BlockPos start = helper.absolutePos(new BlockPos(1, 2, 3));
        zombie.moveTo(start.getX() + 0.5, start.getY(), start.getZ() + 0.5);
        zombie.setNoAi(false);
        zombie.setBaby(false);
        give(zombie, MidAbilities.LEAPER, 5);
        LivingEntity golem = helper.spawn(EntityType.IRON_GOLEM, new BlockPos(5, 2, 3));
        ((net.minecraft.world.entity.Mob) golem).setNoAi(true);
        golem.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        golem.setHealth(1000);
        double wall = helper.absolutePos(new BlockPos(3, 2, 3)).getX();
        helper.onEachTick(() -> zombie.setTarget(golem));
        helper.succeedWhen(() -> check(zombie.getX() > wall + 1, "벽을 넘어야 함"));
    }

    static AABB area(GameTestHelper helper) {
        return new AABB(helper.absolutePos(MIDDLE)).inflate(4);
    }
}
