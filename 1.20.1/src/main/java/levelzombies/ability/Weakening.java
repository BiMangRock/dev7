package levelzombies.ability;

import levelzombies.ModSounds;
import java.util.List;
import levelzombies.LevelZombies;
import levelzombies.data.ZombieData;
import levelzombies.growth.TickEndQueue;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 상대가 주는 피해를 줄이는 효과. 위축과 아프로디테는 더하지 않고 큰 쪽만 적용한다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class Weakening {
    private static final String COWERED = "LevelZombiesCowered";

    private Weakening() {
    }

    static void cower(Zombie zombie, LivingEntity victim, int lv) {
        long now = victim.level().getGameTime();
        int ticks = (int) Ability.at(lv, 60, 80, 100, 120, 160);
        CompoundTag tag = victim.getPersistentData().getCompound(COWERED);
        // 더 센 위축이 걸려 있으면 약한 것으로 덮어쓰지 않는다.
        if (now >= tag.getLong("Until") || tag.getInt("Level") <= lv) {
            tag.putLong("Until", now + ticks);
            tag.putInt("Level", lv);
            tag.putUUID("Zombie", zombie.getUUID());
            victim.getPersistentData().put(COWERED, tag);
        }
        Stage.show(Scene.COWER, victim);
        ModSounds.playRarely(victim, ModSounds.COWER, 60, 0.8F, 1);
        if (lv >= 3) {
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks), zombie);
            CrowdControl.markSlowed(victim, ticks);
        }
    }

    private static int cowered(Entity entity) {
        CompoundTag tag = entity.getPersistentData().getCompound(COWERED);
        return entity.level().getGameTime() < tag.getLong("Until") ? tag.getInt("Level") : 0;
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        Entity attacker = event.getSource().getEntity();
        if (attacker == null || attacker.level().isClientSide) return;
        int lv = cowered(attacker);
        double reduction = lv == 0 ? 0 : Ability.at(lv, 0.15, 0.2, 0.25, 0.3, 0.4);
        if (event.getEntity() instanceof Zombie zombie) reduction = Math.max(reduction, Charm.reduction(attacker, zombie));
        if (reduction > 0) event.setAmount(event.getAmount() * (float) (1 - reduction));
    }

    /** 5단계는 위축된 상대가 준 피해만큼 건 좀비가 회복한다. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDamage(LivingDamageEvent event) {
        Entity attacker = event.getSource().getEntity();
        if (attacker == null || event.getAmount() <= 0 || !(attacker.level() instanceof ServerLevel level) || cowered(attacker) < 5) return;
        Entity zombie = level.getEntity(attacker.getPersistentData().getCompound(COWERED).getUUID("Zombie"));
        ZombieData data = ZombieData.ready(zombie);
        if (data == null) return;
        // 자기가 맞은 것일 수 있으므로 이번 피해가 들어간 뒤에 회복한다.
        float amount = event.getAmount();
        TickEndQueue.add(() -> {
            if (!zombie.isAlive()) return;
            Healing.healSelf((Zombie) zombie, data, amount);
            Stage.show(Scene.DRAIN, zombie, attacker, 0, 0, List.of());
            ModSounds.playRarely(zombie, ModSounds.DRAIN, 20, 0.6F, 1);
        });
    }
}
