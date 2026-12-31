package levelzombies.client.nemesis;

import levelzombies.client.fx.SkinPixels;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 보통 깃발에 그린 이름의 주인의 얼굴. 스킨을 받지 못했으면 기본 얼굴이다. */
final class Faces {
    private static final int[] PLAIN = plain();
    /** 스킨은 접속하고 조금 뒤에 온다. 그림을 다시 읽어 볼 사이(밀리초) */
    private static final long AGAIN = 5000;

    private record Face(int[] pixels, String skin, long at) {
    }

    private static final Map<UUID, Face> KNOWN = new HashMap<>();

    private Faces() {
    }

    private static int[] plain() {
        String[] rows = {"hhhhhhhh", "hhhhhhhh", "hssssssh", "ssssssss", "swbssbws", "sssnnsss", "ssmmmmss", "ssmmmmss"};
        int[] face = new int[64];
        for (int i = 0; i < 64; i++) {
            face[i] = switch (rows[i / 8].charAt(i % 8)) {
                case 'h' -> 0x3A2618;
                case 'w' -> 0xFFFFFF;
                case 'b' -> 0x3A50B0;
                case 'n' -> 0xA87454;
                case 'm' -> 0x7C4A3A;
                default -> 0xC08A68;
            };
        }
        return face;
    }

    static int[] of(@Nullable UUID owner) {
        if (owner == null || Minecraft.getInstance().getConnection() == null) return PLAIN;
        Face known = KNOWN.get(owner);
        long now = System.currentTimeMillis();
        if (known != null && now - known.at < AGAIN) return known.pixels;
        PlayerInfo info = Minecraft.getInstance().getConnection().getPlayerInfo(owner);
        String skin = info == null ? "" : info.getSkinLocation().toString();
        int[] pixels = known != null && (info == null || known.skin.equals(skin)) ? known.pixels : null;
        if (pixels == null && info != null) pixels = SkinPixels.face(info.getSkinLocation());
        KNOWN.put(owner, new Face(pixels == null ? PLAIN : pixels, pixels == null ? "" : skin, now));
        return KNOWN.get(owner).pixels;
    }

    static void clear() {
        KNOWN.clear();
    }
}
