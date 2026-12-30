package levelzombies.scroll;

import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import javax.annotation.Nullable;

/** 주문서와 특별한 꽃의 장면. value의 뜻은 장면마다 다르다: 힘의 번호({@link #code}), 이어지는 시간(초), 반지름(블록) */
public enum ScrollCue {
    // 새기기
    CARVE, CARVED, FAILED, BLEND, TRADE, SIGN,
    // 때릴 때
    LIGHT, HOLY_PILLAR, BLOOD_PILLAR, PRISM, SPLINTERS, PLANT, BLOOD_PLANT, BURST, BLOOD_BURST, HEAL, FIRE, ICE, FIREWORK, GHOST, GHOST_LEFT, GHOST_BURST,
    // 클로리스가 남긴 꽃
    BLOOD_FLOWER, MERCY_FLOWER;

    public static ScrollCue of(float number) {
        return values()[(int) number];
    }

    /** 힘과 확률을 수 하나로 */
    static int code(Rune rune) {
        return rune.kind().ordinal() * 3 + (rune.chance() <= 10 ? 2 : rune.chance() <= 60 ? 1 : 0);
    }

    public static Engraving kindOf(double code) {
        return Engraving.values()[Math.floorMod((int) code / 3, Engraving.values().length)];
    }

    public static int chanceOf(double code) {
        return Rune.CHANCES[Math.floorMod((int) code, 3)];
    }

    void show(Entity source, double value) {
        show(source, null, value);
    }

    void show(Entity source, @Nullable Entity target, double value) {
        Stage.show(Scene.SCROLL, source, target, value, ordinal(), List.of());
    }

    /** source가 place에서 무언가를 받는 장면 */
    void showFrom(Entity source, Vec3 place, double value) {
        Stage.show(Scene.SCROLL, source, null, value, ordinal(), List.of(place));
    }

    public void showAt(Entity source, Vec3 place, double value) {
        Stage.showAt(Scene.SCROLL, source, place, value, ordinal());
    }

    /** 온 서버에 보인다. */
    public void showAll(Entity source, double value) {
        Stage.showAll(Scene.SCROLL, source, value, ordinal());
    }
}
