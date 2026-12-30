package levelzombies.hostage;

import levelzombies.dawn.Chapel;
import levelzombies.dawn.DawnPriest;
import levelzombies.dawn.Pilgrim;
import levelzombies.growth.TickEndQueue;
import levelzombies.hostage.Hostage.Captor;
import levelzombies.hostage.Hostage.State;
import levelzombies.mob.Chloris;
import levelzombies.mob.ModMobs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** 보스 곁에 잡힌 사람들을 세우고, 보스가 사라지면 풀어 주거나 치운다. */
public final class Hostages {
    public static final int COUNT = 3;
    private static final double MIN_DISTANCE = 4;
    private static final double MAX_DISTANCE = 8;
    private static final double GAP = 3;
    private static final int TRIES = 60;
    /** 한 보스가 잡아 둘 수 있는 사람의 수 */
    private static final int MOST = 8;
    private static final double MEET_RANGE = 14;
    private static final double LURE_AWAY = 4;
    private static final double RANGE = 64;
    /** 한꺼번에 풀려날 때 한 사람씩 차례로 */
    private static final int RELEASE_GAP = 12;

    /** 무대 가운데에서 잰 자리와 바라보는 쪽. 제단 앞에 나란히 꿇어앉는다. */
    private static final double[][] CHAPEL = {{-5.5, 4.5, 138}, {0, 7, 166}, {5.5, 4.5, 222}};
    private static final double GUARD_SIDE = 1.4;

    private Hostages() {
    }

    // ---- 세우기 ----

    /** 메두사나 클로리스의 둘레에 세운다. 자리가 없으면 적게 선다. */
    public static void plant(LivingEntity boss) {
        Captor captor = boss instanceof Chloris ? Captor.CHLORIS : Captor.MEDUSA;
        List<Vec3> taken = new ArrayList<>();
        for (int slot = 0; slot < COUNT; slot++) {
            Hostage hostage = create(boss, captor, slot);
            Vec3 place = hostage == null ? null : findPlace(boss, hostage, taken);
            if (place == null) continue;
            taken.add(place);
            // 돌이 된 사람은 메두사를 보고 굳었고, 꽃봉오리는 아무 쪽이나 본다.
            Vec3 gap = boss.position().subtract(place);
            float yaw = captor == Captor.CHLORIS ? boss.getRandom().nextFloat() * 360 : (float) Math.toDegrees(Math.atan2(-gap.x, gap.z)) + boss.getRandom().nextInt(50) - 25;
            stand(hostage, place, yaw);
        }
    }

    /** 교주의 제단 앞에 꿇어앉힌다. 신자가 데려간 주민이 있으면 그 사람이 먼저다. */
    public static void kneel(DawnPriest priest, @Nullable Chapel chapel) {
        for (int slot = 0; slot < COUNT; slot++) {
            Hostage hostage = create(priest, Captor.DAWN, slot);
            if (hostage == null) return;
            if (chapel != null) hostage.keep(chapel.takeConvert());
            stand(hostage, priest.on(CHAPEL[slot][0], CHAPEL[slot][1]), (float) CHAPEL[slot][2]);
        }
    }

    /** 곁을 지키는 신도가 서는 자리 */
    public static Vec3 beside(Hostage hostage) {
        return hostage.position().add(hostage.slot() == 0 ? -GUARD_SIDE : GUARD_SIDE, 0, 0.3);
    }

    @Nullable
    private static Hostage create(LivingEntity boss, Captor captor, int slot) {
        Hostage hostage = ModMobs.HOSTAGE.get().create(boss.level());
        if (hostage != null) hostage.bind(boss, captor, slot);
        return hostage;
    }

    private static void stand(Hostage hostage, Vec3 place, float yaw) {
        hostage.moveTo(place.x, place.y, place.z, Mth.wrapDegrees(yaw), 0);
        hostage.yBodyRot = hostage.yBodyRotO = hostage.yHeadRot = hostage.yHeadRotO = hostage.getYRot();
        hostage.level().addFreshEntity(hostage);
    }

    @Nullable
    private static Vec3 findPlace(LivingEntity boss, Hostage hostage, List<Vec3> taken) {
        for (int i = 0; i < TRIES; i++) {
            double angle = boss.getRandom().nextDouble() * Math.PI * 2, distance = MIN_DISTANCE + boss.getRandom().nextDouble() * (MAX_DISTANCE - MIN_DISTANCE);
            Vec3 place = findFloor(boss, hostage, boss.getX() + Math.cos(angle) * distance, boss.getZ() + Math.sin(angle) * distance);
            if (place != null && taken.stream().allMatch(other -> other.distanceToSqr(place) >= GAP * GAP)) return place;
        }
        return null;
    }

    /** 단단한 바닥. 발목까지 잠기는 얕은 물은 괜찮다. */
    @Nullable
    private static Vec3 findFloor(LivingEntity boss, Hostage hostage, double x, double z) {
        Level level = boss.level();
        BlockPos.MutableBlockPos pos = BlockPos.containing(x, boss.getY() + 5, z).mutable();
        if (!level.isLoaded(pos)) return null;
        for (int i = 0; i < 11; i++, pos.move(Direction.DOWN)) {
            if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP) || !level.getFluidState(pos.above()).isEmpty()) continue;
            Vec3 place = new Vec3(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            AABB body = hostage.getDimensions(hostage.getPose()).makeBoundingBox(place);
            if (level.noCollision(hostage, body)) return place;
        }
        return null;
    }

    // ---- 마주친 주민 ----

    /** 데려갈 수 있는가. 아이와, 거래하거나 무언가를 탄 주민은 그냥 둔다. */
    public static boolean canTake(AbstractVillager villager) {
        return villager.isAlive() && !villager.isBaby() && !villager.isTrading() && !villager.isPassenger() && !villager.isSleeping() && !villager.isNoAi() && !Pilgrim.isTalkingTo(villager);
    }

    /** 가장 가까이 보이는 주민 */
    @Nullable
    public static AbstractVillager meet(Mob who, double range) {
        return who.level().getEntitiesOfClass(AbstractVillager.class, who.getBoundingBox().inflate(range, 4, range), villager -> canTake(villager) && who.hasLineOfSight(villager))
                .stream().min(Comparator.comparingDouble(who::distanceToSqr)).orElse(null);
    }

    /** 더 잡아 둘 자리가 있는가 */
    public static boolean hasRoom(LivingEntity boss) {
        return of(boss).size() < MOST;
    }

    /** 하던 일을 멈추고 그리로 걸어가게 한다. */
    public static void call(AbstractVillager villager, Vec3 place) {
        villager.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(place, 0.5F, 0));
        if (villager.position().distanceToSqr(place) < 0.1) villager.getNavigation().stop();
        else villager.getNavigation().moveTo(place.x, place.y, place.z, 0.5);
    }

    /** 눈이 마주친 주민이 선 자리에서 돌이 된다. 잡지 못했으면 null */
    @Nullable
    public static Hostage petrify(LivingEntity medusa, AbstractVillager villager) {
        if (!canTake(villager) || !hasRoom(medusa)) return null;
        return seize(medusa, villager, Captor.MEDUSA, State.SEIZED);
    }

    /** 두건을 씌운 주민이 신자를 따라나선다. */
    @Nullable
    public static Hostage convert(Pilgrim pilgrim, AbstractVillager villager) {
        return seize(pilgrim, villager, Captor.DAWN, State.FOLLOWING);
    }

    @Nullable
    private static Hostage seize(LivingEntity who, AbstractVillager villager, Captor captor, State state) {
        Hostage hostage = create(who, captor, who.getRandom().nextInt(COUNT));
        if (hostage == null) return null;
        Vec3 place = villager.position(), gap = who.position().subtract(place);
        if (!hostage.take(villager)) return null;
        hostage.start(state);
        stand(hostage, place, (float) Math.toDegrees(Math.atan2(-gap.x, gap.z)));
        return hostage;
    }

    /** 주민과 클로리스 사이에 예쁜 꽃을 피워 둔다. 한 번에 한 송이만 핀다. */
    public static boolean lure(LivingEntity chloris) {
        AbstractVillager villager = chloris instanceof Mob mob ? meet(mob, MEET_RANGE) : null;
        if (villager == null || !hasRoom(chloris)) return false;
        if (!chloris.level().getEntitiesOfClass(Hostage.class, chloris.getBoundingBox().inflate(RANGE), other -> other.state() == State.LURE && chloris.getUUID().equals(other.owner())).isEmpty()) return false;
        Hostage flower = create(chloris, Captor.CHLORIS, chloris.getRandom().nextInt(COUNT));
        if (flower == null) return false;
        Vec3 way = chloris.position().subtract(villager.position()).multiply(1, 0, 1);
        way = way.lengthSqr() < 0.1 ? new Vec3(1, 0, 0) : way.normalize();
        for (int turn : new int[]{0, 40, -40, 80, -80, 130, -130}) {
            Vec3 to = villager.position().add(way.yRot((float) Math.toRadians(turn)).scale(LURE_AWAY)), place = findFloor(chloris, flower, to.x, to.z);
            if (place == null || place.subtract(chloris.position()).horizontalDistance() < 3) continue;
            flower.start(State.LURE);
            stand(flower, place, chloris.getRandom().nextFloat() * 360);
            return true;
        }
        return false;
    }

    /** 원래의 주민을 되돌린다. place가 없으면 잡혔던 곳으로 */
    public static void restore(ServerLevel level, CompoundTag kept, @Nullable Vec3 place) {
        Entity villager = EntityType.loadEntityRecursive(kept, level, entity -> entity);
        if (villager == null) return;
        if (place != null) villager.moveTo(place.x, place.y, place.z, villager.getYRot(), 0);
        villager.fallDistance = 0;
        // 멀리 떨어진 마을이면 그 땅부터 불러온다.
        level.getChunk(villager.blockPosition());
        level.addFreshEntity(villager);
    }

    // ---- 보스가 사라지면 ----

    /** 이 보스에게 아직 잡혀 있는 사람들 */
    public static List<Hostage> of(LivingEntity boss) {
        return boss.level().getEntitiesOfClass(Hostage.class, boss.getBoundingBox().inflate(RANGE), hostage -> hostage.isBound() && boss.getUUID().equals(hostage.owner()));
    }

    /** 보스가 쓰러졌다. 남은 사람도 모두 풀려난다. */
    public static void release(LivingEntity boss) {
        int turn = 0;
        for (Hostage hostage : of(boss)) TickEndQueue.add(RELEASE_GAP * turn++, () -> hostage.free(null));
    }

    /** 싸움이 끝나지 않은 채 보스가 떠났다. */
    public static void clear(LivingEntity boss) {
        of(boss).forEach(Hostage::finish);
    }

    /** 예배당이 사라진다. 아직 거기 있는 사람을 모두 보낸다. */
    public static void sweep(ServerLevel level, AABB room) {
        level.getEntitiesOfClass(Hostage.class, room).forEach(Hostage::finish);
    }

    // ---- 선물 ----

    /** 먼저 구한 사람이 많을수록 좋은 선물 */
    static List<ItemStack> gifts(int rescued) {
        List<ItemStack> gifts = new ArrayList<>(List.of(new ItemStack(Items.EMERALD, 3 + 2 * Math.min(rescued, COUNT - 1))));
        if (rescued >= 1) gifts.add(new ItemStack(Items.GOLDEN_APPLE));
        if (rescued >= 2) gifts.add(PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.STRONG_REGENERATION));
        return gifts;
    }
}
