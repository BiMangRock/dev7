package levelzombies.myth;

import net.minecraftforge.common.ForgeConfigSpec;

/** config/levelzombies-common.toml. 예전부터 있던 것은 자리를 옮기면 고쳐 둔 값이 사라지므로 맨 위에 그대로 둔다. */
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

    public static final ForgeConfigSpec.BooleanValue STRONGER_BY_DAY = BUILDER
            .comment("날짜에 따라 강해지기. 끄면 날짜와 상관없이 3등급 이상이 20%로 나온다. / Stronger zombies as days pass. Off: grade 3+ is always 20%.")
            .define("strongerByDay", true);
    public static final ForgeConfigSpec.DoubleValue HIGH_FIRST_DAY = high("highGradeFirstDay", "첫날", "the first day", 5);
    public static final ForgeConfigSpec.DoubleValue HIGH_DAY_30 = high("highGradeDay30", "30일째", "day 30", 20);
    public static final ForgeConfigSpec.DoubleValue HIGH_DAY_100 = high("highGradeDay100", "100일째부터", "day 100 and later", 50);

    private static ForgeConfigSpec.DoubleValue high(String name, String when, String english, double chance) {
        return BUILDER.comment(when + " 새로 나오는 좀비가 3등급 이상일 확률(%) / Chance (%) that a new zombie is grade 3+ on " + english + ".").defineInRange(name, chance, 0, 100);
    }

    // ---- 좀비 ----

    /** 등급마다 등장 확률에 곱하는 값 */
    private static final ForgeConfigSpec.DoubleValue[] GRADES = new ForgeConfigSpec.DoubleValue[6];

    static {
        BUILDER.push("zombie");
        for (int grade = 0; grade < GRADES.length; grade++) {
            GRADES[grade] = times("grade" + grade, grade + "등급 좀비가 나오는 비율의 배율. 날짜로 정한 확률에 곱한 뒤 합이 100%가 되게 맞춘다. 0이면 나오지 않는다.",
                    "Weight multiplier for grade " + grade + " zombies, applied to the chances by day. 0 disables the grade.", 0, 100);
        }
    }

    public static final ForgeConfigSpec.DoubleValue DAY_SPEED = times("daySpeed", "날이 갈수록 강해지는 빠르기. 2로 하면 15일쯤에 30일째만큼 강해진다. 0이면 첫날에 머문다.",
            "How fast days make zombies stronger. 2: day 15 is about as hard as day 30. 0: stays at day 1.", 0, 100);
    public static final ForgeConfigSpec.DoubleValue ZOMBIE_EXPERIENCE = times("experience", "좀비가 얻는 경험치의 배율. 크면 빨리 레벨업한다. 0이면 레벨업하지 않는다.",
            "Experience multiplier for zombies. 0: they never level up.", 0, 100);
    public static final ForgeConfigSpec.DoubleValue SPECIAL_CHANCE = percent("specialChance", "3등급 이상이 힐러나 지휘관 같은 특수 좀비일 확률(%)",
            "Chance (%) that a grade 3+ zombie is a special kind.", 40);

    // ---- 보스 ----

    static {
        BUILDER.pop().push("boss");
    }

    public static final ForgeConfigSpec.DoubleValue BOSS_HEALTH = times("health", "모든 보스의 체력의 배율. 사람 수로 늘어나는 것에 또 곱한다.",
            "Health multiplier for every boss, on top of the party bonus.", 0.1, 20);
    public static final ForgeConfigSpec.DoubleValue MEDUSA_CHANCE = percent("medusaChance", "밤의 늪에서 1분마다 메두사가 나타날 확률(%). 0이면 제물이나 알로만 나온다.",
            "Chance (%) per minute that Medusa appears near a player in a swamp at night.", 2);
    public static final ForgeConfigSpec.DoubleValue CHLORIS_CHANCE = percent("chlorisChance", "꽃밭 근처에서 1분마다 클로리스가 나타날 확률(%)",
            "Chance (%) per minute that Chloris appears near a player by a flower field.", 4);
    public static final ForgeConfigSpec.DoubleValue CIRCUS_CHANCE = percent("circusChance", "평원에서 밤마다 1분에 한 번씩 자정의 서커스가 설 확률(%)",
            "Chance (%) per minute that the midnight circus appears near a player on plains at night.", 12);

    // ---- 재료 ----

    static {
        BUILDER.pop().push("material");
    }

    /** 현상금은 전단에 적힌 만큼 주므로 바뀌지 않는다. */
    public static final ForgeConfigSpec.DoubleValue ESSENCE = times("essence", "좀비와 보스가 주는 신화의 정수의 배율. 현상금은 바뀌지 않는다.",
            "Mythic essence multiplier for zombies and bosses. Bounties are not affected.", 0, 20);
    public static final ForgeConfigSpec.DoubleValue CUBE = times("cube", "좀비와 보스가 주는 큐브의 배율", "Cube multiplier for zombies and bosses.", 0, 20);
    public static final ForgeConfigSpec.DoubleValue FRAGMENT = times("fragment", "좀비와 보스가 주는 신화 조각의 배율", "Myth fragment multiplier for zombies and bosses.", 0, 20);

    // ---- 붉은 달 ----

    static {
        BUILDER.pop().push("redMoon");
    }

    public static final ForgeConfigSpec.BooleanValue RED_MOON = BUILDER
            .comment("붉은 달이 뜨는가 / Whether the red moon rises.").define("enabled", true);
    public static final ForgeConfigSpec.IntValue RED_MOON_FIRST = BUILDER
            .comment("처음 붉은 달이 뜨는 날 / The day of the first red moon.").defineInRange("firstDay", 10, 1, 100_000);
    public static final ForgeConfigSpec.IntValue RED_MOON_EVERY = BUILDER
            .comment("그 뒤로 며칠마다 뜨는가 / Days between red moons.").defineInRange("everyDays", 7, 1, 100_000);
    public static final ForgeConfigSpec.DoubleValue RED_MOON_HORDE = times("horde", "붉은 달에 몰려오는 좀비 수의 배율. 사람마다 물결은 12, 16, 20마리다.",
            "Red moon horde size multiplier. Waves are 12, 16 and 20 zombies per player.", 0, 5);
    public static final ForgeConfigSpec.IntValue RED_MOON_MOST = BUILDER
            .comment("붉은 달의 좀비가 한꺼번에 있을 수 있는 수. 느리면 줄인다. / Most red moon zombies alive at once. Lower it if the game lags.").defineInRange("mostAtOnce", 48, 1, 200);

    // ---- 숙적 ----

    static {
        BUILDER.pop().push("nemesis");
    }

    public static final ForgeConfigSpec.BooleanValue NEMESIS = BUILDER
            .comment("나를 죽인 좀비가 숙적이 되어 다시 찾아오는가 / Whether the zombie that kills you becomes your nemesis and comes back.").define("enabled", true);

    static {
        BUILDER.pop();
    }

    public static double grade(int grade) {
        return GRADES[grade].get();
    }

    public static ForgeConfigSpec.DoubleValue gradeValue(int grade) {
        return GRADES[grade];
    }

    private static ForgeConfigSpec.DoubleValue times(String name, String text, String english, double least, double most) {
        return BUILDER.comment(text + " / " + english).defineInRange(name, 1.0, least, most);
    }

    private static ForgeConfigSpec.DoubleValue percent(String name, String text, String english, double chance) {
        return BUILDER.comment(text + " / " + english).defineInRange(name, chance, 0, 100);
    }

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    private MythConfig() {
    }
}
