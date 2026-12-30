package levelzombies.mob;

import levelzombies.ModSounds;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

/** 뱀독. 물릴 때마다 쌓이고 6초 동안 안 물리면 사라진다. 상태 효과라서 우유를 마시면 바로 없어진다. */
public class VenomEffect extends MobEffect {
    private static final int MAX_STACKS = 5;
    private static final int TICKS = 120;
    private static final float DAMAGE_PER_STACK = 0.4F;
    private static final DamageSource SOURCE = new DamageSource("levelzombies.venom").bypassArmor();

    VenomEffect() {
        super(MobEffectCategory.HARMFUL, 0x7BD63A);
    }

    public static int stacks(LivingEntity entity) {
        MobEffectInstance now = entity.getEffect(ModMobs.VENOM.get());
        return now == null ? 0 : now.getAmplifier() + 1;
    }

    static void bite(LivingEntity victim, int count) {
        victim.addEffect(new MobEffectInstance(ModMobs.VENOM.get(), TICKS, Math.min(MAX_STACKS, stacks(victim) + count) - 1));
        Stage.show(Scene.VENOM_BITE, victim, 0, stacks(victim));
        ModSounds.playRarely(victim, ModSounds.VENOM, 20, 0.7F, 0.9F);
    }

    /** 독 웅덩이에 닿았다. 웅덩이만으로는 most겹까지만 쌓인다. */
    static void soak(LivingEntity victim, int most) {
        int now = stacks(victim);
        if (now < most) bite(victim, 1);
        else if (now == most) bite(victim, 0);
    }

    /** 게임의 독처럼 이것만으로는 죽지 않는다. */
    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        float damage = Math.min(entity.getHealth() - 1, DAMAGE_PER_STACK * (amplifier + 1));
        if (damage > 0) entity.hurt(SOURCE, damage);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return duration % 20 == 0;
    }
}
