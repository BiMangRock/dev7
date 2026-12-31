package levelzombies.client.bounty;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Quaternion;
import com.mojang.math.Vector3f;
import levelzombies.client.ClientZombies;
import levelzombies.data.Kind;
import levelzombies.growth.Gear;
import levelzombies.net.ZombieSync;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;

/** 전단에 그리는 좀비의 얼굴. 세계에는 없는 몹이라 번호가 음수다. */
public final class Portraits {
    private static final int FIRST_ID = -5_000;
    private static final Map<Integer, Zombie> SITTERS = new HashMap<>();

    private Portraits() {
    }

    static void clear() {
        SITTERS.clear();
    }

    @Nullable
    private static Zombie sitter(Kind kind, int grade) {
        Minecraft game = Minecraft.getInstance();
        // 한 몸으로 등급을 바꾸면 승급하는 장면이 끝날 때까지 전 등급으로 보인다.
        int key = kind.ordinal() * 10 + grade;
        Zombie zombie = SITTERS.get(key);
        if (zombie == null || zombie.level != game.level) {
            if (game.level == null) return null;
            zombie = EntityType.ZOMBIE.create(game.level);
            if (zombie == null) return null;
            zombie.setId(FIRST_ID - key);
            if (kind.weapon() != null) zombie.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(kind.weapon()));
            SITTERS.put(key, zombie);
        }
        ClientZombies.receive(new ZombieSync(zombie.getId(), kind, false, false, false, false, grade, 1, 1, 1, 0, true, false, Set.of(), 0, Map.of(), Set.of()));
        return zombie;
    }

    /** 네모 안에 상반신만 그린다. */
    public static void draw(Ink ink, Kind kind, int grade, int x, int y, int wide, int high, float turn) {
        draw(ink, kind, grade, x, y, wide, high, turn, 1.75F, 0.8F, false);
    }

    /** 네모 안에 갑옷과 깃발까지 들어오게 조금 멀리서 그린다. */
    public static void drawFar(Ink ink, Kind kind, int grade, int x, int y, int wide, int high, float turn) {
        draw(ink, kind, grade, x, y, wide, high, turn, 1.45F, 0.56F, true);
    }

    /** foot는 발이 놓이는 높이, size는 키의 크기. 네모의 높이에 견준 값이다. */
    private static void draw(Ink ink, Kind kind, int grade, int x, int y, int wide, int high, float turn, float foot, float size, boolean dressed) {
        Zombie zombie = sitter(kind, grade);
        if (zombie == null) return;
        Gear.dress(zombie, dressed && kind == Kind.NORMAL ? grade : 0);
        // 멀리 있는 좀비처럼 간단한 모습으로 그려지지 않게 곁에 둔다.
        if (Minecraft.getInstance().player != null) zombie.setPos(Minecraft.getInstance().player.position());
        zombie.setYRot(180 + turn);
        zombie.yRotO = zombie.yBodyRot = zombie.yBodyRotO = zombie.yHeadRot = zombie.yHeadRotO = 180 + turn;
        ink.clip(x, y, wide, high);
        paint(zombie, x + wide / 2, y + (int) (high * foot), high * size);
        ink.noClip();
    }

    private static void paint(Zombie zombie, int x, int y, float size) {
        PoseStack view = RenderSystem.getModelViewStack();
        view.pushPose();
        view.translate(x, y, 1050);
        view.scale(1, 1, -1);
        RenderSystem.applyModelViewMatrix();
        PoseStack pose = new PoseStack();
        pose.translate(0, 0, 1000);
        pose.scale(size, size, size);
        Quaternion flip = Vector3f.ZP.rotationDegrees(180);
        Quaternion tilt = Vector3f.XP.rotationDegrees(-8);
        flip.mul(tilt);
        pose.mulPose(flip);
        Lighting.setupForEntityInInventory();
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        tilt.conj();
        dispatcher.overrideCameraOrientation(tilt);
        dispatcher.setRenderShadow(false);
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        RenderSystem.runAsFancy(() -> dispatcher.render(zombie, 0, 0, 0, 0, 1, pose, buffers, LightTexture.FULL_BRIGHT));
        buffers.endBatch();
        dispatcher.setRenderShadow(true);
        view.popPose();
        RenderSystem.applyModelViewMatrix();
        Lighting.setupFor3DItems();
    }
}
