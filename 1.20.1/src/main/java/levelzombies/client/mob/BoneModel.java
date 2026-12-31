package levelzombies.client.mob;

import net.minecraft.core.Direction;
import java.io.InputStream;
import com.mojang.math.Axis;
import com.google.gson.Gson;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import levelzombies.LevelZombies;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** art/mobs가 만든 모델 파일을 읽어 뼈대와 동작을 그린다. 파일의 좌표는 Y가 위, 앞이 -Z, +X가 몸의 오른쪽이다. */
public final class BoneModel {
    private static final float RAD = Mth.PI / 180;
    private static final float SHELL = 0.6F;
    private static final int SHELL_TEXTURE = 32;
    /** 두께가 없는 판의 앞뒤 그림이 겹쳐서 번쩍이지 않게 벌리는 거리 */
    private static final float SHEET = 0.06F;
    /** 두께가 없는 판에 이 값이 적혀 있으면 거의 붙인다. 크게 그려도 옆면이 선으로 보이지 않는다. */
    private static final float FLAT = -1;

    // ---- 파일 모양 ----

    private static final class Track {
        private float[][] rotation;
        private float[][] position;
        private float[][] scale;
        /** 키마다 지나가는 빠르기. smooth인 모델만 갖는다. */
        private transient float[][] rotationSpeed;
        private transient float[][] positionSpeed;
        private transient float[][] scaleSpeed;
    }

    private static final class Clip {
        private float length;
        /** 키가 촘촘해서 사이를 곧게 잇는 동작 */
        private boolean linear;
        private Map<String, Track> tracks;
    }

    private static final class Data {
        private int tw;
        private int th;
        private List<GroupData> groups;
        private List<BoxData> cubes;
        private Map<String, Clip> anim;
        /** 키프레임마다 멈칫하지 않고 이어지는 곡선으로 움직인다. */
        private boolean smooth;
    }

    private static final class GroupData {
        private String name;
        private String parent;
        private float[] pivot;
        private float[] rot;
    }

    private static final class BoxData {
        private String name;
        private String group;
        private float[] org;
        private float[] size;
        private float infl;
        private int[] uv;
        /** 몸을 감싸는 빛을 입히지 않는 상자 */
        private boolean bare;
        /** 이 단계부터 돋는다. 0이면 늘 있다. */
        private int need;
        /** 그림에서 차지하는 점의 수. 크기보다 촘촘하게 그린 상자에만 있다. */
        @Nullable
        private int[] px;

        private float skin(int axis) {
            return px == null ? size[axis] : px[axis];
        }
    }

    // ---- 뼈 ----

    public static final class Bone {
        @Nullable
        final Bone parent;
        private final float[] pivot;
        private final float[] rest;
        private final float[] offset;
        private final List<Bone> children = new ArrayList<>();
        /** 부풀린 상자. 무늬가 흐르는 빛을 이 위에 그린다. 그런 빛을 두르는 몹이 적어서 그릴 때 만든다. */
        private List<Supplier<ModelPart.Cube>> shells = List.of();
        /** 빛을 입힌 상자마다 cubes에서의 번호 */
        private int[] shellOf = {};
        private float tall;
        public final float[] rotation = new float[3];
        public final float[] position = new float[3];
        public final float[] scale = {1, 1, 1};
        /** 있으면 각도 대신 쓰는 회전 */
        @Nullable
        Frame.Turn turn;
        /** 있으면 부모를 따르지 않고 모델 좌표에서 바로 이 자리에 놓는다. 몸에서 떨어져 나간 조각에 쓴다. */
        @Nullable
        Frame place;
        /** solve가 구한, 지금 자세에서 이 뼈가 옮겨 가는 자리 */
        Frame frame = Frame.STILL;
        /** 흩어져 사라질 때 하나씩 빼는 상자와 그 차례 */
        private ModelPart[] single;
        private List<ModelPart.Cube> cubes = List.of();
        /** 살이 벗겨져 가늘어진 상자들. 처음 쓸 때 만든다. */
        @Nullable
        private ModelPart[] thin;
        private final List<Supplier<ModelPart.Cube>> thinner = new ArrayList<>();
        private float[] byHeight;
        private float[] byChance;
        /** 상자마다 모델 전체에서 몇 번째로 남길 것인가. 멀리서는 앞의 것만 그린다. */
        private int[] order;
        private final List<float[]> boxes = new ArrayList<>();
        /** 상자마다 그림에서 차지하는 자리: 왼쪽, 위, 너비, 높이 */
        private final List<int[]> skins = new ArrayList<>();
        /** 빛나는 무늬가 있는 상자. null이면 살펴보지 않았다. */
        private boolean[] lit;
        private final Map<Integer, Drawn> drawn = new HashMap<>();
        private final Map<Integer, Drawn> drawnLit = new HashMap<>();
        private final Map<Integer, Drawn> drawnShell = new HashMap<>();
        /** 달린 뼈는 그리고 이 뼈의 상자만 그리지 않는다. */
        boolean bare;

        private Bone(@Nullable Bone parent, float[] pivot, float[] rest, float[] offset) {
            this.parent = parent;
            this.pivot = pivot;
            this.rest = rest;
            this.offset = offset;
        }

        /** 동작이 없을 때의 기울기 (도) */
        public float rest(int axis) {
            return rest[axis];
        }

        /** 모델 좌표에서 이 뼈가 도는 자리 */
        public float pivot(int axis) {
            return pivot[axis];
        }

        /** 이 뼈에 달린 가장 높은 상자의 높이 */
        float tall() {
            return tall;
        }

        private void move(PoseStack pose) {
            if (place != null) {
                pose.last().pose().set(STAGE);
                pose.last().normal().set(STAGE_NORMAL);
                pose.mulPoseMatrix(place.inGame());
                pose.last().normal().rotate(place.turn().inGame());
                pose.translate(-pivot[0] / 16, -pivot[1] / 16, pivot[2] / 16);
                return;
            }
            // 게임의 모델 좌표는 X와 Y가 뒤집혀 있다.
            pose.translate(-(offset[0] + position[0]) / 16, -(offset[1] + position[1]) / 16, (offset[2] + position[2]) / 16);
            if (turn != null) {
                pose.mulPose(turn.inGame());
            } else {
                pose.mulPose(Axis.ZP.rotation((rest[2] + rotation[2]) * RAD));
                pose.mulPose(Axis.YP.rotation(-(rest[1] + rotation[1]) * RAD));
                pose.mulPose(Axis.XP.rotation(-(rest[0] + rotation[0]) * RAD));
            }
            pose.scale(scale[0], scale[1], scale[2]);
        }

        /** 부모부터 차례로 옮겨 이 뼈의 자리까지 간다. */
        void follow(PoseStack pose) {
            if (parent != null) parent.follow(pose);
            move(pose);
        }

        /** 부모의 자리는 먼저 구해 두어야 한다. */
        private void solve() {
            if (place != null) {
                frame = place;
                return;
            }
            Vec3 at = new Vec3(pivot[0] + position[0], pivot[1] + position[1], pivot[2] + position[2]);
            Frame own = Frame.at(at, turn != null ? turn : angles(), scale[0], scale[1], scale[2], pivot[0], pivot[1], pivot[2]);
            frame = parent == null ? own : parent.frame.then(own);
        }

        Frame.Turn angles() {
            return Frame.Turn.degrees(rest[0] + rotation[0], rest[1] + rotation[1], rest[2] + rotation[2]);
        }

        /** 지금 이 뼈가 도는 자리 */
        Vec3 spot() {
            return frame.spot(pivot[0], pivot[1], pivot[2]);
        }

        /** 부모만 따라 움직였을 때 이 뼈가 도는 자리 */
        Vec3 socket() {
            return base().spot(pivot[0], pivot[1], pivot[2]);
        }

        Frame base() {
            return parent == null ? Frame.STILL : parent.frame;
        }

        boolean isHidden() {
            return isGone() || parent != null && parent.isHidden();
        }

        /** 움직이는 뼈에서 끊고, 이 뼈의 좌표에서 굳은 듯 붙어 있는 것만 그린다. */
        private void renderStill(Set<Bone> moving, PoseStack pose, VertexConsumer buffer) {
            if (!bare) drawn().part.render(pose, buffer, 0, 0, 1, 1, 1, 1);
            for (Bone child : children) {
                if (moving.contains(child)) continue;
                pose.pushPose();
                child.move(pose);
                child.renderStill(moving, pose, buffer);
                pose.popPose();
            }
        }

        private boolean isGone() {
            return scale[0] < 0.05F || scale[1] < 0.05F || scale[2] < 0.05F;
        }

        /** 지금 그릴 상자만 모은 것 */
        private Drawn drawn() {
            return (onlyLit ? drawnLit : drawn).computeIfAbsent(most, count -> {
                List<ModelPart.Cube> left = new ArrayList<>();
                for (int i = 0; i < cubes.size(); i++) if (isKept(i) && (!onlyLit || lit == null || lit[i])) left.add(cubes.get(i));
                return new Drawn(new ModelPart(left, Map.of()), left.isEmpty(), children.stream().allMatch(child -> child.drawn().isNothing()));
            });
        }

        private Drawn drawnShell() {
            return drawnShell.computeIfAbsent(most, count -> {
                List<ModelPart.Cube> left = new ArrayList<>();
                for (int i = 0; i < shells.size(); i++) if (isKept(shellOf[i])) left.add(shells.get(i).get());
                return new Drawn(new ModelPart(left, Map.of()), left.isEmpty(), children.stream().allMatch(child -> child.drawnShell().isNothing()));
            });
        }

        private boolean isKept(int index) {
            return most == EVERY || order[index] < most;
        }

        private void renderShell(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue) {
            Drawn now = drawnShell();
            if (isGone() || now.isNothing() && !skinned) return;
            pose.pushPose();
            move(pose);
            if (!now.empty) now.part.render(pose, buffer, light, overlay, red, green, blue, 1);
            if (!now.bareBelow || skinned) for (Bone child : children) child.renderShell(pose, buffer, light, overlay, red, green, blue);
            pose.popPose();
        }

        /** 위에서부터 gone만큼 살이 벗겨진 상자를 뼈의 굵기로 그린다. */
        private void drawBones(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
            if (thin == null) thin = thinner.stream().map(make -> new ModelPart(List.of(make.get()), Map.of())).toArray(ModelPart[]::new);
            for (int i = 0; i < thin.length; i++) if (isKept(i) && byHeight[i] <= gone) thin[i].render(pose, buffer, light, overlay, red, green, blue, alpha);
        }

        private void render(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
            Drawn now = drawn();
            if (isGone() || now.isNothing() && !skinned) return;
            pose.pushPose();
            move(pose);
            if (!bare && skinned) {
                drawBones(pose, buffer, light, overlay, red, green, blue, alpha);
            } else if (!bare && !now.empty) {
                if (gone <= 0) now.part.render(pose, buffer, light, overlay, red, green, blue, alpha);
                else for (int i = 0; i < single.length; i++) if (isKept(i) && (fromTop ? byHeight[i] : byChance[i]) > gone) single[i].render(pose, buffer, light, overlay, red, green, blue, alpha);
            }
            if (!now.bareBelow || skinned) for (Bone child : children) child.render(pose, buffer, light, overlay, red, green, blue, alpha);
            pose.popPose();
        }
    }

    /** 한 뼈에서 그릴 상자들. empty면 상자가 없고, bareBelow면 달린 뼈에도 없다. */
    private record Drawn(ModelPart part, boolean empty, boolean bareBelow) {
        private boolean isNothing() {
            return empty && bareBelow;
        }
    }

    /** 부모가 없는 뼈가 놓이는 자리. place가 있는 뼈가 쓴다. */
    private static final Matrix4f STAGE = new Matrix4f();
    private static final Matrix3f STAGE_NORMAL = new Matrix3f();
    /** 사라진 상자 대신 그 안의 뼈를 그리는 중인가 */
    private static boolean skinned;

    public static final int EVERY = Integer.MAX_VALUE;
    /** 지금 그리는 모델에서 윤곽을 이루는 상자부터 이만큼만 그린다. */
    private static int most = EVERY;
    /** 빛나는 무늬가 있는 상자만 그린다. */
    private static boolean onlyLit;
    /** 지금 그리는 모델에서 이만큼(0~1)의 상자가 사라졌다. fromTop이면 위에서부터 사라진다. */
    private static float gone;
    private static boolean fromTop;

    private final Map<String, Bone> bones = new LinkedHashMap<>();
    private final List<Bone> roots = new ArrayList<>();
    private final Map<String, Clip> clips;
    /** 상자마다의 가운데 자리 */
    private final List<Vec3> middles = new ArrayList<>();
    private float reach;
    /** 모델이 쓰는 그림의 너비 */
    private final int width;
    private boolean ranked;

    public BoneModel(ResourceManager resources, String name) {
        this(resources, name, box -> true);
    }

    /** 읽어 본 모델의 이름. Models가 아직 안 읽은 것만 미리 읽으려고 본다. */
    static final Set<String> READ = ConcurrentHashMap.newKeySet();

    /** boxes가 고른 이름의 상자만 그린다. */
    public BoneModel(ResourceManager resources, String name, Predicate<String> boxes) {
        this(resources, name, boxes, Integer.MAX_VALUE);
    }

    /** stage보다 높은 단계에서야 돋는 상자는 뺀다. */
    BoneModel(ResourceManager resources, String name, Predicate<String> boxes, int stage) {
        READ.add(name);
        Data data;
        try (InputStream file = resources.open(LevelZombies.id("mob_models/" + name + ".json"));
             InputStreamReader reader = new InputStreamReader(file, StandardCharsets.UTF_8)) {
            data = new Gson().fromJson(reader, Data.class);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        clips = data.anim;
        width = data.tw;
        if (data.smooth) {
            for (Clip clip : clips.values()) {
                for (Track track : clip.tracks.values()) {
                    track.rotationSpeed = speeds(track.rotation);
                    track.positionSpeed = speeds(track.position);
                    track.scaleSpeed = speeds(track.scale);
                }
            }
        }
        float top = 1;
        for (BoxData box : data.cubes) top = Math.max(top, box.org[1] + box.size[1]);
        Map<String, float[]> pivots = new LinkedHashMap<>();
        for (GroupData group : data.groups) {
            float[] base = group.parent == null ? new float[3] : pivots.get(group.parent);
            Bone bone = new Bone(bones.get(group.parent), group.pivot, group.rot, new float[]{group.pivot[0] - base[0], group.pivot[1] - base[1], group.pivot[2] - base[2]});
            pivots.put(group.name, group.pivot);
            bones.put(group.name, bone);
            List<ModelPart.Cube> cubes = new ArrayList<>();
            List<Supplier<ModelPart.Cube>> shells = new ArrayList<>();
            List<Integer> shellOf = new ArrayList<>();
            List<Float> heights = new ArrayList<>(), chances = new ArrayList<>();
            for (BoxData box : data.cubes) {
                if (!box.group.equals(group.name) || box.need > stage || !boxes.test(box.name)) continue;
                bone.tall = Math.max(bone.tall, box.size[1]);
                float left = -(box.org[0] + box.size[0] - group.pivot[0]), above = -(box.org[1] + box.size[1] - group.pivot[1]), front = box.org[2] - group.pivot[2];
                bone.boxes.add(new float[]{left, above, front, left + box.size[0], above + box.size[1], front + box.size[2]});
                for (int axis = 0; axis < 3; axis++) reach = Math.max(reach, Math.max(Math.abs(box.org[axis]), Math.abs(box.org[axis] + box.size[axis])));
                cubes.add(cube(box, group.pivot, box.uv[0], box.uv[1], box.infl, data.tw, data.th));
                bone.skins.add(new int[]{box.uv[0], box.uv[1], (int) Math.ceil(2 * (box.skin(0) + box.skin(2))), (int) Math.ceil(box.skin(1) + box.skin(2))});
                bone.thinner.add(() -> thin(box, group.pivot, data.tw, data.th));
                Vec3 middle = new Vec3(box.org[0] + box.size[0] / 2, box.org[1] + box.size[1] / 2, box.org[2] + box.size[2] / 2);
                middles.add(middle);
                float chance = chance(middles.size());
                chances.add(chance);
                heights.add(0.82F * (1 - (float) middle.y / top) + 0.18F * chance);
                if (box.bare) continue;
                shells.add(() -> cube(box, group.pivot, box.uv[0], box.uv[1], box.infl + SHELL, SHELL_TEXTURE, SHELL_TEXTURE));
                shellOf.add(cubes.size() - 1);
            }
            bone.single = cubes.stream().map(one -> new ModelPart(List.of(one), Map.of())).toArray(ModelPart[]::new);
            bone.cubes = cubes;
            bone.byHeight = floats(heights);
            bone.byChance = floats(chances);
            bone.shells = shells;
            bone.shellOf = shellOf.stream().mapToInt(Integer::intValue).toArray();
            if (group.parent == null) roots.add(bone);
            else bones.get(group.parent).children.add(bone);
        }
    }

    /** 빛나는 그림을 살펴서, 빛을 덧그릴 때 무늬가 있는 상자만 그리게 한다. */
    public void light(ResourceManager resources, ResourceLocation glow) {
        try (InputStream file = resources.open(glow); NativeImage image = NativeImage.read(file)) {
            double scale = image.getWidth() / (double) width;
            for (Bone bone : every()) {
                bone.lit = new boolean[bone.skins.size()];
                for (int i = 0; i < bone.lit.length; i++) bone.lit[i] = isLit(image, bone.skins.get(i), scale);
                bone.drawnLit.clear();
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static boolean isLit(NativeImage image, int[] skin, double scale) {
        int right = (int) Math.min(image.getWidth(), Math.ceil((skin[0] + skin[2]) * scale)), low = (int) Math.min(image.getHeight(), Math.ceil((skin[1] + skin[3]) * scale));
        for (int y = (int) (skin[1] * scale); y < low; y++) {
            for (int x = (int) (skin[0] * scale); x < right; x++) {
                int color = image.getPixelRGBA(x, y);
                if (color >>> 24 != 0 && (color & 0xFFFFFF) != 0) return true;
            }
        }
        return false;
    }

    /** 이름이 같은 뼈가 있으면 bones에는 하나만 있으므로 뼈대를 따라가며 모두 모은다. */
    private List<Bone> every() {
        List<Bone> all = new ArrayList<>(roots);
        for (int i = 0; i < all.size(); i++) all.addAll(all.get(i).children);
        return all;
    }

    /** 겉모습을 재는 칸의 크기 (픽셀) */
    private static final float CELL = 2.5F;

    /** 상자를 줄여 그리기 전에 부른다. 차례를 적지 않은 채로 줄이면 게임이 멈춘다. */
    private void rankIfSimplified() {
        if (most < EVERY && !ranked) rank();
    }

    /**
     * 상자마다 남길 차례를 적는다. 가만히 선 자세에서 아직 안 채워진 칸을 가장 많이 채우는 상자부터 고르므로, 앞의 몇 개만 그려도 윤곽이 남는다.
     */
    void rank() {
        ranked = true;
        keepingPose(this::rankAtRest);
    }

    /** 자세를 바꾸는 일을 한 뒤 지금 자세로 되돌린다. */
    void keepingPose(Runnable work) {
        float[] before = save(null);
        Map<Bone, Frame.Turn> turns = new HashMap<>();
        Map<Bone, Frame> places = new HashMap<>();
        for (Bone bone : bones.values()) {
            if (bone.turn != null) turns.put(bone, bone.turn);
            if (bone.place != null) places.put(bone, bone.place);
        }
        work.run();
        reset();
        pullBack(before, 1);
        turns.forEach((bone, turn) -> bone.turn = turn);
        places.forEach((bone, place) -> bone.place = place);
    }

    private void rankAtRest() {
        reset();
        if (has("idle")) play("idle", 0, true, 1);
        record Pick(Bone bone, int index, int gain) {
        }
        Map<Pick, Set<Long>> cells = new HashMap<>();
        PriorityQueue<Pick> queue = new PriorityQueue<>(Comparator.comparingInt(pick -> -pick.gain));
        for (Bone bone : every()) {
            bone.order = new int[bone.single.length];
            Arrays.fill(bone.order, EVERY - 1);
            if (bone.single.length == 0 || bone.isHidden()) continue;
            PoseStack pose = new PoseStack();
            bone.follow(pose);
            for (int i = 0; i < bone.single.length; i++) {
                Set<Long> filled = cells(bone.boxes.get(i), pose.last().pose());
                Pick pick = new Pick(bone, i, filled.size());
                cells.put(pick, filled);
                queue.add(pick);
            }
        }
        Set<Long> seen = new HashSet<>();
        for (int place = 0; !queue.isEmpty(); ) {
            Pick pick = queue.poll();
            Set<Long> filled = cells.remove(pick);
            filled.removeAll(seen);
            // 앞에서 고른 상자와 겹친 만큼 줄었으면 다시 줄을 선다.
            if (filled.size() < pick.gain) {
                Pick again = new Pick(pick.bone, pick.index, filled.size());
                cells.put(again, filled);
                queue.add(again);
                continue;
            }
            pick.bone.order[pick.index] = place++;
            seen.addAll(filled);
        }
    }

    /** 상자 하나가 차지하는 칸 */
    private static Set<Long> cells(float[] box, Matrix4f matrix) {
        int[] steps = new int[3];
        for (int axis = 0; axis < 3; axis++) steps[axis] = Mth.clamp(Mth.ceil((box[axis + 3] - box[axis]) / CELL * 1.5F), 1, 24);
        Set<Long> cells = new HashSet<>();
        for (int a = 0; a <= steps[0]; a++) {
            for (int b = 0; b <= steps[1]; b++) {
                for (int c = 0; c <= steps[2]; c++) {
                    Vector4f at = new Vector4f(Mth.lerp(a / (float) steps[0], box[0], box[3]) / 16, Mth.lerp(b / (float) steps[1], box[1], box[4]) / 16, Mth.lerp(c / (float) steps[2], box[2], box[5]) / 16, 1);
                    at.mul(matrix);
                    cells.add((long) Mth.floor(at.x() * 16 / CELL) + 1000 << 40 | (long) Mth.floor(at.y() * 16 / CELL) + 1000 << 20 | Mth.floor(at.z() * 16 / CELL) + 1000);
                }
            }
        }
        return cells;
    }

    /** 원점에서 가장 먼 상자까지의 거리 (픽셀). 팔을 뻗는 동작까지 넉넉히 잡는다. */
    public double reach() {
        return reach * 1.5 + 8;
    }

    private static float[] floats(List<Float> values) {
        float[] out = new float[values.size()];
        for (int i = 0; i < out.length; i++) out[i] = values.get(i);
        return out;
    }

    /** 번호마다 정해진 0~1의 아무 값 */
    private static float chance(int index) {
        double value = Math.sin(index * 127.1 + 11.7) * 43758.5453;
        return (float) (value - Math.floor(value));
    }

    private static final Set<Direction> SIDES = Set.of(Direction.values());

    private static ModelPart.Cube cube(BoxData box, float[] pivot, int u, int v, float grow, int width, int height) {
        // 그림의 자리는 크기로 정해지므로, 촘촘한 상자는 그림만 한 상자를 만들어 제 크기로 줄인다.
        if (box.px != null) {
            float[] more = new float[3], corner = new float[3];
            for (int i = 0; i < 3; i++) {
                more[i] = (box.size[i] - box.px[i]) / 2;
                corner[i] = i < 2 ? -(box.org[i] + box.size[i] - pivot[i]) : box.org[i] - pivot[i];
            }
            return new ModelPart.Cube(u, v, corner[0] + more[0], corner[1] + more[1], corner[2] + more[2], box.px[0], box.px[1], box.px[2],
                    more[0] + grow, more[1] + grow, more[2] + grow, false, width, height, SIDES);
        }
        return new ModelPart.Cube(u, v, -(box.org[0] + box.size[0] - pivot[0]), -(box.org[1] + box.size[1] - pivot[1]), box.org[2] - pivot[2],
                box.size[0], box.size[1], box.size[2], thicken(box.size[0], grow), thicken(box.size[1], grow), thicken(box.size[2], grow), false, width, height, SIDES);
    }

    /** 가장 긴 쪽은 두고 나머지를 뼈의 굵기까지 줄인 상자 */
    private static ModelPart.Cube thin(BoxData box, float[] pivot, int width, int height) {
        float longest = Math.max(box.size[0], Math.max(box.size[1], box.size[2]));
        float[] less = new float[3];
        for (int i = 0; i < 3; i++) less[i] = -box.size[i] / 2 * (box.size[i] == longest ? 0.06F : box.size[i] > 3 ? 0.52F : 0.2F);
        return new ModelPart.Cube(box.uv[0], box.uv[1], -(box.org[0] + box.size[0] - pivot[0]), -(box.org[1] + box.size[1] - pivot[1]), box.org[2] - pivot[2],
                box.size[0], box.size[1], box.size[2], less[0], less[1], less[2], false, width, height, SIDES);
    }

    private static float thicken(float size, float grow) {
        if (size != 0) return grow;
        return grow == FLAT ? 0.004F : Math.max(grow, SHEET);
    }

    public Bone bone(String name) {
        return bones.get(name);
    }

    /** 어디에도 달리지 않은 뼈. 움직여도 보이지 않는다. */
    static Bone emptyBone() {
        return new Bone(null, new float[3], new float[3], new float[3]);
    }

    /** 같은 몸을 다르게 꾸민 모델이 base에 있는 동작을 그대로 쓰게 한다. 없는 뼈는 상자 없이 채운다. */
    BoneModel borrow(BoneModel base) {
        base.clips.forEach(clips::putIfAbsent);
        Map<Bone, String> names = new HashMap<>();
        base.bones.forEach((name, bone) -> names.put(bone, name));
        base.bones.forEach((name, bone) -> {
            if (bones.containsKey(name)) return;
            Bone parent = bone.parent == null ? null : bones.get(names.get(bone.parent)), empty = new Bone(parent, bone.pivot, bone.rest, bone.offset);
            empty.single = new ModelPart[0];
            empty.order = new int[0];
            empty.bare = true;
            bones.put(name, empty);
            (parent == null ? roots : parent.children).add(empty);
        });
        return this;
    }

    /** 이름이 같은 뼈의 자세를 other에서 옮겨 온다. */
    void mirror(BoneModel other) {
        bones.forEach((name, bone) -> {
            Bone from = other.bones.get(name);
            if (from == null) return;
            System.arraycopy(from.rotation, 0, bone.rotation, 0, 3);
            System.arraycopy(from.position, 0, bone.position, 0, 3);
            System.arraycopy(from.scale, 0, bone.scale, 0, 3);
        });
    }

    /** 뼈 하나와 거기에 달린 것만, 달린 자리에서 세로축으로 turn도 돌려 그린다. */
    void renderBone(String name, float turn, PoseStack pose, VertexConsumer buffer, int light, int overlay) {
        rankIfSimplified();
        Bone bone = bones.get(name);
        pose.pushPose();
        pose.translate(0, 1.5, 0);
        if (bone.parent != null) bone.parent.follow(pose);
        pose.mulPose(Axis.YP.rotationDegrees(-turn));
        bone.render(pose, buffer, light, overlay, 1, 1, 1, 1);
        pose.popPose();
    }

    /** 이름이 맞는 뼈와 거기에 달린 것을 모두 감춘다. */
    public void hide(Predicate<String> names) {
        bones.forEach((name, bone) -> {
            if (names.test(name)) bone.scale[0] = 0;
        });
    }

    /** 동작이 한 번이라도 움직이는 뼈와, 이름이 맞는 뼈와, 뿌리 */
    Set<Bone> moving(Predicate<String> more) {
        Set<Bone> moving = new LinkedHashSet<>(roots);
        for (Clip clip : clips.values()) for (String name : clip.tracks.keySet()) moving.add(bones.get(name));
        bones.forEach((name, bone) -> {
            if (more.test(name)) moving.add(bone);
        });
        return moving;
    }

    Set<Bone> roots() {
        return new LinkedHashSet<>(roots);
    }

    String nameOf(Bone bone) {
        for (Map.Entry<String, Bone> entry : bones.entrySet()) if (entry.getValue() == bone) return entry.getKey();
        throw new IllegalArgumentException();
    }

    /** 뼈 하나와 함께 움직이는 상자를 그 뼈의 좌표로 그린다. 윤곽을 이루는 상자부터 count개까지만 고른다. */
    void renderStill(Bone bone, Set<Bone> moving, int count, VertexConsumer buffer) {
        if (count < EVERY && !ranked) rank();
        reset();
        simplify(count);
        bone.renderStill(moving, new PoseStack(), buffer);
        simplify(EVERY);
    }

    /** 지금 자세에서 그 뼈의 앞(-Z)이 향하는 쪽. Y가 위이고 +X가 몸의 오른쪽인 모델 좌표다. */
    Vec3 front(String bone) {
        PoseStack pose = new PoseStack();
        bones.get(bone).follow(pose);
        Vector3f front = new Vector3f(0, 0, -1);
        front.mul(pose.last().normal());
        return new Vec3(-front.x(), -front.y(), front.z());
    }

    /** save가 자세를 적는 차례 */
    public Iterable<String> names() {
        return bones.keySet();
    }

    Map<String, Bone> bones() {
        return bones;
    }

    public boolean hasBone(String name) {
        return bones.containsKey(name);
    }

    /** 이 뼈와 여기 달린 것을 그리지 않는다. 다음 {@link #reset}까지다. */
    public void hide(String bone) {
        for (int i = 0; i < 3; i++) bones.get(bone).scale[i] = 0;
    }

    public boolean has(String clip) {
        return clips.containsKey(clip);
    }

    public float length(String clip) {
        return clips.get(clip).length;
    }

    public void reset() {
        for (Bone bone : bones.values()) {
            for (int i = 0; i < 3; i++) {
                bone.rotation[i] = 0;
                bone.position[i] = 0;
                bone.scale[i] = 1;
            }
            bone.turn = null;
            bone.place = null;
        }
    }

    /** 모든 뼈가 지금 자세에서 놓이는 자리를 구한다. */
    void solve() {
        for (Bone bone : bones.values()) bone.solve();
    }

    /** 동작을 지금 자세 위에 weight(0~1)만큼 덮는다. 그 동작이 움직이지 않는 뼈는 그대로 둔다. */
    public void play(String name, float seconds, boolean loop, float weight) {
        play(name, seconds, loop, weight, bone -> true);
    }

    /** only가 고른 이름의 뼈만 움직인다. */
    void play(String name, float seconds, boolean loop, float weight, Predicate<String> only) {
        Clip clip = clips.get(name);
        float time = loop ? seconds % clip.length : Math.min(seconds, clip.length);
        clip.tracks.forEach((bone, track) -> {
            if (!only.test(bone)) return;
            Bone target = bones.get(bone);
            blend(target.rotation, track.rotation, track.rotationSpeed, time, weight, clip.linear);
            blend(target.position, track.position, track.positionSpeed, time, weight, clip.linear);
            blend(target.scale, track.scale, track.scaleSpeed, time, weight, clip.linear);
        });
    }

    /** 지금 자세를 바꾸지 않고 그 위에 weight만큼 동작을 더한다. */
    public void add(String name, float seconds, boolean loop, float weight) {
        Clip clip = clips.get(name);
        float time = loop ? seconds % clip.length : Math.min(seconds, clip.length);
        clip.tracks.forEach((bone, track) -> {
            Bone target = bones.get(bone);
            float[] turned = new float[3], moved = new float[3], grown = {1, 1, 1};
            blend(turned, track.rotation, track.rotationSpeed, time, weight, clip.linear);
            blend(moved, track.position, track.positionSpeed, time, weight, clip.linear);
            blend(grown, track.scale, track.scaleSpeed, time, weight, clip.linear);
            for (int axis = 0; axis < 3; axis++) {
                target.rotation[axis] += turned[axis];
                target.position[axis] += moved[axis];
                target.scale[axis] *= grown[axis];
            }
        });
    }

    private static void blend(float[] now, float[][] keys, @Nullable float[][] speeds, float time, float weight, boolean linear) {
        if (keys == null) return;
        if (speeds != null) {
            glide(now, keys, speeds, time, weight);
            return;
        }
        int i = linear && keys.length > 2 ? Mth.clamp((int) (time / keys[1][0]) - 1, 0, keys.length - 2) : 0;
        while (i < keys.length - 2 && time > keys[i + 1][0]) i++;
        float[] from = keys[i];
        float[] to = keys[Math.min(i + 1, keys.length - 1)];
        float part = to[0] == from[0] ? 1 : Mth.clamp((time - from[0]) / (to[0] - from[0]), 0, 1);
        // 빙글빙글 도는 뼈는 빠르기가 일정해야 끊겨 보이지 않는다.
        if (!linear && Math.abs(to[2] - from[2]) < 100) part = part * part * (3 - 2 * part);
        for (int axis = 0; axis < 3; axis++) {
            now[axis] = Mth.lerp(weight, now[axis], Mth.lerp(part, from[axis + 1], to[axis + 1]));
        }
    }

    // ---- 멈추지 않는 곡선 ----

    /** 앞뒤 구간의 빠르기에서 키를 지나는 빠르기를 정한다. 방향이 바뀌는 키에서만 멈춘다. */
    @Nullable
    private static float[][] speeds(@Nullable float[][] keys) {
        if (keys == null || keys.length < 2) return null;
        int last = keys.length - 1;
        boolean loops = true;
        for (int axis = 1; axis <= 3; axis++) loops &= Math.abs((keys[last][axis] - keys[0][axis]) % 360) < 0.01F;
        float[][] slopes = new float[last][3];
        float step = keys[1][0] - keys[0][0];
        boolean even = loops && keys.length > 6;
        for (int i = 0; i < last; i++) {
            float length = keys[i + 1][0] - keys[i][0];
            even &= Math.abs(length - step) < 0.006F;
            for (int axis = 0; axis < 3; axis++) slopes[i][axis] = length > 0 ? (keys[i + 1][axis + 1] - keys[i][axis + 1]) / length : 0;
        }
        float[][] speeds = new float[keys.length][3];
        // 키가 둘뿐인 것은 태엽처럼 계속 도는 뼈라서 일정한 빠르기로 움직인다.
        for (int i = 0; i <= last; i++) {
            for (int axis = 0; axis < 3; axis++) {
                float before = i > 0 ? slopes[i - 1][axis] : loops ? slopes[last - 1][axis] : last == 1 ? slopes[0][axis] : 0;
                float after = i < last ? slopes[i][axis] : loops ? slopes[0][axis] : last == 1 ? slopes[0][axis] : 0;
                speeds[i][axis] = even ? (before + after) / 2 : before * after <= 0 ? 0 : 2 * before * after / (before + after);
            }
        }
        return speeds;
    }

    private static void glide(float[] now, float[][] keys, float[][] speeds, float time, float weight) {
        int i = 0;
        while (i < keys.length - 2 && time > keys[i + 1][0]) i++;
        float[] from = keys[i], to = keys[i + 1];
        float length = to[0] - from[0];
        float t = length > 0 ? Mth.clamp((time - from[0]) / length, 0, 1) : 1;
        float t2 = t * t, t3 = t2 * t;
        for (int axis = 0; axis < 3; axis++) {
            float value = (2 * t3 - 3 * t2 + 1) * from[axis + 1] + (t3 - 2 * t2 + t) * length * speeds[i][axis]
                    + (3 * t2 - 2 * t3) * to[axis + 1] + (t3 - t2) * length * speeds[i + 1][axis];
            now[axis] = Mth.lerp(weight, now[axis], value);
        }
    }

    // ---- 자세 기억하기 ----

    /** 지금 자세. 동작이 바뀔 때 앞 자세에서 새 자세로 이어 가는 데 쓴다. */
    public float[] save(@Nullable float[] into) {
        float[] pose = into == null ? new float[bones.size() * 9] : into;
        int at = 0;
        for (Bone bone : bones.values()) {
            for (int axis = 0; axis < 3; axis++) {
                pose[at] = bone.rotation[axis];
                pose[at + 3] = bone.position[axis];
                pose[at + 6] = bone.scale[axis];
                at++;
            }
            at += 6;
        }
        return pose;
    }

    /** 지금 자세를 pose 쪽으로 weight(0~1)만큼 되돌린다. 돌던 뼈는 가까운 쪽으로 돈다. */
    public void pullBack(float[] pose, float weight) {
        int at = 0;
        for (Bone bone : bones.values()) {
            for (int axis = 0; axis < 3; axis++) {
                bone.rotation[axis] += Mth.wrapDegrees(pose[at] - bone.rotation[axis]) * weight;
                bone.position[axis] += (pose[at + 3] - bone.position[axis]) * weight;
                bone.scale[axis] += (pose[at + 6] - bone.scale[axis]) * weight;
                at++;
            }
            at += 6;
        }
    }

    /** LivingEntityRenderer가 맞춰 놓은 자리에 그린다. 그 좌표에서 발밑은 1.5블록 아래다. */
    public void render(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
        rankIfSimplified();
        pose.pushPose();
        pose.translate(0, 1.5, 0);
        STAGE.set(pose.last().pose());
        STAGE_NORMAL.set(pose.last().normal());
        for (Bone root : roots) root.render(pose, buffer, light, overlay, red, green, blue, alpha);
        pose.popPose();
    }

    /** 이다음에 그리는 모델은 빛나는 무늬가 있는 상자만 그린다. 다 그린 뒤에는 거짓으로 되돌린다. */
    public static void onlyLit(boolean only) {
        onlyLit = only;
    }

    /** 지금 그리는 상자의 수 */
    public static int simplified() {
        return most;
    }

    /** 이다음에 그리는 모델은 윤곽을 이루는 상자부터 count개만 그린다. 다 그린 뒤에는 EVERY로 되돌린다. */
    public static void simplify(int count) {
        most = count;
    }

    /** 상자가 part(0~1)만큼 흩어져 사라진 몸을 그린다. */
    public void renderFading(float part, boolean top, PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
        if (part >= 1) return;
        gone = part;
        fromTop = top;
        render(pose, buffer, light, overlay, red, green, blue, alpha);
        gone = 0;
    }

    /** 살이 part(0~1)만큼 위에서부터 벗겨진 자리에 드러난 뼈만 그린다. */
    void renderBones(float part, PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
        if (part <= 0) return;
        gone = part;
        skinned = true;
        render(pose, buffer, light, overlay, red, green, blue, alpha);
        skinned = false;
        gone = 0;
    }

    /** 고르게 뽑은 상자들의 가운데 자리. 가만히 선 자세의 모델 좌표다. */
    public List<Vec3> points(int count) {
        List<Vec3> points = new ArrayList<>();
        for (int i = 0; i < count; i++) points.add(middles.get((int) ((long) i * 7919 % middles.size())));
        return points;
    }

    /** 부모가 없는 뼈 하나와 거기에 달린 것만 그린다. 갑옷이나 장식을 몸의 뼈마다 따로 붙일 때 쓴다. */
    public void renderRoot(String root, PoseStack pose, VertexConsumer buffer, int light, int overlay) {
        rankIfSimplified();
        pose.pushPose();
        pose.translate(0, 1.5, 0);
        bones.get(root).render(pose, buffer, light, overlay, 1, 1, 1, 1);
        pose.popPose();
    }

    public void renderShell(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue) {
        rankIfSimplified();
        pose.pushPose();
        pose.translate(0, 1.5, 0);
        for (Bone root : roots) root.renderShell(pose, buffer, light, overlay, red, green, blue);
        pose.popPose();
    }

    /** 지금 자세에서 그 뼈가 도는 자리. Y가 위이고 앞이 -Z인 모델 좌표다. */
    public Vec3 place(String bone) {
        float[] pivot = bones.get(bone).pivot;
        return place(bone, new Vec3(pivot[0], pivot[1], pivot[2]));
    }

    /** 가만히 있을 때 rest에 있던 점이 그 뼈를 따라 옮겨 간 자리 */
    public Vec3 place(String bone, Vec3 rest) {
        PoseStack pose = new PoseStack();
        follow(bone, pose);
        Vector4f place = new Vector4f((float) -rest.x / 16, (float) (1.5 - rest.y / 16), (float) rest.z / 16, 1);
        place.mul(pose.last().pose());
        return new Vec3(-place.x() * 16, (1.5 - place.y()) * 16, place.z() * 16);
    }

    /** 이다음에 그리는 것이 뼈의 지금 움직임을 따라가게 한다. 그릴 것의 좌표는 이 모델과 같다. */
    public void follow(String bone, PoseStack pose) {
        Bone target = bones.get(bone);
        pose.translate(0, 1.5, 0);
        target.follow(pose);
        pose.translate(target.pivot[0] / 16, target.pivot[1] / 16 - 1.5, -target.pivot[2] / 16);
    }
}
