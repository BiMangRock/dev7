package levelzombies.nemesis;

/** 숙적의 장면. 장면의 number에 차례가 담긴다. */
public enum Moment {
    /** 쓰러진 사람의 이름이 날아가 흉터가 된다. 상대가 이름의 주인이다. */
    BIRTH,
    /** 한 단계 강해진다. */
    RISE,
    /** 이름이 불린 사람의 발밑에 붉은 고리가 생긴다. 주인이 장면의 몸이다. */
    CALL,
    /** 붉은 줄이 보인다. 자리에 줄의 끝이 담긴다. */
    SLAM_READY, SLAM,
    /** 숙적이 부서지고 이름이 주인의 무기로 옮겨 간다. */
    WIN,
    /** 까마귀가 편지를 떨어뜨린다. */
    CROW,
    /** 연기만 남기고 물러난다. */
    LEAVE,
    /** 증표를 새긴 무기가 막아 냈다. */
    POWER;

    public static Moment at(double number) {
        return values()[Math.max(0, Math.min(values().length - 1, (int) number))];
    }
}
