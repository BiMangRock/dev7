package levelzombies.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import levelzombies.LevelZombies;
import levelzombies.ModSounds;
import levelzombies.ability.MythicAbilities;
import levelzombies.data.ZombieData;
import levelzombies.growth.Growth;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraftforge.event.entity.PlaySoundAtEntityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static levelzombies.gametest.HighTests.dummy;
import static levelzombies.gametest.ZombieTests.FLOOR;
import static levelzombies.gametest.ZombieTests.check;
import static levelzombies.gametest.ZombieTests.give;
import static levelzombies.gametest.ZombieTests.plain;

/** 소리 파일과, 성장과 스킬에서 나는 소리. 들린 소리를 세므로 하나씩 따로 돌린다. */
@GameTestHolder(LevelZombies.ID)
@PrefixGameTestTemplate(false)
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public class SoundTests {
    private static final String ASSETS = "/assets/levelzombies/";
    private static final List<SoundEvent> HEARD = new ArrayList<>();

    @SubscribeEvent
    public static void onSound(PlaySoundAtEntityEvent event) {
        if (event.getSound().getLocation().getNamespace().equals(LevelZombies.ID)) HEARD.add(event.getSound());
    }

    private static JsonObject json(String path) throws IOException {
        try (InputStream file = LevelZombies.class.getResourceAsStream(ASSETS + path)) {
            return JsonParser.parseReader(new InputStreamReader(file, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    @GameTest(template = FLOOR)
    public static void everySoundHasFileAndSubtitle(GameTestHelper helper) throws IOException {
        JsonObject sounds = json("sounds.json");
        JsonObject korean = json("lang/ko_kr.json");
        JsonObject english = json("lang/en_us.json");
        int count = 0;
        for (SoundEvent sound : ForgeRegistries.SOUND_EVENTS) {
            if (!sound.getLocation().getNamespace().equals(LevelZombies.ID)) continue;
            String name = sound.getLocation().getPath();
            count++;
            check(sounds.has(name), "sounds.json에 있음: " + name);
            check(LevelZombies.class.getResource(ASSETS + "sounds/" + name + ".ogg") != null, "파일이 있음: " + name);
            String subtitle = sounds.getAsJsonObject(name).get("subtitle").getAsString();
            check(korean.has(subtitle) && english.has(subtitle), "자막이 있음: " + name);
        }
        check(count == sounds.size(), "sounds.json의 소리가 모두 등록됨: " + count);
        helper.succeed();
    }

    /** 한꺼번에 여러 번 레벨업해도 소리는 가장 특별한 것 하나만 난다. */
    @GameTest(template = FLOOR, batch = "sound_growth")
    public static void growthPlaysOneSound(GameTestHelper helper) {
        Zombie zombie = plain(helper, 0);
        ZombieData data = ZombieData.get(zombie);
        HEARD.clear();
        Growth.levelUp(zombie, data);
        helper.runAfterDelay(2, () -> {
            check(HEARD.equals(List.of(ModSounds.LEVELUP_A)), "레벨업 소리 하나: " + HEARD);
            HEARD.clear();
            while (data.level() < 5) Growth.levelUp(zombie, data);
        });
        helper.runAfterDelay(4, () -> {
            check(HEARD.equals(List.of(ModSounds.PROMOTE)), "승급 소리 하나: " + HEARD);
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "sound_hades")
    public static void hadesSoundStartsWhenFalling(GameTestHelper helper) {
        Zombie zombie = plain(helper, 0);
        give(zombie, MythicAbilities.HADES, 1);
        HEARD.clear();
        zombie.hurt(DamageSource.playerAttack(helper.makeMockPlayer()), 1000);
        check(HEARD.equals(List.of(ModSounds.HADES)), "쓰러질 때 부활 소리: " + HEARD);
        helper.succeed();
    }

    @GameTest(template = FLOOR, batch = "sound_zeus")
    public static void zeusWarnsBeforeStriking(GameTestHelper helper) {
        Zombie zombie = plain(helper, 0);
        ZombieData.get(zombie).makeMinion(null, 0);
        LivingEntity golem = dummy(helper, EntityType.IRON_GOLEM, new BlockPos(1, 2, 1));
        give(zombie, MythicAbilities.ZEUS, 1);
        HEARD.clear();
        for (int i = 0; i < 5; i++) {
            golem.invulnerableTime = 0;
            zombie.doHurtTarget(golem);
        }
        helper.runAfterDelay(15, () -> check(HEARD.equals(List.of(ModSounds.WARN_ZEUS)), "경고음 먼저: " + HEARD));
        helper.runAfterDelay(26, () -> {
            check(HEARD.equals(List.of(ModSounds.WARN_ZEUS, ModSounds.ZEUS)), "그다음 번개: " + HEARD);
            helper.succeed();
        });
    }
}
