package levelzombies.ability;

import levelzombies.ModSounds;
import levelzombies.data.Kind;
import levelzombies.data.ZombieData;
import levelzombies.myth.God;
import levelzombies.myth.MythEvents;
import levelzombies.myth.MythItems;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import levelzombies.net.TreasureCue;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;

/**
 * 보물 좀비의 보물. 싸우지 않고 도망만 다니며, 사람 눈에 띈 뒤 30초가 지나면 상자 속으로 사라진다.
 * 맞을 때마다 정수를 흘리고, 시간 안에 잡히면 지고 있던 보물이 터진다.
 */
public final class Treasure {
    /** 들킨 뒤 사라지기까지(틱) */
    public static final int TIME = 600;
    /** 이만큼 남으면 상자를 내려놓고, 이만큼 남으면 상자 속에 들어가 다치지 않는다. */
    public static final int ESCAPE = 60, INSIDE = 24;
    private static final double SEEN = 24;
    /** 한 대마다 흘리는 정수와 흘리는 횟수의 최대. 약한 무기로 오래 때려 늘리지 못하게 한다. */
    private static final int[] SPILL = {1, 1, 2, 2, 3};
    public static final int MAX_SPILLS = 12;
    private static final int SPILL_INTERVAL = 8;
    /** 레벨마다 터져 나오는 정수와 큐브. 5레벨은 신화 조각도 하나 나온다. */
    public static final int[] ESSENCE = {10, 17, 25, 37, 50};
    public static final int[] CUBES = {0, 1, 2, 3, 5};
    private static final int FRAGMENT_FROM = 5;
    /** 한 덩이로 떨어지지 않고 여러 무더기로 튀어 오르게 나눈다. */
    private static final int PILE = 5;

    public static final Ability TREASURE = Abilities.add(new Ability("treasure", Tier.SPECIAL, 5) {
        /** 보물의 크기는 태어날 때 정해지고 자라지 않는다. */
        @Override
        public boolean canDraw(Zombie zombie, ZombieData data) {
            return false;
        }

        @Override
        public void addStats(Stats stats, ZombieData data, int lv) {
            stats.speedPercent += 0.2;
        }

        @Override
        public void onTick(Zombie zombie, ZombieData data, int lv) {
            if (data.kind() != Kind.TREASURE) return;
            if (data.clock < 0) {
                Player watcher = zombie.tickCount % 10 == 0 ? watcher(zombie) : null;
                if (watcher != null) spot(zombie, data);
                return;
            }
            data.clock--;
            if (data.clock % 20 == 0) {
                data.dirty = true;
                if (data.clock > 0 && data.clock <= 200) zombie.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.6F, data.clock <= ESCAPE ? 2 : 1.6F);
            }
            if (data.clock == ESCAPE) {
                zombie.getNavigation().stop();
                show(zombie, TreasureCue.ESCAPE, ESCAPE / 20.0);
                zombie.playSound(SoundEvents.CHEST_OPEN, 1.5F, 0.8F);
            } else if (data.clock == INSIDE) {
                zombie.playSound(SoundEvents.CHEST_CLOSE, 1.5F, 0.8F);
            } else if (data.clock <= 0) {
                zombie.playSound(SoundEvents.ENDERMAN_TELEPORT, 1.5F, 0.7F);
                zombie.discard();
            }
        }

        @Override
        public void onHurt(Zombie zombie, ZombieData data, DamageSource source, float damage, int lv) {
            if (data.clock < 0) spot(zombie, data);
            if (data.kind() != Kind.TREASURE || data.isRewardless() || data.spilled >= MAX_SPILLS || !MythEvents.isKilledByPlayer(source)) return;
            if (!data.useCooldown(this, zombie.level().getGameTime(), SPILL_INTERVAL)) return;
            data.spilled++;
            RandomSource random = zombie.getRandom();
            int count = MythEvents.amount(MythItems.ESSENCE.get(), Treasure.at(lv, SPILL), random);
            if (count > 0) toss(zombie, new ItemStack(MythItems.ESSENCE.get(), count), 0.12, 0.3);
            Stage.show(Scene.TREASURE, zombie, source.getEntity(), 0, TreasureCue.SPILL.ordinal(), List.of());
            zombie.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.5F, 1.2F + random.nextFloat() * 0.4F);
        }
    });

    private Treasure() {
    }

    static void init() {
    }

    private static int at(int lv, int[] values) {
        return values[Math.max(1, Math.min(lv, values.length)) - 1];
    }

    /** 머리 위에 보여 줄 남은 초. 보여 줄 것이 없으면 -1 */
    public static int seconds(ZombieData data) {
        return data.kind() != Kind.TREASURE || data.clock < 0 ? -1 : (data.clock + 19) / 20;
    }

    /** 상자 속에 들어가 있어서 다치지 않는가 */
    static boolean isInside(ZombieData data) {
        return data.kind() == Kind.TREASURE && data.clock >= 0 && data.clock <= INSIDE;
    }

    private static boolean isEscaping(ZombieData data) {
        return data.clock >= 0 && data.clock <= ESCAPE;
    }

    private static void show(Zombie zombie, TreasureCue cue, double seconds) {
        Stage.show(Scene.TREASURE, zombie, seconds, cue.ordinal());
    }

    @Nullable
    private static Player watcher(Zombie zombie) {
        Player player = zombie.level().getNearestPlayer(zombie.getX(), zombie.getY(), zombie.getZ(), SEEN, one -> one instanceof Player near && Sides.isFoe(near));
        return player != null && player.hasLineOfSight(zombie) ? player : null;
    }

    private static void spot(Zombie zombie, ZombieData data) {
        data.clock = TIME;
        data.dirty = true;
        show(zombie, TreasureCue.SPOTTED, 0);
        zombie.playSound(ModSounds.SCENT, 1, 1.6F);
        zombie.playSound(SoundEvents.CHAIN_FALL, 1.5F, 1.6F);
    }

    private static ItemEntity toss(Entity from, ItemStack stack, double wide, double up) {
        ItemEntity item = thrown(from, stack, wide, up);
        from.level().addFreshEntity(item);
        return item;
    }

    private static ItemEntity thrown(Entity from, ItemStack stack, double wide, double up) {
        RandomSource random = from.level().random;
        double angle = random.nextDouble() * Math.PI * 2, far = wide * (0.4 + 0.6 * random.nextDouble());
        ItemEntity item = new ItemEntity(from.level(), from.getX(), from.getY(0.6), from.getZ(), stack);
        item.setDeltaMovement(Math.cos(angle) * far, up * (0.7 + 0.5 * random.nextDouble()), Math.sin(angle) * far);
        item.setPickUpDelay(15);
        return item;
    }

    /** 사람이 시간 안에 잡았을 때. 등급마다 나오는 재료와는 따로 나온다. */
    public static void burst(LivingEntity victim, ZombieData data, Collection<ItemEntity> drops) {
        int lv = data.ownLevel(TREASURE);
        if (data.kind() != Kind.TREASURE || lv < 1) return;
        pour(victim, drops, MythItems.ESSENCE.get(), at(lv, ESSENCE));
        pour(victim, drops, MythItems.CUBE.get(), at(lv, CUBES));
        if (lv >= FRAGMENT_FROM) {
            God[] gods = God.values();
            pour(victim, drops, MythItems.fragment(gods[victim.getRandom().nextInt(gods.length)]), 1);
        }
        show((Zombie) victim, TreasureCue.BURST, lv);
        victim.playSound(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 2, 0.8F);
        victim.playSound(SoundEvents.PLAYER_LEVELUP, 1.5F, 0.8F + 0.1F * lv);
    }

    private static void pour(LivingEntity victim, Collection<ItemEntity> drops, Item item, int count) {
        for (int left = MythEvents.amount(item, count, victim.getRandom()); left > 0; left -= PILE) {
            drops.add(thrown(victim, new ItemStack(item, Math.min(PILE, left)), 0.22, 0.55));
        }
    }

    /** 가까운 사람에게서 달아난다. */
    static final class FleeGoal extends Goal {
        private static final double SCARED = 14, CLOSE = 7;

        private final Zombie zombie;
        private final ZombieData data;

        FleeGoal(Zombie zombie, ZombieData data) {
            this.zombie = zombie;
            this.data = data;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Nullable
        private Player threat() {
            return zombie.level().getNearestPlayer(zombie.getX(), zombie.getY(), zombie.getZ(), SCARED, one -> one instanceof Player near && Sides.isFoe(near));
        }

        @Override
        public boolean canUse() {
            return data.fallenUntil() == 0 && (isEscaping(data) || threat() != null);
        }

        @Override
        public void stop() {
            zombie.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (isEscaping(data)) {
                zombie.getNavigation().stop();
                return;
            }
            Player threat = threat();
            if (threat == null || CrowdControl.isStunned(zombie)) return;
            boolean close = zombie.distanceTo(threat) < CLOSE;
            zombie.getNavigation().setSpeedModifier(close ? 1.4 : 1.2);
            // 모퉁이에 몰리지 않게, 달리는 동안에도 가끔 더 나은 길을 찾는다.
            if (!zombie.getNavigation().isDone() && zombie.tickCount % 20 != 0) return;
            Vec3 best = null;
            for (int i = 0; i < 4; i++) {
                Vec3 place = DefaultRandomPos.getPosAway(zombie, 16, 6, threat.position());
                if (place != null && (best == null || place.distanceToSqr(threat.position()) > best.distanceToSqr(threat.position()))) best = place;
            }
            if (best == null) best = DefaultRandomPos.getPos(zombie, 10, 5);
            if (best != null) zombie.getNavigation().moveTo(best.x, best.y, best.z, close ? 1.4 : 1.2);
        }
    }
}
