package levelzombies.grove;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** 숲의 신수 여덟. 앞의 넷은 봄의 지팡이, 뒤의 넷은 시든 지팡이가 부른다. 길이는 블록 */
public enum BeastKind {
    DEER(30, 1.1F, 2.6F, 0.3, 0), BUTTERFLY(16, 0.9F, 1.6F, 0.3, 4), RABBIT(18, 0.8F, 1.3F, 0.3, 0), KOI(20, 0.9F, 1.4F, 0.3, 0),
    TURTLE(45, 1.5F, 1.8F, 0.24, 0), FOX(24, 1, 1.9F, 0.32, 3), OWL(18, 0.9F, 2, 0.3, 5), PEACOCK(22, 1, 2.2F, 0.27, 2);

    public static final int STAGES = 3;
    private static final double[] HEALTH = {1, 1.5, 2};
    private static final double[] MIGHT = {1, 1.25, 1.5};

    final int health;
    final float width;
    final float height;
    final double speed;
    /** 한 번 맞힐 때의 피해. 공격하지 않는 신수는 0 */
    final float damage;

    BeastKind(int health, float width, float height, double speed, float damage) {
        this.health = health;
        this.width = width;
        this.height = height;
        this.speed = speed;
        this.damage = damage;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public boolean isWilt() {
        return ordinal() >= 4;
    }

    public Component title() {
        return new TranslatableComponent("levelzombies.beast." + id());
    }

    /** 하는 일 한 줄 */
    public Component about() {
        return new TranslatableComponent("levelzombies.beast." + id() + ".about");
    }

    static List<BeastKind> of(boolean wilt) {
        return Arrays.stream(values()).filter(kind -> kind.isWilt() == wilt).toList();
    }

    /** stage는 1부터 */
    public static double health(int stage) {
        return HEALTH[stage - 1];
    }

    /** 공격력과 회복량의 배율 */
    public static double might(int stage) {
        return MIGHT[stage - 1];
    }
}
