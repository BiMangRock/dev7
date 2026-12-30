package levelzombies.mixin;

import com.mojang.blaze3d.vertex.BufferBuilder;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.SortedMap;

/** 새긴 무기의 반짝임을 게임의 버퍼에 더한다. */
@Mixin(RenderBuffers.class)
public interface RenderBuffersAccess {
    @Accessor("fixedBuffers")
    SortedMap<RenderType, BufferBuilder> levelzombies$fixedBuffers();
}
