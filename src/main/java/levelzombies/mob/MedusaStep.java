package levelzombies.mob;

import levelzombies.ModSounds;
import levelzombies.ability.Motion;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** 그림자 걸음. 그림자로 녹아들었다가 다른 곳에서 솟는다. 뒤에서 솟는 것은 미리 상대의 그림자에서 눈을 뜬다. */
final class MedusaStep {
    /** 뒤, 오른쪽 옆, 왼쪽 앞. 상대가 보는 쪽에서 돈 각도와 거리 */
    private static final double[][] SPOTS = {{180, 1.9}, {80, 3.4}, {-50, 3.6}};
    private static final double REACH = 3;

    private final Medusa medusa;
    private int spot;
    /** 뒤에서 솟았다. */
    private boolean behind;

    MedusaStep(Medusa medusa) {
        this.medusa = medusa;
    }

    /** spot은 솟을 자리. 0이면 등 뒤다. */
    void start(int spot) {
        this.spot = spot;
        behind = false;
        medusa.start(Medusa.Action.STEP);
        MedusaCue.SINK.show(medusa);
        medusa.playSound(SoundEvents.ENDERMAN_TELEPORT, 0.8F, 0.6F);
    }

    /** 땅속에 있어서 맞지 않는가 */
    static boolean isUnder(int age) {
        return age >= MedusaCue.STEP_GONE && age < MedusaCue.STEP_UP;
    }

    /** 등 뒤를 노리다 막혔으면 참 */
    boolean tick(int age) {
        medusa.setDeltaMovement(0, Math.min(0, medusa.getDeltaMovement().y), 0);
        LivingEntity target = medusa.getTarget();
        if (age == MedusaCue.STEP_AIM && spot == 0 && target != null) {
            behind = true;
            MedusaCue.SHADOW_EYES.show(medusa, target);
        }
        if (age == MedusaCue.STEP_MOVE && target != null) move(target);
        if (age == MedusaCue.STEP_UP) {
            MedusaCue.EMERGE.show(medusa);
            medusa.playSound(ModSounds.MEDUSA_MOLT, 1, 1.4F);
            if (behind) medusa.showClaw();
        }
        return age == MedusaCue.STEP_HIT && behind && target != null && isFoiled(target);
    }

    private void move(LivingEntity target) {
        float base = target.getYRot() + (float) SPOTS[spot][0];
        for (int turn : new int[]{0, 30, -30, 60, -60}) {
            Vec3 way = Vec3.directionFromRotation(0, base + turn).scale(SPOTS[spot][1]);
            Vec3 place = Motion.findFloor(medusa, target.getX() + way.x, target.getZ() + way.z);
            if (place == null || Math.abs(place.y - target.getY()) > 3) continue;
            medusa.teleportTo(place.x, place.y, place.z);
            face(target);
            return;
        }
    }

    private void face(LivingEntity target) {
        Vec3 gap = target.position().subtract(medusa.position());
        float yaw = (float) Math.toDegrees(Math.atan2(-gap.x, gap.z));
        medusa.setYRot(yaw);
        medusa.yBodyRot = medusa.yHeadRot = medusa.yRotO = medusa.yBodyRotO = yaw;
    }

    private boolean isFoiled(LivingEntity target) {
        if (!target.isAlive() || medusa.distanceTo(target) > REACH || !medusa.hasLineOfSight(target)) return false;
        if (target instanceof Player player && medusa.isShielding(player)) {
            MedusaCue.PARRY.show(medusa, player);
            medusa.playSound(SoundEvents.SHIELD_BLOCK, 1, 0.9F);
            return true;
        }
        medusa.strike(target);
        return false;
    }
}
