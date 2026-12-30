package levelzombies.ability;

import levelzombies.Harm;
import levelzombies.ModSounds;
import levelzombies.LevelZombies;
import levelzombies.data.Kind;
import levelzombies.data.ZombieData;
import levelzombies.growth.TickEndQueue;
import levelzombies.net.Scene;
import levelzombies.net.ShotLook;
import levelzombies.net.Stage;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Consumer;

/**
 * 좀비가 쏘거나 던진 화살과 삼지창. 게임의 화살은 피해와 관통을 마음대로 정할 수 없어서
 * 맞은 순간의 처리를 여기서 대신한다.
 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class Shots {
    private static final String MARK = "LevelZombiesShot";
    private static final int FLY_TICKS = 200;
    private static final float LIGHTNING_DAMAGE = 5;
    private static final double CHAIN_RANGE = 5;
    private static final Map<AbstractArrow, Shot> SHOTS = new WeakHashMap<>();

    /** 같은 연사의 두 번째부터는 때릴 때 발동하는 능력과 밀치기를 건너뛴다. */
    private static boolean repeating;

    /** 한 번에 쏜 묶음 */
    static final class Volley {
        /** 한 사람이 받는 피해의 합계 한도 */
        final float limit;
        /** 여러 발이 연달아 들어가게 맞은 뒤의 무적 시간을 무시하는가 */
        final boolean rapid;
        private final Map<UUID, Float> dealt = new HashMap<>();
        boolean landed;

        Volley(float limit, boolean rapid) {
            this.limit = limit;
            this.rapid = rapid;
        }
    }

    static final class Shot {
        final Zombie owner;
        final Volley volley;
        final float damage;
        int pierce;
        double lightningChance;
        /** 번개가 옮겨 가는 주변 적의 수 */
        int chain;
        int fireSeconds;
        /** 게임의 마법부여 "밀어내기" 단계 */
        int punch;
        ShotLook look = ShotLook.ARROW;
        Consumer<LivingEntity> onKill = victim -> { };
        /** 날아가기를 끝냈을 때. 끝난 자리를 받는다. */
        Consumer<Vec3> onEnd = place -> { };
        private final Set<UUID> hit = new HashSet<>();

        Shot(Zombie owner, Volley volley, float damage) {
            this.owner = owner;
            this.volley = volley;
            this.damage = damage;
        }

        void ignore(LivingEntity entity) {
            hit.add(entity.getUUID());
        }
    }

    private Shots() {
    }

    static void launch(AbstractArrow arrow, Shot shot) {
        arrow.getPersistentData().putBoolean(MARK, true);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        if (shot.fireSeconds > 0) arrow.setSecondsOnFire(FLY_TICKS / 20);
        SHOTS.put(arrow, shot);
        shot.owner.level().addFreshEntity(arrow);
        shot.look.show(arrow);
        TickEndQueue.add(FLY_TICKS, arrow::discard);
    }

    public static boolean isRepeating() {
        return repeating;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onImpact(ProjectileImpactEvent event) {
        if (!(event.getProjectile() instanceof AbstractArrow arrow) || arrow.level().isClientSide
                || !arrow.getPersistentData().getBoolean(MARK) || arrow.isRemoved()) return;
        Shot shot = SHOTS.get(arrow);
        if (shot == null) {
            // 월드를 껐다 켜서 정보를 잃은 화살
            event.setCanceled(true);
            arrow.discard();
            return;
        }
        if (event.getRayTraceResult().getType() == HitResult.Type.BLOCK) {
            // 박힌 채로 오래 남으면 렉이 생기므로 곧 없앤다.
            TickEndQueue.add(arrow instanceof ThrownTrident ? 100 : 40, arrow::discard);
            Vec3 place = event.getRayTraceResult().getLocation();
            showLanding(arrow, shot, place);
            shot.onEnd.accept(place);
            shot.onEnd = end -> { };
            return;
        }
        event.setCanceled(true);
        // 게임은 한 틱에 가장 가까운 하나만 알려 주므로, 지나칠 같은 편이나 뚫은 대상 뒤에 붙은 적도 직접 찾는다.
        for (LivingEntity victim : inPath(arrow)) {
            if (isSpared(shot, victim) || !shot.hit.add(victim.getUUID())) continue;
            strike(arrow, shot, victim);
            if (shot.pierce-- > 0) continue;
            showLanding(arrow, shot, victim.position());
            shot.onEnd.accept(victim.position());
            arrow.discard();
            return;
        }
    }

    private static void showLanding(AbstractArrow arrow, Shot shot, Vec3 place) {
        ZombieData data = ZombieData.ready(shot.owner);
        if (!(arrow instanceof ThrownTrident) || data == null) return;
        Stage.showAt(Scene.TRIDENT_LANDED, shot.owner, place, 0, data.kind() == Kind.STORM_TRIDENT ? 1 : 0);
        ModSounds.playAt(shot.owner.level(), place, ModSounds.TRIDENT_LAND, 0.8F, 1);
    }

    /** 같은 편은 그냥 지나간다. 잔혹함으로 노린 좀비는 맞는다. */
    private static boolean isSpared(Shot shot, LivingEntity victim) {
        return victim == shot.owner || victim == shot.owner.getVehicle() || Sides.isAlly(victim) && victim != shot.owner.getTarget();
    }

    /** 이번 틱에 지나갈 길에 있는 대상을 가까운 순서로 */
    private static List<LivingEntity> inPath(AbstractArrow arrow) {
        Vec3 from = arrow.position();
        Vec3 to = arrow.level().clip(new ClipContext(from, from.add(arrow.getDeltaMovement()),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, arrow)).getLocation();
        return arrow.level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1),
                        entity -> entity.isAlive() && entity.isPickable() && !entity.isSpectator() && touches(entity, from, to)).stream()
                .sorted(Comparator.comparingDouble(entity -> entity.distanceToSqr(from))).toList();
    }

    private static boolean touches(LivingEntity entity, Vec3 from, Vec3 to) {
        AABB box = entity.getBoundingBox().inflate(0.3);
        return box.contains(from) || box.clip(from, to).isPresent();
    }

    private static void strike(AbstractArrow arrow, Shot shot, LivingEntity victim) {
        Volley volley = shot.volley;
        float before = volley.dealt.getOrDefault(victim.getUUID(), 0F);
        boolean first = !volley.dealt.containsKey(victim.getUUID());
        float damage = Math.min(shot.damage, volley.limit - before);
        if (shot.owner.getRandom().nextDouble() < shot.lightningChance) {
            showLightning(victim);
            damage += LIGHTNING_DAMAGE;
            chainLightning(shot, victim);
        }
        if (damage <= 0) return;
        if (volley.rapid) victim.invulnerableTime = 0;
        DamageSource source = arrow instanceof ThrownTrident ? arrow.damageSources().trident(arrow, shot.owner) : arrow.damageSources().arrow(arrow, shot.owner);
        boolean hurt;
        repeating = !first;
        try {
            hurt = victim.hurt(source, damage);
        } finally {
            repeating = false;
        }
        if (!hurt) return;
        volley.dealt.put(victim.getUUID(), before + damage);
        volley.landed = true;
        victim.playSound(arrow instanceof ThrownTrident ? SoundEvents.TRIDENT_HIT : SoundEvents.ARROW_HIT, 1, 1.2F);
        if (shot.fireSeconds > 0) victim.setSecondsOnFire(shot.fireSeconds);
        if (first && shot.punch > 0) victim.knockback(shot.punch * 0.6, -arrow.getDeltaMovement().x, -arrow.getDeltaMovement().z);
        if (!victim.isAlive()) shot.onKill.accept(victim);
    }

    private static void chainLightning(Shot shot, LivingEntity center) {
        Nearby.foes(shot.owner, center.position(), CHAIN_RANGE).stream().filter(foe -> foe != center).limit(shot.chain).forEach(foe -> {
            showLightning(foe);
            Sides.strike(shot.owner, foe, LIGHTNING_DAMAGE, Harm.LIGHTNING);
        });
    }

    /** 보이기만 하는 번개. 불이 나지 않고 주민도 마녀로 변하지 않는다. */
    static void showLightning(LivingEntity victim) {
        Stage.showAt(Scene.BOLT, victim, victim.position(), 0, 0);
        ModSounds.playRarely(victim, ModSounds.BOLT, 5, 1.2F, 1);
    }

    @SubscribeEvent
    public static void onKnockBack(LivingKnockBackEvent event) {
        if (repeating) event.setCanceled(true);
    }
}
