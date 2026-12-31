package levelzombies.scroll;

import levelzombies.ability.Seals;
import levelzombies.LevelZombies;
import levelzombies.myth.Foes;
import levelzombies.myth.Revenant;
import levelzombies.relic.Friend;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.TridentItem;
import net.minecraftforge.entity.PartEntity;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;

/** 새긴 무기로 때리는 순간을 듣는 곳. 신화 무기의 스킬과 휩쓸어 맞은 옆의 적에게는 힘이 나오지 않는다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class ScrollEvents {
    /** 이만큼 힘을 모았으면 끝까지 모은 공격으로 친다. 휩쓸기와 같은 기준이다. */
    private static final float FULL_HIT = 0.9F;
    private static final String FULL = "BossScrollFull";

    /** 지금 직접 때리고 있는 적 */
    private static final class Swing {
        private final Entity target;
        private final boolean full;
        private final long at;
        private boolean used;

        private Swing(Entity target, boolean full, long at) {
            this.target = target;
            this.full = full;
            this.at = at;
        }
    }

    private record Hit(Player player, List<Rune> runes, boolean full) {
    }

    private static final Map<Player, Swing> SWINGS = new WeakHashMap<>();

    private ScrollEvents() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onAttack(AttackEntityEvent event) {
        Player player = event.getPlayer();
        if (player.level.isClientSide) return;
        Entity target = event.getTarget() instanceof PartEntity<?> part ? part.getParent() : event.getTarget();
        SWINGS.put(player, new Swing(target, player.getAttackStrengthScale(0.5F) >= FULL_HIT, player.level.getGameTime()));
    }

    // ---- 쏘거나 던진 것 ----

    /** 쏘는 순간 무기의 힘을 옮겨 적는다. 땅에 꽂힌 화살을 주우면 새 아이템이 되므로 힘이 남지 않는다. */
    @SubscribeEvent
    public static void onShoot(EntityJoinWorldEvent event) {
        if (event.getWorld().isClientSide || event.loadedFromDisk() || !(event.getEntity() instanceof Projectile shot) || !(shot.getOwner() instanceof Player player)) return;
        if (!(shot instanceof AbstractArrow) && !(shot instanceof FireworkRocketEntity)) return;
        List<Rune> runes = runes(shooter(player, shot));
        if (runes.isEmpty()) return;
        CompoundTag data = shot.getPersistentData();
        Rune.putAll(data, runes);
        data.putBoolean(FULL, !(shot instanceof AbstractArrow arrow) || shot instanceof ThrownTrident || arrow.isCritArrow());
    }

    /** [봉인]에 걸린 무기에서는 힘이 나오지 않는다. */
    private static List<Rune> runes(ItemStack weapon) {
        return Seals.isSealed(weapon) ? List.of() : Rune.all(weapon);
    }

    /** 활과 삼지창은 놓는 순간까지 쓰고 있고, 쇠뇌는 쏘고 난 뒤에 비워진다. */
    private static ItemStack shooter(Player player, Entity shot) {
        ItemStack using = player.getUseItem();
        if (shot instanceof ThrownTrident) return using.getItem() instanceof TridentItem ? using : ItemStack.EMPTY;
        if (using.getItem() instanceof ProjectileWeaponItem) return using;
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack held = player.getItemInHand(hand);
            if (held.getItem() instanceof CrossbowItem && CrossbowItem.isCharged(held)) return held;
        }
        return ItemStack.EMPTY;
    }

    // ---- 맞고 죽는 순간 ----

    /** 새긴 무기로 바로 때린 것이면 그 힘. 새긴 힘의 피해, 스킬, 휩쓸기면 null */
    @Nullable
    private static Hit hitOf(DamageSource source, LivingEntity victim) {
        if (source instanceof ScrollDamage) return null;
        Entity direct = source.getDirectEntity();
        if (direct instanceof Player player && "player".equals(source.getMsgId())) {
            Swing swing = SWINGS.get(player);
            List<Rune> runes = runes(player.getMainHandItem());
            return runes.isEmpty() || swing == null || swing.target != victim || swing.at != victim.level.getGameTime() ? null : new Hit(player, runes, swing.full);
        }
        if (direct instanceof Projectile shot && shot.getOwner() instanceof Player player) {
            List<Rune> runes = Rune.all(shot.getPersistentData());
            return runes.isEmpty() ? null : new Hit(player, runes, shot.getPersistentData().getBoolean(FULL));
        }
        return null;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent event) {
        LivingEntity victim = event.getEntityLiving();
        if (victim.level.isClientSide || event.getAmount() <= 0) return;
        Hit hit = hitOf(event.getSource(), victim);
        if (hit == null || !Foes.isFoe(hit.player, victim)) return;
        // 한 번 휘두른 것은 한 번만 센다.
        if (event.getSource().getDirectEntity() == hit.player) {
            Swing swing = SWINGS.get(hit.player);
            if (swing.used) return;
            swing.used = true;
        }
        for (Rune rune : hit.runes) ScrollPowers.hit(hit.player, victim, rune, hit.full);
    }

    /** 되살아나는 능력까지 모두 끝난 뒤에 본다. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntityLiving();
        if (victim.level.isClientSide) return;
        ScrollPowers.wither(victim, event.getSource() instanceof ScrollDamage damage && damage.kind.isFlower());
        if (!(victim instanceof Enemy) || victim instanceof Friend || victim instanceof Revenant) return;
        Hit hit = hitOf(event.getSource(), victim);
        if (hit != null) for (Rune rune : hit.runes) ScrollPowers.kill(hit.player, victim, rune);
    }
}
