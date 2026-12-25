package levelzombies.lord;

import levelzombies.data.Kind;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static levelzombies.data.Kind.COMMANDER;
import static levelzombies.data.Kind.HEALER;
import static levelzombies.data.Kind.HORSEMAN;
import static levelzombies.data.Kind.KILLER;
import static levelzombies.data.Kind.STORM_TRIDENT;
import static levelzombies.data.Kind.TRIDENT;

/** 망자의 군주의 스킬. 모습과 섞인 좀비에 따라 쓸 수 있는 것이 달라진다. */
public enum Skill {
    // 기본 공격
    BITE(Form.THREE, "bite", 2.2, 3.2),
    SMASH(Form.THREE, "smash", 2, 3.2),
    POUNCE(Form.SPIDER, "pounce", 2.4, 11),
    SLAM(Form.GIANT, "slam", 2.6, 6.5),
    THROW(Form.GIANT, "throw", 3.6, 14),

    // 삼두 좀비
    SPIT(Form.THREE, TRIDENT, "spit", 2.4, 11),
    BREATH(Form.THREE, STORM_TRIDENT, "breath", 3.2, 7),
    MEND(Form.THREE, HEALER, "mend", 3.2, 3.2),
    FRENZY(Form.THREE, KILLER, "frenzy", 3, 4),
    GALLOP(Form.THREE, HORSEMAN, "gallop", 2.6, 11),
    ROAR(Form.THREE, COMMANDER, "roar", 2.6, 16),
    // 시체 거미
    PIN(Form.SPIDER, TRIDENT, "pin", 2.4, 3.6),
    WEB(Form.SPIDER, STORM_TRIDENT, "lay", 3.7, 4.5),
    COCOON(Form.SPIDER, HEALER, "lay", 3.4, 14),
    AMBUSH(Form.SPIDER, KILLER, "hang", 2.6, 14),
    CIRCLE(Form.SPIDER, HORSEMAN, "walk", 3.6, 9),
    HANDS(Form.SPIDER, COMMANDER, "lay", 2.8, 14),
    // 뼈 거인
    HURL(Form.GIANT, TRIDENT, "hurl", 2.6, 14),
    RODS(Form.GIANT, STORM_TRIDENT, "plant", 3.6, 14),
    GATHER(Form.GIANT, HEALER, "gather", 3.4, 14),
    WHIRL(Form.GIANT, KILLER, "whirl", 3.7, 6),
    CHARGE(Form.GIANT, HORSEMAN, "charge", 2.8, 12),
    BANNER(Form.GIANT, COMMANDER, "plant", 2.4, 14),

    // 가장 많은 두 종류가 정하는 조합 스킬
    RAIN(TRIDENT, STORM_TRIDENT, "lay", "gather", 3.6, 14),
    DRAIN(HEALER, KILLER, "pin", "whirl", 2.8, 3.6),
    LANCE(HORSEMAN, TRIDENT, "walk", "charge", 2.6, 12),
    REVIVAL(COMMANDER, HEALER, "lay", "plant", 2.6, 14),
    RETURN(KILLER, HORSEMAN, "walk", "charge", 3, 11),
    TEMPEST(STORM_TRIDENT, COMMANDER, "walk", "walk", 4.2, 14),

    // 망자의 왕
    POINT(Form.KING, "command", 3.4, 14),
    WAVE(Form.KING, "idle", 5, 9),
    CANNON(Form.KING, "cannon", 4.4, 18),
    TOLL(Form.KING, "toll", 4.2, 8);

    /** 조합 스킬은 null. 시체 거미와 뼈 거인이 함께 쓴다. */
    final Form form;
    private final Kind first;
    private final Kind second;
    private final String clip;
    private final String giantClip;
    public final double seconds;
    /** 표적이 이만큼 가까우면 쓴다. (블록) */
    final double range;

    Skill(Form form, String clip, double seconds, double range) {
        this(form, null, null, clip, clip, seconds, range);
    }

    Skill(Form form, Kind kind, String clip, double seconds, double range) {
        this(form, kind, null, clip, clip, seconds, range);
    }

    Skill(Kind first, Kind second, String clip, String giantClip, double seconds, double range) {
        this(null, first, second, clip, giantClip, seconds, range);
    }

    Skill(Form form, Kind first, Kind second, String clip, String giantClip, double seconds, double range) {
        this.form = form;
        this.first = first;
        this.second = second;
        this.clip = clip;
        this.giantClip = giantClip;
        this.seconds = seconds;
        this.range = range;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String clip(Form form) {
        return form == Form.GIANT ? giantClip : clip;
    }

    int ticks() {
        return (int) Math.round(seconds * 20);
    }

    /** 발동하는 동안에도 걸어 다니는가 */
    public boolean walks() {
        return this == TEMPEST;
    }

    boolean fits(Form shape) {
        return form == shape || form == null && (shape == Form.SPIDER || shape == Form.GIANT);
    }

    private boolean isPair() {
        return second != null;
    }

    /** 섞인 좀비가 정하는 스킬들. 가장 많은 종류의 것, 조합 스킬, 기본 공격 순서다. */
    static List<Skill> of(Form form, Mix mix) {
        List<Skill> found = new ArrayList<>();
        Kind most = mix.most().isEmpty() ? null : mix.most().get(0).kind();
        boolean paired = mix.most().size() > 1 && mix.most().get(1).count() >= 2;
        Kind next = paired ? mix.most().get(1).kind() : null;
        for (Skill skill : values()) {
            if (!skill.fits(form)) continue;
            if (skill.isPair()) {
                if (skill.first == most && skill.second == next || skill.first == next && skill.second == most) found.add(skill);
            } else if (skill.first == null || skill.first == most) {
                found.add(skill);
            }
        }
        return found;
    }

    /** [뒤섞인] 돌연변이가 쓰는 것. 섞인 종류와 상관없다. */
    static List<Skill> any(Form form) {
        List<Skill> found = new ArrayList<>();
        for (Skill skill : values()) if (skill.fits(form)) found.add(skill);
        return found;
    }

    static Skill byId(String id) {
        for (Skill skill : values()) if (skill.id().equals(id)) return skill;
        return null;
    }
}
