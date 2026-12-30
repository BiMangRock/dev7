package levelzombies.client.dawn;

import levelzombies.LevelZombies;
import levelzombies.client.fx.EffectScreen;
import levelzombies.dawn.ChapelLetter;
import levelzombies.dawn.DawnItems;
import levelzombies.dawn.DawnPriest;
import levelzombies.dawn.DawnProp;
import levelzombies.dawn.Follower;
import levelzombies.net.Vision;
import levelzombies.net.Vision.Kind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** 재생 중인 신의 빛을 모아 두고 세계 위에 그린다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public final class DawnScreen {
    private static final double RANGE = 110;
    private static final int MOST = 90;
    private static final double GLOW_RANGE = 64;
    /** 이보다 멀면 빛기둥이 화면 끝에 잘린다. */
    private static final double LETTER_RANGE = 190;
    private static final double SAFE = 2.5;
    private static final double SAFE_FRONT = 0.5;
    /** 프리즘을 지나는 빛의 높이 */
    private static final double LIGHT_UP = 30;

    private static final List<Sight> SIGHTS = new ArrayList<>();

    private DawnScreen() {
    }

    // ---- 알림 ----

    static void receive(Vision vision) {
        double now = EffectScreen.now();
        switch (vision.kind()) {
            case STOP -> SIGHTS.removeIf(sight -> sight.breaks && sight.vision.boss() == vision.boss());
            case TOTEM_SAFE -> last(Sights.Totem.class, vision, true, sight -> sight.stop(sight.age(now)));
            case SOULS_FREE -> last(Sights.Souls.class, vision, true, sight -> sight.stop(sight.age(now)));
            case SPEAR -> last(Sights.Spears.class, vision, false, sight -> sight.aim((int) vision.number(), vision.origin()));
            case AIM, RAY, DROP -> last(Sights.Mirrors.class, vision, false, sight -> sight.aim(vision, sight.age(now)));
            case SHADE -> last(Sights.Blind.class, vision, false, sight -> sight.pose((int) vision.number(), sight.age(now)));
            case PARRY -> last(Sights.Mirrors.class, vision, false, sight -> sight.parry(sight.age(now)));
            case PRISM_DONE -> last(Sights.Prisms.class, vision, false, sight -> sight.finish(sight.age(now)));
            case ECHO_AIM -> last(Sights.Echo.class, vision, false, sight -> sight.aim(vision.origin()));
            default -> {
                if (vision.kind() == Kind.PRISM_FAIL) SIGHTS.removeIf(sight -> sight instanceof Sights.Prisms);
                Sight sight = Sights.of(vision);
                if (sight == null) return;
                if (SIGHTS.size() >= MOST) SIGHTS.remove(0);
                sight.begin(now);
                if (vision.kind() == Kind.LAID && isMe(vision)) last(HallSights.Hubris.class, vision, false, one -> one.lay(one.age(now)));
                SIGHTS.add(sight);
            }
        }
    }

    private static boolean isMe(Vision vision) {
        return Minecraft.getInstance().player != null && Minecraft.getInstance().player.getId() == vision.subject();
    }

    /** 같은 교주가 가장 나중에 보인 그 빛. mine이면 같은 몸에 일어난 것만 */
    private static <T extends Sight> void last(Class<T> type, Vision vision, boolean mine, Consumer<T> then) {
        for (int i = SIGHTS.size() - 1; i >= 0; i--) {
            Sight sight = SIGHTS.get(i);
            if (!type.isInstance(sight) || sight.vision.boss() != vision.boss() || mine && sight.vision.subject() != vision.subject()) continue;
            then.accept(type.cast(sight));
            return;
        }
    }

    static void clear() {
        SIGHTS.clear();
    }

    /** 신을 똑바로 보면 눈이 부신 정도. 0에서 1까지 */
    static double glare() {
        for (Sight sight : SIGHTS) if (sight instanceof Sights.Blind blind) return blind.glare(blind.age(EffectScreen.now()));
        return 0;
    }

    /** 프리즘 기둥이 바닥에서 솟은 정도. 0에서 1까지 */
    public static float raised() {
        Sights.Prisms prisms = prisms();
        return prisms == null ? 1 : (float) prisms.raised(prisms.age(EffectScreen.now()));
    }

    @Nullable
    private static Sights.Prisms prisms() {
        for (Sight sight : SIGHTS) if (sight instanceof Sights.Prisms prisms) return prisms;
        return null;
    }

    /** 제단 앞의 원 안에서 누가 웅크렸는가 */
    static boolean someoneKneels(Vec3 altar) {
        for (AbstractClientPlayer player : Minecraft.getInstance().level.players()) {
            if (player.isCrouching() && player.position().subtract(altar.add(0, 0, -SAFE_FRONT)).horizontalDistance() < SAFE) return true;
        }
        return false;
    }

    // ---- 그리기 ----

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !Minecraft.getInstance().isPaused()) SIGHTS.removeIf(sight -> sight.age(EffectScreen.now()) > sight.life);
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        Minecraft game = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || game.level == null) return;
        List<Entity> bright = new ArrayList<>();
        for (Entity entity : game.level.entitiesForRendering()) if (shines(entity)) bright.add(entity);
        BlockPos letter = letter(game.player);
        if (SIGHTS.isEmpty() && bright.isEmpty() && letter == null) return;
        Vec3 camera = event.getCamera().getPosition();
        double now = EffectScreen.now();
        Brush brush = new Brush(event.getPoseStack(), event.getCamera(), now);
        for (Sight sight : SIGHTS) {
            if (sight.vision.origin().distanceTo(camera) > RANGE) continue;
            brush.at(sight.vision.origin());
            brush.tone(sight.tone);
            sight.draw(brush, sight.age(now));
            if (sight instanceof Sights.Prisms prisms) links(brush, prisms, sight.age(now), event.getPartialTick());
        }
        for (Entity entity : bright) {
            brush.at(entity.getPosition(event.getPartialTick()));
            brush.tone(entity instanceof DawnPriest priest && priest.isLast() ? priest.saved() : -1);
            if (RewardSights.shines(entity)) RewardSights.draw(brush, entity, event.getPartialTick());
            else if (HostageLight.shines(entity)) HostageLight.draw(brush, entity, event.getPartialTick());
            else glow(brush, entity, entity.tickCount + event.getPartialTick());
        }
        if (letter != null && letter.distToCenterSqr(camera.x, letter.getY(), camera.z) < LETTER_RANGE * LETTER_RANGE) HostageLight.letter(brush, letter);
        brush.finish();
    }

    /** 손에 든 초대장에 적힌 자리 */
    @Nullable
    private static BlockPos letter(@Nullable Player player) {
        if (player == null || player.level().dimension() != Level.OVERWORLD) return null;
        for (ItemStack stack : player.getHandSlots()) if (ChapelLetter.spot(stack) != null) return ChapelLetter.spot(stack);
        return null;
    }

    private static boolean shines(Entity entity) {
        return (HostageLight.shines(entity) || RewardSights.shines(entity)) && entity.distanceToSqr(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()) < GLOW_RANGE * GLOW_RANGE || entity instanceof DawnProp prop && prop.type() != DawnProp.Type.PRISM || entity instanceof DawnPriest priest && !priest.isHidden() && priest.isAlive()
                || entity instanceof Follower follower && follower.doing() == Follower.Act.FLOAT
                || entity instanceof ItemEntity item && item.getItem().is(DawnItems.SHARD.get());
    }

    /** 스스로 빛나는 것들: 쫓아오는 빛, 하늘로 가는 신도, 바닥에 남은 결백의 파편 */
    private static void glow(Brush b, Entity entity, double age) {
        double clock = b.clock;
        if (entity instanceof DawnPriest priest) attend(b, priest);
        else if (entity instanceof DawnProp prop && prop.type() == DawnProp.Type.BOOTH) booth(b, prop);
        else if (entity instanceof DawnProp prop && prop.type() == DawnProp.Type.RELIC) relic(b, prop);
        else if (entity instanceof DawnProp) {
            double k = Math.min(1, age / 5);
            b.glow(0, 4, 0, 44 * k, Brush.GOLD, 0.9);
            b.glow(0, 4, 0, 22 * k, Brush.WHITE, 1.4);
            for (int i = 0; i < 5; i++) {
                double a = clock * 6 + i * 1.257;
                b.bit(Math.sin(a) * 7, 4 + Math.sin(a * 1.3 + i) * 5, Math.cos(a) * 7, 2 * k, Brush.LIGHT[i % 4], a);
            }
            Vec3 back = entity.getDeltaMovement().lengthSqr() > 0 ? entity.getDeltaMovement() : entity.position().subtract(entity.xOld, entity.yOld, entity.zOld);
            if (back.lengthSqr() > 1e-4) for (int i = 1; i < 6; i++) {
                Vec3 at = back.normalize().scale(-6 * i).add(0, 4, 0);
                b.glow(at, (20 - 2.6 * i) * k, Brush.GOLD, 0.7 - 0.11 * i);
            }
        } else if (entity instanceof Follower follower) {
            double u = (entity.tickCount - follower.actStart() + age - entity.tickCount) / 20, k = Brush.ramp(0.2, 1, u) * (1 - Brush.ramp(3.6, 4.4, u));
            b.beam(0, 0, 10 * k, 300, Brush.CREAM, 0.8 * k, -20, clock * 0.4);
            b.glow(0, 16, 0, 80 * k, Brush.WHITE, 0.8 * k);
            b.falling(0, 0, u, 10, 20, 40, entity.getId() % 50, 4);
        } else {
            double pulse = 1 + 0.08 * Math.sin(clock * 2.4);
            b.beam(0, 0, 5 * pulse, 340, Brush.CREAM, 0.7, -8, clock * 0.4);
            b.glow(0, 6, 0, 60 * pulse, Brush.GOLD, 0.7);
            b.sigil(0, 0, 14 * pulse, Brush.GOLD, 0.8, clock * 0.4, -18);
        }
    }

    /** 신의 곁에 늘 있는 것들: 심판경, 물려받은 장비, 여명의 하늘, 광폭의 불길 */
    private static void attend(Brush b, DawnPriest priest) {
        double tall = priest.getBbHeight() * 16;
        if (priest.isLast()) {
            LastSights.sky(b, priest.saved(), 0.7);
            LastSights.heirs(b, priest);
        }
        LastSights.mirror(b, tall);
        if (priest.isEnraged()) LastSights.rage(b, tall);
    }

    /** 누가 숨은 고해소는 문틈으로 촛불빛이 새어 나온다. */
    private static void booth(Brush b, DawnProp booth) {
        if (booth.left() != DawnProp.SHUT) return;
        double turn = Math.toRadians(booth.aim());
        Vec3 front = new Vec3(-Math.sin(turn), 0, -Math.cos(turn)), side = new Vec3(-front.z, 0, front.x);
        double flicker = 0.9 + 0.1 * Math.sin(b.clock * 9 + booth.getId());
        b.glow(front.scale(22).add(0, 34, 0), 76, Brush.GOLD, 0.6 * flicker);
        b.glow(front.scale(24).add(0, 63, 0), 46, Brush.CREAM, 0.6 * flicker);
        for (int i = -1; i <= 1; i += 2) b.glow(front.scale(17).add(side.scale(21 * i)).add(0, 71, 0), 22, Brush.GOLD, flicker);
    }

    /** 유리 안에서 두근거리는 신의 심장. 때릴수록 빨리 뛴다. */
    private static void relic(Brush b, DawnProp relic) {
        double beat = Math.pow(Math.max(0, Math.sin(b.clock * (3 + 2 * (DawnProp.RELIC_HITS - relic.left())))), 6);
        b.gem(new Vec3(0, 28 + Math.sin(b.clock * 1.6), 0), 0.24 * (1 + 0.14 * beat), b.clock, 1);
        b.glow(0, 36, 0, 46 + 40 * beat, 0xFF4060, 0.8 + 0.6 * beat);
        b.sigil(0, 0, 24, 0xFF6A60, 0.5 + 0.4 * beat, b.clock * 0.4, 0.8);
    }

    /** 빛은 돌려 놓은 프리즘까지만 이어지고, 거기서 엉뚱한 쪽으로 흩어진다. */
    private static void links(Brush b, Sights.Prisms sight, double u, float partial) {
        double live = sight.strength(u), reach = sight.vision.number();
        if (live <= 0.01) return;
        double pulse = 1 + 0.06 * Math.sin(b.clock * 17);
        Vec3 center = sight.vision.origin(), from = new Vec3(0, LIGHT_UP, 0);
        Vec3[] order = {center.add(-reach, 0, 0), center.add(0, 0, -reach), center.add(reach, 0, 0)};
        for (int i = 0; i < order.length; i++) {
            DawnProp prism = prismAt(order[i]);
            if (prism == null) return;
            Vec3 to = b.local(prism.position()).multiply(1, 0, 1).add(0, LIGHT_UP, 0);
            b.laser(from, to, 4.6 * pulse, 0.8 * live);
            b.glow(to, 96, Brush.CREAM, live);
            from = to;
            double face = prism.turned(partial);
            if (prism.left() > 0 || Math.abs(Mth.wrapDegrees(face - prism.facing())) > 4) {
                double radians = Math.toRadians(face);
                Vec3 way = new Vec3(-Math.sin(radians), 0, -Math.cos(radians));
                b.laser(from, from.add(way.scale(150)), 2, 0.4 * live);
                for (int j = 0; j < 7; j++) b.bit(from.add(way.scale(150 * (j + b.clock * 2 % 1) / 7)), 2, Brush.GLASS[j], b.clock * 4);
                return;
            }
        }
        double k = sight.reach(u);
        if (k < 0) return;
        Vec3 shield = sight.boss(b).add(0, 48, -40);
        b.laser(from, from.add(shield.subtract(from).scale(k)), 7 * pulse, 1.4 * live);
    }

    @Nullable
    private static DawnProp prismAt(Vec3 place) {
        for (Entity entity : Minecraft.getInstance().level.entitiesForRendering()) {
            if (entity instanceof DawnProp prop && prop.type() == DawnProp.Type.PRISM && prop.position().subtract(place).horizontalDistance() < 1) return prop;
        }
        return null;
    }
}
