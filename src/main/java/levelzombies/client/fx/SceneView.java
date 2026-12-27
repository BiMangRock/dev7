package levelzombies.client.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** 재생 중인 장면 하나 */
final class SceneView {
    private final List<Effect> effects = new ArrayList<>();
    private final double start;
    private final Spot spot;
    private final Vec3 origin;
    final int source;
    /** 시전이 끊기거나 시전하던 몹이 죽으면 지워지는가 */
    final boolean cancelable;
    private int followed = -1;
    private boolean turning;
    private boolean endless;
    private Weight weight;

    SceneView(Spot spot, Vec3 origin, int source, boolean cancelable, double start) {
        this.spot = spot;
        this.origin = origin;
        this.source = source;
        this.cancelable = cancelable;
        // 시전이 끊기면 지워지는 장면은 앞으로 올 공격을 알리는 것이다.
        weight = cancelable ? Weight.NEEDED : Weight.PASSING;
        this.start = start;
    }

    SceneView add(Effect... more) {
        effects.addAll(List.of(more));
        return this;
    }

    /** 장면이 그 몹을 따라다닌다. */
    SceneView follow(int entity) {
        followed = entity;
        return this;
    }

    /** 따라다니면서 그 몹이 보는 쪽을 앞으로 삼는다. */
    SceneView face(int entity) {
        turning = true;
        return follow(entity);
    }

    /** 지울 때까지 계속된다. */
    SceneView forever() {
        endless = true;
        return this;
    }

    /** 장면이 너무 많을 때 먼저 지워도 되는가 */
    enum Weight {DECOR, PASSING, NEEDED}

    /** 꾸미기만 하는 장면이면 DECOR, 공격이 올 자리를 알리는 장면이면 NEEDED */
    SceneView weigh(Weight weight) {
        this.weight = weight;
        return this;
    }

    Weight weight() {
        return endless ? Weight.NEEDED : weight;
    }

    /** 장면 안의 방향과 거리를 세계의 것으로 바꾼다. */
    Vec3 wayOf(Vec3 local) {
        return spot.turn(local);
    }

    /** 장면 안에서 앞이 향한 각도를 세계의 것으로 바꾼다 (라디안). */
    double turnOf(double turn) {
        Vec3 front = spot.turn(new Vec3(-Math.sin(turn), 0, -Math.cos(turn)));
        return Math.atan2(-front.x, -front.z);
    }

    Vec3 local(Vec3 world) {
        return spot.toLocal(world);
    }

    /** 움직이는 몹의 height 비율 높이. 사라지면 마지막 자리에 남는다. */
    Effect.Place on(Entity entity, double height) {
        Vec3[] last = {entity.position().add(0, entity.getBbHeight() * height, 0)};
        return time -> {
            if (entity.isAlive()) last[0] = position(entity, Minecraft.getInstance().getFrameTime()).add(0, entity.getBbHeight() * height, 0);
            return spot.toLocal(last[0]);
        };
    }

    static Vec3 position(Entity entity, float partialTick) {
        return new Vec3(Mth.lerp(partialTick, entity.xOld, entity.getX()), Mth.lerp(partialTick, entity.yOld, entity.getY()),
                Mth.lerp(partialTick, entity.zOld, entity.getZ()));
    }

    boolean isOver(double now) {
        if (endless) return false;
        Entity caster = cancelable ? Minecraft.getInstance().level.getEntity(source) : null;
        if (cancelable && (caster == null || !caster.isAlive())) return true;
        for (Effect effect : effects) if (now - start < effect.to) return false;
        return true;
    }

    boolean isNear(Vec3 camera, double range) {
        return origin.distanceToSqr(camera) < range * range || followed >= 0;
    }

    /** 바닥 그림부터 차례로 그려야 겹쳤을 때 자연스럽다. */
    void draw(Painter painter, double now, float partialTick, boolean ground) {
        if (followed >= 0) {
            Entity entity = Minecraft.getInstance().level.getEntity(followed);
            if (entity != null) {
                spot.moveTo(position(entity, partialTick));
                if (turning) spot.turnTo(entity.getViewYRot(partialTick));
            }
        }
        painter.moveTo(spot);
        for (Effect effect : effects) {
            boolean flat = effect instanceof Effect.Decal || effect instanceof Effect.Lane;
            if (flat == ground && effect.isShown(now - start)) effect.draw(painter, now - start);
        }
    }
}
