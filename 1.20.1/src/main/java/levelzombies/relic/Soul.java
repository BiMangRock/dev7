package levelzombies.relic;

import net.minecraft.network.chat.MutableComponent;
import levelzombies.data.Kind;
import levelzombies.myth.MythGear;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.Locale;

/** 특수 좀비가 가끔 떨어뜨리는 영혼. 신화 무기에 하나 끼운다. */
public enum Soul {
    HEALER(Kind.HEALER, 0x6CEC7C, "spark_green"),
    KILLER(Kind.KILLER, 0xE0303C, "blood_drop"),
    TRIDENT(Kind.STORM_TRIDENT, 0xFFF080, "spark_yellow"),
    HORSE(Kind.HORSEMAN, 0x98ECF8, "spark_cyan"),
    CHIEF(Kind.COMMANDER, 0xFF9C34, "spark_gold");

    final Kind kind;
    public final int color;
    /** 무기에서 반짝이는 그림 */
    public final String spark;

    Soul(Kind kind, int color, String spark) {
        this.kind = kind;
        this.color = color;
        this.spark = spark;
    }

    public String id() {
        return "soul_" + name().toLowerCase(Locale.ROOT);
    }

    /** 무기에 붙는 능력의 설명 */
    public MutableComponent power() {
        return Component.translatable("levelzombies." + id());
    }

    /** 무기에 끼운 영혼. 없으면 null */
    @Nullable
    public static Soul in(ItemStack weapon) {
        String id = MythGear.data(weapon).getString("Soul");
        for (Soul soul : values()) if (soul.id().equals(id)) return soul;
        return null;
    }

    static void put(ItemStack weapon, Soul soul) {
        MythGear.edit(weapon).putString("Soul", soul.id());
    }

    @Nullable
    static Soul of(@Nullable Kind kind) {
        for (Soul soul : values()) if (soul.kind == kind) return soul;
        return null;
    }
}
