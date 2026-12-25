package levelzombies.myth;

import net.minecraftforge.common.ForgeConfigSpec;

/** config/levelzombies-common.toml */
public final class MythConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.DoubleValue EXPERIENCE = BUILDER
            .comment("신화 무기와 도구가 얻는 경험치의 배율. 2로 하면 두 배 빨리 레벨업한다. / Experience multiplier for mythic weapons and tools.")
            .defineInRange("mythExperience", 1.0, 0.1, 100);

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    private MythConfig() {
    }
}
