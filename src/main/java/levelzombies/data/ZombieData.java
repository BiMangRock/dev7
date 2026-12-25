package levelzombies.data;

import levelzombies.LevelZombies;
import levelzombies.ability.Abilities;
import levelzombies.ability.Ability;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** 좀비 한 마리의 등급, 레벨, 능력. 좀비와 함께 저장된다. */
public class ZombieData {
    public static final Capability<ZombieData> CAPABILITY = CapabilityManager.get(new CapabilityToken<>() {
    });
    public static final int MAX_GRADE = 5;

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
    private final Map<Ability, Integer> abilities = new LinkedHashMap<>();

    /** 플레이어 화면에 다시 보내야 하는가 (저장하지 않음) */
    public boolean dirty;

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
        return 10 + 5 * (level - 1);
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

    public int forcedGrade() {
        return forcedGrade;
    }

    public void forceGrade(int grade) {
        forcedGrade = grade;
    }

    public Map<Ability, Integer> abilities() {
        return Collections.unmodifiableMap(abilities);
    }

    public int level(Ability ability) {
        return abilities.getOrDefault(ability, 0);
    }

    public void setAbility(Ability ability, int lv) {
        if (lv <= 0) abilities.remove(ability);
        else abilities.put(ability, Math.min(lv, ability.maxLevel));
        dirty = true;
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
        CompoundTag list = new CompoundTag();
        abilities.forEach((ability, lv) -> list.putInt(ability.id, lv));
        tag.put("Abilities", list);
        return tag;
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
        abilities.clear();
        CompoundTag list = tag.getCompound("Abilities");
        for (String id : list.getAllKeys()) {
            Ability ability = Abilities.byId(id);
            if (ability != null) setAbility(ability, list.getInt(id));
        }
        dirty = true;
    }
}
