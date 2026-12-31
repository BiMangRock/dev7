package levelzombies.net;

/** 보물 좀비의 장면. 이 차례가 화면에 보내는 번호다. */
public enum TreasureCue {
    /** 들켜서 도망치기 시작한다. */
    SPOTTED,
    /** 맞아서 정수를 흘린다. */
    SPILL,
    /** 상자를 내려놓고 그 속으로 들어간다. */
    ESCAPE,
    /** 시간 안에 잡혀서 보물이 터진다. seconds에 보물의 레벨이 담긴다. */
    BURST;

    public static TreasureCue of(double number) {
        return values()[Math.max(0, Math.min(values().length - 1, (int) number))];
    }
}
