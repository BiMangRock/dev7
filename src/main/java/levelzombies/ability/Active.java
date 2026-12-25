package levelzombies.ability;

import levelzombies.data.ZombieData;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;

import javax.annotation.Nullable;

/** 특수 좀비의 액티브. 잠깐 멈춰 서서 시전하고, 끝나면 효과가 난다. */
abstract class Active extends Ability {
    private final ParticleOptions particle;

    Active(String id, ParticleOptions particle, String... conflicts) {
        super(id, Tier.CROSS, 5, conflicts);
        this.particle = particle;
    }

    @Override
    public boolean canDraw(Zombie zombie, ZombieData data) {
        return data.kind().isSpecial() && super.canDraw(zombie, data);
    }

    /** 시전이 끝났을 때 */
    abstract void finish(Zombie zombie, ZombieData data, @Nullable LivingEntity target, int lv);

    boolean canCast(Zombie zombie, ZombieData data) {
        return data.casting == null && !data.isOnCooldown(this, zombie.level.getGameTime()) && !zombie.isNoAi();
    }

    /** 재사용 시간은 시전을 시작할 때부터 흐른다. 끊겨도 돌려받지 않는다. */
    void cast(Zombie zombie, ZombieData data, @Nullable LivingEntity target, int castTicks, int cooldown) {
        long now = zombie.level.getGameTime();
        data.useCooldown(this, now, cooldown);
        data.casting = this;
        data.castUntil = now + castTicks;
        data.castTarget = target;
    }

    static void cancel(ZombieData data) {
        data.casting = null;
        data.castTarget = null;
    }

    static void onTick(Zombie zombie, ZombieData data) {
        if (!(data.casting instanceof Active active)) return;
        if (zombie.level.getGameTime() < data.castUntil) {
            if (zombie.tickCount % 3 == 0) {
                ((ServerLevel) zombie.level).sendParticles(active.particle, zombie.getX(), zombie.getY(0.6), zombie.getZ(), 4, 0.5, 0.5, 0.5, 0.05);
            }
            return;
        }
        LivingEntity target = data.castTarget;
        cancel(data);
        int lv = data.level(active);
        if (lv > 0) active.finish(zombie, data, target, lv);
    }
}
