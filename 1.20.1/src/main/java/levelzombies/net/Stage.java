package levelzombies.net;

import levelzombies.ability.Abilities;
import levelzombies.ability.Ability;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/** 서버에서 장면을 시작하는 곳. 보고 있는 플레이어 모두에게 알린다. */
public final class Stage {
    private Stage() {
    }

    public static void show(Scene scene, Entity source) {
        show(scene, source, 0, 0);
    }

    public static void show(Scene scene, Entity source, double seconds, double number) {
        show(scene, source, null, seconds, number, List.of());
    }

    /** 자리나 상대가 있으면 그쪽이 장면의 앞이 된다. */
    public static void show(Scene scene, Entity source, @Nullable Entity target, double seconds, double number, List<Vec3> places) {
        Vec3 toward = !places.isEmpty() ? places.get(places.size() / 2) : target != null ? target.position() : null;
        float yaw = source instanceof LivingEntity living ? living.yBodyRot : source.getYRot();
        if (toward != null && toward.subtract(source.position()).multiply(1, 0, 1).lengthSqr() > 0.01) yaw = yawTo(source.position(), toward);
        send(scene, source, target, source.position(), yaw, seconds, number, places);
    }

    /** 몹이 아니라 땅의 한 자리에서 벌어지는 장면 */
    public static void showAt(Scene scene, Entity source, Vec3 place, double seconds, double number) {
        send(scene, source, null, place, 0, seconds, number, List.of());
    }

    /** 날아가는 것처럼 몸 밖의 한 자리에서 시작하는 장면 */
    public static void showFrom(Scene scene, Entity source, @Nullable Entity target, Vec3 start, double seconds, List<Vec3> places) {
        send(scene, source, target, start, places.isEmpty() ? 0 : yawTo(start, places.get(0)), seconds, 0, places);
    }

    /** from에서 벌어지고 toward 쪽이 앞인 장면. 시전한 뒤 자리를 옮기는 스킬에 쓴다. */
    public static void showFrom(Scene scene, Entity source, Vec3 from, Vec3 toward, double seconds, double number, List<Vec3> places) {
        send(scene, source, null, from, yawTo(from, toward), seconds, number, places);
    }

    /** 좀비들이 place로 모여 합쳐지는 장면. places에는 자리 대신 모이는 좀비의 번호를 X에 적는다. */
    public static void gather(Entity source, @Nullable Entity owner, Vec3 place, double seconds, int rise, List<? extends Entity> crew) {
        send(Scene.OVERLORD_READY, source, owner, place, 180, seconds, rise, crew.stream().map(one -> new Vec3(one.getId(), 0, 0)).toList());
    }

    /** 던진 주사위가 굴러가 얻을 능력을 보여 주는 장면. places에는 자리 대신 능력의 번호를 X에 적는다. */
    public static void dice(LivingEntity source, int face, List<Ability> won) {
        List<Ability> all = List.copyOf(Abilities.all());
        send(Scene.DICE, source, null, source.position(), source.yBodyRot, 0, face, won.stream().map(ability -> new Vec3(all.indexOf(ability), 0, 0)).toList());
    }

    /** 자리와 상관없이 온 서버의 모두에게 보이는 장면 */
    public static void showAll(Scene scene, Entity source, double seconds, double number) {
        if (!source.level().isClientSide) Network.showAll(new Show(scene, source.getId(), -1, source.position(), 0, (float) seconds, (float) number, List.of()));
    }

    private static void send(Scene scene, Entity source, @Nullable Entity target, Vec3 origin, float yaw, double seconds, double number, List<Vec3> places) {
        if (source.level().isClientSide) return;
        Network.show(source, new Show(scene, source.getId(), target == null ? -1 : target.getId(), origin, yaw, (float) seconds, (float) number, places));
    }

    public static float yawTo(Vec3 from, Vec3 to) {
        return (float) Math.toDegrees(Math.atan2(from.x - to.x, to.z - from.z));
    }
}
