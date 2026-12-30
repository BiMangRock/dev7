package levelzombies.mob;

import java.util.Locale;

/** 꽃가루의 종류. 이지는 수면가루만 던진다. */
public enum Powder {
    SLEEP,
    /** 재채기하며 폴짝 뛰어오르고 그때마다 손이 멈춘다. */
    TICKLE,
    /** 가루 속에서 불을 쓰면 터진다. */
    EMBER,
    /** 클로리스가 셋으로 보인다. */
    MIRAGE;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
