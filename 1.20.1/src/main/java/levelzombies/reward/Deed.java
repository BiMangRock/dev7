package levelzombies.reward;

import levelzombies.myth.Foes;
import levelzombies.net.Network;
import levelzombies.net.Vision;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Consumer;

/** 유물로 벌인, 여러 틱에 걸쳐 흐르는 일. 저장하지 않는다. */
abstract class Deed {
    /** 불러온 땅은 이보다 넓을 수 없다. */
    private static final double FARTHEST = 512;

    final ServerPlayer player;
    final ServerLevel level;
    int age;

    Deed(ServerPlayer player) {
        this.player = player;
        level = player.serverLevel();
    }

    /** 한 틱. 끝났으면 false */
    abstract boolean tick();

    /** 끝까지 갔든 끊겼든 한 번 불린다. */
    void end() {
    }

    /** 쓴 사람이 죽거나 다른 차원으로 가면 끊기는가 */
    boolean isBound() {
        return true;
    }

    /** 보고 있는 모두에게 알린다. */
    static void show(ServerPlayer player, Vision.Kind kind, Vec3 origin, double number, Vec3... places) {
        Network.vision((Entity) player, new Vision(kind, player.getId(), player.getId(), origin, (float) number, List.of(places)));
    }

    // ---- 자리와 상대 ----

    /** 바닥의 한 자리에서 옆으로 radius 안, 위아래로 high 안의 적 */
    static List<LivingEntity> foes(ServerPlayer player, Vec3 center, double radius, double high) {
        double reach = Math.min(FARTHEST, radius);
        return player.level().getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(reach, high, reach),
                foe -> Foes.isFoe(player, foe) && flat(foe.position(), center) <= radius + foe.getBbWidth() / 2);
    }

    static double flat(Vec3 a, Vec3 b) {
        return a.subtract(b).horizontalDistance();
    }

    /** 바라보는 적의 발밑, 없으면 바라보는 바닥 */
    static Vec3 aim(ServerPlayer player, double reach) {
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        BlockHitResult wall = player.level().clip(new ClipContext(eye, eye.add(look.scale(reach)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 end = wall.getType() == HitResult.Type.MISS ? eye.add(look.scale(reach)) : wall.getLocation().subtract(look.scale(0.1));
        LivingEntity seen = null;
        for (LivingEntity foe : player.level().getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(1), foe -> Foes.isFoe(player, foe))) {
            if (foe.getBoundingBox().inflate(0.5).clip(eye, end).isPresent() && (seen == null || foe.distanceToSqr(player) < seen.distanceToSqr(player))) seen = foe;
        }
        return ground(player, seen != null ? seen.position() : end);
    }

    /** 그 아래의 바닥. 너무 깊으면 쓴 사람의 높이 */
    static Vec3 ground(ServerPlayer player, Vec3 place) {
        BlockHitResult floor = player.level().clip(new ClipContext(place.add(0, 0.5, 0), place.add(0, -24, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return floor.getType() == HitResult.Type.MISS ? new Vec3(place.x, player.getY(), place.z) : floor.getLocation();
    }

    /** 수평으로 가는 쪽. 겹쳐 있으면 쓴 사람이 보는 쪽 */
    static Vec3 away(ServerPlayer player, Vec3 from, LivingEntity foe) {
        Vec3 gap = foe.position().subtract(from).multiply(1, 0, 1);
        return gap.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0, player.getYRot()) : gap.normalize();
    }

    // ---- 여럿이 함께 쓰는 일 ----

    /** 적이 아주 많으면 한 틱에 조금씩 나눠 때린다. */
    static final class Sweep extends Deed {
        private static final int EACH = 64;

        private final List<LivingEntity> foes;
        private final Consumer<LivingEntity> act;
        private int next;

        Sweep(ServerPlayer player, List<LivingEntity> foes, Consumer<LivingEntity> act) {
            super(player);
            this.foes = foes;
            this.act = act;
        }

        @Override
        boolean tick() {
            for (int end = Math.min(foes.size(), next + EACH); next < end; next++) if (foes.get(next).isAlive()) act.accept(foes.get(next));
            return next < foes.size();
        }
    }

    /** 적 하나를 정한 칸만큼 밀어낸다. 벽에 막히면 거기까지고, 불러오지 않은 땅으로는 가지 않는다. */
    static final class Shove extends Deed {
        private static final double FASTEST = 1.6;
        private static final int HOP = 3;

        private final LivingEntity foe;
        private final Vec3 step;
        private final int ticks;

        private Shove(ServerPlayer player, LivingEntity foe, Vec3 way, double blocks) {
            super(player);
            this.foe = foe;
            ticks = (int) Math.min(1200, Math.max(8, Math.ceil(blocks / FASTEST)));
            step = way.scale(Math.min(blocks / ticks, FASTEST));
        }

        /** 보스와 밀리지 않는 적은 그대로 둔다. */
        static void start(ServerPlayer player, LivingEntity foe, Vec3 way, double blocks) {
            if (blocks < 0.1 || !foe.isAlive() || Foes.isBoss(foe)) return;
            Deeds.drop(deed -> deed instanceof Shove shove && shove.foe == foe);
            Deeds.add(new Shove(player, foe, way, blocks));
        }

        @Override
        boolean tick() {
            Vec3 next = foe.position().add(step);
            if (!foe.isAlive() || foe.isRemoved() || age > ticks || !foe.level().isLoaded(BlockPos.containing(next))) return false;
            foe.setDeltaMovement(step.x, age <= HOP ? 0.3 : Mth.clamp(foe.getDeltaMovement().y, -1, 0.3), step.z);
            foe.hasImpulse = true;
            foe.fallDistance = 0;
            return true;
        }

        @Override
        void end() {
            if (foe.isAlive()) foe.setDeltaMovement(foe.getDeltaMovement().multiply(0.2, 1, 0.2));
        }

        @Override
        boolean isBound() {
            return false;
        }
    }
}
