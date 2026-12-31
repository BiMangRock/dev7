package levelzombies.client;

import levelzombies.LevelZombies;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.VideoSettingsScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 비디오 설정의 '효과 품질'. 자기 화면에서만 바뀌고 피해나 난이도는 그대로다. 공격이 올 자리를 알리는 표시는 어떤 품질에서도 줄이지 않는다.
 * 고른 것은 config/levelzombies-client.toml에 적힌다.
 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public enum Quality {
    HIGH(160, 45_000, 1, 1, 1, 10), NORMAL(100, 20_000, 0.6, 0.5, 0.75, 6), LOW(50, 9_000, 0.25, 0.15, 0.5, 3);

    /** 번호가 이어진 것 가운데 고르게 골라 남긴다. 둘레에 뿌리는 조각은 황금각으로 돌아 놓이므로, 황금비를 쓰면 한쪽만 비어 보인다. */
    private static final double SPREAD = 0.7548776662;
    private static final int WIDE = 104;

    /** 한꺼번에 재생하는 장면의 수 */
    public final int scenes;
    /** 효과의 모델을 한 화면에 그리는 면의 수. 넘으면 멀고 작은 면부터 뺀다. */
    public final double faces;
    /** 꽃잎, 흙, 불티를 남기는 몫과 겹친 빛과 연기를 남기는 몫 */
    private final double bits;
    private final double haze;
    /** 자세한 모델로 그리는 거리의 몫 */
    public final double reach;
    /** 능력의 기운을 입체로 두르는 좀비의 수. 그 가운데 3분의 1만 자세히 그린다. */
    public final int dressed;

    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    private static final ForgeConfigSpec.EnumValue<Quality> CHOSEN = BUILDER
            .comment("효과 품질: HIGH(높음), NORMAL(보통), LOW(낮음). 게임의 비디오 설정에서도 바꿀 수 있다. / Effect quality, also in Video Settings.")
            .defineEnum("effectQuality", NORMAL);
    private static final ForgeConfigSpec.BooleanValue SHAKE = BUILDER
            .comment("큰 공격이 땅을 때릴 때 화면이 흔들리는가. 비디오 설정에서도 바꿀 수 있다. / Screen shake on heavy hits, also in Video Settings.")
            .define("screenShake", true);
    public static final ForgeConfigSpec SPEC = BUILDER.build();

    private static int eased;

    Quality(int scenes, double faces, double bits, double haze, double reach, int dressed) {
        this.scenes = scenes;
        this.faces = faces;
        this.bits = bits;
        this.haze = haze;
        this.reach = reach;
        this.dressed = dressed;
    }

    /** 지금 쓰는 품질. 붉은 달 밤에 화면이 버거우면 고른 것보다 낮다. */
    public static Quality get() {
        Quality chosen = CHOSEN.get();
        return chosen.ordinal() + eased < values().length ? values()[chosen.ordinal() + eased] : LOW;
    }

    /** 고른 품질에서 몇 단계 낮춰 쓴다. 0이면 고른 그대로다. */
    static void ease(int steps) {
        eased = steps;
    }

    static int eased() {
        return eased;
    }

    /** 큰 공격이 땅을 때릴 때 화면이 흔들리는가 */
    public static boolean shakes() {
        return SHAKE.get();
    }

    /** 이 번호의 꽃잎, 흙, 불티를 그리는가 */
    public static boolean keeps(int index) {
        return index * SPREAD % 1 < get().bits;
    }

    /** 한꺼번에 흩날리는 꽃잎의 수를 품질에 맞춰 줄인다. */
    public static int few(int count) {
        return Math.max(Math.min(count, 4), (int) Math.round(count * get().bits));
    }

    /** 이 번호의 연기나 떠도는 빛을 그리는가 */
    public static boolean keepsHaze(int index) {
        return index * SPREAD % 1 < get().haze;
    }

    private Component text() {
        return new TranslatableComponent("levelzombies.quality." + name().toLowerCase(java.util.Locale.ROOT));
    }

    /** 비디오 설정의 '완료' 옆에 단추를 놓는다. */
    @SubscribeEvent
    public static void onScreen(ScreenEvent.InitScreenEvent.Post event) {
        Screen screen = event.getScreen();
        if (!(screen instanceof VideoSettingsScreen)) return;
        TranslatableComponent about = new TranslatableComponent("levelzombies.quality.about");
        event.addListener(CycleButton.builder(Quality::text).withValues(values()).withInitialValue(CHOSEN.get())
                .withTooltip(value -> screen.getMinecraft().font.split(about, 200))
                .create(screen.width / 2 + WIDE, screen.height - 27, WIDE, 20, new TranslatableComponent("levelzombies.quality"), (button, value) -> {
                    CHOSEN.set(value);
                    CHOSEN.save();
                }));
        TranslatableComponent shake = new TranslatableComponent("levelzombies.shake.about");
        event.addListener(CycleButton.onOffBuilder(shakes())
                .withTooltip(value -> screen.getMinecraft().font.split(shake, 200))
                .create(screen.width / 2 - 2 * WIDE, screen.height - 27, WIDE, 20, new TranslatableComponent("levelzombies.shake"), (button, value) -> {
                    SHAKE.set(value);
                    SHAKE.save();
                }));
    }
}
