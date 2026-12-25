package levelzombies.mixin;

import levelzombies.ability.BodySize;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** 검의 조준과 화살이 맞았는지를 커진 몸에 맞춰 계산한다. */
@Mixin(ProjectileUtil.class)
public class ProjectileUtilMixin {
    private static final String AIM = "getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;";
    private static final String SHOT = "getEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;F)Lnet/minecraft/world/phys/EntityHitResult;";

    @Redirect(method = {AIM, SHOT}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;getBoundingBox()Lnet/minecraft/world/phys/AABB;"))
    private static AABB levelzombies$hitBox(Entity entity) {
        return BodySize.hitBox(entity);
    }

    /** 원래 상자는 벗어났지만 커진 몸은 닿는 좀비도 후보에 넣는다. */
    @Redirect(method = {AIM, SHOT}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"))
    private static List<Entity> levelzombies$candidates(Level level, Entity except, AABB box, Predicate<? super Entity> filter) {
        List<Entity> found = level.getEntities(except, box, filter);
        List<Entity> grown = level.getEntities(except, box.inflate(BodySize.MAX_GROWTH), entity ->
                BodySize.scale(entity) > 1 && !entity.getBoundingBox().intersects(box)
                        && BodySize.hitBox(entity).intersects(box) && filter.test(entity));
        if (grown.isEmpty()) return found;
        List<Entity> all = new ArrayList<>(found);
        all.addAll(grown);
        return all;
    }
}
