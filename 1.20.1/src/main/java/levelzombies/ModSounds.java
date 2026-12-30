package levelzombies;

import net.minecraftforge.registries.RegisterEvent;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** 모드가 직접 만든 소리. 경고음의 길이는 그 스킬의 준비 시간과 같다. */
public final class ModSounds {
    private static final List<SoundEvent> ALL = new ArrayList<>();
    /** playRarely로 낸 소리를 다시 낼 수 있는 시각. 서버에서만 쓴다. */
    private static final Map<Entity, Map<SoundEvent, Long>> NEXT = new WeakHashMap<>();

    // ---- 경고음 ----

    /** 기마병 돌진 A */
    public static final SoundEvent WARN_CHARGE_A = add("warn_charge_a");
    /** 기마병 돌진 B */
    public static final SoundEvent WARN_CHARGE_B = add("warn_charge_b");
    /** 제우스의 강한 번개 */
    public static final SoundEvent WARN_ZEUS = add("warn_zeus");
    /** 아폴론의 광선 조준 */
    public static final SoundEvent WARN_APOLLO = add("warn_apollo");
    /** 네크로맨서의 망자 소환 */
    public static final SoundEvent WARN_NECRO = add("warn_necro");
    /** 끌어당기기 */
    public static final SoundEvent WARN_PULL = add("warn_pull");
    /** 폭발 */
    public static final SoundEvent WARN_EXPLODE = add("warn_explode");
    /** 피의 축제 */
    public static final SoundEvent WARN_BLOOD = add("warn_blood");
    /** 부활의 빛 */
    public static final SoundEvent WARN_RESURRECT = add("warn_resurrect");
    /** 메두사의 시선 준비 */
    public static final SoundEvent WARN_GAZE = add("warn_gaze");
    /** 힐러의 치유 준비 */
    public static final SoundEvent WARN_HEAL = add("warn_heal");
    /** 깃발 준비 */
    public static final SoundEvent WARN_RALLY = add("warn_rally");
    /** 제물 소환 준비 */
    public static final SoundEvent WARN_OFFERING = add("warn_offering");
    /** 연사 준비 */
    public static final SoundEvent WARN_VOLLEY = add("warn_volley");
    /** 삼지창 던지기 준비 */
    public static final SoundEvent WARN_THROW = add("warn_throw");
    /** 클로리스의 하늘 꽃: 빛이 쏟아지기 직전 1.5초 */
    public static final SoundEvent SKY_FLOWER_WARN = add("sky_flower_warn");
    /** 크게 베기를 준비하는 0.8초 */
    public static final SoundEvent WARN_SLASH = add("warn_slash");
    /** 졸개를 부르기 직전 1초 */
    public static final SoundEvent WARN_SUMMON = add("warn_summon");

    // ---- 스킬 소리 ----

    /** 제우스의 강한 번개 */
    public static final SoundEvent ZEUS = add("zeus");
    /** 아폴론의 광선 */
    public static final SoundEvent APOLLO = add("apollo");
    /** 폭발 */
    public static final SoundEvent EXPLODE = add("explode");
    /** 끌어당기기 */
    public static final SoundEvent PULL = add("pull");
    /** 메두사의 석화 */
    public static final SoundEvent MEDUSA = add("medusa");
    /** 포세이돈의 파도 */
    public static final SoundEvent POSEIDON = add("poseidon");
    /** 하데스의 부활 */
    public static final SoundEvent HADES = add("hades");
    /** 티탄의 힘 */
    public static final SoundEvent TITAN = add("titan");
    /** 크로노스의 힘 */
    public static final SoundEvent CHRONOS = add("chronos");
    /** 아이온의 힘 */
    public static final SoundEvent AION = add("aion");
    /** 매혹 */
    public static final SoundEvent CHARM = add("charm");
    /** 범위 매혹 */
    public static final SoundEvent CHARM_WIDE = add("charm_wide");
    /** 힐러의 치유 */
    public static final SoundEvent HEAL = add("heal");
    /** 부활의 빛 */
    public static final SoundEvent RESURRECT = add("resurrect");
    /** 총공격 명령 */
    public static final SoundEvent COMMAND = add("command");
    /** 망자의 군주 */
    public static final SoundEvent NECRO_LORD = add("necro_lord");
    /** 피의 축제 시작 */
    public static final SoundEvent BLOOD_START = add("blood_start");
    /** 피의 축제 처치 */
    public static final SoundEvent BLOOD_KILL = add("blood_kill");
    /** 유령 기마대 */
    public static final SoundEvent GHOST_RIDERS = add("ghost_riders");
    /** 폭풍의 눈 */
    public static final SoundEvent STORM_EYE = add("storm_eye");

    // ---- 성장 소리 ----

    /** 레벨업 A */
    public static final SoundEvent LEVELUP_A = add("levelup_a");
    /** 레벨업 B */
    public static final SoundEvent LEVELUP_B = add("levelup_b");
    /** 승급 */
    public static final SoundEvent PROMOTE = add("promote");
    /** 진화 */
    public static final SoundEvent EVOLVE = add("evolve");
    /** 신화 획득 */
    public static final SoundEvent MYTHIC = add("mythic");

    // ---- 메두사와 뱀 ----

    /** 메두사 등장 */
    public static final SoundEvent MEDUSA_ARRIVE = add("medusa_arrive");
    /** 메두사가 가만히 있을 때 */
    public static final SoundEvent MEDUSA_IDLE = add("medusa_idle");
    /** 메두사가 다침 */
    public static final SoundEvent MEDUSA_HURT = add("medusa_hurt");
    /** 메두사가 죽음 */
    public static final SoundEvent MEDUSA_DEATH = add("medusa_death");
    /** 석화의 시선 */
    public static final SoundEvent GAZE = add("gaze");
    /** 방패에 반사된 시선 */
    public static final SoundEvent GAZE_REFLECT = add("gaze_reflect");
    /** 방패가 굳음 */
    public static final SoundEvent SHIELD_STONE = add("shield_stone");
    /** 뱀이 묾 */
    public static final SoundEvent SNAKE_BITE = add("snake_bite");
    /** 뱀 풀기 */
    public static final SoundEvent MEDUSA_RELEASE = add("medusa_release");
    /** 허물벗기. 0.7초에 허물이 떨어진다. */
    public static final SoundEvent MEDUSA_MOLT = add("medusa_molt");
    /** 몸이 조금씩 굳음 */
    public static final SoundEvent PETRIFY_CRACK = add("petrify_crack");
    /** 석화가 풀림 */
    public static final SoundEvent PETRIFY_FREE = add("petrify_free");
    /** 석상이 깨짐 */
    public static final SoundEvent PETRIFY_SHATTER = add("petrify_shatter");
    /** 작은 뱀이 가만히 있을 때 */
    public static final SoundEvent SNAKE_IDLE = add("snake_idle");
    /** 작은 뱀이 다침 */
    public static final SoundEvent SNAKE_HURT = add("snake_hurt");
    /** 작은 뱀이 죽음 */
    public static final SoundEvent SNAKE_DEATH = add("snake_death");

    // ---- 능력 소리 ----

    /** 서리 */
    public static final SoundEvent FROST = add("frost");
    /** 저주받은 */
    public static final SoundEvent CURSE = add("curse");
    /** 최후의 발악 */
    public static final SoundEvent LAST_STAND = add("last_stand");
    /** 도약 */
    public static final SoundEvent LEAP = add("leap");
    /** 공포 */
    public static final SoundEvent TERROR = add("terror");
    /** 방어막이 생김 */
    public static final SoundEvent BARRIER = add("barrier");
    /** 방어막이 깨짐 */
    public static final SoundEvent BARRIER_BREAK = add("barrier_break");
    /** 탐식과 영혼 흡수 */
    public static final SoundEvent ABSORB = add("absorb");
    /** 분열 */
    public static final SoundEvent SPLIT = add("split");
    /** 쌍둥이의 분노 */
    public static final SoundEvent TWIN_RAGE = add("twin_rage");
    /** 소환사 */
    public static final SoundEvent SUMMON = add("summon");
    /** 망자 소환 */
    public static final SoundEvent RAISE_DEAD = add("raise_dead");
    /** 소환수와 분신이 사라짐 */
    public static final SoundEvent VANISH = add("vanish");
    /** 희생 */
    public static final SoundEvent SACRIFICE = add("sacrifice");
    /** 영혼 수확 */
    public static final SoundEvent SOUL_HARVEST = add("soul_harvest");
    /** 비행 */
    public static final SoundEvent FLY = add("fly");
    /** 순간이동 */
    public static final SoundEvent BLINK = add("blink");
    /** 마지막 기도 */
    public static final SoundEvent PRAYER = add("prayer");
    /** 복수 명령 */
    public static final SoundEvent AVENGE = add("avenge");
    /** 전투 함성 */
    public static final SoundEvent BATTLE_CRY = add("battle_cry");
    /** 깃발 */
    public static final SoundEvent RALLY = add("rally");
    /** 제물 소환 */
    public static final SoundEvent OFFERING = add("offering");
    /** 피의 축제의 종 */
    public static final SoundEvent FEAST_BELL = add("feast_bell");
    /** 주문이 끊김 */
    public static final SoundEvent CAST_FAIL = add("cast_fail");
    /** 살인자의 베기 */
    public static final SoundEvent SLASH = add("slash");
    /** 기마병의 광포화 */
    public static final SoundEvent BERSERK = add("berserk");
    /** 삼지창 던지기 */
    public static final SoundEvent TRIDENT_THROW = add("trident_throw");
    /** 번개 화살과 삼지창 */
    public static final SoundEvent BOLT = add("bolt");
    /** 벌 풀기 */
    public static final SoundEvent BEES = add("bees");
    /** 치유 토템 설치 */
    public static final SoundEvent TOTEM = add("totem");
    /** 치유 토템이 부서짐 */
    public static final SoundEvent TOTEM_BREAK = add("totem_break");
    /** 분신과 쌍둥이 */
    public static final SoundEvent DECOY = add("decoy");
    /** 마법구 발사 */
    public static final SoundEvent ORB = add("orb");
    /** 마법구 폭발 */
    public static final SoundEvent ORB_BURST = add("orb_burst");
    /** 닉스의 힘 */
    public static final SoundEvent NYX = add("nyx");
    /** 미다스의 힘 */
    public static final SoundEvent MIDAS = add("midas");
    /** 매혹이 풀림 */
    public static final SoundEvent CHARM_BREAK = add("charm_break");

    // ---- 신화 무기와 도구 ----

    /** 제우스의 검: 번개가 옮겨 감 */
    public static final SoundEvent ZEUS_SWORD_CHAIN = add("zeus_sword_chain");
    /** 제우스의 검: 번개 걸음 */
    public static final SoundEvent ZEUS_SWORD_DASH = add("zeus_sword_dash");
    /** 제우스의 검: 신의 심판 */
    public static final SoundEvent ZEUS_SWORD_JUDGE = add("zeus_sword_judge");
    /** 하데스의 낫: 영혼 발사 */
    public static final SoundEvent HADES_SCYTHE_SHOT = add("hades_scythe_shot");
    /** 하데스의 낫: 영혼 폭발 */
    public static final SoundEvent HADES_SCYTHE_BURST = add("hades_scythe_burst");
    /** 하데스의 낫: 저승문. 2.75초에 문이 열린다. */
    public static final SoundEvent HADES_SCYTHE_GATE = add("hades_scythe_gate");
    /** 하데스의 낫: 죽음 버티기 */
    public static final SoundEvent HADES_SCYTHE_ENDURE = add("hades_scythe_endure");
    /** 메두사의 방패: 막음 */
    public static final SoundEvent MEDUSA_SHIELD_BLOCK = add("medusa_shield_block");
    /** 메두사의 방패: 석화의 시선 */
    public static final SoundEvent MEDUSA_SHIELD_GAZE = add("medusa_shield_gaze");
    /** 메두사의 방패: 뱀의 정원 */
    public static final SoundEvent MEDUSA_SHIELD_GARDEN = add("medusa_shield_garden");
    /** 데메테르의 지팡이. 1.05초에 작물이 자란다. */
    public static final SoundEvent DEMETER_STAFF_RAISE = add("demeter_staff_raise");
    /** 페르세포네의 지팡이. 1.05초에 꽃이 핀다. */
    public static final SoundEvent PERSEPHONE_STAFF_RAISE = add("persephone_staff_raise");
    /** 판의 피리 */
    public static final SoundEvent PAN_PIPES = add("pan_pipes");
    /** 디오니소스의 잔: 춤 */
    public static final SoundEvent DIONYSUS_CUP_DANCE = add("dionysus_cup_dance");
    /** 신들의 모루: 별 강화 성공 */
    public static final SoundEvent ANVIL_STAR_SUCCESS = add("anvil_star_success");
    /** 신들의 모루: 별 강화 실패 */
    public static final SoundEvent ANVIL_STAR_FAIL = add("anvil_star_fail");
    /** 신들의 모루: 장비가 부서짐 */
    public static final SoundEvent ANVIL_STAR_BREAK = add("anvil_star_break");
    /** 신들의 모루: 큐브 */
    public static final SoundEvent ANVIL_CUBE = add("anvil_cube");

    // ---- 메두사 하드모드 ----

    /** 늪에서 솟아오름 */
    public static final SoundEvent MEDUSA_RISE = add("medusa_rise");
    /** 눈을 감음. 방패가 통하지 않는다는 신호 */
    public static final SoundEvent MEDUSA_SHUT = add("medusa_shut");
    /** 머리의 뱀을 뜯음. 0.74초에 뜯긴다. */
    public static final SoundEvent MEDUSA_SHED = add("medusa_shed");
    /** 뱀을 모두 잃음 */
    public static final SoundEvent MEDUSA_BALD = add("medusa_bald");
    /** 머리 뱀이 가만히 있을 때 */
    public static final SoundEvent HEAD_SNAKE_IDLE = add("head_snake_idle");
    /** 머리 뱀이 다침 */
    public static final SoundEvent HEAD_SNAKE_HURT = add("head_snake_hurt");
    /** 머리 뱀이 죽음 */
    public static final SoundEvent HEAD_SNAKE_DEATH = add("head_snake_death");
    /** 머리 뱀이 묾 */
    public static final SoundEvent HEAD_SNAKE_BITE = add("head_snake_bite");
    /** 석상이 깨어남. 0.6초에 눈이 빛난다. */
    public static final SoundEvent STONE_WAKE = add("stone_wake");
    /** 돌 무기를 휘두름 */
    public static final SoundEvent STONE_SWING = add("stone_swing");
    /** 돌 병사가 부서짐 */
    public static final SoundEvent STONE_BREAK = add("stone_break");
    /** 석상을 조심스럽게 쪼음 */
    public static final SoundEvent STATUE_CHIP = add("statue_chip");
    /** 깨지지 않는 석상에 곡괭이가 튕김 */
    public static final SoundEvent STATUE_CLINK = add("statue_clink");
    /** 석상에서 사람이 풀려남 */
    public static final SoundEvent STATUE_FREE = add("statue_free");

    // ---- 망자의 군주 ----

    /** 가만히 있을 때 */
    public static final SoundEvent LORD_IDLE = add("lord_idle");
    /** 다침 */
    public static final SoundEvent LORD_HURT = add("lord_hurt");
    /** 죽음 */
    public static final SoundEvent LORD_DEATH = add("lord_death");
    /** 무거운 발소리 */
    public static final SoundEvent LORD_STEP = add("lord_step");
    /** 시체 거미의 발소리 */
    public static final SoundEvent LORD_SPIDER_STEP = add("lord_spider_step");
    /** 좀비가 떨어져 나옴 */
    public static final SoundEvent LORD_SHED = add("lord_shed");
    /** 한 단계 작아짐 */
    public static final SoundEvent LORD_SHRINK = add("lord_shrink");
    /** 좀비가 다시 붙음 */
    public static final SoundEvent LORD_REJOIN = add("lord_rejoin");
    /** 돌연변이로 합쳐짐 */
    public static final SoundEvent LORD_MUTANT = add("lord_mutant");
    /** 폭주가 커짐 */
    public static final SoundEvent LORD_RAGE = add("lord_rage");
    /** 폭주가 터짐 */
    public static final SoundEvent LORD_BURST = add("lord_burst");
    /** 짧은 예고, 0.9초 */
    public static final SoundEvent LORD_WARN_SHORT = add("lord_warn_short");
    /** 긴 예고, 1.6초 */
    public static final SoundEvent LORD_WARN_LONG = add("lord_warn_long");
    /** 왕의 예고, 0.8초 */
    public static final SoundEvent LORD_WARN_KING = add("lord_warn_king");
    /** 물기와 난타 */
    public static final SoundEvent LORD_BITE = add("lord_bite");
    /** 내려찍기 */
    public static final SoundEvent LORD_SLAM = add("lord_slam");
    /** 땅의 물결 */
    public static final SoundEvent LORD_SHOCKWAVE = add("lord_shockwave");
    /** 제 팔을 뜯음 */
    public static final SoundEvent LORD_TEAR_ARM = add("lord_tear_arm");
    /** 팔이나 창을 던짐 */
    public static final SoundEvent LORD_THROW = add("lord_throw");
    /** 삼지창을 뱉음 */
    public static final SoundEvent LORD_SPIT = add("lord_spit");
    /** 번개 숨 */
    public static final SoundEvent LORD_BREATH = add("lord_breath");
    /** 치유 */
    public static final SoundEvent LORD_MEND = add("lord_mend");
    /** 포효 */
    public static final SoundEvent LORD_ROAR = add("lord_roar");
    /** 달려듦 */
    public static final SoundEvent LORD_RUN = add("lord_run");
    /** 번개 거미줄 */
    public static final SoundEvent LORD_WEB = add("lord_web");
    /** 고치. 2.7초에 터진다. */
    public static final SoundEvent LORD_COCOON = add("lord_cocoon");
    /** 땅에서 손이 솟음 */
    public static final SoundEvent LORD_HAND = add("lord_hand");
    /** 뼈 기둥 */
    public static final SoundEvent LORD_ROD = add("lord_rod");
    /** 회전 베기 */
    public static final SoundEvent LORD_WHIRL = add("lord_whirl");
    /** 생명을 빨아들임 */
    public static final SoundEvent LORD_DRAIN = add("lord_drain");
    /** 먹구름 */
    public static final SoundEvent LORD_TEMPEST = add("lord_tempest");
    /** 시체 파도 */
    public static final SoundEvent LORD_WAVE = add("lord_wave");
    /** 해골이 불을 쏨 */
    public static final SoundEvent LORD_SKULL_SHOT = add("lord_skull_shot");
    /** 영혼의 종 */
    public static final SoundEvent LORD_BELL = add("lord_bell");
    /** 마지막 종 */
    public static final SoundEvent LORD_BELL_LAST = add("lord_bell_last");

    // ---- 클로리스 ----

    /** 깨어 있을 때 */
    public static final SoundEvent CHLORIS_IDLE = add("chloris_idle");
    /** 다침 */
    public static final SoundEvent CHLORIS_HURT = add("chloris_hurt");
    /** 죽음 */
    public static final SoundEvent CHLORIS_DEATH = add("chloris_death");
    /** 피어남. 1.1초에 활짝 핀다. */
    public static final SoundEvent CHLORIS_BLOOM = add("chloris_bloom");
    /** 다시 꽃이 됨 */
    public static final SoundEvent CHLORIS_HIDE = add("chloris_hide");
    /** 꽃봉오리가 닫힘 */
    public static final SoundEvent CHLORIS_GUARD = add("chloris_guard");
    /** 꽃잎이 뜯김 */
    public static final SoundEvent CHLORIS_PETAL_TEAR = add("chloris_petal_tear");
    /** 꽃봉오리가 터짐 */
    public static final SoundEvent CHLORIS_BURST = add("chloris_burst");
    /** 비틀거림 */
    public static final SoundEvent CHLORIS_STAGGER = add("chloris_stagger");
    /** 만개 준비, 1초 */
    public static final SoundEvent CHLORIS_RAISE = add("chloris_raise");
    /** 던지기 준비, 0.8초 */
    public static final SoundEvent CHLORIS_THROW = add("chloris_throw");
    /** 덩굴 채찍 준비, 0.75초에 친다. */
    public static final SoundEvent CHLORIS_WHIP = add("chloris_whip");
    /** 회전 치마. 0.8초와 1.2초에 친다. */
    public static final SoundEvent CHLORIS_SPIN = add("chloris_spin");
    /** 뿌리 구르기 준비, 0.6초에 구른다. */
    public static final SoundEvent CHLORIS_STOMP = add("chloris_stomp");
    /** 씨앗이 깨어남. 2초에 터져 나온다. */
    public static final SoundEvent SEED_WAKE = add("seed_wake");
    /** 덩굴이 붙잡음 */
    public static final SoundEvent VINE_GRAB = add("vine_grab");
    /** 덫 식물이 묾 */
    public static final SoundEvent TRAP_BITE = add("trap_bite");
    /** 수박 폭탄, 3초 */
    public static final SoundEvent MELON_FUSE = add("melon_fuse");
    /** 수박이 터짐 */
    public static final SoundEvent MELON_BURST = add("melon_burst");
    /** 나무가 솟음 */
    public static final SoundEvent TREE_RISE = add("tree_rise");
    /** 해바라기의 치유 */
    public static final SoundEvent SUNFLOWER_HEAL = add("sunflower_heal");
    /** 수면가루 주머니가 터짐 */
    public static final SoundEvent POLLEN_BURST = add("pollen_burst");
    /** 잠듦 */
    public static final SoundEvent SLEEP_FALL = add("sleep_fall");
    /** 깸 */
    public static final SoundEvent SLEEP_WAKE = add("sleep_wake");

    // ---- 석상 정원 ----

    /** 아직 살아 있는 석상의 희미한 심장 소리 */
    public static final SoundEvent HEARTBEAT = add("heartbeat");

    // ---- 미친 광대 잭 ----

    /** 방울이 울리며 킥킥거림 */
    public static final SoundEvent JACK_IDLE = add("jack_idle");
    /** 다침 */
    public static final SoundEvent JACK_HURT = add("jack_hurt");
    /** 태엽이 풀리며 쓰러짐 */
    public static final SoundEvent JACK_DEATH = add("jack_death");
    /** 큰 웃음 */
    public static final SoundEvent JACK_LAUGH = add("jack_laugh");
    /** 나타날 자리에서 나는 방울 소리, 1초 */
    public static final SoundEvent JACK_BELL = add("jack_bell");
    /** 연기와 함께 사라지거나 나타남 */
    public static final SoundEvent JACK_VANISH = add("jack_vanish");
    /** 던짐 */
    public static final SoundEvent JACK_THROW = add("jack_throw");
    /** 카드를 뿌림 */
    public static final SoundEvent JACK_CARD = add("jack_card");
    /** 깜짝 상자가 들썩임 */
    public static final SoundEvent JACK_RATTLE = add("jack_rattle");
    /** 깜짝 상자가 튀어나옴 */
    public static final SoundEvent JACK_POP = add("jack_pop");
    /** 태엽 감기, 1.6초 */
    public static final SoundEvent JACK_WIND = add("jack_wind");
    /** 돌면서 물약 연사, 4.4초 */
    public static final SoundEvent JACK_SPIN = add("jack_spin");
    /** 태엽이 다 풀림 */
    public static final SoundEvent JACK_TIRED = add("jack_tired");
    /** 모자를 던짐, 0.8초에 던진다. */
    public static final SoundEvent JACK_HAT = add("jack_hat");
    /** 모자 색이 바뀜 */
    public static final SoundEvent JACK_COLOR = add("jack_color");
    /** 둘로 갈라짐 */
    public static final SoundEvent JACK_SPLIT = add("jack_split");
    /** 광폭화 */
    public static final SoundEvent JACK_MAD = add("jack_mad");
    /** 룰렛. 2.85초에 멈춘다. */
    public static final SoundEvent JACK_ROULETTE = add("jack_roulette");
    /** 공 타기 준비, 1.2초 */
    public static final SoundEvent JACK_DRUMROLL = add("jack_drumroll");
    /** 공이 구름 */
    public static final SoundEvent JACK_BALL = add("jack_ball");
    /** 울타리에 부딪침 */
    public static final SoundEvent JACK_BUMP = add("jack_bump");
    /** 불의 벽 */
    public static final SoundEvent JACK_FIRE = add("jack_fire");
    /** 거울이 솟음 */
    public static final SoundEvent JACK_MIRROR = add("jack_mirror");
    /** 진짜 거울, 고리 통과, 선물 */
    public static final SoundEvent JACK_TRUE = add("jack_true");
    /** 거울이 깨짐 */
    public static final SoundEvent JACK_GLASS = add("jack_glass");
    /** 인형 줄을 내림 */
    public static final SoundEvent JACK_STRING = add("jack_string");
    /** 줄이 끊어짐 */
    public static final SoundEvent JACK_SNIP = add("jack_snip");
    /** 관객의 환호 */
    public static final SoundEvent JACK_CHEER = add("jack_cheer");
    /** 관객의 야유 */
    public static final SoundEvent JACK_BOO = add("jack_boo");
    /** 거대 잭이 튀어나옴 */
    public static final SoundEvent JACK_GIANT = add("jack_giant");
    /** 내려치기 */
    public static final SoundEvent JACK_SLAM = add("jack_slam");
    /** 물어뜯기 */
    public static final SoundEvent JACK_BITE = add("jack_bite");
    /** 무대 음악, 8.4초마다 이어서 튼다. */
    public static final SoundEvent JACK_MUSIC = add("jack_music");

    // ---- 클로리스가 새로 내는 소리 ----

    /** 클로리스가 날아오름. 1.3초에 발이 뜬다. */
    public static final SoundEvent CHLORIS_TAKEOFF = add("chloris_takeoff");
    /** 클로리스의 날갯짓 */
    public static final SoundEvent CHLORIS_FLAP = add("chloris_flap");
    /** 클로리스의 꽃길 돌진. 0.8초에 달려든다. */
    public static final SoundEvent CHLORIS_DASH = add("chloris_dash");
    /** 클로리스의 하늘 꽃. 1.2초에 꽃이 핀다. */
    public static final SoundEvent CHLORIS_SKY = add("chloris_sky");
    /** 하늘 꽃이 빛을 쏟음 */
    public static final SoundEvent PETAL_RAIN = add("petal_rain");
    /** 클로리스를 도는 꽃이 다시 핌 */
    public static final SoundEvent CHLORIS_FLOWERS = add("chloris_flowers");
    /** 꽃길에 꽃이 돋음 */
    public static final SoundEvent PATH_FLOWER = add("path_flower");
    /** 꽃길의 꽃이 터짐 */
    public static final SoundEvent PATH_FLOWER_BURST = add("path_flower_burst");
    /** 클로리스가 쏜 꽃이 부딪힘 */
    public static final SoundEvent FLOWER_HIT = add("flower_hit");
    /** 화난 클로리스의 낮은 숨소리 */
    public static final SoundEvent CHLORIS_BREATH = add("chloris_breath");
    /** “살인자!!!” 비명과 뒤이은 심장 소리 */
    public static final SoundEvent CHLORIS_SCREAM = add("chloris_scream");
    /** 광폭화가 풀릴 때의 오르골 */
    public static final SoundEvent CHLORIS_MUSIC_BOX = add("chloris_music_box");
    /** 하드 클로리스가 처음 쓰러져 꽃으로 오그라듦. 3초 */
    public static final SoundEvent CHLORIS_RISE = add("chloris_rise");
    /** 클로리스가 검게 시든 채 다시 피어남 */
    public static final SoundEvent CHLORIS_WITHER = add("chloris_wither");
    /** 시든 클로리스가 식물의 생명력을 빨아들임. 3초 */
    public static final SoundEvent CHLORIS_DRAIN = add("chloris_drain");
    /** 클로리스의 씨앗이 땅에 떨어짐 */
    public static final SoundEvent SEED_DROP = add("seed_drop");
    /** 꽃봉오리를 때림 */
    public static final SoundEvent PETAL_HIT = add("petal_hit");
    /** 꽃봉오리가 화살을 튕김 */
    public static final SoundEvent BUD_DEFLECT = add("bud_deflect");
    /** 불씨가루가 터짐 */
    public static final SoundEvent POLLEN_BLAST = add("pollen_blast");
    /** 환각가루로 클로리스가 셋으로 갈라짐 */
    public static final SoundEvent MIRAGE_SPLIT = add("mirage_split");
    /** 가짜 클로리스가 사라짐 */
    public static final SoundEvent MIRAGE_VANISH = add("mirage_vanish");
    /** 검은 꽃씨를 심음 */
    public static final SoundEvent BLACK_SEED_PLANT = add("black_seed_plant");

    // ---- 망자의 군주와 잭이 새로 내는 소리 ----

    /** 망자의 군주가 떨어뜨리는 영혼 벼락 */
    public static final SoundEvent LORD_BOLT = add("lord_bolt");
    /** 망자의 군주가 쏜 해골이 터짐 */
    public static final SoundEvent LORD_SKULL_BURST = add("lord_skull_burst");
    /** 망자의 군주가 세운 뼈에 금이 감 */
    public static final SoundEvent LORD_PROP_CRACK = add("lord_prop_crack");
    /** 망자의 군주가 세운 뼈가 부서짐 */
    public static final SoundEvent LORD_PROP_BREAK = add("lord_prop_break");
    /** 졸개가 모자라 망자의 군주를 부르지 못함 */
    public static final SoundEvent MERGE_FAIL = add("merge_fail");
    /** 잭의 폭탄과 공이 터짐 */
    public static final SoundEvent JACK_BOOM = add("jack_boom");
    /** 서커스 천막의 문이 여닫힘 */
    public static final SoundEvent JACK_TENT_DOOR = add("jack_tent_door");
    /** 깜짝 상자가 망가짐 */
    public static final SoundEvent TRICK_BOX_BREAK = add("trick_box_break");
    /** 깜짝 상자가 보물 상자로 열림 */
    public static final SoundEvent TRICK_BOX_OPEN = add("trick_box_open");
    /** 잭이 사람을 닭으로 바꿈 */
    public static final SoundEvent JACK_CHICKEN = add("jack_chicken");

    // ---- 신화 무기가 새로 내는 소리 ----

    /** 데메테르의 지팡이: 한꺼번에 거두기 */
    public static final SoundEvent REAP = add("reap");
    /** 신화 무기의 레벨이 오름 */
    public static final SoundEvent MYTH_LEVEL_UP = add("myth_level_up");
    /** 판의 낫: 동물이 튀어나옴 */
    public static final SoundEvent PAN_CALL = add("pan_call");
    /** 메두사의 방패가 독과 석화를 막음 */
    public static final SoundEvent SHIELD_IMMUNE = add("shield_immune");
    /** 하데스의 낫: 망령이 일어남 */
    public static final SoundEvent REVENANT = add("revenant");
    /** 하데스의 낫: 망령이 떠남 */
    public static final SoundEvent REVENANT_LEAVE = add("revenant_leave");
    /** 신들의 모루를 내리침 */
    public static final SoundEvent GOD_HAMMER = add("god_hammer");

    // ---- 비어 있던 능력 소리 ----

    /** 때린 만큼 회복함 */
    public static final SoundEvent DRAIN = add("drain");
    /** 공포에 질려 약해짐 */
    public static final SoundEvent COWER = add("cower");
    /** 철골렘과 주민을 더 아프게 때림 */
    public static final SoundEvent WRECK = add("wreck");
    /** 가시가 때린 이를 찌름 */
    public static final SoundEvent THORNS = add("thorns");
    /** 둘레의 좀비를 천천히 치유함 */
    public static final SoundEvent MEND = add("mend");
    /** 수호자가 대신 막아 줌 */
    public static final SoundEvent GUARD = add("guard");
    /** 높은 데서 사뿐히 내려섬 */
    public static final SoundEvent SOFT_LAND = add("soft_land");
    /** 철골렘을 도발함 */
    public static final SoundEvent TAUNT = add("taunt");
    /** 화살이나 마법을 버텨 냄 */
    public static final SoundEvent RESIST = add("resist");
    /** 투명한 좀비가 다시 사라짐 */
    public static final SoundEvent SHIMMER_HIDE = add("shimmer_hide");
    /** 기절함 */
    public static final SoundEvent STUN = add("stun");
    /** 좀비가 나쁜 효과를 씻어 냄 */
    public static final SoundEvent PURIFY = add("purify");
    /** 피 냄새를 맡음 */
    public static final SoundEvent SCENT = add("scent");
    /** 독이 퍼짐 */
    public static final SoundEvent VENOM = add("venom");
    /** 뱀이 발을 휘감음 */
    public static final SoundEvent COIL = add("coil");
    /** 기마병의 말이 짓밟음 */
    public static final SoundEvent TRAMPLE = add("trample");
    /** 사람이 매혹되어 약해짐 */
    public static final SoundEvent ENTHRALL = add("enthrall");
    /** 좀비의 삼지창이 꽂힘 */
    public static final SoundEvent TRIDENT_LAND = add("trident_land");
    /** 제우스의 힘: 때릴 때마다 튀는 번개 */
    public static final SoundEvent STATIC_HIT = add("static_hit");
    /** 지휘를 받아 힘이 솟음 */
    public static final SoundEvent RALLIED = add("rallied");

    // ---- 여명 교단 ----

    /** 제단이 내려앉음 */
    public static final SoundEvent DAWN_ALTAR = add("dawn_altar");
    /** 신이 하늘로 올라감 */
    public static final SoundEvent DAWN_ASCEND = add("dawn_ascend");
    /** 대성당의 종이 울림 */
    public static final SoundEvent DAWN_BELL = add("dawn_bell");
    /** 눈부신 빛이 번짐 */
    public static final SoundEvent DAWN_BLIND = add("dawn_blind");
    /** 죄악의 낙인이 찍힘 */
    public static final SoundEvent DAWN_BRAND = add("dawn_brand");
    /** 촛불이 상처를 어루만짐 */
    public static final SoundEvent DAWN_CANDLE = add("dawn_candle");
    /** 성가대가 노래함 */
    public static final SoundEvent DAWN_CHOIR = add("dawn_choir");
    /** 고해가 씻겨 내려감 */
    public static final SoundEvent DAWN_CONFESS = add("dawn_confess");
    /** 교주가 하늘에서 내려옴 */
    public static final SoundEvent DAWN_DESCEND = add("dawn_descend");
    /** 심판경이 솟아남 */
    public static final SoundEvent DAWN_ECHO_MIRROR = add("dawn_echo_mirror");
    /** 죄의 메아리가 돌아옴 */
    public static final SoundEvent DAWN_ECHO_RETURN = add("dawn_echo_return");
    /** 신도의 영혼이 올라감 */
    public static final SoundEvent DAWN_FOLLOWER_ASCEND = add("dawn_follower_ascend");
    /** 신도를 밀쳐냄 */
    public static final SoundEvent DAWN_FOLLOWER_PUSH = add("dawn_follower_push");
    /** 천지개벽 */
    public static final SoundEvent DAWN_GENESIS = add("dawn_genesis");
    /** 하늘에 빛이 모임 */
    public static final SoundEvent DAWN_GENESIS_CHARGE = add("dawn_genesis_charge");
    /** 빛의 유리가 내리꽂힘 */
    public static final SoundEvent DAWN_GLASS_FALL = add("dawn_glass_fall");
    /** 바닥이 색유리로 물듦 */
    public static final SoundEvent DAWN_GLASS_FLOOR = add("dawn_glass_floor");
    /** 종지기가 종을 흔듦 */
    public static final SoundEvent DAWN_HANDBELL = add("dawn_handbell");
    /** 백자에 금이 감 */
    public static final SoundEvent DAWN_HURT = add("dawn_hurt");
    /** 신이 낮게 울림 */
    public static final SoundEvent DAWN_IDLE = add("dawn_idle");
    /** 심판의 문양이 새겨짐 */
    public static final SoundEvent DAWN_JUDGE = add("dawn_judge");
    /** 빛의 방패가 막아섬 */
    public static final SoundEvent DAWN_KNIGHT = add("dawn_knight");
    /** 빛의 길이 타오름 */
    public static final SoundEvent DAWN_LANE = add("dawn_lane");
    /** 순교자가 빛으로 흩어짐 */
    public static final SoundEvent DAWN_MARTYR = add("dawn_martyr");
    /** 가면이 갈라짐 */
    public static final SoundEvent DAWN_MASK_CRACK = add("dawn_mask_crack");
    /** 거울이 깨짐 */
    public static final SoundEvent DAWN_MIRROR_BREAK = add("dawn_mirror_break");
    /** 거울들이 떠오름 */
    public static final SoundEvent DAWN_MIRRORS = add("dawn_mirrors");
    /** 따라오는 빛이 날아옴 */
    public static final SoundEvent DAWN_ORB = add("dawn_orb");
    /** 빛이 몸에 닿음 */
    public static final SoundEvent DAWN_ORB_HIT = add("dawn_orb_hit");
    /** 광선을 되받아침 */
    public static final SoundEvent DAWN_PARRY = add("dawn_parry");
    /** 심판의 벼락이 떨어짐 */
    public static final SoundEvent DAWN_PILLAR = add("dawn_pillar");
    /** 햇빛이 내리꽂힘 */
    public static final SoundEvent DAWN_PRISM_BEAM = add("dawn_prism_beam");
    /** 프리즘 기둥이 솟음 */
    public static final SoundEvent DAWN_PRISM_RISE = add("dawn_prism_rise");
    /** 프리즘이 돌아감 */
    public static final SoundEvent DAWN_PRISM_TURN = add("dawn_prism_turn");
    /** 광선이 꺾임 */
    public static final SoundEvent DAWN_RAY = add("dawn_ray");
    /** 영혼이 안식을 찾음 */
    public static final SoundEvent DAWN_REST = add("dawn_rest");
    /** 황금 천칭이 기욺 */
    public static final SoundEvent DAWN_SCALES = add("dawn_scales");
    /** 결백의 파편이 반짝임 */
    public static final SoundEvent DAWN_SHARD = add("dawn_shard");
    /** 신의 보호막이 깨짐 */
    public static final SoundEvent DAWN_SHIELD_BREAK = add("dawn_shield_break");
    /** 짐승의 영혼들이 다가옴 */
    public static final SoundEvent DAWN_SOULS = add("dawn_souls");
    /** 영혼들이 떠나감 */
    public static final SoundEvent DAWN_SOULS_FREE = add("dawn_souls_free");
    /** 빛의 창이 꽂힘 */
    public static final SoundEvent DAWN_SPEAR_HIT = add("dawn_spear_hit");
    /** 빛의 창이 날아감 */
    public static final SoundEvent DAWN_SPEAR_THROW = add("dawn_spear_throw");
    /** 빛의 창들이 떠오름 */
    public static final SoundEvent DAWN_SPEARS = add("dawn_spears");
    /** 제단에서 검을 뽑음 */
    public static final SoundEvent DAWN_SWORD_DRAW = add("dawn_sword_draw");
    /** 제단에 검을 꽂음 */
    public static final SoundEvent DAWN_SWORD_PLANT = add("dawn_sword_plant");
    /** 빛의 거신이 일어남 */
    public static final SoundEvent DAWN_TITAN = add("dawn_titan");
    /** 토템이 하얗게 타오름 */
    public static final SoundEvent DAWN_TOTEM_BURN = add("dawn_totem_burn");
    /** 토템이 식음 */
    public static final SoundEvent DAWN_TOTEM_SAFE = add("dawn_totem_safe");
    /** 신이 가면을 벗음 */
    public static final SoundEvent DAWN_UNMASK = add("dawn_unmask");
    /** 날개가 공기를 가름 */
    public static final SoundEvent DAWN_WINGS = add("dawn_wings");
    /** 여명의 성가가 시작됨 */
    public static final SoundEvent DAWN_MUSIC_OPEN = add("dawn_music_open");
    /** 계율의 성가가 흐름 */
    public static final SoundEvent DAWN_MUSIC_LAW = add("dawn_music_law");
    /** 가면을 벗는 성가가 흐름 */
    public static final SoundEvent DAWN_MUSIC_UNMASK = add("dawn_music_unmask");
    /** 정화의 성가가 흐름 */
    public static final SoundEvent DAWN_MUSIC_PURGE = add("dawn_music_purge");
    /** 천지개벽의 성가가 흐름 */
    public static final SoundEvent DAWN_MUSIC_GENESIS = add("dawn_music_genesis");
    /** 안식의 성가가 흐름 */
    public static final SoundEvent DAWN_MUSIC_REST = add("dawn_music_rest");
    /** 마지막 성가가 흐름 */
    public static final SoundEvent DAWN_MUSIC_END = add("dawn_music_end");

    // ---- 현상수배 ----

    /** 전설의 좀비가 가까이 있을 때 도는 곡 */
    public static final SoundEvent BOUNTY_LEGEND = add("bounty_legend");

    private ModSounds() {
    }

    private static SoundEvent add(String name) {
        SoundEvent sound = SoundEvent.createVariableRangeEvent(LevelZombies.id(name));
        ALL.add(sound);
        return sound;
    }

    static void register(RegisterEvent event) {
        event.register(Registries.SOUND_EVENT, helper -> ALL.forEach(sound -> helper.register(sound.getLocation(), sound)));
    }

    /** 좀비가 아니라 땅의 한 자리에서 나는 소리 */
    public static void playAt(Level level, Vec3 place, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, place.x, place.y, place.z, sound, SoundSource.HOSTILE, volume, pitch);
    }

    /** 자주 일어나는 일에 쓴다. 같은 자리에서 같은 소리가 ticks 안에 다시 나지 않는다. */
    public static void playRarely(Entity entity, SoundEvent sound, int ticks, float volume, float pitch) {
        long now = entity.level().getGameTime();
        Map<SoundEvent, Long> next = NEXT.computeIfAbsent(entity, key -> new HashMap<>());
        if (now < next.getOrDefault(sound, 0L)) return;
        next.put(sound, now + ticks);
        playAt(entity.level(), entity.position(), sound, volume, pitch);
    }
}
