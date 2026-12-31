package levelzombies.moon;

import levelzombies.myth.MythConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 붉은 달이 뜬 밤의 기록. 오버월드에 하나만 있고, 서버를 껐다 켜도 이어진다. */
public final class RedMoon extends SavedData {
    public static final int DAY = 24000;
    /** 하늘이 붉어지기 시작하는 때, 달이 뜨는 때, 새벽 */
    public static final int OMEN = 9000, RISE = 13000, DAWN = 23000;
    /** 물결마다 시작하는 때와 한 사람에게 몰려오는 수 */
    static final int[] STARTS = {13300, 16400, 19600}, SIZES = {12, 16, 20};
    public static final int WAVES = STARTS.length;
    /** 이만큼(초)은 버텨야 상을 받는다. 밤의 절반이다. */
    static final int ENOUGH = (DAWN - RISE) / 20 / 2;

    /** 한 사람의 밤 */
    static final class Fighter {
        /** 아직 나오지 않은 좀비 */
        int left;
        /** 몇 번째 물결까지 받았는가 */
        int wave;
        int seconds;
        int slain;
        boolean fallen;
        boolean captain;
        boolean metCaptain;

        private CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putInt("Left", left);
            tag.putInt("Wave", wave);
            tag.putInt("Seconds", seconds);
            tag.putInt("Slain", slain);
            tag.putBoolean("Fallen", fallen);
            tag.putBoolean("Captain", captain);
            tag.putBoolean("MetCaptain", metCaptain);
            return tag;
        }

        private static Fighter load(CompoundTag tag) {
            Fighter fighter = new Fighter();
            fighter.left = tag.getInt("Left");
            fighter.wave = tag.getInt("Wave");
            fighter.seconds = tag.getInt("Seconds");
            fighter.slain = tag.getInt("Slain");
            fighter.fallen = tag.getBoolean("Fallen");
            fighter.captain = tag.getBoolean("Captain");
            fighter.metCaptain = tag.getBoolean("MetCaptain");
            return fighter;
        }
    }

    /** 붉은 달이 떠 있는 날. 0이면 뜨지 않았다. */
    private long tonight;
    /** 마지막으로 끝난 날 */
    private long done;
    /** 명령어로 부른 날 */
    private long called;
    private long warned;
    final Map<UUID, Fighter> fighters = new HashMap<>();

    public static RedMoon get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(RedMoon::load, RedMoon::new, "levelzombies_red_moon");
    }

    public static long day(long time) {
        return time / DAY + 1;
    }

    /** 설정에 적힌 대로라면 이날 밤에 뜨는가 */
    public static boolean isDue(long day) {
        int first = MythConfig.RED_MOON_FIRST.get();
        return MythConfig.RED_MOON.get() && day >= first && (day - first) % MythConfig.RED_MOON_EVERY.get() == 0;
    }

    /** 이날 뒤로 다음 붉은 달까지 며칠인가 */
    public static long next(long day) {
        int first = MythConfig.RED_MOON_FIRST.get(), every = MythConfig.RED_MOON_EVERY.get();
        return day < first ? first - day : every - (day - first) % every;
    }

    /** 이날 밤에 뜨거나 떠 있는가 */
    public boolean isComing(long day) {
        return day != done && (isDue(day) || day == called);
    }

    public boolean isUp() {
        return tonight > 0;
    }

    public long tonight() {
        return tonight;
    }

    void rise(long day) {
        tonight = day;
        fighters.clear();
        setDirty();
    }

    void set() {
        done = tonight;
        tonight = 0;
        fighters.clear();
        setDirty();
    }

    void call(long day) {
        called = day;
        if (done == day) done = 0;
        setDirty();
    }

    /** 그날 처음이면 true */
    boolean warn(long day) {
        if (warned == day) return false;
        warned = day;
        setDirty();
        return true;
    }

    /** 이때까지 시작된 물결의 수 */
    static int waveAt(int hour) {
        int wave = 0;
        while (wave < WAVES && hour >= STARTS[wave]) wave++;
        return wave;
    }

    /** 하늘이 붉은 정도 */
    static float glow(int hour) {
        if (hour < OMEN || hour >= DAWN) return 0;
        return hour >= RISE ? 1 : 0.35F * (hour - OMEN) / (RISE - OMEN);
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putLong("Tonight", tonight);
        tag.putLong("Done", done);
        tag.putLong("Called", called);
        tag.putLong("Warned", warned);
        ListTag list = new ListTag();
        fighters.forEach((id, fighter) -> {
            CompoundTag one = fighter.save();
            one.putUUID("Id", id);
            list.add(one);
        });
        tag.put("Fighters", list);
        return tag;
    }

    private static RedMoon load(CompoundTag tag) {
        RedMoon moon = new RedMoon();
        moon.tonight = tag.getLong("Tonight");
        moon.done = tag.getLong("Done");
        moon.called = tag.getLong("Called");
        moon.warned = tag.getLong("Warned");
        for (Tag one : tag.getList("Fighters", Tag.TAG_COMPOUND)) moon.fighters.put(((CompoundTag) one).getUUID("Id"), Fighter.load((CompoundTag) one));
        return moon;
    }
}
