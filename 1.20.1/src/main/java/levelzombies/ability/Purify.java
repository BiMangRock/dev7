package levelzombies.ability;

import levelzombies.ModSounds;
import levelzombies.LevelZombies;
import levelzombies.data.ZombieData;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** [정화] 레벨마다 지우는 나쁜 효과가 늘어난다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class Purify {
    private static final int IMMUNE_TICKS = 100;

    private Purify() {
    }

    static void cleanse(Zombie zombie, ZombieData data, int lv) {
        Stage.show(Scene.PURIFIED, zombie);
        ModSounds.playRarely(zombie, ModSounds.PURIFY, 40, 0.8F, 1);
        zombie.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        if (lv >= 2) zombie.removeEffect(MobEffects.WEAKNESS);
        if (lv >= 3) zombie.removeEffect(MobEffects.WITHER);
        if (lv >= 4) zombie.clearFire();
        if (lv >= 5) {
            zombie.removeEffect(MobEffects.POISON);
            data.purifiedUntil = zombie.level().getGameTime() + IMMUNE_TICKS;
        }
    }

    @SubscribeEvent
    public static void onEffect(MobEffectEvent.Applicable event) {
        ZombieData data = ZombieData.ready(event.getEntity());
        if (data == null || event.getEntity().level().getGameTime() >= data.purifiedUntil) return;
        MobEffect effect = event.getEffectInstance().getEffect();
        if (effect == MobEffects.MOVEMENT_SLOWDOWN || effect == MobEffects.WEAKNESS || effect == MobEffects.WITHER || effect == MobEffects.POISON) {
            event.setResult(Event.Result.DENY);
        }
    }
}
