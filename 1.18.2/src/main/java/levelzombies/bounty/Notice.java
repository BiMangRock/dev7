package levelzombies.bounty;

import levelzombies.data.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * 게시판에 붙는 전단 한 장.
 *
 * @param place    마지막으로 본 자리
 * @param seenAt   마지막으로 본 시각
 * @param posted   게시판에 붙었는가. 포졸이 없으면 붙지 않는다.
 * @param caughtBy 잡은 사람. 아직 안 잡혔으면 빈 글
 */
public record Notice(UUID id, Badge badge, Kind kind, int grade, int level, ResourceLocation world, BlockPos place, long seenAt, boolean posted, String caughtBy, long caughtAt) {
    private static final int LONGEST_NAME = 64;

    public boolean isCaught() {
        return !caughtBy.isEmpty();
    }

    Notice post() {
        return new Notice(id, badge, kind, grade, level, world, place, seenAt, true, caughtBy, caughtAt);
    }

    Notice caught(String by, long now) {
        return new Notice(id, badge, kind, grade, level, world, place, now, posted, by, now);
    }

    Notice at(ResourceLocation world, BlockPos place) {
        return new Notice(id, badge, kind, grade, level, world, place, seenAt, posted, caughtBy, caughtAt);
    }

    Notice moved(UUID to) {
        return new Notice(to, badge, kind, grade, level, world, place, seenAt, posted, caughtBy, caughtAt);
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeUUID(id);
        badge.write(buffer);
        buffer.writeEnum(kind);
        buffer.writeByte(grade);
        buffer.writeVarInt(level);
        buffer.writeResourceLocation(world);
        buffer.writeBlockPos(place);
        buffer.writeLong(seenAt);
        buffer.writeUtf(caughtBy, LONGEST_NAME);
    }

    public static Notice read(FriendlyByteBuf buffer) {
        return new Notice(buffer.readUUID(), Badge.read(buffer), buffer.readEnum(Kind.class), buffer.readByte(), buffer.readVarInt(), buffer.readResourceLocation(), buffer.readBlockPos(),
                buffer.readLong(), true, buffer.readUtf(LONGEST_NAME), 0);
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Id", id);
        tag.putInt("Rank", badge.rank().ordinal());
        tag.putInt("Name", badge.name());
        tag.putInt("Deed", badge.deed().ordinal());
        tag.putInt("Amount", badge.amount());
        tag.putString("Kind", kind.id());
        tag.putInt("Grade", grade);
        tag.putInt("Level", level);
        tag.putString("World", world.toString());
        tag.putLong("Place", place.asLong());
        tag.putLong("SeenAt", seenAt);
        tag.putBoolean("Posted", posted);
        tag.putString("CaughtBy", caughtBy);
        tag.putLong("CaughtAt", caughtAt);
        return tag;
    }

    static Notice load(CompoundTag tag) {
        Rank[] ranks = Rank.values();
        Badge.Deed[] deeds = Badge.Deed.values();
        Badge badge = new Badge(ranks[Math.max(1, Math.min(ranks.length - 1, tag.getInt("Rank")))], Math.floorMod(tag.getInt("Name"), Bounty.NAMES),
                deeds[Math.max(0, Math.min(deeds.length - 1, tag.getInt("Deed")))], tag.getInt("Amount"));
        return new Notice(tag.getUUID("Id"), badge, Kind.byId(tag.getString("Kind")), tag.getInt("Grade"), tag.getInt("Level"), new ResourceLocation(tag.getString("World")),
                BlockPos.of(tag.getLong("Place")), tag.getLong("SeenAt"), tag.getBoolean("Posted"), tag.getString("CaughtBy"), tag.getLong("CaughtAt"));
    }
}
