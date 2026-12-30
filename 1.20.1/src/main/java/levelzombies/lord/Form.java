package levelzombies.lord;

import net.minecraft.world.entity.EntityDimensions;

import java.util.Locale;

/** 망자의 군주의 네 모습. 모인 좀비의 수가 정한다. */
public enum Form {
    THREE("lord3", 0.28, 1, 0.98F, 2.6F, 1.6, 3.1),
    SPIDER("lord6", 0.33, 0.85, 0.98F, 1.4F, 2.9, 1.8),
    GIANT("lord9", 0.24, 1.25, 0.98F, 3.1F, 2.6, 5),
    KING("lord12", 0.17, 1.35, 1.9F, 3.1F, 3.8, 5);

    /** 한 단계에 필요한 좀비 */
    public static final int STEP = 3;

    public final String model;
    final double speed;
    /** 피해에 곱하는 값 */
    final double strength;
    /** 걷고 벽에 부딪히는 크기. 문과 숲을 지날 수 있게 보이는 것보다 작다. */
    final EntityDimensions body;
    /** 공격에 맞는 너비와 높이 */
    final double hitWidth;
    final double hitHeight;

    Form(String model, double speed, double strength, float width, float height, double hitWidth, double hitHeight) {
        this.model = model;
        this.speed = speed;
        this.strength = strength;
        this.body = EntityDimensions.scalable(width, height);
        this.hitWidth = hitWidth;
        this.hitHeight = hitHeight;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** 이 모습으로 남아 있을 수 있는 가장 많은 좀비 */
    public int most() {
        return (ordinal() + 1) * STEP;
    }

    /** 합쳐질 때. 셋이 차야 한 단계 커진다. */
    static Form whenMerged(int count) {
        return values()[Math.min(count / STEP, values().length) - 1];
    }

    /** 흩어질 때. 셋이 모두 떨어져야 한 단계 작아진다. */
    static Form whenShed(int count) {
        return values()[Math.max(1, Math.min((count + STEP - 1) / STEP, values().length)) - 1];
    }
}
