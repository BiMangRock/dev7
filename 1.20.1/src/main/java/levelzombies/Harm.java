package levelzombies;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/** 모드가 주는 피해의 종류. 갑옷을 무시하는지 같은 성질은 데이터(damage_type과 그 태그)에 적혀 있다. */
public final class Harm {
    public static final ResourceKey<DamageType> POWER = key("power"), LIGHTNING = key("lightning"), TRAMPLE = key("trample"), MYTH = key("myth"), SCROLL = key("scroll"),
            RELIC = key("relic"), RELIC_PIERCE = key("relic_pierce"), BLEED = key("bleed"), VENOM = key("venom"), SHIELD = key("shield"), SACRIFICE = key("sacrifice"),
            LORD = key("lord"), DAWN = key("dawn"), DAWN_PIERCE = key("dawn_pierce"), DOOM = key("doom"), PETRIFY = key("petrify"), MOB_BLAST = key("mob_blast"), MOB_MAGIC = key("mob_magic");
    private static final TagKey<DamageType> MAGIC = TagKey.create(Registries.DAMAGE_TYPE, LevelZombies.id("magic"));

    private Harm() {
    }

    private static ResourceKey<DamageType> key(String path) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, LevelZombies.id(path));
    }

    public static Holder<DamageType> type(Entity where, ResourceKey<DamageType> kind) {
        return where.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(kind);
    }

    /** 누가 했는지 없는 피해 */
    public static DamageSource plain(Entity victim, ResourceKey<DamageType> kind) {
        return new DamageSource(type(victim, kind));
    }

    public static DamageSource by(Entity attacker, ResourceKey<DamageType> kind) {
        return new DamageSource(type(attacker, kind), attacker);
    }

    public static DamageSource by(@Nullable Entity direct, Entity attacker, ResourceKey<DamageType> kind) {
        return new DamageSource(type(attacker, kind), direct, attacker);
    }

    public static DamageSource mob(LivingEntity attacker) {
        return attacker.damageSources().mobAttack(attacker);
    }

    /** 몹이 내보낸 것이 때린 피해. 날아온 것(화살)으로 치지는 않는다. */
    public static DamageSource mob(Entity direct, @Nullable LivingEntity attacker) {
        return new DamageSource(type(direct, DamageTypes.MOB_ATTACK), direct, attacker);
    }

    public static DamageSource player(Player attacker) {
        return attacker.damageSources().playerAttack(attacker);
    }

    public static DamageSource blast(LivingEntity attacker) {
        return attacker.damageSources().explosion(attacker, attacker);
    }

    public static boolean isMagic(DamageSource source) {
        return source.is(MAGIC);
    }

    public static boolean isBlast(DamageSource source) {
        return source.is(DamageTypeTags.IS_EXPLOSION);
    }

    /** 무적도 뚫는 피해. 세계 밖으로 떨어짐, /kill */
    public static boolean isAbsolute(DamageSource source) {
        return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    /** 세계 밖으로 떨어지거나 /kill로 죽는다. */
    public static boolean isVoid(DamageSource source) {
        return source.is(DamageTypes.FELL_OUT_OF_WORLD) || source.is(DamageTypes.GENERIC_KILL);
    }
}
