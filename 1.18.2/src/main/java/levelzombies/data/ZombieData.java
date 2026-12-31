package levelzombies.data;

import levelzombies.LevelZombies;
import levelzombies.bounty.Bounty;
import levelzombies.ability.Abilities;
import levelzombies.ability.Ability;
import levelzombies.ability.Adapting;
import levelzombies.ability.Dice;
import levelzombies.ability.Boost;
import levelzombies.ability.Corpses;
import levelzombies.ability.Domains;
import levelzombies.ability.Dooms;
import levelzombies.ability.SpecialAbilities;
import levelzombies.lord.Gathering;
import levelzombies.nemesis.Fellows;
import levelzombies.nemesis.Grudge;
import levelzombies.net.State;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;

/** 좀비 한 마리의 등급, 레벨, 능력. 좀비와 함께 저장된다. */
public class ZombieData {
    public static final Capability<ZombieData> CAPABILITY = CapabilityManager.get(new CapabilityToken<>() {
    });
    public static final int MAX_GRADE = 5;

    /** 저지른 일과 걸린 현상금 */
    public final Bounty bounty = new Bounty();
    /** 죽인 사람의 이름을 기억하는 숙적이나 그 부하인가 */
    public final Grudge grudge = new Grudge();
    /** [동료애]로 쓰러진 동료에게서 얻은 것 */
    public final Fellows fellows = new Fellows();

    private boolean ready;
    private int grade;
    private int level = 1;
    private float experience;
    /** 승급한 횟수. 한 번마다 최대 체력이 1.5배 */
    private int promotions;
    /** 태어날 때의 최대 체력 */
    private double birthHealth = 20;
    /** 원래 되어야 할 체력 / 실제 체력. 게임 상한 1024를 넘을 때만 1보다 크다. */
    private float healthScale = 1;
    /** 첫 틱에 쓸 등급. -1이면 확률로 정한다. */
    private int forcedGrade = -1;
    /** 기마병의 말 상태 */
    public static final int HORSE_NONE = 0;
    public static final int HORSE_RIDING = 1;
    public static final int HORSE_LOST = 2;

    private Kind kind = Kind.NORMAL;
    /** 첫 틱에 쓸 종류. null이면 등급이 정해져 있지 않을 때만 확률로 정한다. */
    @Nullable
    private Kind forcedKind;
    private int horseState;
    @Nullable
    private UUID horse;
    private boolean raging;
    /** 광포화한 뒤 표적과 싸운 시간 */
    private int rageTicks;

    /** 뽑아서 얻은 능력 */
    private final Map<Ability, Integer> own = new LinkedHashMap<>();
    /** [닉스의 힘]으로 밤에만 더해지는 레벨 */
    private final Map<Ability, Integer> night = new LinkedHashMap<>();
    /** [복사]로 잠깐 얻은 레벨. 저장하지 않는다. */
    private final Map<Ability, Integer> copied = new LinkedHashMap<>();
    private long copiedUntil;
    /** 위 셋을 합친 것. 실제로 쓰는 레벨이다. */
    private final Map<Ability, Integer> abilities = new LinkedHashMap<>();
    /** 장비의 모드 마법부여. 장비가 저장되므로 따로 저장하지 않는다. */
    private Map<Ability, Integer> gear = Map.of();
    /** [굶주린 칼날]로 오른 공격력 */
    private float bladeAttack;
    /** 분신이면 [분신술]의 단계, 아니면 0. 분신은 등급과 능력이 보이기만 하고 작동하지 않는다. */
    private int decoy;
    /** [하데스의 힘]을 이미 썼는가 */
    private boolean revived;
    /** 쓰러졌다가 일어나는 시각. 0이면 쓰러져 있지 않다. */
    private long fallenUntil;

    /** 포식과 영혼 흡수로 얻은 최대 체력 */
    private double absorbedHealth;
    /** [주사위]를 굴린 횟수와 등에 꽂힌 칩 */
    public static final int CHIPS = 30;
    private int diceRolls;
    private final List<Integer> dice = new ArrayList<>();
    /** 지금 굴러가고 있는 주사위. 굴리지 않으면 null */
    @Nullable
    public Dice.Throw thrown;
    /** [흡수]로 삼킨 것 */
    private final Stomach stomach = new Stomach();
    private float bodyScale = 1;
    /** 방어막. 체력 위에 덧씌워져 먼저 깎인다. */
    private float barrier;
    private long barrierUntil;

    /** 소환수나 분열로 나온 아기. 레벨업하지 않는다. */
    private boolean minion;
    /** 잡아도 아무것도 주지 않는다. */
    private boolean rewardless;
    /** 소환수가 사라지는 시각. 0이면 사라지지 않는다. */
    private long expiresAt;
    /** [망자 소환]으로 나왔는가 */
    private boolean raised;
    /** 부른 좀비의 [단단한 뼈]와 [날카로운 손톱] */
    private int masterBone;
    private int masterClaw;
    /** [부활의 빛]으로 한 번 되살아났는가 */
    private boolean resurrected;
    /** [아이온의 힘]으로 다음 레벨까지 쌓인 시간(초) */
    private int aionSeconds;
    /** 소환한 좀비 */
    @Nullable
    private UUID owner;
    /** [쌍둥이]의 짝 */
    @Nullable
    private UUID twin;
    private boolean twinRage;
    /** 붉은 달의 핏빛 대장이면 함께 버티는 사람의 수, 아니면 0 */
    private int captain;

    /** 보물 좀비가 달아나기까지 남은 시간(틱). 아직 들키지 않았으면 -1 */
    public int clock = -1;
    /** 보물 좀비가 맞아서 정수를 흘린 횟수 */
    public int spilled;

    // ---- 아래는 저장하지 않는다 ----

    /** [적응]으로 기억하는 무기 */
    public final Adapting adapting = new Adapting();
    /** [영역 전개]로 세운 돔 */
    @Nullable
    public Domains.Domain domain;
    /** [사망 선고]를 내린 상대 */
    @Nullable
    public Dooms.Doom doom;

    /** 다른 좀비에게서 받고 있는 강화 */
    private final Map<Boost, Boosted> boosts = new EnumMap<>(Boost.class);
    /** 시전 중인 액티브 */
    @Nullable
    public Ability casting;
    public long castUntil;
    @Nullable
    public LivingEntity castTarget;
    /** [치유]하러 다가가고 있는 좀비 */
    @Nullable
    public Zombie patient;
    /** 힐러가 맞고 도망가는 시각까지와 피하는 자리 */
    public long fleeUntil;
    public Vec3 fleeFrom = Vec3.ZERO;
    /** [정화]로 나쁜 효과에 걸리지 않는 시각까지 */
    public long purifiedUntil;
    /** 지난 1초 동안 다른 좀비를 가장 많이 회복시킨 양 */
    public float shareHeal;
    /** [피 냄새]를 맡고 있는가 */
    public boolean smellsBlood;
    /** 달아나는 자기 제물에게 뛰어가고 있는가 */
    public boolean huntsOffering;
    /** 끌어온 제물을 바로 베어야 하는가 */
    public boolean slashNow;
    /** 받고 있는 [철벽 대형]의 레벨과, 이번 1초 동안 새로 받은 레벨 */
    public int formation;
    public int nextFormation;
    /** [피의 축제]가 끝나는 시각과, 제물을 잡아 쌓인 강화 */
    public long feastUntil;
    public int feastStacks;
    public long feastStackUntil;
    /** [부활의 빛]으로 되살리고 있는 시체 */
    @Nullable
    public Corpses.Corpse corpse;
    /** [유령 기마대]가 달리는 시각과 방향 */
    public long chargeFrom;
    public long chargeUntil;
    public Vec3 chargeDirection = Vec3.ZERO;
    /** [사랑의 방패]로 앞을 막고 있는 동물 */
    @Nullable
    public Mob guard;
    /** [망자의 군주]가 소환수를 기다린 시간과 지금 모으고 있는 소환수들 */
    public int lordWait;
    @Nullable
    public Gathering lordGathering;
    /** 이 시각까지는 [망자의 군주]로 모이는 중이라 스킬을 쓰지 않는다. */
    public long gatheredUntil;
    /** 부른 좀비를 따라 쓰러지는 중인가 */
    public boolean collapsed;

    /** 공격력 능력이 더한 값과 비율. 화살과 삼지창에 쓴다. */
    public double attackBonus;
    public double attackPercent;
    /** [연속 사격] 연달아 맞힌 횟수 */
    public int streak;
    /** [과충전] 지금까지 맞힌 횟수 */
    public int chargeHits;
    /** 받고 있는 [지휘관의 투구]의 공격 속도와, 이번 1초 동안 새로 받은 값 */
    public float haste;
    public float nextHaste;
    /** [지휘관의 투구] 5단계의 2배 효과 */
    public boolean wasFighting;
    public long rallyUntil;
    /** [닉스의 힘]으로 어두운 곳에서 강해져 있는가 */
    public boolean dark;
    /** 이번 틱이 끝나면 낼 성장 소리 */
    @Nullable
    public SoundEvent growthSound;
    /** [포세이돈의 힘] 지금까지 맞힌 횟수 */
    public int waveHits;
    /** [크로노스의 힘]이 끝나는 시각 */
    public long slowTimeUntil;
    /** [아폴론의 힘] 조준한 시간과 방향 */
    public int aimTicks;
    public Vec3 aim = Vec3.ZERO;
    /** [제우스의 힘] 적마다 맞힌 횟수 */
    private final Map<UUID, Hits> hits = new HashMap<>();

    /** 불러온 뒤 수치를 다시 계산했는가 */
    public boolean refreshed;
    /** 받고 있는 [지휘관]의 레벨과, 이번 1초 동안 새로 받은 레벨 */
    public int command;
    public int nextCommand;
    /** [비행] 중인가 */
    public boolean flying;
    /** [투명한]이 풀려 보이는 시각까지 */
    public long revealedUntil;
    public boolean revealed;
    /** [땅꾼]이 부수고 있는 블록 */
    @Nullable
    public BlockPos digging;
    public int digTicks;
    /** [끌어당기기]의 시작 시각과 끝나는 시각 */
    public long pullFrom;
    public long pullUntil;

    /** 능력별로 다시 쓸 수 있는 시각 */
    private final Map<Ability, Long> cooldowns = new HashMap<>();
    /** [최후의 발악]이 켜져 있는가 */
    public boolean lastStand;
    /** [도약]으로 떨어질 때 다치지 않는 시각까지 */
    public long safeFallUntil;
    /** 이번에 받을 [치유 오라]. 여럿이어도 가장 높은 하나만 받는다. */
    public float auraHeal;
    @Nullable
    public Zombie auraHealer;

    /** 화면에 보이는 상태와 소환수의 수 */
    public Set<State> states = Set.of();
    public int minionCount;
    /** 지금 방어막이 [과치유]로 쌓인 것인가 */
    public boolean overhealed;
    /** 시전이 끝나면 소환할 자리 */
    public List<Vec3> castPlaces = List.of();

    /** 플레이어 화면에 다시 보내야 하는가 */
    public boolean dirty;

    private record Boosted(int lv, long until, UUID giver) {
    }

    private record Hits(int count, long time) {
    }

    @Nullable
    public static ZombieData get(@Nullable Entity entity) {
        return entity instanceof Zombie ? entity.getCapability(CAPABILITY).orElse(null) : null;
    }

    /** 등급과 레벨이 정해진 좀비면 그 정보, 아니면 null */
    @Nullable
    public static ZombieData ready(@Nullable Entity entity) {
        ZombieData data = get(entity);
        return data != null && data.ready ? data : null;
    }

    public static boolean isTarget(Entity entity) {
        return entity instanceof Zombie && entity.getType().is(LevelZombies.LEVELED);
    }

    public boolean isReady() {
        return ready;
    }

    public void start(int grade, double birthHealth) {
        this.ready = true;
        this.grade = grade;
        this.birthHealth = birthHealth;
        this.dirty = true;
    }

    public int grade() {
        return grade;
    }

    public void promote(int newGrade) {
        grade = newGrade;
        promotions++;
        dirty = true;
    }

    public int promotions() {
        return promotions;
    }

    public int level() {
        return level;
    }

    public void addLevel() {
        level++;
        dirty = true;
    }

    public float experience() {
        return experience;
    }

    public void setExperience(float experience) {
        this.experience = experience;
    }

    /** 다음 레벨까지 필요한 경험치 */
    public int experienceToNext() {
        // [살육 본능]
        return Math.round((10 + 5 * (level - 1)) * (1 - 0.1F * level(SpecialAbilities.KILLING_INSTINCT)));
    }

    public double birthHealth() {
        return birthHealth;
    }

    public float healthScale() {
        return healthScale;
    }

    public void setHealthScale(float healthScale) {
        this.healthScale = healthScale;
        dirty = true;
    }

    public boolean isMinion() {
        return minion;
    }

    public void makeMinion(@Nullable UUID owner, long expiresAt) {
        this.minion = true;
        this.rewardless = true;
        this.owner = owner;
        this.expiresAt = expiresAt;
    }

    public boolean isRewardless() {
        return rewardless;
    }

    public void makeRewardless() {
        rewardless = true;
    }

    public boolean isRaised() {
        return raised;
    }

    public void setRaised() {
        raised = true;
    }

    public void setMaster(int bone, int claw) {
        masterBone = bone;
        masterClaw = claw;
    }

    public boolean isResurrected() {
        return resurrected;
    }

    public void setResurrected() {
        resurrected = true;
        rewardless = true;
    }

    public int addAionSecond() {
        return ++aionSeconds;
    }

    public void resetAion() {
        aionSeconds = 0;
    }

    public int masterBone() {
        return masterBone;
    }

    public int masterClaw() {
        return masterClaw;
    }

    public void setExpiresAt(long expiresAt) {
        this.expiresAt = expiresAt;
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
    }

    /** 더 높은 강화를 받고 있으면 그대로 둔다. 수치가 달라졌으면 true */
    public boolean boost(Boost boost, int lv, long until, UUID giver) {
        Boosted old = boosts.get(boost);
        if (old != null && old.lv > lv) return false;
        boosts.put(boost, new Boosted(lv, until, giver));
        return old == null || old.lv != lv;
    }

    /** 시간이 다 된 강화를 지운다. 지운 것이 있으면 true */
    public boolean expireBoosts(long now) {
        return boosts.values().removeIf(boosted -> now >= boosted.until);
    }

    public void forEachBoost(BiConsumer<Boost, Integer> action) {
        boosts.forEach((boost, boosted) -> action.accept(boost, boosted.lv));
    }

    @Nullable
    public UUID boostGiver(Boost boost) {
        Boosted boosted = boosts.get(boost);
        return boosted == null ? null : boosted.giver;
    }

    public long expiresAt() {
        return expiresAt;
    }

    @Nullable
    public UUID owner() {
        return owner;
    }

    @Nullable
    public UUID twin() {
        return twin;
    }

    public void setTwin(@Nullable UUID twin) {
        this.twin = twin;
    }

    public boolean twinRage() {
        return twinRage;
    }

    public void startTwinRage() {
        twinRage = true;
    }

    /** 지금까지 주사위를 굴린 횟수 */
    public int diceRolls() {
        return diceRolls;
    }

    /** 등에 꽂힌 칩마다 나온 눈 */
    public List<Integer> dice() {
        return dice;
    }

    /** 자리가 다 차면 가장 오래된 칩부터 바꿔 꽂는다. */
    public void addRoll(int face) {
        if (dice.size() < CHIPS) dice.add(face);
        else dice.set(diceRolls % CHIPS, face);
        diceRolls++;
        dirty = true;
    }

    public double absorbedHealth() {
        return absorbedHealth;
    }

    /** 처음 최대 체력의 3배까지만 늘어난다. */
    public void absorbHealth(double amount) {
        absorbedHealth = Math.min(3 * birthHealth, absorbedHealth + amount);
    }

    public int captain() {
        return captain;
    }

    public void crown(int players) {
        captain = Math.max(1, players);
        dirty = true;
    }

    public Stomach stomach() {
        return stomach;
    }

    public float bodyScale() {
        return bodyScale;
    }

    public void setBodyScale(float bodyScale) {
        this.bodyScale = bodyScale;
    }

    public float barrier() {
        return barrier;
    }

    public long barrierUntil() {
        return barrierUntil;
    }

    public void setBarrier(float barrier, long until) {
        this.barrier = barrier;
        this.barrierUntil = until;
        dirty = true;
    }

    public boolean isOnCooldown(Ability ability, long now) {
        return now < cooldowns.getOrDefault(ability, 0L);
    }

    /** 쓸 수 있으면 true를 돌려주고 재사용 시간을 시작한다. */
    public boolean useCooldown(Ability ability, long now, int ticks) {
        if (isOnCooldown(ability, now)) return false;
        cooldowns.put(ability, now + ticks);
        return true;
    }

    public Kind kind() {
        return kind;
    }

    public void setKind(Kind kind) {
        this.kind = kind;
        dirty = true;
    }

    @Nullable
    public Kind forcedKind() {
        return forcedKind;
    }

    public void forceKind(Kind kind) {
        forcedKind = kind;
    }

    public int horseState() {
        return horseState;
    }

    @Nullable
    public UUID horse() {
        return horse;
    }

    public void setHorse(UUID horse) {
        this.horse = horse;
        horseState = HORSE_RIDING;
    }

    /** raging이 false면 광포화 없이 걸어 다닌다. */
    public void loseHorse(boolean raging) {
        horse = null;
        horseState = HORSE_LOST;
        this.raging = raging;
        dirty = true;
    }

    /** 복사한 좀비가 원래 좀비의 말을 가로채지 않고 새 말을 받게 한다. */
    public void forgetHorse() {
        if (horseState != HORSE_RIDING) return;
        horse = null;
        horseState = HORSE_NONE;
    }

    public boolean isRaging() {
        return raging;
    }

    public int addRageTick() {
        return ++rageTicks;
    }

    /** 5초마다 1씩 오른다. */
    public int rageStage() {
        return rageTicks / 100;
    }

    public int forcedGrade() {
        return forcedGrade;
    }

    public void forceGrade(int grade) {
        forcedGrade = grade;
    }

    public Map<Ability, Integer> abilities() {
        return Collections.unmodifiableMap(abilities);
    }

    /** 능력마다 한 번씩. 도중에 레벨업해서 능력이 늘어도 안전하다. */
    public void forEachAbility(BiConsumer<Ability, Integer> action) {
        if (decoy > 0) return;
        Map.copyOf(abilities).forEach(action);
        gear.forEach(action);
    }

    /** 새 Map을 넘겨야 한다. 도는 중에 바뀌어도 안전하도록 통째로 바꾼다. */
    public void setGear(Map<Ability, Integer> powers) {
        gear = powers;
    }

    public float bladeAttack() {
        return bladeAttack;
    }

    public void feedBlade(float amount, float max) {
        if (bladeAttack < max) bladeAttack = Math.min(max, bladeAttack + amount);
    }

    public int decoy() {
        return decoy;
    }

    public void makeDecoy(int lv) {
        decoy = lv;
    }

    public int level(Ability ability) {
        return decoy > 0 ? 0 : abilities.getOrDefault(ability, gear.getOrDefault(ability, 0));
    }

    public void setAbility(Ability ability, int lv) {
        put(own, ability, Math.min(lv, ability.maxLevel));
        merge(ability);
    }

    /** 뽑아서 얻은 레벨만. 밤에 더해진 것은 뺀다. */
    public int ownLevel(Ability ability) {
        return own.getOrDefault(ability, 0);
    }

    public Map<Ability, Integer> night() {
        return Collections.unmodifiableMap(night);
    }

    public void setNight(Ability ability, int bonus) {
        put(night, ability, bonus);
        merge(ability);
    }

    public void clearNight() {
        List<Ability> old = List.copyOf(night.keySet());
        night.clear();
        old.forEach(this::merge);
    }

    private void merge(Ability ability) {
        put(abilities, ability, Math.max(copied.getOrDefault(ability, 0), Math.min(ability.maxLevel, ownLevel(ability) + night.getOrDefault(ability, 0))));
        dirty = true;
    }

    /** [복사]로 얻은 능력. 붙은 차례대로 */
    public Map<Ability, Integer> copied() {
        return Collections.unmodifiableMap(copied);
    }

    public int copyLeft(long now) {
        return copied.isEmpty() ? 0 : (int) Math.max(0, copiedUntil - now);
    }

    /** 수치가 바뀌므로 ZombieStats.refresh를 불러야 한다. */
    public void setCopied(Map<Ability, Integer> levels, long until) {
        List<Ability> old = List.copyOf(copied.keySet());
        copied.clear();
        old.forEach(this::merge);
        copied.putAll(levels);
        copiedUntil = until;
        levels.keySet().forEach(this::merge);
    }

    /** 복사한 시간이 다 됐으면 지우고 true */
    public boolean expireCopied(long now) {
        if (copied.isEmpty() || now < copiedUntil) return false;
        setCopied(Map.of(), 0);
        return true;
    }

    private static void put(Map<Ability, Integer> map, Ability ability, int lv) {
        if (lv <= 0) map.remove(ability);
        else map.put(ability, lv);
    }

    public boolean revived() {
        return revived;
    }

    public long fallenUntil() {
        return fallenUntil;
    }

    public void fall(long until) {
        revived = true;
        fallenUntil = until;
        dirty = true;
    }

    public void standUp() {
        fallenUntil = 0;
    }

    /** 이번까지 연달아 맞힌 횟수. 10초 동안 못 맞히면 처음부터 센다. */
    public int countHit(UUID victim, long now) {
        hits.values().removeIf(old -> now - old.time > 200);
        return hits.merge(victim, new Hits(1, now), (old, one) -> new Hits(old.count + 1, now)).count;
    }

    public void resetHits(UUID victim) {
        hits.remove(victim);
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("Ready", ready);
        tag.putInt("Grade", grade);
        tag.putInt("Level", level);
        tag.putFloat("Experience", experience);
        tag.putInt("Promotions", promotions);
        tag.putDouble("BirthHealth", birthHealth);
        tag.putFloat("HealthScale", healthScale);
        tag.putInt("ForcedGrade", forcedGrade);
        tag.putDouble("AbsorbedHealth", absorbedHealth);
        if (diceRolls > 0) {
            tag.putInt("DiceRolls", diceRolls);
            tag.putIntArray("Dice", dice);
        }
        tag.put("Stomach", stomach.save());
        tag.putFloat("BodyScale", bodyScale);
        tag.putFloat("Barrier", barrier);
        tag.putLong("BarrierUntil", barrierUntil);
        tag.putBoolean("Minion", minion);
        tag.putBoolean("Rewardless", rewardless);
        tag.putLong("ExpiresAt", expiresAt);
        tag.putBoolean("Raised", raised);
        tag.putInt("MasterBone", masterBone);
        tag.putInt("MasterClaw", masterClaw);
        tag.putBoolean("Resurrected", resurrected);
        tag.putInt("AionSeconds", aionSeconds);
        if (owner != null) tag.putUUID("Owner", owner);
        if (twin != null) tag.putUUID("Twin", twin);
        tag.putBoolean("TwinRage", twinRage);
        if (captain > 0) tag.putInt("Captain", captain);
        tag.putInt("Clock", clock);
        tag.putInt("Spilled", spilled);
        tag.putString("Kind", kind.id());
        if (forcedKind != null) tag.putString("ForcedKind", forcedKind.id());
        tag.putInt("HorseState", horseState);
        if (horse != null) tag.putUUID("Horse", horse);
        tag.putBoolean("Raging", raging);
        tag.putInt("RageTicks", rageTicks);
        tag.putBoolean("Revived", revived);
        tag.putFloat("BladeAttack", bladeAttack);
        tag.putInt("Decoy", decoy);
        tag.putLong("FallenUntil", fallenUntil);
        tag.put("Abilities", save(own));
        tag.put("Night", save(night));
        tag.put("Bounty", bounty.save());
        tag.put("Grudge", grudge.save());
        if (fellows.count() > 0) tag.put("Fellows", fellows.save());
        // 가장 먼저 얻은 능력이 몸의 모습을 정하므로 얻은 차례도 적는다.
        tag.putString("AbilityOrder", abilities.keySet().stream().map(ability -> ability.id).collect(Collectors.joining(",")));
        return tag;
    }

    private static CompoundTag save(Map<Ability, Integer> map) {
        CompoundTag list = new CompoundTag();
        map.forEach((ability, lv) -> list.putInt(ability.id, lv));
        return list;
    }

    private static void load(CompoundTag list, List<String> order, BiConsumer<Ability, Integer> action) {
        List<String> ids = new ArrayList<>(list.getAllKeys());
        // 차례가 적히지 않은 예전 좀비는 이름 순서로 둔다. 다시 불러와도 모습이 바뀌지 않는다.
        ids.sort(Comparator.comparingInt((String id) -> order.contains(id) ? order.indexOf(id) : order.size()).thenComparing(Comparator.naturalOrder()));
        for (String id : ids) {
            Ability ability = Abilities.byId(id);
            if (ability != null) action.accept(ability, list.getInt(id));
        }
    }

    public void load(CompoundTag tag) {
        ready = tag.getBoolean("Ready");
        grade = Math.max(0, Math.min(MAX_GRADE, tag.getInt("Grade")));
        level = Math.max(1, tag.getInt("Level"));
        experience = tag.getFloat("Experience");
        promotions = tag.getInt("Promotions");
        birthHealth = tag.getDouble("BirthHealth");
        healthScale = Math.max(1, tag.getFloat("HealthScale"));
        forcedGrade = tag.contains("ForcedGrade") ? tag.getInt("ForcedGrade") : -1;
        absorbedHealth = tag.getDouble("AbsorbedHealth");
        diceRolls = tag.getInt("DiceRolls");
        dice.clear();
        for (int face : tag.getIntArray("Dice")) if (face >= 1 && face <= Dice.FACES && dice.size() < CHIPS) dice.add(face);
        stomach.load(tag.getCompound("Stomach"));
        bodyScale = Math.max(1, tag.getFloat("BodyScale"));
        barrier = tag.getFloat("Barrier");
        barrierUntil = tag.getLong("BarrierUntil");
        minion = tag.getBoolean("Minion");
        rewardless = tag.getBoolean("Rewardless");
        expiresAt = tag.getLong("ExpiresAt");
        raised = tag.getBoolean("Raised");
        masterBone = tag.getInt("MasterBone");
        masterClaw = tag.getInt("MasterClaw");
        resurrected = tag.getBoolean("Resurrected");
        aionSeconds = tag.getInt("AionSeconds");
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        twin = tag.hasUUID("Twin") ? tag.getUUID("Twin") : null;
        twinRage = tag.getBoolean("TwinRage");
        captain = tag.getInt("Captain");
        clock = tag.contains("Clock") ? tag.getInt("Clock") : -1;
        spilled = tag.getInt("Spilled");
        kind = Kind.byId(tag.getString("Kind"));
        forcedKind = tag.contains("ForcedKind") ? Kind.byId(tag.getString("ForcedKind")) : null;
        horseState = tag.getInt("HorseState");
        horse = tag.hasUUID("Horse") ? tag.getUUID("Horse") : null;
        raging = tag.getBoolean("Raging");
        rageTicks = tag.getInt("RageTicks");
        revived = tag.getBoolean("Revived");
        bladeAttack = tag.getFloat("BladeAttack");
        decoy = tag.getInt("Decoy");
        fallenUntil = tag.getLong("FallenUntil");
        bounty.load(tag.getCompound("Bounty"));
        grudge.load(tag.getCompound("Grudge"));
        fellows.load(Fellows.of(tag, "Fellows"));
        abilities.clear();
        own.clear();
        night.clear();
        List<String> order = List.of(tag.getString("AbilityOrder").split(","));
        load(tag.getCompound("Abilities"), order, this::setAbility);
        load(tag.getCompound("Night"), order, this::setNight);
        dirty = true;
    }
}
