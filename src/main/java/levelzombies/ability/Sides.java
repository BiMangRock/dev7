package levelzombies.ability;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;

/** 누가 같은 편이고 누가 적인지 */
public final class Sides {
    private Sides() {
    }

    /** 좀비와 같은 편. 때려도 경험치를 주지 않는다. */
    public static boolean isAlly(Entity entity) {
        return entity instanceof Enemy;
    }

    /** 마을 쪽 몹: 주민, 골렘, 길들인 동물 */
    public static boolean isVillageSide(LivingEntity entity) {
        return entity instanceof AbstractVillager || entity instanceof AbstractGolem
                || entity instanceof TamableAnimal pet && pet.isTame()
                || entity instanceof AbstractHorse horse && horse.isTamed();
    }

    /** 잡으면 최대 체력을 빼앗을 수 있는 상대. 가축으로 쉽게 크지 못하게 한다. */
    public static boolean givesHealth(LivingEntity entity) {
        return entity instanceof Player || isVillageSide(entity);
    }

    /** 때리거나 쏜 공격인가. 가시, 폭발, 마법은 아니다. */
    public static boolean isDirectHit(DamageSource source, Zombie zombie) {
        if (source.isExplosion() || source.isMagic()) return false;
        Entity direct = source.getDirectEntity();
        return direct == zombie && !isThorns(source) || direct instanceof Projectile;
    }

    public static boolean isThorns(DamageSource source) {
        return "thorns".equals(source.getMsgId());
    }
}
