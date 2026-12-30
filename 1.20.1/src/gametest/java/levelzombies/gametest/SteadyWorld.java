package levelzombies.gametest;

import com.electronwill.nightconfig.core.file.FileWatcher;
import levelzombies.LevelZombies;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;

/** 시험 세계는 날씨가 맑은 채로 있다. 비가 오면 불이 꺼져서, 불을 보는 시험이 가끔 틀렸다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class SteadyWorld {
    private SteadyWorld() {
    }

    @SubscribeEvent
    public static void onStart(ServerStartedEvent event) {
        // 설정을 바꾸면 파일에 적히고, 게임이 그 파일을 다시 읽으면서 시험 중인 값이 되돌아갈 때가 있다. 파일을 지켜보지 않게 한다.
        FileWatcher.defaultInstance().removeWatch(FMLPaths.CONFIGDIR.get().resolve("levelzombies-common.toml"));
        ServerLevel level = event.getServer().overworld();
        level.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, event.getServer());
        level.setWeatherParameters(6000, 0, false, false);
    }
}
