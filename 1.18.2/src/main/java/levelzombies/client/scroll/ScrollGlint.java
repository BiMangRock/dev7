package levelzombies.client.scroll;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexMultiConsumer;
import levelzombies.LevelZombies;
import levelzombies.mixin.RenderBuffersAccess;
import levelzombies.scroll.Engraving;
import levelzombies.scroll.Rune;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.ItemStack;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;

/** 새긴 무기의 반짝임. 인챈트가 없어도 반짝이고, 보라색 대신 그 보스의 색이다. */
public final class ScrollGlint extends RenderType {
    /** 평면 그림의 무기와, 모델로 그리는 신화 무기 */
    private static final Map<Engraving, RenderType> ITEMS = new EnumMap<>(Engraving.class);
    private static final Map<Engraving, RenderType> MODELS = new EnumMap<>(Engraving.class);

    /** 지금 그리는 아이템에 새겨진 힘 */
    @Nullable
    private static Engraving drawing;

    static {
        for (Engraving kind : Engraving.values()) {
            ITEMS.put(kind, glint(kind, false));
            MODELS.put(kind, glint(kind, true));
        }
    }

    private ScrollGlint(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sorted, Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sorted, setup, clear);
    }

    private static RenderType glint(Engraving kind, boolean model) {
        return create("levelzombies_" + (model ? "model_" : "") + "glint_" + kind.id(), DefaultVertexFormat.POSITION_TEX, VertexFormat.Mode.QUADS, 256, false, false,
                CompositeState.builder().setShaderState(model ? RENDERTYPE_ENTITY_GLINT_DIRECT_SHADER : RENDERTYPE_GLINT_DIRECT_SHADER)
                        .setTextureState(new TextureStateShard(LevelZombies.id("textures/misc/glint_" + kind.id() + ".png"), true, false))
                        .setWriteMaskState(COLOR_WRITE).setCullState(NO_CULL).setDepthTestState(EQUAL_DEPTH_TEST).setTransparencyState(GLINT_TRANSPARENCY)
                        .setTexturingState(model ? ENTITY_GLINT_TEXTURING : GLINT_TEXTURING).createCompositeState(false));
    }

    /** 다른 것과 섞어 그릴 수 있게 저마다 자기 버퍼를 준다. 몸을 다 그린 뒤에 그려지도록 맨 뒤에 넣는다. */
    public static void register() {
        var buffers = ((RenderBuffersAccess) Minecraft.getInstance().renderBuffers()).levelzombies$fixedBuffers();
        for (Map<Engraving, RenderType> types : List.of(ITEMS, MODELS)) for (RenderType type : types.values()) buffers.put(type, new BufferBuilder(type.bufferSize()));
    }

    // ---- 게임이 아이템을 그릴 때 ----

    public static void begin(ItemStack stack) {
        Rune rune = Rune.in(stack);
        drawing = rune == null ? null : rune.kind();
    }

    public static void end() {
        drawing = null;
    }

    /** 새긴 것을 그리고 있으면 그 보스의 반짝임을 입힌 버퍼. 아니면 null */
    @Nullable
    public static VertexConsumer cover(MultiBufferSource buffers, RenderType type) {
        return drawing == null ? null : VertexMultiConsumer.create(buffers.getBuffer(ITEMS.get(drawing)), buffers.getBuffer(type));
    }

    // ---- 신화 무기 ----

    /** 모델의 몸에만 반짝임을 입힌다. 몸은 맨 먼저 그린다. */
    public static MultiBufferSource cover(ItemStack stack, MultiBufferSource buffers) {
        Rune rune = Rune.in(stack);
        if (rune == null) return buffers;
        boolean[] covered = {false};
        return type -> {
            if (covered[0]) return buffers.getBuffer(type);
            covered[0] = true;
            return VertexMultiConsumer.create(buffers.getBuffer(MODELS.get(rune.kind())), buffers.getBuffer(type));
        };
    }
}
