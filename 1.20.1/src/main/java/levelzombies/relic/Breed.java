package levelzombies.relic;

import net.minecraft.network.chat.MutableComponent;
import levelzombies.data.Kind;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;

import javax.annotation.Nullable;
import java.util.Locale;

/** [망자의 왕관]에 담을 수 있는 몹의 종류와 부하가 되었을 때의 힘 */
public enum Breed {
    ZOMBIE(1, 26, 4, 0.3, 0, 0.6F, 1.95F),
    SKELETON(5, 22, 4, 0.28, 13, 0.6F, 1.99F),
    SPIDER(5, 22, 4, 0.34, 0, 1.4F, 0.9F),
    CREEPER(5, 24, 14, 0.29, 0, 0.6F, 1.7F),
    TRIDENT(10, 32, 7, 0.28, 11, 0.6F, 1.95F),
    KILLER(10, 34, 8, 0.33, 0, 0.6F, 1.95F),
    HEALER(10, 30, 3, 0.31, 0, 0.6F, 1.95F),
    HORSEMAN(15, 42, 6, 0.36, 9, 1.4F, 2.4F),
    COMMANDER(15, 46, 6, 0.29, 0, 0.6F, 1.95F),
    STORM_TRIDENT(15, 36, 8, 0.28, 11, 0.6F, 1.95F),
    ENDERMAN(20, 44, 9, 0.34, 0, 0.6F, 2.9F),
    BLAZE(20, 34, 6, 0.27, 12, 0.6F, 1.8F),
    WITHER_SKELETON(20, 44, 9, 0.31, 0, 0.7F, 2.4F),
    /** 몹에서 담는 것이 아니라 부하 셋을 합쳐 만든다. */
    LORD(25, 110, 14, 0.27, 0, 0.98F, 2.6F);

    /** 능력이 열리는 부하의 레벨 */
    public static final int[] UNLOCKS = {1, 5, 10};

    /** 담을 수 있게 되는 왕관의 레벨 */
    public final int crownLevel;
    final double health;
    final double damage;
    final double speed;
    /** 0이면 붙어서 때리고, 아니면 이 거리에서 쏜다. */
    final double range;
    public final float width;
    public final float height;

    Breed(int crownLevel, double health, double damage, double speed, double range, float width, float height) {
        this.crownLevel = crownLevel;
        this.health = health;
        this.damage = damage;
        this.speed = speed;
        this.range = range;
        this.width = width;
        this.height = height;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public MutableComponent title() {
        return Component.translatable("levelzombies.breed." + id());
    }

    /** which는 0부터 2까지 */
    public MutableComponent ability(int which) {
        return Component.translatable("levelzombies.breed." + id() + "." + UNLOCKS[which]);
    }

    static Breed byId(String id) {
        for (Breed breed : values()) if (breed.id().equals(id)) return breed;
        return ZOMBIE;
    }

    /** 좀비가 아닌 몹이면 kind는 쓰지 않는다. 담을 수 없는 몹이면 null */
    @Nullable
    public static Breed of(Entity entity, Kind kind) {
        if (entity instanceof Zombie) {
            return entity instanceof levelzombies.myth.Revenant ? null : switch (kind) {
                case NORMAL -> ZOMBIE;
                case TRIDENT -> TRIDENT;
                case STORM_TRIDENT -> STORM_TRIDENT;
                case HORSEMAN -> HORSEMAN;
                case HEALER -> HEALER;
                case KILLER -> KILLER;
                case COMMANDER -> COMMANDER;
                case NECROMANCER, GAMBLER, FISHER, TREASURE -> null;
            };
        }
        EntityType<?> type = entity.getType();
        if (type == EntityType.SKELETON || type == EntityType.STRAY) return SKELETON;
        if (type == EntityType.SPIDER || type == EntityType.CAVE_SPIDER) return SPIDER;
        if (type == EntityType.CREEPER) return CREEPER;
        if (type == EntityType.ENDERMAN) return ENDERMAN;
        if (type == EntityType.BLAZE) return BLAZE;
        return type == EntityType.WITHER_SKELETON ? WITHER_SKELETON : null;
    }

    /** 이 종류로 그릴 특수 좀비. 아니면 null */
    @Nullable
    public Kind kind() {
        return switch (this) {
            case TRIDENT -> Kind.TRIDENT;
            case STORM_TRIDENT -> Kind.STORM_TRIDENT;
            case HORSEMAN -> Kind.HORSEMAN;
            case HEALER -> Kind.HEALER;
            case KILLER -> Kind.KILLER;
            case COMMANDER -> Kind.COMMANDER;
            default -> null;
        };
    }
}
