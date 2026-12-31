package levelzombies.ability;

import levelzombies.ModSounds;
import levelzombies.data.ZombieData;
import levelzombies.growth.Growth;
import levelzombies.growth.ZombieStats;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** [주사위] 도박사가 싸우는 동안 굴린다. 눈이 클수록 좋은 단계의 능력을 레벨업할 때처럼 하나 얻고, 어떤 눈이 나와도 최대 체력이 늘어난다. */
public final class Dice extends Active {
    public static final int FACES = 6;
    /** 굴릴 때마다 늘어나는 최대 체력. 다른 배수를 곱하지 않는다. */
    public static final int HEALTH = 5;
    public static final int COOLDOWN = 600;
    /** 통을 흔드는 시간 */
    static final int SHAKE = 20;
    /** 던진 뒤 굴러가고, 그림이 돌다 멈추고, 몸에 빨려 들 때까지의 시간. DiceScenes의 장면과 맞춘다. */
    static final int REVEAL = 56;
    /** 능력을 얻기 얼마 전에 주사위가 튀고, 멈추고, 그림이 돌고, 그림이 정해지는가 */
    private static final int BOUNCE = 48, LAND = 36, SPIN = 25, STOP = 8;

    /** 이미 던져서 곧 얻을 것. 주사위가 구르는 동안 좀비를 다시 불러오면 없던 일이 된다. */
    public record Throw(int face, List<Ability> won, long at) {
    }

    Dice(String id) {
        super(id, Tier.CROSS, Scene.DICE_READY, 1);
    }

    /** 도박사로 태어날 때만 가진다. */
    @Override
    public boolean canDraw(Zombie zombie, ZombieData data) {
        return false;
    }

    @Override
    public void addStats(Stats stats, ZombieData data, int lv) {
        stats.copiedHealth += HEALTH * data.diceRolls();
    }

    @Override
    public void onTick(Zombie zombie, ZombieData data, int lv) {
        if (data.casting == this) {
            if (zombie.tickCount % 3 == 0) zombie.playSound(SoundEvents.SKELETON_STEP, 0.9F, 1.7F + zombie.getRandom().nextFloat() * 0.3F);
            return;
        }
        if (data.thrown != null) {
            roll(zombie, data, data.thrown);
            return;
        }
        LivingEntity target = zombie.getTarget();
        if (zombie.tickCount % 10 != 0 || target == null || !target.isAlive() || data.fallenUntil() > 0 || !canCast(zombie, data)) return;
        cast(zombie, data, target, SHAKE, COOLDOWN);
    }

    @Override
    void finish(Zombie zombie, ZombieData data, @Nullable LivingEntity target, int lv) {
        toss(zombie, data, 1 + zombie.getRandom().nextInt(FACES));
    }

    /** 이 눈이 나오게 던진다. */
    public static void toss(Zombie zombie, ZombieData data, int face) {
        List<Ability> won = draw(zombie, data, face);
        data.thrown = new Throw(face, won, zombie.level().getGameTime() + REVEAL);
        Stage.dice(zombie, face, won);
        zombie.playSound(SoundEvents.SNOWBALL_THROW, 1, 0.8F);
    }

    private static void roll(Zombie zombie, ZombieData data, Throw thrown) {
        int left = (int) (thrown.at - zombie.level().getGameTime());
        if (left == BOUNCE || left == BOUNCE - 7) zombie.playSound(SoundEvents.WOOD_HIT, 1.2F, 1.7F);
        else if (left == LAND) zombie.playSound(SoundEvents.WOOD_PLACE, 1.2F, 1.5F);
        else if (left == STOP) zombie.playSound(SoundEvents.PLAYER_LEVELUP, 0.8F, 0.8F + 0.12F * thrown.face);
        else if (left < SPIN && left > STOP && left % 3 == 0) zombie.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.5F, 1.9F - left * 0.03F);
        if (left <= 0) settle(zombie, data);
    }

    /** 던진 주사위의 결과를 받는다. */
    public static void settle(Zombie zombie, ZombieData data) {
        Throw thrown = data.thrown;
        if (thrown == null) return;
        data.thrown = null;
        data.addRoll(thrown.face);
        for (Ability ability : thrown.won) {
            // 주사위가 구르는 동안 레벨업으로 다 키웠거나 함께 못 붙는 능력을 얻었으면 같은 단계에서 다시 뽑는다.
            Ability gained = ability.canDraw(zombie, data) ? ability : AbilityDraw.drawFrom(zombie, data, ability.tier, List.of());
            if (gained != null) Growth.gain(zombie, data, gained);
        }
        ZombieStats.refresh(zombie, data);
    }

    /** 눈마다 정해진 단계 */
    public static Tier tier(int face) {
        return switch (face) {
            case 1 -> Tier.BASIC;
            case 2 -> Tier.LOW;
            case 3 -> Tier.MID;
            case 4, 5 -> Tier.HIGH;
            default -> Tier.MYTHIC;
        };
    }

    /** 5는 상급을 둘 준다. */
    public static int count(int face) {
        return face == 5 ? 2 : 1;
    }

    static List<Ability> draw(Zombie zombie, ZombieData data, int face) {
        List<Ability> won = new ArrayList<>();
        for (int i = 0; i < count(face); i++) {
            Ability ability = AbilityDraw.drawFrom(zombie, data, tier(face), won);
            if (ability != null) won.add(ability);
        }
        return won;
    }
}
