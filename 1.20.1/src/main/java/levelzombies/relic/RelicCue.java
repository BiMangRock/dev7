package levelzombies.relic;

import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/** 유물과 영혼의 장면. value의 뜻은 장면마다 다르다: 이어지는 시간(초)이나 반지름(블록) */
public enum RelicCue {
    // 망자의 왕관
    CATCH, CAUGHT, ESCAPED, CALLED, LEFT, REWARD, GROWN, FUSE,
    // 부하의 능력
    WEB, LIGHTNING, SLASH_WIDE, FIRE_RAIN, SLAM, ROAR, RIDERS, PRAYER, COMMAND, DASH,
    // 좀비 영혼
    SOCKET, BLEED, HEAL, BANNER, RIDE,
    // 메두사의 눈
    GAZE,
    // 잭의 가면
    BOX, SHOW, JACK_LEFT, SWAP, POTION, CARD, TRICK, PULL, MIMIC_TAKEN, MIMIC_PETRIFY, MIMIC_FLOWERS, ENCORE, GIANT_THROW, GIANT_END,
    // 꽃의 날개
    FLOWER,
    // 떨어진 유물과 증표
    DROPPED, EXCHANGED;

    public static RelicCue of(float number) {
        return values()[(int) number];
    }

    public void show(Entity source) {
        show(source, null, 0, List.of());
    }

    public void show(Entity source, @Nullable Entity target, double value, List<Vec3> places) {
        Stage.show(Scene.RELIC, source, target, value, ordinal(), places);
    }

    public void showAt(Entity source, Vec3 place, double value) {
        Stage.showAt(Scene.RELIC, source, place, value, ordinal());
    }

    /** from에서 시작해 to 쪽을 앞으로 본다. */
    public void showFrom(Entity source, Vec3 from, Vec3 to, double value) {
        Stage.showFrom(Scene.RELIC, source, from, to, value, ordinal(), List.of(to));
    }
}
