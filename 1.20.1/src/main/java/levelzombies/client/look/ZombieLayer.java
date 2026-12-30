package levelzombies.client.look;

import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.client.ClientZombies;
import levelzombies.client.fx.EffectScreen;
import levelzombies.client.mob.Costume;
import levelzombies.client.mob.Detail;
import levelzombies.growth.Gear;
import levelzombies.net.ZombieSync;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.ZombieVillagerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** 일반 좀비 위에 덧그리는 등급 갑옷, 신화 장식, 몸을 감싸는 빛 */
final class ZombieLayer<T extends Zombie, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    /** 맨몸과 갑옷 위를 감싸는 껍질 */
    private final HumanoidModel<T> shell = shell(0.6F);
    private final HumanoidModel<T> armoredShell = shell(1.3F);

    ZombieLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    private static <T extends Zombie> HumanoidModel<T> shell(float grow) {
        return new HumanoidModel<>(LayerDefinition.create(HumanoidModel.createMesh(new CubeDeformation(grow), 0), 32, 32).bakeRoot());
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T zombie, float walk, float walkAmount, float partial,
                       float age, float headYaw, float headPitch) {
        ZombieSync info = ClientZombies.get(zombie);
        if (info == null) return;
        String costume = zombie.isInvisible() ? null : Looks.costume(zombie);
        boolean bare = Looks.takeBare(zombie);
        if (costume != null && (bare || !Looks.replacesBody(zombie))) {
            EntityRenderDispatcher views = Minecraft.getInstance().getEntityRenderDispatcher();
            int step = Detail.crowdStep(zombie, Math.sqrt(views.distanceToSqr(zombie)), Costume.AWAY);
            Costume.of(costume, !bare).draw(pose, buffers, light, LivingEntityRenderer.getOverlayCoords(zombie, 0), step, EffectScreen.now() + zombie.getId() * 0.37, bone -> attach(bone, pose));
        }
        List<Decoration> armors = new ArrayList<>(ARMOR.length);
        for (EquipmentSlot slot : ARMOR) {
            Decoration armor = Gear.isGear(zombie.getItemBySlot(slot)) ? Looks.armor(Looks.grade(info), slot) : null;
            if (armor != null) armors.add(armor);
        }
        boolean armored = !armors.isEmpty();
        if (armored) Decoration.render(armors, pose, buffers, light, bone -> attach(bone, pose));
        if (zombie.isInvisible()) return;

        Decoration mythic = Looks.mythic(info);
        if (mythic != null) mythic.render(pose, buffers, light, bone -> attach(bone, pose));

        Set<Aura> auras = Aura.of(info);
        if (armored && Looks.grade(info) >= 5) auras.add(Aura.ENCHANT);
        HumanoidModel<T> model = armored ? armoredShell : shell;
        getParentModel().copyPropertiesTo(model);
        model.hat.visible = false;
        for (Aura aura : auras) {
            float brightness = aura.brightness();
            model.renderToBuffer(pose, aura.buffer(buffers), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, brightness, brightness, brightness, 1);
        }
    }

    private void attach(String bone, PoseStack pose) {
        M model = getParentModel();
        if (model.young) {
            // 게임이 아기의 머리와 몸을 줄이는 방식
            boolean head = bone.equals("head");
            float scale = head ? 0.75F : 0.5F;
            pose.scale(scale, scale, scale);
            pose.translate(0, head ? 1 : 1.5, 0);
        }
        ModelPart part = switch (bone) {
            case "head" -> model.head;
            case "right_arm" -> model.rightArm;
            case "left_arm" -> model.leftArm;
            case "right_leg" -> model.rightLeg;
            case "left_leg" -> model.leftLeg;
            default -> model.body;
        };
        part.translateAndRotate(pose);
        // 도안의 좌표에는 팔다리가 달린 자리가 이미 들어 있다.
        switch (bone) {
            case "right_arm" -> pose.translate(5 / 16.0, -2 / 16.0, 0);
            case "left_arm" -> pose.translate(-5 / 16.0, -2 / 16.0, 0);
            case "right_leg" -> pose.translate(1.9 / 16, -12 / 16.0, 0);
            case "left_leg" -> pose.translate(-1.9 / 16, -12 / 16.0, 0);
            case "head" -> {
                // 주민은 머리가 2칸 더 높다.
                if (model instanceof ZombieVillagerModel) pose.translate(0, -2 / 16.0, 0);
            }
            default -> { }
        }
    }
}
