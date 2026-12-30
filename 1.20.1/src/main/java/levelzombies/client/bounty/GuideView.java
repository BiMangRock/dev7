package levelzombies.client.bounty;

import com.mojang.math.Axis;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import org.joml.Matrix4f;
import levelzombies.LevelZombies;
import levelzombies.bounty.Notice;
import levelzombies.net.BountyGuide;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;

/** 쫓고 있는 좀비 쪽으로 땅에 이어지는 금빛 발자국과, 화면 왼쪽 위의 나침반 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public final class GuideView {
    private static final ResourceLocation STEP = LevelZombies.id("textures/gui/bounty_step.png");
    /** 발자국은 이만큼 앞까지 이어지고, 좀비가 이보다 가까우면 멈춘다. */
    private static final double AHEAD = 20;
    private static final double CLOSE = 24;
    private static final double STRIDE = 1.1;
    private static final double SIZE = 0.62;
    /** 앞이 막혔을 때 차례로 돌려 보는 각도 */
    private static final int[] TURNS = {0, 30, -30, 60, -60, 90, -90, 120, -120};

    private record Step(Vec3 at, double yaw) {
    }

    private static BountyGuide guide = BountyGuide.OFF;
    private static final List<Step> TRAIL = new ArrayList<>();
    /** 첫 발자국의 차례. 왼발과 오른발이 걸어도 바뀌지 않게 한다. */
    private static int first;
    private static int ticks;

    private GuideView() {
    }

    public static void receive(BountyGuide message) {
        boolean same = message.notice() != null && guide.notice() != null && message.notice().id().equals(guide.notice().id());
        guide = message;
        if (!same) TRAIL.clear();
    }

    // ---- 거리와 방향 ----

    static double distance(Notice notice) {
        Player player = Minecraft.getInstance().player;
        if (player == null || !player.level().dimension().location().equals(notice.world())) return Double.MAX_VALUE;
        return Math.sqrt(player.blockPosition().distSqr(notice.place()));
    }

    /** 북쪽부터 시계 방향으로 0에서 7 */
    static int way(double x, double z) {
        Player player = Minecraft.getInstance().player;
        if (player == null) return 0;
        double turn = Math.toDegrees(Math.atan2(x - player.getX(), player.getZ() - z));
        return Math.floorMod((int) Math.round(turn / 45), 8);
    }

    private static boolean isHere(Player player) {
        return player.level().dimension().location().equals(guide.world());
    }

    // ---- 발자국 ----

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Player player = Minecraft.getInstance().player;
        if (player == null) {
            guide = BountyGuide.OFF;
            TRAIL.clear();
            return;
        }
        ticks++;
        if (guide.notice() == null) return;
        if (!isHere(player)) {
            TRAIL.clear();
            return;
        }
        if (ticks % 4 == 0) extend(player);
    }

    private static void extend(Player player) {
        Vec3 me = player.position();
        if (flat(me, guide.place()) < CLOSE) {
            TRAIL.clear();
            return;
        }
        // 지나온 발자국은 지우고, 길에서 벗어났으면 처음부터 다시 잇는다.
        int nearest = -1;
        double least = 6;
        for (int i = 0; i < TRAIL.size(); i++) {
            double gap = TRAIL.get(i).at.distanceTo(me);
            if (gap < least) {
                least = gap;
                nearest = i;
            }
        }
        if (nearest < 0) {
            TRAIL.clear();
            first = 0;
        } else {
            for (int i = 0; i < nearest; i++) TRAIL.remove(0);
            first += nearest;
        }
        // 좀비가 다른 쪽으로 가면 끝에서부터 고쳐 잇는다.
        if (ticks % 40 == 0 && TRAIL.size() > 4) TRAIL.subList(4, TRAIL.size()).clear();
        Step last = TRAIL.isEmpty() ? new Step(me, toward(me)) : TRAIL.get(TRAIL.size() - 1);
        for (int i = 0; i < 24 && flat(last.at, me) < AHEAD && flat(last.at, guide.place()) > CLOSE; i++) {
            Step next = next(player.level(), last);
            if (next == null) return;
            TRAIL.add(next);
            last = next;
        }
    }

    private static double flat(Vec3 a, Vec3 b) {
        return Math.hypot(a.x - b.x, a.z - b.z);
    }

    private static double toward(Vec3 from) {
        return Math.atan2(guide.place().x - from.x, guide.place().z - from.z);
    }

    /** 땅을 따라 한 걸음. 벽이면 옆으로 돈다. 갈 곳이 없으면 null */
    @Nullable
    private static Step next(Level level, Step from) {
        double straight = toward(from.at);
        for (int turn : TURNS) {
            double yaw = straight + Math.toRadians(turn);
            double x = from.at.x + Math.sin(yaw) * STRIDE, z = from.at.z + Math.cos(yaw) * STRIDE;
            double y = ground(level, x, from.at.y, z);
            if (!Double.isNaN(y)) return new Step(new Vec3(x, y, z), yaw);
        }
        return null;
    }

    /** 한 칸 반까지 올라가고 여섯 칸까지 내려가는 땅의 높이. 물 위로도 이어진다. */
    private static double ground(Level level, double x, double near, double z) {
        for (int y = Mth.floor(near + 1.5); y >= near - 6; y--) {
            BlockPos pos = BlockPos.containing(x, y, z);
            VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
            double top = shape.isEmpty() ? level.getFluidState(pos).isEmpty() ? Double.NaN : 0.9 : shape.max(net.minecraft.core.Direction.Axis.Y);
            if (Double.isNaN(top)) continue;
            double ground = y + top;
            if (ground > near + 1.6) return Double.NaN;
            BlockPos above = BlockPos.containing(x, ground + 0.5, z);
            return level.getBlockState(above).getCollisionShape(level, above).isEmpty() ? ground : Double.NaN;
        }
        return Double.NaN;
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        Player player = Minecraft.getInstance().player;
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || TRAIL.isEmpty() || player == null) return;
        Vec3 eye = event.getCamera().getPosition();
        Matrix4f pose = event.getPoseStack().last().pose();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShaderTexture(0, STEP);
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        double time = (ticks + event.getPartialTick()) / 20;
        for (int i = 0; i < TRAIL.size(); i++) {
            Step step = TRAIL.get(i);
            double far = flat(step.at, player.position());
            double fade = Mth.clamp((far - 0.8) / 1.5, 0, 1) * Mth.clamp((AHEAD + 1 - far) / 7, 0, 1);
            // 빛이 좀비 쪽으로 흘러간다.
            double pulse = 0.5 + 0.5 * Math.max(0, Math.sin(time * 5 - (first + i) * 0.55));
            int alpha = (int) (255 * fade * pulse);
            if (alpha > 4) print(buffer, pose, step, eye, (first + i) % 2 == 0, alpha);
        }
        Tesselator.getInstance().end();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
    }

    private static void print(BufferBuilder buffer, Matrix4f pose, Step step, Vec3 eye, boolean left, int alpha) {
        double sin = Math.sin(step.yaw), cos = Math.cos(step.yaw), side = left ? 0.26 : -0.26;
        for (int[] corner : new int[][]{{-1, -1}, {1, -1}, {1, 1}, {-1, 1}}) {
            double across = side + corner[0] * SIZE / 2, along = corner[1] * SIZE / 2;
            float x = (float) (step.at.x + cos * across + sin * along - eye.x), z = (float) (step.at.z - sin * across + cos * along - eye.z);
            // 발끝이 그림의 위쪽이다.
            buffer.vertex(pose, x, (float) (step.at.y + 0.03 - eye.y), z).uv(corner[0] * (left ? 1 : -1) < 0 ? 0 : 1, corner[1] > 0 ? 0 : 1).color(255, 255, 255, alpha).endVertex();
        }
    }

    // ---- 나침반 ----

    static void drawPanel(Ink ink, float partial) {
        Notice notice = guide.notice();
        Player player = Minecraft.getInstance().player;
        if (notice == null || Minecraft.getInstance().options.renderDebug) return;
        int x = 6, y = 6, wide = 138, high = 36;
        ink.box(x - 1, y - 1, wide + 2, high + 2, 0xFF1A0F0A);
        ink.box(x, y, wide, high, 0xD84A2F1D);
        ink.box(x, y, wide, 1, 0xFFB98552);
        ink.box(x + 3, y + 3, 30, 30, 0xFF8C7A56);
        Portraits.draw(ink, notice.kind(), notice.grade(), x + 3, y + 3, 30, 30, 18);
        ink.push(0, 0, 1);
        ink.forward(300);
        ink.left(notice.badge().alias(), x + 37, y + 4, 0.9F, wide - 41, 0xFFFFE07A, true);
        boolean here = isHere(player);
        double far = flat(player.position(), guide.place());
        int up = (int) Math.round(guide.place().y - player.getY());
        MutableComponent text = Component.literal("");
        if (!here) text.append(Component.translatable("levelzombies.bounty.other_world"));
        else {
            text.append(Component.translatable(guide.sure() ? "levelzombies.bounty.away" : "levelzombies.bounty.last_seen", Math.round(far)));
            if (Math.abs(up) >= 6) text.append(Component.translatable(up > 0 ? "levelzombies.bounty.up" : "levelzombies.bounty.down", Math.abs(up)));
        }
        ink.left(text, x + 37, y + 14, 0.8F, wide - 41, 0xFFE8DCC0, true);
        if (here) compass(ink, player, x + 37, y + 25, wide - 42, partial);
        ink.pop();
    }

    /** 가운데 눈금에 화살표가 오면 바로 앞이다. */
    private static void compass(Ink ink, Player player, int x, int y, int wide, float partial) {
        double turn = Math.toDegrees(Math.atan2(guide.place().x - player.getX(), guide.place().z - player.getZ()));
        float off = Mth.wrapDegrees((float) -turn - player.getViewYRot(partial));
        ink.box(x, y, wide, 7, 0xFF241610);
        for (int i = 1; i < 8; i++) ink.box(x + wide * i / 8, y + (i == 4 ? 1 : 3), 1, i == 4 ? 5 : 2, i == 4 ? 0xFFFFFFFF : 0xFF8A7050);
        // 화면 밖은 가장자리에 붙는다.
        int at = x + wide / 2 + Math.round(Mth.clamp(off / 90, -1, 1) * (wide / 2F - 4));
        boolean front = Math.abs(off) < 90;
        int color = front ? 0xFFFFD23E : 0xFFFF7A4A;
        for (int i = 0; i < 4; i++) ink.box(at - i, y + 1 + i, i * 2 + 1, 1, color);
        ink.box(at, y + 5, 1, 1, color);
    }
}
