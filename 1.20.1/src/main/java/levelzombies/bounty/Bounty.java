package levelzombies.bounty;

import levelzombies.data.Kind;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import net.minecraft.util.RandomSource;
import java.util.Set;
import java.util.UUID;

/** 좀비 한 마리가 저지른 일과 걸린 현상금. ZombieData와 함께 저장된다. */
public final class Bounty {
    /** 언어 파일에 있는 이름의 수 */
    public static final int NAMES = 48;
    /** 현상금은 이보다 커지지 않는다. */
    public static final int MOST = 60;
    /** 이만큼 살아남을 때마다 1 */
    private static final int SECONDS_PER_ESSENCE = 600;
    private static final int MOST_VILLAGERS = 10;
    private static final int PER_PLAYER = 5;
    /** 별명이 바뀌는 데 필요한 주민의 수와, 살아남은 시간(게임의 다섯 밤) */
    private static final int MANY_VILLAGERS = 3;
    private static final int LONG_LIFE = 20 * 60 * 5;
    /** 마지막으로 때린 뒤 이만큼은 함께 잡은 것으로 친다. */
    private static final int REMEMBER = 20 * 60;

    private Rank rank = Rank.NONE;
    private int name;
    private int seconds;
    private int villagers;
    private final Set<UUID> players = new HashSet<>();

    /** 때린 플레이어와 그 시각. 저장하지 않는다. */
    private final Map<UUID, Long> hunters = new HashMap<>();

    public Rank rank() {
        return rank;
    }

    /** 처음 수배될 때 이름을 정한다. */
    public void raise(Rank next, RandomSource random) {
        if (rank == Rank.NONE) name = random.nextInt(NAMES);
        rank = next;
    }

    void addSecond() {
        seconds++;
    }

    public void addVillager() {
        villagers++;
    }

    /** 같은 사람은 한 번만 센다. */
    public void addPlayer(UUID player) {
        players.add(player);
    }

    public boolean hasKilled(UUID player) {
        return players.contains(player);
    }

    public int amount() {
        if (rank == Rank.NONE) return 0;
        return Math.min(MOST, rank.base + seconds / SECONDS_PER_ESSENCE + Math.min(MOST_VILLAGERS, villagers) + PER_PLAYER * players.size());
    }

    public Badge badge(Kind kind) {
        if (rank == Rank.NONE) return Badge.NONE;
        Badge.Deed deed = !players.isEmpty() ? Badge.Deed.HERO : villagers >= MANY_VILLAGERS ? Badge.Deed.VILLAGE : seconds >= LONG_LIFE ? Badge.Deed.NIGHTS : Badge.Deed.plain(kind);
        return new Badge(rank, name, deed, amount());
    }

    void hit(UUID player, long now) {
        hunters.put(player, now);
    }

    /** 함께 싸운 사람 모두 */
    public Set<UUID> hunters(long now) {
        hunters.values().removeIf(time -> now - time > REMEMBER);
        return Set.copyOf(hunters.keySet());
    }

    /** 조금 전까지 플레이어와 싸우고 있었는가 */
    public boolean isHunted(long now) {
        return !hunters(now).isEmpty();
    }

    public void clear() {
        load(new CompoundTag());
        hunters.clear();
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Rank", rank.ordinal());
        tag.putInt("Name", name);
        tag.putInt("Seconds", seconds);
        tag.putInt("Villagers", villagers);
        ListTag list = new ListTag();
        for (UUID player : players) list.add(NbtUtils.createUUID(player));
        tag.put("Players", list);
        return tag;
    }

    public void load(CompoundTag tag) {
        rank = Rank.values()[Math.max(0, Math.min(Rank.values().length - 1, tag.getInt("Rank")))];
        name = Math.floorMod(tag.getInt("Name"), NAMES);
        seconds = tag.getInt("Seconds");
        villagers = tag.getInt("Villagers");
        players.clear();
        for (Tag player : tag.getList("Players", Tag.TAG_INT_ARRAY)) players.add(NbtUtils.loadUUID(player));
    }
}
