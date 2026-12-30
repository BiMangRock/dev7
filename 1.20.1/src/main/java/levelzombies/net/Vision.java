package levelzombies.net;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * 여명 교단의 싸움에서 화면에 보일 일 하나.
 *
 * @param boss    일을 일으킨 교주. 없으면 -1
 * @param subject 일을 당한 몸. 없으면 -1
 * @param number  반지름이나 각도, 남은 시간. 뜻은 종류마다 다르다.
 * @param places  벼락이 떨어질 자리처럼 가리키는 곳들
 */
public record Vision(Kind kind, int boss, int subject, Vec3 origin, float number, List<Vec3> places) {
    private static final int MAX_PLACES = 64;

    public enum Kind {
        /** 교주가 하늘에서 내려온다. origin은 무대의 가운데다. */
        OPEN,
        HUBRIS,
        /** number는 길의 각도(라디안) */
        LANE,
        TOTEM, TOTEM_SAFE, VOW,
        /** 차례로 네 줄기씩 떨어진다. */
        BOLTS,
        /** 정수리에 내리꽂히는 황금 벼락 */
        SMITE,
        /** number는 반지름 */
        PILLAR,
        SOULS, SOULS_FREE, SPEARS,
        /** number는 몇 번째 창인지 */
        SPEAR,
        /** places는 하얀 칸 */
        GLASS,
        BLIND,
        /** places는 거울 여섯의 자리 */
        MIRRORS, AIM, PARRY, PRISMS, PRISM_DONE, PRISM_FAIL,
        /** number는 화살의 세기 */
        ECHO, ECHO_AIM, GENESIS, RISE, END,
        /** 백자에 금이 간다. */
        CUT, PUSHED,
        /** 상인의 기도를 받아 강해진다. */
        EMPOWERED,
        /** 예배당으로 올려 주는 빛기둥 */
        LIFT,
        /** 하던 스킬이 끊긴다. */
        STOP,

        // ---- 새 싸움 ----
        /** 유물이 깨진다. */
        RELIC,
        /** 신도를 구했다. number는 지금까지 구한 수, places는 고해소가 바라보는 쪽 */
        SAVED,
        /** 신도가 힘을 보낸다. subject는 거는 신도, number는 힘의 종류, places의 x는 받는 이의 번호 */
        BUFF,
        /** 신도들이 모여 다가온다. */
        GATHER,
        /** 신성함이 묻었다. number는 남은 시간(초) */
        HOLY,
        /** 맡긴 방어구. number는 0부터 투구, 갑옷, 바지, 신발 */
        LAID,
        /** 실명 동안 바닥에 비치는 신의 몸짓. number는 1 날개를 접음, 2 창을 듦 */
        SHADE,
        /** 종이 울린다. 돌아서서 벨 때다. */
        BELL,
        /** 날갯짓으로 밀쳐낸다. */
        GUST,
        /** 거울에서 뻗는 빛. origin은 거울, places의 첫째는 끝, 둘째의 x는 예고 시간(초), y는 거울의 번호 */
        RAY,
        /** 머리 위의 거울에서 내리꽂히는 빛. places의 첫째는 바닥의 자리 */
        DROP,
        /** 거울 밖이나 유리 밖으로 나갔다. number는 남은 시간(초) */
        STRAY,
        /** 거울 밖으로 나간 벌로 신이 광폭해진다. */
        RAGE,
        /** 울타리 밖에 떨어지는 칼날. number는 반지름, places의 x는 예고 시간(초) */
        BLADE,
        /** 출혈. number는 쌓인 수 */
        BLEED,
        /** 마지막 제물. number는 구한 수 */
        OFFER,
        /** 신도 하나가 빛으로 터진다. number는 신도의 종류 */
        OFFERED,
        /** 하늘에서 떨어지는 프리즘. number는 크기, places의 x는 예고 시간(초) */
        PRISMFALL,

        // ---- 여명의 유물. boss와 subject는 쓰는 사람 ----
        /** 날개로 밀쳐낸다. number는 미는 칸, places는 (구한 수, 강화) */
        WING_GUST,
        /** 솟았다가 내려찍는다. origin은 찍을 자리, number는 반지름, places는 (구한 수, 강화, 프리즘 수), (솟기, 떠 있기, 내려오기 초) */
        WING_SLAM,
        /** 신도가 나타난다. subject는 그 신도, number는 종류 */
        CALLED,
        /** 신도가 돕는다. boss는 돕는 신도, subject는 주인, number는 종류 */
        AID,
        /** 붉은 여명으로 변신했다. number는 남은 틱이고 0이면 풀린다. places는 (지난 틱, 강화) */
        FORM,
        /** 심장을 깨우는 동안. number는 걸리는 초 */
        WAKING,
        /** 여섯 날개로 밀쳐낸다. number는 미는 칸 */
        BEAT,
        /** 프리즘 단두대. number는 한 변의 칸, places는 (줄 수, 바라보는 각도, 예고 초) */
        RAIN,
        /** 프리즘 장판. number는 반지름, places는 (강화, 예고 초, 이어지는 초) */
        ROSE,
        /** 검의 천지개벽. number는 반지름, places는 (강화, 걸리는 초) */
        RAPTURE,
        /** 모루에서 강화한다. number는 여신의 조각 수이고 에메랄드면 0, places는 (유물의 차례, 구한 수, 강화하기 전) */
        FORGE,
        /** 유물이나 프리즘이 조각난다. */
        SHATTERED,
        /** 스킬을 다시 쓰기까지. number는 스킬의 차례, places의 x는 틱 */
        REST,

        // ---- 몸의 상태. number는 남은 시간(틱) ----
        /** 몸이 무겁다. places의 x가 걸음의 빠르기다. */
        WEIGHED, BOUND,
        /** 죄악. number는 쌓인 수 */
        SIN,
        /** 대사. number는 몇 번째 대사인지 */
        SAY
    }

    public static Vision at(Kind kind, int boss, Vec3 origin, float number) {
        return new Vision(kind, boss, -1, origin, number, List.of());
    }

    void write(FriendlyByteBuf buffer) {
        buffer.writeEnum(kind);
        buffer.writeVarInt(boss + 1);
        buffer.writeVarInt(subject + 1);
        writePlace(buffer, origin);
        buffer.writeFloat(number);
        buffer.writeCollection(places.subList(0, Math.min(MAX_PLACES, places.size())), Vision::writePlace);
    }

    static Vision read(FriendlyByteBuf buffer) {
        return new Vision(buffer.readEnum(Kind.class), buffer.readVarInt() - 1, buffer.readVarInt() - 1, readPlace(buffer), buffer.readFloat(), buffer.readList(Vision::readPlace));
    }

    private static void writePlace(FriendlyByteBuf buffer, Vec3 place) {
        buffer.writeDouble(place.x);
        buffer.writeDouble(place.y);
        buffer.writeDouble(place.z);
    }

    private static Vec3 readPlace(FriendlyByteBuf buffer) {
        return new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
    }
}
