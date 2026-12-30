package levelzombies.gametest;

import levelzombies.LevelZombies;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 시험 세계는 날씨가 맑은 채로 있다. 비가 오면 불이 꺼져서, 불을 보는 시험이 가끔 틀렸다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class SteadyWorld {
    private SteadyWorld() {
    }

    @SubscribeEvent
    public static void onStart(ServerStartedEvent event) {
        ServerLevel level = event.getServer().overworld();
        level.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, event.getServer());
        level.setWeatherParameters(6000, 0, false, false);
    }
}
