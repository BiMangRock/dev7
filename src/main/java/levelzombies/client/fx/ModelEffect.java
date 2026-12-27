package levelzombies.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import levelzombies.client.mob.BoneModel;
import levelzombies.client.mob.Models;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/** 장면에 나오는 모델: 저승문, 뱀, 모루 위의 무기 */
final class ModelEffect extends Effect {
    private record Clip(double at, String name, boolean loop) {
    }

    /** 엔티티의 상태가 장면보다 늦게 올 수 있어서 처음에는 끝났는지 보지 않는다. */
    private static final double ENDS_FROM = 0.3;

    private final String model;
    private final List<Clip> clips = new ArrayList<>();
    @Nullable
    private ResourceLocation skin;
    /** 모델과 이름이 다른 그림. 빛나는 부분도 있다. */
    @Nullable
    private String look;
    private Place place = time -> Vec3.ZERO;
    /** 도 단위의 X, Y, Z 회전 */
    private Place turn = time -> Vec3.ZERO;
    private double[][] scale = {{0, 1}};
    /** 이것이 거짓이 되면 마지막 동작을 하고 사라진다. */
    @Nullable
    private BooleanSupplier lasting;
    private String ending;
    private double ended = -1;

    /** 이때부터 이때까지 위에서부터 조각나 사라진다. */
    private double crumbleFrom = Double.POSITIVE_INFINITY, crumbleTo = Double.POSITIVE_INFINITY;

    ModelEffect(String model) {
        this.model = model;
    }

    /** 모델에 빛나지 않는 다른 그림을 입힌다. */
    ModelEffect skin(ResourceLocation skin) {
        this.skin = skin;
        return this;
    }

    ModelEffect look(String look) {
        this.look = look;
        return this;
    }

    ModelEffect at(Place place) {
        this.place = place;
        return this;
    }

    ModelEffect turn(Place turn) {
        this.turn = turn;
        return this;
    }

    ModelEffect scale(double[]... keys) {
        scale = keys;
        return this;
    }

    ModelEffect time(double from, double to) {
        this.from = from;
        this.to = to;
        return this;
    }

    ModelEffect crumble(double from, double to) {
        crumbleFrom = from;
        crumbleTo = to;
        return this;
    }

    /** at초부터 이 동작을 한다. 시각이 빠른 것부터 넣는다. */
    ModelEffect play(double at, String clip, boolean loop) {
        clips.add(new Clip(at, clip, loop));
        return this;
    }

    /** lasting이 거짓이 되는 순간 ending 동작을 하고 사라진다. */
    ModelEffect until(BooleanSupplier lasting, String ending) {
        this.lasting = lasting;
        this.ending = ending;
        return this;
    }

    @Override
    void draw(Painter painter, double time) {
        BoneModel bones = Models.get(model);
        bones.reset();
        Clip now = null;
        for (Clip clip : clips) if (time >= clip.at) now = clip;
        if (ended < 0 && lasting != null && time > ENDS_FROM && !lasting.getAsBoolean()) ended = time;
        if (ended >= 0) {
            if (time - ended > bones.length(ending)) return;
            now = new Clip(ended, ending, false);
        }
        if (now != null && bones.has(now.name)) bones.play(now.name, (float) (time - now.at), now.loop, 1);
        Vec3 at = place.at(time), angle = turn.at(time);
        float size = (float) track(scale, time);
        PoseStack pose = painter.poseAt(at);
        pose.mulPose(Vector3f.ZP.rotationDegrees((float) angle.z));
        pose.mulPose(Vector3f.YP.rotationDegrees((float) angle.y));
        pose.mulPose(Vector3f.XP.rotationDegrees((float) angle.x));
        pose.scale(size, size, size);
        int light = at.y < 0 ? LightTexture.pack(8, 8) : painter.lightAt(at);
        Painter.solid();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        if (time > crumbleFrom) Models.renderFading(model, (float) clamp((time - crumbleFrom) / (crumbleTo - crumbleFrom)), pose, buffers, light);
        else if (skin == null) Models.render(model, look == null ? model : look, pose, buffers, light);
        else Models.render(model, skin, pose, buffers, light);
        buffers.endBatch();
        // 모델을 그리면 이펙트용 그리기 상태가 풀린다.
        Painter.setUp();
    }
}
