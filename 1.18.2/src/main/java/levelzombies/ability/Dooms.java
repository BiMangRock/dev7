package levelzombies.ability;

import levelzombies.LevelZombies;
import levelzombies.ModSounds;
import levelzombies.data.ZombieData;
import levelzombies.growth.TickEndQueue;
import levelzombies.net.GrimCue;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.IndirectEntityDamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/** [사망 선고]를 받은 플레이어들. 60초 안에 그 좀비를 잡지 못하면 낫이 떨어진다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class Dooms {
    public static final int SECONDS = 60;
    /** 낫을 치켜들어 내려칠 때까지 */
    private static final int SWING = 4;

    public static final class Doom {
        private Zombie zombie;
        private final int lv;
        private Player victim;
        private int left = SECONDS * 20;

        private Doom(Zombie zombie, Player victim, int lv) {
            this.zombie = zombie;
            this.victim = victim;
            this.lv = lv;
        }

        public Player victim() {
            return victim;
        }

        public int left() {
            return left;
        }

        /** 시험용 */
        public void hurry(int ticks) {
            left = Math.min(left, ticks);
        }

        /** 끝났으면 true */
        private boolean tick() {
            // 석상이 되거나 사라져도 풀린다. 멀어져서 잠깐 내려간 것은 살아 있는 것이다.
            Zombie same = Nearby.again(zombie);
            if (same != zombie) {
                zombie = same;
                ZombieData data = ZombieData.get(zombie);
                if (data != null) {
                    data.doom = this;
                    data.dirty = true;
                }
            }
            Entity.RemovalReason gone = zombie.getRemovalReason();
            if (zombie.isDeadOrDying() || gone != null && gone.shouldDestroy()) {
                lift();
                return true;
            }
            if (!find()) return false;
            if (!victim.isAlive() || !Sides.isFoe(victim)) {
                forget();
                return true;
            }
            left--;
            if (left > 0) {
                if (left % 20 == 0 && left <= 200) toll(victim, left <= 60 ? 1.4F : 1);
                return false;
            }
            forget();
            fall();
            return true;
        }

        /** 접속을 끊은 동안에는 시간이 멈춘다. */
        private boolean find() {
            if (!victim.isRemoved() || victim.isDeadOrDying()) return true;
            MinecraftServer server = zombie.getServer();
            ServerPlayer back = server == null ? null : server.getPlayerList().getPlayer(victim.getUUID());
            if (back == null) return false;
            victim = back;
            ZombieData data = ZombieData.get(zombie);
            if (data != null) data.dirty = true;
            return true;
        }

        private void forget() {
            ZombieData data = ZombieData.get(zombie);
            if (data == null || data.doom != this) return;
            data.doom = null;
            data.dirty = true;
        }

        private void lift() {
            forget();
            GrimCue.DOOM_BREAK.show(zombie, victim, 0, (left + 19) / 20);
            zombie.level.playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.TOTEM_USE, SoundSource.HOSTILE, 0.6F, 1.5F);
            victim.displayClientMessage(new TranslatableComponent("message.levelzombies.doom_lifted").withStyle(ChatFormatting.GREEN), true);
        }

        /** 최대 체력의 몫을 그대로 깎는다. 갑옷과 효과, 난이도에 따라 달라지지 않는다. */
        private void cut() {
            victim.invulnerableTime = 0;
            victim.hurt(new IndirectEntityDamageSource("levelzombies.doom", null, zombie) {
                @Override
                public boolean scalesWithDifficulty() {
                    return false;
                }
            }.bypassArmor().bypassMagic(), victim.getMaxHealth() * share(lv));
        }

        private void fall() {
            GrimCue.DOOM_FALL.show(victim, zombie, 0, 0);
            victim.level.playSound(null, victim.getX(), victim.getY(), victim.getZ(), ModSounds.SLASH, SoundSource.HOSTILE, 2, 0.5F);
            TickEndQueue.add(SWING, () -> {
                if (victim.isAlive() && Sides.isFoe(victim)) cut();
            });
        }
    }

    // 서버 스레드에서만 쓴다. 저장하지 않으므로 세계를 다시 열면 풀린다.
    private static final List<Doom> ALL = new ArrayList<>();

    private Dooms() {
    }

    static float share(int lv) {
        return 0.3F + 0.1F * lv;
    }

    private static void toll(Player victim, float pitch) {
        if (victim instanceof ServerPlayer) victim.playNotifySound(SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 0.8F, 0.5F * pitch);
    }

    /** 한 사람은 한 번에 하나만 받는다. 좀비가 많아도 낫이 한꺼번에 떨어지지 않는다. */
    public static boolean isMarked(Player player) {
        return ALL.stream().anyMatch(doom -> doom.victim.getUUID().equals(player.getUUID()));
    }

    /** 낫이 떨어질 때까지 남은 시간. 없으면 0 */
    public static int left(Player player) {
        return ALL.stream().filter(doom -> doom.victim == player).mapToInt(Doom::left).findFirst().orElse(0);
    }

    static void mark(Zombie zombie, ZombieData data, Player victim, int lv) {
        data.doom = new Doom(zombie, victim, lv);
        data.dirty = true;
        ALL.add(data.doom);
        GrimCue.DOOM_MARK.show(zombie, victim, 0, 0);
        toll(victim, 1);
        zombie.playSound(SoundEvents.WITHER_SPAWN, 0.5F, 0.6F);
        victim.displayClientMessage(new TranslatableComponent("message.levelzombies.doomed", SECONDS).withStyle(ChatFormatting.RED), true);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ALL.isEmpty()) return;
        for (Doom doom : List.copyOf(ALL)) if (doom.tick()) ALL.remove(doom);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ALL.clear();
    }
}
