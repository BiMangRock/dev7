package levelzombies.ability;

import levelzombies.Harm;
import levelzombies.myth.HadesScythe;
import levelzombies.myth.MythWeapon;
import levelzombies.relic.Follower;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;

import javax.annotation.Nullable;

/** [적응]이 구별하는 무기의 종류. 앞의 다섯은 머리 위에 그림으로 보인다. */
public enum WeaponKind {
    SWORD, AXE, BOW, SPEAR, MAGIC,
    /** 맨손과 그 밖의 도구 */
    HAND;

    /** 누가 때린 것인지 모르는 피해와 불, 독, 폭발에는 적응하지 않는다. */
    @Nullable
    public static WeaponKind of(DamageSource source) {
        Entity direct = source.getDirectEntity();
        if (!(source.getEntity() instanceof LivingEntity attacker) || attacker instanceof Enemy && !(attacker instanceof Follower)
                || Harm.isBlast(source) || Sides.isThorns(source)) return null;
        if (direct instanceof ThrownTrident) return SPEAR;
        if (Harm.isMagic(source)) return MAGIC;
        if (direct instanceof Projectile) return BOW;
        return direct == attacker ? of(attacker.getMainHandItem()) : MAGIC;
    }

    public static WeaponKind of(ItemStack weapon) {
        if (weapon.getItem() instanceof AxeItem || weapon.getItem() instanceof HadesScythe) return AXE;
        if (weapon.getItem() instanceof TridentItem) return SPEAR;
        return weapon.getItem() instanceof SwordItem || weapon.getItem() instanceof MythWeapon ? SWORD : HAND;
    }
}
