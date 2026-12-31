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
    SLASH_READY, SLASH, OFFERING_READY, OFFERING,
    /** 제물에게 갈고리를 던진다. number가 1이면 맞고, places는 갈고리가 닿는 자리다. */
    HOOK_READY, HOOK,
    FEAST_READY, FEAST, FEAST_KILL,
    // 지휘관
    RALLY_READY, RALLY,
    /** 명령을 받은 좀비마다. number가 1이면 [총공격 명령]이다. */
    RALLIED, REVENGE, ASSAULT_READY, ASSAULT,
    // 삼지창
    THROW_READY, THROW, STORM_READY, STORM,
    /** [폭풍의 눈]이 나올 창을 던진다. */
    EYE_READY, EYE,
    TRIDENT_LANDED, BOLT, STORM_EYE,
    // 기마병
    VOLLEY_READY, VOLLEY, CHARGE_READY, CHARGE, TRAMPLE, BERSERK, CAVALRY_READY,
    // 도박사
    DICE_READY,
    /** number는 나온 눈, places의 X는 얻을 능력의 번호 */
    DICE,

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

    // 때렸을 때
    VENOM, BLAZE, SLAM, INFECT, DRAIN, FROST, CURSE, WRECK, ABSORB, COWER, FIREWORK,
    /** 플레이어를 삼킨다. number는 삼키기 전의 단계, seconds가 1이면 아이템과 경험치는 빼앗지 않는다. */
    SWALLOW,
    /** 삼킨 것을 쏟아 낸다. number는 아이템의 수 * 2에, 경험치가 있으면 1을 더한 것 */
    SPILL,
    // 맞았을 때
    THORNS, GUARDED, RESISTED, COUNTER, POTION, BLINK, DECOY,
    // 움직임과 둘레
    LEAP, LANDED, DIG, MEND, TERROR, COMMAND, SHIMMER, SCENT, PURIFIED, TAUNT, STUNNED, ENTHRALLED, FREED,
    // 나타나고 사라지기
    EXPLODE_READY, EXPLODE, SUMMON_READY, SUMMON, SPLIT, TWIN, TWIN_RAGE, VANISH,
    PULL_READY, PULL,
    /** 보통과 다른 화살. number는 ShotLook의 번호 */
    SHOT,
    /** 잭의 조커 카드와 클로리스의 불씨가루가 터진다. number는 반지름 */
    JOKER, PETAL_BLAST,
    // 과충전의 마법구와 응급 토템
    ORB, ORB_HIT, TOTEM, TOTEM_BREAK,

    // 메두사
    SERPENTS, VENOM_BITE, REFLECT, MOLT, COILED, PETRIFIED, SHATTER,
    /** 자라는 뱀. number가 어떤 장면인지 정한다. */
    SERPENT,

    /** 클로리스. number가 어떤 장면인지 정한다. */
    CHLORIS,
    /** 하드 메두사와 돌 병사. number는 MedusaCue의 번호 */
    MEDUSA,

    /** 낚시꾼. number는 FisherCue의 번호 */
    FISHER,
    /** 보물 좀비. number는 TreasureCue의 번호 */
    TREASURE,

    /** 유물과 좀비 영혼. number가 어떤 장면인지 정한다. */
    RELIC,

    /** 망자의 군주의 스킬과 순간들. number가 어떤 장면인지 정한다. */
    LORD,

    /** 보스 주문서와 특별한 꽃. number가 어떤 장면인지 정한다. */
    SCROLL,

    /** 숲의 신수와 클로리스 무기. number가 어떤 장면인지 정한다. */
    GROVE,

    /** 아기 클로리스. number가 어떤 장면인지 정하고, seconds에 아이의 겉모습이 담긴다. */
    CHILD,

    /** 적응, 영역 전개, 복사, 사망 선고, 봉인. number의 아래 두 자리가 GrimCue의 번호 */
    GRIM,

    /** 쓰러진 좀비의 넋이 [동료애] 좀비에게 날아간다. seconds는 날아가는 시간 */
    FELLOW,
    /** 넋을 받아 강해진다. seconds는 알아채는 거리, number는 몇 번째인지 */
    FELLOW_GAIN,

    /** 숙적. number가 어떤 장면인지 정한다. */
    NEMESIS
}
