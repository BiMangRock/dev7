package levelzombies.bounty;

import levelzombies.LevelZombies;
import levelzombies.data.Kind;
import levelzombies.myth.MythItems;
import levelzombies.net.BountyPayout;
import levelzombies.net.Network;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.minecraft.util.RandomSource;
import java.util.UUID;
import java.util.function.Predicate;

/** 수배된 좀비를 잡은 자리. 그림 셋이 돌다 멈추고, 걸려 있던 정수가 분수처럼 솟는다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class Payouts {
    /** 그림이 모두 멈추는 시각 */
    public static final int REVEAL = 36;
    /** 정수 덩어리의 수. 많이 걸려 있어도 땅이 정수로 뒤덮이지 않는다. */
    private static final int MOST_HEAPS = 20;
    private static final double SEEN = 48;

    private static final List<Payout> RUNNING = new ArrayList<>();

    private record Heap(UUID owner, ItemStack stack) {
    }

    private static final class Payout {
        private final ServerLevel level;
        private final Vec3 place;
        private final int times;
        private final Deque<Heap> heaps = new ArrayDeque<>();
        private final int whole;
        private int age;

        private Payout(ServerLevel level, Vec3 place, int times, List<Heap> heaps) {
            this.level = level;
            this.place = place;
            this.times = times;
            this.heaps.addAll(heaps);
            this.whole = heaps.size();
        }

        /** 끝났으면 true */
        private boolean tick() {
            age++;
            if (age == REVEAL) reveal();
            if (age > REVEAL && age % 2 == 0) {
                spurt();
                // 사람이 많으면 한 번에 여럿이 솟아 오래 기다리지 않는다.
                for (int i = 0; i < whole / 40; i++) spurt();
            }
            if (times == 5 && age > REVEAL && age <= REVEAL + 50 && age % 10 == 0) firework();
            return heaps.isEmpty() && age > REVEAL + 50;
        }

        private void reveal() {
            level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, place.x, place.y, place.z, times > 1 ? 80 : 24, 0.4, 0.5, 0.4, times > 1 ? 0.5 : 0.25);
            if (times > 1) level.playSound(null, place.x, place.y, place.z, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.7F, times == 5 ? 1.3F : 1);
        }

        private void spurt() {
            Heap heap = heaps.poll();
            if (heap == null) return;
            drop(heap, true);
            float pitch = 0.6F + 1.4F * (whole - heaps.size()) / whole;
            level.playSound(null, place.x, place.y, place.z, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6F, pitch);
            level.playSound(null, place.x, place.y, place.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, pitch);
        }

        /** 받을 사람만 주울 수 있다. */
        private void drop(Heap heap, boolean up) {
            RandomSource random = level.random;
            double turn = random.nextDouble() * Math.PI * 2, out = 0.06 + random.nextDouble() * 0.1;
            ItemEntity item = new ItemEntity(level, place.x, place.y, place.z, heap.stack, up ? Math.sin(turn) * out : 0, up ? 0.42 + random.nextDouble() * 0.14 : 0, up ? Math.cos(turn) * out : 0);
            item.setTarget(heap.owner);
            item.setPickUpDelay(up ? 24 : 0);
            item.setInvulnerable(true);
            level.addFreshEntity(item);
        }

        private void firework() {
            ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
            CompoundTag fireworks = rocket.getOrCreateTagElement("Fireworks");
            fireworks.putByte("Flight", (byte) 0);
            CompoundTag star = new CompoundTag();
            star.putByte("Type", (byte) (level.random.nextBoolean() ? 1 : 2));
            star.putIntArray("Colors", new int[]{0xFFD23E, 0xE8402A, 0xFFF6C8});
            star.putBoolean("Trail", true);
            star.putBoolean("Flicker", true);
            ListTag stars = new ListTag();
            stars.add(star);
            fireworks.put("Explosions", stars);
            level.addFreshEntity(new FireworkRocketEntity(level, place.x + level.random.nextGaussian() * 2, place.y + 3, place.z + level.random.nextGaussian() * 2, rocket));
        }

        private void finish() {
            while (!heaps.isEmpty()) drop(heaps.poll(), false);
        }
    }

    private Payouts() {
    }

    /** 열에 하나는 두 배, 백에 하나는 다섯 배 */
    static int roll(RandomSource random) {
        double luck = random.nextDouble();
        return luck < 0.01 ? 5 : luck < 0.11 ? 2 : 1;
    }

    static void start(ServerLevel level, Vec3 place, Badge badge, Kind kind, List<ServerPlayer> hunters, Predicate<ServerPlayer> avenged) {
        start(level, place, badge, kind, hunters, avenged, roll(level.random));
    }

    /** 함께 잡았으면 모두 같은 그림을 보고 저마다 같은 수를 받는다. */
    public static void start(ServerLevel level, Vec3 place, Badge badge, Kind kind, List<ServerPlayer> hunters, Predicate<ServerPlayer> avenged, int times) {
        int amount = badge.amount() * times;
        List<List<Heap>> shares = new ArrayList<>();
        for (ServerPlayer hunter : hunters) {
            boolean revenge = avenged.test(hunter);
            shares.add(heaps(hunter.getUUID(), amount, revenge));
            Network.payout(hunter, new BountyPayout(badge, times, amount, revenge, true));
        }
        for (ServerPlayer watcher : level.players()) {
            if (!hunters.contains(watcher) && watcher.position().distanceToSqr(place) <= SEEN * SEEN) Network.payout(watcher, new BountyPayout(badge, times, amount, false, false));
        }
        if (times == 5) {
            MutableComponent text = Component.translatable("levelzombies.bounty.jackpot_news", hunters.get(0).getDisplayName(), badge.alias(), amount);
            level.getServer().getPlayerList().getPlayers().forEach(player -> player.displayClientMessage(text.copy().withStyle(ChatFormatting.GOLD), false));
        }
        // 번갈아 솟게 섞는다.
        List<Heap> all = new ArrayList<>();
        for (int i = 0; i <= MOST_HEAPS + 1; i++) for (List<Heap> share : shares) if (i < share.size()) all.add(share.get(i));
        RUNNING.add(new Payout(level, place, times, all));
    }

    private static List<Heap> heaps(UUID owner, int amount, boolean revenge) {
        List<Heap> heaps = new ArrayList<>();
        int count = Math.min(MOST_HEAPS, amount);
        for (int i = 0; i < count; i++) heaps.add(new Heap(owner, new ItemStack(MythItems.ESSENCE.get(), amount * (i + 1) / count - amount * i / count)));
        if (revenge) heaps.add(new Heap(owner, BountyEvents.revenge()));
        return heaps;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) RUNNING.removeIf(Payout::tick);
    }

    /** 서버가 꺼지면 남은 것을 한꺼번에 떨어뜨려 잃어버리지 않게 한다. */
    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent event) {
        RUNNING.forEach(Payout::finish);
        RUNNING.clear();
    }
}
