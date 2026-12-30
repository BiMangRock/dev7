package levelzombies.child;

import net.minecraft.network.chat.MutableComponent;
import levelzombies.ModSounds;
import levelzombies.net.ChildSheet;
import levelzombies.net.Network;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;

/** 사람마다 한 아이. 기록을 들고 있다가, 세계에 아이가 없으면 다시 세운다. */
public final class Children {
    private static final double CALL_RANGE = 40;
    /** 아이와 이만큼 가까이 있어야 함께 잡은 것으로 친다. */
    private static final double SHARE_RANGE = 32;

    private static final Map<UUID, ChildData> DATA = new HashMap<>();
    private static final Map<UUID, Child> LIVE = new HashMap<>();

    private Children() {
    }

    // ---- 기록 ----

    static ChildData data(Player player) {
        return DATA.computeIfAbsent(player.getUUID(), id -> ChildData.read(player));
    }

    static void save(Player player) {
        ChildData data = DATA.get(player.getUUID());
        if (data == null) return;
        Child child = LIVE.get(player.getUUID());
        if (child != null && child.isAlive() && data.hasChild()) data.health = child.getHealth();
        data.write(player);
    }

    /** 나가는 사람의 기록을 마지막으로 적고 아이를 거둔다. */
    static void close(Player player) {
        save(player);
        DATA.remove(player.getUUID());
        Child child = LIVE.remove(player.getUUID());
        if (child != null) child.discard();
    }

    static void clear() {
        DATA.clear();
        LIVE.clear();
    }

    /** 지금 곁에 있는 아이. 없거나 떠나는 중이면 null */
    @Nullable
    public static Child of(Player player) {
        Child child = LIVE.get(player.getUUID());
        return child != null && child.isAlive() && !child.isRemoved() && child.level() == player.level() ? child : null;
    }

    // ---- 함께 있기 ----

    static void tick(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) return;
        ChildData data = data(player);
        if (!data.flower.isEmpty()) {
            Child last = LIVE.get(player.getUUID());
            if (last == null || last.isRemoved()) dropFlower(player, player.position());
        }
        if (data.hasChild()) keep(player, data);
        if (player.tickCount % 20 != 0) return;
        Child child = of(player);
        if (child != null && data.hasChild()) {
            data.name = child.hasCustomName() ? child.getCustomName().getString() : "";
            Secrets.watch(player, child, data);
        }
        FlowerMerchant.visit(player, data);
        save(player);
    }

    private static void keep(ServerPlayer player, ChildData data) {
        Child child = of(player);
        boolean here = data.waiting == null || data.waitingIn.equals(place(player.level())) && player.blockPosition().closerThan(data.waiting, CALL_RANGE);
        if (child == null) {
            if (here && player.tickCount % 10 == 0) stand(player, data);
        } else if (!here && !player.blockPosition().closerThan(child.blockPosition(), CALL_RANGE * 2)) child.discard();
    }

    static String place(Level level) {
        return level.dimension().location().toString();
    }

    private static void stand(ServerPlayer player, ChildData data) {
        Child old = LIVE.get(player.getUUID()), child = ChildItems.CHILD.get().create(player.level());
        if (child == null) return;
        if (old != null) old.discard();
        child.setOwner(player);
        Vec3 spot = data.waiting != null ? Vec3.atBottomCenterOf(data.waiting) : beside(player, child);
        child.moveTo(spot.x, spot.y, spot.z, player.getYRot() + 180, 0);
        child.refresh(true);
        LIVE.put(player.getUUID(), child);
        player.level().addFreshEntity(child);
    }

    /** 주인 곁의 빈자리 */
    private static Vec3 beside(Player owner, Child child) {
        for (int i = 0; i < 10; i++) {
            Vec3 spot = owner.position().add((child.getRandom().nextDouble() - 0.5) * 4, i % 2, (child.getRandom().nextDouble() - 0.5) * 4);
            if (owner.level().noCollision(child, child.getDimensions(child.getPose()).makeBoundingBox(spot))) return spot;
        }
        return owner.position();
    }

    static void bringBack(Player owner, Child child) {
        Vec3 spot = beside(owner, child);
        child.getNavigation().stop();
        child.setDeltaMovement(Vec3.ZERO);
        child.moveTo(spot.x, spot.y, spot.z, child.getYRot(), 0);
    }

    // ---- 태어나기 ----

    /** 새싹을 심는다. 이미 아이가 있으면 거절한다. */
    static boolean begin(ServerPlayer player, boolean fire) {
        ChildData old = data(player);
        if (old.hasChild() || !old.flower.isEmpty()) {
            player.displayClientMessage(Component.translatable("levelzombies.child.only_one"), true);
            return false;
        }
        DATA.put(player.getUUID(), old.begin(fire));
        stand(player, data(player));
        save(player);
        Child child = of(player);
        if (child != null) {
            child.play(Act.HOP, player.position());
            ChildCue.BORN.show(child);
            child.say(ModSounds.CHLORIS_BLOOM, 1.6F);
        }
        player.displayClientMessage(Component.translatable("levelzombies.child.born"), false);
        return true;
    }

    // ---- 자라기 ----

    /** 아이와 함께 있는 동안 주인이나 아이가 좀비를 쓰러뜨렸다. */
    static void addKill(Player owner, boolean byChild) {
        Child child = of(owner);
        ChildData data = data(owner);
        if (child == null || !data.hasChild() || child.isWaiting() || child.distanceToSqr(owner) > SHARE_RANGE * SHARE_RANGE) return;
        Age before = data.age();
        data.kills++;
        if (byChild && data.form() == Form.RAGE) child.killed();
        if (data.age() != before) grow(owner, child, data);
    }

    static void grow(Player owner, Child child, ChildData data) {
        if (data.age() == Age.ADULT) data.place(Act.ATTACK);
        child.refresh(false);
        child.setHealth(child.getMaxHealth());
        child.play(Act.CHEER, owner.position());
        ChildCue.GROWN.show(child);
        child.say(ModSounds.CHLORIS_BLOOM, 1.4F);
        Child.tell(owner, Component.translatable("levelzombies.child.grown", child.getDisplayName(), data.age().title()));
        if (data.age() == Age.ADULT) Child.tell(owner, Component.translatable("levelzombies.child.adult"));
        // 어른이 되기 전에 쌓은 솜씨로 이미 숙련이 되어 있을 수 있다.
        if (data.age() == Age.ADULT) for (int i = 1; i <= data.rank(); i++) data.place(Act.values()[Act.ATTACK.ordinal() + i]);
        save(owner);
    }

    static void addPoints(Child child, double count) {
        Player owner = child.owner();
        ChildData data = child.data();
        if (owner == null || data == null || data.age() != Age.ADULT) return;
        int before = data.rank(), stars = data.stars();
        data.points[data.form().ordinal()] += count;
        int rank = data.rank();
        if (rank > before) {
            for (int i = before + 1; i <= rank; i++) data.place(Act.values()[Act.ATTACK.ordinal() + i]);
            child.refresh(false);
            ChildCue.RANKED.show(child);
            child.say(ModSounds.EVOLVE, 1.4F);
            Act gained = Act.values()[Act.ATTACK.ordinal() + rank];
            Child.tell(owner, Component.translatable("levelzombies.child.ranked", child.getDisplayName(), rankTitle(rank), gained.title(data.form())));
            Secrets.check(owner, child, data);
        } else if (data.stars() > stars) Child.tell(owner, Component.translatable("levelzombies.child.star", child.getDisplayName(), data.stars()));
    }

    static MutableComponent rankTitle(int rank) {
        return Component.translatable("levelzombies.child.rank." + rank);
    }

    // ---- 떠나기 ----

    /** 아이의 기록을 끝낸다. 남겨진 꽃에는 다음 아이에게 줄 힘만 담긴다. */
    static void farewell(Player owner, Child child) {
        ChildData data = data(owner);
        ItemStack flower = new ItemStack(ChildItems.FLOWER_LEFT.get());
        CompoundTag tag = flower.getOrCreateTag();
        tag.putString("Form", data.form().id());
        tag.putString("Name", data.name);
        tag.putUUID("Child", data.id);
        tag.putDouble("Power", data.power());
        tag.putBoolean("Master", data.age() == Age.ADULT && data.rank() >= ChildData.RANKS.length);
        UUID id = data.id;
        ChildData next = data.forget();
        next.lastId = id;
        next.flower = flower;
        DATA.put(owner.getUUID(), next);
        next.write(owner);
    }

    static void dropFlower(Player owner, Vec3 place) {
        ChildData data = data(owner);
        if (data.flower.isEmpty()) return;
        // 허공이나 용암에 떨어질 자리면 주인에게 준다.
        BlockPos pos = BlockPos.containing(place);
        if (place.y < owner.level().getMinBuildHeight() || !owner.level().getFluidState(pos).isEmpty()) place = owner.position();
        ItemEntity item = new ItemEntity(owner.level(), place.x, place.y + 0.4, place.z, data.flower, 0, 0.1, 0);
        item.setUnlimitedLifetime();
        item.setInvulnerable(true);
        owner.level().addFreshEntity(item);
        data.flower = ItemStack.EMPTY;
        save(owner);
    }

    // ---- 창 ----

    static void openSheet(Player player) {
        if (player instanceof ServerPlayer server && data(player).hasChild()) Network.sheet(server, ChildSheet.of(data(player), player.level(), true));
    }

    /** 창에서 무언가를 바꾼 뒤 새 내용을 보여 준다. */
    static void updateSheet(ServerPlayer player) {
        Network.sheet(player, ChildSheet.of(data(player), player.level(), false));
    }

    static void setWaiting(ServerPlayer player, boolean wait) {
        Child child = of(player);
        ChildData data = data(player);
        if (!data.hasChild()) return;
        if (!wait) {
            data.waiting = null;
            data.waitingIn = "";
        } else if (child != null && !child.isHiding()) {
            data.waiting = child.blockPosition();
            data.waitingIn = place(player.level());
        }
        if (child != null) child.refresh(false);
        save(player);
    }
}
