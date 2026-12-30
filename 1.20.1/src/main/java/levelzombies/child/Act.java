package levelzombies.child;

import net.minecraft.network.chat.MutableComponent;
import levelzombies.scroll.Engraving;
import net.minecraft.network.chat.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** 아이가 하는 동작과 기술. 이름과 설명은 언어 파일의 levelzombies.child.act.*에 있다. */
public enum Act {
    NONE(Group.MOOD, 0),
    // 자라면서 쓰는 것
    HOP(Group.YOUNG, 8), THROW(Group.YOUNG, 3), TRICK(Group.YOUNG, 7),
    // 제 모습의 싸움: 기본 공격과 숙련, 달인, 명인의 기술
    ATTACK(Group.OWN, 3.4), SKILLED(Group.OWN, 9), EXPERT(Group.OWN, 14), MASTER(Group.OWN, 24),
    // 배우는 것
    BLOOM(Group.LEARNED, 18), STONE(Group.LEARNED, 16), JEST(Group.LEARNED, 22), WRAITH(Group.LEARNED, 18), HOLY(Group.LEARNED, 20), ARROW(Group.LEARNED, 8), GUARD(Group.LEARNED, 16),
    /** 불꽃 새싹만 쓰는 것 */
    EMBER(Group.FIRE, 24),
    // 히든 기술
    GHOST(Group.HIDDEN, 300), GODDESS(Group.HIDDEN, 300), TIME(Group.HIDDEN, 300), PETAL(Group.HIDDEN, 300), MOON(Group.HIDDEN, 300), TOGETHER(Group.HIDDEN, 300),
    // 싸움이 아닌 것
    EAT(Group.MOOD, 0), CHEER(Group.MOOD, 0), READ(Group.MOOD, 0), SULK(Group.MOOD, 0);

    public enum Group { MOOD, YOUNG, OWN, LEARNED, FIRE, HIDDEN }

    public static final List<Act> LEARNED = of(Group.LEARNED);
    public static final List<Act> HIDDEN = of(Group.HIDDEN);
    /** 싸울 때 쓰는 칸에 넣을 수 있는 것 */
    public static final List<Act> SLOTTED = Arrays.stream(values()).filter(act -> act.group == Group.OWN || act.group == Group.LEARNED).toList();

    public final Group group;
    /** 다시 쓸 때까지의 초 */
    final double rest;

    Act(Group group, double rest) {
        this.group = group;
        this.rest = rest;
    }

    private static List<Act> of(Group group) {
        return Arrays.stream(values()).filter(act -> act.group == group).toList();
    }

    public static Act of(int index) {
        return index >= 0 && index < values().length ? values()[index] : NONE;
    }

    /** 그 보스의 주문서로 배우는 기술 */
    static Act taughtBy(Engraving kind) {
        return switch (kind) {
            case BLOOM, BLOOD -> BLOOM;
            case STONE -> STONE;
            case JEST -> JEST;
            case WRAITH -> WRAITH;
            case HOLY, FALLEN -> HOLY;
        };
    }

    /** 잘 맞는 모습이 쓰면 30% 더 세다. */
    boolean suits(Form form) {
        return switch (this) {
            case BLOOM -> form == Form.RED || form == Form.RAGE;
            case STONE -> form == Form.TREE;
            case JEST, WRAITH -> form == Form.WITHER;
            case HOLY -> form == Form.YELLOW;
            default -> false;
        };
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** 모습마다 이름과 그림이 다른 것은 뒤에 모습이 붙는다. */
    public String id(Form form) {
        return group == Group.OWN || group == Group.FIRE || this == THROW || this == TRICK ? id() + "_" + form.id() : id();
    }

    public MutableComponent title(Form form) {
        return Component.translatable("levelzombies.child.act." + id(form));
    }

    public MutableComponent about(Form form) {
        return Component.translatable("levelzombies.child.act." + id(form) + ".about");
    }

    /** 이 동작을 그리는 클립의 이름 */
    public String clip(Form form) {
        return switch (this) {
            case HOP, THROW, TRICK, EAT, CHEER, READ, SULK -> id();
            case EXPERT -> form == Form.RED ? "dual" : form == Form.YELLOW ? "ray" : form == Form.RAINBOW ? "bridge" : "atk";
            case MASTER -> form == Form.RED ? "bloom" : form == Form.YELLOW ? "sunrise" : form == Form.RAINBOW ? "rain" : "atk";
            case ARROW -> "bow";
            case STONE, JEST, WRAITH, GUARD -> "cast";
            case EMBER -> form == Form.RED || form == Form.RAGE ? "atk" : form == Form.TREE ? "cast" : "call";
            case BLOOM, HOLY, GHOST, GODDESS, TIME, PETAL, MOON -> "call";
            case TOGETHER -> "fly";
            case NONE -> "idle";
            default -> "atk";
        };
    }

    /** 클립의 길이(초) */
    public double length(Form form) {
        return switch (clip(form)) {
            case "hop" -> 1.6;
            case "throw" -> 1.3;
            case "trick" -> 1.8;
            case "atk" -> switch (form) {
                case RED -> 2.8;
                case YELLOW, TREE -> 3;
                case WITHER, RAINBOW -> 3.2;
                case RAGE -> 3.4;
            };
            case "dual", "bloom" -> 3.4;
            case "ray", "bridge" -> 3.2;
            case "sunrise" -> 3.8;
            case "rain" -> 3.6;
            case "cast", "bow", "cheer" -> 2.4;
            case "call", "eat" -> 2.8;
            case "read", "sulk" -> 3;
            case "fly" -> 4.2;
            default -> 0;
        };
    }
}
