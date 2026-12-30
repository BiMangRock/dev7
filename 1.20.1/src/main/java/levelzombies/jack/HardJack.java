package levelzombies.jack;

import levelzombies.Harm;
import levelzombies.LevelZombies;
import levelzombies.ModSounds;
import levelzombies.myth.MythDamage;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * 하드 "잭의 서커스에 갇혔다". 갈라지는 대신 스킬마다 싸우는 규칙이 바뀐다.
 * 체력이 다하면 쓰러진 척하다가 커다란 상자에서 거대 잭으로 튀어나온다.
 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public class HardJack extends Jack {
    /** 상대가 마지막으로 쓴 공격. 검정 잭이 따라 한다. */
    enum Style {MELEE, BOW, SKILL}

    private static final Map<LivingEntity, Style> STYLES = new WeakHashMap<>();

    public static final float SIZE = 1.12F;
    private static final EntityDimensions GIANT = EntityDimensions.fixed(3.6F, 6.8F);
    private static final int XP = 400;
    private static final int REST = 24;
    /** 거대 잭의 체력. 처음 체력에 견준 비율이다. */
    private static final float GIANT_HEALTH = 0.4F;

    private static final int WAVE_TICKS = 75;
    private static final double BALL_SPEED = 0.72;
    private static final float BALL_DAMAGE = 10;
    private static final double BALL_WIDTH = 1.5;
    private static final int MIRROR_COUNT = 5;
    private static final double MIRROR_DISTANCE = 7.4;
    private static final int MIRROR_HINT = 45;
    private static final int MIRROR_CARDS = 60;
    private static final int PULL_AT = 26;
    private static final double PULL_RANGE = 1.7;
    private static final float PULL_DAMAGE = 9;
    private static final float CLONE_HEALTH = 40;
    /** 분신 하나가 쓰러질 때 본체가 잃는 체력의 비율 */
    private static final float CLONE_LOSS = 0.03F;

    private static final int CHEER_FULL = 100;
    private static final int CHEER_START = 50;
    /** 관객석까지의 거리 */
    private static final double SEATS = 10.5;

    private static final double SLAM_FRONT = 2.4;
    private static final int SLAM_AT = 22;
    private static final double SLAM_RANGE = 2.8;
    private static final float SLAM_DAMAGE = 13;
    private static final float WAVE_DAMAGE = 8;
    private static final double WAVE_SPEED = 0.42;
    private static final double WAVE_END = 11.5;
    private static final int BITE_AT = 20;
    private static final int BITE_FREE = 80;
    private static final double BITE_REACH = 8.8;
    private static final double BITE_RANGE = 2.3;
    private static final float BITE_DAMAGE = 15;
    private static final float GIANT_ARMOR = 0.35F;
    private static final float NECK_DAMAGE = 1.6F;
    private static final int RED = 0xFF3020;

    private final ServerBossEvent crowd = new ServerBossEvent(Component.translatable("bossbar.levelzombies.crowd"), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_10);
    private int cheer = CHEER_START;
    private float waveYaw;
    private float ballYaw;
    private final Set<LivingEntity> run = new HashSet<>();
    private final List<JackProp> mirrors = new ArrayList<>();
    @Nullable
    private JackProp trueMirror;
    private Vec3 marked = Vec3.ZERO;
    private int clones;
    private boolean encore;
    private boolean lunged;
    private double wave = -1;

    public HardJack(EntityType<? extends HardJack> type, Level level) {
        super(type, level);
        xpReward = XP;
        setSkin(Skin.HARD);
        crowd.setProgress(CHEER_START / 100F);
    }

    public static AttributeSupplier.Builder attributes() {
        return Jack.attributes().add(Attributes.MAX_HEALTH, 420).add(Attributes.ARMOR, 8).add(Attributes.ATTACK_DAMAGE, 8)
                .add(Attributes.MOVEMENT_SPEED, 0.29).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 40);
    }

    // ---- 스킬 고르기 ----

    @Override
    List<Skill> skills() {
        return List.of(Skill.HOOP, Skill.BALL, Skill.MIRRORS, Skill.PUPPET, Skill.CLONES, Skill.RAIN, Skill.CROWD, Skill.JUGGLE, Skill.CARDS, Skill.VANISH);
    }

    @Override
    int restTicks() {
        // 다칠수록 덜 쉰다.
        return REST - (int) (12 * (1 - getHealth() / getMaxHealth()));
    }

    @Override
    boolean leavesPuddles() {
        return true;
    }

    @Override
    float power() {
        return 1.2F;
    }

    /** 쓰러진 척하는 동안에는 음악도 멈춘다. */
    boolean isQuiet() {
        return action() == Action.FAKE_DEATH || action() == Action.BOX_DROP || action() == Action.BOX_SHAKE;
    }

    @Override
    Vec3 placeFor(Skill skill, LivingEntity target) {
        Vec3 gap = position().subtract(target.position()).multiply(1, 0, 1);
        double distance = gap.length();
        Vec3 wanted = switch (skill) {
            case HOOP, CROWD, RAIN -> stage();
            // 달려올 길이 넉넉하게 맞은편 끝에 선다.
            case BALL -> stage().subtract(target.position().subtract(stage()).multiply(1, 0, 1).add(0.01, 0, 0).normalize().scale(STAGE - 1.5));
            case MIRRORS, CLONES, VANISH -> null;
            default -> distance > 3.5 && distance < 10 ? null : target.position().add((distance < 0.1 ? facing() : gap.normalize()).scale(6));
        };
        if (wanted == null) return null;
        Vec3 place = standAt(wanted);
        return place.distanceToSqr(position()) < 1.5 ? null : place;
    }

    @Override
    void begin(Skill skill) {
        rest = restTicks();
        switch (skill) {
            case HOOP -> start(Action.HOOP);
            case BALL -> start(Action.BALL_READY);
            case MIRRORS -> {
                setUpMirrors();
                start(Action.MIRRORS);
            }
            case PUPPET -> start(Action.PULL);
            case CLONES -> {
                puff(level(), position().add(0, 1, 0), 60);
                playSound(ModSounds.JACK_SPLIT, 2, 1);
                Skin[] skins = {Skin.LAUGH, Skin.WEEP, Skin.BLACK};
                clones = skins.length;
                for (int i = 0; i < skins.length; i++) {
                    JackClone.stand(this, skins[i], standAt(position().add(facing().yRot(Mth.TWO_PI / 3 * i).scale(2.5))), CLONE_HEALTH);
                }
                start(Action.CLONES);
            }
            case CROWD -> start(Action.CROWD);
            default -> super.begin(skill);
        }
    }

    @Override
    Action after(Action action) {
        return switch (action) {
            case BALL_READY -> Action.BALL;
            case FAKE_DEATH -> Action.BOX_DROP;
            case BOX_DROP -> Action.BOX_SHAKE;
            case BOX_SHAKE -> Action.POP;
            default -> super.after(action);
        };
    }

    @Override
    void act(Action action, int age) {
        switch (action) {
            case HOOP -> hoops(age);
            case BALL_READY -> {
                if (age <= 4 && getTarget() != null) face(getTarget().position());
                ballYaw = getYRot();
                if (age > 4 && age % 3 == 0) {
                    for (double side : new double[]{-BALL_WIDTH, 0, BALL_WIDTH}) path(position().add(facing().yRot(Mth.HALF_PI).scale(side)), ballYaw, 1, roll(), RED);
                }
                run.clear();
            }
            case BALL -> ball();
            case MIRRORS -> mirrors(age);
            case PULL -> pull(age);
            case CLONES -> {
                if (clones <= 0 || age >= action.ticks - 1) comeBack(clones <= 0);
            }
            case CROWD -> {
                if (age == 24) answer();
            }
            case FAKE_DEATH -> {
                if (age == action.ticks - 1) toCenter();
            }
            case BOX_DROP -> {
                if (age % 4 == 0) ring(level(), stage().add(0, 0.1, 0), 2.6, RED);
                if (age != action.ticks - 1) break;
                playSound(ModSounds.JACK_SLAM, 3, 0.8F);
                dirt(stage(), 60, 1.6);
                for (LivingEntity victim : foes(stage(), 2.4)) {
                    if (strike(victim, 8, this)) push(victim, away(victim).scale(1).add(0, 0.4, 0));
                }
            }
            case BOX_SHAKE -> {
                if (age % 9 == 0) playSound(ModSounds.JACK_RATTLE, 2, 0.6F + age * 0.008F);
                if (age == action.ticks - 1) becomeGiant();
            }
            case SLAM -> slam(age);
            case LUNGE -> lunge(age);
            default -> {
            }
        }
        super.act(action, age);
    }

    @Override
    protected void customServerAiStep() {
        if (isGiant()) setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
        if (wave >= 0) spreadWave();
        // 안 맞고 버티면 환호가 조금씩 차오른다.
        if (getTarget() != null && action() != Action.NONE && tickCount % 20 == 0 && !isQuiet()) applaud(2);
        crowd.setVisible(!isGiant() && !isQuiet());
        super.customServerAiStep();
    }

    private Vec3 away(LivingEntity victim) {
        Vec3 way = victim.position().subtract(position()).multiply(1, 0, 1);
        return way.lengthSqr() < 0.01 ? facing() : way.normalize();
    }

    private void dirt(Vec3 place, int count, double spread) {
        ((ServerLevel) level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SMOOTH_SANDSTONE.defaultBlockState()), place.x, place.y + 0.2, place.z, count, spread, 0.2, spread, 0.1);
    }

    // ---- 불타는 고리 ----

    private void hoops(int age) {
        if (age % WAVE_TICKS != 1 || age > WAVE_TICKS * 2 + 1) return;
        if (age == 1) waveYaw = Math.round(random.nextFloat() * 4) * 90;
        else waveYaw += random.nextBoolean() ? 90 : -90;
        JackProp.hoop(this, waveYaw, (random.nextDouble() - 0.5) * 9);
        playSound(ModSounds.JACK_FIRE, 2, 1);
    }

    // ---- 공 타고 돌진 ----

    /** 무대 끝까지 굴러갈 거리 */
    private double roll() {
        Vec3 way = Vec3.directionFromRotation(0, ballYaw), gap = position().subtract(stage()).multiply(1, 0, 1);
        double along = gap.dot(way), rest = STAGE * STAGE - gap.lengthSqr() + along * along;
        return Math.max(3, -along + Math.sqrt(Math.max(0, rest)));
    }

    private void ball() {
        Vec3 way = Vec3.directionFromRotation(0, ballYaw);
        Vec3 before = position();
        double left = roll();
        move(MoverType.SELF, way.scale(BALL_SPEED));
        setDeltaMovement(Vec3.ZERO);
        setYRot(ballYaw);
        for (LivingEntity victim : foes(position().add(0, 1, 0), BALL_WIDTH)) {
            if (run.add(victim) && strike(victim, BALL_DAMAGE, this)) push(victim, away(victim).scale(0.9).add(0, 0.45, 0));
        }
        if (left > 3.01 && position().distanceToSqr(before) > 0.1) return;
        // 울타리에 부딪쳐 떨어진다.
        playSound(ModSounds.JACK_BUMP, 2, 1);
        dirt(position(), 40, 0.8);
        if (run.isEmpty()) applaud(15);
        start(Action.TIRED);
    }

    // ---- 거울의 방 ----

    private void setUpMirrors() {
        puff(level(), position().add(0, 1, 0), 60);
        playSound(ModSounds.JACK_MIRROR, 2.5F, 1);
        mirrors.clear();
        float turn = random.nextFloat() * 360;
        for (int i = 0; i < MIRROR_COUNT; i++) {
            float yaw = turn + 360F / MIRROR_COUNT * i;
            Vec3 place = stage().add(Vec3.directionFromRotation(0, yaw).scale(MIRROR_DISTANCE));
            mirrors.add(JackProp.mirror(this, new Vec3(place.x, standAt(place).y, place.z), yaw + 180));
        }
        trueMirror = mirrors.get(random.nextInt(MIRROR_COUNT));
    }

    /** 진짜 거울에서만 방울 소리와 금색 물결이 나온다. */
    private void mirrors(int age) {
        LivingEntity target = getTarget();
        mirrors.removeIf(JackProp::isRemoved);
        if (trueMirror == null || trueMirror.isRemoved() || age >= Action.MIRRORS.ticks - 1) {
            breakMirrors(false);
            return;
        }
        if (age % MIRROR_HINT == 25) ModSounds.playAt(level(), trueMirror.position().add(0, 1.5, 0), ModSounds.JACK_TRUE, 1.6F, 1);
        int since = age % MIRROR_HINT - 25;
        if (since >= 0 && since < 12 && since % 3 == 0) ring(level(), trueMirror.position().add(0, 0.12, 0), 0.8 + since * 0.14, 0xFFD040);
        int until = MIRROR_CARDS - age % MIRROR_CARDS;
        if (target == null || until > 14 || until % 4 != 0 && until != 1) return;
        for (JackProp mirror : mirrors) {
            Vec3 from = mirror.position().add(0, 1.1, 0), way = target.position().add(0, 0.8, 0).subtract(from).normalize();
            if (until > 1) path(mirror.position(), (float) Math.toDegrees(Math.atan2(-way.x, way.z)), 1, 7, 0xFFD040);
            else JackProp.card(this, from.add(way), way, false);
        }
        if (until == 1) playSound(ModSounds.JACK_CARD, 2, 1);
    }

    void mirrorHit(JackProp mirror, DamageSource source) {
        if (mirror == trueMirror) {
            breakMirrors(true);
            return;
        }
        playSound(ModSounds.JACK_GLASS, 1.5F, 1.2F);
        applaud(-10);
        if (source.getEntity() instanceof LivingEntity fool) TrickBox.surprise(this, standAt(mirror.position()), fool);
        mirror.vanish();
    }

    private void breakMirrors(boolean found) {
        Vec3 place = trueMirror == null ? stage() : standAt(trueMirror.position().add(stage().subtract(trueMirror.position()).normalize().scale(1.4)));
        List.copyOf(mirrors).forEach(JackProp::vanish);
        mirrors.clear();
        trueMirror = null;
        playSound(ModSounds.JACK_GLASS, 2.5F, 1);
        teleportTo(place.x, place.y, place.z);
        if (found) applaud(20);
        start(found ? Action.TIRED : Action.APPEAR);
    }

    // ---- 인형극 ----

    private void pull(int age) {
        LivingEntity target = getTarget();
        if (age == 1) marked = target == null ? position() : target.position();
        if (age < PULL_AT) {
            if (age % 3 == 1) ring(level(), marked.add(0, 0.12, 0), PULL_RANGE, RED);
            return;
        }
        if (age != PULL_AT) return;
        for (LivingEntity victim : foes(marked, PULL_RANGE)) JackProp.puppet(this, victim);
    }

    /** 끝까지 끌려왔다. */
    void catchPuppet(LivingEntity victim) {
        start(Action.SLAP);
        if (strike(victim, PULL_DAMAGE, this)) push(victim, away(victim).scale(0.8).add(0, 0.35, 0));
    }

    /** 줄이 끊어지면 뒤로 나자빠진다. */
    void puppetFreed() {
        applaud(20);
        if (action() == Action.NONE || action() == Action.PULL) start(Action.TIRED);
    }

    // ---- 분신 셋 ----

    void cloneFell() {
        clones--;
        super.setHealth(Math.max(1, getHealth() - getMaxHealth() * CLONE_LOSS));
        applaud(8);
    }

    private void comeBack(boolean won) {
        level().getEntitiesOfClass(JackClone.class, new AABB(stage(), stage()).inflate(32), clone -> clone.master() == this).forEach(JackClone::vanish);
        Vec3 place = standAt(stage());
        teleportTo(place.x, place.y, place.z);
        puff(level(), position().add(0, 1, 0), 40);
        start(won ? Action.TIRED : Action.APPEAR);
    }

    /** 이 플레이어가 마지막으로 쓴 공격을 기억한다. */
    @SubscribeEvent
    public static void onDamage(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof Jack) || !(event.getSource().getEntity() instanceof Player player)) return;
        STYLES.put(player, event.getSource() instanceof MythDamage ? Style.SKILL : event.getSource().getDirectEntity() instanceof Projectile ? Style.BOW : Style.MELEE);
    }

    static Style styleOf(@Nullable LivingEntity target) {
        return target == null ? Style.MELEE : STYLES.getOrDefault(target, Style.MELEE);
    }

    // ---- 관객 호박 ----

    public int cheer() {
        return cheer;
    }

    /** 잘 피하면 환호가 차오르고 맞으면 줄어든다. 가득 차거나 바닥나면 관객이 던진다. */
    void applaud(int amount) {
        if (isGiant() || level().isClientSide) return;
        cheer = Mth.clamp(cheer + amount, 0, CHEER_FULL);
        crowd.setProgress(cheer / 100F);
        crowd.setColor(cheer >= CHEER_START ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.WHITE);
        if (cheer == CHEER_FULL || cheer == 0) answer();
    }

    private void answer() {
        boolean happy = cheer >= CHEER_START;
        playSound(happy ? ModSounds.JACK_CHEER : ModSounds.JACK_BOO, 3, 1);
        for (LivingEntity one : foes(stage(), STAGE * 1.6)) {
            if (!(one instanceof Player)) continue;
            for (int i = 0; i < 3; i++) {
                if (happy) {
                    Vec3 seat = stage().add(Vec3.directionFromRotation(0, random.nextFloat() * 360).scale(SEATS)).add(0, 3, 0);
                    JackProp.gift(this, seat, one.position().add((random.nextDouble() - 0.5) * 4, 0, (random.nextDouble() - 0.5) * 4));
                } else {
                    JackProp.bomb(this, one.position().add(i == 0 ? Vec3.ZERO : Vec3.directionFromRotation(0, random.nextFloat() * 360).scale(3)));
                }
            }
        }
        cheer = CHEER_START;
        crowd.setProgress(CHEER_START / 100F);
    }

    @Override
    void onStrike(LivingEntity victim) {
        if (victim instanceof Player) applaud(-6);
    }

    // ---- 앙코르 ----

    /** 거대 잭이 되기 전에는 죽지 않는다. */
    @Override
    float floorOf(Phase phase) {
        return isGiant() ? 0 : 1;
    }

    @Override
    boolean nextPhase() {
        if (encore) {
            if (!isGiant()) {
                // 쓰러진 척하는 중에 월드를 닫았다가 다시 열었다.
                toCenter();
                becomeGiant();
                start(Action.POP);
                return true;
            }
            return false;
        }
        if (getHealth() > 1.01F) return false;
        encore = true;
        clearStage();
        start(Action.FAKE_DEATH);
        for (Player player : level().getEntitiesOfClass(Player.class, new AABB(stage(), stage()).inflate(24))) {
            player.displayClientMessage(Component.translatable("message.levelzombies.jack.fake_death"), true);
        }
        return true;
    }

    private void toCenter() {
        puff(level(), position().add(0, 1, 0), 80);
        Vec3 center = stage();
        teleportTo(center.x, center.y, center.z);
        if (getTarget() != null) face(getTarget().position());
    }

    private void becomeGiant() {
        setSkin(Skin.GIANT);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(getAttribute(Attributes.MAX_HEALTH).getBaseValue() * GIANT_HEALTH);
        setFloor(0);
        setHealth(getMaxHealth());
        bossBar.setColor(BossEvent.BossBarColor.PURPLE);
        bossBar.setName(Component.translatable("entity.levelzombies.jack_hard.giant"));
        puff(level(), position().add(0, 4, 0), 120);
        for (LivingEntity victim : foes(position(), 3)) push(victim, away(victim).scale(1.1).add(0, 0.4, 0));
    }

    /** 거대 잭은 상자에서 나오지 못한다. 가까우면 내려치고 멀면 물어뜯는다. */
    @Override
    void chooseAsGiant(LivingEntity target) {
        if (--rest > 0) return;
        rest = 16;
        double distance = position().multiply(1, 0, 1).distanceTo(target.position().multiply(1, 0, 1));
        lunged = distance > 5.5 ? !lunged || random.nextInt(3) > 0 : !lunged && distance > 4;
        start(lunged ? Action.LUNGE : Action.SLAM);
    }

    private void slam(int age) {
        LivingEntity target = getTarget();
        if (age < 12 && target != null) turn(target, 6);
        Vec3 front = position().add(Vec3.directionFromRotation(0, getYRot()).scale(SLAM_FRONT));
        if (age < SLAM_AT && age % 3 == 0) ring(level(), front.add(0, 0.12, 0), SLAM_RANGE, RED);
        if (age != SLAM_AT) return;
        playSound(ModSounds.JACK_SLAM, 3, 1);
        dirt(front, 80, 1.8);
        for (LivingEntity victim : foes(front, SLAM_RANGE)) {
            if (strike(victim, SLAM_DAMAGE, this)) push(victim, away(victim).scale(0.9).add(0, 0.5, 0));
        }
        run.clear();
        wave = SLAM_FRONT;
    }

    /** 바닥을 타고 퍼지는 물결. 뛰어서 넘는다. */
    private void spreadWave() {
        wave += WAVE_SPEED;
        if (wave > WAVE_END) {
            wave = -1;
            return;
        }
        ServerLevel world = (ServerLevel) level();
        BlockParticleOption dirt = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SMOOTH_SANDSTONE.defaultBlockState());
        int count = (int) (wave * 8);
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2 * i / count;
            world.sendParticles(i % 2 == 0 ? dirt : dye(0xFF8420, 1.4F), getX() + Math.cos(angle) * wave, getY() + 0.25, getZ() + Math.sin(angle) * wave, 1, 0.05, 0.15, 0.05, 0);
        }
        for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(WAVE_END, 1, WAVE_END), this::isFoe)) {
            double distance = victim.position().subtract(position()).horizontalDistance();
            if (Math.abs(distance - wave) > 0.5 || victim.getY() - getY() > 0.35 || !run.add(victim)) continue;
            if (strike(victim, WAVE_DAMAGE, this)) push(victim, away(victim).scale(0.4).add(0, 0.4, 0));
        }
    }

    private void lunge(int age) {
        LivingEntity target = getTarget();
        if (age < 12 && target != null) turn(target, 10);
        Vec3 way = Vec3.directionFromRotation(0, getYRot()), mouth = position().add(way.scale(BITE_REACH));
        if (age < BITE_AT && age % 3 == 0) {
            ring(level(), mouth.add(0, 0.12, 0), BITE_RANGE, RED);
            path(position(), getYRot(), 2, BITE_REACH - BITE_RANGE, RED);
        }
        if (age != BITE_AT) return;
        playSound(ModSounds.JACK_BITE, 3, 1);
        dirt(mouth, 60, 1);
        for (LivingEntity victim : foes(mouth, BITE_RANGE)) {
            if (strike(victim, BITE_DAMAGE, this)) push(victim, way.scale(0.6).add(0, 0.5, 0));
        }
        // 목이 지나는 자리. 모델의 목이 놓이는 곳과 같다.
        JackProp.neck(this, position().add(way.scale(3.6)).add(0, 2.4, 0));
        JackProp.neck(this, position().add(way.scale(5.6)).add(0, 2.3, 0));
        JackProp.neck(this, position().add(way.scale(7.4)).add(0, 1, 0));
        JackProp.neck(this, position().add(way.scale(9)));
    }

    private void turn(LivingEntity target, float speed) {
        setYRot(Mth.approachDegrees(getYRot(), yawTo(target.position()), speed));
        yBodyRot = yHeadRot = getYRot();
    }

    void neckHit(DamageSource source, float amount) {
        invulnerableTime = 0;
        super.hurt(source, amount * NECK_DAMAGE);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return super.hurt(source, isGiant() && !Harm.isAbsolute(source) ? amount * GIANT_ARMOR : amount);
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return isGiant() ? GIANT : super.getDimensions(pose);
    }

    // ---- 보스 ----

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        crowd.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        crowd.removePlayer(player);
    }

    @Override
    public boolean isPushable() {
        return !isGiant() && super.isPushable();
    }

    /** 늘어난 목과 상자까지 보이게 한다. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(isGiant() || isQuiet() ? 12 : 2);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Encore", encore);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        encore = tag.getBoolean("Encore");
        if (isGiant()) bossBar.setName(Component.translatable("entity.levelzombies.jack_hard.giant"));
    }
}
