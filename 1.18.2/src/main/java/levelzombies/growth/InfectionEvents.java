package levelzombies.growth;

import levelzombies.LevelZombies;
import levelzombies.ability.Abilities;
import levelzombies.data.ZombieData;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.living.LivingConversionEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** [전염] 죽인 주민이 더 높은 확률과 등급으로 좀비 주민이 된다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class InfectionEvents {
    private static final String RESISTED = "LevelZombiesResisted";
    private static final int[] NEW_GRADE = {0, 0, 1, 1, 2};

    private InfectionEvents() {
    }

    // 주민을 없애므로 경험치 계산(LOW)보다 늦어야 한다.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Villager villager) || !(villager.level instanceof ServerLevel level)) return;
        if (!(event.getSource().getEntity() instanceof Zombie zombie)) return;
        ZombieData data = ZombieData.ready(zombie);
        int lv = data == null ? 0 : data.level(Abilities.INFECTIOUS);
        if (lv == 0) return;

        float chance = level.getDifficulty() == Difficulty.HARD ? 1 : 0.5F + 0.1F * lv;
        if (zombie.getRandom().nextFloat() >= chance) {
            // 실패했으면 게임의 원래 감염(보통 50%)도 다시 굴리지 않는다.
            villager.getPersistentData().putBoolean(RESISTED, true);
            return;
        }
        if (!ForgeEventFactory.canLivingConvert(villager, EntityType.ZOMBIE_VILLAGER, timer -> { })) return;
        ZombieVillager infected = villager.convertTo(EntityType.ZOMBIE_VILLAGER, false);
        if (infected == null) return;
        // 게임의 감염 처리(Zombie.killed)와 같은 순서
        infected.finalizeSpawn(level, level.getCurrentDifficultyAt(infected.blockPosition()),
                MobSpawnType.CONVERSION, new Zombie.ZombieGroupData(false, true), null);
        infected.setVillagerData(villager.getVillagerData());
        infected.setGossips(villager.getGossips().store(NbtOps.INSTANCE).getValue());
        infected.setTradeOffers(villager.getOffers().createTag());
        infected.setVillagerXp(villager.getVillagerXp());
        ZombieData infectedData = ZombieData.get(infected);
        if (infectedData != null) infectedData.forceGrade(NEW_GRADE[lv - 1]);
        ForgeEventFactory.onLivingConvert(villager, infected);
        Stage.show(Scene.INFECT, infected);
        if (!zombie.isSilent()) level.levelEvent(null, 1026, zombie.blockPosition(), 0);
    }

    @SubscribeEvent
    public static void onConvert(LivingConversionEvent.Pre event) {
        if (event.getEntity().getPersistentData().getBoolean(RESISTED)) event.setCanceled(true);
    }
}
