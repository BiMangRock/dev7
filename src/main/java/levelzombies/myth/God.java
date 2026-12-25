package levelzombies.myth;

import levelzombies.ability.Ability;
import levelzombies.ability.MythicAbilities;

import javax.annotation.Nullable;
import java.util.Locale;
import java.util.function.Supplier;

/** 조각을 남기는 신. 메두사의 조각은 메두사만 떨어뜨린다. */
public enum God {
    ZEUS(() -> MythicAbilities.ZEUS),
    HADES(() -> MythicAbilities.HADES),
    MEDUSA(null),
    POSEIDON(() -> MythicAbilities.POSEIDON),
    MIDAS(() -> MythicAbilities.MIDAS),
    CHRONOS(() -> MythicAbilities.CHRONOS),
    NYX(() -> MythicAbilities.NYX),
    APHRODITE(() -> MythicAbilities.APHRODITE),
    AION(() -> MythicAbilities.AION),
    APOLLO(() -> MythicAbilities.APOLLO),
    TITAN(() -> MythicAbilities.TITAN);

    @Nullable
    private final Supplier<Ability> ability;

    God(@Nullable Supplier<Ability> ability) {
        this.ability = ability;
    }

    /** 이 신의 힘을 가진 좀비의 능력. 좀비가 갖지 않는 신이면 null */
    @Nullable
    public Ability ability() {
        return ability == null ? null : ability.get();
    }

    /** 조각으로 만들 무기가 있는 신. 나머지 신의 조각은 생활 도구의 재료다. */
    public boolean hasWeapon() {
        return this == ZEUS || this == HADES || this == MEDUSA;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
