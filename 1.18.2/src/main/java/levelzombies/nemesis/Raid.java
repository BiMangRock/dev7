package levelzombies.nemesis;

import levelzombies.data.Kind;
import levelzombies.data.ZombieData;
import levelzombies.growth.Growth;
import levelzombies.moon.Horde;
import levelzombies.moon.RedMoon;
import levelzombies.net.NemesisNote;
import levelzombies.net.Network;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** 숙적이 부하를 데리고 찾아온 밤. 서버가 꺼지면 다음에 켰을 때 처음부터 다시 온다. */
public final class Raid {
    /** 부하의 등급 */
    private static final int[] GRADES = {1, 0, 2, 1, 3, 3};
    private static final double SIDE = 64, LOST = 90, RING = 22;
    /** 이름을 부르는 때(초)와 다시 부르기까지, 주인을 기다리는 시간 */
    private static final int CALL = 6, LATE = 25, AGAIN = 25, WAIT = 30;

    final Nemeses.Feud feud;
    final Zombie nemesis;
    private final ZombieData data;
    final long day;
    private final List<Zombie> gang = new ArrayList<>();
    private final ServerBossEvent bar = new ServerBossEvent(new TextComponent(""), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
    private int seconds;
    private int nextCall = CALL;
    private boolean called;
    private int missing;

    private Raid(Nemeses.Feud feud, Zombie nemesis, ZombieData data, long day) {
        this.feud = feud;
        this.nemesis = nemesis;
        this.data = data;
        this.day = day;
    }

    /** 나타날 자리가 없으면 null. 조금 뒤에 다시 부르면 된다. */
    @Nullable
    static Raid start(ServerLevel level, ServerPlayer player, Nemeses nemeses, Nemeses.Feud feud) {
        BlockPos place = Horde.findPlace(level, player);
        if (place == null) return null;
        Zombie zombie = Nemeses.find(level.getServer(), feud);
        if (zombie != null && zombie.level != level) {
            nemeses.store(feud, zombie, ZombieData.get(zombie));
            zombie = null;
        }
        if (zombie == null) zombie = nemeses.restore(feud, level, Vec3.atBottomCenterOf(place));
        else if (zombie.distanceToSqr(player) > 34 * 34) move(zombie, Vec3.atBottomCenterOf(place));
        ZombieData data = ZombieData.ready(zombie);
        if (data == null) return null;
        nemeses.catchUp(feud, zombie, data);
        data.grudge.raiding = true;
        Raid raid = new Raid(feud, zombie, data, RedMoon.day(level.getDayTime()));
        raid.muster(level, player);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.RAID_HORN, SoundSource.HOSTILE, 30, 0.6F);
        Network.note(player, NemesisNote.plate(new TranslatableComponent("levelzombies.nemesis.come", feud.foe())));
        raid.show(level, player);
        return raid;
    }

    private static void move(Zombie zombie, Vec3 place) {
        Entity body = zombie.getVehicle() != null ? zombie.getVehicle() : zombie;
        body.teleportTo(place.x, place.y, place.z);
        body.fallDistance = zombie.fallDistance = 0;
    }

    private void muster(ServerLevel level, ServerPlayer player) {
        for (int i = 0; i < Grudge.GANG[data.grudge.stage()]; i++) {
            Zombie one = Growth.summon(level, beside(level, i), nemesis.getYRot(), GRADES[i], 1 + data.grudge.stage(), Kind.NORMAL, MobSpawnType.EVENT);
            if (one == null) continue;
            one.setBaby(false);
            one.setPersistenceRequired();
            ZombieData.get(one).grudge.join(feud.player);
            one.setTarget(player);
            gang.add(one);
        }
        data.grudge.guards = gang.size();
    }

    private Vec3 beside(ServerLevel level, int index) {
        double turn = index * 2.4 + 0.6, far = 2 + index * 0.35;
        BlockPos place = nemesis.blockPosition().offset((int) Math.round(Math.cos(turn) * far), 0, (int) Math.round(Math.sin(turn) * far));
        for (BlockPos spot : new BlockPos[]{place, place.above(), place.below(), level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, place)}) {
            if (Math.abs(spot.getY() - nemesis.getY()) <= 3 && !level.getBlockState(spot.below()).getCollisionShape(level, spot.below()).isEmpty()
                    && level.noCollision(nemesis.getType().getDimensions().makeBoundingBox(Vec3.atBottomCenterOf(spot)))) return Vec3.atBottomCenterOf(spot);
        }
        return nemesis.position();
    }

    public List<Zombie> gang() {
        return gang;
    }

    public boolean dueling() {
        return data.grudge.ring != null;
    }

    /** 왜 끝났는가. GONE은 숙적의 몸이 없어졌다. */
    enum End {GOING, DAWN, AWAY, GONE}

    /** 1초마다 부른다. player는 접속해 있지 않으면 null */
    End tick(ServerLevel level, @Nullable ServerPlayer player, long today, int hour) {
        seconds++;
        if (nemesis.isRemoved() || !nemesis.isAlive()) return End.GONE;
        if (today != day || hour >= RedMoon.DAWN) return End.DAWN;
        if (player == null || !NemesisEvents.isReady(level, player)) return ++missing > WAIT ? End.AWAY : End.GOING;
        missing = 0;
        if (nemesis.distanceToSqr(player) > LOST * LOST) {
            BlockPos place = Horde.findPlace(level, player);
            if (place != null) move(nemesis, Vec3.atBottomCenterOf(place));
        }
        gang.removeIf(one -> !one.isAlive() || one.isRemoved());
        for (Zombie one : gang) {
            if (one.distanceToSqr(player) > LOST * LOST) move(one, nemesis.position());
            Horde.chase(one, List.of(player));
        }
        Horde.chase(nemesis, List.of(player));
        nemesis.setTarget(player);
        data.grudge.guards = gang.size();
        if (!called && seconds % 2 == 0) for (int beat = 0; beat < 2; beat++) drum(level, beat * 5);
        boolean near = nemesis.distanceToSqr(player) < 28 * 28;
        if (seconds >= nextCall && (near || seconds >= LATE) && (!called || !gang.isEmpty())) call(level, player);
        if (called && gang.isEmpty()) duel(player);
        show(level, player);
        return End.GOING;
    }

    private void drum(ServerLevel level, int delay) {
        levelzombies.growth.TickEndQueue.add(delay, () -> level.playSound(null, nemesis, SoundEvents.NOTE_BLOCK_BASEDRUM, SoundSource.HOSTILE, 4, 0.5F));
    }

    /** 이름이 불리면 부하들이 그쪽으로 달려든다. */
    private void call(ServerLevel level, ServerPlayer player) {
        nextCall = seconds + AGAIN;
        if (!called) Network.note(player, NemesisNote.plate(new TranslatableComponent("levelzombies.nemesis.call", feud.name)));
        called = true;
        level.playSound(null, nemesis, SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 3, 0.8F);
        Stage.show(Scene.NEMESIS, player, 3, Moment.CALL.ordinal());
        for (Zombie one : gang) one.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 1));
    }

    /** 둘 둘레에 불의 고리가 생긴다. 멀리 벗어나면 고리가 따라온다. */
    private void duel(ServerPlayer player) {
        Vec3 ring = data.grudge.ring;
        if (ring != null && player.position().distanceToSqr(ring) < RING * RING) return;
        if (ring == null) {
            Network.note(player, NemesisNote.plate(new TranslatableComponent("levelzombies.nemesis.duel")));
            nemesis.playSound(SoundEvents.FIRECHARGE_USE, 2, 0.6F);
        }
        data.grudge.ring = ring == null && nemesis.distanceToSqr(player) < 12 * 12 ? nemesis.position().lerp(player.position(), 0.5) : player.position();
        data.grudge.dirty = true;
    }

    private void show(ServerLevel level, ServerPlayer owner) {
        Component who = new TranslatableComponent("levelzombies.nemesis.bar", feud.foe(), feud.name);
        bar.setName(gang.isEmpty() ? who : new TranslatableComponent("levelzombies.nemesis.bar.gang", who, gang.size()));
        update();
        for (ServerPlayer player : level.players()) {
            if (player == owner || player.distanceToSqr(nemesis) <= SIDE * SIDE) bar.addPlayer(player);
            else bar.removePlayer(player);
        }
    }

    void update() {
        bar.setProgress(Math.max(0, Math.min(1, nemesis.getHealth() / nemesis.getMaxHealth())));
    }

    /** 부하는 연기만 남기고 흩어진다. 숙적은 그대로 둔다. */
    void close() {
        bar.removeAllPlayers();
        data.grudge.raiding = false;
        data.grudge.guards = 0;
        data.grudge.ring = null;
        data.grudge.dirty = true;
        gang.forEach(Raid::scatter);
        gang.clear();
    }

    static void scatter(Zombie zombie) {
        if (zombie.isRemoved()) return;
        if (zombie.level instanceof ServerLevel level) level.sendParticles(ParticleTypes.LARGE_SMOKE, zombie.getX(), zombie.getY(0.5), zombie.getZ(), 12, 0.3, 0.6, 0.3, 0.02);
        zombie.discard();
    }

    UUID player() {
        return feud.player;
    }

    Component news(End end) {
        return new TranslatableComponent(end == End.DAWN ? "levelzombies.nemesis.dawn" : "levelzombies.nemesis.away", feud.foe()).withStyle(ChatFormatting.GRAY);
    }
}
