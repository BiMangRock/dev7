package levelzombies.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Matrix4f;
import levelzombies.LevelZombies;
import levelzombies.ability.Tier;
import levelzombies.client.fx.Sprite;
import levelzombies.client.look.Looks;
import levelzombies.bounty.Rank;
import levelzombies.data.Kind;
import levelzombies.client.nemesis.Marks;
import levelzombies.net.NemesisSync;
import levelzombies.net.ZombieSync;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.RenderNameplateEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 머리 위의 등급, 이름, 레벨, 체력바, 신화와 상위 스킬 그림 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public final class HeadLabel {
    static final double RANGE = 24;
    private static final int BAR_WIDTH = 72;
    private static final int BAR_HEIGHT = 7;
    private static final int BAR_TOP = 12;
    private static final int STAR_ROW = 12;
    private static final int MARK = 10;
    private static final int BOUNTY = 10;
    private static final float CLOCK = 2.6F, CLOCK_TOP = -26;
    private static final int BOUNTY_TOP = BAR_TOP + BAR_HEIGHT + 4;
    private static final ResourceLocation ESSENCE = LevelZombies.id("textures/item/essence.png");

    private HeadLabel() {
    }

    @SubscribeEvent
    public static void onRender(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity entity = event.getEntity();
        // 번호가 음수인 것은 부하의 모습을 대신 그리는 몹이다.
        if (!(entity instanceof Zombie) || entity.getId() < 0) return;
        ZombieSync info = ClientZombies.get(entity);
        Minecraft game = Minecraft.getInstance();
        if (info == null || !entity.isAlive() || !Minecraft.renderNames() || entity.isInvisibleTo(game.player)
                || !isInRange(entity, info)) return;

        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(0, (entity.getBbHeight() + 0.65 + extraHeight(entity, info)) * info.bodyScale(), 0);
        pose.mulPose(game.getEntityRenderDispatcher().cameraOrientation());
        pose.scale(-0.025F, -0.025F, 0.025F);

        LABELS.add(new Label(pose.last().pose().copy(), entity, info));
        pose.popPose();
        // 화면 속 몹처럼 세계 밖에서 그리는 것은 뒤에 모아 그릴 때가 없다.
        if (!gathering) draw(event.getMultiBufferSource());
    }

    // ---- 모아 그리기 ----

    /** 이번 프레임에 그릴 머리 위 표시 하나. pose는 이름 줄의 자리다. */
    private record Label(Matrix4f pose, LivingEntity entity, ZombieSync info) {
    }

    private static final List<Label> LABELS = new ArrayList<>();
    private static boolean gathering;

    /** 세계를 그리기 시작할 때 부른다. 이제부터 머리 위 표시는 모아 두었다가 draw에서 한꺼번에 그린다. */
    public static void gather() {
        LABELS.clear();
        gathering = true;
    }

    /** 몹을 다 그린 뒤에 부른다. 체력바, 그림, 글자끼리 모아 그려서 좀비가 많아도 그림을 몇 번만 바꾼다. */
    public static void draw(MultiBufferSource buffers) {
        gathering = false;
        if (LABELS.isEmpty()) return;
        // 가까운 것부터 그려야 겹쳤을 때 뒤의 이름과 그림이 앞의 이름 바탕에 비치지 않는다. 그림을 글자보다 나중에 그리는 것도 그래서다.
        LABELS.sort(Comparator.comparingDouble(label -> Minecraft.getInstance().getEntityRenderDispatcher().distanceToSqr(label.entity)));
        beginBars();
        for (Label label : LABELS) {
            bar(Tesselator.getInstance().getBuilder(), label.pose, label.entity, label.info.barrier() / (label.entity.getMaxHealth() * label.info.healthScale()), 0xFF5C0F1C, 0xFFC92A35, 0xFFFF7A6A);
        }
        endBars();

        Font font = Minecraft.getInstance().font;
        int background = (int) (Minecraft.getInstance().options.getBackgroundOpacity(0.25F) * 255) << 24;
        for (Label label : LABELS) {
            Component name = ZombieText.name(label.entity, label.info);
            int marks = marks(label.info).size() * (MARK + 2);
            font.drawInBatch(name, marks - (font.width(name) + marks) / 2F, 0, 0xFFFFFFFF, false, label.pose, buffers, false, background, LightTexture.FULL_BRIGHT);

            // 체력바보다 조금 앞에 숫자를 쓴다.
            Matrix4f pose = label.pose.copy();
            pose.multiply(Matrix4f.createTranslateMatrix(0, BAR_TOP + 1, -0.5F));
            pose.multiply(Matrix4f.createScaleMatrix(0.65F, 0.65F, 1));
            String health = ZombieText.health(label.entity, label.info);
            font.drawInBatch(health, -font.width(health) / 2F, 0, 0xFFFFFFFF, true, pose, buffers, false, 0, LightTexture.FULL_BRIGHT);
            if (label.info.clock() >= 0) clock(label, font, buffers);
            // 걸린 현상금은 체력바 아래에 정수 그림과 함께 쓴다.
            if (label.info.badge().isWanted()) {
                String amount = String.valueOf(label.info.badge().amount());
                font.drawInBatch(amount, bountyLeft(label.info) + BOUNTY + 2, BOUNTY_TOP + 1, 0xFFFFE07A, false, label.pose, buffers, false, background, LightTexture.FULL_BRIGHT);
            }
        }

        Map<ResourceLocation, List<Image>> images = new LinkedHashMap<>();
        for (Label label : LABELS) {
            for (Image image : images(label)) images.computeIfAbsent(image.texture, texture -> new ArrayList<>()).add(image);
        }
        images.forEach((texture, same) -> {
            VertexConsumer buffer = buffers.getBuffer(RenderType.text(texture));
            for (Image image : same) image.draw(buffer);
        });
        LABELS.clear();
    }

    /** 보물 좀비가 달아나기까지 남은 초. 이름과 그림 위에 크게 쓰고, 시간이 없을수록 붉다. */
    private static void clock(Label label, Font font, MultiBufferSource buffers) {
        int left = label.info.clock();
        String text = String.valueOf(left);
        float beat = left <= 10 ? 0.35F * Math.max(0, 1 - Math.floorMod(System.currentTimeMillis(), 1000) / 300F) : 0;
        Matrix4f pose = label.pose.copy();
        pose.multiply(Matrix4f.createTranslateMatrix(0, CLOCK_TOP, -0.5F));
        pose.multiply(Matrix4f.createScaleMatrix(CLOCK + beat, CLOCK + beat, 1));
        font.drawInBatch(text, -font.width(text) / 2F, -font.lineHeight, left <= 3 ? 0xFFFF3A30 : left <= 10 ? 0xFFFF9040 : 0xFFFFE080, true, pose, buffers, false, 0, LightTexture.FULL_BRIGHT);
    }

    private static float bountyLeft(ZombieSync info) {
        return -(BOUNTY + 2 + Minecraft.getInstance().font.width(String.valueOf(info.badge().amount()))) / 2F;
    }

    /** 모자, 뿔, 머리 장식에 가리지 않게 더 띄운다. */
    private static double extraHeight(LivingEntity entity, ZombieSync info) {
        // 현상금 줄과 전설의 왕관이 들어갈 자리
        double wanted = info.badge().rank() == Rank.LEGEND ? 0.55 : info.badge().isWanted() ? 0.25 : 0;
        NemesisSync mark = Marks.get(entity);
        // 뿔 왕관과 동료의 투구보다 위에 쓴다.
        double worn = mark == null ? 0 : mark.stage() == 3 ? 0.55 : mark.fellows().size() > 3 ? 0.3 : 0;
        return wanted + Math.max(worn, decoration(info));
    }

    private static double decoration(ZombieSync info) {
        if (info.kind() != Kind.NORMAL) return 0.4;
        String body = Looks.body(info);
        // 갓과 두건, 가시관이 높이 솟은 몸
        double tall = "doom".equals(body) || "seal".equals(body) ? 0.7 : "domain".equals(body) || "copy".equals(body) ? 0.35 : 0;
        return Math.max(tall, info.abilities().keySet().stream().anyMatch(ability -> ability.tier == Tier.MYTHIC) ? 0.25 : 0);
    }

    /** 이름표를 단 좀비는 위 글에 이름이 들어가므로 게임의 이름표는 숨긴다. */
    @SubscribeEvent
    public static void onNameplate(RenderNameplateEvent event) {
        if (event.getEntity() instanceof Zombie zombie && ClientZombies.get(zombie) != null
                && isInRange(zombie, ClientZombies.get(zombie))) {
            event.setResult(Event.Result.DENY);
        }
    }

    private static boolean isInRange(LivingEntity zombie, ZombieSync info) {
        double range = ClientZombies.labelRange(info);
        return Minecraft.getInstance().getEntityRenderDispatcher().distanceToSqr(zombie) <= range * range;
    }

    /** 되살아날 수 있으면 해골, 밤의 힘이 깨어 있으면 달을 이름 앞에 붙인다. */
    private static List<Sprite> marks(ZombieSync info) {
        List<Sprite> marks = new ArrayList<>();
        if (info.canRevive()) marks.add(Sprite.of("ic_skull"));
        if (!info.night().isEmpty()) marks.add(Sprite.of("ic_moon"));
        return marks;
    }

    /** 이름 앞의 표시, 등급의 별, 능력 그림 */
    private static List<Image> images(Label label) {
        List<Image> images = new ArrayList<>();
        List<Sprite> marks = marks(label.info);
        float x = -(Minecraft.getInstance().font.width(ZombieText.name(label.entity, label.info)) + marks.size() * (MARK + 2)) / 2F;
        for (Sprite mark : marks) {
            images.add(new Image(mark.texture(), label.pose, x, -1, MARK));
            x += MARK + 2;
        }
        int grade = Looks.grade(label.info);
        for (int i = 0; i < grade; i++) images.add(new Image(Sprite.of("star_" + grade).texture(), label.pose, i * 10 - grade * 5F, -STAR_ROW, 9));
        if (label.info.badge().isWanted()) images.add(new Image(ESSENCE, label.pose, bountyLeft(label.info), BOUNTY_TOP, BOUNTY));
        List<ResourceLocation> icons = AbilityIcons.above(label.info);
        x = -icons.size() * (AbilityIcons.SIZE + 1) / 2F;
        for (ResourceLocation icon : icons) {
            images.add(new Image(icon, label.pose, x, (grade > 0 ? -STAR_ROW : 0) - 2 - AbilityIcons.SIZE, AbilityIcons.SIZE));
            x += AbilityIcons.SIZE + 1;
        }
        return images;
    }

    private record Image(ResourceLocation texture, Matrix4f matrix, float x, float y, float size) {
        private void draw(VertexConsumer buffer) {
            corner(buffer, 0, 1);
            corner(buffer, 1, 1);
            corner(buffer, 1, 0);
            corner(buffer, 0, 0);
        }

        private void corner(VertexConsumer buffer, int u, int v) {
            buffer.vertex(matrix, x + size * u, y + size * v, 0).color(255, 255, 255, 255).uv(u, v).uv2(LightTexture.FULL_BRIGHT).endVertex();
        }
    }

    /** 체력 뒤에 방어막을 잇는다. 둘을 더한 것이 최대 체력을 넘으면 그 길이가 막대를 채운다. */
    public static void drawBar(Matrix4f matrix, LivingEntity entity, float shield, int dark, int middle, int bright) {
        beginBars();
        bar(Tesselator.getInstance().getBuilder(), matrix, entity, shield, dark, middle, bright);
        endBars();
    }

    private static void beginBars() {
        RenderSystem.enableDepthTest();
        RenderSystem.disableTexture();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator.getInstance().getBuilder().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
    }

    private static void endBars() {
        Tesselator.getInstance().end();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.enableTexture();
    }

    private static void bar(BufferBuilder buffer, Matrix4f matrix, LivingEntity entity, float shield, int dark, int middle, int bright) {
        float health = Math.max(0, entity.getHealth() / entity.getMaxHealth());
        Gauge gauge = Gauge.of(entity.getId(), health);
        float whole = Math.max(1, health + shield);
        float left = -BAR_WIDTH / 2F, right = left + BAR_WIDTH, top = BAR_TOP, bottom = top + BAR_HEIGHT;
        float filled = left + BAR_WIDTH * health / whole;

        quad(buffer, matrix, left - 2, top - 1, right + 2, bottom + 1, 0, 0xFF140E1E);
        quad(buffer, matrix, left - 1, top - 2, right + 1, bottom + 2, 0, 0xFF140E1E);
        quad(buffer, matrix, left - 1, top - 1, right + 1, top, -0.05F, 0xFF8B8896);
        quad(buffer, matrix, left, top, right, bottom, -0.05F, 0xFF3A3448);
        quad(buffer, matrix, left, top, left + BAR_WIDTH * (float) gauge.trail() / whole, bottom, -0.1F, 0xFFFFF0D0);
        fill(buffer, matrix, left, filled, dark, middle, bright);
        if (shield > 0) {
            fill(buffer, matrix, filled, filled + BAR_WIDTH * shield / whole, 0xFF2659A8, 0xFF4A9CF0, 0xFFC8ECFF);
            quad(buffer, matrix, filled, top, filled + 1, bottom, -0.25F, 0xFFF0FAFF);
        }
        for (int i = 1; i < 6; i++) quad(buffer, matrix, left + i * 12, top, left + i * 12 + 1, bottom, -0.3F, 0x8C140E1E);
        if (gauge.flashes()) quad(buffer, matrix, left, top, right, bottom, -0.35F, 0xBFFFFFFF);
    }

    /** 위는 밝고 아래는 어두운 막대 */
    private static void fill(BufferBuilder buffer, Matrix4f matrix, float x1, float x2, int dark, int middle, int bright) {
        quad(buffer, matrix, x1, BAR_TOP, x2, BAR_TOP + BAR_HEIGHT, -0.15F, middle);
        quad(buffer, matrix, x1, BAR_TOP, x2, BAR_TOP + 2, -0.2F, bright);
        quad(buffer, matrix, x1, BAR_TOP + BAR_HEIGHT - 1, x2, BAR_TOP + BAR_HEIGHT, -0.2F, dark);
    }

    private static void quad(BufferBuilder buffer, Matrix4f matrix, float x1, float y1, float x2, float y2, float z, int argb) {
        int a = argb >>> 24, r = argb >> 16 & 255, g = argb >> 8 & 255, b = argb & 255;
        buffer.vertex(matrix, x1, y2, z).color(r, g, b, a).endVertex();
        buffer.vertex(matrix, x2, y2, z).color(r, g, b, a).endVertex();
        buffer.vertex(matrix, x2, y1, z).color(r, g, b, a).endVertex();
        buffer.vertex(matrix, x1, y1, z).color(r, g, b, a).endVertex();
    }
}
