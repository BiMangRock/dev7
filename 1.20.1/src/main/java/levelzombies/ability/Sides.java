package levelzombies.ability;

import net.minecraft.world.damagesource.DamageType;
import net.minecraft.resources.ResourceKey;
import levelzombies.Harm;
import levelzombies.relic.Friend;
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
        return entity instanceof Enemy || Mount.isMount(entity);
    }

    /** 마을 쪽 몹: 주민, 골렘, 길들인 동물, 플레이어의 부하 */
    public static boolean isVillageSide(LivingEntity entity) {
        return entity instanceof AbstractVillager || entity instanceof AbstractGolem
                || entity instanceof TamableAnimal pet && pet.isTame()
                || entity instanceof AbstractHorse horse && horse.isTamed()
                || entity instanceof Friend;
    }

    /** 주변 전체에 쓰는 능력이 노리는 상대 */
    public static boolean isFoe(LivingEntity entity) {
        if (entity instanceof Player player) return !player.isCreative() && !player.isSpectator();
        return isVillageSide(entity) && !Charm.isCharmed(entity);
    }

    /** 신화 능력의 피해. 직접 때린 공격이 아니라서 다른 능력을 다시 부르지 않는다. */
    static void strike(Zombie zombie, LivingEntity victim, float damage) {
        strike(zombie, victim, damage, Harm.POWER);
    }

    /** kind는 죽었을 때 나오는 글을 정한다. */
    static void strike(Zombie zombie, LivingEntity victim, float damage, ResourceKey<DamageType> kind) {
        // 방금 맞은 직후라도 들어가게 한다.
        victim.invulnerableTime = 0;
        victim.hurt(Harm.by(null, zombie, kind), damage);
    }

    /** 잡으면 최대 체력을 빼앗을 수 있는 상대. 가축으로 쉽게 크지 못하게 한다. */
    public static boolean givesHealth(LivingEntity entity) {
        return entity instanceof Player || isVillageSide(entity) && !(entity instanceof Friend);
    }

    /** 때리거나 쏜 공격인가. 가시, 폭발, 마법은 아니다. */
    public static boolean isDirectHit(DamageSource source, Zombie zombie) {
        if (Harm.isBlast(source) || Harm.isMagic(source)) return false;
        Entity direct = source.getDirectEntity();
        return direct == zombie && !isThorns(source) || direct instanceof Projectile;
    }

    public static boolean isThorns(DamageSource source) {
        return "thorns".equals(source.getMsgId());
    }
}
