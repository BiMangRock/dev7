package levelzombies.moon;

import levelzombies.LevelZombies;
import levelzombies.data.ZombieData;
import levelzombies.growth.Deeds;
import levelzombies.moon.RedMoon.Fighter;
import levelzombies.myth.MythConfig;
import levelzombies.net.Network;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;

/** 붉은 달의 밤을 이끈다. 오버월드에서만 일어난다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class MoonEvents {
    /** 한 사람 곁에 한꺼번에 있는 수, 한 번에 나오는 수, 곁으로 치는 거리 */
    private static final int AROUND = 14, AT_ONCE = 2;
    private static final double SIDE = 64, LOST = 90;

    private static final Map<UUID, ServerBossEvent> BARS = new HashMap<>();
    private static final Map<UUID, ServerBossEvent> CAPTAINS = new HashMap<>();
    /** 마지막으로 보낸 하늘빛 */
    private static final Map<UUID, Float> GLOWS = new HashMap<>();

    private MoonEvents() {
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.world instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD || level.getGameTime() % 20 != 0) return;
        onSecond(level, players(level));
    }

    private static List<ServerPlayer> players(ServerLevel level) {
        return level.players().stream().filter(player -> !(player instanceof FakePlayer)).toList();
    }

    public static void onSecond(ServerLevel level, List<ServerPlayer> players) {
        RedMoon moon = RedMoon.get(level.getServer());
        long day = RedMoon.day(level.getDayTime());
        int hour = (int) Math.floorMod(level.getDayTime(), (long) RedMoon.DAY);
        boolean allowed = level.getDifficulty() != Difficulty.PEACEFUL;
        if (moon.isUp()) {
            if (!allowed) end(level, moon, players, false);
            else if (day != moon.tonight() || hour >= RedMoon.DAWN || hour < RedMoon.RISE) end(level, moon, players, true);
            else run(level, moon, players, hour);
        } else if (allowed && moon.isComing(day)) {
            if (hour >= RedMoon.RISE && hour < RedMoon.DAWN) {
                moon.rise(day);
                for (ServerPlayer player : players) {
                    title(player, new TranslatableComponent("levelzombies.moon.rise"), new TranslatableComponent("levelzombies.moon.rise.sub"));
                    sound(player, SoundEvents.ENDER_DRAGON_GROWL, 0.6F, 0.5F);
                }
            } else if (hour >= RedMoon.OMEN && hour < RedMoon.RISE && moon.warn(day)) {
                for (ServerPlayer player : players) {
                    player.displayClientMessage(new TranslatableComponent("levelzombies.moon.omen").withStyle(ChatFormatting.RED), false);
                    sound(player, SoundEvents.AMBIENT_CAVE, 1, 0.7F);
                }
            }
        }
        float glow = moon.isUp() ? 1 : allowed && moon.isComing(day) ? RedMoon.glow(hour) : 0;
        for (ServerPlayer player : players) shine(player, glow);
    }

    private static void shine(ServerPlayer player, float glow) {
        Float old = GLOWS.put(player.getUUID(), glow);
        if (old == null ? glow > 0 : old != glow) Network.glow(player, glow);
    }

    // ---- 밤 ----

    private static void run(ServerLevel level, RedMoon moon, List<ServerPlayer> players, int hour) {
        int wave = RedMoon.waveAt(hour);
        List<? extends Zombie> horde = Horde.all(level);
        List<ServerPlayer> standing = new ArrayList<>();
        int alive = horde.size();
        for (ServerPlayer player : players) {
            if (player.isSpectator() || player.isCreative()) {
                hide(player);
                continue;
            }
            Fighter fighter = moon.fighters.computeIfAbsent(player.getUUID(), id -> new Fighter());
            if (fighter.fallen || !player.isAlive()) {
                hide(player);
                continue;
            }
            standing.add(player);
            fighter.seconds++;
            if (fighter.wave < wave) startWave(player, fighter, wave);
            int around = (int) horde.stream().filter(zombie -> zombie.distanceToSqr(player) <= SIDE * SIDE).count();
            if (wave == RedMoon.WAVES && !fighter.metCaptain) alive += callCaptain(level, moon, player, fighter, horde);
            for (int i = 0; i < AT_ONCE && fighter.left > 0 && around < AROUND && alive < MythConfig.RED_MOON_MOST.get(); i++) {
                if (Horde.send(level, player, moon.tonight(), Horde.grade(wave, level.getRandom())) == null) break;
                fighter.left--;
                around++;
                alive++;
            }
            show(player, fighter, wave, hour, fighter.left + around);
        }
        for (Zombie zombie : horde) {
            ServerPlayer near = null;
            for (ServerPlayer player : standing) if (near == null || player.distanceToSqr(zombie) < near.distanceToSqr(zombie)) near = player;
            if (near != null && near.distanceToSqr(zombie) > LOST * LOST && ZombieData.get(zombie).captain() == 0) {
                // 너무 멀어진 좀비는 가까이에서 다시 나온다.
                moon.fighters.get(near.getUUID()).left++;
                Horde.scatter(zombie);
            } else {
                Horde.chase(zombie, standing);
            }
        }
        moon.setDirty();
    }

    private static void startWave(ServerPlayer player, Fighter fighter, int wave) {
        fighter.wave = wave;
        fighter.left += (int) Math.round(RedMoon.SIZES[wave - 1] * MythConfig.RED_MOON_HORDE.get());
        player.displayClientMessage((wave == RedMoon.WAVES ? new TranslatableComponent("levelzombies.moon.last") : new TranslatableComponent("levelzombies.moon.wave", wave)).withStyle(ChatFormatting.RED), true);
        sound(player, SoundEvents.RAID_HORN, 60, 0.8F);
    }

    /** 가까이에 대장이 이미 있으면 함께 싸운다. 새로 나온 수를 돌려준다. */
    private static int callCaptain(ServerLevel level, RedMoon moon, ServerPlayer player, Fighter fighter, List<? extends Zombie> horde) {
        boolean shared = Horde.all(level).stream().anyMatch(zombie -> ZombieData.get(zombie).captain() > 0 && zombie.distanceToSqr(player) <= SIDE * SIDE);
        if (!shared) {
            int together = (int) level.players().stream().filter(one -> one.isAlive() && !one.isSpectator() && one.distanceToSqr(player) <= SIDE * SIDE).count();
            if (Horde.sendCaptain(level, player, moon.tonight(), Math.max(1, together)) == null) return 0;
        }
        fighter.metCaptain = true;
        title(player, new TranslatableComponent("levelzombies.moon.captain"), new TranslatableComponent("levelzombies.moon.captain.sub"));
        sound(player, SoundEvents.WITHER_SPAWN, 0.5F, 0.7F);
        return shared ? 0 : 3;
    }

    // ---- 새벽 ----

    private static void end(ServerLevel level, RedMoon moon, List<ServerPlayer> players, boolean dawn) {
        long next = RedMoon.next(moon.tonight());
        for (ServerPlayer player : players) {
            Fighter fighter = moon.fighters.get(player.getUUID());
            if (!dawn || fighter == null) continue;
            if (!fighter.fallen && fighter.seconds >= RedMoon.ENOUGH) {
                ItemHandlerHelper.giveItemToPlayer(player, MoonChest.of(fighter.slain, fighter.captain));
                title(player, new TranslatableComponent("levelzombies.moon.dawn"), new TranslatableComponent("levelzombies.moon.dawn.sub"));
                sound(player, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.8F, 1);
                Deeds.award(player, "red_moon");
            } else {
                player.displayClientMessage(fighter.fallen ? new TranslatableComponent("levelzombies.moon.lost", next) : new TranslatableComponent("levelzombies.moon.late"), false);
            }
        }
        moon.set();
        BARS.values().forEach(ServerBossEvent::removeAllPlayers);
        BARS.clear();
        for (Zombie zombie : List.copyOf(Horde.all(level))) Horde.scatter(zombie);
    }

    // ---- 화면 위의 막대 ----

    private static void show(ServerPlayer player, Fighter fighter, int wave, int hour, int left) {
        ServerBossEvent bar = BARS.computeIfAbsent(player.getUUID(), id -> new ServerBossEvent(TextComponent.EMPTY, BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10));
        int until = ((wave < RedMoon.WAVES ? RedMoon.STARTS[wave] : RedMoon.DAWN) - hour) / 20;
        bar.setName(wave > 0 && left > 0 ? new TranslatableComponent("levelzombies.moon.bar", wave, left)
                : wave < RedMoon.WAVES ? new TranslatableComponent("levelzombies.moon.bar.rest", wave, until) : new TranslatableComponent("levelzombies.moon.bar.dawn", until));
        // 새벽까지 남은 밤
        bar.setProgress(Math.max(0, Math.min(1, (RedMoon.DAWN - hour) / (float) (RedMoon.DAWN - RedMoon.RISE))));
        bar.addPlayer(player);
    }

    private static void hide(ServerPlayer player) {
        ServerBossEvent bar = BARS.remove(player.getUUID());
        if (bar != null) bar.removeAllPlayers();
    }

    private static void title(ServerPlayer player, Component title, Component under) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 60, 20));
        player.connection.send(new ClientboundSetSubtitleTextPacket(under));
        player.connection.send(new ClientboundSetTitleTextPacket(title.copy().withStyle(ChatFormatting.RED)));
    }

    private static void sound(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        player.playNotifySound(sound, SoundSource.HOSTILE, volume, pitch);
    }

    // ---- 좀비 ----

    @SubscribeEvent
    public static void onZombieTick(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntityLiving() instanceof Zombie zombie) || !(zombie.level instanceof ServerLevel level)) return;
        long night = Horde.nightOf(zombie);
        if (night == 0) return;
        // 꺼 두었던 곳을 다시 불러왔을 때 지난 밤의 좀비가 남아 있으면 흩어진다.
        if (zombie.tickCount % 20 == 1 && RedMoon.get(level.getServer()).tonight() != night) {
            Horde.scatter(zombie);
            return;
        }
        ZombieData data = ZombieData.ready(zombie);
        if (data == null || data.captain() == 0 || !zombie.isAlive()) return;
        if (!zombie.isNoAi()) Horde.tickCaptain(zombie);
        if (zombie.tickCount % 5 == 0) watchCaptain(level, zombie);
    }

    private static void watchCaptain(ServerLevel level, Zombie captain) {
        ServerBossEvent bar = CAPTAINS.computeIfAbsent(captain.getUUID(), id -> new ServerBossEvent(new TranslatableComponent("levelzombies.moon.captain"), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS));
        bar.setProgress(Math.max(0, Math.min(1, captain.getHealth() / captain.getMaxHealth())));
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(captain) <= SIDE * SIDE) bar.addPlayer(player);
            else bar.removePlayer(player);
        }
    }

    @SubscribeEvent
    public static void onLeave(net.minecraftforge.event.entity.EntityLeaveWorldEvent event) {
        if (event.getWorld().isClientSide) return;
        ServerBossEvent bar = CAPTAINS.remove(event.getEntity().getUUID());
        if (bar != null) bar.removeAllPlayers();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity().level instanceof ServerLevel level)) return;
        RedMoon moon = RedMoon.get(level.getServer());
        if (!moon.isUp()) return;
        if (event.getEntityLiving() instanceof ServerPlayer player) {
            Fighter fighter = moon.fighters.get(player.getUUID());
            if (fighter == null || fighter.fallen || level.dimension() != Level.OVERWORLD) return;
            fighter.fallen = true;
            fighter.left = 0;
            hide(player);
            player.displayClientMessage(new TranslatableComponent("levelzombies.moon.fallen").withStyle(ChatFormatting.GRAY), false);
            moon.setDirty();
            return;
        }
        if (Horde.nightOf(event.getEntityLiving()) == 0) return;
        Zombie zombie = (Zombie) event.getEntityLiving();
        if (zombie.getKillCredit() instanceof ServerPlayer player && moon.fighters.containsKey(player.getUUID())) moon.fighters.get(player.getUUID()).slain++;
        if (ZombieData.get(zombie).captain() == 0) return;
        for (ServerPlayer player : level.players()) {
            Fighter fighter = moon.fighters.get(player.getUUID());
            if (fighter == null || player.distanceToSqr(zombie) > SIDE * SIDE) continue;
            fighter.captain = true;
            player.displayClientMessage(new TranslatableComponent("levelzombies.moon.captain.slain").withStyle(ChatFormatting.GOLD), false);
        }
        Horde.weaken(level);
        moon.setDirty();
    }

    // ---- 잠 ----

    @SubscribeEvent
    public static void onSleep(PlayerSleepInBedEvent event) {
        if (!(event.getEntityLiving() instanceof ServerPlayer player) || !blocksSleep(player.level)) return;
        event.setResult(Player.BedSleepingProblem.OTHER_PROBLEM);
        player.displayClientMessage(new TranslatableComponent("levelzombies.moon.sleep").withStyle(ChatFormatting.RED), true);
    }

    /** 붉은 달이 뜰 밤에는 해가 질 때부터 잘 수 없다. */
    public static boolean blocksSleep(@Nullable Level level) {
        if (!(level instanceof ServerLevel world) || world.dimension() != Level.OVERWORLD || world.getDifficulty() == Difficulty.PEACEFUL) return false;
        RedMoon moon = RedMoon.get(world.getServer());
        return moon.isUp() || moon.isComing(RedMoon.day(world.getDayTime())) && Math.floorMod(world.getDayTime(), (long) RedMoon.DAY) >= RedMoon.OMEN;
    }

    // ---- 드나들기 ----

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        GLOWS.remove(event.getEntityLiving().getUUID());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntityLiving() instanceof ServerPlayer player) forget(player);
    }

    @SubscribeEvent
    public static void onTravel(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntityLiving() instanceof ServerPlayer player) forget(player);
    }

    private static void forget(ServerPlayer player) {
        hide(player);
        GLOWS.remove(player.getUUID());
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        BARS.clear();
        CAPTAINS.clear();
        GLOWS.clear();
    }
}
