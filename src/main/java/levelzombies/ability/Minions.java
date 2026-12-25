package levelzombies.ability;

import levelzombies.ModSounds;
import levelzombies.data.KeptZombies;
import levelzombies.data.Kind;
import levelzombies.data.ZombieData;
import levelzombies.growth.Growth;
import levelzombies.growth.TickEndQueue;
import levelzombies.growth.ZombieStats;
import levelzombies.lord.Lords;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;

/** 소환수, 분열로 나온 아기, 쌍둥이의 짝 */
public final class Minions {
    private static final DamageSource SACRIFICE = new DamageSource("levelzombies.sacrifice").bypassArmor().bypassMagic().bypassInvul();
    /** 합쳐지는 순간 이만큼 가까이 있어야 한다. */
    private static final double GATHER_RANGE = 5;
    private static final int DOOM_TICKS = 200;
    private static final int MAX_EXTRA_ABILITIES = 5;
    /** 희생과 영혼 수확이 닿는 거리 */
    private static final double POWER_RANGE = 16;
    private static final int LIFE_TICKS = 1200;
    private static final double COUNT_RANGE = 64;
    /** 소환된 좀비는 주변에 모두 합쳐 이만큼까지 */
    private static final int MAX_SUMMONED = 40;

    private Minions() {
    }

    public static void onSecond(Zombie zombie, ZombieData data) {
        if (data.expiresAt() > 0 && zombie.level.getGameTime() >= data.expiresAt()) {
            if (data.isRaised()) collapse(zombie, data);
            else vanish(zombie, data);
        }
    }

    static void vanish(Zombie zombie, ZombieData data) {
        if (zombie.isRemoved()) return;
        smoke(zombie);
        zombie.discard();
        if (data.decoy() < 3) {
            zombie.playSound(ModSounds.VANISH, 0.7F, 1);
            return;
        }
        ((ServerLevel) zombie.level).sendParticles(ParticleTypes.EXPLOSION, zombie.getX(), zombie.getY(0.5), zombie.getZ(), 3, 0.6, 0.4, 0.6, 0);
        zombie.playSound(ModSounds.EXPLODE, 0.8F, 1.2F);
        for (LivingEntity foe : Nearby.foes(zombie, zombie.position(), 3)) Sides.strike(zombie, foe, 6);
    }

    // ---- 분열 ----

    static void split(Zombie parent, int count) {
        ZombieData data = ZombieData.get(parent);
        parent.playSound(ModSounds.SPLIT, 1, 1);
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

    public static int countOf(Zombie owner) {
        return count(owner, owner.getUUID()) + Lords.crewOf(owner);
    }

    static boolean isCrowded(Zombie zombie) {
        return count(zombie, null) >= MAX_SUMMONED;
    }

    /** owner가 null이면 소환된 좀비를 모두 센다. */
    private static int count(Zombie center, @Nullable UUID owner) {
        int[] count = {0};
        Nearby.zombies(center, COUNT_RANGE, (zombie, data) -> {
            if (data.owner() != null && data.decoy() == 0 && (owner == null || owner.equals(data.owner()))) count[0]++;
        });
        return count[0];
    }

    static void summon(Zombie owner, Vec3 place) {
        Zombie zombie = EntityType.ZOMBIE.create(owner.level);
        if (zombie == null) return;
        add(zombie, owner, place, owner.getUUID(), owner.level.getGameTime() + LIFE_TICKS);
        smoke(zombie);
        zombie.playSound(ModSounds.SUMMON, 1, 1);
    }

    // ---- 망자 소환 ----

    public static void raise(Zombie owner, ZombieData ownerData, Vec3 place) {
        Zombie zombie = EntityType.ZOMBIE.create(owner.level);
        if (zombie == null) return;
        int grade = Growth.rollGradeBelow(ownerData.grade(), owner.getRandom());
        Kind kind = Kind.roll(grade, owner.getRandom());
        zombie.moveTo(place.x, place.y, place.z, owner.getYRot(), 0);
        ZombieData data = ZombieData.get(zombie);
        data.forceGrade(grade);
        data.forceKind(kind == Kind.NECROMANCER ? Kind.NORMAL : kind);
        data.makeMinion(owner.getUUID(), 0);
        data.setRaised();
        data.setMaster(ownerData.level(SpecialAbilities.HARD_BONE), ownerData.level(SpecialAbilities.SHARP_CLAW));
        Growth.initialize(zombie, data);
        for (int i = 0; i < Math.min(MAX_EXTRA_ABILITIES, ownerData.level() - 1); i++) Growth.drawAbility(zombie, data, false);
        zombie.setHealth(zombie.getMaxHealth());
        owner.level.addFreshEntity(zombie);
        zombie.setTarget(owner.getTarget());
    }

    private static void eachRaised(Zombie owner, BiConsumer<Zombie, ZombieData> action) {
        Nearby.zombies(owner, COUNT_RANGE, (zombie, data) -> {
            if (data.isRaised() && owner.getUUID().equals(data.owner())) action.accept(zombie, data);
        });
    }

    static void strengthenRaised(Zombie owner, ZombieData ownerData) {
        if (!owner.isAddedToWorld()) return;
        eachRaised(owner, (zombie, data) -> {
            data.setMaster(ownerData.level(SpecialAbilities.HARD_BONE), ownerData.level(SpecialAbilities.SHARP_CLAW));
            ZombieStats.refresh(zombie, data);
        });
    }

    /** [망자의 군주]가 합칠 소환수. 이미 만든 괴물이 있으면 비어 있다. */
    static List<Zombie> mergeable(Zombie owner) {
        if (Lords.crewOf(owner) > 0) return List.of();
        List<Zombie> found = new ArrayList<>();
        eachRaised(owner, (zombie, data) -> {
            if (data.expiresAt() == 0 && zombie.distanceToSqr(owner) <= POWER_RANGE * POWER_RANGE) found.add(zombie);
        });
        found.sort(Comparator.comparingInt((Zombie zombie) -> ZombieData.get(zombie).grade()).reversed());
        return found.subList(0, Math.min(Lords.MOST, found.size()));
    }

    /** 소환수가 모일 자리. 네크로맨서와 조금 떨어진 곳이 좋다. */
    static Vec3 gatheringPlace(Zombie owner) {
        Vec3 place = Motion.randomFloor(owner, 3, 5);
        return place == null ? owner.position() : place;
    }

    /** 합쳐지는 3초 동안 소환수가 한곳으로 끌려간다. */
    static void pull(Zombie owner, ZombieData ownerData) {
        for (Zombie zombie : mergeable(owner)) {
            Vec3 gap = ownerData.lordPlace.subtract(zombie.position()).multiply(1, 0, 1);
            zombie.getNavigation().stop();
            if (gap.length() < 0.8) continue;
            Entity body = zombie.getVehicle() == null ? zombie : zombie.getVehicle();
            double left = Math.max(5, ownerData.castUntil - owner.level.getGameTime());
            Vec3 speed = gap.scale(Math.min(1 / left, 0.4 / gap.length()) * 1.6);
            body.setDeltaMovement(speed.x, body.horizontalCollision ? 0.35 : body.getDeltaMovement().y, speed.z);
            body.hasImpulse = true;
        }
    }

    /** 끝까지 살아서 모인 소환수만 합쳐진다. */
    static void merge(Zombie owner, ZombieData ownerData, int lv) {
        List<Zombie> minions = mergeable(owner).stream()
                .filter(zombie -> zombie.position().distanceToSqr(ownerData.lordPlace) <= GATHER_RANGE * GATHER_RANGE).toList();
        if (Lords.merge(owner, minions, ownerData.lordPlace, lv) == null) {
            owner.playSound(SoundEvents.FIRE_EXTINGUISH, 1, 0.8F);
            return;
        }
        Stage.show(Scene.OVERLORD, owner, null, 0, 0, List.of(ownerData.lordPlace));
    }

    /** 부른 쪽이 레벨업하면 소환수도 능력을 하나씩 얻는다. */
    public static void growRaised(Zombie owner) {
        eachRaised(owner, (zombie, data) -> Growth.drawAbility(zombie, data, true));
    }

    /** 부른 쪽이 죽으면 소환수도 10초 뒤 쓰러진다. */
    static void doomRaised(Zombie owner) {
        eachRaised(owner, (zombie, data) -> data.setExpiresAt(owner.level.getGameTime() + DOOM_TICKS));
    }

    private static void collapse(Zombie zombie, ZombieData data) {
        data.collapsed = true;
        zombie.kill();
    }

    /** 소환수를 부른 좀비. 주변에 없으면 null */
    @Nullable
    public static Zombie ownerOf(Zombie zombie, ZombieData data) {
        Zombie owner = find(zombie, data.owner());
        return owner != null && owner.isAlive() ? owner : null;
    }

    /** 물에 빠져 변하면 번호가 바뀌므로 소환수에게 새 번호를 알려 준다. */
    public static void relinkSummons(UUID oldId, Zombie owner) {
        Nearby.zombies(owner, COUNT_RANGE, (zombie, data) -> {
            if (oldId.equals(data.owner())) data.setOwner(owner.getUUID());
        });
    }

    /** [희생] 가장 가까운 소환수가 피해의 일부를 대신 받는다. 본인이 받을 피해를 돌려준다. */
    static float sacrifice(Zombie owner, ZombieData ownerData, DamageSource source, float damage) {
        int lv = ownerData.level(SpecialAbilities.SACRIFICE);
        if (lv == 0 || source.isBypassInvul()) return damage;
        Zombie[] nearest = {null};
        Nearby.zombies(owner, POWER_RANGE, (zombie, data) -> {
            if (!owner.getUUID().equals(data.owner()) || data.decoy() > 0) return;
            if (nearest[0] == null || zombie.distanceToSqr(owner) < nearest[0].distanceToSqr(owner)) nearest[0] = zombie;
        });
        if (nearest[0] == null) return damage;
        float health = nearest[0].getHealth() * ZombieData.get(nearest[0]).healthScale();
        float moved = Math.min(health, damage * (0.1F + 0.1F * lv));
        // 때린 상대가 없는 피해라서 가시 같은 반격이 발동하지 않는다.
        nearest[0].invulnerableTime = 0;
        nearest[0].hurt(SACRIFICE, moved);
        ModSounds.playRarely(nearest[0], ModSounds.SACRIFICE, 10, 0.8F, 1);
        Stage.show(Scene.SACRIFICE, owner, nearest[0], 0, 0, List.of());
        return damage - moved;
    }

    /** [영혼 수확] 소환수가 죽으면 부른 좀비가 회복한다. */
    static void harvest(Zombie zombie, ZombieData data) {
        if (data.owner() == null || data.decoy() > 0) return;
        Zombie owner = ownerOf(zombie, data);
        ZombieData ownerData = ZombieData.ready(owner);
        if (ownerData == null || owner.distanceToSqr(zombie) > POWER_RANGE * POWER_RANGE) return;
        int lv = ownerData.level(SpecialAbilities.SOUL_HARVEST);
        if (lv == 0 || !ownerData.useCooldown(SpecialAbilities.SOUL_HARVEST, owner.level.getGameTime(), 20)) return;
        float amount = owner.getMaxHealth() * ownerData.healthScale() * (0.02F + 0.02F * lv);
        zombie.playSound(ModSounds.SOUL_HARVEST, 1, 1);
        Stage.show(Scene.HARVEST, zombie, owner, 0, 0, List.of());
        // 희생으로 대신 맞다 죽었을 때는 부른 좀비의 피해 계산이 끝난 뒤에 회복한다.
        TickEndQueue.add(() -> {
            if (owner.isAlive()) Healing.healSelf(owner, ownerData, amount);
        });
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
        twin.playSound(ModSounds.DECOY, 1, 0.8F);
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
                if (i == 0) decoy.playSound(ModSounds.DECOY, 1, 1);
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
        twin.playSound(ModSounds.TWIN_RAGE, 1.5F, 1);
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
