package levelzombies;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegistryEvent;

import java.util.ArrayList;
import java.util.List;

/** 모드가 직접 만든 소리. 경고음의 길이는 그 스킬의 준비 시간과 같다. */
public final class ModSounds {
    private static final List<SoundEvent> ALL = new ArrayList<>();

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

    // ---- 석상 정원 ----

    /** 아직 살아 있는 석상의 희미한 심장 소리 */
    public static final SoundEvent HEARTBEAT = add("heartbeat");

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
}
