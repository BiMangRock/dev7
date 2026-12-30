package levelzombies.lord;

import levelzombies.Harm;
import levelzombies.LevelZombies;
import levelzombies.ModSounds;
import levelzombies.ability.Motion;
import levelzombies.data.Kind;
import levelzombies.data.ZombieData;
import levelzombies.growth.Growth;
import levelzombies.mob.ModMobs;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/** 좀비들을 모아 망자의 군주를 만든다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class Lords {
    public static final int LEAST = Form.STEP;
    public static final int MOST = 12;
    private static final int MUTANT_CHANCE = 10;
    private static final double RANGE = 64;

    private Lords() {
    }

    /** 이 네크로맨서가 만든 괴물에 뭉쳐 있는 좀비의 수. 괴물이 없으면 0 */
    public static int crewOf(Zombie owner) {
        int count = 0;
        for (DeadLord lord : owner.level().getEntitiesOfClass(DeadLord.class, owner.getBoundingBox().inflate(RANGE), DeadLord::isAlive)) {
            if (owner.getUUID().equals(lord.ownerId())) count += lord.crewSize();
        }
        return count;
    }

    /** 모인 좀비들을 하나로 합친다. 셋보다 적으면 null */
    @Nullable
    public static DeadLord merge(Zombie owner, Gathering gathering, int lv) {
        Mutant mutant = owner.getRandom().nextInt(100) < MUTANT_CHANCE ? Mutant.values()[1 + owner.getRandom().nextInt(Mutant.values().length - 1)] : Mutant.NONE;
        return merge((ServerLevel) owner.level(), owner, gathering.gathered(), gathering.place(), lv, mutant, gathering.rise);
    }

    /** rise가 null이면 일어서는 장면 없이 바로 나타난다. */
    @Nullable
    static DeadLord merge(ServerLevel level, @Nullable Zombie owner, List<Zombie> crew, Vec3 place, int lv, Mutant mutant, @Nullable Rise rise) {
        int total = Math.min(MOST, crew.size());
        if (total < LEAST) return null;
        double health = 0, grade = 0;
        List<DeadLord.Member> members = new ArrayList<>();
        for (Zombie zombie : crew.subList(0, total)) {
            ZombieData data = ZombieData.get(zombie);
            health += zombie.getMaxHealth() * data.healthScale() / total;
            grade += data.grade() / (double) total;
            members.add(DeadLord.pack(zombie));
            zombie.discard();
        }
        double each = health * (0.6 + 0.1 * lv), power = 7 + grade + lv;
        UUID id = owner == null ? null : owner.getUUID();
        DeadLord first;
        if (mutant == Mutant.MIRROR) {
            // 번갈아 나눠 두 쪽의 모습이 비슷하게 한다.
            members.sort((a, b) -> a.kind().compareTo(b.kind()));
            List<DeadLord.Member> left = new ArrayList<>(), right = new ArrayList<>();
            for (int i = 0; i < total; i++) (i % 2 == 0 ? left : right).add(members.get(i));
            Vec3 side = Vec3.directionFromRotation(0, owner == null ? 90 : owner.yBodyRot + 90).scale(1.4);
            first = add(level, left, total, mutant, id, each, power, place.add(side), rise);
            add(level, right, total, mutant, id, each, power, place.subtract(side), rise);
        } else {
            first = add(level, members, total, mutant, id, each, power, place, rise);
        }
        first.sound(mutant == Mutant.NONE ? ModSounds.NECRO_LORD : ModSounds.LORD_MUTANT, 2, 1);
        // 일어서는 동안에는 왕좌가 아직 없다. 다 일어서면 스스로 앉힌다.
        if (rise == null) first.seat();
        return first;
    }

    private static DeadLord add(ServerLevel level, List<DeadLord.Member> crew, int total, Mutant mutant, @Nullable UUID owner, double health, double power, Vec3 place, @Nullable Rise rise) {
        DeadLord lord = new DeadLord(ModMobs.DEAD_LORD.get(), level);
        lord.moveTo(place.x, place.y, place.z, level.random.nextFloat() * 360, 0);
        lord.assemble(crew, total, mutant, owner, health, power);
        if (rise != null) lord.riseUp(rise);
        level.addFreshEntity(lord);
        if (rise == null || mutant != Mutant.NONE) Stage.show(Scene.LORD, lord, 0, (mutant == Mutant.NONE ? LordCue.BORN : LordCue.BORN_WRONG).number());
        return lord;
    }

    /** 바로 나타나게 한다. kinds가 비어 있으면 무작위로 섞는다. 12마리면 앉을 네크로맨서도 부른다. */
    @Nullable
    public static DeadLord summon(ServerLevel level, Vec3 place, float yaw, int total, List<Kind> kinds, Mutant mutant) {
        return merge(level, throne(level, place, yaw, total), crew(level, place, yaw, total, kinds), place, 3, mutant, null);
    }

    /** 소환 알과 명령어. 둘레에 부른 좀비들이 모여 합쳐지는 장면부터 보여 준다. */
    public static void call(ServerLevel level, Vec3 place, float yaw, int total, List<Kind> kinds, Mutant mutant, @Nullable Rise rise) {
        List<Zombie> crew = crew(level, place, yaw, total, kinds);
        for (int i = 0; i < crew.size(); i++) {
            double angle = i * 2.4 + level.random.nextDouble(), far = 3 + total * 0.12 + level.random.nextDouble() * 1.6;
            scatter(crew.get(i), place, angle, far);
        }
        if (crew.isEmpty()) return;
        Zombie owner = throne(level, place, yaw, total);
        if (owner != null) scatter(owner, place, Math.toRadians(yaw + 90), 4.5);
        Gathering.startLoose(owner, crew, place, mutant, rise);
    }

    /** 가운데에서 far만큼 떨어진 바닥으로 옮긴다. 벽이 막고 있으면 가운데에 둔다. */
    private static void scatter(Zombie zombie, Vec3 place, double angle, double far) {
        Vec3 floor = Motion.findFloor(zombie, place.x + Math.sin(angle) * far, place.z + Math.cos(angle) * far);
        if (floor == null) return;
        Vec3 up = new Vec3(0, 0.6, 0);
        ClipContext way = new ClipContext(place.add(up), floor.add(up), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, zombie);
        if (zombie.level().clip(way).getType() != HitResult.Type.MISS) return;
        zombie.moveTo(floor.x, floor.y, floor.z, Rise.yawTo(place.subtract(floor)), 0);
    }

    @Nullable
    private static Zombie throne(ServerLevel level, Vec3 place, float yaw, int total) {
        return total == MOST ? Growth.summon(level, place, yaw, Kind.NECROMANCER.minGrade(), 1, Kind.NECROMANCER, MobSpawnType.COMMAND) : null;
    }

    private static List<Zombie> crew(ServerLevel level, Vec3 place, float yaw, int total, List<Kind> kinds) {
        List<Kind> picked = new ArrayList<>(kinds);
        List<Kind> all = new ArrayList<>(List.of(Kind.TRIDENT, Kind.STORM_TRIDENT, Kind.HEALER, Kind.KILLER, Kind.HORSEMAN, Kind.COMMANDER));
        if (picked.isEmpty()) for (int i = 0; i < 3; i++) picked.add(all.remove(level.random.nextInt(all.size())));
        List<Zombie> crew = new ArrayList<>();
        int[] shares = shares(total, picked.size());
        for (int i = 0; i < picked.size(); i++) for (int k = 0; k < shares[picked.size() - 1 - i]; k++) gather(crew, level, place, yaw, picked.get(i));
        while (crew.size() < total) gather(crew, level, place, yaw, Kind.NORMAL);
        return crew;
    }

    /** 고른 종류마다 몇 마리씩 섞는지 적은 것부터. 나머지는 일반 좀비다. */
    private static int[] shares(int total, int kinds) {
        // 셋은 모두 고른 종류로 채우고, 그보다 많으면 일반 좀비도 섞는다.
        int left = total == LEAST ? total : (int) Math.ceil(total * 0.8);
        int[] shares = new int[kinds];
        for (int i = 0; i < kinds; i++) {
            shares[i] = i == kinds - 1 ? left : (int) Math.ceil(left * 0.5);
            left -= shares[i];
        }
        Arrays.sort(shares);
        return shares;
    }

    private static void gather(List<Zombie> crew, ServerLevel level, Vec3 place, float yaw, Kind kind) {
        Zombie zombie = Growth.summon(level, place, yaw, Math.max(1, kind.minGrade()), 1, kind, MobSpawnType.COMMAND);
        if (zombie != null) crew.add(zombie);
    }

    /** 왕좌에 앉아 있는 동안에는 왕좌가 대신 맞는다. */
    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (!(event.getEntity().getVehicle() instanceof DeadLord lord) || Harm.isAbsolute(event.getSource()) || event.getEntity().level().isClientSide) return;
        event.setCanceled(true);
        lord.hurt(event.getSource(), event.getAmount());
    }
}
