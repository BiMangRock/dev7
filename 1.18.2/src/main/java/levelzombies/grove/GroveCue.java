package levelzombies.grove;

import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/** 숲의 신수와 무기의 장면. value의 뜻은 장면마다 다르다. */
public enum GroveCue {
    /** 지팡이로 부른다. 자리마다 문이나 갈라진 땅이 생긴다. value는 부르는 시간 */
    CALL_SPRING, CALL_WILT,
    /** 신수가 나온다. value는 신수의 번호 */
    BORN,
    /** 순간이동으로 사라지고 나타난다. value는 신수의 번호 */
    WARP_OUT, WARP_IN,
    /** 쓰러진다. value는 신수의 번호 */
    FALL,
    /** 사슴이 약 올린다. */
    TAUNT,
    /** 약이 오른 적. 상대는 사슴, value는 이어지는 시간 */
    TAUNTED,
    /** 나비의 별 씨앗이 상대에게 간다. value는 날아가는 시간 */
    STAR,
    /** 토끼가 내려앉은 자리. value가 1이면 크게 뛴 것 */
    LANDED,
    /** 잉어의 연못이 주인을 따라다닌다. value는 이어지는 시간 */
    POND,
    /** 회복한 양 */
    HEALED,
    /** 거북의 보호막이 주인을 따라다닌다. value는 이어지는 시간 */
    DOME, DOME_END,
    /** 막아 낸 자리 */
    DEFLECT,
    /** 여우가 뛰어넘어 홀린다. value는 홀리는 시간 */
    CHARMED,
    /** 홀린 적이 때린 자리 */
    CHARM_HIT,
    /** 부엉이가 씨앗을 떨어뜨린다. value는 떠 있는 시간 */
    FLOATED, FLOAT_END,
    /** 공작의 눈에서 상대에게 빛줄기 */
    BEAM,
    /** 공작이 노리는 적 둘레의 눈 기둥 */
    EYED,
    /** 꽃가루 구름. value는 가루의 번호 */
    CLOUD,
    ASLEEP, AWAKE,
    SNEEZE,
    /** 불씨가 붙었다. value는 터질 때까지의 시간 */
    SPARK, BOOM,
    /** 망치를 치켜든다. value는 내려칠 때까지의 시간 */
    HEAVE,
    /** 내려쳤다. value는 단계 */
    SLAM;

    public static GroveCue of(float number) {
        return values()[(int) number];
    }

    public void show(Entity source, @Nullable Entity target, double value, Vec3... places) {
        Stage.show(Scene.GROVE, source, target, value, ordinal(), List.of(places));
    }

    public void showAt(Entity source, Vec3 place, double value) {
        Stage.showAt(Scene.GROVE, source, place, value, ordinal());
    }

    /** from에서 to 쪽을 앞으로 본다. */
    public void showFrom(Entity source, Vec3 from, Vec3 to, double value) {
        Stage.showFrom(Scene.GROVE, source, from, to, value, ordinal(), List.of(to));
    }
}
