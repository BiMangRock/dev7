package levelzombies.nemesis;

import net.minecraft.nbt.CompoundTag;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** 좀비 한 마리가 기억하는 사람. ZombieData와 함께 저장된다. */
public final class Grudge {
    /** 마지막 단계: 원한의 왕 */
    public static final int LAST = 3;
    /** 단계마다 데려오는 부하 */
    static final int[] GANG = {0, 2, 4, 6};
    /** 지금 있는 복수 큐브 하나에 더 얹어 주는 큐브 */
    static final int[] CUBES = {0, 1, 2, 4};
    /** 단계마다의 몸 크기 */
    private static final double[] SIZE = {1, 1.04, 1.12, 1.22};

    /** 이름의 주인. 없으면 숙적이 아니다. */
    @Nullable
    private UUID owner;
    private String name = "";
    private int stage;
    /** 이름의 주인이 가진 기록과 같아야 진짜다. 다르면 예전에 불러오지 못하고 남은 몸이다. */
    private int token;
    private FlagStyle flag = FlagStyle.NORMAL;
    private final List<Lesson> lessons = new ArrayList<>();
    /** 칼, 활, 마법에 맞은 피해 */
    private final float[] tally = new float[Lesson.values().length];
    /** 습격에 따라온 부하면 숙적의 주인 */
    @Nullable
    private UUID gang;

    // 아래는 저장하지 않는다.
    /** 습격하러 와 있는가. 블록을 부수지 않는다. */
    boolean raiding;
    /** 살아 있는 부하의 수 */
    int guards;
    /** 결투하는 자리. 결투가 아니면 null */
    @Nullable
    public net.minecraft.world.phys.Vec3 ring;
    /** 내려치기를 준비하는 끝, 칼이 박혀 있는 끝, 다시 쓸 수 있는 시각 */
    long slamAt, stuckUntil, slamAgain;
    net.minecraft.world.phys.Vec3 slamWay = net.minecraft.world.phys.Vec3.ZERO;
    public boolean dirty;

    public boolean isNemesis() {
        return owner != null;
    }

    @Nullable
    public UUID owner() {
        return owner;
    }

    public String name() {
        return name;
    }

    public int stage() {
        return stage;
    }

    public int token() {
        return token;
    }

    public FlagStyle flag() {
        return flag;
    }

    public List<Lesson> lessons() {
        return List.copyOf(lessons);
    }

    @Nullable
    public UUID gang() {
        return gang;
    }

    void remember(UUID owner, String name, int token, FlagStyle flag) {
        this.owner = owner;
        this.name = name;
        this.token = token;
        this.flag = flag;
        stage = 0;
        lessons.clear();
        dirty = true;
    }

    void setToken(int token) {
        this.token = token;
    }

    void setFlag(FlagStyle flag) {
        this.flag = flag;
        dirty = true;
    }

    void rise() {
        stage = Math.min(LAST, stage + 1);
        dirty = true;
    }

    void join(UUID leader) {
        gang = leader;
        dirty = true;
    }

    void hurt(Lesson way, float amount) {
        tally[way.ordinal()] += amount;
    }

    /** 가장 많이 맞은 공격 가운데 아직 배우지 않은 것 */
    @Nullable
    Lesson learn() {
        Lesson best = null;
        for (Lesson lesson : Lesson.values()) if (!lessons.contains(lesson) && (best == null || tally[lesson.ordinal()] > tally[best.ordinal()])) best = lesson;
        if (best != null) lessons.add(best);
        dirty = true;
        return best;
    }

    public double size() {
        return isNemesis() ? SIZE[stage] : 1;
    }

    /** 복사한 몸이나 되살아난 몸은 이름을 잊는다. */
    public void clear() {
        load(new CompoundTag());
        raiding = false;
        guards = 0;
        ring = null;
        slamAt = stuckUntil = 0;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        if (owner != null) {
            tag.putUUID("Owner", owner);
            tag.putString("Name", name);
            tag.putInt("Stage", stage);
            tag.putInt("Token", token);
            tag.putInt("Flag", flag.ordinal());
            tag.putInt("Lessons", Lesson.pack(lessons));
        }
        for (Lesson lesson : Lesson.values()) if (tally[lesson.ordinal()] > 0) tag.putFloat("Hurt" + lesson.ordinal(), tally[lesson.ordinal()]);
        if (gang != null) tag.putUUID("Gang", gang);
        return tag;
    }

    public void load(CompoundTag tag) {
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        name = tag.getString("Name");
        stage = Math.max(0, Math.min(LAST, tag.getInt("Stage")));
        token = tag.getInt("Token");
        flag = FlagStyle.at(tag.getInt("Flag"));
        lessons.clear();
        lessons.addAll(Lesson.unpack(tag.getInt("Lessons")));
        for (Lesson lesson : Lesson.values()) tally[lesson.ordinal()] = tag.getFloat("Hurt" + lesson.ordinal());
        gang = tag.hasUUID("Gang") ? tag.getUUID("Gang") : null;
        dirty = true;
    }
}
