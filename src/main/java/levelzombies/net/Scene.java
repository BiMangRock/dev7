package levelzombies.net;

/** 플레이어 화면에서 재생하는 장면. READY로 끝나는 것은 시전하는 동안의 준비 자세와 바닥 표시다. */
public enum Scene {
    /** 준비 중인 장면을 지운다. */
    STOP,

    // 네크로맨서
    RAISE_READY, RAISE, SACRIFICE, HARVEST, OVERLORD_READY, OVERLORD,
    // 힐러
    HEAL_READY, HEAL, HEALED, PRAYER, REVIVE_READY, REVIVE,
    // 살인자
    SLASH_READY, SLASH, OFFERING_READY, OFFERING, FEAST_READY, FEAST, FEAST_KILL,
    // 지휘관
    RALLY_READY, RALLY, RALLIED, REVENGE, ASSAULT_READY, ASSAULT,
    // 삼지창
    THROW_READY, THROW, STORM_READY, STORM, TRIDENT_LANDED, BOLT, STORM_EYE,
    // 기마병
    VOLLEY_READY, VOLLEY, CHARGE_READY, CHARGE, TRAMPLE, BERSERK, CAVALRY_READY,

    // 신화
    ZEUS_HIT, ZEUS_READY, ZEUS, HADES_DOWN, HADES_UP, WAVE, MIDAS, CLOCK, NYX, APOLLO_READY, APOLLO_LOCKED, APOLLO, TITAN, AION,
    CHARM_READY, CHARM,

    // 성장
    LEVEL_UP, PROMOTE, EVOLVE,

    // 신화 무기
    MYTH_LEVEL_UP, CHAIN, DASH, JUDGE, JUDGE_BOLT, SOUL_TAKEN, SOUL_SHOT, SOUL_BURST, GATE, REVENANT, REVENANT_LEAVE, ENDURE,
    BLOCKED, GAZE, GARDEN, SHIELD_IMMUNE,
    // 생활 도구
    PIPES, CALLED, BLOOM, RIPEN, WINE, WINE_FRIEND,
    // 신들의 모루
    ANVIL_CRAFT,
    /** number는 백의 자리부터 결과(별 * 4 + 결과, 단계), 아래 두 자리가 무기의 번호 * 2 + 각성 */
    ANVIL_STAR,
    ANVIL_CUBE,
    ANVIL_REPAIR,

    /** 망자의 군주의 스킬과 순간들. number가 어떤 장면인지 정한다. */
    LORD
}
