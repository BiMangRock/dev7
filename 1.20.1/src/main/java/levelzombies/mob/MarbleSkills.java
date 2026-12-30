package levelzombies.mob;

import levelzombies.ModSounds;
import levelzombies.ability.Motion;
import levelzombies.mob.Medusa.Action;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** 대리석 메두사: 돌의 정원, 일어나라, 기둥에서의 부활 */
final class MarbleSkills {
    static final int PILLARS = 5;
    private static final int SLAM_AT = 16, RISE_AFTER = 8;
    private static final int CALL_AT = 14, SOLDIERS_AT = 40;
    private static final double GAP = 3;
    private static final float HEAL_PER_PILLAR = 0.05F, MOST_HEALED = 0.15F;
    private static final double RANGE = 22;

    private final HardMedusa medusa;
    private StonePillar gate;
    private List<Vec3> places = List.of();

    MarbleSkills(HardMedusa medusa) {
        this.medusa = medusa;
    }

    /** 서 있는 자기 기둥. 가까운 것부터 */
    List<StonePillar> pillars() {
        List<StonePillar> found = medusa.level().getEntitiesOfClass(StonePillar.class, medusa.getBoundingBox().inflate(48), pillar -> pillar.isOf(medusa) && pillar.isStanding());
        found.sort(Comparator.comparingDouble(medusa::distanceToSqr));
        return found;
    }

    boolean choose(LivingEntity target) {
        if (!medusa.skillReady() || medusa.distanceTo(target) > RANGE) return false;
        List<StonePillar> pillars = pillars();
        // 되살아날 기회가 지나기 전에는 기둥을 다시 세우지 않는다.
        if (pillars.isEmpty() && medusa.mayPlant()) {
            medusa.start(Action.GARDEN);
            medusa.useSkill(110);
            return true;
        }
        if (pillars.isEmpty() || StoneSoldier.room(medusa, HardMedusa.MARBLE_SOLDIERS) == 0) return false;
        medusa.start(Action.ARISE);
        medusa.useSkill(260);
        return true;
    }

    void act(Action action, int age) {
        switch (action) {
            case GARDEN -> garden(age);
            case ARISE -> arise(age);
            case REVIVE -> revive(age);
            case DENIED -> {
                if (age == 1) MedusaCue.DENIED.show(medusa);
                if (age == 30) medusa.playSound(ModSounds.MEDUSA_BALD, 1.6F, 0.8F);
            }
            default -> {
            }
        }
    }

    // ---- 돌의 정원 ----

    private void garden(int age) {
        if (age == 1) places = findPlaces();
        if (age != SLAM_AT) return;
        medusa.planted();
        medusa.playSound(SoundEvents.GENERIC_EXPLODE, 1.2F, 0.7F);
        MedusaCue.CRACKS.show(medusa, 0, places);
        for (int i = 0; i < places.size(); i++) StonePillar.raise(medusa, places.get(i), RISE_AFTER + 2 * i);
    }

    /** 첫 기둥은 상대와의 사이에, 나머지는 둘레에 선다. 사람이 지은 블록이 있는 자리에는 서지 않는다. */
    private List<Vec3> findPlaces() {
        List<Vec3> found = new ArrayList<>();
        LivingEntity target = medusa.getTarget();
        Vec3 there = target == null ? medusa.position().add(medusa.facing().scale(6)) : target.position();
        Vec3 way = there.subtract(medusa.position()).multiply(1, 0, 1);
        double far = Math.max(5, Math.min(9, way.length()));
        double front = Math.atan2(way.x, way.z);
        for (int i = 0; i < PILLARS; i++) {
            for (int attempt = 0; attempt < 14; attempt++) {
                double angle = front + i * Math.PI * 2 / PILLARS + (attempt % 2 == 0 ? 1 : -1) * attempt * 0.09;
                double away = (i == 0 ? far * 0.62 : far * 0.9) + attempt * 0.25;
                Vec3 place = Motion.findFloor(medusa, medusa.getX() + Math.sin(angle) * away, medusa.getZ() + Math.cos(angle) * away);
                if (place == null || found.stream().anyMatch(other -> other.distanceTo(place) < GAP)) continue;
                if (!medusa.level().noCollision(ModMobs.STONE_PILLAR.get().getAABB(place.x, place.y + 0.05, place.z))) continue;
                found.add(place);
                break;
            }
        }
        return found;
    }

    // ---- 일어나라 ----

    private void arise(int age) {
        if (age == CALL_AT) {
            medusa.say(HardMedusa.Line.ARISE);
            medusa.playSound(ModSounds.MEDUSA_RISE, 2, 1.3F);
            MedusaCue.CALL.show(medusa, 0, pillars().stream().map(StonePillar::position).toList());
        }
        if (age != SOLDIERS_AT) return;
        int room = StoneSoldier.room(medusa, HardMedusa.MARBLE_SOLDIERS);
        for (StonePillar pillar : pillars()) {
            if (room-- <= 0) break;
            pillar.open();
            StoneSoldier.arise(medusa, pillar);
        }
    }

    // ---- 부활 ----

    /** 체력이 20%에 닿았다. 기둥이 있으면 되살아나고 없으면 비틀거린다. */
    void meetFate() {
        List<StonePillar> pillars = pillars();
        gate = pillars.isEmpty() ? null : pillars.get(pillars.size() - 1);
        medusa.start(gate == null ? Action.DENIED : Action.REVIVE);
    }

    private void revive(int age) {
        medusa.setDeltaMovement(0, Math.min(0, medusa.getDeltaMovement().y), 0);
        if (gate == null) return;
        if (age == 1) {
            List<Vec3> places = new ArrayList<>(List.of(gate.position()));
            for (StonePillar pillar : pillars()) if (pillar != gate) places.add(pillar.position());
            MedusaCue.CRUMBLE.show(medusa, 0, places);
            medusa.playSound(ModSounds.STONE_BREAK, 2, 0.6F);
        }
        if (age == MedusaCue.REVIVE_MOVE) {
            // 가는 사이에 그 기둥이 깨졌으면 다른 기둥으로 간다.
            if (!gate.isStanding()) {
                List<StonePillar> left = pillars();
                if (left.isEmpty()) {
                    gate = null;
                    medusa.start(Action.DENIED);
                    return;
                }
                gate = left.get(left.size() - 1);
            }
            medusa.teleportTo(gate.getX(), gate.getY(), gate.getZ());
        }
        if (age != MedusaCue.REVIVE_OUT) return;
        float healed = Math.min(MOST_HEALED, HEAL_PER_PILLAR * Math.max(1, pillars().size()));
        medusa.setHealth(medusa.getHealth() + medusa.getMaxHealth() * healed);
        MedusaCue.REVIVED.show(medusa);
        gate.discard();
        gate = null;
        medusa.playSound(ModSounds.STONE_BREAK, 2, 0.9F);
        medusa.playSound(ModSounds.MEDUSA_RISE, 2, 1);
    }

    void forget() {
        medusa.level().getEntitiesOfClass(StonePillar.class, medusa.getBoundingBox().inflate(48), pillar -> pillar.isOf(medusa)).forEach(StonePillar::crumble);
    }
}
