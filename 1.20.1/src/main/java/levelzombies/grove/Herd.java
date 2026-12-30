package levelzombies.grove;

import levelzombies.LevelZombies;
import levelzombies.reward.Rest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** 한 사람이 데리고 있는 신수들. 멀어지거나 다른 차원으로 가면 곁으로 데려오고, 나갔다 와도 체력 그대로 돌아온다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class Herd {
    /** 신수 한 마리. 엔티티가 없어져도 이것이 남아 있으면 다시 나온다. */
    private static final class Kept {
        private final BeastKind kind;
        private int stage;
        /** 0보다 작으면 가득 */
        private float health = -1;
        /** 부르는 장면이 끝나고 나올 때까지 */
        private int wait;
        @Nullable
        private Vec3 place;
        @Nullable
        private Beast beast;
        private int leaving;

        private Kept(BeastKind kind, int stage) {
            this.kind = kind;
            this.stage = stage;
        }
    }

    /** 이보다 멀어지면 순간이동한다. */
    static final double FAR = 24;
    /** 부르기 시작해서 나올 때까지 */
    static final int CALL_TICKS = 36;
    private static final int SPRING_REST = 500;
    private static final int WILT_REST = 600;
    /** 돌려보낸 뒤 */
    private static final int HOME_REST = 200;
    private static final String KEY = "levelzombies.grove_herd";

    private static final Map<UUID, List<Kept>> ALL = new HashMap<>();

    private Herd() {
    }

    private static List<Kept> of(Player player) {
        return ALL.getOrDefault(player.getUUID(), List.of());
    }

    /** 지금 곁에 있는 신수 */
    public static List<Beast> beasts(Player player) {
        return of(player).stream().map(kept -> kept.beast).filter(beast -> beast != null && beast.isAlive() && !beast.isRemoved()).toList();
    }

    static int count(Player player, boolean wilt) {
        return (int) of(player).stream().filter(kept -> kept.kind.isWilt() == wilt).count();
    }

    private static Rest rest(boolean wilt) {
        return wilt ? Rest.WILT_STAFF : Rest.SPRING_STAFF;
    }

    @Nullable
    static Beast guardian(Player player) {
        for (Kept kept : of(player)) if (kept.beast != null && !kept.beast.isRemoved() && kept.beast.level() == player.level() && kept.beast.isGuarding(player)) return kept.beast;
        return null;
    }

    // ---- 부르고 돌려보내기 ----

    /** 단계만큼 되도록 모자란 수만 부른다. 부른 수를 돌려준다. */
    static int call(ServerPlayer player, BeastKind kind, int stage) {
        List<Kept> herd = ALL.computeIfAbsent(player.getUUID(), key -> new ArrayList<>());
        for (Kept kept : herd) {
            if (kept.kind.isWilt() != kind.isWilt() || kept.stage >= stage) continue;
            kept.stage = stage;
            if (kept.beast != null) kept.beast.setStage(stage);
        }
        int missing = stage - count(player, kind.isWilt());
        if (missing <= 0) return 0;
        Vec3[] places = new Vec3[missing];
        for (int i = 0; i < missing; i++) {
            Kept kept = new Kept(kind, stage);
            kept.wait = CALL_TICKS;
            double angle = player.getYRot() + (i - (missing - 1) / 2.0) * 52;
            kept.place = places[i] = ground(player, player.position().add(Vec3.directionFromRotation(0, (float) angle).scale(missing > 1 ? 3.6 : 3)));
            herd.add(kept);
        }
        (kind.isWilt() ? GroveCue.CALL_WILT : GroveCue.CALL_SPRING).show(player, null, CALL_TICKS / 20.0, places);
        return missing;
    }

    /** 바로 아래나 위의 바닥. 없으면 주인의 자리 */
    private static Vec3 ground(Player player, Vec3 place) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int up = 1; up >= -3; up--) {
            pos.set(place.x, player.getY() + up, place.z);
            if (isFloor(player, pos)) return new Vec3(place.x, pos.getY() + player.level().getBlockState(pos).getCollisionShape(player.level(), pos).max(Direction.Axis.Y), place.z);
        }
        return player.position();
    }

    /** 그 블록 위에 설 수 있는가 */
    private static boolean isFloor(Player player, BlockPos pos) {
        return !player.level().getBlockState(pos).getCollisionShape(player.level(), pos).isEmpty()
                && player.level().getBlockState(pos.above()).getCollisionShape(player.level(), pos.above()).isEmpty() && player.level().getFluidState(pos.above()).isEmpty();
    }

    /** 돌려보낸다. 다시 부르면 체력이 가득하므로 잠깐 쉰다. */
    static void sendHome(ServerPlayer player, Beast beast) {
        if (!of(player).removeIf(kept -> kept.beast == beast)) return;
        GroveCue.WARP_OUT.showAt(beast, beast.position(), beast.kind().ordinal());
        beast.discard();
        Rest rest = rest(beast.kind().isWilt());
        if (rest.left(player) < HOME_REST) rest.start(player, HOME_REST);
    }

    static void fell(ServerPlayer player, Beast beast) {
        if (!of(player).removeIf(kept -> kept.beast == beast)) return;
        boolean wilt = beast.kind().isWilt();
        rest(wilt).start(player, wilt ? WILT_REST : SPRING_REST);
        player.displayClientMessage(Component.translatable("levelzombies.beast.fallen", beast.kind().title()), true);
    }

    // ---- 매 틱 ----

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player) tick(player);
    }

    /** 시험에서는 직접 부른다. */
    public static void tick(ServerPlayer player) {
        List<Kept> herd = of(player);
        if (herd.isEmpty() || !player.isAlive() || player.isSpectator()) return;
        for (int i = 0; i < herd.size(); i++) {
            Kept kept = herd.get(i);
            Beast beast = kept.beast;
            if (kept.wait > 0) {
                if (--kept.wait > 0) continue;
                boolean near = kept.place != null && kept.place.distanceToSqr(player.position()) < FAR * FAR;
                if (!bring(player, kept, near ? kept.place : null, true)) kept.wait = 5;
            } else if (beast == null || beast.isRemoved() || beast.level() != player.level()) {
                if (beast != null && !beast.isRemoved()) beast.discard();
                if (player.tickCount % 5 == 0) bring(player, kept, null, false);
            } else {
                kept.health = beast.getHealth();
                beast.slot = i;
                if (kept.leaving > 0 || beast.distanceToSqr(player) > FAR * FAR) warp(player, kept, beast);
            }
        }
    }

    /** 새로 만들어 세운다. 설 곳이 없으면 false */
    private static boolean bring(ServerPlayer player, Kept kept, @Nullable Vec3 place, boolean born) {
        Beast beast = Grove.BEAST.get().create(player.level());
        beast.begin(player, kept.kind, kept.stage);
        if (kept.health > 0) beast.setHealth(Math.min(kept.health, beast.getMaxHealth()));
        if (place == null || !player.level().noCollision(beast, beast.getDimensions(beast.getPose()).makeBoundingBox(place).deflate(0.05))) place = beside(player, beast);
        if (place == null) return false;
        beast.moveTo(place.x, place.y, place.z, player.getYRot(), 0);
        beast.yHeadRot = beast.yBodyRot = player.getYRot();
        beast.slot = of(player).indexOf(kept);
        beast.act(Beast.Act.ARRIVE);
        player.level().addFreshEntity(beast);
        kept.beast = beast;
        kept.leaving = 0;
        (born ? GroveCue.BORN : GroveCue.WARP_IN).show(beast, null, kept.kind.ordinal());
        beast.playSound(kept.kind.isWilt() ? SoundEvents.ROOTED_DIRT_BREAK : SoundEvents.AMETHYST_BLOCK_CHIME, 1.6F, 0.9F);
        return true;
    }

    private static void warp(ServerPlayer player, Kept kept, Beast beast) {
        if (kept.leaving++ == 0) {
            beast.getNavigation().stop();
            beast.setTarget(null);
            beast.act(Beast.Act.LEAVE);
            GroveCue.WARP_OUT.show(beast, null, kept.kind.ordinal());
            return;
        }
        if (kept.leaving < Beast.Act.LEAVE.ticks) return;
        Vec3 place = beside(player, beast);
        if (place == null) return;
        kept.leaving = 0;
        beast.teleportTo(place.x, place.y, place.z);
        beast.fallDistance = 0;
        beast.setDeltaMovement(Vec3.ZERO);
        beast.act(Beast.Act.ARRIVE);
        GroveCue.WARP_IN.show(beast, null, kept.kind.ordinal());
        beast.playSound(SoundEvents.CHORUS_FRUIT_TELEPORT, 0.7F, 1.4F);
    }

    /** 주인 곁 2블록 안의 안전한 땅. 주인이 날고 있거나 물 위면 없다. */
    @Nullable
    private static Vec3 beside(ServerPlayer player, LivingEntity beast) {
        for (int i = 0; i < 16; i++) {
            Vec3 place = player.position().add((player.getRandom().nextDouble() - 0.5) * 4, player.getRandom().nextInt(3) - 1, (player.getRandom().nextDouble() - 0.5) * 4);
            BlockPos below = BlockPos.containing(place.x, Math.floor(place.y) - 1, place.z);
            if (!isFloor(player, below)) continue;
            place = new Vec3(place.x, below.getY() + player.level().getBlockState(below).getCollisionShape(player.level(), below).max(Direction.Axis.Y), place.z);
            if (player.level().noCollision(beast, beast.getDimensions(beast.getPose()).makeBoundingBox(place).deflate(0.02))) return place;
        }
        // 좁은 굴에서는 주인과 겹쳐 선다.
        return player.onGround() ? player.position() : null;
    }

    // ---- 나갔다 들어오기 ----

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) pack(player);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) unpack(player);
    }

    /** 사람에게 적어 두고 모두 거둔다. */
    public static void pack(ServerPlayer player) {
        List<Kept> herd = ALL.remove(player.getUUID());
        CompoundTag saved = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        ListTag list = new ListTag();
        if (herd != null) for (Kept kept : herd) {
            CompoundTag tag = new CompoundTag();
            tag.putString("Kind", kept.kind.id());
            tag.putInt("Stage", kept.stage);
            tag.putFloat("Health", kept.beast != null && kept.beast.isAlive() ? kept.beast.getHealth() : kept.health);
            list.add(tag);
            if (kept.beast != null) kept.beast.discard();
        }
        saved.put(KEY, list);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, saved);
    }

    public static void unpack(ServerPlayer player) {
        List<Kept> herd = new ArrayList<>();
        for (Tag one : player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getList(KEY, Tag.TAG_COMPOUND)) {
            CompoundTag tag = (CompoundTag) one;
            for (BeastKind kind : BeastKind.values()) {
                if (!kind.id().equals(tag.getString("Kind"))) continue;
                Kept kept = new Kept(kind, Math.max(1, Math.min(BeastKind.STAGES, tag.getInt("Stage"))));
                kept.health = tag.getFloat("Health");
                herd.add(kept);
            }
        }
        if (!herd.isEmpty()) ALL.put(player.getUUID(), herd);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ALL.clear();
    }
}
