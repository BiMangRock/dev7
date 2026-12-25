package levelzombies.myth;

import levelzombies.ModSounds;
import levelzombies.ability.CrowdControl;
import levelzombies.growth.TickEndQueue;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** [제우스의 검] 세 번째 타격마다 번개가 튄다. 번개 걸음, 신의 심판 */
public final class ZeusSword extends MythWeapon.Blade {
    private static final int HITS = 3;
    private static final double CHAIN_RANGE = 6;
    private static final int CHAIN_TARGETS = 4;
    private static final int DASH_COOLDOWN = 100;
    private static final double PATH_WIDTH = 1.8;
    private static final int SHOCK_TICKS = 25;
    static final int JUDGE_TICKS = 160;
    private static final int JUDGE_EVERY = 7;
    private static final double JUDGE_RANGE = 12;

    ZeusSword(Properties properties) {
        super(properties, 8, 1.6);
    }

    /** 힘을 모아 때린 것만 센다. */
    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity victim, LivingEntity attacker) {
        if (!(attacker instanceof Player player) || !MythEvents.wasFullHit(player)) return true;
        int hits = MythGear.data(stack).getInt("Hits") + 1;
        MythGear.edit(stack).putInt("Hits", hits % HITS);
        if (hits >= HITS) chain(player, stack, victim);
        return true;
    }

    private static void chain(Player player, ItemStack stack, LivingEntity victim) {
        List<LivingEntity> targets = Foes.around(player, Foes.middle(victim), CHAIN_RANGE);
        targets.remove(victim);
        targets = List.copyOf(targets.subList(0, Math.min(CHAIN_TARGETS, targets.size())));
        List<Vec3> places = targets.stream().map(Foes::middle).toList();
        Stage.show(Scene.CHAIN, victim, null, 0, 0, places);
        victim.level.playSound(null, victim.blockPosition(), SoundEvents.TRIDENT_THUNDER, SoundSource.PLAYERS, 0.5F, 1.7F);
        for (LivingEntity target : targets) MythDamage.strike(player, stack, target, 3 + MythGear.rank(stack));
    }

    // ---- 번개 걸음 ----

    @Override
    int skill(Player player, ItemStack stack) {
        int rank = MythGear.rank(stack);
        Vec3 from = player.position();
        Vec3 to = destination(player, 7 + rank);
        Stage.showFrom(Scene.DASH, player, from, to, 0, 0, List.of(to));
        player.teleportTo(to.x, to.y, to.z);
        player.fallDistance = 0;
        for (LivingEntity foe : onPath(player, from, to)) {
            if (!MythDamage.strike(player, stack, foe, 4 + 2 * rank) || Foes.isBoss(foe)) continue;
            CrowdControl.hold(foe, SHOCK_TICKS);
        }
        player.level.playSound(null, from.x, from.y, from.z, ModSounds.ZEUS, SoundSource.PLAYERS, 0.8F, 1.4F);
        player.level.playSound(null, to.x, to.y, to.z, SoundEvents.TRIDENT_THUNDER, SoundSource.PLAYERS, 0.8F, 1.5F);
        return DASH_COOLDOWN;
    }

    /** 바라보는 쪽으로 막히지 않는 가장 먼 자리. 한 칸 높이는 넘어간다. */
    private static Vec3 destination(Player player, double distance) {
        Vec3 look = player.getLookAngle();
        if (player.isOnGround() && look.y < 0) look = look.multiply(1, 0, 1);
        look = look.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0, player.getYRot()) : look.normalize();
        Vec3 place = player.position();
        double lift = 0;
        for (double gone = 0.5; gone <= distance; gone += 0.5) {
            Vec3 straight = player.position().add(look.scale(gone));
            Vec3 next = null;
            for (double up = lift; up <= lift + 1; up += 0.5) {
                if (!isFree(player, straight.add(0, up, 0))) continue;
                next = straight.add(0, up, 0);
                lift = up;
                break;
            }
            if (next == null) break;
            place = next;
        }
        return place;
    }

    private static boolean isFree(Player player, Vec3 place) {
        AABB body = player.getDimensions(player.getPose()).makeBoundingBox(place);
        return player.level.noCollision(player, body.deflate(0.01)) && player.level.getWorldBorder().isWithinBounds(place.x, place.z);
    }

    private static List<LivingEntity> onPath(Player player, Vec3 from, Vec3 to) {
        Vec3 path = to.subtract(from);
        List<LivingEntity> found = new ArrayList<>(Foes.around(player, from.add(path.scale(0.5)), path.length() / 2 + PATH_WIDTH + 1));
        found.removeIf(foe -> {
            Vec3 gap = foe.position().subtract(from);
            double along = path.lengthSqr() < 0.01 ? 0 : Math.max(0, Math.min(1, gap.dot(path) / path.lengthSqr()));
            Vec3 away = gap.subtract(path.scale(along));
            return away.multiply(1, 0, 1).lengthSqr() > PATH_WIDTH * PATH_WIDTH || Math.abs(away.y) > 2.5;
        });
        return found;
    }

    // ---- 신의 심판 ----

    @Override
    void ultimate(Player player, ItemStack stack) {
        Stage.show(Scene.JUDGE, player, JUDGE_TICKS / 20.0, JUDGE_RANGE);
        player.level.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1, 0.8F);
        for (int tick = 25; tick <= JUDGE_TICKS; tick += JUDGE_EVERY) TickEndQueue.add(tick, () -> judge(player, stack));
    }

    /** 가까운 적 여럿 중 하나에게 떨어지고, 옆에 붙어 있는 적도 함께 맞는다. */
    private static void judge(Player player, ItemStack stack) {
        if (!player.isAlive() || player.isRemoved()) return;
        List<LivingEntity> foes = Foes.around(player, player.position(), JUDGE_RANGE);
        if (foes.isEmpty()) return;
        LivingEntity target = foes.get(player.getRandom().nextInt(Math.min(8, foes.size())));
        Vec3 place = target.position();
        Stage.showAt(Scene.JUDGE_BOLT, player, place, 0, 0);
        ModSounds.playAt(player.level, place, ModSounds.ZEUS, 0.7F, 0.9F + player.getRandom().nextFloat() * 0.3F);
        for (LivingEntity foe : Foes.around(player, Foes.middle(target), 2)) MythDamage.strike(player, stack, foe, 6 + 2 * MythGear.rank(stack), true);
    }
}
