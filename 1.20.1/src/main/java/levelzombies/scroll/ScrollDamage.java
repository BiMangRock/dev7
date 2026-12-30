package levelzombies.scroll;

import levelzombies.Harm;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** 새긴 힘이 낸 피해. 이 피해로는 새긴 힘이 다시 나오지 않아서 효과가 끝없이 이어지지 않는다. */
public final class ScrollDamage extends DamageSource {
    final Engraving kind;

    private ScrollDamage(Player player, Engraving kind) {
        super(Harm.type(player, Harm.SCROLL), player);
        this.kind = kind;
    }

    static void strike(Player player, Engraving kind, LivingEntity victim, float damage) {
        // 방금 맞은 직후에도 들어가고, 그 무적 시간을 지우거나 늘리지 않는다.
        int shield = victim.invulnerableTime;
        victim.invulnerableTime = 0;
        victim.hurt(new ScrollDamage(player, kind), damage);
        victim.invulnerableTime = shield;
    }
}
