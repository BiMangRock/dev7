package levelzombies.jack;

import levelzombies.ModSounds;
import levelzombies.mob.ModMobs;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/** 잭의 분신. 본체와 따로 스킬을 골라 쓴다. 아무것도 떨어뜨리지 않는다. */
public class JackClone extends Jack {
    private static final int COPY_AT = 13;
    private static final int PURPLE = 0xA068FF;
    private static final double COPY_RANGE = 2.6;
    private static final float COPY_DAMAGE = 7;

    @Nullable
    private Jack master;
    @Nullable
    private Vec3 marked;
    private HardJack.Style style = HardJack.Style.MELEE;

    public JackClone(EntityType<? extends JackClone> type, Level level) {
        super(type, level);
        xpReward = 0;
    }

    static JackClone stand(Jack master, Skin skin, Vec3 place, float health) {
        JackClone clone = new JackClone(ModMobs.JACK_CLONE.get(), master.level());
        clone.master = master;
        clone.setSkin(skin);
        clone.enterTent(master.stage());
        clone.enter(Phase.MAD);
        clone.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        clone.setHealth(health);
        clone.moveTo(place.x, place.y, place.z, master.yBodyRot, 0);
        clone.yBodyRot = clone.yHeadRot = master.yBodyRot;
        clone.setTarget(master.getTarget());
        clone.rest = 20 + master.getRandom().nextInt(20);
        master.level().addFreshEntity(clone);
        puff(master.level(), place.add(0, 1, 0), 40);
        clone.start(Action.APPEAR);
        return clone;
    }

    @Nullable
    Jack master() {
        return master;
    }

    @Override
    boolean isMain() {
        return false;
    }

    @Override
    List<Skill> skills() {
        return switch (skin()) {
            case WEEP -> List.of(Skill.BOX, Skill.VANISH);
            case BLACK -> List.of(Skill.COPY);
            default -> List.of(Skill.JUGGLE, Skill.CARDS);
        };
    }

    @Override
    int restTicks() {
        return master instanceof HardJack ? 45 : 26;
    }

    @Override
    boolean nextPhase() {
        return false;
    }

    @Override
    float power() {
        return master instanceof HardJack ? 1.1F : 1;
    }

    @Override
    void onStrike(LivingEntity victim) {
        if (master != null) master.onStrike(victim);
    }

    // ---- 검정 잭: 따라 하기 ----

    @Override
    void begin(Skill skill) {
        if (skill != Skill.COPY) {
            super.begin(skill);
            return;
        }
        rest = restTicks();
        style = HardJack.styleOf(getTarget());
        marked = getTarget() == null ? position() : getTarget().position();
        start(Action.COPY);
    }

    @Override
    void act(Action action, int age) {
        if (action == Action.COPY && marked != null) copy(age);
        super.act(action, age);
    }

    /** 근접 공격이면 달려들어 베고, 활이면 셋을 쏘고, 신화 무기의 스킬이면 발밑에서 터뜨린다. */
    private void copy(int age) {
        ServerLevel world = (ServerLevel) level();
        Vec3 gap = marked.subtract(position()).multiply(1, 0, 1);
        if (age < COPY_AT) {
            if (age % 3 != 0) return;
            if (style == HardJack.Style.SKILL) ring(level(), marked.add(0, 0.1, 0), COPY_RANGE, PURPLE);
            else path(position(), yawTo(marked), 0.8, Math.max(2, gap.length()), PURPLE);
            return;
        }
        switch (style) {
            case MELEE -> {
                if (age < COPY_AT + 6) setDeltaMovement(gap.scale(0.28).add(0, 0.05, 0));
                if (age != COPY_AT + 6) return;
                setDeltaMovement(Vec3.ZERO);
                Vec3 front = position().add(facing().scale(1.3)).add(0, 1, 0);
                for (int i = -4; i <= 4; i++) {
                    Vec3 arc = position().add(facing().yRot(i * Mth.PI / 9).scale(1.9));
                    world.sendParticles(ParticleTypes.SWEEP_ATTACK, arc.x, getY(0.5), arc.z, 1, 0, 0, 0, 0);
                    dust(arc.add(0, 1, 0), PURPLE, 2, 0.15);
                }
                foes(front, 1.8).forEach(victim -> strike(victim, COPY_DAMAGE, this));
            }
            case BOW -> {
                if (age > COPY_AT + 8 || (age - COPY_AT) % 4 != 0) return;
                JackProp.card(this, position().add(0, 1.2, 0), marked.add(0, 0.8, 0).subtract(position().add(0, 1.2, 0)).normalize(), false);
                playSound(ModSounds.JACK_CARD, 1.5F, 0.8F);
            }
            case SKILL -> {
                if (age != COPY_AT + 4) return;
                world.sendParticles(ParticleTypes.DRAGON_BREATH, marked.x, marked.y + 0.4, marked.z, 90, 1.2, 0.5, 1.2, 0.08);
                ModSounds.playAt(level(), marked, ModSounds.JACK_SLAM, 1.5F, 1.4F);
                foes(marked, COPY_RANGE).forEach(victim -> strike(victim, COPY_DAMAGE + 2, this));
            }
        }
    }

    // ---- 다치기 ----

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && master != null && !(master instanceof HardJack)) master.blueHurt(Math.max(0, getHealth()));
        return hurt;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level().isClientSide || isRemoved()) return;
        if (master instanceof HardJack hard) hard.cloneFell();
        vanish();
    }

    void vanish() {
        if (isRemoved()) return;
        puff(level(), position().add(0, 1, 0), 60);
        playSound(ModSounds.JACK_VANISH, 1.5F, 1);
        discard();
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && !isRemoved() && (master == null || master.isRemoved() || !master.isAlive())) vanish();
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    public boolean shouldDropExperience() {
        return false;
    }
}
