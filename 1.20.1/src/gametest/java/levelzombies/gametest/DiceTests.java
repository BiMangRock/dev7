package levelzombies.gametest;

import io.netty.buffer.Unpooled;
import levelzombies.LevelZombies;
import levelzombies.ability.Abilities;
import levelzombies.ability.Ability;
import levelzombies.ability.Dice;
import levelzombies.ability.SpecialAbilities;
import levelzombies.ability.Tier;
import levelzombies.bounty.Badge;
import levelzombies.data.Kind;
import levelzombies.data.ZombieData;
import levelzombies.growth.ZombieStats;
import levelzombies.net.ZombieSync;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static levelzombies.gametest.HighTests.dummy;
import static levelzombies.gametest.KindTests.born;
import static levelzombies.gametest.ZombieTests.FLOOR;
import static levelzombies.gametest.ZombieTests.MIDDLE;
import static levelzombies.gametest.ZombieTests.check;
import static levelzombies.gametest.ZombieTests.near;

/** 도박사의 주사위 */
@GameTestHolder(LevelZombies.ID)
@PrefixGameTestTemplate(false)
public class DiceTests {
    private static final BlockPos CORNER = new BlockPos(1, 2, 1);
    private static final BlockPos FAR = new BlockPos(5, 2, 5);

    private static void roll(Zombie zombie, int face) {
        ZombieData data = ZombieData.get(zombie);
        Dice.toss(zombie, data, face);
        Dice.settle(zombie, data);
    }

    private static Zombie gambler(GameTestHelper helper, BlockPos pos) {
        return born(helper, Kind.GAMBLER, 4, pos);
    }

    private static int levels(ZombieData data, Tier tier) {
        return data.abilities().entrySet().stream().filter(entry -> entry.getKey().tier == tier).mapToInt(Map.Entry::getValue).sum();
    }

    @GameTest(template = FLOOR)
    public static void gamblerIsBornWithDice(GameTestHelper helper) {
        Zombie zombie = born(helper, Kind.GAMBLER, 3, CORNER);
        ZombieData data = ZombieData.get(zombie);
        near(data.level(SpecialAbilities.DICE_ROLL), 1, "주사위");
        near(Kind.GAMBLER.minGrade(), 3, "3등급부터");
        check(!Kind.GAMBLER.isPassive() && !Kind.GAMBLER.isSpecial(), "직접 때리고 다른 특수 능력은 뽑지 않음");
        for (Kind kind : Kind.values()) {
            Zombie other = born(helper, kind, 5, CORNER);
            check(!SpecialAbilities.DICE_ROLL.canDraw(other, ZombieData.get(other)), kind + "은 주사위를 뽑지 않음");
        }
        helper.succeed();
    }

    /** 눈마다 정해진 단계의 능력을 정해진 수만큼 얻고, 최대 체력은 늘 5씩 오른다. */
    @GameTest(template = FLOOR)
    public static void faceDecidesTier(GameTestHelper helper) {
        Tier[] tiers = {null, Tier.BASIC, Tier.LOW, Tier.MID, Tier.HIGH, Tier.HIGH, Tier.MYTHIC};
        for (int face = 1; face <= Dice.FACES; face++) {
            for (int i = 0; i < 20; i++) {
                Zombie zombie = gambler(helper, CORNER);
                ZombieData data = ZombieData.get(zombie);
                Dice.toss(zombie, data, face);
                near(data.thrown.won().size(), face == 5 ? 2 : 1, face + "의 능력 수");
                check(Set.copyOf(data.thrown.won()).size() == data.thrown.won().size(), "서로 다른 능력");
                near(levels(data, tiers[face]), 0, "주사위가 구르는 동안에는 아직 얻지 않음");
                Dice.settle(zombie, data);
                near(levels(data, tiers[face]), face == 5 ? 2 : 1, face + "의 단계 " + data.abilities().keySet().stream().map(one -> one.id).toList());
                near(data.abilities().size(), face == 5 ? 3 : 2, "다른 단계는 얻지 않음");
                near(data.diceRolls(), 1, "굴린 횟수");
                zombie.discard();
            }
        }
        helper.succeed();
    }

    /** 5는 [거인] 같은 배수가 곱해지지 않는다. */
    @GameTest(template = FLOOR)
    public static void everyRollAddsFiveHealth(GameTestHelper helper) {
        Zombie zombie = gambler(helper, CORNER);
        ZombieData data = ZombieData.get(zombie);
        data.setAbility(Abilities.byId("giant"), 1);
        ZombieStats.refresh(zombie, data);
        double before = zombie.getMaxHealth() * data.healthScale();
        for (int i = 1; i <= 40; i++) {
            data.addRoll(1 + i % 6);
            ZombieStats.refresh(zombie, data);
            near(zombie.getMaxHealth() * data.healthScale(), before + 5 * i, i + "번 굴린 최대 체력");
        }
        near(data.dice().size(), ZombieData.CHIPS, "칩은 30개까지");
        near(data.diceRolls(), 40, "횟수는 계속 셈");
        helper.succeed();
    }

    /** 이미 가진 능력이 나오면 레벨이 오르고, 다 키운 단계에서는 아래 단계가 나온다. */
    @GameTest(template = FLOOR)
    public static void repeatsRaiseLevel(GameTestHelper helper) {
        Zombie zombie = gambler(helper, CORNER);
        ZombieData data = ZombieData.get(zombie);
        for (int i = 0; i < 25; i++) roll(zombie, 1);
        near(levels(data, Tier.BASIC), 25, "기본 능력의 레벨 합");
        near(data.abilities().keySet().stream().filter(one -> one.tier == Tier.BASIC).count(), 3, "기본은 셋뿐");
        for (int i = 0; i < 80; i++) roll(zombie, 6);
        near(data.abilities().keySet().stream().filter(one -> one.tier == Tier.MYTHIC).mapToInt(one -> data.ownLevel(one) > one.maxLevel ? 1 : 0).sum(), 0, "최대 레벨을 넘지 않음");
        near(data.diceRolls(), 105, "뽑을 것이 없어도 굴린 것으로 셈");
        helper.succeed();
    }

    /** 표적이 있을 때만 굴리고, 30초에 한 번이다. */
    @GameTest(template = FLOOR, batch = "levelzombies_dice", timeoutTicks = 900)
    public static void rollsWhileFighting(GameTestHelper helper) {
        Zombie zombie = gambler(helper, MIDDLE);
        zombie.setNoAi(false);
        ZombieData data = ZombieData.get(zombie);
        LivingEntity villager = dummy(helper, EntityType.VILLAGER, FAR);
        villager.setInvulnerable(true);
        helper.runAfterDelay(30, () -> {
            check(data.casting == null && data.thrown == null && data.diceRolls() == 0, "싸우지 않으면 안 굴림");
            zombie.setTarget(villager);
        });
        helper.runAfterDelay(50, () -> check(data.casting == SpecialAbilities.DICE_ROLL, "통을 흔드는 중"));
        helper.runAfterDelay(80, () -> check(data.thrown != null && data.diceRolls() == 0, "굴러가는 중"));
        helper.runAfterDelay(130, () -> {
            near(data.diceRolls(), 1, "한 번 굴림");
            check(data.abilities().size() >= 2, "능력을 얻음");
        });
        helper.runAfterDelay(600, () -> near(data.diceRolls(), 1, "30초 안에는 다시 안 굴림"));
        helper.onEachTick(() -> {
            if (helper.getTick() > 40 && zombie.isAlive()) zombie.setTarget(villager);
        });
        helper.runAfterDelay(780, () -> {
            near(data.diceRolls(), 2, "30초 뒤 다시 굴림");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void rollsAreSaved(GameTestHelper helper) {
        Zombie zombie = gambler(helper, CORNER);
        ZombieData data = ZombieData.get(zombie);
        for (int face = 1; face <= 6; face++) data.addRoll(face);
        ZombieData again = new ZombieData();
        again.load(data.save());
        near(again.diceRolls(), 6, "횟수");
        check(again.dice().equals(List.of(1, 2, 3, 4, 5, 6)), "칩 " + again.dice());

        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        new ZombieSync(7, Kind.GAMBLER, false, false, false, false, 4, 3, 1, 1, 0, true, false, Set.of(), 0, new LinkedHashMap<>(data.abilities()), Set.of(), Badge.NONE, "", false, levelzombies.net.Grim.NONE, data.dice(), -1, net.minecraft.world.item.Items.AIR).write(buffer);
        ZombieSync sent = ZombieSync.read(buffer);
        check(sent.kind() == Kind.GAMBLER && sent.dice().equals(data.dice()), "화면에 보낸 칩 " + sent.dice());
        helper.succeed();
    }
}
