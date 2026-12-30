package levelzombies.gametest;

import com.mojang.authlib.GameProfile;
import levelzombies.LevelZombies;
import levelzombies.ability.MythicAbilities;
import levelzombies.mob.Petrify;
import levelzombies.myth.AnvilRecipe;
import levelzombies.myth.BrokenWeapon;
import levelzombies.myth.God;
import levelzombies.myth.GodsAnvilEntity;
import levelzombies.myth.MedusaShield;
import levelzombies.myth.MythEvents;
import levelzombies.myth.MythGear;
import levelzombies.myth.MythItems;
import levelzombies.myth.MythWeapon;
import levelzombies.myth.Potential;
import levelzombies.myth.Revenant;
import levelzombies.myth.StarForce;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static levelzombies.gametest.HighTests.dummy;
import static levelzombies.gametest.ZombieTests.FLOOR;
import static levelzombies.gametest.ZombieTests.area;
import static levelzombies.gametest.ZombieTests.check;
import static levelzombies.gametest.ZombieTests.near;

/** 신화 무기, 생활 도구, 신들의 모루. 스킬이 옆 시험장까지 닿으므로 하나씩 따로 돌린다. */
@GameTestHolder(LevelZombies.ID)
@PrefixGameTestTemplate(false)
public class MythGearTests {
    static final BlockPos HERE = new BlockPos(3, 2, 1);
    static final BlockPos THERE = new BlockPos(3, 2, 5);

    static final class Tester extends FakePlayer {
        private Tester(ServerLevel level) {
            super(level, new GameProfile(UUID.randomUUID(), "tester"));
        }

        /** FakePlayer는 늘 원점에 있다고 답한다. */
        @Override
        public Vec3 position() {
            return new Vec3(getX(), getY(), getZ());
        }

        @Override
        public BlockPos blockPosition() {
            return BlockPos.containing(getX(), getY(), getZ());
        }

        /** 접속한 곳이 없어서 원래 것은 아무 일도 안 한다. */
        @Override
        public void teleportTo(double x, double y, double z) {
            setPos(x, y, z);
        }
    }

    /** 다른 것을 모두 치우고, 그 아이템을 든 채 남쪽(+Z)을 보는 플레이어 */
    static Tester join(GameTestHelper helper, Item item, int level) {
        List.copyOf(helper.getLevel().players()).stream().filter(player -> player instanceof FakePlayer)
                .forEach(player -> helper.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED));
        helper.getLevel().getEntitiesOfClass(LivingEntity.class, area(helper).inflate(80), entity -> !(entity instanceof Player)).forEach(LivingEntity::discard);
        Tester player = new Tester(helper.getLevel());
        player.setGameMode(GameType.SURVIVAL);
        Vec3 place = Vec3.atBottomCenterOf(helper.absolutePos(HERE));
        player.moveTo(place.x, place.y, place.z, 0, 0);
        player.setOnGround(true);
        ItemStack stack = new ItemStack(item);
        MythGear.setLevel(stack, level);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        helper.getLevel().addNewPlayer(player);
        return player;
    }

    /** 좀비는 무작위 갑옷과 능력으로 피해를 줄이므로 다른 적을 세운다. */
    static LivingEntity foe(GameTestHelper helper, BlockPos pos) {
        return dummy(helper, EntityType.VINDICATOR, pos);
    }

    static void leave(GameTestHelper helper, Tester player) {
        player.serverLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
        helper.succeed();
    }

    static void tap(Tester player) {
        ItemStack stack = player.getMainHandItem();
        stack.use(player.level(), player, InteractionHand.MAIN_HAND);
        if (player.isUsingItem()) player.releaseUsingItem();
    }

    private static void hold(Tester player) {
        ItemStack stack = player.getMainHandItem();
        stack.use(player.level(), player, InteractionHand.MAIN_HAND);
        check(player.isUsingItem(), "누르고 있음");
        stack.onUseTick(player.level(), player, stack.getUseDuration() - 20);
    }

    static float lost(LivingEntity entity) {
        return entity.getMaxHealth() - entity.getHealth();
    }

    // ---- 무기 ----

    @GameTest(template = FLOOR, batch = "levelzombies_myth_zeus", timeoutTicks = 260)
    public static void zeusSword(GameTestHelper helper) {
        Tester player = join(helper, MythItems.ZEUS_SWORD.get(), 1);
        ItemStack sword = player.getMainHandItem();
        LivingEntity near = foe(helper, THERE), side = foe(helper, THERE.east(2));
        LivingEntity cow = dummy(helper, EntityType.COW, THERE.west(2));
        sword.getItem().hurtEnemy(sword, near, player);
        sword.getItem().hurtEnemy(sword, near, player);
        near(lost(side), 0, "두 번까지는 안 튐");
        sword.getItem().hurtEnemy(sword, near, player);
        check(lost(side) > 0, "세 번째에 옆으로 튐");
        near(lost(cow), 0, "가축은 안 다침");
        check(MythGear.experience(sword) > 0, "준 피해가 경험치");
        near(MythWeapon.gauge(sword), 0, "20레벨 전에는 게이지가 안 참");
        tap(player);
        check(!player.getCooldowns().isOnCooldown(sword.getItem()), "10레벨 전에는 스킬이 없음");
        MythGear.setLevel(sword, 20);
        check(!ForgeHooks.onPlayerAttack(player, player.damageSources().lightningBolt(), 5), "번개에 안 다침");
        Vec3 before = player.position();
        float hurt = lost(near);
        tap(player);
        check(player.position().z > before.z + 3, "앞으로 순간이동 " + player.position().subtract(before));
        check(lost(near) > hurt, "지나간 길의 적이 다침");
        check(player.getCooldowns().isOnCooldown(sword.getItem()), "쿨타임");
        MythWeapon.setGauge(sword, 100);
        player.getCooldowns().removeCooldown(sword.getItem());
        float after = lost(near) + lost(side);
        hold(player);
        near(MythWeapon.gauge(sword), 0, "게이지를 다 씀");
        helper.runAfterDelay(200, () -> {
            check(lost(near) + lost(side) > after + 40, "8초 동안 벼락 " + (lost(near) + lost(side) - after));
            near(lost(cow), 0, "가축은 끝까지 안 다침");
            near(MythWeapon.gauge(sword), 0, "궁극기로는 게이지가 안 참");
            leave(helper, player);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_myth_hades", timeoutTicks = 500)
    public static void hadesScythe(GameTestHelper helper) {
        Tester player = join(helper, MythItems.HADES_SCYTHE.get(), 25);
        ItemStack scythe = player.getMainHandItem();
        for (int i = 0; i < 6; i++) {
            Zombie victim = helper.spawn(EntityType.ZOMBIE, THERE);
            victim.hurt(player.damageSources().playerAttack(player), 10000);
        }
        near(MythGear.data(scythe).getInt("Souls"), 5, "영혼은 다섯까지");
        check(ForgeHooks.onLivingDeath(player, player.damageSources().generic()), "영혼 다섯으로 죽음을 막음");
        near(MythGear.data(scythe).getInt("Souls"), 0, "막으면 다 씀");
        check(!ForgeHooks.onLivingDeath(player, player.damageSources().generic()), "두 번은 못 막음");
        LivingEntity target = foe(helper, THERE);
        MythGear.edit(scythe).putInt("Souls", 3);
        tap(player);
        near(MythGear.data(scythe).getInt("Souls"), 0, "영혼을 쏨");
        helper.runAfterDelay(30, () -> {
            check(lost(target) >= 45, "셋 다 맞음 " + lost(target));
            MythWeapon.setGauge(scythe, 100);
            player.getCooldowns().removeCooldown(scythe.getItem());
            hold(player);
        });
        float[] before = new float[1];
        helper.runAfterDelay(130, () -> {
            List<Revenant> army = helper.getLevel().getEntitiesOfClass(Revenant.class, area(helper).inflate(20));
            near(army.size(), 6, "25레벨이면 여섯");
            for (Revenant one : army) {
                check(!one.hurt(player.damageSources().playerAttack(player), 5), "주인은 못 때림");
                check(!one.canAttack(player), "주인을 안 노림");
            }
            before[0] = lost(target);
        });
        helper.runAfterDelay(240, () -> check(lost(target) > before[0], "적과 싸움"));
        helper.runAfterDelay(440, () -> {
            check(helper.getLevel().getEntitiesOfClass(Revenant.class, area(helper).inflate(40)).isEmpty(), "15초 뒤에 돌아감");
            leave(helper, player);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_myth_medusa", timeoutTicks = 300)
    public static void medusaShield(GameTestHelper helper) {
        Tester player = join(helper, MythItems.MEDUSA_SHIELD.get(), 20);
        ItemStack shield = player.getMainHandItem();
        LivingEntity foe = foe(helper, THERE);
        check(!player.canBeAffected(new MobEffectInstance(MobEffects.POISON, 100)), "독에 안 걸림");
        Petrify.gain(player, 50);
        near(Petrify.amount(player), 0, "석화에 안 걸림");
        shield.use(player.level(), player, InteractionHand.MAIN_HAND);
        check(player.isUsingItem(), "막는 중");
        for (int i = 0; i < 2; i++) ForgeHooks.onShieldBlock(player, foe.damageSources().mobAttack(foe), 5);
        check(Petrify.amount(foe) > 30 && !Petrify.isStatue(foe), "막을 때마다 굳음 " + Petrify.amount(foe));
        ForgeHooks.onShieldBlock(player, foe.damageSources().mobAttack(foe), 5);
        check(Petrify.isStatue(foe), "세 번이면 돌");
        foe.discard();

        LivingEntity watched = foe(helper, THERE), behind = foe(helper, HERE.north());
        shield.onUseTick(player.level(), player, shield.getUseDuration() - 40);
        check(MedusaShield.isGazing(shield, player.level()), "2초 막으면 눈이 뜸");
        for (int i = 0; i < 50; i++) shield.onUseTick(player.level(), player, shield.getUseDuration() - 41);
        check(Petrify.isStatue(watched), "앞의 적이 돌이 됨 " + Petrify.amount(watched));
        near(Petrify.amount(behind), 0, "뒤의 적은 그대로");
        shield.releaseUsing(player.level(), player, 100);
        check(!MedusaShield.isGazing(shield, player.level()), "그만 막으면 눈을 감음");

        MythWeapon.setGauge(shield, 100);
        shield.use(player.level(), player, InteractionHand.MAIN_HAND);
        MedusaShield.garden(player);
        near(MythWeapon.gauge(shield), 0, "게이지를 다 씀");
        helper.runAfterDelay(60, () -> {
            check(Petrify.isStatue(behind), "뱀이 감은 적이 돌이 됨");
            check(lost(behind) > 0, "뱀에게 다침");
            leave(helper, player);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_myth_level")
    public static void gearGrows(GameTestHelper helper) {
        Tester player = join(helper, MythItems.ZEUS_SWORD.get(), 1);
        ItemStack sword = player.getMainHandItem();
        float base = MythWeapon.damage(sword);
        MythGear.addExperience(player, sword, 120);
        near(MythGear.level(sword), 2, "경험치가 차면 레벨업");
        MythGear.addExperience(player, sword, 1_000_000);
        near(MythGear.level(sword), 25, "25레벨이 끝");
        check(MythWeapon.damage(sword) > base && MythWeapon.damage(sword) <= 24, "공격력은 조금만 " + MythWeapon.damage(sword));
        check(MythGear.modelName(sword).endsWith("_25"), "각성한 모습");
        check(!sword.isDamageableItem() && !sword.isEnchantable(), "내구도와 마법부여가 없음");
        leave(helper, player);
    }

    // ---- 생활 도구 ----

    @GameTest(template = FLOOR, batch = "levelzombies_myth_sickle", timeoutTicks = 200)
    public static void panSickle(GameTestHelper helper) {
        Tester player = join(helper, MythItems.PAN_SICKLE.get(), 25);
        ItemStack sickle = player.getMainHandItem();
        LivingEntity foe = foe(helper, THERE);
        tap(player);
        check(player.getCooldowns().isOnCooldown(sickle.getItem()), "쿨타임");
        player.getCooldowns().removeCooldown(sickle.getItem());
        helper.runAfterDelay(55, () -> {
            tap(player);
            near(helper.getLevel().getEntitiesOfClass(Animal.class, area(helper).inflate(16)).size(), 6, "여섯 마리, 쿨타임은 아이템에도 남음");
        });
        helper.runAfterDelay(150, () -> {
            check(lost(foe) > 0, "함께 싸움");
            leave(helper, player);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_myth_flowers", timeoutTicks = 200)
    public static void persephoneStaff(GameTestHelper helper) {
        Tester player = join(helper, MythItems.PERSEPHONE_STAFF.get(), 25);
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 6, 1, 6)) helper.setBlock(pos, Blocks.GRASS_BLOCK);
        helper.setBlock(new BlockPos(5, 2, 5), Blocks.STONE);
        player.setHealth(5);
        tap(player);
        helper.runAfterDelay(100, () -> {
            int flowers = 0;
            for (BlockPos pos : BlockPos.betweenClosed(0, 2, 0, 6, 2, 6)) if (helper.getBlockState(pos).getBlock() instanceof FlowerBlock) flowers++;
            check(flowers >= 5, "꽃이 핌 " + flowers);
            helper.assertBlockPresent(Blocks.STONE, new BlockPos(5, 2, 5));
            check(player.getHealth() > 5, "25레벨이면 회복");
            leave(helper, player);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_myth_crops", timeoutTicks = 200)
    public static void demeterStaff(GameTestHelper helper) {
        Tester player = join(helper, MythItems.DEMETER_STAFF.get(), 1);
        ItemStack staff = player.getMainHandItem();
        tap(player);
        check(!player.getCooldowns().isOnCooldown(staff.getItem()), "작물이 없으면 쿨타임도 없음");
        BlockPos crop = HERE.south(2);
        helper.setBlock(crop.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
        // 어두우면 작물이 뽑힌다.
        helper.setBlock(crop.east(), Blocks.GLOWSTONE);
        helper.setBlock(crop, Blocks.WHEAT);
        tap(player);
        helper.runAfterDelay(60, () -> {
            check(((CropBlock) Blocks.WHEAT).isMaxAge(helper.getBlockState(crop)), "다 익음");
            MythGear.setLevel(staff, 20);
            MythGear.edit(staff).putLong("Ready", 0);
            player.getCooldowns().removeCooldown(staff.getItem());
            tap(player);
        });
        helper.runAfterDelay(150, () -> {
            check(helper.getBlockState(crop).is(Blocks.WHEAT) && helper.getBlockState(crop).getValue(CropBlock.AGE) == 0, "거두고 다시 심음");
            check(player.getInventory().countItem(Items.WHEAT) >= 1, "수확물을 받음");
            leave(helper, player);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_myth_cup")
    public static void dionysusCup(GameTestHelper helper) {
        Tester player = join(helper, MythItems.DIONYSUS_CUP.get(), 1);
        ItemStack cup = player.getMainHandItem();
        cup.finishUsingItem(player.level(), player);
        near(player.getActiveEffects().size(), 1, "1레벨은 하나");
        near(player.getActiveEffects().iterator().next().getAmplifier(), 0, "1단계");
        player.removeAllEffects();
        MythGear.setLevel(cup, 25);
        cup.finishUsingItem(player.level(), player);
        near(player.getActiveEffects().size(), 4, "25레벨은 넷");
        near(player.getActiveEffects().iterator().next().getDuration(), 3600, "3분");
        check(player.getMainHandItem().is(cup.getItem()), "잔은 안 없어짐");
        leave(helper, player);
    }

    // ---- 재료와 모루 ----

    @GameTest(template = FLOOR, batch = "levelzombies_myth_drops")
    public static void zeusZombieDropsFragment(GameTestHelper helper) {
        Tester player = join(helper, Items.STICK, 1);
        Zombie zombie = ZombieTests.plain(helper, 5);
        ZombieTests.give(zombie, MythicAbilities.ZEUS, 1);
        // 가짜 플레이어가 잡은 것은 보상이 없어서 사건만 만들어 본다.
        List<ItemEntity> drops = new ArrayList<>();
        Revenant ally = MythItems.REVENANT.get().create(helper.getLevel());
        check(!MythEvents.isKilledByPlayer(ally.damageSources().mobAttack(ally)), "주인 없는 저승 좀비는 보상이 없음");
        check(!MythEvents.isKilledByPlayer(player.damageSources().playerAttack(player)), "가짜 플레이어는 보상이 없음");
        MythEvents.addDrops(zombie, drops, 0);
        check(drops.stream().anyMatch(drop -> drop.getItem().is(MythItems.fragment(God.ZEUS))), "제우스의 조각");
        check(drops.stream().anyMatch(drop -> drop.getItem().is(MythItems.ESSENCE.get())), "5등급은 정수도");
        leave(helper, player);
    }

    @GameTest(template = FLOOR, batch = "levelzombies_myth_anvil", timeoutTicks = 200)
    public static void anvilMakesGear(GameTestHelper helper) {
        Tester player = join(helper, Items.AIR, 1);
        BlockPos place = HERE.south(2);
        helper.setBlock(place, MythItems.GODS_ANVIL.get());
        GodsAnvilEntity anvil = (GodsAnvilEntity) helper.getBlockEntity(place);
        player.getInventory().add(new ItemStack(MythItems.fragment(God.ZEUS), 9));
        player.getInventory().add(new ItemStack(MythItems.ESSENCE.get(), 10));
        anvil.craft(player, AnvilRecipe.ZEUS_SWORD);
        check(anvil.work() == GodsAnvilEntity.Work.NONE, "조각이 모자라면 안 만듦");
        near(player.getInventory().countItem(MythItems.ESSENCE.get()), 10, "모자라면 재료를 안 가져감");
        player.getInventory().add(new ItemStack(MythItems.fragment(God.ZEUS), 1));
        anvil.craft(player, AnvilRecipe.ZEUS_SWORD);
        near(player.getInventory().countItem(MythItems.fragment(God.ZEUS)), 0, "조각 열 개");
        near(player.getInventory().countItem(MythItems.ESSENCE.get()), 5, "정수 다섯 개");
        helper.runAfterDelay(80, () -> {
            near(player.getInventory().countItem(MythItems.ZEUS_SWORD.get()), 1, "검을 받음");
            player.getInventory().add(new ItemStack(MythItems.fragment(God.NYX), 2));
            player.getInventory().add(new ItemStack(MythItems.fragment(God.MIDAS), 3));
            anvil.craft(player, AnvilRecipe.PAN_SICKLE);
            check(anvil.work() == GodsAnvilEntity.Work.CRAFT, "도구는 조각을 섞어 씀");
            helper.destroyBlock(place);
            near(player.getInventory().countItem(MythItems.PAN_SICKLE.get()), 1, "도중에 부서져도 받음");
            leave(helper, player);
        });
    }

    /** 그 별에서 주사위를 바꿔 가며 붙여 본 결과의 백분율 */
    private static int[] tryAll(ItemStack stack, int stars) {
        int[] counts = new int[StarForce.Result.values().length];
        for (int dice = 0; dice < 100; dice++) {
            ItemStack copy = stack.copy();
            MythGear.edit(copy).putInt("Stars", stars);
            counts[StarForce.tryStar(copy, dice).ordinal()]++;
        }
        return counts;
    }

    @GameTest(template = FLOOR, batch = "levelzombies_myth_stars")
    public static void starForce(GameTestHelper helper) {
        ItemStack sword = new ItemStack(MythItems.ZEUS_SWORD.get()), cup = new ItemStack(MythItems.DIONYSUS_CUP.get());
        check(Arrays.equals(tryAll(sword, 0), new int[]{95, 5, 0, 0, 0}), "1성은 95%, 실패해도 그대로");
        check(Arrays.equals(tryAll(sword, 5), new int[]{70, 0, 30, 0, 0}), "6성부터 내려감");
        check(Arrays.equals(tryAll(sword, 14), new int[]{30, 0, 65, 5, 0}), "11성부터 5% 파괴");
        check(Arrays.equals(tryAll(sword, 10), new int[]{45, 50, 0, 5, 0}), "10성 아래로는 안 내려감");
        check(Arrays.equals(tryAll(cup, 14), new int[]{30, 0, 70, 0, 0}), "도구는 안 부서짐");
        MythGear.edit(sword).putInt("Fails", 2);
        check(Arrays.equals(tryAll(sword, 14), new int[]{100, 0, 0, 0, 0}), "두 번 실패하면 반드시 성공");

        float plain = MythWeapon.damage(sword);
        MythGear.edit(sword).putInt("Stars", 15);
        near(MythWeapon.damage(sword), plain + 6, "별 하나에 공격력 0.4");
        MythGear.setLevel(sword, 25);
        for (int i = 0; i < 400; i++) {
            Potential.roll(sword, helper.getLevel().random);
            near(Potential.lines(sword).size(), 3, "세 줄");
            check(MythWeapon.damage(sword) <= 24, "공격력은 네더라이트의 세 배까지");
            check(Potential.sum(sword, Potential.Option.FREE) == 0, "무기에 도구 옵션이 안 나옴");
            Potential.roll(cup, helper.getLevel().random);
            check(Potential.sum(cup, Potential.Option.ATTACK) == 0 && Potential.sum(cup, Potential.Option.HARVEST) == 0, "잔에 맞는 옵션만");
        }
        check(Potential.tier(sword) == Potential.Tier.LEGEND, "많이 돌리면 레전드리");
        helper.succeed();
    }

    @GameTest(template = FLOOR, batch = "levelzombies_myth_upgrade", timeoutTicks = 500)
    public static void anvilUpgrades(GameTestHelper helper) {
        Tester player = join(helper, MythItems.HADES_SCYTHE.get(), 12);
        BlockPos place = HERE.south(2);
        helper.setBlock(place, MythItems.GODS_ANVIL.get());
        GodsAnvilEntity anvil = (GodsAnvilEntity) helper.getBlockEntity(place);
        int slot = player.getInventory().selected;
        player.getInventory().add(new ItemStack(MythItems.ESSENCE.get(), 11));
        player.getInventory().add(new ItemStack(MythItems.CUBE.get(), 1));
        // 두 번 실패한 뒤라 반드시 성공한다.
        MythGear.edit(player.getMainHandItem()).putInt("Stars", 10);
        MythGear.edit(player.getMainHandItem()).putInt("Fails", 2);
        anvil.star(player, slot);
        check(player.getInventory().getItem(slot).isEmpty(), "모루에 올라감");
        near(player.getInventory().countItem(MythItems.ESSENCE.get()), 0, "11성에는 정수 열한 개");
        anvil.cube(player, slot);
        near(player.getInventory().countItem(MythItems.CUBE.get()), 1, "일하는 중에는 큐브를 안 씀");
        helper.runAfterDelay(90, () -> {
            near(StarForce.stars(player.getInventory().getItem(slot)), 11, "쓰던 칸으로 돌아옴");
            anvil.star(player, slot);
            check(anvil.work() == GodsAnvilEntity.Work.NONE, "정수가 없으면 안 함");
            anvil.cube(player, slot);
            near(player.getInventory().countItem(MythItems.CUBE.get()), 0, "큐브 하나를 씀");
        });
        helper.runAfterDelay(180, () -> {
            ItemStack scythe = player.getInventory().getItem(slot);
            check(Potential.tier(scythe) == Potential.Tier.RARE, "처음은 레어");
            player.getInventory().setItem(slot, BrokenWeapon.of(scythe));
            anvil.repair(player, slot);
            check(anvil.work() == GodsAnvilEntity.Work.NONE, "조각이 없으면 못 고침");
            player.getInventory().add(new ItemStack(MythItems.fragment(God.HADES), 5));
            anvil.repair(player, slot);
            near(player.getInventory().countItem(MythItems.fragment(God.HADES)), 0, "조각 다섯 개");
        });
        helper.runAfterDelay(270, () -> {
            ItemStack scythe = player.getInventory().getItem(slot);
            check(scythe.is(MythItems.HADES_SCYTHE.get()), "고쳐짐");
            check(MythGear.level(scythe) == 12 && Potential.lines(scythe).size() == 3, "레벨과 잠재능력은 그대로");
            near(StarForce.stars(scythe), 0, "별은 0성부터");
            leave(helper, player);
        });
    }
}
