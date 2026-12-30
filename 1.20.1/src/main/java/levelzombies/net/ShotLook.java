package levelzombies.net;

import net.minecraft.world.entity.Entity;

/** 날아가는 화살과 삼지창의 꼬리. 서버는 보통과 다른 것만 알려 준다(Scene.SHOT의 number). */
public enum ShotLook {
    ARROW, FINISHER, GOLD, PINK, CYAN, GREEN, WATER, STORM;

    private static final ShotLook[] SPARKS = {GOLD, PINK, CYAN, GREEN};
    private static final ShotLook[] ALL = values();

    /** 연쇄 폭죽의 index번째 화살 */
    public static ShotLook spark(int index) {
        return SPARKS[Math.floorMod(index, SPARKS.length)];
    }

    public static ShotLook of(int number) {
        return ALL[Math.max(0, Math.min(ALL.length - 1, number))];
    }

    public boolean isTrident() {
        return this == WATER || this == STORM;
    }

    /** 세상에 나온 뒤에 불러야 보고 있는 플레이어에게 닿는다. */
    public void show(Entity shot) {
        if (this != ARROW) Stage.show(Scene.SHOT, shot, 0, ordinal());
    }
}
