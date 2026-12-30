package levelzombies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.LevelZombies;
import levelzombies.net.Trick;
import levelzombies.net.Trick.Kind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/** 잭의 장난에 걸린 모습: 씌운 모자, 닭, 멋대로 달아나는 몸, 끌려가는 몸 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public final class JackView {
    private static final double PULL = 0.11;
    private static final float CHICKEN_SIZE = 1.4F;

    private record State(int until, Vec3 place) {
    }

    private static final Map<Integer, Map<Kind, State>> STATES = new HashMap<>();
    private static int clock;
    @Nullable
    private static Chicken chicken;

    private JackView() {
    }

    public static void receive(Trick message) {
        Map<Kind, State> states = STATES.computeIfAbsent(message.victimId(), key -> new EnumMap<>(Kind.class));
        if (message.ticks() > 0) states.put(message.kind(), new State(clock + message.ticks(), new Vec3(message.x(), 0, message.z())));
        else states.remove(message.kind());
    }

    @Nullable
    private static State state(Entity entity, Kind kind) {
        State state = STATES.getOrDefault(entity.getId(), Map.of()).get(kind);
        return state != null && clock < state.until && entity.isAlive() ? state : null;
    }

    /** 씌운 모자의 그림 이름. 안 썼으면 null */
    @Nullable
    public static String hat(LivingEntity entity) {
        return state(entity, Kind.HAT_RED) != null ? "jack_red" : state(entity, Kind.HAT_BLUE) != null ? "jack_blue" : null;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || Minecraft.getInstance().isPaused()) return;
        clock++;
        if (clock % 200 == 0) STATES.values().removeIf(states -> states.values().stream().allMatch(state -> clock >= state.until));
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        if (!player.isAlive()) STATES.remove(player.getId());
        State tied = state(player, Kind.TIED);
        if (tied == null) return;
        Vec3 way = tied.place.subtract(player.position()).multiply(1, 0, 1);
        if (way.length() > 0.5) player.setDeltaMovement(way.normalize().scale(PULL).add(0, Math.min(0, player.getDeltaMovement().y), 0));
    }

    @SubscribeEvent
    public static void onMove(MovementInputUpdateEvent event) {
        if (!(event.getPlayer() instanceof LocalPlayer player)) return;
        if (state(player, Kind.TIED) != null) {
            event.getInput().leftImpulse = 0;
            event.getInput().forwardImpulse = 0;
            event.getInput().jumping = false;
        }
        State scared = state(player, Kind.SCARED);
        if (scared == null) return;
        // 보는 쪽은 그대로 두고 몸만 반대로 달아난다.
        Vec3 away = player.position().subtract(scared.place).multiply(1, 0, 1);
        away = away.lengthSqr() < 0.01 ? player.getLookAngle() : away.normalize();
        Vec3 front = Vec3.directionFromRotation(0, player.getYRot()), left = front.yRot(Mth.HALF_PI);
        event.getInput().forwardImpulse = (float) away.dot(front);
        event.getInput().leftImpulse = (float) away.dot(left);
        event.getInput().jumping = player.horizontalCollision;
        event.getInput().shiftKeyDown = false;
    }

    // ---- 닭 ----

    private static boolean isChicken(@Nullable Entity entity) {
        return entity != null && state(entity, Kind.CHICKEN) != null;
    }

    @SubscribeEvent
    public static void onClick(InputEvent.ClickInputEvent event) {
        if (event.isPickBlock() || !isChicken(Minecraft.getInstance().player)) return;
        event.setSwingHand(false);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onHand(RenderHandEvent event) {
        if (isChicken(Minecraft.getInstance().player)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRender(RenderPlayerEvent.Pre event) {
        Player player = event.getPlayer();
        if (!isChicken(player)) return;
        event.setCanceled(true);
        if (chicken == null || chicken.level != player.level) chicken = new Chicken(EntityType.CHICKEN, player.level);
        chicken.tickCount = player.tickCount;
        chicken.yBodyRot = player.yBodyRot;
        chicken.yBodyRotO = player.yBodyRotO;
        chicken.yHeadRot = player.yHeadRot;
        chicken.yHeadRotO = player.yHeadRotO;
        chicken.setXRot(player.getXRot());
        chicken.xRotO = player.xRotO;
        chicken.animationPosition = player.animationPosition;
        chicken.animationSpeed = player.animationSpeed;
        chicken.animationSpeedOld = player.animationSpeedOld;
        // 뛰거나 떨어지면 날개를 친다.
        chicken.oFlap = chicken.flap;
        chicken.flap = player.isOnGround() ? 0 : player.tickCount * 1.6F;
        chicken.oFlapSpeed = chicken.flapSpeed = player.isOnGround() ? 0 : 1;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.scale(CHICKEN_SIZE, CHICKEN_SIZE, CHICKEN_SIZE);
        Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(chicken).render(chicken, player.getYRot(), event.getPartialTick(), pose, event.getMultiBufferSource(), event.getPackedLight());
        pose.popPose();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggedOutEvent event) {
        STATES.clear();
        chicken = null;
    }
}
