package levelzombies.client.fx;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.math.Matrix4f;
import com.mojang.math.Vector4f;
import levelzombies.LevelZombies;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.IOException;

/** 상자에 블록 같은 결을 입히고, 땅을 파지 않고도 구덩이 안을 보여 주는 셰이더 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class SolidShader {
    private static ShaderInstance shader;

    private SolidShader() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceManager(), LevelZombies.id("solid"), DefaultVertexFormat.NEW_ENTITY), loaded -> shader = loaded);
    }

    static ShaderInstance get() {
        return shader;
    }

    static void closePit() {
        shader.safeGetUniform("PitShape").set(0F, 0F, 0F, 0F);
    }

    /** center는 카메라에서 본 자리. right와 back의 길이는 도안 한 칸의 크기다. */
    static void openPit(Matrix4f matrix, Solid.Pit pit, Vec3 center, Vec3 right, Vec3 back, double unit) {
        shader.safeGetUniform("PitShape").set((float) pit.shape(), (float) pit.wide(), (float) pit.length(), (float) pit.open());
        set("PitCenter", matrix, center, 1);
        set("PitRight", matrix, right.scale(1 / unit), 0);
        set("PitUp", matrix, new Vec3(0, 1, 0), 0);
        set("PitBack", matrix, back.scale(1 / unit), 0);
    }

    private static void set(String name, Matrix4f matrix, Vec3 value, int w) {
        Vector4f turned = new Vector4f((float) value.x, (float) value.y, (float) value.z, w);
        turned.transform(matrix);
        shader.safeGetUniform(name).set(turned.x(), turned.y(), turned.z());
    }
}
