package levelzombies.client;

import java.io.InputStream;
import com.mojang.blaze3d.platform.NativeImage;
import levelzombies.LevelZombies;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.RandomSource;

/** 몹의 원래 그림을 돌 그림으로 바꾼다. 몹마다 따로 그리지 않고, 밝기만 남겨 돌색을 입힌 뒤 금과 이끼를 얹는다. */
final class StoneSkins {
    private static final int[] ROCK = {0x2E3234, 0x474C4C, 0x636966, 0x82887F, 0xA3A89C, 0xC6C9BA, 0xE2E3D4};
    private static final int[] MOSS = {0x2E4420, 0x48682C, 0x6C8E3C, 0x8AA84A};
    private static final double[] JITTER = {-0.4, 0, 0, 0, 0.35};
    private static final ResourceLocation PLAIN = new ResourceLocation("textures/block/stone.png");
    private static final Map<ResourceLocation, ResourceLocation[]> MADE = new HashMap<>();

    private StoneSkins() {
    }

    /** @param look 0은 돌, 1은 금 간 돌, 2는 이끼 낀 돌 */
    static ResourceLocation of(ResourceLocation original, int look) {
        return MADE.computeIfAbsent(original, StoneSkins::make)[look];
    }

    /** 리소스를 다시 읽으면 새로 만든다. */
    static void clear() {
        for (ResourceLocation[] skins : MADE.values()) {
            for (ResourceLocation skin : skins) if (skin != PLAIN) Minecraft.getInstance().getTextureManager().release(skin);
        }
        MADE.clear();
    }

    private static ResourceLocation[] make(ResourceLocation original) {
        try (InputStream file = Minecraft.getInstance().getResourceManager().open(original); NativeImage image = NativeImage.read(file)) {
            ResourceLocation[] skins = new ResourceLocation[3];
            for (int look = 0; look < 3; look++) {
                skins[look] = LevelZombies.id("stone_skin/" + look + "/" + original.getNamespace() + "/" + original.getPath());
                Minecraft.getInstance().getTextureManager().register(skins[look], new DynamicTexture(paint(image, look)));
            }
            return skins;
        } catch (IOException | RuntimeException e) {
            // 파일이 아닌 그림(플레이어 스킨 등)은 그냥 돌로 덮는다.
            return new ResourceLocation[]{PLAIN, PLAIN, PLAIN};
        }
    }

    private static NativeImage paint(NativeImage image, int look) {
        int width = image.getWidth(), height = image.getHeight(), count = width * height;
        // 세 장의 금이 같은 자리에 나게 한다.
        RandomSource random = RandomSource.create(7);
        double[] light = new double[count];
        boolean[] solid = new boolean[count];
        double[] sorted = new double[count];
        int seen = 0;
        for (int i = 0; i < count; i++) {
            int color = image.getPixelRGBA(i % width, i / width);
            solid[i] = (color >>> 24) > 127;
            // NativeImage의 색은 파랑, 초록, 빨강 순서다.
            light[i] = ((color & 255) * 0.35 + (color >> 8 & 255) * 0.5 + (color >> 16 & 255) * 0.15) / 255;
            if (solid[i]) sorted[seen++] = light[i];
        }
        Arrays.sort(sorted, 0, seen);
        double low = seen == 0 ? 0 : sorted[seen / 20];
        double high = Math.max(low + 0.05, seen == 0 ? 1 : sorted[seen - 1 - seen / 20]);
        boolean[] crack = new boolean[count];
        for (int n = seen / 150; n > 0; n--) {
            int x = random.nextInt(width), y = random.nextInt(height), way = random.nextBoolean() ? 1 : -1;
            boolean down = random.nextBoolean();
            for (int k = 3 + random.nextInt(9); k > 0; k--) {
                if (x >= 0 && y < height && x < width) crack[y * width + x] = true;
                if (random.nextFloat() < 0.45F) down = !down;
                if (down) y++;
                else x += way;
            }
        }
        double[] patch = new double[(width / 4 + 1) * (height / 4 + 1)];
        for (int i = 0; i < patch.length; i++) patch[i] = random.nextDouble();
        NativeImage made = new NativeImage(width, height, true);
        for (int i = 0; i < count; i++) {
            int x = i % width, y = i / width;
            double jitter = JITTER[random.nextInt(5)], moss = random.nextDouble(), shade = random.nextDouble();
            if (!solid[i]) continue;
            double level = Mth.clamp((light[i] - low) / (high - low), 0, 1);
            int color = pick(ROCK, 1.3 + Math.pow(level, 0.9) * 2.9 + jitter - (look == 2 ? 0.4 : 0));
            if (look > 0 && crack[i]) color = 0x202324;
            else if (look > 0 && y > 0 && crack[i - width]) color = ROCK[4];
            double spot = patch[(y / 4) * (width / 4 + 1) + x / 4];
            if (look == 2 && moss < (spot > 0.66 ? 0.86 : 0.05)) color = pick(MOSS, 0.4 + level * 1.6 + shade * 0.9);
            else if (look == 1 && spot > 0.95 && moss < 0.5) color = MOSS[1];
            made.setPixelRGBA(x, y, 0xFF000000 | (color & 255) << 16 | color & 0xFF00 | color >> 16 & 255);
        }
        return made;
    }

    private static int pick(int[] colors, double at) {
        return colors[Mth.clamp((int) at, 0, colors.length - 1)];
    }
}
