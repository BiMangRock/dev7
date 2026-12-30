package levelzombies.child;

import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityDimensions;

import java.util.Locale;

/** 함께 있는 동안 잡은 좀비의 수로 자라는 다섯 단계 */
public enum Age {
    SPROUT("tot", 0, 12, 0.4F, 0.6F), BABY("baby", 30, 16, 0.45F, 0.9F), CHILD("teen", 100, 22, 0.5F, 1.25F), TEEN("adult", 300, 32, 0.55F, 1.7F), ADULT("grown", 600, 44, 0.6F, 1.85F);

    /** 모델 파일 이름의 앞부분 */
    public final String model;
    /** 이만큼 잡으면 이 단계가 된다. */
    public final int kills;
    final double health;
    final EntityDimensions size;

    Age(String model, int kills, double health, float wide, float tall) {
        this.model = model;
        this.kills = kills;
        this.health = health;
        size = EntityDimensions.scalable(wide, tall);
    }

    public static Age of(int kills) {
        Age age = SPROUT;
        for (Age next : values()) if (kills >= next.kills) age = next;
        return age;
    }

    public boolean isAtLeast(Age other) {
        return ordinal() >= other.ordinal();
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public MutableComponent title() {
        return Component.translatable("levelzombies.child.age." + id());
    }
}
