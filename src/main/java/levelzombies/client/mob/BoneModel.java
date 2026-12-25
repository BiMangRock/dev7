package levelzombies.client.mob;

import com.google.gson.Gson;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Vector3f;
import levelzombies.LevelZombies;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** art/mobs가 만든 모델 파일을 읽어 뼈대와 동작을 그린다. 파일의 좌표는 Y가 위, 앞이 -Z, +X가 몸의 오른쪽이다. */
final class BoneModel {
    private static final float RAD = Mth.PI / 180;

    // ---- 파일 모양 ----

    private static final class Track {
        private float[][] rotation;
        private float[][] position;
        private float[][] scale;
    }

    private static final class Clip {
        private float length;
        private Map<String, Track> tracks;
    }

    private static final class Data {
        private int tw;
        private int th;
        private List<GroupData> groups;
        private List<BoxData> cubes;
        private Map<String, Clip> anim;
    }

    private static final class GroupData {
        private String name;
        private String parent;
        private float[] pivot;
        private float[] rot;
    }

    private static final class BoxData {
        private String group;
        private float[] org;
        private float[] size;
        private float infl;
        private int[] uv;
    }

    // ---- 뼈 ----

    static final class Bone {
        private final float[] rest;
        private final float[] offset;
        private final List<Bone> children = new ArrayList<>();
        private ModelPart part;
        final float[] rotation = new float[3];
        final float[] position = new float[3];
        final float[] scale = {1, 1, 1};

        private Bone(float[] rest, float[] offset) {
            this.rest = rest;
            this.offset = offset;
        }

        private void render(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
            if (scale[0] < 0.05F || scale[1] < 0.05F || scale[2] < 0.05F) return;
            pose.pushPose();
            // 게임의 모델 좌표는 X와 Y가 뒤집혀 있다.
            pose.translate(-(offset[0] + position[0]) / 16, -(offset[1] + position[1]) / 16, (offset[2] + position[2]) / 16);
            pose.mulPose(Vector3f.ZP.rotation((rest[2] + rotation[2]) * RAD));
            pose.mulPose(Vector3f.YP.rotation(-(rest[1] + rotation[1]) * RAD));
            pose.mulPose(Vector3f.XP.rotation(-(rest[0] + rotation[0]) * RAD));
            pose.scale(scale[0], scale[1], scale[2]);
            part.render(pose, buffer, light, overlay, red, green, blue, alpha);
            for (Bone child : children) child.render(pose, buffer, light, overlay, red, green, blue, alpha);
            pose.popPose();
        }
    }

    private final Map<String, Bone> bones = new LinkedHashMap<>();
    private final List<Bone> roots = new ArrayList<>();
    private final Map<String, Clip> clips;

    BoneModel(ResourceManager resources, String name) {
        Data data;
        try (Resource file = resources.getResource(LevelZombies.id("mob_models/" + name + ".json"));
             InputStreamReader reader = new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8)) {
            data = new Gson().fromJson(reader, Data.class);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        clips = data.anim;
        Map<String, float[]> pivots = new LinkedHashMap<>();
        for (GroupData group : data.groups) {
            float[] base = group.parent == null ? new float[3] : pivots.get(group.parent);
            Bone bone = new Bone(group.rot, new float[]{group.pivot[0] - base[0], group.pivot[1] - base[1], group.pivot[2] - base[2]});
            pivots.put(group.name, group.pivot);
            bones.put(group.name, bone);
            List<ModelPart.Cube> cubes = new ArrayList<>();
            for (BoxData box : data.cubes) {
                if (!box.group.equals(group.name)) continue;
                cubes.add(new ModelPart.Cube(box.uv[0], box.uv[1], -(box.org[0] + box.size[0] - group.pivot[0]), -(box.org[1] + box.size[1] - group.pivot[1]),
                        box.org[2] - group.pivot[2], box.size[0], box.size[1], box.size[2], box.infl, box.infl, box.infl, false, data.tw, data.th));
            }
            bone.part = new ModelPart(cubes, Map.of());
            if (group.parent == null) roots.add(bone);
            else bones.get(group.parent).children.add(bone);
        }
    }

    Bone bone(String name) {
        return bones.get(name);
    }

    float length(String clip) {
        return clips.get(clip).length;
    }

    void reset() {
        for (Bone bone : bones.values()) {
            for (int i = 0; i < 3; i++) {
                bone.rotation[i] = 0;
                bone.position[i] = 0;
                bone.scale[i] = 1;
            }
        }
    }

    /** 동작을 지금 자세 위에 weight(0~1)만큼 덮는다. 그 동작이 움직이지 않는 뼈는 그대로 둔다. */
    void play(String name, float seconds, boolean loop, float weight) {
        Clip clip = clips.get(name);
        float time = loop ? seconds % clip.length : Math.min(seconds, clip.length);
        clip.tracks.forEach((bone, track) -> {
            Bone target = bones.get(bone);
            blend(target.rotation, track.rotation, time, weight);
            blend(target.position, track.position, time, weight);
            blend(target.scale, track.scale, time, weight);
        });
    }

    private static void blend(float[] now, float[][] keys, float time, float weight) {
        if (keys == null) return;
        int i = 0;
        while (i < keys.length - 2 && time > keys[i + 1][0]) i++;
        float[] from = keys[i];
        float[] to = keys[Math.min(i + 1, keys.length - 1)];
        float part = to[0] == from[0] ? 1 : Mth.clamp((time - from[0]) / (to[0] - from[0]), 0, 1);
        part = part * part * (3 - 2 * part);
        for (int axis = 0; axis < 3; axis++) {
            now[axis] = Mth.lerp(weight, now[axis], Mth.lerp(part, from[axis + 1], to[axis + 1]));
        }
    }

    /** LivingEntityRenderer가 맞춰 놓은 자리에 그린다. 그 좌표에서 발밑은 1.5블록 아래다. */
    void render(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
        pose.pushPose();
        pose.translate(0, 1.5, 0);
        for (Bone root : roots) root.render(pose, buffer, light, overlay, red, green, blue, alpha);
        pose.popPose();
    }
}
