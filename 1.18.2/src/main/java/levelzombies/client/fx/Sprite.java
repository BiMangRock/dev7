package levelzombies.client.fx;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import levelzombies.LevelZombies;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** 이펙트 그림. 여러 프레임이 가로로 이어져 있다. */
public record Sprite(ResourceLocation texture, int width, int height, int frames) {
    private static final String LIST = "/assets/levelzombies/fx/sprites.json";
    private static final Map<String, Sprite> ALL = load();

    public static Sprite of(String name) {
        Sprite sprite = ALL.get(name);
        if (sprite == null) throw new IllegalArgumentException("없는 이펙트 그림: " + name);
        return sprite;
    }

    /** {"이름": [프레임의 가로, 세로, 프레임 수]} */
    private static Map<String, Sprite> load() {
        Map<String, Sprite> all = new HashMap<>();
        try (Reader reader = new InputStreamReader(Sprite.class.getResourceAsStream(LIST), StandardCharsets.UTF_8)) {
            JsonObject list = JsonParser.parseReader(reader).getAsJsonObject();
            for (Map.Entry<String, JsonElement> entry : list.entrySet()) {
                JsonArray size = entry.getValue().getAsJsonArray();
                all.put(entry.getKey(), new Sprite(LevelZombies.id("textures/fx/" + entry.getKey() + ".png"),
                        size.get(0).getAsInt(), size.get(1).getAsInt(), size.get(2).getAsInt()));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return all;
    }
}
