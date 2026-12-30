package levelzombies.relic;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;

import javax.annotation.Nullable;
import java.util.UUID;

/** 왕관에 담긴 몹 하나. 왕관의 태그를 그대로 읽고 고친다. */
public record Captive(CompoundTag tag) {
    public static final int MAX_LEVEL = 25;

    static Captive create(Breed breed, int level) {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Id", UUID.randomUUID());
        tag.putString("Breed", breed.id());
        tag.putInt("Level", Mth.clamp(level, 1, MAX_LEVEL));
        return new Captive(tag);
    }

    public UUID id() {
        return tag.getUUID("Id");
    }

    public Breed breed() {
        return Breed.byId(tag.getString("Breed"));
    }

    public int level() {
        return Mth.clamp(tag.getInt("Level"), 1, MAX_LEVEL);
    }

    void setLevel(int level) {
        tag.putInt("Level", Mth.clamp(level, 1, MAX_LEVEL));
    }

    /** 등급의 별. 5레벨마다 하나 */
    public int grade() {
        return level() / 5;
    }

    public boolean knows(int which) {
        return level() >= Breed.UNLOCKS[which];
    }

    static int experienceToNext(int level) {
        return 30 + 15 * (level - 1);
    }

    /** 다음 레벨까지 찬 비율 */
    public float progress() {
        return level() >= MAX_LEVEL ? 1 : tag.getFloat("Exp") / experienceToNext(level());
    }

    /** 오른 레벨의 수 */
    int addExperience(float amount) {
        int before = level(), level = before;
        float total = tag.getFloat("Exp") + amount;
        while (level < MAX_LEVEL && total >= experienceToNext(level)) total -= experienceToNext(level++);
        tag.putInt("Level", level);
        tag.putFloat("Exp", level == MAX_LEVEL ? 0 : total);
        return level - before;
    }

    /** 함께 부르기로 골랐는가 */
    public boolean isPicked() {
        return tag.getBoolean("Picked");
    }

    void pick(boolean picked) {
        tag.putBoolean("Picked", picked);
    }

    /** 밖에 나와 있으면 그 부하의 번호 */
    @Nullable
    public UUID out() {
        return tag.hasUUID("Out") ? tag.getUUID("Out") : null;
    }

    void setOut(@Nullable UUID entity) {
        if (entity == null) tag.remove("Out");
        else tag.putUUID("Out", entity);
    }

    void rest(long until) {
        tag.putLong("Rest", until);
    }

    /** 다시 부를 수 있을 때까지의 틱 */
    public int restLeft(long now) {
        // 시각을 되돌린 월드에서 영영 못 부르는 일을 막는다.
        return (int) Mth.clamp(tag.getLong("Rest") - now, 0, Crown.REST_TICKS);
    }

    /** 합친 망자의 군주 안에 있는 셋 */
    ListTag crew() {
        return tag.getList("Crew", Tag.TAG_COMPOUND);
    }
}
