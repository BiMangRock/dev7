package levelzombies.scroll;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.item.ItemStack;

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
    /** 무기, 화살, 기다리는 주문서가 모두 이 이름으로 적는다. */
    public static final String KEY = "BossScroll";
    /** 강화 한 번마다 피해가 느는 몫 */
    private static final float DAMAGE = 0.08F;

    // ---- 저장 ----

    @Nullable
    public static Rune in(ItemStack weapon) {
        return weapon.hasTag() ? of(weapon.getTag(), KEY) : null;
    }

    @Nullable
    static Rune of(CompoundTag tag, String key) {
        if (!tag.contains(key)) return null;
        CompoundTag data = tag.getCompound(key);
        Engraving kind = Engraving.byId(data.getString("Id"));
        return kind == null ? null : new Rune(kind, data.getInt("Chance"), Math.max(0, data.getInt("Level")));
    }

    CompoundTag save(CompoundTag data) {
        data.putString("Id", kind.id());
        data.putInt("Chance", chance);
        data.putInt("Level", level);
        return data;
    }

    public void put(ItemStack weapon) {
        weapon.getOrCreateTag().put(KEY, save(new CompoundTag()));
    }

    /** 이 힘이 새겨진 무기에 scroll이 성공하면 되는 힘 */
    public Rune raised(Rune scroll) {
        if (!kind.isSameBoss(scroll.kind)) return scroll;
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
