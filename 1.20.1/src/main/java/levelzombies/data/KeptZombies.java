package levelzombies.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 멀어져도 사라지지 않는 좀비의 순위. 10레벨 이상을 모두 적어 두고,
 * 레벨이 높은 순서로 20마리만 남긴다. 월드 전체에 하나만 있다.
 */
public class KeptZombies extends SavedData {
    public static final int MIN_LEVEL = 10;
    public static final int LIMIT = 20;

    private record Entry(int level, int grade, long order) {
    }

    private final Map<UUID, Entry> entries = new HashMap<>();
    private final Set<UUID> kept = new HashSet<>();
    private long nextOrder;

    public static KeptZombies get(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(KeptZombies::load, KeptZombies::new, "levelzombies_kept");
    }

    public boolean isKept(UUID id) {
        return kept.contains(id);
    }

    /** 레벨이나 등급이 바뀌었을 때 부른다. */
    public void update(Zombie zombie, ZombieData data) {
        // 이름표를 달았거나 아이템을 주운 좀비는 게임이 알아서 남기므로 세지 않는다.
        if (data.level() < MIN_LEVEL || zombie.isPersistenceRequired()) {
            remove(zombie.getUUID());
            return;
        }
        put(zombie.getUUID(), data.level(), data.grade());
    }

    public void put(UUID id, int level, int grade) {
        Entry old = entries.get(id);
        Entry entry = new Entry(level, grade, old != null ? old.order : nextOrder++);
        if (!entry.equals(old)) {
            entries.put(id, entry);
            sort();
        }
    }

    public void remove(UUID id) {
        if (entries.remove(id) != null) sort();
    }

    private void sort() {
        kept.clear();
        entries.entrySet().stream()
                .sorted(Map.Entry.comparingByValue(Comparator.comparingInt(Entry::level).reversed()
                        .thenComparing(Comparator.comparingInt(Entry::grade).reversed())
                        .thenComparingLong(Entry::order)))
                .limit(LIMIT)
                .forEach(entry -> kept.add(entry.getKey()));
        setDirty();
    }

    private static KeptZombies load(CompoundTag tag) {
        KeptZombies result = new KeptZombies();
        result.nextOrder = tag.getLong("NextOrder");
        for (Tag element : tag.getList("Zombies", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) element;
            result.entries.put(entry.getUUID("Id"),
                    new Entry(entry.getInt("Level"), entry.getInt("Grade"), entry.getLong("Order")));
        }
        result.sort();
        result.setDirty(false);
        return result;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        entries.forEach((id, entry) -> {
            CompoundTag element = new CompoundTag();
            element.putUUID("Id", id);
            element.putInt("Level", entry.level);
            element.putInt("Grade", entry.grade);
            element.putLong("Order", entry.order);
            list.add(element);
        });
        tag.put("Zombies", list);
        tag.putLong("NextOrder", nextOrder);
        return tag;
    }
}
