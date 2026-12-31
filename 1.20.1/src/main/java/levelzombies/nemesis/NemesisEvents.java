package levelzombies.nemesis;

import levelzombies.Harm;
import levelzombies.LevelZombies;
import levelzombies.ability.CrowdControl;
import levelzombies.ability.Minions;
import levelzombies.ability.Sides;
import levelzombies.bounty.BountyEvents;
import levelzombies.data.ZombieData;
import levelzombies.growth.BossParty;
import levelzombies.growth.Deeds;
import levelzombies.growth.TickEndQueue;
import levelzombies.moon.RedMoon;
import levelzombies.myth.MythConfig;
import levelzombies.myth.MythItems;
import levelzombies.net.NemesisNote;
import levelzombies.net.NemesisSync;
import levelzombies.net.Network;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.EntityMobGriefingEvent;
import net.minecraftforge.event.entity.living.LivingConversionEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** 나를 죽인 좀비가 이름을 기억하고, 자라서, 부하를 데리고 다시 찾아온다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class NemesisEvents {
    /** 편지가 오는 때, 쳐들어오는 때, 이때까지 못 오면 미룬다. */
    static final int LETTER = 11000, COME = 13500, TOO_LATE = 20000;
    private static final double BOSS = 64, HELP = 48;
    private static final float GUARDED = 0.5F, OPEN = 1.5F;
    /** 내려치기: 붉은 줄이 보이는 시간, 칼이 박혀 있는 시간, 다시 하기까지(틱) */
    static final int SLAM_READY = 24, STUCK = 28, SLAM_EVERY = 110;
    private static final double SLAM_FROM = 5.5, SLAM_LONG = 7, SLAM_WIDE = 0.9;

    private static final Map<UUID, Raid> RAIDS = new HashMap<>();

    private NemesisEvents() {
    }

    @Nullable
    public static Raid raid(UUID player) {
        return RAIDS.get(player);
    }

    // ---- 날짜 ----

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        if (level.getGameTime() % 4 == 0) RAIDS.values().forEach(Raid::update);
        if (level.getGameTime() % 20 == 7) onSecond(level, level.getServer().getPlayerList().getPlayers().stream().filter(player -> !(player instanceof FakePlayer)).toList());
    }

    /** 싸울 수 있는 때인가. 다른 세계에 있거나 구경하는 중이면 오지 않는다. */
    static boolean isReady(ServerLevel level, ServerPlayer player) {
        return player.level() == level && player.isAlive() && !player.isSpectator() && !player.isCreative();
    }

    private static boolean isBusy(ServerLevel level, ServerPlayer player) {
        return !level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(BOSS), one -> one.isAlive() && BossParty.counts(one)).isEmpty();
    }

    public static void onSecond(ServerLevel level, List<ServerPlayer> players) {
        MinecraftServer server = level.getServer();
        Nemeses nemeses = Nemeses.get(server);
        long today = Nemeses.today(server);
        int hour = (int) Math.floorMod(level.getDayTime(), (long) RedMoon.DAY);
        boolean allowed = level.getDifficulty() != Difficulty.PEACEFUL && MythConfig.NEMESIS.get();
        for (Raid raid : List.copyOf(RAIDS.values())) {
            ServerPlayer player = players.stream().filter(one -> one.getUUID().equals(raid.player())).findFirst().orElse(null);
            Raid.End end = allowed ? raid.tick(level, player, today, hour) : Raid.End.AWAY;
            if (end != Raid.End.GOING) finish(nemeses, raid, player, end, today);
        }
        if (!allowed) return;
        for (Nemeses.Feud feud : nemeses.all()) {
            if (RAIDS.containsKey(feud.player)) continue;
            nemeses.grow(feud, today);
            if (feud.stored) nemeses.wake(feud, server, players);
            ServerPlayer player = players.stream().filter(one -> one.getUUID().equals(feud.player)).findFirst().orElse(null);
            plan(level, nemeses, feud, player, today, hour);
        }
    }

    /** 편지를 받지 못했으면 쳐들어오지 않는다. 못 온 밤은 다음 밤으로 미룬다. */
    private static void plan(ServerLevel level, Nemeses nemeses, Nemeses.Feud feud, @Nullable ServerPlayer player, long today, int hour) {
        if (!feud.lettered && today >= feud.due || feud.lettered && (today > feud.due || today == feud.due && hour >= TOO_LATE)) nemeses.put(feud, today + 1, false);
        // 붉은 달이 뜨는 밤에는 오지 않는다.
        while (!feud.lettered && RedMoon.get(level.getServer()).isComing(feud.due)) nemeses.put(feud, feud.due + 1, false);
        // 시계를 되돌렸으면 너무 멀어진 날을 당긴다.
        if (feud.due > today + 8) nemeses.put(feud, today + 2, false);
        if (player == null || !player.isAlive() || player.level() != level) return;
        if (!feud.lettered && today == feud.due - 1 && hour >= LETTER) {
            nemeses.put(feud, feud.due, true);
            letter(level, player, feud);
        }
        if (feud.lettered && today == feud.due && hour >= COME && hour < TOO_LATE && isReady(level, player) && !isBusy(level, player) && !RedMoon.get(level.getServer()).isUp()) begin(level, nemeses, feud, player);
    }

    static void letter(ServerLevel level, ServerPlayer player, Nemeses.Feud feud) {
        Network.note(player, NemesisNote.letter(player.getGameProfile().getName(), feud.foe()));
        Nemeses.tell(player, Component.translatable("levelzombies.nemesis.letter", feud.foe()), ChatFormatting.RED);
        Stage.show(Scene.NEMESIS, player, 0, Moment.CROW.ordinal());
        level.playSound(null, player.getX(), player.getY() + 3, player.getZ(), SoundEvents.PARROT_IMITATE_PHANTOM, SoundSource.HOSTILE, 1.5F, 0.6F);
    }

    static boolean begin(ServerLevel level, Nemeses nemeses, Nemeses.Feud feud, ServerPlayer player) {
        if (RAIDS.containsKey(feud.player)) return false;
        Raid raid = Raid.start(level, player, nemeses, feud);
        if (raid == null) return false;
        RAIDS.put(feud.player, raid);
        return true;
    }

    /** 끝내 이기지 못하고 물러난다. */
    private static void finish(Nemeses nemeses, Raid raid, @Nullable ServerPlayer player, Raid.End end, long today) {
        RAIDS.remove(raid.player());
        raid.close();
        if (nemeses.of(raid.player()) != raid.feud) return;
        if (end == Raid.End.AWAY) nemeses.put(raid.feud, today + 1, false);
        else nemeses.rest(raid.feud, today);
        if (end != Raid.End.GONE) nemeses.store(raid.feud, raid.nemesis, ZombieData.get(raid.nemesis));
        if (player != null && end != Raid.End.GONE) player.displayClientMessage(raid.news(end), false);
    }

    // ---- 이름을 기억하기 ----

    /** 마지막으로 때린 좀비. 소환수가 죽였으면 부른 좀비, 부하가 죽였으면 숙적이다. */
    @Nullable
    private static Zombie killerOf(ServerPlayer player, DamageSource source) {
        Zombie zombie = source.getEntity() instanceof Zombie one ? one : player.getLastHurtByMob() instanceof Zombie last ? last : null;
        ZombieData data = ZombieData.ready(zombie);
        if (data != null && data.isMinion()) {
            zombie = Minions.ownerOf(zombie, data);
            data = ZombieData.ready(zombie);
        }
        return data == null || !zombie.isAlive() ? null : zombie;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlayerDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !(player instanceof FakePlayer)) fall(player, killerOf(player, event.getSource()));
    }

    static void fall(ServerPlayer player, @Nullable Zombie killer) {
        MinecraftServer server = player.getServer();
        Nemeses nemeses = Nemeses.get(server);
        long today = Nemeses.today(server);
        Nemeses.Feud feud = nemeses.of(player.getUUID());
        ZombieData data = ZombieData.ready(killer);
        if (feud != null) {
            Raid raid = RAIDS.remove(player.getUUID());
            boolean own = data != null && (nemeses.of(killer, data) == feud || player.getUUID().equals(data.grudge.gang()));
            if (!own && raid == null) return;
            if (own) {
                nemeses.triumph(feud, raid != null, today);
                Nemeses.tell(player, Component.translatable(feud.stage == Grudge.LAST ? "levelzombies.nemesis.king" : "levelzombies.nemesis.again", feud.foe()), ChatFormatting.RED);
            } else {
                nemeses.rest(feud, today);
            }
            if (raid == null) return;
            raid.close();
            // 삼키는 장면이 끝난 뒤에 물러난다.
            TickEndQueue.add(50, () -> {
                ZombieData body = ZombieData.ready(raid.nemesis);
                if (raid.nemesis.isRemoved() || !raid.nemesis.isAlive() || nemeses.of(raid.nemesis, body) != feud) return;
                nemeses.catchUp(feud, raid.nemesis, body);
                nemeses.store(feud, raid.nemesis, body);
            });
            return;
        }
        if (data == null || !MythConfig.NEMESIS.get() || data.isRewardless() || data.decoy() > 0 || data.captain() > 0 || data.kind() != data.kind().inCrew() || data.grudge.isNemesis() || data.grudge.gang() != null || !ZombieData.isTarget(killer)) return;
        Nemeses.Feud made = nemeses.remember(player, killer, data);
        Nemeses.tell(player, Component.translatable("levelzombies.nemesis.remember", made.foe()), ChatFormatting.RED);
        Network.note(player, NemesisNote.plate(Component.translatable("levelzombies.nemesis.remember", made.foe())));
        Stage.show(Scene.NEMESIS, killer, player, 0, Moment.BIRTH.ordinal(), List.of());
    }

    // ---- 몸 ----

    /** 불러오지 못해 남겨진 옛 몸과, 끝난 습격의 부하는 나타나지 않는다. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Zombie zombie)) return;
        ZombieData data = ZombieData.ready(zombie);
        if (data == null) return;
        if (data.grudge.gang() != null && !RAIDS.containsKey(data.grudge.gang())) event.setCanceled(true);
        if (!data.grudge.isNemesis()) return;
        Nemeses.Feud feud = Nemeses.get(level.getServer()).of(data.grudge.owner());
        if (feud != null && feud.token != data.grudge.token()) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Zombie zombie) || !(zombie.level() instanceof ServerLevel level) || !zombie.isAlive()) return;
        ZombieData data = ZombieData.ready(zombie);
        if (data == null) return;
        Grudge grudge = data.grudge;
        if (grudge.dirty || data.fellows.dirty) {
            grudge.dirty = data.fellows.dirty = false;
            Network.nemesis(zombie, data);
        }
        if (grudge.gang() != null && zombie.tickCount % 20 == 3 && !RAIDS.containsKey(grudge.gang())) {
            Raid.scatter(zombie);
            return;
        }
        if (!grudge.isNemesis()) return;
        slam(level, zombie, data);
        if (zombie.tickCount % 20 != 3) return;
        Nemeses nemeses = Nemeses.get(level.getServer());
        Nemeses.Feud feud = nemeses.of(zombie, data);
        if (feud == null) {
            // 원수가 이미 없어졌으면 이름을 잊고 보통 좀비로 돌아간다.
            grudge.clear();
            levelzombies.growth.ZombieStats.refresh(zombie, data);
            return;
        }
        if (!grudge.raiding) nemeses.settle(feud, zombie);
        nemeses.catchUp(feud, zombie, data);
        if (zombie.tickCount % 200 == 3) nemeses.write(feud, zombie);
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        ZombieData data = ZombieData.ready(event.getTarget());
        if (data == null || !(event.getEntity() instanceof ServerPlayer player)) return;
        NemesisSync sync = NemesisSync.of((Zombie) event.getTarget(), data);
        if (!sync.isEmpty()) Network.nemesis(player, sync);
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Zombie zombie)) return;
        ZombieData data = ZombieData.ready(zombie);
        if (data == null || !data.grudge.isNemesis()) return;
        Nemeses nemeses = Nemeses.get(level.getServer());
        Nemeses.Feud feud = nemeses.of(zombie, data);
        if (feud == null || !zombie.isAlive()) return;
        Entity.RemovalReason reason = zombie.getRemovalReason();
        if (reason != null && reason.shouldDestroy()) nemeses.lose(feud, zombie);
        else nemeses.write(feud, zombie);
    }

    /** 물에 빠져 변해도 숙적은 숙적이다. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onConvert(LivingConversionEvent.Post event) {
        if (!(event.getOutcome() instanceof Zombie zombie) || !(zombie.level() instanceof ServerLevel level)) return;
        ZombieData data = ZombieData.ready(zombie);
        if (data == null || !data.grudge.isNemesis()) return;
        Nemeses nemeses = Nemeses.get(level.getServer());
        Nemeses.Feud feud = nemeses.of(data.grudge.owner());
        if (feud == null || !feud.zombie.equals(event.getEntity().getUUID())) return;
        feud.zombie = zombie.getUUID();
        nemeses.settle(feud, zombie);
        zombie.setPersistenceRequired();
    }

    /** 숙적과 부하는 습격하는 동안 블록을 부수지 않는다. */
    @SubscribeEvent
    public static void onGrief(EntityMobGriefingEvent event) {
        ZombieData data = ZombieData.ready(event.getEntity());
        if (data != null && (data.grudge.raiding || data.grudge.gang() != null)) event.setResult(Event.Result.DENY);
    }

    // ---- 싸움 ----

    /** 부하가 살아 있으면 덜 다치고, 칼이 박힌 틈에는 더 다친다. 맞은 공격은 기억해 둔다. */
    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void onDamage(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        ZombieData data = victim.level().isClientSide ? null : ZombieData.ready(victim);
        if (data == null || event.getAmount() <= 0) return;
        DamageSource source = event.getSource();
        if (BountyEvents.hunter(source.getEntity()) != null) data.grudge.hurt(wayOf(source), event.getAmount());
        if (!data.grudge.isNemesis() || Harm.isAbsolute(source)) return;
        if (data.grudge.raiding && data.grudge.guards > 0) event.setAmount(event.getAmount() * GUARDED);
        else if (victim.level().getGameTime() < data.grudge.stuckUntil) event.setAmount(event.getAmount() * OPEN);
    }

    static Lesson wayOf(DamageSource source) {
        if (Harm.isMagic(source) || source.is(DamageTypes.LIGHTNING_BOLT)) return Lesson.MAGIC;
        return source.is(DamageTypeTags.IS_PROJECTILE) ? Lesson.ARROW : Lesson.THORNS;
    }

    /** 부하가 없을 때 붉은 줄을 그은 다음 칼로 내려친다. 칼이 박힌 동안에는 움직이지 못한다. */
    private static void slam(ServerLevel level, Zombie zombie, ZombieData data) {
        Grudge grudge = data.grudge;
        long now = level.getGameTime();
        if (grudge.slamAt > 0) {
            face(zombie, grudge.slamWay);
            if (now < grudge.slamAt) return;
            grudge.slamAt = 0;
            strike(level, zombie, grudge.slamWay);
            grudge.stuckUntil = now + STUCK;
            CrowdControl.hold(zombie, STUCK);
            return;
        }
        if (now < grudge.stuckUntil) {
            face(zombie, grudge.slamWay);
            return;
        }
        if (grudge.stage() == 0 || grudge.guards > 0 || now < grudge.slamAgain || zombie.isNoAi() || zombie.isPassenger() || data.casting != null || data.fallenUntil() > 0 || CrowdControl.isStunned(zombie)) return;
        LivingEntity target = zombie.getTarget();
        if (target == null || !target.isAlive() || zombie.distanceToSqr(target) > SLAM_FROM * SLAM_FROM || Math.abs(target.getY() - zombie.getY()) > 2 || !zombie.hasLineOfSight(target)) return;
        begin(zombie, grudge, target.position());
    }

    static void begin(Zombie zombie, Grudge grudge, Vec3 at) {
        long now = zombie.level().getGameTime();
        Vec3 way = at.subtract(zombie.position()).multiply(1, 0, 1);
        grudge.slamWay = way.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0, zombie.yBodyRot) : way.normalize();
        grudge.slamAt = now + SLAM_READY;
        grudge.slamAgain = now + SLAM_EVERY;
        CrowdControl.hold(zombie, SLAM_READY);
        Vec3 end = zombie.position().add(grudge.slamWay.scale(SLAM_LONG));
        Stage.show(Scene.NEMESIS, zombie, null, SLAM_READY / 20.0, Moment.SLAM_READY.ordinal(), List.of(end));
        zombie.playSound(SoundEvents.RAVAGER_ROAR, 1, 1.3F);
    }

    private static void face(Zombie zombie, Vec3 way) {
        float yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
        zombie.setYRot(yaw);
        zombie.yBodyRot = zombie.yHeadRot = yaw;
    }

    private static void strike(ServerLevel level, Zombie zombie, Vec3 way) {
        Vec3 from = zombie.position(), end = from.add(way.scale(SLAM_LONG));
        Stage.show(Scene.NEMESIS, zombie, null, STUCK / 20.0, Moment.SLAM.ordinal(), List.of(end));
        level.playSound(null, end.x, end.y, end.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.2F, 0.8F);
        level.playSound(null, zombie, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.8F, 0.6F);
        BlockState ground = level.getBlockState(zombie.blockPosition().below());
        if (!ground.isAir()) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), end.x, end.y + 0.2, end.z, 30, 0.6, 0.2, 0.6, 0.1);
        float damage = (float) zombie.getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.5F + 3;
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, zombie.getBoundingBox().inflate(SLAM_LONG), one -> one != zombie && one.isAlive() && !Sides.isAlly(one))) {
            if (victim instanceof Player player && (player.isCreative() || player.isSpectator()) || !inLine(from, way, victim)) continue;
            if (victim.hurt(level.damageSources().mobAttack(zombie), damage)) {
                Vec3 push = way.scale(0.8).add(0, 0.35, 0);
                if (victim instanceof ServerPlayer player) Network.push(player, push);
                else victim.push(push.x, push.y, push.z);
            }
        }
    }

    static boolean inLine(Vec3 from, Vec3 way, LivingEntity victim) {
        Vec3 gap = victim.position().subtract(from);
        double along = gap.x * way.x + gap.z * way.z, side = Math.abs(gap.x * way.z - gap.z * way.x);
        return along > -0.5 && along < SLAM_LONG + victim.getBbWidth() / 2 && side < SLAM_WIDE + victim.getBbWidth() / 2 && Math.abs(gap.y) < 2.5;
    }

    // ---- 복수 ----

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Zombie zombie) || !(zombie.level() instanceof ServerLevel level)) return;
        ZombieData data = ZombieData.ready(zombie);
        if (data == null || !data.grudge.isNemesis()) return;
        Nemeses nemeses = Nemeses.get(level.getServer());
        Nemeses.Feud feud = nemeses.of(zombie, data);
        if (feud == null) return;
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(feud.player);
        Player last = BountyEvents.hunter(event.getSource().getEntity());
        if (owner == null && last != null && last.getUUID().equals(feud.player)) owner = (ServerPlayer) last;
        defeat(level, zombie, data, nemeses, feud, owner, data.bounty.hunters(level.getGameTime()));
    }

    /** 친구가 도와도 된다. 이름의 주인이 때렸거나 곁에 있었으면 복수에 성공한 것이다. */
    static void defeat(ServerLevel level, Zombie zombie, ZombieData data, Nemeses nemeses, Nemeses.Feud feud, @Nullable ServerPlayer owner, java.util.Set<UUID> hunters) {
        nemeses.end(feud);
        Raid raid = RAIDS.remove(feud.player);
        if (raid != null) raid.close();
        if (owner == null) return;
        boolean near = owner.level() == level && owner.isAlive() && owner.distanceToSqr(zombie) <= HELP * HELP;
        if (!hunters.contains(feud.player) && (hunters.isEmpty() || !near)) {
            Nemeses.tell(owner, Component.translatable(hunters.isEmpty() ? "levelzombies.nemesis.lost" : "levelzombies.nemesis.taken", feud.foe()), ChatFormatting.GRAY);
            return;
        }
        Component won = Component.translatable("levelzombies.nemesis.won", feud.foe());
        Nemeses.tell(owner, won, ChatFormatting.GOLD);
        Network.note(owner, NemesisNote.plate(won));
        Stage.show(Scene.NEMESIS, zombie, owner, 0, Moment.WIN.ordinal(), List.of());
        level.playSound(null, zombie, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1, 1);
        Deeds.award(owner, "nemesis");
        for (ItemStack prize : prizes(data, feud)) {
            double turn = level.random.nextDouble() * Math.PI * 2;
            ItemEntity item = new ItemEntity(level, zombie.getX(), zombie.getY(0.6), zombie.getZ(), prize, Math.sin(turn) * 0.12, 0.4, Math.cos(turn) * 0.12);
            item.setTarget(feud.player);
            item.setPickUpDelay(24);
            item.setInvulnerable(true);
            item.setUnlimitedLifetime();
            level.addFreshEntity(item);
        }
    }

    static List<ItemStack> prizes(ZombieData data, Nemeses.Feud feud) {
        int stage = data.grudge.stage();
        List<ItemStack> prizes = new ArrayList<>();
        // 지금 있는 복수 큐브 하나는 현상금과 함께 나온다.
        if (Grudge.CUBES[stage] > 0) prizes.add(new ItemStack(MythItems.CUBE.get(), Grudge.CUBES[stage]));
        if (stage >= 1) prizes.add(NemesisToken.of(feud.alias, data.grudge.lessons()));
        if (stage >= 2) prizes.add(NemesisFlag.of(data.grudge.flag(), feud.player, feud.name, feud.alias));
        if (stage >= Grudge.LAST) prizes.add(new ItemStack(NemesisItems.CROWN.get()));
        return prizes;
    }

    // ---- 잠과 드나들기 ----

    /** 쳐들어오는 밤에는 그 사람만 잘 수 없다. */
    @SubscribeEvent
    public static void onSleep(PlayerSleepInBedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        if (!blocksSleep(level, player)) return;
        event.setResult(Player.BedSleepingProblem.OTHER_PROBLEM);
        player.displayClientMessage(Component.translatable("levelzombies.nemesis.sleep").withStyle(ChatFormatting.RED), true);
    }

    public static boolean blocksSleep(ServerLevel level, ServerPlayer player) {
        if (RAIDS.containsKey(player.getUUID())) return true;
        Nemeses.Feud feud = Nemeses.get(level.getServer()).of(player.getUUID());
        return feud != null && feud.lettered && feud.due == Nemeses.today(level.getServer()) && Math.floorMod(level.getDayTime(), (long) RedMoon.DAY) < TOO_LATE
                && level.getDifficulty() != Difficulty.PEACEFUL && MythConfig.NEMESIS.get();
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        RAIDS.clear();
    }
}
