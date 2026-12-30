package levelzombies.client.myth;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector4f;
import levelzombies.client.fx.EffectScreen;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/** 화면에 그린 신화 아이템이 세계의 어디에 있는지. 잔상과 불꽃을 무기에 맞춰 그릴 때 쓴다. */
public final class Held {
    /** 이보다 오래된 자리는 쓰지 않는다. */
    private static final double KEEP = 0.3;
    /** 손에 든 것만 따로 그릴 때의 시야각의 절반 */
    private static final double HAND_FOV = Math.tan(Math.toRadians(35));

    private static final Map<Integer, Held> ALL = new HashMap<>();
    /** 지금 그리고 있는 아이템을 든 몹 */
    @Nullable
    public static LivingEntity holder;

    private Vec3 hand = Vec3.ZERO;
    private Vec3 tip = Vec3.ZERO;
    private double seenAt;

    private Held() {
    }

    @Nullable
    public static Held of(int entity) {
        Held held = ALL.get(entity);
        return held == null || EffectScreen.now() - held.seenAt > KEEP ? null : held;
    }

    public Vec3 hand() {
        return hand;
    }

    public Vec3 tip() {
        return tip;
    }

    public static void clear() {
        ALL.clear();
        holder = null;
    }

    /** pose는 무기의 좌표. height와 front는 무기 끝의 자리(1/16블록) */
    static void remember(PoseStack pose, boolean firstPerson, double[] tip) {
        // 아이템 창에 그리는 인형은 세계에 없다.
        if (!(holder instanceof Player) || Minecraft.getInstance().screen != null) return;
        Held held = ALL.computeIfAbsent(holder.getId(), id -> new Held());
        held.hand = toWorld(pose, 0, 0, 0, firstPerson);
        held.tip = toWorld(pose, tip[0], tip[1], tip[2], firstPerson);
        held.seenAt = EffectScreen.now();
    }

    private static Vec3 toWorld(PoseStack pose, double x, double y, double z, boolean firstPerson) {
        Vector4f place = new Vector4f((float) x / 16, (float) y / 16, (float) z / 16, 1);
        place.transform(pose.last().pose());
        Minecraft game = Minecraft.getInstance();
        Camera camera = game.gameRenderer.getMainCamera();
        double wide = firstPerson ? Math.tan(Math.toRadians(game.options.fov / 2)) / HAND_FOV : 1;
        // 화면 좌표는 오른쪽이 +X, 위가 +Y, 앞이 -Z다.
        Vec3 left = new Vec3(camera.getLeftVector()), up = new Vec3(camera.getUpVector()), look = new Vec3(camera.getLookVector());
        return camera.getPosition().add(left.scale(-place.x() * wide)).add(up.scale(place.y() * wide)).add(look.scale(-place.z()));
    }
}
