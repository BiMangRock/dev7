package levelzombies.myth;

import net.minecraftforge.common.ForgeConfigSpec;

/** config/levelzombies-common.toml */
public final class MythConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.DoubleValue EXPERIENCE = BUILDER
            .comment("신화 무기와 도구가 얻는 경험치의 배율. 2로 하면 두 배 빨리 레벨업한다. / Experience multiplier for mythic weapons and tools.")
            .defineInRange("mythExperience", 1.0, 0.1, 100);

    public static final ForgeConfigSpec.DoubleValue RELIC_CHANCE = BUILDER
            .comment("하드 보스와 망자의 왕이 유물을 떨어뜨릴 확률(%). 유물이 안 나오면 보스 증표가 나온다. / Relic drop chance (%) of hard bosses.")
            .defineInRange("relicChance", 10.0, 0, 100);
    public static final ForgeConfigSpec.DoubleValue SOUL_CHANCE = BUILDER
            .comment("특수 좀비가 좀비 영혼을 떨어뜨릴 확률(%) / Zombie soul drop chance (%) of special zombies.")
            .defineInRange("soulChance", 5.0, 0, 100);

    public static final ForgeConfigSpec.DoubleValue GROVE_CHANCE = BUILDER
            .comment("클로리스가 숲의 무기를 떨어뜨릴 확률(%). 하드는 두 배다. / Grove weapon drop chance (%) of Chloris, doubled on hard.")
            .defineInRange("groveChance", 10.0, 0, 100);

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    private MythConfig() {
    }
}
