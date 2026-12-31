package levelzombies.net;

/** 낚시꾼의 장면. 이 차례가 화면에 보내는 번호다. */
public enum FisherCue {
    /** 낚싯대를 뒤로 젖힌다. seconds 뒤에 던진다. */
    READY,
    /** 바늘이 떨어질 자리들. seconds 뒤에 떨어진다. */
    AIM,
    /** 바늘이 날아간다. places는 떨어질 자리들 */
    CAST,
    /** 바늘에 걸렸다. target이 걸린 사람이고, 끌려오는 동안 이어진다. */
    HOOKED,
    /** 걸린 사람 대신 손에 든 것이 딸려 온다. */
    STOLEN,
    /** 바구니에 꽂았다. */
    KEPT,
    /** 끌려온 사람이 물을 튀기며 떨어진다. */
    LANDED,
    /** 뜰채로 때렸다. */
    SLAPPED,
    /** 줄이 끊어져 뒤로 넘어진다. */
    CUT;

    public static FisherCue of(double number) {
        return values()[Math.max(0, Math.min(values().length - 1, (int) number))];
    }
}
