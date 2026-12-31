package levelzombies.relic;

import levelzombies.ability.Seals;
import levelzombies.ModSounds;
import levelzombies.growth.TickEndQueue;
import levelzombies.myth.Foes;
import levelzombies.myth.MythDamage;
import levelzombies.myth.MythGear;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** 무기에 끼운 영혼이 하는 일 */
public final class SoulPowers {
    private static final int HEAL_COOLDOWN = 10;
    private static final int CHAIN_COOLDOWN = 20;
    private static final int BANNER_COOLDOWN = 400;
    private static final int BANNER_TICKS = 160;
    private static final double BANNER_RANGE = 8;
    private static final int RIDE_COOLDOWN = 160;
    private static final int RIDE_TICKS = 16;
    private static final double RIDE_SPEED = 0.95;

    /** 다음에 쓸 수 있는 시각. 무기를 바꿔 들어도 이어진다. */
    private static final Map<Player, long[]> READY = new WeakHashMap<>();
    /** 번개가 옮겨 간 공격이 다시 번개를 부르지 않게 한다. */
    private static boolean chaining;

    private SoulPowers() {
    }

    private static boolean use(Player player, Soul soul, int ticks) {
        long[] ready = READY.computeIfAbsent(player, key -> new long[Soul.values().length]);
        long now = player.level().getGameTime(), left = ready[soul.ordinal()] - now;
        if (left > 0 && left <= ticks) return false;
        ready[soul.ordinal()] = now + ticks;
        return true;
    }

    /** 영혼을 끼운 무기로 적을 다치게 했을 때 */
    static void onHit(Player player, ItemStack weapon, LivingEntity victim) {
        Soul soul = Soul.in(weapon);
        if (soul == null || chaining || Seals.isSealed(weapon)) return;
        switch (soul) {
            case HEALER -> {
                if (player.getHealth() >= player.getMaxHealth() || !use(player, soul, HEAL_COOLDOWN)) return;
                player.heal(2);
                RelicCue.HEAL.show(player, victim, 0, List.of(victim.position()));
            }
            case KILLER -> Bleed.add(victim, player);
            case TRIDENT -> {
                if (use(player, soul, CHAIN_COOLDOWN)) chain(player, weapon, victim);
            }
            case CHIEF -> {
                if (use(player, soul, BANNER_COOLDOWN)) banner(player);
            }
            case HORSE -> { }
        }
    }

    private static void chain(Player player, ItemStack weapon, LivingEntity victim) {
        List<LivingEntity> near = Foes.around(player, victim.position(), 7);
        near.remove(victim);
        List<LivingEntity> targets = List.copyOf(near.subList(0, Math.min(3, near.size())));
        RelicCue.LIGHTNING.showAt(player, victim.position(), 0);
        Stage.show(Scene.CHAIN, victim, null, 0, 0, targets.stream().map(target -> target.position().add(0, target.getBbHeight() / 2, 0)).toList());
        ModSounds.playAt(player.level(), victim.position(), ModSounds.BOLT, 0.7F, 1.1F);
        TickEndQueue.add(() -> {
            chaining = true;
            try {
                if (victim.isAlive()) MythDamage.strike(player, weapon, victim, 4);
                for (LivingEntity target : targets) MythDamage.strike(player, weapon, target, 5);
            } finally {
                chaining = false;
            }
        });
    }

    /** 깃발 둘레의 나와 같은 팀, 부하가 강해진다. */
    private static void banner(Player player) {
        Vec3 place = player.position();
        RelicCue.BANNER.showAt(player, place, BANNER_TICKS / 20.0);
        Crown.sound(player, ModSounds.RALLY, 1, 1.1F);
        for (int i = 0; i <= BANNER_TICKS / 20; i++) {
            TickEndQueue.add(i * 20, () -> {
                for (LivingEntity one : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().move(place.subtract(player.position())).inflate(BANNER_RANGE))) {
                    if (one instanceof Follower follower && follower.isOwnedBy(player)) follower.skills.rally(30);
                    else if (one == player || one instanceof Player && one.isAlliedTo(player)) one.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 30, 0, false, false, true));
                }
            });
        }
    }

    // ---- 유령 말 ----

    /** 웅크리고 우클릭. 기마병의 영혼이 없으면 false */
    public static boolean ride(Player player, ItemStack weapon) {
        if (!player.isShiftKeyDown() || Soul.in(weapon) != Soul.HORSE || Seals.isSealed(weapon)) return false;
        if (player.level().isClientSide) return true;
        if (!use(player, Soul.HORSE, RIDE_COOLDOWN)) {
            JackMask.wait(player, (int) (READY.get(player)[Soul.HORSE.ordinal()] - player.level().getGameTime()));
            return true;
        }
        Vec3 way = Vec3.directionFromRotation(0, player.getYRot());
        RelicCue.RIDE.show(player, null, RIDE_TICKS / 20.0, List.of());
        Crown.sound(player, ModSounds.GHOST_RIDERS, 1, 1.1F);
        Set<LivingEntity> hit = new HashSet<>();
        float damage = 8 + 2 * MythGear.rank(weapon);
        for (int i = 0; i < RIDE_TICKS; i++) {
            boolean last = i == RIDE_TICKS - 1;
            TickEndQueue.add(i, () -> {
                if (!player.isAlive() || player.isPassenger()) return;
                Vec3 speed = way.scale(last ? 0.2 : RIDE_SPEED);
                player.setDeltaMovement(speed.x, player.horizontalCollision ? 0.42 : Math.min(0, player.getDeltaMovement().y), speed.z);
                player.hurtMarked = true;
                player.fallDistance = 0;
                for (LivingEntity foe : Foes.around(player, player.position().add(0, 1, 0), 2.4)) {
                    if (!hit.add(foe)) continue;
                    MythDamage.strike(player, weapon, foe, damage);
                    foe.knockback(1.1, -way.x, -way.z);
                }
            });
        }
        return true;
    }
}
