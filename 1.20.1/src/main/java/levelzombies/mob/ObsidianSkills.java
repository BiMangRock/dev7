package levelzombies.mob;

import levelzombies.mob.Medusa.Action;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;

/** 흑요석 메두사: 그림자 분신, 그림자 걸음, 눈빛 광선 */
final class ObsidianSkills {
    private static final int SPLIT_AT = 19;
    /** 셋 가운데 하나가 다음 스킬을 쓸 때까지 */
    private static final int TURN_TICKS = 34;

    private final HardMedusa medusa;
    private final MedusaBeam beam;
    private final MedusaStep step;
    private int turn;
    private int turnCooldown;
    /** 사람이 깨뜨린 가짜의 수 */
    private int broken;

    ObsidianSkills(HardMedusa medusa) {
        this.medusa = medusa;
        beam = new MedusaBeam(medusa);
        step = new MedusaStep(medusa);
    }

    List<ShadeMedusa> shades() {
        return medusa.level().getEntitiesOfClass(ShadeMedusa.class, medusa.getBoundingBox().inflate(64), shade -> shade.isOf(medusa));
    }

    void forget() {
        shades().forEach(shade -> shade.vanish(false));
    }

    /** 가짜가 있으면 셋이 차례로 하나씩 쓰고, 없으면 혼자 돌아가며 쓴다. */
    boolean choose(LivingEntity target) {
        List<ShadeMedusa> shades = shades();
        if (shades.isEmpty()) return medusa.skillReady() && alone(target);
        if (--turnCooldown > 0 || shades.stream().anyMatch(shade -> shade.action() != Action.NONE)) return false;
        turnCooldown = TURN_TICKS;
        List<Medusa> three = new ArrayList<>(shades);
        three.add(medusa);
        Medusa caster = three.get(medusa.getRandom().nextInt(three.size()));
        switch (turn++ % 3) {
            case 0 -> cast(caster, target);
            case 1 -> walkShadow(shades);
            default -> {
                if (caster.canGaze(target)) caster.beginGaze();
                else cast(caster, target);
            }
        }
        return true;
    }

    private void cast(Medusa caster, LivingEntity target) {
        if (caster.distanceTo(target) <= MedusaBeam.RANGE && caster.hasLineOfSight(target)) caster.start(Action.BEAM);
    }

    private boolean alone(LivingEntity target) {
        boolean seen = medusa.distanceTo(target) <= MedusaBeam.RANGE && medusa.hasLineOfSight(target);
        switch (medusa.turn() % 4) {
            case 0 -> medusa.start(Action.SPLIT);
            case 1, 3 -> {
                if (!seen) return false;
                medusa.start(Action.BEAM);
            }
            default -> step.start(medusa.getRandom().nextInt(3));
        }
        medusa.useSkill(medusa.turn() % 4 == 0 ? 60 : 150);
        return true;
    }

    /** 셋이 함께 녹아들어 저마다 다른 자리에서 솟는다. 누가 등 뒤로 갈지는 알 수 없다. */
    private void walkShadow(List<ShadeMedusa> shades) {
        int first = medusa.getRandom().nextInt(3);
        step.start(first);
        for (ShadeMedusa shade : shades) shade.walkShadow(++first % 3);
    }

    void onShadeBroken() {
        broken++;
        if (broken < 2 || !shades().isEmpty()) return;
        broken = 0;
        medusa.stagger(Action.DAZE);
    }

    void act(Action action, int age) {
        switch (action) {
            case SPLIT -> {
                if (age == 1) MedusaCue.SPLIT.show(medusa);
                if (age != SPLIT_AT) return;
                broken = 0;
                turn = 0;
                turnCooldown = 40;
                for (int side : new int[]{-1, 1}) ShadeMedusa.split(medusa, medusa.facing().yRot(side * Mth.HALF_PI));
            }
            case BEAM -> beam.tick(age);
            case STEP -> {
                if (step.tick(age)) medusa.stagger(Action.FOILED);
            }
            default -> {
            }
        }
    }
}
