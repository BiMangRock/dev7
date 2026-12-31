package levelzombies.dex;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

import java.util.LinkedHashMap;
import java.util.Map;

/** 한 사람이 도감에 적은 것. 플레이어에게 저장되고, 죽거나 책을 잃어도 남는다. */
public final class DexNotes {
    private static final String KEY = "LevelZombiesDex";
    private static final String GIFTS = "Gifts";
    private static final String ENTRIES = "Entries";
    /** 보상을 주는 때(%) */
    public static final int[] GOALS = {25, 50, 75, 100};

    /**
     * @param met   만난 수. 0이면 아직 못 만났다.
     * @param known 설명까지 아는가. 잡거나, 잡아 본 친구에게 배우면 안다.
     */
    public record Note(int met, int slain, boolean known) {
        public static final Note NONE = new Note(0, 0, false);
    }

    private DexNotes() {
    }

    private static CompoundTag open(Player player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG)) root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        CompoundTag kept = root.getCompound(Player.PERSISTED_NBT_TAG);
        if (!kept.contains(KEY)) kept.put(KEY, new CompoundTag());
        CompoundTag book = kept.getCompound(KEY);
        if (!book.contains(ENTRIES)) book.put(ENTRIES, new CompoundTag());
        return book;
    }

    public static Note get(Player player, String id) {
        int[] saved = open(player).getCompound(ENTRIES).getIntArray(id);
        return saved.length < 3 ? Note.NONE : new Note(saved[0], saved[1], saved[2] > 0);
    }

    private static void put(Player player, String id, Note note) {
        open(player).getCompound(ENTRIES).putIntArray(id, new int[]{note.met, note.slain, note.known ? 1 : 0});
    }

    /** 새로 적었으면 true */
    static boolean meet(Player player, String id, boolean count) {
        Note old = get(player, id);
        if (old.met == 0 || count) put(player, id, new Note(old.met + 1, old.slain, old.known));
        return old.met == 0;
    }

    static boolean slay(Player player, String id) {
        Note old = get(player, id);
        put(player, id, new Note(Math.max(1, old.met), old.slain + 1, true));
        return old.met == 0;
    }

    /** 친구의 책에 있는 것을 옮겨 적는다. 만난 수와 잡은 수는 늘지 않는다. */
    static int learn(Player player, Player friend) {
        int count = 0;
        for (String id : Dex.all().keySet()) {
            Note mine = get(player, id), theirs = get(friend, id);
            if (theirs.met == 0 || mine.met > 0 && (mine.known || !theirs.known)) continue;
            put(player, id, new Note(Math.max(1, mine.met), mine.slain, mine.known || theirs.known));
            count++;
        }
        return count;
    }

    public static Map<String, Note> all(Player player) {
        Map<String, Note> notes = new LinkedHashMap<>();
        for (String id : Dex.all().keySet()) {
            Note note = get(player, id);
            if (note.met > 0) notes.put(id, note);
        }
        return notes;
    }

    /** 채운 비율 %. 하나라도 비면 100이 되지 않는다. */
    public static int percent(int met) {
        return met * 100 / Dex.size();
    }

    // ---- 보상 ----

    public static int gifts(Player player) {
        return open(player).getInt(GIFTS);
    }

    static boolean take(Player player, int goal) {
        if (goal < 0 || goal >= GOALS.length || (gifts(player) >> goal & 1) != 0 || percent(all(player).size()) < GOALS[goal]) return false;
        open(player).putInt(GIFTS, gifts(player) | 1 << goal);
        return true;
    }

    /** 마지막 보상까지 받았는가 */
    public static boolean isMaster(Player player) {
        return (gifts(player) >> GOALS.length - 1 & 1) != 0;
    }

    /** 앞에서부터 그만큼 채운다. 시험용 */
    public static void fill(Player player, int percent) {
        int most = (Dex.size() * percent + 99) / 100;
        for (String id : Dex.all().keySet()) if (all(player).size() < most) slay(player, id);
    }

    public static void clear(Player player) {
        open(player);
        player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).remove(KEY);
    }
}
