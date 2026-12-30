package levelzombies.scroll;

import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;

/** 보스 주문서가 무기에 새기는 힘. 핏빛 개화는 개화 주문서에 핏빛 꽃을 발라 만든다. */
public enum Engraving {
    HOLY(0xFFE090),
    FALLEN(0xFF5040),
    STONE(0x80E080),
    BLOOM(0xFF90C0),
    JEST(0xC878FF),
    WRAITH(0x60E8FF),
    BLOOD(0xF03448);

    /** 재로 바꿀 수 있는 것. 이 순서가 모루의 창의 순서다. */
    public static final List<Engraving> TRADED = List.of(HOLY, FALLEN, STONE, BLOOM, JEST, WRAITH);

    public final int color;

    Engraving(int color) {
        this.color = color;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public MutableComponent title() {
        return Component.translatable("levelzombies.scroll." + id());
    }

    /** 같은 보스의 주문서는 바꾸지 않고 강화한다. */
    boolean isSameBoss(Engraving other) {
        return this == other || isFlower() && other.isFlower();
    }

    boolean isFlower() {
        return this == BLOOM || this == BLOOD;
    }

    @Nullable
    public static Engraving byId(String id) {
        for (Engraving one : values()) if (one.id().equals(id)) return one;
        return null;
    }
}
