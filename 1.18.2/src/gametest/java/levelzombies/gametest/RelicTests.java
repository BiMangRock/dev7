package levelzombies.gametest;

import levelzombies.LevelZombies;
import levelzombies.data.Kind;
import levelzombies.data.ZombieData;
import levelzombies.lord.DeadLord;
import levelzombies.lord.Lords;
import levelzombies.lord.Mutant;
import levelzombies.mob.Petrify;
import levelzombies.myth.MythConfig;
import levelzombies.myth.MythGear;
import levelzombies.myth.MythItems;
import levelzombies.net.RelicAction;
import levelzombies.relic.Breed;
import levelzombies.relic.Captive;
import levelzombies.relic.Crown;
import levelzombies.relic.Follower;
import levelzombies.relic.Friend;
import levelzombies.relic.JackClone;
import levelzombies.relic.JackMask;
import levelzombies.relic.RelicActions;
import levelzombies.relic.RelicItems;
import levelzombies.relic.Soul;
import levelzombies.relic.Token;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static levelzombies.gametest.MythGearTests.HERE;
import static levelzombies.gametest.MythGearTests.THERE;
import static levelzombies.gametest.MythGearTests.foe;
import static levelzombies.gametest.MythGearTests.join;
import static levelzombies.gametest.MythGearTests.leave;
import static levelzombies.gametest.MythGearTests.lost;
import static levelzombies.gametest.ZombieTests.FLOOR;
import static levelzombies.gametest.ZombieTests.area;
import static levelzombies.gametest.ZombieTests.check;
import static levelzombies.gametest.ZombieTests.near;
import static levelzombies.gametest.ZombieTests.plain;

/** 유물 넷, 좀비 영혼 다섯, 보스 증표. 부하가 멀리까지 싸우러 가므로 하나씩 따로 돌린다. */
@GameTestHolder(LevelZombies.ID)
@PrefixGameTestTemplate(false)
public class RelicTests {
    /** 첫 난수가 0.73이다. 체력이 적으면 담기고, 가득하면 빠져나온다. */
    private static final long SEED = 1;

    private static <T extends Entity> List<T> all(GameTestHelper helper, Class<T> type) {
        return helper.getLevel().getEntitiesOfClass(type, area(helper).inflate(24), Entity::isAlive);
    }

    private static void act(MythGearTests.Tester player, RelicAction.Kind kind, UUID id, int number) {
        RelicActions.run(player, new RelicAction(kind, id, number));
    }

    private static void act(MythGearTests.Tester player, RelicAction.Kind kind) {
        act(player, kind, Util.NIL_UUID, 0);
    }

    /** 왕관에 부하를 미리 담아 둔다. */
    private static void keep(ItemStack crown, Breed breed, int level) {
        CompoundTag tag = new CompoundTag(), data = crown.getOrCreateTagElement(MythGear.KEY);
        tag.putUUID("Id", UUID.randomUUID());
        tag.putString("Breed", breed.id());
        tag.putInt("Level", level);
        tag.putBoolean("Picked", true);
        ListTag list = data.getList("Captives", 10);
        list.add(tag);
        data.put("Captives", list);
    }

    private static void sneakUse(MythGearTests.Tester player) {
        player.setShiftKeyDown(true);
        player.getMainHandItem().use(player.level, player, InteractionHand.MAIN_HAND);
        player.setShiftKeyDown(false);
    }

    // ---- 망자의 왕관 ----

    @GameTest(template = FLOOR, batch = "levelzombies_relic_catch", timeoutTicks = 200)
    public static void crownCatches(GameTestHelper helper) {
        near(Crown.chance(1, Breed.ZOMBIE, 0.15F, 0), 0.72, "체력 15%에서 담길 확률");
        near(Crown.chance(1, Breed.ZOMBIE, 0.9F, 0), 0.09, "체력 90%에서 담길 확률");
        // 앞 시험이 남긴 좀비를 세지 않게 한다.
        EvolvedTests.clean(helper);
        MythGearTests.Tester player = join(helper, RelicItems.CROWN.get(), 1);
        ItemStack crown = player.getMainHandItem();
        LivingEntity spider = foe(helper, THERE);
        spider.discard();
        Mob skeleton = helper.spawn(EntityType.SKELETON, THERE);
        skeleton.setNoAi(true);
        sneakUse(player);
        check(skeleton.isAlive(), "왕관 1레벨로는 스켈레톤을 담지 못한다");
        skeleton.discard();
        Zombie zombie = plain(helper, 0);
        zombie.setNoAi(true);
        Vec3 place = Vec3.atBottomCenterOf(helper.absolutePos(THERE));
        zombie.moveTo(place.x, place.y, place.z, 180, 0);
        player.getRandom().setSeed(SEED);
        sneakUse(player);
        check(zombie.isRemoved(), "담는 동안에는 사라진다");
        helper.runAfterDelay(65, () -> {
            check(Crown.captives(crown).isEmpty(), "멀쩡한 좀비는 빠져나온다");
            Zombie back = all(helper, Zombie.class).get(0);
            back.setNoAi(true);
            back.moveTo(place.x, place.y, place.z, 180, 0);
            back.setHealth(1);
            player.getCooldowns().removeCooldown(RelicItems.CROWN.get());
            player.getRandom().setSeed(SEED);
            sneakUse(player);
            // 난수 0.73보다 확률이 높아야 담긴다.
            check(Crown.chance(1, Breed.ZOMBIE, 1 / back.getMaxHealth(), 0) > 0.731F, "확률");
        });
        helper.runAfterDelay(130, () -> {
            check(Crown.captives(crown).size() == 1, "담긴 수: " + Crown.captives(crown).size());
            check(all(helper, Zombie.class).isEmpty(), "담긴 좀비는 세계에 없다: " + all(helper, Zombie.class).stream().map(z -> z + " " + z.tickCount + "틱").toList());
            check(MythGear.experience(crown) > 0, "담으면 왕관도 큰다");
            leave(helper, player);
        });
    }

    private static int diamonds(GameTestHelper helper) {
        return all(helper, ItemEntity.class).stream().map(ItemEntity::getItem).filter(stack -> stack.is(net.minecraft.world.item.Items.DIAMOND)).mapToInt(ItemStack::getCount).sum();
    }

    /** 놓친 좀비가 [흡수]로 삼킨 것을 땅에도 흘리고 그대로 갖고 있으면 두 배가 된다. */
    @GameTest(template = FLOOR, batch = "levelzombies_relic_catch_devourer", timeoutTicks = 200)
    public static void escapedDevourerKeepsItsLootOnce(GameTestHelper helper) {
        EvolvedTests.clean(helper);
        all(helper, ItemEntity.class).forEach(ItemEntity::discard);
        MythGearTests.Tester player = join(helper, RelicItems.CROWN.get(), 1);
        Zombie zombie = plain(helper, 0);
        zombie.setNoAi(true);
        ZombieData.get(zombie).stomach().keep(new ItemStack(net.minecraft.world.item.Items.DIAMOND, 5));
        Vec3 place = Vec3.atBottomCenterOf(helper.absolutePos(THERE));
        zombie.moveTo(place.x, place.y, place.z, 180, 0);
        player.getRandom().setSeed(SEED);
        sneakUse(player);
        check(zombie.isRemoved(), "담는 동안에는 사라진다");
        helper.runAfterDelay(65, () -> {
            check(diamonds(helper) == 0, "땅에 흘리지 않는다: " + diamonds(helper));
            Zombie back = all(helper, Zombie.class).stream().filter(one -> one.position().distanceTo(place) < 1).findAny().orElse(null);
            check(back != null, "제자리로 되돌아온다");
            check(ZombieData.get(back).stomach().items().size() == 1, "되돌아온 좀비가 갖고 있다: " + ZombieData.get(back).stomach().items().size());
            back.discard();
            helper.runAfterDelay(3, () -> {
                check(diamonds(helper) == 5, "한 번만 나온다: " + diamonds(helper));
                leave(helper, player);
            });
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_relic_call", timeoutTicks = 260)
    public static void minionAndCrownGrowTogether(GameTestHelper helper) {
        MythGearTests.Tester player = join(helper, RelicItems.CROWN.get(), 1);
        ItemStack crown = player.getMainHandItem();
        keep(crown, Breed.ZOMBIE, 1);
        keep(crown, Breed.ZOMBIE, 1);
        act(player, RelicAction.Kind.CALL);
        check(all(helper, Follower.class).size() == 1, "1레벨 왕관은 한 마리만 부른다");
        LivingEntity foe = foe(helper, THERE);
        foe.setHealth(2);
        Follower minion = all(helper, Follower.class).get(0);
        helper.runAfterDelay(120, () -> {
            check(!foe.isAlive(), "부하가 적을 잡는다");
            Captive captive = Crown.captives(crown).stream().filter(one -> one.out() != null).findFirst().orElseThrow();
            check(captive.level() > 1, "부하의 레벨: " + captive.level());
            check(minion.level() == captive.level(), "나와 있는 몸도 같이 큰다");
            check(MythGear.level(crown) > 1, "왕관의 레벨: " + MythGear.level(crown));
            check(!player.hurt(DamageSource.mobAttack(minion), 5), "주인은 다치지 않는다");
            check(!minion.hurt(DamageSource.playerAttack(player), 5), "부하도 주인에게 다치지 않는다");
            minion.hurt(DamageSource.OUT_OF_WORLD, 1000);
            check(captive.out() == null && captive.restLeft(player.level.getGameTime()) > 0, "쓰러지면 왕관에서 쉰다");
            check(Crown.captives(crown).size() == 2, "쓰러져도 없어지지 않는다");
            act(player, RelicAction.Kind.CALL);
        });
        helper.runAfterDelay(140, () -> {
            check(all(helper, Follower.class).size() == 1, "쉬는 부하 대신 다른 부하가 나온다");
            act(player, RelicAction.Kind.RECALL);
            check(all(helper, Follower.class).isEmpty(), "돌려보내기");
            leave(helper, player);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_relic_fuse")
    public static void threeMinionsFuse(GameTestHelper helper) {
        MythGearTests.Tester player = join(helper, RelicItems.CROWN.get(), 25);
        ItemStack crown = player.getMainHandItem();
        keep(crown, Breed.KILLER, 4);
        keep(crown, Breed.HEALER, 6);
        keep(crown, Breed.SPIDER, 8);
        act(player, RelicAction.Kind.FUSE);
        check(Crown.captives(crown).size() == 1, "셋이 하나가 된다");
        Captive lord = Crown.captives(crown).get(0);
        check(lord.breed() == Breed.LORD && lord.level() == 6, "군주 " + lord.level() + "레벨");
        act(player, RelicAction.Kind.CALL);
        check(all(helper, Follower.class).get(0).getMaxHealth() > 100, "군주는 튼튼하다");
        act(player, RelicAction.Kind.SPLIT, lord.id(), 0);
        check(Crown.captives(crown).stream().map(Captive::breed).toList().equals(List.of(Breed.KILLER, Breed.HEALER, Breed.SPIDER)), "다시 나뉜다");
        check(all(helper, Follower.class).isEmpty(), "나와 있던 군주는 돌아간다");
        act(player, RelicAction.Kind.RELEASE, Crown.captives(crown).get(0).id(), 0);
        check(Crown.captives(crown).size() == 2, "놓아주기");
        leave(helper, player);
    }

    /** 모든 종류가 세 능력을 다 배운 채로 적을 다치게 한다. */
    private static void fights(GameTestHelper helper, int first, int last) {
        MythGearTests.Tester player = join(helper, RelicItems.CROWN.get(), 25);
        ItemStack crown = player.getMainHandItem();
        for (int i = first; i < last; i++) {
            Breed breed = Breed.values()[i];
            helper.runAfterDelay(1 + (i - first) * 190L, () -> {
                MythGear.edit(crown).remove("Captives");
                keep(crown, breed, 10);
                LivingEntity foe = foe(helper, THERE);
                player.setHealth(5);
                act(player, RelicAction.Kind.CALL);
                helper.runAfterDelay(180, () -> {
                    check(lost(foe) > 0, breed.id() + "이(가) 적을 다치게 하지 못했다");
                    if (breed == Breed.HEALER) check(player.getHealth() > 5, "힐러가 주인을 회복한다");
                    act(player, RelicAction.Kind.RECALL);
                    foe.discard();
                });
            });
        }
        helper.runAfterDelay((last - first) * 190L + 5, () -> leave(helper, player));
    }

    @GameTest(template = FLOOR, batch = "levelzombies_relic_fight_1", timeoutTicks = 1000)
    public static void breedsFight1(GameTestHelper helper) {
        fights(helper, 0, 5);
    }

    @GameTest(template = FLOOR, batch = "levelzombies_relic_fight_2", timeoutTicks = 1000)
    public static void breedsFight2(GameTestHelper helper) {
        fights(helper, 5, 10);
    }

    @GameTest(template = FLOOR, batch = "levelzombies_relic_fight_3", timeoutTicks = 1000)
    public static void breedsFight3(GameTestHelper helper) {
        fights(helper, 10, Breed.values().length);
    }

    // ---- 좀비 영혼 ----

    private static void socket(ItemStack weapon, Soul soul) {
        MythGear.edit(weapon).putString("Soul", soul.id());
    }

    private static void hit(MythGearTests.Tester player, LivingEntity foe) {
        foe.invulnerableTime = 0;
        foe.hurt(DamageSource.playerAttack(player), 4);
    }

    @GameTest(template = FLOOR, batch = "levelzombies_relic_souls", timeoutTicks = 200)
    public static void souls(GameTestHelper helper) {
        MythGearTests.Tester player = join(helper, MythItems.HADES_SCYTHE.get(), 1);
        ItemStack scythe = player.getMainHandItem();
        LivingEntity near = foe(helper, THERE), side = foe(helper, THERE.east(2));
        socket(scythe, Soul.HEALER);
        player.setHealth(10);
        hit(player, near);
        near(player.getHealth(), 12, "힐러의 영혼");
        socket(scythe, Soul.TRIDENT);
        hit(player, near);
        helper.runAfterDelay(5, () -> {
            check(lost(side) > 0, "번개가 옆으로 옮겨 붙는다");
            check(lost(side) < 20, "번개가 끝없이 튀지 않는다: " + lost(side));
            socket(scythe, Soul.KILLER);
            hit(player, near);
        });
        float[] before = new float[1];
        helper.runAfterDelay(8, () -> before[0] = lost(near));
        helper.runAfterDelay(60, () -> {
            check(lost(near) > before[0], "피를 흘린다");
            socket(scythe, Soul.CHIEF);
            hit(player, near);
        });
        helper.runAfterDelay(70, () -> {
            check(player.hasEffect(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST), "깃발이 나를 강하게 한다");
            socket(scythe, Soul.HORSE);
            before[0] = lost(near);
            Vec3 place = near.position();
            player.moveTo(place.x, place.y, place.z - 2, 0, 0);
            sneakUse(player);
        });
        helper.runAfterDelay(95, () -> {
            check(lost(near) > before[0] + 5, "유령 말이 치고 지나간다");
            leave(helper, player);
        });
    }

    // ---- 떨어지는 것 ----

    private static int drops(GameTestHelper helper, Item item) {
        return all(helper, ItemEntity.class).stream().filter(entity -> entity.getItem().is(item)).mapToInt(entity -> entity.getItem().getCount()).sum();
    }

    /** 가짜 플레이어가 잡은 것은 세지 않으므로 부하가 잡게 한다. */
    private static void kill(Friend killer, LivingEntity victim) {
        victim.invulnerableTime = 0;
        victim.hurt(DamageSource.mobAttack(killer).bypassArmor().bypassMagic(), 100000);
    }

    @GameTest(template = FLOOR, batch = "levelzombies_relic_drops", timeoutTicks = 100)
    public static void drops(GameTestHelper helper) {
        MythGearTests.Tester player = join(helper, RelicItems.CROWN.get(), 1);
        keep(player.getMainHandItem(), Breed.ZOMBIE, 1);
        act(player, RelicAction.Kind.CALL);
        Follower minion = all(helper, Follower.class).get(0);
        double relic = MythConfig.RELIC_CHANCE.get(), soul = MythConfig.SOUL_CHANCE.get();
        try {
            MythConfig.RELIC_CHANCE.set(0.0);
            MythConfig.SOUL_CHANCE.set(100.0);
            Vec3 place = Vec3.atBottomCenterOf(helper.absolutePos(THERE));
            all(helper, ItemEntity.class).forEach(Entity::discard);
            kill(minion, Lords.summon(helper.getLevel(), place, 0, 3, List.of(Kind.KILLER), Mutant.NONE));
            check(drops(helper, RelicItems.CROWN.get()) + drops(helper, RelicItems.TOKEN.get()) == 0, "왕이 아닌 군주는 주지 않는다");
            DeadLord king = Lords.summon(helper.getLevel(), place, 0, 12, List.of(Kind.KILLER, Kind.HEALER), Mutant.NONE);
            for (int i = 0; i < 40 && king.isAlive(); i++) kill(minion, king);
            check(!king.isAlive(), "왕이 쓰러진다");
            check(drops(helper, RelicItems.TOKEN.get()) == 1, "유물이 없으면 증표: " + drops(helper, RelicItems.TOKEN.get()));
            MythConfig.RELIC_CHANCE.set(100.0);
            king = Lords.summon(helper.getLevel(), place, 0, 12, List.of(Kind.KILLER, Kind.HEALER), Mutant.NONE);
            for (int i = 0; i < 40 && king.isAlive(); i++) kill(minion, king);
            check(drops(helper, RelicItems.CROWN.get()) == 1, "왕관: " + drops(helper, RelicItems.CROWN.get()));
            for (Zombie rest : all(helper, Zombie.class)) rest.discard();
            Zombie healer = plain(helper, 3);
            ZombieData.get(healer).setKind(Kind.HEALER);
            // 죽음을 막는 장비를 무작위로 입고 있을 수 있다.
            for (int i = 0; i < 10 && healer.isAlive(); i++) kill(minion, healer);
            check(!healer.isAlive(), "힐러가 쓰러진다");
            check(drops(helper, RelicItems.soul(Soul.HEALER)) == 1, "힐러의 영혼");
        } finally {
            MythConfig.RELIC_CHANCE.set(relic);
            MythConfig.SOUL_CHANCE.set(soul);
        }
        leave(helper, player);
    }

    /** 하드 보스 셋이 저마다의 유물을 준다. */
    @GameTest(template = FLOOR, batch = "levelzombies_relic_bosses")
    public static void hardBossesDropRelics(GameTestHelper helper) {
        MythGearTests.Tester player = join(helper, RelicItems.CROWN.get(), 1);
        keep(player.getMainHandItem(), Breed.ZOMBIE, 1);
        act(player, RelicAction.Kind.CALL);
        Follower minion = all(helper, Follower.class).get(0);
        Map<String, Item> relics = Map.of("medusa_hard", RelicItems.EYE.get(), "jack_hard", RelicItems.MASK.get(), "chloris_hard", RelicItems.WINGS.get());
        double chance = MythConfig.RELIC_CHANCE.get();
        try {
            MythConfig.RELIC_CHANCE.set(100.0);
            relics.forEach((id, relic) -> {
                EntityType<?> type = ForgeRegistries.ENTITIES.getValue(LevelZombies.id(id));
                check(type != null && type != EntityType.PIG, id + " 보스가 있다");
                LivingEntity boss = (LivingEntity) type.create(helper.getLevel());
                List<ItemEntity> drops = new ArrayList<>();
                MinecraftForge.EVENT_BUS.post(new LivingDropsEvent(boss, DamageSource.mobAttack(minion), drops, 0, true));
                check(drops.stream().filter(drop -> drop.getItem().is(relic)).count() == 1, id + "의 유물");
            });
        } finally {
            MythConfig.RELIC_CHANCE.set(chance);
        }
        leave(helper, player);
    }

    @GameTest(template = FLOOR, batch = "levelzombies_relic_eye", timeoutTicks = 200)
    public static void eyeDoublesDrops(GameTestHelper helper) {
        MythGearTests.Tester player = join(helper, RelicItems.EYE.get(), 1);
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(RelicItems.CROWN.get()));
        keep(player.getItemBySlot(EquipmentSlot.HEAD), Breed.ZOMBIE, 1);
        act(player, RelicAction.Kind.CALL);
        Follower minion = all(helper, Follower.class).get(0);
        // 블레이즈 막대 대신 늘 하나를 주는 몹이 없어서 직접 떨어뜨리게 한다.
        LivingEntity foe = foe(helper, THERE);
        foe.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.APPLE));
        ((Mob) foe).setDropChance(EquipmentSlot.MAINHAND, 2);
        ItemStack eye = player.getMainHandItem();
        for (int i = 0; i < 25; i++) eye.getItem().onUseTick(player.level, player, eye, 100);
        check(Petrify.isStatue(foe), "앞의 적이 돌이 된다: " + Petrify.amount(foe));
        helper.runAfterDelay(60, () -> {
            check(Petrify.isStatue(foe), "깰 때까지 오래 굳어 있다");
            all(helper, ItemEntity.class).forEach(Entity::discard);
            foe.getPersistentData().putInt("Test", 1);
            kill(minion, foe);
            check(drops(helper, Items.APPLE) == 1, "들고 있던 것은 늘지 않는다: " + drops(helper, Items.APPLE));
            int emeralds = drops(helper, Items.EMERALD);
            check(emeralds % 2 == 0, "전리품은 두 배: " + emeralds);
            leave(helper, player);
        });
    }

    @GameTest(template = FLOOR, batch = "levelzombies_relic_token")
    public static void tokensBecomeRelic(GameTestHelper helper) {
        MythGearTests.Tester player = join(helper, RelicItems.TOKEN.get(), 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(RelicItems.TOKEN.get(), 9));
        act(player, RelicAction.Kind.EXCHANGE, Util.NIL_UUID, 1);
        check(Token.count(player) == 9, "모자라면 바꾸지 못한다");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(RelicItems.TOKEN.get(), 12));
        act(player, RelicAction.Kind.EXCHANGE, Util.NIL_UUID, 9);
        act(player, RelicAction.Kind.EXCHANGE, Util.NIL_UUID, 1);
        check(Token.count(player) == 2, "열 개를 낸다: " + Token.count(player));
        check(player.getInventory().contains(new ItemStack(RelicItems.MASK.get())), "고른 유물을 받는다");
        check(!MythGear.isForged(new ItemStack(RelicItems.MASK.get())) && MythGear.isForged(new ItemStack(MythItems.ZEUS_SWORD.get())), "유물은 모루에 올리지 않는다");
        leave(helper, player);
    }

    // ---- 잭의 가면 ----

    @GameTest(template = FLOOR, batch = "levelzombies_relic_mask", timeoutTicks = 400)
    public static void jackMask(GameTestHelper helper) {
        MythGearTests.Tester player = join(helper, RelicItems.MASK.get(), 25);
        ItemStack mask = player.getMainHandItem().copy();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.HEAD, mask);
        LivingEntity foe = foe(helper, THERE);
        act(player, RelicAction.Kind.SHOW);
        List<JackClone> clones = all(helper, JackClone.class);
        check(clones.size() == 3, "25레벨에는 셋: " + clones.size());
        Vec3 mine = player.position();
        act(player, RelicAction.Kind.SHOW);
        check(player.position().distanceTo(mine) > 1, "분신과 자리를 바꾼다");
        check(clones.stream().anyMatch(clone -> clone.position().distanceTo(mine) < 0.1), "분신이 내 자리에 선다");
        MythGear.edit(mask).putString("Mimic", "slam");
        act(player, RelicAction.Kind.MIMIC);
        check(lost(foe) > 0, "흉내");
        check(JackMask.stolen(mask) == null, "한 번 쓰면 사라진다");
        float before = lost(foe);
        helper.runAfterDelay(120, () -> check(lost(foe) > before, "분신이 싸운다"));
        helper.runAfterDelay(300, () -> {
            check(all(helper, JackClone.class).isEmpty(), "시간이 지나면 분신이 사라진다");
            check(ForgeHooks.onLivingDeath(player, DamageSource.mobAttack(foe)), "앙코르가 죽음을 막는다");
            check(JackMask.isFaking(player), "먼저 쓰러진 척한다");
            check(!ForgeHooks.onLivingDeath(player, DamageSource.mobAttack(foe)), "10분에 한 번");
        });
        helper.runAfterDelay(340, () -> {
            check(JackMask.isGiant(player), "거대 잭이 된다");
            leave(helper, player);
        });
    }

    // ---- 꽃의 날개 ----

    @GameTest(template = FLOOR, batch = "levelzombies_relic_wings", timeoutTicks = 100)
    public static void flowerWings(GameTestHelper helper) {
        MythGearTests.Tester player = join(helper, RelicItems.WINGS.get(), 1);
        ItemStack wings = player.getMainHandItem();
        LivingEntity foe = foe(helper, HERE.south(1));
        player.setPos(player.getX(), player.getY() + 8, player.getZ());
        check(wings.canElytraFly(player), "날 수 있다");
        wings.elytraFlightTick(player, 7);
        helper.runAfterDelay(40, () -> {
            check(lost(foe) > 0, "떨어진 꽃이 터진다");
            leave(helper, player);
        });
    }
}
