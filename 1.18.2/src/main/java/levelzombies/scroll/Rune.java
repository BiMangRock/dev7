package levelzombies.scroll;

import levelzombies.myth.MythGear;
import levelzombies.reward.DawnRelic;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.TridentItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;

/**
 * 무기에 새겨진 주문서 하나. 세기는 모두 여기서 정한다.
 *
 * @param chance 새긴 주문서의 성공 확률(100, 60, 10). 낮을수록 세다.
 * @param level  같은 보스의 주문서로 강화한 수. 끝이 없다.
 */
public record Rune(Engraving kind, int chance, int level) {
    public static final int[] CHANCES = {100, 60, 10};
    /** 무기와 화살에 맨 먼저 새긴 힘. 겹쳐 새기기 전의 무기도 이 이름으로 적혀 있다. */
    public static final String KEY = "BossScroll";
    /** 그 뒤에 새긴 다른 보스의 힘들 */
    private static final String MORE = "BossScrollMore";
    /** 실패해서 타 버린 칸의 수 */
    private static final String BURNT = "BossScrollBurnt";
    /** 강화 한 번마다 피해가 느는 몫 */
    private static final float DAMAGE = 0.08F;

    // ---- 저장 ----

    /** 맨 먼저 새긴 힘. 무기의 색과 반짝임을 정한다. */
    @Nullable
    public static Rune in(ItemStack weapon) {
        return weapon.hasTag() ? of(weapon.getTag(), KEY) : null;
    }

    /** 새겨진 힘 모두. 새긴 순서대로다. */
    public static List<Rune> all(ItemStack weapon) {
        return weapon.hasTag() ? all(weapon.getTag()) : List.of();
    }

    static List<Rune> all(CompoundTag tag) {
        Rune first = of(tag, KEY);
        if (first == null) return List.of();
        ListTag more = tag.getList(MORE, Tag.TAG_COMPOUND);
        if (more.isEmpty()) return List.of(first);
        List<Rune> runes = new ArrayList<>(List.of(first));
        for (int i = 0; i < more.size(); i++) {
            Rune rune = read(more.getCompound(i));
            if (rune != null) runes.add(rune);
        }
        return runes;
    }

    static void putAll(CompoundTag tag, List<Rune> runes) {
        tag.remove(KEY);
        tag.remove(MORE);
        if (runes.isEmpty()) return;
        tag.put(KEY, runes.get(0).save(new CompoundTag()));
        if (runes.size() == 1) return;
        ListTag more = new ListTag();
        for (Rune rune : runes.subList(1, runes.size())) more.add(rune.save(new CompoundTag()));
        tag.put(MORE, more);
    }

    @Nullable
    static Rune of(CompoundTag tag, String key) {
        return tag.contains(key) ? read(tag.getCompound(key)) : null;
    }

    @Nullable
    private static Rune read(CompoundTag data) {
        Engraving kind = Engraving.byId(data.getString("Id"));
        return kind == null ? null : new Rune(kind, data.getInt("Chance"), Math.max(0, data.getInt("Level")));
    }

    CompoundTag save(CompoundTag data) {
        data.putString("Id", kind.id());
        data.putInt("Chance", chance);
        data.putInt("Level", level);
        return data;
    }

    /** 이 힘 하나만 새겨진 무기로 만든다. */
    public void put(ItemStack weapon) {
        putAll(weapon.getOrCreateTag(), List.of(this));
    }

    /** 같은 보스의 힘이 있으면 강화하고, 없으면 새 줄로 더한다. 새겨진 힘을 돌려준다. */
    Rune addTo(ItemStack weapon) {
        List<Rune> runes = new ArrayList<>(all(weapon));
        for (int i = 0; i < runes.size(); i++) {
            if (!runes.get(i).kind.isSameBoss(kind)) continue;
            Rune made = runes.get(i).raised(this);
            runes.set(i, made);
            putAll(weapon.getOrCreateTag(), runes);
            return made;
        }
        runes.add(this);
        putAll(weapon.getOrCreateTag(), runes);
        return this;
    }

    /** 명령어로 넣는 힘. 같은 보스의 줄은 이것으로 바꾼다. */
    public Rune addLine(ItemStack weapon) {
        List<Rune> runes = new ArrayList<>(all(weapon));
        runes.removeIf(rune -> rune.kind.isSameBoss(kind));
        runes.add(this);
        putAll(weapon.getOrCreateTag(), runes);
        return this;
    }

    // ---- 칸 ----

    /** 주문서를 바를 수 있는 횟수. 실패해도 한 칸을 쓴다. */
    public static int slots(ItemStack weapon) {
        Item item = weapon.getItem();
        if (MythGear.is(weapon) || item instanceof DawnRelic) return 7;
        if (item instanceof TridentItem) return 4;
        if (item instanceof TieredItem tiered) return Mth.clamp(tiered.getTier().getLevel() + 1, 2, 5);
        return 3;
    }

    /** 이 힘이 차지한 칸 */
    public int size() {
        return level == Integer.MAX_VALUE ? level : level + 1;
    }

    public static int burnt(ItemStack weapon) {
        return weapon.hasTag() ? Math.max(0, weapon.getTag().getInt(BURNT)) : 0;
    }

    static void setBurnt(ItemStack weapon, int count) {
        if (count > 0) weapon.getOrCreateTag().putInt(BURNT, count);
        else if (weapon.hasTag()) weapon.getTag().remove(BURNT);
    }

    /** 남은 칸. 예전에 칸보다 많이 강화한 무기는 0이다. */
    public static int free(ItemStack weapon) {
        long left = slots(weapon) - (long) burnt(weapon);
        for (Rune rune : all(weapon)) left -= rune.size();
        return (int) Math.max(0, left);
    }

    /** 이 힘이 새겨진 무기에 같은 보스의 scroll이 성공하면 되는 힘 */
    public Rune raised(Rune scroll) {
        Engraving next = kind == Engraving.BLOOD ? kind : scroll.kind;
        return new Rune(next, Math.min(chance, scroll.chance), level == Integer.MAX_VALUE ? level : level + 1);
    }

    // ---- 세기 ----

    /** 100%, 60%, 10% 가운데 이 확률의 값 */
    private float base(float weak, float middle, float strong) {
        return chance <= 10 ? strong : chance <= 60 ? middle : weak;
    }

    private float grown(float damage) {
        return damage * (1 + DAMAGE * level);
    }

    private static int ticks(float seconds) {
        return Math.round(Math.min(seconds, 1_000_000) * 20);
    }

    /** 10% 주문서에만 붙는 효과가 있는가 */
    public boolean isSpecial() {
        return chance <= 10;
    }

    /** 빛기둥의 피해 */
    public float pillar(boolean undead) {
        if (kind == Engraving.FALLEN) return grown(base(6, 11, 22));
        return grown(undead ? base(6, 10, 21) : base(4, 7, 14));
    }

    /** 굳힐 확률(%) */
    public float stoneChance() {
        return Math.min(100, base(4, 7, 12) + 0.5F * level);
    }

    public int stoneTicks() {
        return ticks(base(1, 1.5F, 2) + 0.1F * level);
    }

    /** 꽃이 터지는 피해 */
    public float burst() {
        return grown(kind == Engraving.BLOOD ? base(6, 11, 22) : base(4, 7, 14));
    }

    public float heal() {
        return base(1, 2, 4) + 0.2F * level;
    }

    public int fireTicks() {
        return ticks(base(2, 3, 5) + 0.2F * level);
    }

    public int iceTicks() {
        return ticks(base(1, 1.5F, 2.5F) + 0.1F * level);
    }

    public float firework() {
        return grown(base(2, 4, 7));
    }

    public int ghostTicks() {
        return ticks(base(5, 10, 20) + level);
    }

    /** 함께 있을 수 있는 유령의 수 */
    public int ghosts() {
        return (int) base(1, 2, 3) + level / 10;
    }

    // ---- 설명 ----

    private static String number(double value) {
        return value == Math.rint(value) ? Long.toString((long) value) : String.format(Locale.ROOT, "%.1f", value);
    }

    private static String seconds(int ticks) {
        return number(ticks / 20.0);
    }

    /** 무엇을 하는지 숫자까지 알려 준다. */
    public Component effect() {
        String key = "levelzombies.scroll." + kind.id() + ".effect";
        return switch (kind) {
            case HOLY -> new TranslatableComponent(key, number(pillar(false)), number(pillar(true)));
            case FALLEN -> new TranslatableComponent(key, number(pillar(false)));
            case STONE -> new TranslatableComponent(key, number(stoneChance()), seconds(stoneTicks()));
            case BLOOM, BLOOD -> new TranslatableComponent(key, number(burst()), number(heal()));
            case JEST -> new TranslatableComponent(key, seconds(fireTicks()), seconds(iceTicks()), number(firework()));
            case WRAITH -> new TranslatableComponent(key, seconds(ghostTicks()), ghosts());
        };
    }

    /** 이름과 설명 */
    public List<Component> lines() {
        List<Component> lines = new ArrayList<>(List.of(title()));
        describe(lines);
        return lines;
    }

    void describe(List<Component> lines) {
        lines.add(effect().copy().withStyle(ChatFormatting.GRAY));
        if (kind == Engraving.FALLEN || kind == Engraving.BLOOD) lines.add(new TranslatableComponent("levelzombies.scroll." + kind.id() + ".cost").withStyle(ChatFormatting.RED));
        if (isSpecial()) lines.add(new TranslatableComponent("levelzombies.scroll." + (kind == Engraving.BLOOD ? Engraving.BLOOM : kind).id() + ".special").withStyle(ChatFormatting.GOLD));
    }

    /** 새긴 무기에 적는 이름 */
    public Component title() {
        Component name = level == 0 ? new TranslatableComponent("levelzombies.scroll.carved", kind.title(), chance)
                : new TranslatableComponent("levelzombies.scroll.carved_up", kind.title(), level, chance);
        return name.copy().withStyle(style -> style.withColor(kind.color));
    }
}
