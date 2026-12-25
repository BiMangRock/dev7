package levelzombies.ability;

import levelzombies.data.KeptZombies;
import levelzombies.data.ZombieData;
import levelzombies.growth.Growth;
import levelzombies.growth.TickEndQueue;
import levelzombies.growth.ZombieStats;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.UUID;

/** 소환수, 분열로 나온 아기, 쌍둥이의 짝 */
public final class Minions {
    private static final int LIFE_TICKS = 1200;
    private static final double COUNT_RANGE = 64;
    /** 소환된 좀비는 주변에 모두 합쳐 이만큼까지 */
    private static final int MAX_SUMMONED = 40;

    private Minions() {
    }

    public static void onSecond(Zombie zombie, ZombieData data) {
        if (data.expiresAt() > 0 && zombie.level.getGameTime() >= data.expiresAt()) {
            vanish(zombie, data);
        }
    }

    static void vanish(Zombie zombie, ZombieData data) {
        if (zombie.isRemoved()) return;
        smoke(zombie);
        zombie.discard();
        if (data.decoy() < 3) return;
        ((ServerLevel) zombie.level).sendParticles(ParticleTypes.EXPLOSION, zombie.getX(), zombie.getY(0.5), zombie.getZ(), 3, 0.6, 0.4, 0.6, 0);
        zombie.playSound(SoundEvents.GENERIC_EXPLODE, 0.8F, 1.2F);
        for (LivingEntity foe : Nearby.foes(zombie, zombie.position(), 3)) Sides.strike(zombie, foe, 6);
    }

    // ---- 분열 ----

    static void split(Zombie parent, int count) {
        ZombieData data = ZombieData.get(parent);
        double health = Math.max(4, Math.min(20, parent.getMaxHealth() * data.healthScale() * 0.1));
        for (int i = 0; i < count; i++) {
            Zombie baby = EntityType.ZOMBIE.create(parent.level);
            if (baby == null) return;
            baby.setBaby(true);
            baby.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
            double angle = Math.PI * 2 * i / count;
            // 서로 밀려나며 흩어진다. 벽에 끼지 않게 같은 자리에서 나온다.
            baby.setDeltaMovement(Math.cos(angle) * 0.25, 0.25, Math.sin(angle) * 0.25);
            add(baby, parent, parent.position(), null, 0);
        }
    }

    // ---- 소환사 ----

    static int countOf(Zombie owner) {
        return count(owner, owner.getUUID());
    }

    static boolean isCrowded(Zombie zombie) {
        return count(zombie, null) >= MAX_SUMMONED;
    }

    /** owner가 null이면 소환된 좀비를 모두 센다. */
    private static int count(Zombie center, @Nullable UUID owner) {
        int[] count = {0};
        Nearby.zombies(center, COUNT_RANGE, (zombie, data) -> {
            if (data.expiresAt() > 0 && data.decoy() == 0 && (owner == null || owner.equals(data.owner()))) count[0]++;
        });
        return count[0];
    }

    static void summon(Zombie owner, Vec3 place) {
        Zombie zombie = EntityType.ZOMBIE.create(owner.level);
        if (zombie == null) return;
        add(zombie, owner, place, owner.getUUID(), owner.level.getGameTime() + LIFE_TICKS);
        smoke(zombie);
    }

    private static void add(Zombie zombie, Zombie source, Vec3 place, @Nullable UUID owner, long expiresAt) {
        zombie.moveTo(place.x, place.y, place.z, source.getYRot(), 0);
        ZombieData data = ZombieData.get(zombie);
        data.forceGrade(0);
        data.makeMinion(owner, expiresAt);
        Growth.initialize(zombie, data);
        source.level.addFreshEntity(zombie);
        zombie.setTarget(source.getTarget());
    }

    // ---- 쌍둥이 ----

    static void addTwin(Zombie zombie, ZombieData data) {
        Zombie twin = copy(zombie);
        if (twin == null) return;
        ZombieData twinData = ZombieData.get(twin);
        twinData.makeRewardless();
        twinData.setTwin(zombie.getUUID());
        data.setTwin(twin.getUUID());
        zombie.level.addFreshEntity(twin);
        twin.setTarget(zombie.getTarget());
        KeptZombies.get(zombie.getServer()).update(twin, twinData);
        smoke(twin);
    }

    /** 모습, 장비, 등급, 능력까지 똑같은 좀비. 아직 월드에는 없다. */
    @Nullable
    private static Zombie copy(Zombie zombie) {
        CompoundTag tag = zombie.saveWithoutId(new CompoundTag());
        tag.remove(Entity.UUID_TAG);
        tag.remove("Leash");
        if (!(zombie.getType().create(zombie.level) instanceof Zombie copy)) return null;
        copy.load(tag);
        Vec3 place = Motion.randomFloor(zombie, 1, 2);
        if (place != null) copy.moveTo(place.x, place.y, place.z, zombie.getYRot(), 0);
        ZombieData.get(copy).forgetHorse();
        // 주워 입은 장비가 두 개로 늘어나지 않게 떨어지지 않게 한다.
        for (EquipmentSlot slot : EquipmentSlot.values()) copy.setDropChance(slot, 0);
        return copy;
    }

    // ---- 분신술 ----

    static void addDecoys(Zombie zombie, int lv) {
        // 맞은 피해가 들어간 뒤의 체력을 보여 주도록 틱 끝에 만든다.
        TickEndQueue.add(() -> {
            for (int i = 0; i < (lv >= 5 ? 2 : 1) && zombie.isAlive(); i++) {
                Zombie decoy = copy(zombie);
                if (decoy == null) return;
                ZombieData data = ZombieData.get(decoy);
                data.makeMinion(zombie.getUUID(), zombie.level.getGameTime() + (int) Ability.at(lv, 60, 80, 120, 160, 240));
                data.makeDecoy(lv);
                data.loseHorse(false);
                zombie.level.addFreshEntity(decoy);
                decoy.setTarget(zombie.getTarget());
                smoke(decoy);
            }
        });
    }

    /** 짝이 죽었을 때 남은 쪽이 분노한다. */
    static void enrageTwin(Zombie dead) {
        Zombie twin = find(dead, ZombieData.get(dead).twin());
        ZombieData data = ZombieData.ready(twin);
        if (data == null || !twin.isAlive() || data.twinRage()) return;
        data.startTwinRage();
        ZombieStats.refresh(twin, data);
        twin.setHealth(twin.getMaxHealth());
        ((ServerLevel) twin.level).sendParticles(ParticleTypes.ANGRY_VILLAGER, twin.getX(), twin.getY(0.9), twin.getZ(), 10, 0.4, 0.4, 0.4, 0);
    }

    /** 물에 빠져 드라운드로 변하면 번호가 바뀌므로 짝에게 새 번호를 알려 준다. */
    public static void relinkTwin(Zombie zombie, ZombieData data) {
        ZombieData twin = ZombieData.ready(find(zombie, data.twin()));
        if (twin != null) twin.setTwin(zombie.getUUID());
    }

    @Nullable
    private static Zombie find(Zombie from, @Nullable UUID id) {
        return id != null && ((ServerLevel) from.level).getEntity(id) instanceof Zombie zombie ? zombie : null;
    }

    private static void smoke(Zombie zombie) {
        ((ServerLevel) zombie.level).sendParticles(ParticleTypes.POOF, zombie.getX(), zombie.getY(0.5), zombie.getZ(), 12, 0.3, 0.5, 0.3, 0.02);
    }
}
