package levelzombies.ability;

import levelzombies.ModSounds;
import levelzombies.data.Kind;
import levelzombies.data.ZombieData;
import levelzombies.growth.TickEndQueue;
import levelzombies.net.FisherCue;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/**
 * 낚시꾼의 낚싯대. 바늘이 떨어질 자리를 먼저 보여 주므로 비키거나 방패로 막을 수 있다.
 * 걸리면 공중으로 끌려와 뜰채에 맞는다. 끌려가는 동안 낚시꾼 쪽으로 무기를 휘두르면 줄이 끊어진다.
 */
public final class Fishing {
    /** 바늘이 닿는 거리(블록) */
    public static final double[] RANGE = {10, 13, 16, 20, 24};
    private static final int[] INTERVAL = {180, 165, 150, 135, 120};
    /** 한 번에 던지는 바늘 */
    private static final int[] HOOKS = {1, 1, 1, 2, 3};
    /** 이 단계부터 손에 든 것을 빼앗는다. */
    public static final int STEALS_FROM = 3;
    private static final float STEAL_CHANCE = 0.4F;
    /** 줄이 끊어지면 이만큼(틱) 넘어져 있다. */
    public static final int FALL_TICKS = 44;

    public static final Ability FISHING = Abilities.add(new Ability("fishing", Tier.SPECIAL, 5) {
        @Override
        public boolean canDraw(Zombie zombie, ZombieData data) {
            return data.kind() == Kind.FISHER && super.canDraw(zombie, data);
        }
    });

    private Fishing() {
    }

    static void init() {
    }

    /** 바구니에 꽂혀 있는 것 */
    public static Item loot(ZombieData data) {
        List<ItemStack> items = data.stomach().items();
        return data.kind() != Kind.FISHER || items.isEmpty() ? Items.AIR : items.get(items.size() - 1).getItem();
    }

    private static void show(Zombie zombie, FisherCue cue, @Nullable LivingEntity target, double seconds, List<Vec3> places) {
        Stage.show(Scene.FISHER, zombie, target, seconds, cue.ordinal(), places);
    }

    /** 바늘 하나 */
    private static final class Hook {
        private final Vec3 spot;
        @Nullable
        private LivingEntity prey;
        private boolean steals;

        private Hook(Vec3 spot) {
            this.spot = spot;
        }
    }

    static final class CastGoal extends Goal {
        /** 던질 자리를 정하고, 바늘이 떠나고, 떨어지고, 잡아당기고, 다 끌려오고, 뜰채로 때리는 때(틱) */
        private static final int AIM = 9;
        private static final int THROW = 18;
        private static final int LAND = 27;
        private static final int YANK = 33;
        private static final int ARRIVE = 47;
        private static final int SLAP = 51;
        private static final int LENGTH = 62;
        /** 아무도 걸리지 않았을 때 */
        private static final int MISSED = 34;
        private static final double NEAR = 3.5;
        /** 바늘에서 이만큼 안에 있으면 걸린다. */
        private static final double CATCH = 1.25;
        /** 끌려온 사람이 떨어지는 자리까지의 거리 */
        private static final double FEET = 1.7;
        private static final double GRAVITY = 0.08;
        private static final double MAX_SPEED = 2.2;

        private final Zombie zombie;
        private final ZombieData data;
        private final List<Hook> hooks = new ArrayList<>();
        private int age;
        private boolean cut;

        CastGoal(Zombie zombie, ZombieData data) {
            this.zombie = zombie;
            this.data = data;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        private int lv() {
            return Math.min(5, data.level(FISHING));
        }

        private boolean isFree() {
            return data.casting == null && data.fallenUntil() == 0 && !CrowdControl.isStunned(zombie) && !Minions.isGathered(zombie, data);
        }

        @Override
        public boolean canUse() {
            LivingEntity target = zombie.getTarget();
            if (target == null || !target.isAlive() || lv() < 1 || !isFree() || !zombie.isOnGround() || zombie.isPassenger()) return false;
            if (data.isOnCooldown(FISHING, zombie.level.getGameTime())) return false;
            double away = zombie.distanceTo(target);
            return away > NEAR && away < RANGE[lv() - 1] && zombie.getSensing().hasLineOfSight(target);
        }

        @Override
        public boolean canContinueToUse() {
            if (cut || !isFree()) return false;
            return age < (age < LAND || hooks.stream().anyMatch(hook -> hook.prey != null) ? LENGTH : MISSED);
        }

        @Override
        public void start() {
            age = 0;
            cut = false;
            hooks.clear();
            data.useCooldown(FISHING, zombie.level.getGameTime(), INTERVAL[lv() - 1]);
            zombie.getNavigation().stop();
            zombie.setAggressive(true);
            show(zombie, FisherCue.READY, zombie.getTarget(), THROW / 20.0, List.of());
            zombie.playSound(ModSounds.WARN_PULL, 1.2F, 1.2F);
        }

        @Override
        public void stop() {
            zombie.setAggressive(false);
            // 하던 일이 끊겼으면 날아가던 바늘과 줄도 사라진다. 줄이 끊어지는 장면은 스스로 지운다.
            if (!cut && age < LENGTH && (age < LAND || hooks.stream().anyMatch(hook -> hook.prey != null))) Stage.show(Scene.STOP, zombie);
            hooks.clear();
        }

        @Override
        public void tick() {
            age++;
            LivingEntity target = zombie.getTarget();
            Vec3 look = hooks.isEmpty() ? target == null ? null : target.position() : hooks.get(0).prey != null ? hooks.get(0).prey.position() : hooks.get(0).spot;
            if (look != null) {
                zombie.getLookControl().setLookAt(look.x, look.y + 1.2, look.z, 60, 60);
                zombie.yBodyRot = Stage.yawTo(zombie.position(), look);
            }
            if (age == AIM) aim(target);
            if (age == THROW) {
                show(zombie, FisherCue.CAST, null, (LAND - THROW) / 20.0, spots());
                zombie.playSound(SoundEvents.FISHING_BOBBER_THROW, 1.5F, 0.6F);
            }
            if (age == LAND) hooks.forEach(this::land);
            for (Hook hook : hooks) if (hook.prey != null) reel(hook);
        }

        private List<Vec3> spots() {
            return hooks.stream().map(hook -> hook.spot).toList();
        }

        /** 첫 바늘은 표적에게, 나머지는 가까운 다른 적에게. 적이 모자라면 표적의 양옆에 던진다. */
        private void aim(@Nullable LivingEntity target) {
            if (target == null) return;
            hooks.add(new Hook(Motion.floorBelow(target)));
            int count = HOOKS[lv() - 1];
            Nearby.foes(zombie, zombie.position(), RANGE[lv() - 1]).stream().filter(foe -> foe != target && zombie.hasLineOfSight(foe))
                    .sorted(Comparator.comparingDouble(zombie::distanceToSqr)).limit(count - 1).forEach(foe -> hooks.add(new Hook(Motion.floorBelow(foe))));
            Vec3 way = Mount.flat(target.position().subtract(zombie.position())), side = new Vec3(way.z, 0, -way.x);
            for (int i = 1; hooks.size() < count; i = -i) hooks.add(new Hook(hooks.get(0).spot.add(side.scale(2.3 * i))));
            show(zombie, FisherCue.AIM, null, (LAND - AIM) / 20.0, spots());
        }

        private void land(Hook hook) {
            LivingEntity prey = Nearby.foes(zombie, hook.spot, 3).stream()
                    .filter(foe -> foe.position().subtract(hook.spot).horizontalDistance() < CATCH + foe.getBbWidth() / 2 && Math.abs(foe.getY() - hook.spot.y) < 2)
                    .filter(foe -> hooks.stream().noneMatch(other -> other.prey == foe)).min(Comparator.comparingDouble(foe -> foe.distanceToSqr(hook.spot))).orElse(null);
            zombie.level.playSound(null, hook.spot.x, hook.spot.y, hook.spot.z, SoundEvents.FISHING_BOBBER_SPLASH, zombie.getSoundSource(), 0.5F, 1.4F);
            if (prey == null) return;
            if (prey.isBlocking()) {
                prey.playSound(SoundEvents.SHIELD_BLOCK, 1, 1);
                return;
            }
            hook.prey = prey;
            hook.steals = lv() >= STEALS_FROM && data.stomach().items().isEmpty() && canSteal(prey) && zombie.getRandom().nextFloat() < STEAL_CHANCE;
            prey.playSound(SoundEvents.TRIPWIRE_ATTACH, 1.5F, 0.7F);
            show(zombie, hook.steals ? FisherCue.STOLEN : FisherCue.HOOKED, prey, (ARRIVE - LAND) / 20.0, List.of());
        }

        private static boolean canSteal(LivingEntity prey) {
            return prey instanceof ServerPlayer && prey.getMainHandItem().isDamageableItem();
        }

        private void reel(Hook hook) {
            LivingEntity prey = hook.prey;
            if (!prey.isAlive() || prey.level != zombie.level || prey.distanceTo(zombie) > RANGE[4] + 8) {
                hook.prey = null;
                return;
            }
            if (hook.steals) {
                steal(hook, (ServerPlayer) prey);
                return;
            }
            if (age > LAND + 1 && age < ARRIVE && isCutting(prey)) {
                cutLine(prey);
                return;
            }
            if (age >= YANK && age < ARRIVE) pull(prey);
            if (age == YANK) zombie.playSound(SoundEvents.FISHING_BOBBER_RETRIEVE, 1.5F, 0.7F);
            if (age == ARRIVE) {
                show(zombie, FisherCue.LANDED, prey, 0, List.of(prey.position()));
                prey.playSound(SoundEvents.PLAYER_SPLASH, 0.8F, 1.2F);
            }
            if (age == SLAP && zombie.distanceTo(prey) < FEET + 2) {
                zombie.doHurtTarget(prey);
                prey.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1), zombie);
                CrowdControl.markSlowed(prey, 30);
                show(zombie, FisherCue.SLAPPED, prey, 0, List.of());
                prey.playSound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1, 0.8F);
            }
        }

        /** 남은 틱 동안 낚시꾼의 발밑에 떨어지도록 매 틱 다시 던진다. 플레이어는 제 화면에서 움직이므로 지금 자리만 보고 계산한다. */
        private void pull(LivingEntity prey) {
            if (prey.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 0.999 || !CrowdControl.claimPull(zombie, prey)) return;
            int left = ARRIVE - age;
            Vec3 way = Mount.flat(prey.position().subtract(zombie.position())), gap = zombie.position().add(way.scale(FEET)).subtract(prey.position());
            Vec3 speed = new Vec3(gap.x / left, gap.y / left + GRAVITY * (left + 1) / 2, gap.z / left);
            double fast = speed.horizontalDistance();
            if (fast > MAX_SPEED) speed = new Vec3(speed.x * MAX_SPEED / fast, speed.y, speed.z * MAX_SPEED / fast);
            if (prey.isPassenger()) prey.stopRiding();
            prey.setDeltaMovement(speed);
            prey.hurtMarked = true;
            prey.fallDistance = 0;
        }

        /** 걸린 사람이 낚시꾼 쪽을 보고 무기를 휘둘렀는가 */
        private boolean isCutting(LivingEntity prey) {
            if (!prey.swinging || prey.swingTime > 2 || prey.swingingArm != InteractionHand.MAIN_HAND || !prey.getMainHandItem().isDamageableItem()) return false;
            return prey.getLookAngle().dot(zombie.getEyePosition().subtract(prey.getEyePosition()).normalize()) > 0.5;
        }

        private void cutLine(LivingEntity prey) {
            cut = true;
            show(zombie, FisherCue.CUT, prey, FALL_TICKS / 20.0, List.of());
            prey.playSound(SoundEvents.SHEEP_SHEAR, 1.5F, 1.3F);
            zombie.playSound(SoundEvents.PLAYER_BIG_FALL, 1.2F, 0.8F);
            // 도는 목록과 지금 하는 행동이 끝난 뒤에 쓰러뜨린다.
            TickEndQueue.add(() -> CrowdControl.hold(zombie, FALL_TICKS));
        }

        private void steal(Hook hook, ServerPlayer prey) {
            if (age != YANK) {
                if (age == ARRIVE && !data.stomach().items().isEmpty()) {
                    show(zombie, FisherCue.KEPT, null, 0, List.of());
                    zombie.playSound(SoundEvents.ARMOR_EQUIP_GENERIC, 1.5F, 0.8F);
                }
                return;
            }
            // 물린 사이에 다른 것으로 바꿔 들었으면 빈손으로 돌아간다.
            ItemStack held = prey.getMainHandItem();
            if (!canSteal(prey)) {
                hook.prey = null;
                Stage.show(Scene.STOP, zombie);
                return;
            }
            data.stomach().keep(held.copy());
            prey.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            data.dirty = true;
            zombie.setPersistenceRequired();
            zombie.playSound(SoundEvents.FISHING_BOBBER_RETRIEVE, 1.5F, 0.7F);
            prey.displayClientMessage(new TranslatableComponent("message.levelzombies.fished", held.getHoverName()), true);
        }
    }
}
