package levelzombies.ability;

import levelzombies.Harm;
import levelzombies.LevelZombies;
import levelzombies.ModSounds;
import levelzombies.data.KeptZombies;
import levelzombies.data.ZombieData;
import levelzombies.growth.ZombieStats;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** [부활의 빛]으로 되살릴 수 있는, 죽은 지 얼마 안 된 좀비들 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class Corpses {
    private static final int FRESH_TICKS = 200;
    private static final double RANGE = 12;
    private static final List<Corpse> CORPSES = new ArrayList<>();

    public record Corpse(Level level, Vec3 place, long time, EntityType<?> type, CompoundTag tag) {
    }

    private Corpses() {
    }

    /** 소환수, 이미 한 번 되살아난 좀비, 명령어나 허공 때문에 죽은 좀비는 남기지 않는다. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        ZombieData data = ZombieData.ready(event.getEntity());
        if (data == null || event.getEntity().level().isClientSide || data.isMinion() || data.isResurrected()
                || Harm.isAbsolute(event.getSource())) return;
        // 되살릴 힐러가 없으면 기억할 필요가 없다.
        boolean[] healer = {false};
        Nearby.zombies(event.getEntity(), RANGE * 2, (zombie, other) -> healer[0] |= other.level(EvolvedAbilities.REVIVAL_LIGHT) > 0);
        if (!healer[0]) return;
        CORPSES.add(new Corpse(event.getEntity().level(), event.getEntity().position(), event.getEntity().level().getGameTime(),
                event.getEntity().getType(), event.getEntity().saveWithoutId(new CompoundTag())));
    }

    @Nullable
    static Corpse findNear(Zombie healer) {
        long now = healer.level().getGameTime();
        CORPSES.removeIf(corpse -> corpse.level == healer.level() && now - corpse.time > FRESH_TICKS);
        return CORPSES.stream().filter(corpse -> corpse.level == healer.level() && corpse.place.distanceTo(healer.position()) <= RANGE)
                .min(Comparator.comparingDouble(corpse -> corpse.place.distanceToSqr(healer.position()))).orElse(null);
    }

    /** 체력 절반으로 되살아난다. 두 번 잡아도 보상은 한 번뿐이다. */
    static void revive(Zombie healer, Corpse corpse) {
        if (!CORPSES.remove(corpse)) return;
        CompoundTag tag = corpse.tag.copy();
        tag.remove(Entity.UUID_TAG);
        tag.remove("Leash");
        tag.remove("DeathTime");
        tag.putShort("Fire", (short) 0);
        // 떨어져 죽은 좀비가 되살아나자마자 같은 높이만큼 다시 다치지 않게 한다.
        tag.putFloat("FallDistance", 0);
        if (!(corpse.type.create(healer.level()) instanceof Zombie zombie)) return;
        zombie.load(tag);
        zombie.setDeltaMovement(Vec3.ZERO);
        for (EquipmentSlot slot : EquipmentSlot.values()) zombie.setDropChance(slot, 0);
        ZombieData data = ZombieData.get(zombie);
        data.setResurrected();
        data.setTwin(null);
        data.grudge.clear();
        ZombieStats.refresh(zombie, data);
        zombie.setHealth(zombie.getMaxHealth() / 2);
        healer.level().addFreshEntity(zombie);
        zombie.setTarget(healer.getTarget());
        KeptZombies.get(healer.getServer()).update(zombie, data);
        zombie.playSound(ModSounds.RESURRECT, 1.5F, 1);
        Stage.show(Scene.REVIVE, healer, zombie, 0, 0, List.of(corpse.place));
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        CORPSES.clear();
    }
}
