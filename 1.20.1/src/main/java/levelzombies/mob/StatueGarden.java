package levelzombies.mob;

import levelzombies.Shuffle;
import levelzombies.mob.GardenStatue.Fate;
import levelzombies.mob.GardenStatue.Person;
import levelzombies.hostage.Hostage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.RandomSource;

/** 석상 정원. 메두사가 나타날 때 둘레에 겁에 질린 석상들을 세운다. 서 있는 석상은 시선을 막아 준다. */
public final class StatueGarden {
    /** 이지: 풀어 줄 수 있는 석상과 부서지는 석상 */
    private static final int EASY_ALIVE = 2;
    private static final int EASY_OLD = 3;
    /** 하드: 풀어 줄 수 있는 석상, 석상인 척하는 돌 병사, 깰 수 없는 석상 */
    private static final int HARD_ALIVE = 1;
    private static final int HARD_SOLDIERS = 3;
    private static final int HARD_SOLID = 8;
    private static final double MIN_DISTANCE = 4;
    private static final double EASY_DISTANCE = 10;
    private static final double HARD_DISTANCE = 13;
    private static final double GAP = 2.6;
    private static final int TRIES = 60;
    private static final double OWN_RANGE = 48;

    private StatueGarden() {
    }

    private record Figure(@Nullable Person person, @Nullable Fate fate) {
    }

    static void plant(Medusa medusa) {
        RandomSource random = medusa.getRandom();
        boolean hard = medusa instanceof HardMedusa;
        List<Person> free = new ArrayList<>(List.of(Person.HUNTER, Person.BRIDE, Person.VETERAN));
        Shuffle.of(free, random);
        List<Figure> figures = new ArrayList<>();
        for (int i = 0; i < (hard ? HARD_ALIVE : EASY_ALIVE); i++) figures.add(new Figure(free.get(i), Fate.ALIVE));
        // 풀려난 신부가 말하는 약혼자는 언제나 정원에 있고, 풀어 줄 수 없다.
        Fate stuck = hard ? Fate.SOLID : Fate.OLD;
        figures.add(new Figure(Person.GROOM, stuck));
        for (int i = 1; i < (hard ? HARD_SOLID : EASY_OLD); i++) figures.add(new Figure(Person.values()[random.nextInt(Person.values().length)], stuck));
        if (hard) for (int i = 0; i < HARD_SOLDIERS; i++) figures.add(new Figure(null, null));

        List<Vec3> taken = new ArrayList<>();
        Vec3 bride = null;
        for (Figure figure : figures) {
            Vec3 place = figure.person == Person.GROOM && bride != null && figure == figures.get(hard ? HARD_ALIVE : EASY_ALIVE) ? beside(medusa, bride) : null;
            if (place == null) place = findPlace(medusa, taken, hard ? HARD_DISTANCE : EASY_DISTANCE);
            if (place == null) continue;
            taken.add(place);
            if (figure.person == Person.BRIDE && figure.fate == Fate.ALIVE) bride = place;
            stand(medusa, figure, place);
        }
    }

    private static void stand(Medusa medusa, Figure figure, Vec3 place) {
        Mob made;
        if (figure.person == null) made = StoneSoldier.sleeping(medusa.level());
        else {
            GardenStatue statue = ModMobs.GARDEN_STATUE.get().create(medusa.level());
            if (statue != null) statue.setUp(figure.person, figure.fate, medusa);
            made = statue;
        }
        if (made == null) return;
        // 마지막으로 본 것이 메두사라서 모두 그쪽을 보고 굳었다.
        Vec3 gap = medusa.position().subtract(place);
        float yaw = (float) Math.toDegrees(Math.atan2(-gap.x, gap.z)) + medusa.getRandom().nextInt(50) - 25;
        made.moveTo(place.x, place.y, place.z, yaw, 0);
        made.yBodyRot = made.yBodyRotO = made.yHeadRot = made.yHeadRotO = yaw;
        medusa.level().addFreshEntity(made);
    }

    // ---- 자리 찾기 ----

    @Nullable
    private static Vec3 findPlace(Medusa medusa, List<Vec3> taken, double most) {
        RandomSource random = medusa.getRandom();
        for (int i = 0; i < TRIES; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = MIN_DISTANCE + random.nextDouble() * (most - MIN_DISTANCE);
            Vec3 place = findFloor(medusa, medusa.getX() + Math.cos(angle) * distance, medusa.getZ() + Math.sin(angle) * distance);
            if (place != null && taken.stream().allMatch(other -> other.distanceToSqr(place) >= GAP * GAP)) return place;
        }
        return null;
    }

    @Nullable
    private static Vec3 beside(Medusa medusa, Vec3 bride) {
        Vec3 side = medusa.position().subtract(bride).multiply(1, 0, 1).normalize().scale(1.7);
        for (int turn : new int[]{60, -60, 100, -100, 20, 180}) {
            Vec3 way = side.yRot((float) Math.toRadians(turn));
            Vec3 place = findFloor(medusa, bride.x + way.x, bride.z + way.z);
            if (place != null) return place;
        }
        return null;
    }

    /** 단단한 바닥. 늪이라서 발목까지 잠기는 얕은 물은 괜찮다. */
    @Nullable
    private static Vec3 findFloor(Medusa medusa, double x, double z) {
        Level level = medusa.level();
        BlockPos.MutableBlockPos pos = BlockPos.containing(x, medusa.getY() + 5, z).mutable();
        if (!level.isLoaded(pos)) return null;
        for (int i = 0; i < 11; i++, pos.move(Direction.DOWN)) {
            if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP) || !level.getFluidState(pos.above()).isEmpty()) continue;
            Vec3 place = new Vec3(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            if (level.noCollision(ModMobs.GARDEN_STATUE.get().getAABB(place.x, place.y, place.z))) return place;
        }
        return null;
    }

    // ---- 엄폐 ----

    /** 돌이 되어 서 있는가. 정원의 석상, 아직 눈을 안 뜬 돌 병사, 돌이 된 사람, 대리석 메두사의 기둥이다. */
    static boolean isStanding(Entity entity) {
        return entity instanceof StonePillar pillar && pillar.isStanding()
                || entity instanceof GardenStatue statue && statue.state() == GardenStatue.State.STANDING
                || entity instanceof StoneSoldier soldier && soldier.action() == StoneSoldier.Action.STATUE
                || entity instanceof Hostage hostage && hostage.isStatue();
    }

    /** 두 눈 사이를 서 있는 석상이 가리는가 */
    public static boolean hides(Level level, Vec3 from, Vec3 to) {
        return !level.getEntitiesOfClass(Entity.class, new AABB(from, to).inflate(1),
                entity -> isStanding(entity) && entity.getBoundingBox().inflate(0.1).clip(from, to).isPresent()).isEmpty();
    }

    static void clear(Medusa medusa) {
        medusa.level().getEntitiesOfClass(GardenStatue.class, medusa.getBoundingBox().inflate(OWN_RANGE), statue -> medusa.getUUID().equals(statue.owner()))
                .forEach(Entity::discard);
    }
}
