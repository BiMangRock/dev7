package levelzombies.dawn;

import levelzombies.Harm;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/** 신의 빛이 준 피해. 하늘에서 떨어지는 빛은 방패로 막을 수 없다. */
final class Light extends DamageSource {
    private final Vec3 from;

    /** from이 null이면 하늘에서 온 빛이다. pierces면 갑옷과 저항으로 줄지 않는다. */
    Light(DawnPriest boss, @Nullable Vec3 from, boolean pierces) {
        super(Harm.type(boss, pierces ? Harm.DAWN_PIERCE : Harm.DAWN), boss);
        this.from = from;
    }

    @Nullable
    @Override
    public Vec3 getSourcePosition() {
        return from;
    }
}
