package levelzombies.bounty;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;

/** 수배된 좀비의 전단과 살아 있는 포졸. 월드 전체에 하나만 있고, 게시판은 어디서나 같은 것을 보여 준다. */
public final class BountyBoard extends SavedData {
    /** 잡은 전단은 하루가 지나면 떨어진다. */
    private static final int STAMPED = 24000;
    private static final int MOST = 64;

    private final Map<UUID, Notice> notices = new HashMap<>();
    /** 멀리 있어도 살아 있는 것으로 친다. */
    private final Set<UUID> constables = new HashSet<>();
    /** 게시판을 둘지 이미 정한 마을의 종 */
    private final Set<Long> villages = new HashSet<>();

    public static BountyBoard get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(BountyBoard::load, BountyBoard::new, "levelzombies_bounty");
    }

    // ---- 전단 ----

    @Nullable
    public Notice find(UUID zombie) {
        return notices.get(zombie);
    }

    /** 살아 있는 좀비의 지금 모습을 적는다. 이미 붙은 전단은 그대로 붙어 있다. */
    public void put(Notice notice) {
        Notice old = notices.get(notice.id());
        notices.put(notice.id(), hasConstable() || old != null && old.posted() ? notice.post() : notice);
        setDirty();
    }

    void remove(UUID zombie) {
        Notice notice = notices.get(zombie);
        if (notice == null || notice.isCaught()) return;
        notices.remove(zombie);
        setDirty();
    }

    /** 물에 빠져 다른 몹으로 변했다. */
    void move(UUID from, UUID to) {
        Notice notice = notices.remove(from);
        if (notice == null) return;
        notices.put(to, notice.moved(to));
        setDirty();
    }

    void stamp(UUID zombie, String by, long now) {
        Notice notice = notices.get(zombie);
        if (notice == null) return;
        notices.put(zombie, notice.caught(by, now));
        setDirty();
    }

    /** 붙어 있는 전단. 잡은 것은 뒤로 간다. */
    public List<Notice> posted(long now) {
        if (notices.values().removeIf(notice -> notice.isCaught() && now - notice.caughtAt() > STAMPED)) setDirty();
        return notices.values().stream().filter(Notice::posted)
                .sorted(Comparator.comparing(Notice::isCaught).thenComparing(Comparator.comparingInt((Notice notice) -> notice.badge().amount()).reversed()).thenComparing(Notice::id))
                .limit(MOST).toList();
    }

    // ---- 포졸 ----

    public boolean hasConstable() {
        return !constables.isEmpty();
    }

    void addConstable(UUID villager) {
        if (constables.add(villager)) setDirty();
    }

    void removeConstable(UUID villager) {
        if (constables.remove(villager)) setDirty();
    }

    // ---- 마을 ----

    /** 처음 보는 마을이면 true */
    boolean visit(BlockPos bell) {
        if (!villages.add(bell.asLong())) return false;
        setDirty();
        return true;
    }

    // ---- 저장 ----

    private static BountyBoard load(CompoundTag tag) {
        BountyBoard board = new BountyBoard();
        for (Tag one : tag.getList("Notices", Tag.TAG_COMPOUND)) {
            Notice notice = Notice.load((CompoundTag) one);
            board.notices.put(notice.id(), notice);
        }
        for (Tag one : tag.getList("Constables", Tag.TAG_INT_ARRAY)) board.constables.add(NbtUtils.loadUUID(one));
        for (long bell : tag.getLongArray("Villages")) board.villages.add(bell);
        return board;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Notice notice : notices.values()) list.add(notice.save());
        tag.put("Notices", list);
        ListTag guards = new ListTag();
        for (UUID villager : constables) guards.add(NbtUtils.createUUID(villager));
        tag.put("Constables", guards);
        tag.put("Villages", new LongArrayTag(new ArrayList<>(villages)));
        return tag;
    }
}
