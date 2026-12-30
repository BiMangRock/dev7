package levelzombies.client.dawn;

import levelzombies.ModSounds;
import levelzombies.dawn.DawnPriest;
import levelzombies.dawn.DawnPriest.Tune;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

import javax.annotation.Nullable;
import java.util.Comparator;

/** 싸움의 장면을 따라 곡을 바꾼다. 앞 곡은 서서히 작아지며 겹쳐 넘어간다. */
final class DawnMusic {
    private static final double RANGE = 64;
    /** 효과음이 묻히지 않는 크기 */
    private static final float LOUD = 0.5F;
    private static final float FADE_IN = 0.1F;
    private static final float FADE_OUT = 0.04F;

    private static final class Track extends AbstractTickableSoundInstance {
        private final SoundEvent event;
        private boolean leaving;

        private Track(SoundEvent event) {
            super(event, SoundSource.MUSIC, SoundInstance.createUnseededRandom());
            this.event = event;
            looping = event == ModSounds.DAWN_MUSIC_LAW || event == ModSounds.DAWN_MUSIC_PURGE;
            attenuation = SoundInstance.Attenuation.NONE;
            relative = true;
            volume = 0.01F;
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            volume = leaving ? volume - LOUD * FADE_OUT : Math.min(LOUD, volume + LOUD * FADE_IN);
            if (volume <= 0) stop();
        }
    }

    @Nullable
    private static Track track;

    private DawnMusic() {
    }

    @Nullable
    private static SoundEvent of(Tune tune) {
        return switch (tune) {
            case NONE -> null;
            case OPEN -> ModSounds.DAWN_MUSIC_OPEN;
            case LAW -> ModSounds.DAWN_MUSIC_LAW;
            case UNMASK -> ModSounds.DAWN_MUSIC_UNMASK;
            case PURGE -> ModSounds.DAWN_MUSIC_PURGE;
            case GENESIS -> ModSounds.DAWN_MUSIC_GENESIS;
            case END -> ModSounds.DAWN_MUSIC_END;
        };
    }

    static void tick(LocalPlayer player) {
        Minecraft game = Minecraft.getInstance();
        DawnPriest boss = player.level().getEntitiesOfClass(DawnPriest.class, player.getBoundingBox().inflate(RANGE)).stream().min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
        SoundEvent want = boss == null ? null : of(boss.tune());
        if (want != null && !player.isAlive()) want = ModSounds.DAWN_MUSIC_REST;
        // 신이 떠난 뒤에도, 쓰러져 돌아온 뒤에도 마지막 곡은 끝까지 흐른다.
        if (want == null && track != null && (track.event == ModSounds.DAWN_MUSIC_END || track.event == ModSounds.DAWN_MUSIC_REST)) want = track.event;
        if (track != null) game.getMusicManager().stopPlaying();
        if (want == (track == null ? null : track.event)) {
            if (track != null && !game.getSoundManager().isActive(track) && (want == ModSounds.DAWN_MUSIC_END || want == ModSounds.DAWN_MUSIC_REST) && boss == null) track = null;
            return;
        }
        if (track != null) track.leaving = true;
        track = want == null ? null : new Track(want);
        if (track != null) game.getSoundManager().play(track);
    }

    static void clear() {
        if (track != null) track.leaving = true;
        track = null;
    }
}
