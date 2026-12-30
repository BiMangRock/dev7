package levelzombies.mob;

import net.minecraft.world.entity.EntityDimensions;

/** 뱀이 자라는 네 단계. 오래 살아남을수록 크고 강해진다. */
public enum SnakeStage {
    BABY(0, 5, 1, 0.33, 0.8F, 0.4F, 0, "snake_1_baby", 0.7F, 1.25F),
    VIPER(200, 14, 4, 0.36, 0.8F, 0.6F, 2, "snake_2_viper", 0.85F, 1.15F),
    COBRA(500, 34, 6, 0.33, 0.9F, 1.6F, 6, "snake_3_cobra", 0.85F, 1.1F),
    GIANT(900, 100, 9, 0.36, 1.5F, 2.4F, 20, "snake_4_giant", 0.85F, 1);

    /** 이 단계가 되는 나이(틱) */
    public final int age;
    final float health;
    final float damage;
    final double speed;
    final EntityDimensions size;
    final int experience;
    public final String model;
    /** 이 단계에 막 들어섰을 때와 다 자랐을 때의 크기 */
    private final float young;
    private final float old;

    SnakeStage(int age, float health, float damage, double speed, float width, float height, int experience, String model, float young, float old) {
        this.age = age;
        this.health = health;
        this.damage = damage;
        this.speed = speed;
        this.size = EntityDimensions.scalable(width, height);
        this.experience = experience;
        this.model = model;
        this.young = young;
        this.old = old;
    }

    static SnakeStage of(int age) {
        SnakeStage stage = BABY;
        for (SnakeStage next : values()) if (age >= next.age) stage = next;
        return stage;
    }

    /** 다음 단계까지 자란 정도, 0에서 1. 거대 뱀은 15초면 다 자란다. */
    float progress(int age) {
        int end = this == GIANT ? this.age + 300 : values()[ordinal() + 1].age;
        return Math.min(1, Math.max(0, (age - this.age) / (float) (end - this.age)));
    }

    public float scale(float progress) {
        return young + (old - young) * progress;
    }
}
