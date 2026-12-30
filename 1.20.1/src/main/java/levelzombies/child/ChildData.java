package levelzombies.child;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;

/**
 * 한 사람이 키우는 아이의 모든 것. 주인의 저장 정보에 함께 적히므로 껐다 켜거나, 주인이 죽거나, 다른 세계로 가도 잃어버리지 않는다.
 * 세계에 서 있는 {@link Child}는 이것을 보고 다시 나타나는 모습일 뿐이다.
 */
public final class ChildData {
    private static final String KEY = "LevelZombiesChild";
    /** 모습을 정할 때 보는 가장 최근의 먹이 수 */
    private static final int MEMORY = 27;
    public static final int MEALS = 3;
    public static final int FIRST_ROOM = 4;
    public static final int MOST_ROOM = 7;
    /** 숙련, 달인, 명인이 되는 솜씨 점수 */
    static final int[] RANKS = {300, 1000, 3000};
    private static final double[] RANK_POWER = {0, 0.2, 0.45, 0.8};
    public static final int TOP_LEVEL = 3;
    /** 보고 배우거나 한 단계 올리는 데 드는 횟수 */
    public static final int SHOWN = 100;
    /** 다른 꽃을 이만큼, 사흘에 걸쳐 먹이면 삐뚤어진 아이가 돌아온다. */
    static final int REPENT_MEALS = 9;
    static final int REPENT_DAYS = 3;
    static final int GUARDED = 10;
    static final int TOGETHER = 100;

    // ---- 아이 ----

    /** 아이가 없으면 null */
    @Nullable
    UUID id;
    boolean fire;
    String name = "";
    int kills;
    float health = -1;
    Form form = Form.RAINBOW;
    final List<Form> diet = new ArrayList<>();
    /** 지금까지 먹은 수. 아기의 머리 장식이 이만큼 자란다. */
    int meals;
    long mealDay = -1;
    int mealsToday;
    long fedAt = Long.MIN_VALUE / 2;
    int repentMeals;
    int repentDays;
    long repentDay = -1;
    final double[] points = new double[Form.values().length];
    /** 앞 아이에게 물려받은 힘 */
    double legacy;
    @Nullable
    BlockPos waiting;
    String waitingIn = "";
    /** 지니고 있는 용서의 꽃과, 이미 한 송이를 받았는가 */
    boolean mercy;
    boolean mercyGiven;

    // ---- 기술 ----

    final Map<Act, Integer> levels = new EnumMap<>(Act.class);
    /** 마지막 단계에서 고른 길: 1 세게, 2 넓게, 3 자주 */
    final Map<Act, Integer> paths = new EnumMap<>(Act.class);
    final List<Act> slots = new ArrayList<>();
    int room = FIRST_ROOM;
    int bows;
    int shields;
    final Set<Act> found = EnumSet.noneOf(Act.class);
    @Nullable
    Act secret;
    /** 다시 부를 수 있는 떠난 친구의 모습 */
    Form friend = Form.RED;
    long secretReady;
    long petalDay = -1;
    int guarded;
    boolean feared;
    int moonTicks;
    int together;

    // ---- 아이가 떠나도 남는 것 ----

    /** 마지막으로 떠난 아이. 그 아이가 남긴 꽃만 다음 아이에게 힘을 준다. */
    @Nullable
    UUID lastId;
    /** 아직 땅에 놓지 못한 남겨진 꽃 */
    ItemStack flower = ItemStack.EMPTY;
    /** 보스에게서 상인을 구해 준 적이 있는가 */
    boolean savedTrader;
    long nextVisit;

    // ---- 읽고 쓰기 ----

    static ChildData read(Player player) {
        return of(player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(KEY));
    }

    public static ChildData of(CompoundTag tag) {
        ChildData data = new ChildData();
        data.lastId = tag.hasUUID("LastId") ? tag.getUUID("LastId") : null;
        data.flower = ItemStack.of(tag.getCompound("Flower"));
        data.savedTrader = tag.getBoolean("SavedTrader");
        data.nextVisit = tag.getLong("NextVisit");
        if (!tag.hasUUID("Id")) return data;
        data.id = tag.getUUID("Id");
        data.fire = tag.getBoolean("Fire");
        data.name = tag.getString("Name");
        data.kills = tag.getInt("Kills");
        data.health = tag.getFloat("Health");
        data.form = Form.of(tag.getInt("Form"));
        for (int food : tag.getIntArray("Diet")) data.diet.add(Form.of(food));
        data.meals = tag.getInt("Meals");
        data.mealDay = tag.getLong("MealDay");
        data.mealsToday = tag.getInt("MealsToday");
        data.fedAt = tag.getLong("FedAt");
        data.repentMeals = tag.getInt("RepentMeals");
        data.repentDays = tag.getInt("RepentDays");
        data.repentDay = tag.getLong("RepentDay");
        CompoundTag points = tag.getCompound("Points"), levels = tag.getCompound("Levels"), paths = tag.getCompound("Paths");
        for (Form form : Form.values()) data.points[form.ordinal()] = points.getDouble(form.id());
        for (Act act : Act.values()) {
            if (levels.contains(act.id())) data.levels.put(act, levels.getInt(act.id()));
            if (paths.contains(act.id())) data.paths.put(act, paths.getInt(act.id()));
        }
        data.legacy = tag.getDouble("Legacy");
        if (tag.contains("Waiting")) data.waiting = NbtUtils.readBlockPos(tag.getCompound("Waiting"));
        data.waitingIn = tag.getString("WaitingIn");
        data.mercy = tag.getBoolean("Mercy");
        data.mercyGiven = tag.getBoolean("MercyGiven");
        acts(tag, "Slots", data.slots);
        data.room = Mth.clamp(tag.getInt("Room"), FIRST_ROOM, MOST_ROOM);
        data.bows = tag.getInt("Bows");
        data.shields = tag.getInt("Shields");
        acts(tag, "Found", data.found);
        data.secret = tag.contains("Secret") ? named(tag.getString("Secret")) : null;
        data.friend = Form.of(tag.getInt("Friend"));
        data.secretReady = tag.getLong("SecretReady");
        data.petalDay = tag.getLong("PetalDay");
        data.guarded = tag.getInt("Guarded");
        data.feared = tag.getBoolean("Feared");
        data.moonTicks = tag.getInt("MoonTicks");
        data.together = tag.getInt("Together");
        return data;
    }

    void write(Player player) {
        CompoundTag kept = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        kept.put(KEY, save());
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
    }

    private CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        if (lastId != null) tag.putUUID("LastId", lastId);
        if (!flower.isEmpty()) tag.put("Flower", flower.save(new CompoundTag()));
        tag.putBoolean("SavedTrader", savedTrader);
        tag.putLong("NextVisit", nextVisit);
        if (id != null) writeChild(tag);
        return tag;
    }

    /** 창에 보일 내용. 화면 쪽에서 {@link #of}로 다시 읽는다. 시각은 남은 시간으로 바꾸어 보낸다. */
    public CompoundTag sheet(Level level) {
        CompoundTag tag = save();
        tag.putInt("MealsLeft", mealsLeft(Math.floorDiv(level.getDayTime(), 24000L)));
        tag.putLong("SecretLeft", Math.max(0, secretReady - level.getGameTime()));
        return tag;
    }

    private void writeChild(CompoundTag tag) {
        tag.putUUID("Id", id);
        tag.putBoolean("Fire", fire);
        tag.putString("Name", name);
        tag.putInt("Kills", kills);
        tag.putFloat("Health", health);
        tag.putInt("Form", form.ordinal());
        tag.putIntArray("Diet", diet.stream().map(Form::ordinal).toList());
        tag.putInt("Meals", meals);
        tag.putLong("MealDay", mealDay);
        tag.putInt("MealsToday", mealsToday);
        tag.putLong("FedAt", fedAt);
        tag.putInt("RepentMeals", repentMeals);
        tag.putInt("RepentDays", repentDays);
        tag.putLong("RepentDay", repentDay);
        CompoundTag points = new CompoundTag(), levels = new CompoundTag(), paths = new CompoundTag();
        for (Form form : Form.values()) points.putDouble(form.id(), this.points[form.ordinal()]);
        this.levels.forEach((act, level) -> levels.putInt(act.id(), level));
        this.paths.forEach((act, path) -> paths.putInt(act.id(), path));
        tag.put("Points", points);
        tag.put("Levels", levels);
        tag.put("Paths", paths);
        tag.putDouble("Legacy", legacy);
        if (waiting != null) tag.put("Waiting", NbtUtils.writeBlockPos(waiting));
        tag.putString("WaitingIn", waitingIn);
        tag.putBoolean("Mercy", mercy);
        tag.putBoolean("MercyGiven", mercyGiven);
        tag.putString("Slots", String.join(",", slots.stream().map(Act::id).toList()));
        tag.putInt("Room", room);
        tag.putInt("Bows", bows);
        tag.putInt("Shields", shields);
        tag.putString("Found", String.join(",", found.stream().map(Act::id).toList()));
        if (secret != null) tag.putString("Secret", secret.id());
        tag.putInt("Friend", friend.ordinal());
        tag.putLong("SecretReady", secretReady);
        tag.putLong("PetalDay", petalDay);
        tag.putInt("Guarded", guarded);
        tag.putBoolean("Feared", feared);
        tag.putInt("MoonTicks", moonTicks);
        tag.putInt("Together", together);
    }

    private static void acts(CompoundTag tag, String key, Collection<Act> into) {
        for (String name : tag.getString(key).split(",")) if (named(name) != Act.NONE) into.add(named(name));
    }

    private static Act named(String id) {
        return Arrays.stream(Act.values()).filter(act -> act.id().equals(id)).findFirst().orElse(Act.NONE);
    }

    // ---- 시작과 끝 ----

    boolean hasChild() {
        return id != null;
    }

    /** 새 아이. 떠난 아이와 상인의 기억만 남긴다. */
    ChildData begin(boolean fire) {
        ChildData next = forget();
        next.id = UUID.randomUUID();
        next.fire = fire;
        return next;
    }

    ChildData forget() {
        ChildData next = new ChildData();
        next.lastId = lastId;
        next.flower = flower;
        next.savedTrader = savedTrader;
        next.nextVisit = nextVisit;
        return next;
    }

    // ---- 자라기 ----

    public Age age() {
        return Age.of(kills);
    }

    /** 어린이가 되기 전에는 모습이 없지만, 무엇을 먹었는지는 머리 장식으로 보인다. */
    public Form form() {
        return form;
    }

    boolean canEat(long day) {
        return day != mealDay || mealsToday < MEALS;
    }

    int mealsLeft(long day) {
        return day == mealDay ? Math.max(0, MEALS - mealsToday) : MEALS;
    }

    /** 먹이 하나를 먹는다. 모습이 바뀌었으면 참이다. */
    boolean eat(Form food, long day) {
        if (day != mealDay) mealsToday = 0;
        mealDay = day;
        mealsToday++;
        meals++;
        // 핏빛 꽃은 한 송이로도 모습을 크게 바꾼다.
        int times = food == Form.RAGE ? Math.min(diet.size(), MEMORY / 2) + 1 : 1;
        for (int i = 0; i < times; i++) diet.add(food);
        while (diet.size() > MEMORY) diet.remove(0);
        if (food == Form.WITHER) {
            repentMeals = repentDays = 0;
        } else if (form == Form.WITHER) {
            repentMeals++;
            if (repentDay != day) repentDays++;
            repentDay = day;
            if (repentMeals >= REPENT_MEALS && repentDays >= REPENT_DAYS) {
                diet.removeIf(old -> old == Form.WITHER);
                repentMeals = repentDays = 0;
            }
        }
        Form next = grownFrom(diet);
        // 삐뚤어진 아이는 다 뉘우칠 때까지 그대로다. 핏빛 꽃만은 바로 바꾼다.
        if (form == Form.WITHER && next != Form.WITHER && next != Form.RAGE && diet.contains(Form.WITHER)) next = Form.WITHER;
        boolean changed = next != form;
        form = next;
        return changed;
    }

    /** 가장 많이 먹은 것. 그것이 절반을 넘지 않으면 골고루 먹은 것이다. */
    static Form grownFrom(List<Form> diet) {
        int[] counts = new int[Form.values().length];
        for (Form food : diet) counts[food.ordinal()]++;
        for (Form food : Form.values()) if (counts[food.ordinal()] * 2 > diet.size()) return food;
        return Form.RAINBOW;
    }

    // ---- 솜씨 ----

    double points() {
        return points[form.ordinal()];
    }

    /** 0 어른, 1 숙련, 2 달인, 3 명인 */
    public int rank() {
        return rank(points());
    }

    static int rank(double points) {
        int rank = 0;
        while (rank < RANKS.length && points >= RANKS[rank]) rank++;
        return rank;
    }

    /** 명인이 된 뒤에 끝없이 쌓이는 별. n번째 별에는 1000 + 100(n - 1)점이 든다. */
    public int stars() {
        double left = points() - RANKS[2];
        int stars = 0;
        while (left >= 1000 + 100 * stars) {
            left -= 1000 + 100 * stars;
            stars++;
        }
        return stars;
    }

    /** 솜씨와 물려받은 힘까지 더한 세기. 갓 자란 어른이 1이다. */
    double power() {
        return (1 + (age() == Age.ADULT ? RANK_POWER[rank()] + 0.02 * stars() : 0) + legacy) * (fire ? 1.25 : 1);
    }

    double maxHealth() {
        double health = age().health;
        if (age().isAtLeast(Age.CHILD)) health *= form.health;
        // 나무 수호자의 솜씨는 버티는 힘이다.
        if (age() == Age.ADULT && form == Form.TREE) health *= 1 + RANK_POWER[rank()] + 0.02 * stars();
        return Math.round(health * (fire ? 1.25 : 1));
    }

    // ---- 기술 ----

    public int level(Act act) {
        return levels.getOrDefault(act, 0);
    }

    public int path(Act act) {
        return paths.getOrDefault(act, 0);
    }

    boolean knows(Act act) {
        return switch (act.group) {
            case OWN -> age() == Age.ADULT && act.ordinal() - Act.ATTACK.ordinal() <= rank();
            case LEARNED -> levels.containsKey(act);
            case FIRE -> fire && age() == Age.ADULT;
            case HIDDEN -> found.contains(act);
            default -> false;
        };
    }

    /** 새로 얻은 기술은 빈 칸이 있으면 바로 들어간다. */
    void place(Act act) {
        if (!slots.contains(act) && slots.size() < room) slots.add(act);
    }

    /** 새로 배운 기술은 칸이 가득 차 있으면 숙련이나 달인의 기술과 바꾼다. 마음에 들지 않으면 수첩에서 되돌릴 수 있다. */
    void learn(Act act) {
        place(act);
        if (slots.contains(act)) return;
        if (slots.remove(Act.SKILLED) || slots.remove(Act.EXPERT)) slots.add(act);
    }

    /** 칸에 든 것 가운데 지금 모습이 쓸 수 있는 것. 아무것도 없으면 기본 공격 */
    List<Act> ready() {
        List<Act> ready = slots.stream().filter(this::knows).limit(room).toList();
        return ready.isEmpty() ? List.of(Act.ATTACK) : ready;
    }

    /** 마지막 단계의 길을 골라야 하는 기술 */
    @Nullable
    public Act undecided() {
        return Act.LEARNED.stream().filter(act -> level(act) >= TOP_LEVEL && path(act) == 0).findFirst().orElse(null);
    }

    // ---- 창에 보이기 ----

    public boolean isFire() {
        return fire;
    }

    public int kills() {
        return kills;
    }

    /** 이번 솜씨에서 쌓은 점수와 다음 솜씨까지의 점수 */
    public double[] progress() {
        int rank = rank();
        if (rank < RANKS.length) return new double[]{points(), RANKS[rank]};
        double left = points() - RANKS[2];
        for (int star = 0; star < stars(); star++) left -= 1000 + 100 * star;
        return new double[]{left, 1000 + 100 * stars()};
    }

    public int room() {
        return room;
    }

    /** 칸에 든 것 가운데 지금 모습이 쓸 수 있는 것 */
    public List<Act> used() {
        return slots.stream().filter(this::knows).toList();
    }

    /** 자라는 동안 쓰던 것까지, 지금 할 줄 아는가 */
    public boolean canDo(Act act) {
        return switch (act) {
            case HOP -> true;
            case THROW -> age().isAtLeast(Age.BABY);
            case TRICK -> age().isAtLeast(Age.CHILD);
            case ATTACK -> age().isAtLeast(Age.TEEN);
            default -> knows(act);
        };
    }

    /** 곁에서 보고 배우는 기술을 몇 번 보았는가 */
    public int seen(Act act) {
        return act == Act.ARROW ? bows : act == Act.GUARD ? shields : 0;
    }

    @Nullable
    public Act heldSecret() {
        return secret;
    }

    public boolean isWaiting() {
        return waiting != null;
    }

    public boolean hasMercy() {
        return mercy;
    }
}
