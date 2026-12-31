package levelzombies.net;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/** 적응, 영역 전개, 복사, 사망 선고, 봉인의 순간들. Scene.GRIM의 number에 번호와 덧붙인 수가 함께 적힌다. */
public enum GrimCue {
    /** 굳은 자리에 맞아 튕긴다. extra는 줄어든 정도(%) */
    ADAPT_BLOCK,
    /** 모르는 무기에 맞아 판이 깨진다. extra는 깨진 판의 수 */
    ADAPT_BREAK,
    /** 돔의 벽에 부딪힌다. */
    DOME_WALL,
    /** 돔이 깨진다. extra는 반지름(블록) */
    DOME_BREAK,
    /** target의 능력이 흘러온다. extra는 붙는 자리의 번호 */
    COPY,
    COPY_END,
    DOOM_MARK, DOOM_FALL, DOOM_BREAK,
    /** target이 source의 무기를 잠근다. extra는 잠긴 칸의 수 */
    SEAL,
    SEAL_BREAK;

    private static final int EXTRA = 100;

    public static GrimCue of(double number) {
        return values()[(int) number % EXTRA];
    }

    public static int extra(double number) {
        return (int) number / EXTRA;
    }

    public void show(Entity source, @Nullable Entity target, double seconds, int extra) {
        Stage.show(Scene.GRIM, source, target, seconds, ordinal() + EXTRA * extra, List.of());
    }

    public void showAt(Entity source, Vec3 place, double seconds, int extra) {
        Stage.showAt(Scene.GRIM, source, place, seconds, ordinal() + EXTRA * extra);
    }
}
