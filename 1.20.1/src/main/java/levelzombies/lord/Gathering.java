package levelzombies.lord;

import levelzombies.LevelZombies;
import levelzombies.ModSounds;
import levelzombies.ability.Minions;
import levelzombies.net.Stage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** 좀비들이 한곳으로 모이는 3초. 네크로맨서의 [망자의 군주]와, 소환 알과 명령어가 함께 쓴다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class Gathering {
    /** 다 모였을 때 가운데에서 이만큼 안에 있어야 합쳐진다. */
    private static final double RANGE = 5;
    /** 네크로맨서 없이 모이는 것들 */
    private static final List<Gathering> LOOSE = new ArrayList<>();

    private final List<Zombie> crew;
    private final Vec3 place;
    public final Rise rise;
    private int age;
    private Runnable end = () -> { };

    private Gathering(List<Zombie> crew, Vec3 place, Rise rise) {
        this.crew = List.copyOf(crew);
        this.place = place;
        this.rise = rise;
    }

    /** 모이기 시작한다. 이제부터 3초 동안 매 틱 pull을 부른다. */
    public static Gathering start(@Nullable Zombie owner, List<Zombie> crew, Vec3 place) {
        return start(owner, crew, place, Rise.pick(crew.get(0).getRandom()));
    }

    private static Gathering start(@Nullable Zombie owner, List<Zombie> crew, Vec3 place, Rise rise) {
        Zombie first = crew.get(0);
        Gathering gathering = new Gathering(crew, place, rise);
        for (Zombie zombie : crew) Minions.hush(zombie, Rise.GATHER_TICKS + 1);
        Stage.gather(owner == null ? first : owner, owner, place, Rise.GATHER_TICKS / 20.0, gathering.rise.ordinal(), crew);
        return gathering;
    }

    /** 네크로맨서의 능력이 아니어도 스스로 모여 합쳐진다. rise가 null이면 무작위로 고른다. */
    static void startLoose(@Nullable Zombie owner, List<Zombie> crew, Vec3 place, Mutant mutant, @Nullable Rise rise) {
        if (owner != null) Minions.hush(owner, Rise.GATHER_TICKS + Rise.STAND_TICKS);
        Gathering gathering = rise == null ? start(owner, crew, place) : start(owner, crew, place, rise);
        gathering.end = () -> {
            List<Zombie> left = gathering.gathered();
            if (Lords.merge((ServerLevel) crew.get(0).level(), owner, left, place, 3, mutant, gathering.rise) == null && !left.isEmpty()) {
                left.get(0).playSound(ModSounds.MERGE_FAIL, 1.2F, 1);
            }
        };
        LOOSE.add(gathering);
    }

    Vec3 place() {
        return place;
    }

    /** 가운데로 끌려간다. */
    public void pull() {
        age++;
        for (int i = 0; i < crew.size(); i++) {
            Zombie zombie = crew.get(i);
            if (!zombie.isAlive()) continue;
            Vec3 gap = place.subtract(zombie.position()).multiply(1, 0, 1);
            Entity body = zombie.getVehicle() == null ? zombie : zombie.getVehicle();
            zombie.getNavigation().stop();
            if (rise.holds(i, crew.size(), age)) {
                body.setDeltaMovement(0, Math.min(0, body.getDeltaMovement().y), 0);
                continue;
            }
            if (gap.length() < 0.8) continue;
            zombie.setYRot(Rise.yawTo(gap));
            zombie.yBodyRot = zombie.yHeadRot = zombie.getYRot();
            double left = Math.max(5, Rise.GATHER_TICKS - age);
            Vec3 speed = gap.scale(Math.min(1 / left, 0.4 / gap.length()) * 1.6);
            body.setDeltaMovement(speed.x, body.horizontalCollision ? 0.35 : body.getDeltaMovement().y, speed.z);
            body.hasImpulse = true;
        }
    }

    /** 끝까지 살아서 모인 좀비. 땅속으로 끌려간 좀비는 그 자리에서 합쳐진다. */
    public List<Zombie> gathered() {
        List<Zombie> left = new ArrayList<>();
        for (int i = 0; i < crew.size(); i++) {
            Zombie zombie = crew.get(i);
            if (zombie.isAlive() && (rise.holds(i, crew.size(), age) || zombie.position().distanceToSqr(place) <= RANGE * RANGE)) left.add(zombie);
        }
        return left;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.START || LOOSE.isEmpty()) return;
        for (Gathering gathering : List.copyOf(LOOSE)) {
            if (gathering.crew.get(0).level() != event.level) continue;
            gathering.pull();
            if (gathering.age < Rise.GATHER_TICKS) continue;
            LOOSE.remove(gathering);
            gathering.end.run();
        }
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        LOOSE.clear();
    }
}
