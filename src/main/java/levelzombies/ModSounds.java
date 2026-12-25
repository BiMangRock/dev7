package levelzombies;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegistryEvent;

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

    private ModSounds() {
    }

    private static SoundEvent add(String name) {
        SoundEvent sound = new SoundEvent(LevelZombies.id(name));
        sound.setRegistryName(LevelZombies.id(name));
        ALL.add(sound);
        return sound;
    }

    static void register(RegistryEvent.Register<SoundEvent> event) {
        ALL.forEach(event.getRegistry()::register);
    }

    /** 좀비가 아니라 땅의 한 자리에서 나는 소리 */
    public static void playAt(Level level, Vec3 place, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, place.x, place.y, place.z, sound, SoundSource.HOSTILE, volume, pitch);
    }

    /** 자주 일어나는 일에 쓴다. 같은 자리에서 같은 소리가 ticks 안에 다시 나지 않는다. */
    public static void playRarely(Entity entity, SoundEvent sound, int ticks, float volume, float pitch) {
        long now = entity.level.getGameTime();
        Map<SoundEvent, Long> next = NEXT.computeIfAbsent(entity, key -> new HashMap<>());
        if (now < next.getOrDefault(sound, 0L)) return;
        next.put(sound, now + ticks);
        playAt(entity.level, entity.position(), sound, volume, pitch);
    }
}
