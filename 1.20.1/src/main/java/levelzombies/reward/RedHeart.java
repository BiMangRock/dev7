package levelzombies.reward;

import levelzombies.ModSounds;
import levelzombies.myth.Foes;
import levelzombies.net.Network;
import levelzombies.net.Vision;
import levelzombies.relic.RelicEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** [붉은 여명의 심장] 최종 단계의 신으로 변신해 날갯짓, 프리즘 단두대, 프리즘 장판을 쓴다. */
public final class RedHeart extends DawnRelic {
    /** 변신이 끝난 뒤부터 센다. */
    static final int REST = 2400;
    static final int BEAT_REST = 80;
    static final int RAIN_REST = 160;
    static final int FLOOR_REST = 200;
    private static final double REACH = 28;

    RedHeart(Properties properties) {
        super(properties);
    }

    @Override
    public List<Stat> stats(ItemStack stack, int level) {
        return List.of(new Stat("form", "seconds", Powers.Heart.time(level)), new Stat("floor", "blocks", Powers.Heart.floor(level)), new Stat("push", "blocks", Powers.Heart.push(level)),
                new Stat("rain", "blocks", Powers.Heart.rain(level)), new Stat("damage", "percent", 100 * Powers.might(level)));
    }

    @Override
    public String model(ItemStack stack) {
        return "red_heart_" + Powers.look(level(stack));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer server)) return InteractionResultHolder.consume(stack);
        if (Rest.HEART.left(player) > 0 || Deeds.of(player, Form.class) != null) return InteractionResultHolder.fail(stack);
        Deeds.add(new Form(server, level(stack)));
        player.swing(hand, true);
        return InteractionResultHolder.consume(stack);
    }

    private static void sound(ServerPlayer player, Vec3 place, SoundEvent sound, float volume, float pitch) {
        player.level().playSound(null, place.x, place.y, place.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    /** 변신해 있는 동안. 죽거나 나가거나 다른 차원으로 가면 끝난다. 부딪히는 크기는 바뀌지 않는다. */
    static final class Form extends Deed {
        static final int WAKING = 30;

        private final int upgrade;
        private final int ticks;

        private Form(ServerPlayer player, int upgrade) {
            super(player);
            this.upgrade = upgrade;
            ticks = Powers.ticks(Powers.Heart.time(upgrade));
            show(player, Vision.Kind.WAKING, player.position(), WAKING / 20.0);
            sound(player, player.position(), ModSounds.DAWN_GENESIS_CHARGE, 0.8F, 1.6F);
        }

        boolean isAwake() {
            return age >= WAKING;
        }

        private Vision vision(int left) {
            return new Vision(Vision.Kind.FORM, player.getId(), player.getId(), player.position(), left, List.of(new Vec3(age - WAKING, upgrade, 0)));
        }

        /** 늦게 온 사람에게 알린다. */
        void tell(ServerPlayer watcher) {
            if (isAwake()) Network.vision(watcher, vision(WAKING + ticks - age));
        }

        @Override
        boolean tick() {
            if (age == WAKING) {
                Network.vision((Entity) player, vision(ticks));
                sound(player, player.position(), ModSounds.DAWN_TITAN, 1.4F, 1);
            }
            return age < WAKING + ticks;
        }

        @Override
        void end() {
            Network.vision((Entity) player, vision(0));
            // 깨우다 끊겼으면 기다리지 않는다.
            if (isAwake()) Rest.HEART.start(player, REST);
        }

        void beat() {
            if (isAwake() && Slots.of(player).use(player, Slots.Slot.BEAT, BEAT_REST)) Deeds.add(new Beat(player, upgrade));
        }

        void rain() {
            if (isAwake() && Slots.of(player).use(player, Slots.Slot.RAIN, RAIN_REST)) Deeds.add(new Rain(player, upgrade));
        }

        void floor() {
            if (isAwake() && Slots.of(player).use(player, Slots.Slot.FLOOR, FLOOR_REST)) Deeds.add(new Rose(player, upgrade));
        }
    }

    /** 여섯 날개를 한 번에 쳐서 밀쳐낸다. */
    private static final class Beat extends Deed {
        private static final int HIT = 12;
        private static final double AROUND = 7;
        private static final double ANGLE = 65;
        private static final float DAMAGE = 6;

        private final int upgrade;

        private Beat(ServerPlayer player, int upgrade) {
            super(player);
            this.upgrade = upgrade;
            show(player, Vision.Kind.BEAT, player.position(), Powers.Heart.push(upgrade));
            sound(player, player.position(), ModSounds.DAWN_WINGS, 1.6F, 0.8F);
        }

        @Override
        boolean tick() {
            if (age < HIT) return true;
            Deeds.sweep(player, Foes.inFront(player, AROUND, ANGLE), foe -> {
                RelicEvents.strike(player, foe, (float) (DAMAGE * Powers.might(upgrade)));
                Shove.start(player, foe, away(player, player.position(), foe), Powers.Heart.push(upgrade));
            });
            return false;
        }
    }

    /** 가리킨 자리에 프리즘이 앞줄부터 차례로 내리꽂힌다. */
    private static final class Rain extends Deed {
        private static final int WARN = 22;
        private static final int FALL = 18;
        private static final double ROW = 1.5;
        private static final int MOST_ROWS = 13;
        private static final float DAMAGE = 16;

        private final int upgrade;
        private final double wide;
        private final int rows;
        private final Vec3 center;
        private final Vec3 front;
        private int row;

        private Rain(ServerPlayer player, int upgrade) {
            super(player);
            this.upgrade = upgrade;
            wide = Powers.Heart.rain(upgrade);
            rows = (int) Mth.clamp(Math.round(wide / ROW), 1, MOST_ROWS);
            center = aim(player, REACH);
            front = Vec3.directionFromRotation(0, player.getYRot());
            show(player, Vision.Kind.RAIN, center, wide, new Vec3(rows, player.getYRot(), WARN / 20.0));
        }

        @Override
        boolean tick() {
            while (row < rows && age >= WARN + row * FALL / rows) {
                double from = -wide / 2 + wide * row / rows, to = from + wide / rows;
                List<LivingEntity> foes = foes(player, center, wide * 0.75, 6);
                foes.removeIf(foe -> !isIn(foe, from, to));
                Deeds.sweep(player, foes, foe -> RelicEvents.strike(player, foe, (float) (DAMAGE * Powers.might(upgrade))));
                sound(player, center, ModSounds.DAWN_GLASS_FALL, 1.2F, 0.9F + 0.03F * row);
                row++;
            }
            return row < rows;
        }

        /** 줄 하나에 가운데가 들어 있는 적만. 그래서 한 적은 한 번만 맞는다. */
        private boolean isIn(LivingEntity foe, double from, double to) {
            Vec3 gap = foe.position().subtract(center);
            double along = gap.x * front.x + gap.z * front.z, across = Math.abs(gap.x * -front.z + gap.z * front.x), edge = foe.getBbWidth() / 2;
            boolean first = row == 0, last = row == rows - 1;
            return across <= wide / 2 + edge && (along >= from || first && along >= from - edge) && (along < to || last && along <= to + edge);
        }
    }

    /** 깨진 프리즘이 남기는 색유리 장판. 밟고 있는 적을 태운다. */
    private static final class Rose extends Deed {
        private static final int WARN = 24;
        private static final int LAST = 84;
        private static final int BURN = 10;
        private static final float DAMAGE = 3;
        private static final float HIT = 8;
        /** 10강: 느려지는 테두리의 두께 */
        private static final double RIM = 1.2;
        /** 20강: 작은 장판이 놓이는 거리와 크기 */
        private static final double SMALL_AT = 0.8;
        private static final double SMALL = 0.5;
        private static final int BURST = 22;
        /** 30강: 쪼개진 프리즘이 꽂히는 거리와 크기 */
        private static final double SPLIT_AT = 0.62;
        private static final double SPLIT = 0.25;
        private static final int SPLIT_TICK = WARN + 19;

        private final int upgrade;
        private final double wide;
        private final Vec3 center;

        private Rose(ServerPlayer player, int upgrade) {
            super(player);
            this.upgrade = upgrade;
            wide = Powers.Heart.floor(upgrade);
            center = aim(player, REACH);
            show(player, Vision.Kind.ROSE, center, wide, new Vec3(upgrade, WARN / 20.0, LAST / 20.0));
        }

        /** 작은 장판 셋의 가운데. 화면에서도 같은 식으로 그린다. */
        private Vec3 small(int i, double far) {
            double a = i * 2.094 + 0.5;
            return center.add(Math.sin(a) * wide * far, 0, Math.cos(a) * wide * far);
        }

        @Override
        boolean tick() {
            int u = age - WARN;
            if (u < 0) return true;
            float might = (float) Powers.might(upgrade);
            if (u == 0) {
                sound(player, center, ModSounds.DAWN_GLASS_FALL, 1.6F, 0.8F);
                hit(foes(player, center, Math.min(wide, 3), 4), HIT * might);
            } else if (u % BURN == 0) {
                boolean small = upgrade >= 20 && u > BURN;
                List<LivingEntity> foes = foes(player, center, small ? wide * (SMALL_AT + SMALL) : wide + RIM / 2, 4);
                if (small) foes.removeIf(foe -> flat(foe.position(), center) > wide + foe.getBbWidth() / 2 && !isOnSmall(foe));
                if (upgrade >= 10) for (LivingEntity foe : foes) {
                    if (Math.abs(flat(foe.position(), center) - wide) <= RIM) foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2), player);
                }
                if (!small) foes.removeIf(foe -> flat(foe.position(), center) > wide + foe.getBbWidth() / 2);
                hit(foes, DAMAGE * might);
            }
            // 겹친 자리에서 빛이 터진다.
            if (upgrade >= 20) for (int i = 0; i < 3; i++) {
                if (u >= BURST + i * 5 && (u - BURST - i * 5) % BURST == 0) hit(foes(player, small(i, SMALL_AT * 0.72), Math.max(1.5, wide * 0.3), 5), HIT * 0.75F * might);
            }
            if (u == SPLIT_TICK - WARN && upgrade >= 30) {
                int splits = Powers.Heart.splits(upgrade);
                double each = Math.max(1.5, wide * SPLIT);
                List<LivingEntity> foes = foes(player, center, wide * SPLIT_AT + each, 5);
                foes.removeIf(foe -> !isOnSplit(foe, splits, each));
                hit(foes, HIT * might);
                sound(player, center, ModSounds.DAWN_GLASS_FALL, 1.4F, 1.2F);
            }
            return u < LAST;
        }

        private boolean isOnSmall(LivingEntity foe) {
            for (int i = 0; i < 3; i++) if (flat(foe.position(), small(i, SMALL_AT)) <= wide * SMALL + foe.getBbWidth() / 2) return true;
            return false;
        }

        /** 가장 가까운 프리즘과의 거리만 본다. 수가 아무리 많아도 한 번이면 된다. */
        private boolean isOnSplit(LivingEntity foe, int splits, double each) {
            Vec3 gap = foe.position().subtract(center);
            double turn = Math.PI * 2 / splits, a = Math.round((Math.atan2(gap.x, gap.z) - 0.3) / turn) * turn + 0.3, far = wide * SPLIT_AT;
            return flat(foe.position(), center.add(Math.sin(a) * far, 0, Math.cos(a) * far)) <= each + foe.getBbWidth() / 2;
        }

        private void hit(List<LivingEntity> foes, float damage) {
            Deeds.sweep(player, foes, foe -> RelicEvents.strike(player, foe, damage));
        }
    }
}
