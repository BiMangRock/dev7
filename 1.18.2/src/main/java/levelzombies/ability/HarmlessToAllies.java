package levelzombies.ability;

import levelzombies.LevelZombies;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.world.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 블록을 부수지 않고 같은 편도 다치지 않는 폭발 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class HarmlessToAllies {
    private static boolean exploding;

    private HarmlessToAllies() {
    }

    static void explode(Zombie zombie, float power) {
        explode(zombie, zombie.position().add(0, zombie.getBbHeight() * 0.3, 0), power);
    }

    static void explode(Zombie zombie, Vec3 place, float power) {
        Stage.showAt(Scene.EXPLODE, zombie, place, 0, power * 2);
        exploding = true;
        try {
            zombie.level.explode(zombie, place.x, place.y, place.z, power, false, Explosion.BlockInteraction.NONE);
        } finally {
            exploding = false;
        }
    }

    @SubscribeEvent
    public static void onExplode(ExplosionEvent.Detonate event) {
        if (exploding) event.getAffectedEntities().removeIf(Sides::isAlly);
    }
}
