package levelzombies.gametest;

import levelzombies.LevelZombies;
import levelzombies.data.ZombieData;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static levelzombies.gametest.ZombieTests.FLOOR;
import static levelzombies.gametest.ZombieTests.area;
import static levelzombies.gametest.ZombieTests.check;
import static levelzombies.gametest.ZombieTests.near;
import static levelzombies.gametest.ZombieTests.plain;

/** 플레이어를 죽인 좀비가 땅에 떨어진 경험치를 빨아들이는지 */
@GameTestHolder(LevelZombies.ID)
@PrefixGameTestTemplate(false)
public class FeastTests {
    /** 10레벨이 죽으면 70을 떨어뜨린다. */
    private static final int LEVEL = 10, DROPPED = 70;

    private static Zombie eater(GameTestHelper helper) {
        Zombie zombie = plain(helper, 0);
        zombie.setNoAi(true);
        return zombie;
    }

    private static Player victim(GameTestHelper helper, int level) {
        Player player = helper.makeMockPlayer();
        Vec3 place = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 1)));
        player.moveTo(place.x, place.y, place.z, 0, 0);
        player.experienceLevel = level;
        return player;
    }

    /** 때려서 얻은 경험치가 섞이지 않게, 때린 기록만 남기고 다른 것으로 죽인다. */
    private static void kill(Player player, LivingEntity killer) {
        player.setLastHurtByMob(killer);
        player.hurt(DamageSource.OUT_OF_WORLD, 10000);
        check(player.isDeadOrDying(), "플레이어가 죽음");
    }

    /** 1레벨부터 얻은 경험치를 모두 합친 것 */
    private static float gained(Zombie zombie) {
        ZombieData data = ZombieData.get(zombie);
        float sum = data.experience();
        for (int level = 1; level < data.level(); level++) sum += 10 + 5 * (level - 1);
        return sum;
    }

    private static List<ExperienceOrb> orbs(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, area(helper));
    }

    private static int onGround(GameTestHelper helper) {
        return orbs(helper).stream().mapToInt(orb -> orb.getValue() * orb.saveWithoutId(new CompoundTag()).getInt("Count")).sum();
    }

    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void killerEatsDroppedExperience(GameTestHelper helper) {
        Zombie zombie = eater(helper);
        kill(victim(helper, LEVEL), zombie);
        near(onGround(helper), DROPPED, "먼저 땅에 떨어짐");
        near(gained(zombie), 0, "아직 안 먹음");
        // 곁에 선 다른 플레이어가 가로채지 못한다.
        Player thief = victim(helper, 0);
        orbs(helper).forEach(orb -> orb.playerTouch(thief));
        near(thief.totalExperience, 0, "가로채지 못함");
        helper.runAfterDelay(110, () -> {
            near(onGround(helper), 0, "땅에 남지 않음");
            near(gained(zombie), DROPPED, "모두 먹음");
            near(ZombieData.get(zombie).level(), 5, "70이면 5레벨");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void summonerEatsForItsMinion(GameTestHelper helper) {
        Zombie owner = eater(helper), minion = eater(helper);
        ZombieData.get(minion).makeMinion(owner.getUUID(), Long.MAX_VALUE);
        kill(victim(helper, LEVEL), minion);
        helper.runAfterDelay(110, () -> {
            near(gained(owner), DROPPED, "부른 좀비가 먹음");
            near(gained(minion), 0, "소환수는 안 먹음");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void orbsStayWhenTheEaterDies(GameTestHelper helper) {
        Zombie zombie = eater(helper);
        kill(victim(helper, LEVEL), zombie);
        helper.runAfterDelay(5, () -> {
            zombie.discard();
            helper.runAfterDelay(5, () -> {
                near(onGround(helper), DROPPED, "땅에 남음");
                Player finder = victim(helper, 0);
                for (ExperienceOrb orb : orbs(helper)) {
                    finder.takeXpDelay = 0;
                    orb.playerTouch(finder);
                }
                near(finder.totalExperience, DROPPED, "누구나 주움");
                helper.succeed();
            });
        });
    }

    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void otherDeathsDropAsUsual(GameTestHelper helper) {
        Zombie zombie = eater(helper);
        kill(victim(helper, LEVEL), null);
        helper.runAfterDelay(60, () -> {
            near(onGround(helper), DROPPED, "그대로 떨어져 있음");
            near(gained(zombie), 0, "안 먹음");
            helper.succeed();
        });
    }
}
