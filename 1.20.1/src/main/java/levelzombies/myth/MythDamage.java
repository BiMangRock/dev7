package levelzombies.myth;

import levelzombies.Harm;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** 신화 무기의 스킬이 준 피해. 어느 무기의 것인지 기억해서 그 무기가 경험치를 얻는다. */
public final class MythDamage extends DamageSource {
    final ItemStack weapon;
    /** 궁극기의 피해로는 게이지가 차지 않는다. */
    final boolean ultimate;

    private MythDamage(Player player, ItemStack weapon, boolean ultimate) {
        super(Harm.type(player, Harm.MYTH), player);
        this.weapon = weapon;
        this.ultimate = ultimate;
    }

    public static boolean strike(Player player, ItemStack weapon, LivingEntity victim, float damage) {
        return strike(player, weapon, victim, damage, false);
    }

    static boolean strike(Player player, ItemStack weapon, LivingEntity victim, float damage, boolean ultimate) {
        // 방금 맞은 직후라도 들어가게 한다.
        victim.invulnerableTime = 0;
        return victim.hurt(new MythDamage(player, weapon, ultimate), MythWeapon.skillDamage(weapon, damage));
    }
}
