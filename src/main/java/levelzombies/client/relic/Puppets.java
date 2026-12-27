package levelzombies.client.relic;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Quaternion;
import com.mojang.math.Vector3f;
import levelzombies.client.ClientZombies;
import levelzombies.client.look.Acts;
import levelzombies.data.Kind;
import levelzombies.lord.DeadLord;
import levelzombies.lord.Skill;
import levelzombies.mixin.CreeperAccess;
import levelzombies.mob.ModMobs;
import levelzombies.net.ZombieSync;
import levelzombies.relic.Breed;
import levelzombies.relic.Follower;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

/**
 * 부하의 모습을 대신 그리는 몹. 세계에는 없고 그리기만 하므로 게임과 다른 모드의 그리기 코드를 그대로 쓸 수 있다.
 * 번호는 진짜 몹과 겹치지 않게 음수로 한다.
 */
public final class Puppets {
    private static final int FIRST_ID = -1_000_000;
    /** 창에 그리는 것의 번호 */
    private static final int PICTURE_ID = -100;

    private static final Map<Breed, LivingEntity> PICTURES = new EnumMap<>(Breed.class);

    private Puppets() {
    }

    static void clear() {
        PICTURES.clear();
    }

    @Nullable
    private static LivingEntity create(Breed breed, int id) {
        EntityType<? extends LivingEntity> type = switch (breed) {
            case SKELETON -> EntityType.SKELETON;
            case SPIDER -> EntityType.SPIDER;
            case CREEPER -> EntityType.CREEPER;
            case ENDERMAN -> EntityType.ENDERMAN;
            case BLAZE -> EntityType.BLAZE;
            case WITHER_SKELETON -> EntityType.WITHER_SKELETON;
            case LORD -> ModMobs.DEAD_LORD.get();
            default -> EntityType.ZOMBIE;
        };
        Minecraft game = Minecraft.getInstance();
        LivingEntity puppet = type.create(game.level);
        if (puppet == null) return null;
        puppet.setId(id);
        if (breed == Breed.SKELETON) puppet.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
        if (breed == Breed.WITHER_SKELETON) puppet.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STONE_SWORD));
        Kind kind = breed.kind();
        if (kind != null) ClientZombies.receive(new ZombieSync(id, kind, false, false, false, false, 0, 1, 1, 1, 0, true, false, Set.of(), 0, Map.of(), Set.of()));
        if (kind == Kind.HORSEMAN) {
            LivingEntity horse = EntityType.SKELETON_HORSE.create(game.level);
            if (horse != null) {
                horse.setId(id - 1);
                puppet.startRiding(horse, true);
            }
        }
        return puppet;
    }

    // ---- 부하 ----

    /** 지금 부하와 똑같이 움직이는 몹 */
    @Nullable
    static LivingEntity of(Follower follower) {
        Breed breed = follower.breed();
        if (follower.puppet == null || follower.puppetBreed != breed) {
            // 말의 번호까지 두 개씩 쓴다.
            follower.puppet = create(breed, FIRST_ID - follower.getId() * 2);
            follower.puppetBreed = breed;
        }
        LivingEntity puppet = follower.puppet;
        if (puppet == null) return null;
        copy(follower, puppet);
        if (puppet.getVehicle() instanceof LivingEntity horse) copy(follower, horse);
        if (puppet instanceof Mob mob) mob.setAggressive(follower.isAggressive());
        if (puppet instanceof Creeper creeper) {
            ((CreeperAccess) creeper).levelzombies$setSwell(follower.swell);
            ((CreeperAccess) creeper).levelzombies$setOldSwell(follower.swellBefore);
        }
        if (puppet instanceof DeadLord lord && lord.skill() != null && lord.skillAge() > lord.skill().seconds * 20) lord.pretend(null);
        return puppet;
    }

    private static void copy(LivingEntity from, LivingEntity to) {
        to.setPosRaw(from.getX(), from.getY(), from.getZ());
        to.xo = from.xo;
        to.yo = from.yo;
        to.zo = from.zo;
        to.xOld = from.xOld;
        to.yOld = from.yOld;
        to.zOld = from.zOld;
        to.setYRot(from.getYRot());
        to.setXRot(from.getXRot());
        to.yRotO = from.yRotO;
        to.xRotO = from.xRotO;
        to.yBodyRot = from.yBodyRot;
        to.yBodyRotO = from.yBodyRotO;
        to.yHeadRot = from.yHeadRot;
        to.yHeadRotO = from.yHeadRotO;
        to.animationSpeed = from.animationSpeed;
        to.animationSpeedOld = from.animationSpeedOld;
        to.animationPosition = from.animationPosition;
        to.attackAnim = from.attackAnim;
        to.oAttackAnim = from.oAttackAnim;
        to.hurtTime = from.hurtTime;
        to.hurtDuration = from.hurtDuration;
        to.deathTime = from.deathTime;
        to.tickCount = from.tickCount;
        to.setOnGround(from.isOnGround());
    }

    /** 부하가 특수 좀비면 그 스킬의 동작을 한다. */
    public static void act(@Nullable Entity entity, String clip, double skip) {
        if (entity instanceof Follower follower && follower.puppet != null) Acts.play(follower.puppet.getId(), clip, skip);
    }

    /** 부하가 망자의 군주면 그 스킬의 동작을 한다. */
    public static void act(@Nullable Entity entity, Skill skill) {
        if (entity instanceof Follower follower && follower.puppet instanceof DeadLord lord) lord.pretend(skill);
    }

    /** 말을 먼저 그려야 탄 몸이 안장에 앉는다. */
    static void render(LivingEntity puppet, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        if (puppet.getVehicle() != null) dispatcher.render(puppet.getVehicle(), 0, 0, 0, yaw, partial, pose, buffers, light);
        dispatcher.render(puppet, 0, 0, 0, yaw, partial, pose, buffers, light);
    }

    // ---- 창 ----

    /** 창의 x, y에 발을 두고 high 픽셀 높이로 그린다. turn은 몸을 돌리는 각도 */
    static void draw(Breed breed, int x, int y, float high, float turn, float age) {
        LivingEntity puppet = PICTURES.get(breed);
        if (puppet == null || puppet.level != Minecraft.getInstance().level) {
            puppet = create(breed, PICTURE_ID - breed.ordinal() * 2);
            if (puppet == null) return;
            PICTURES.put(breed, puppet);
        }
        for (LivingEntity one : puppet.getVehicle() instanceof LivingEntity horse ? new LivingEntity[]{puppet, horse} : new LivingEntity[]{puppet}) {
            one.tickCount = (int) age;
            one.setYRot(180 + turn);
            one.yRotO = one.yBodyRot = one.yBodyRotO = one.yHeadRot = one.yHeadRotO = 180 + turn;
        }
        float size = high / Math.max(breed.height, breed.width);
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
        LivingEntity shown = puppet;
        RenderSystem.runAsFancy(() -> render(shown, 0, age % 1, pose, buffers, LightTexture.FULL_BRIGHT));
        buffers.endBatch();
        dispatcher.setRenderShadow(true);
        view.popPose();
        RenderSystem.applyModelViewMatrix();
        Lighting.setupFor3DItems();
    }
}
