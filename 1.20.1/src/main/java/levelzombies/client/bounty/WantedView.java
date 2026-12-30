package levelzombies.client.bounty;

import com.mojang.math.Axis;
import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Vector3f;
import levelzombies.LevelZombies;
import levelzombies.ModSounds;
import levelzombies.bounty.Rank;
import levelzombies.client.ClientZombies;
import levelzombies.client.mob.Models;
import levelzombies.net.ZombieSync;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;

/** 수배 등급마다 몸에 보이는 것: 흉악범의 붉은 기운, 재앙의 하늘 기둥, 전설의 왕관과 음악 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public final class WantedView {
    private static final String CROWN = "bounty_crown";
    private static final int BEAM_HEIGHT = 256;
    private static final double MUSIC = 40;
    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(1, 0.12F, 0.08F), 1.1F);
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1, 0.78F, 0.2F), 0.9F);

    private record Seen(LivingEntity zombie, ZombieSync info) {
    }

    private static List<Seen> seen = List.of();
    @Nullable
    private static Track track;

    private WantedView() {
    }

    private static Rank rank(ZombieSync info) {
        return info.badge().rank();
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft game = Minecraft.getInstance();
        LocalPlayer player = game.player;
        if (player == null || game.level == null) {
            seen = List.of();
            track = null;
            return;
        }
        if (game.isPaused()) return;
        if (player.tickCount % 5 == 0) {
            List<Seen> found = new ArrayList<>();
            for (ZombieSync info : ClientZombies.all()) {
                if (rank(info).ordinal() < Rank.OUTLAW.ordinal() || info.entityId() < 0) continue;
                if (game.level.getEntity(info.entityId()) instanceof Zombie zombie && zombie.isAlive()) found.add(new Seen(zombie, info));
            }
            seen = found;
        }
        for (Seen one : seen) aura(one, player);
        music(player);
    }

    private static void aura(Seen one, LocalPlayer player) {
        LivingEntity zombie = one.zombie;
        if (!zombie.isAlive() || zombie.distanceToSqr(player) > 40 * 40 || ClientZombies.isHidden(zombie) || zombie.isInvisible()) return;
        int count = rank(one.info).ordinal() - 1;
        for (int i = 0; i < count; i++) {
            if (zombie.getRandom().nextInt(3) != 0) continue;
            double turn = zombie.getRandom().nextDouble() * Math.PI * 2, out = zombie.getBbWidth() * (0.55 + zombie.getRandom().nextDouble() * 0.35) * one.info.bodyScale();
            boolean gold = rank(one.info) == Rank.LEGEND && zombie.getRandom().nextBoolean();
            zombie.level().addParticle(gold ? GOLD : RED, zombie.getX() + Math.sin(turn) * out, zombie.getY() + zombie.getRandom().nextDouble() * zombie.getBbHeight() * one.info.bodyScale(),
                    zombie.getZ() + Math.cos(turn) * out, 0, 0.04, 0);
        }
    }

    // ---- 하늘 기둥 ----

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || seen.isEmpty()) return;
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        Vec3 eye = event.getCamera().getPosition();
        float partial = event.getPartialTick();
        boolean any = false;
        for (Seen one : seen) {
            LivingEntity zombie = one.zombie;
            if (rank(one.info).ordinal() < Rank.DISASTER.ordinal() || !zombie.isAlive() || ClientZombies.isHidden(zombie) || !zombie.level().canSeeSky(zombie.blockPosition().above(2))) continue;
            any = true;
            PoseStack pose = event.getPoseStack();
            pose.pushPose();
            pose.translate(Mth.lerp(partial, zombie.xOld, zombie.getX()) - eye.x - 0.5, Mth.lerp(partial, zombie.yOld, zombie.getY()) + zombie.getBbHeight() * one.info.bodyScale() + 1.6 - eye.y,
                    Mth.lerp(partial, zombie.zOld, zombie.getZ()) - eye.z - 0.5);
            float[] color = rank(one.info) == Rank.LEGEND ? new float[]{1, 0.62F, 0.15F} : new float[]{1, 0.14F, 0.1F};
            BeaconRenderer.renderBeaconBeam(pose, buffers, BeaconRenderer.BEAM_LOCATION, partial, 1, zombie.level().getGameTime(), 0, BEAM_HEIGHT, color, 0.12F, 0.2F);
            pose.popPose();
        }
        if (any) buffers.endBatch();
    }

    // ---- 왕관 ----

    /** 머리 위에 떠서 천천히 돈다. 투구나 뿔과 겹치지 않는다. */
    @SubscribeEvent
    public static void onLiving(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity entity = event.getEntity();
        if (!(entity instanceof Zombie) || entity.getId() < 0) return;
        ZombieSync info = ClientZombies.get(entity);
        if (info == null || rank(info) != Rank.LEGEND || !entity.isAlive() || entity.isInvisible() || ClientZombies.isHidden(entity)) return;
        double time = (entity.tickCount + event.getPartialTick()) / 20.0;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(0, (entity.getBbHeight() + 0.14) * info.bodyScale() + Math.sin(time * 2) * 0.04, 0);
        pose.mulPose(Axis.YP.rotationDegrees((float) (time * 40 % 360)));
        Models.get(CROWN).reset();
        Models.render(CROWN, pose, event.getMultiBufferSource(), event.getPackedLight());
        pose.popPose();
    }

    // ---- 음악 ----

    private static final class Track extends AbstractTickableSoundInstance {
        private boolean leaving;

        private Track() {
            super(ModSounds.BOUNTY_LEGEND, SoundSource.MUSIC, SoundInstance.createUnseededRandom());
            looping = true;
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
            volume = leaving ? volume - 0.02F : Math.min(0.5F, volume + 0.02F);
            if (volume <= 0) stop();
        }
    }

    private static void music(LocalPlayer player) {
        boolean near = player.isAlive() && seen.stream().anyMatch(one -> rank(one.info) == Rank.LEGEND && one.zombie.isAlive() && one.zombie.distanceToSqr(player) < MUSIC * MUSIC);
        if (near) Minecraft.getInstance().getMusicManager().stopPlaying();
        if (near == (track != null)) return;
        if (near) {
            track = new Track();
            Minecraft.getInstance().getSoundManager().play(track);
        } else {
            track.leaving = true;
            track = null;
        }
    }
}
