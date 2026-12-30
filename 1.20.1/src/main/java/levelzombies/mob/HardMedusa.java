package levelzombies.mob;

import levelzombies.Harm;
import levelzombies.ModSounds;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** 메두사 하드. 체력이 줄면 허물을 벗어 흑요석, 에메랄드, 대리석의 차례로 모습과 기술이 바뀐다. */
public class HardMedusa extends Medusa {
    /** 머리 위에 떠오르는 말 */
    public enum Line {
        OBSIDIAN, EMERALD, MARBLE, ARISE;

        public static final int TICKS = 60;

        public String key() {
            return "levelzombies.medusa.say." + name().toLowerCase(Locale.ROOT);
        }
    }

    /** 머리에 붙어 있는 뱀. 한 마리가 한 비트다. */
    private static final EntityDataAccessor<Integer> HAIR = SynchedEntityData.defineId(HardMedusa.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FORM = SynchedEntityData.defineId(HardMedusa.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SAID = SynchedEntityData.defineId(HardMedusa.class, EntityDataSerializers.INT);
    private static final int MOST_HEADS = MedusaForm.EMERALD.heads;
    /** 떨어지는 동작이 앞의 것부터 뽑는다. 처음 셋과 여덟은 동작 파일이 뽑는 뱀이다. */
    private static final int[] SHED_ORDER = {2, 3, 0, 5, 4, 1, 7, 6, 9, 8, 11, 10};
    private static final int[] SHED_MANY = {2, 3, 0, 8, 13, 14, 17, 20, 1, 5, 9, 11, 15, 18, 21, 23, 4, 6, 7, 10, 12, 16, 19, 22};
    private static final int SHED_AT = 15;
    /** 알과 웅덩이에서 나와 한꺼번에 돌아다닐 수 있는 새끼 뱀의 수 */
    static final int MAX_SMALL = 18;
    static final int MARBLE_SOLDIERS = 8;
    private static final int REGROW_TICKS = 400;
    private static final int GROWING_TICKS = 40;
    private static final float WEAK_DAMAGE = 2;
    /** 갓 벗은 피부는 여리다. */
    private static final float SOFT_DAMAGE = 1.5F;
    private static final int SOFT_TICKS = 60;
    /** 스물네 마리를 모두 잃으면 더 오래 기절한다. */
    private static final int LONG_BALD_TICKS = 160;
    private static final int DENIED_STANDS = 30;
    private static final float SPEED_PER_SNAKE = 0.025F;
    private static final int MOST_SPEED = 12;
    private static final int MOST_BITE = 3;
    private static final UUID SPEED_ID = UUID.fromString("5c0c7a0e-6b0f-4d0e-9d4e-2f1f6f0f1c12");
    private static final float SHUT_CHANCE = 0.4F;
    /** 흑요석은 진짜 시선 다음에 거의 늘 속인다. */
    private static final float OFTEN_SHUT_CHANCE = 0.85F;
    private static final float MARBLE_GAZE = 1.35F;
    private static final float MARBLE_TURN = 4;
    /** 대리석이 할퀼 수 있는 앞쪽의 각도 */
    private static final double MARBLE_FRONT = Math.cos(Math.toRadians(80));
    /** 눈이 감겨 있는 동안. 고개 숙인 뱀을 볼 시간을 준 뒤부터 센다. */
    private static final int SHUT_START = 24;
    private static final int SHUT_END = 66;
    private static final int TEAR_AT = (int) (MedusaCue.TEAR * 20);
    private static final int SAY_AT = TEAR_AT + 18;
    /** 이만큼 남으면 되살아날 기둥이 금빛으로 갈라진다. */
    private static final float WARN_AT = 0.25F;
    private static final byte CLAW_EVENT = 71;

    private final int[] regrow = new int[MOST_HEADS];
    /** 이 모습에서 뱀을 떨어뜨린 횟수 */
    private int shed;
    private int living;
    /** 살아 있는 머리 뱀이 있었다. 모두 잡으면 머리가 빈다. */
    private boolean hadSnakes;
    private boolean feinted;
    /** 되살아날 기회가 지나갔다. */
    private boolean revived;
    private boolean planted;
    /** 정해 둔 체력 아래로도 내려간다. 명령이나 공허로 죽을 때다. */
    private boolean mortal;
    private int softLeft;
    private int skillCooldown = 100;
    private int turn;
    private boolean gazeHeld;
    private final ObsidianSkills obsidian = new ObsidianSkills(this);
    private final EmeraldSkills emerald = new EmeraldSkills(this);
    private final MarbleSkills marble = new MarbleSkills(this);
    /** 화면 쪽에서 할퀴기 시작한 때, 말을 시작한 때, 뱀이 새로 난 때 */
    public int clawStart = -100;
    private int saidAt = -1000;
    /** 화면 쪽에서 모습이 바뀐 때 */
    private int tornAt = -1;
    private final int[] grownAt = new int[MOST_HEADS];
    private int shownHair = MedusaForm.OBSIDIAN.allHair();

    public HardMedusa(EntityType<? extends HardMedusa> type, Level level) {
        super(type, level);
        xpReward = 300;
        bossBar.setColor(BossEvent.BossBarColor.PURPLE);
        Arrays.fill(grownAt, -GROWING_TICKS);
        moveControl = new MoveControl(this) {
            /** 대리석은 몸을 천천히 돌려서 등이 빈다. */
            @Override
            protected float rotlerp(float from, float to, float most) {
                return super.rotlerp(from, to, form() == MedusaForm.MARBLE ? MARBLE_TURN : most);
            }
        };
    }

    public static AttributeSupplier.Builder attributes() {
        return Medusa.attributes().add(Attributes.MAX_HEALTH, 400).add(Attributes.ARMOR, 10).add(Attributes.ATTACK_DAMAGE, 10)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 40).add(ForgeMod.SWIM_SPEED.get(), 3);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(HAIR, MedusaForm.OBSIDIAN.allHair());
        entityData.define(FORM, 0);
        entityData.define(SAID, -1);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new GoRoundGoal());
    }

    // ---- 나타나기 ----

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor world, DifficultyInstance difficulty, MobSpawnType type,
                                        @Nullable SpawnGroupData group, @Nullable CompoundTag tag) {
        start(Action.RISE);
        return super.finalizeSpawn(world, difficulty, type, group, tag);
    }

    /** 불러낸 메두사는 멀어져도 사라지지 않는다. */
    @Override
    public boolean removeWhenFarAway(double distanceSquared) {
        return false;
    }

    // ---- 모습 ----

    public MedusaForm form() {
        return MedusaForm.values()[entityData.get(FORM)];
    }

    /** 그 모습의 처음으로 만든다. */
    private void become(MedusaForm form) {
        entityData.set(FORM, form.ordinal());
        entityData.set(HAIR, form.allHair());
        shed = 0;
        hadSnakes = false;
        living = 0;
        turn = 0;
        colorBar();
    }

    private void colorBar() {
        bossBar.setColor(switch (form()) {
            case OBSIDIAN -> BossEvent.BossBarColor.PURPLE;
            case EMERALD -> BossEvent.BossBarColor.GREEN;
            case MARBLE -> BossEvent.BossBarColor.YELLOW;
        });
    }

    /** 이 모습에서는 체력이 여기서 한 번 멈춘다. */
    private float floor() {
        return mortal ? 0 : getMaxHealth() * (form() != MedusaForm.MARBLE ? form().until : revived ? 0 : MedusaForm.REVIVE_AT);
    }

    private boolean isAtFloor() {
        float floor = floor();
        return floor > 0 && getHealth() <= floor;
    }

    /** 아무리 센 무기로 때려도 세 모습을 차례로 거친다. */
    @Override
    public void setHealth(float health) {
        super.setHealth(level() != null && !level().isClientSide ? Math.max(health, floor()) : health);
    }

    private void slough(int age) {
        setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
        if (age == 1) {
            // 그림자 분신, 독 웅덩이, 떨어진 뱀은 함께 껍질이 되어 사라진다. 돌이 된 것과 돌 병사는 남는다.
            obsidian.forget();
            emerald.forget();
            snakesOf().forEach(HeadSnake::wither);
        }
        if (age == TEAR_AT) {
            MedusaCue.SLOUGH.show(this, form().ordinal(), List.of());
            become(form().next());
            clearFire();
            removeAllEffects();
            playSound(ModSounds.MEDUSA_MOLT, 2, 0.7F);
        }
        if (age == SAY_AT) say(Line.values()[form().ordinal()]);
    }

    /** 화면 쪽에서, 이번 허물이 이미 찢어졌는가 */
    public boolean isTorn() {
        return tornAt > actionStart() + TEAR_AT / 2;
    }

    void say(Line line) {
        entityData.set(SAID, line.ordinal() + Line.values().length * (entityData.get(SAID) / Line.values().length + 1));
    }

    /** 머리 위에 떠 있는 말. 다 사라졌으면 null */
    @Nullable
    public Line said() {
        return entityData.get(SAID) < 0 || tickCount - saidAt >= Line.TICKS ? null : Line.values()[entityData.get(SAID) % Line.values().length];
    }

    public int saidAt() {
        return saidAt;
    }

    // ---- 머리의 뱀 ----

    private boolean hasHair(int index) {
        return (entityData.get(HAIR) >> index & 1) == 1;
    }

    private void setHair(int index, boolean there) {
        int bit = 1 << index;
        entityData.set(HAIR, there ? entityData.get(HAIR) | bit : entityData.get(HAIR) & ~bit);
        if (!there) regrow[index] = REGROW_TICKS;
    }

    public int hairCount() {
        return Integer.bitCount(entityData.get(HAIR));
    }

    /** 화면에 그릴 뱀의 크기. 새로 난 뱀은 조금씩 자란다. */
    public float hairSize(int index, float partial) {
        return hasHair(index) ? Mth.clamp((tickCount - grownAt[index] + partial) / GROWING_TICKS, 0, 1) : 0;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (!level().isClientSide || grownAt == null) return;
        if (SAID.equals(key)) saidAt = tickCount;
        if (FORM.equals(key)) tornAt = tickCount;
        if (!HAIR.equals(key)) return;
        // 허물에서 나올 때는 처음부터 다 자라 있다.
        for (int i = 0; i < MOST_HEADS; i++) if (hasHair(i) && (shownHair >> i & 1) == 0) grownAt[i] = action() == Action.SLOUGH ? -GROWING_TICKS : tickCount;
        shownHair = entityData.get(HAIR);
    }

    @Override
    public int awakeSnakes() {
        double count = hairCount() * 12.0 / form().heads;
        return count >= 9 ? 9 : count >= 4 ? 6 : 3;
    }

    private List<HeadSnake> snakesOf() {
        return level().getEntitiesOfClass(HeadSnake.class, getBoundingBox().inflate(64), snake -> snake.isAlive() && getUUID().equals(snake.owner()));
    }

    /** 머리에서 떨어져 나와 살아 있는 뱀들. 알과 웅덩이에서 나온 새끼는 세지 않는다. */
    public List<HeadSnake> headSnakes() {
        return snakesOf().stream().filter(snake -> !snake.isSmall()).toList();
    }

    @Override
    protected void customServerAiStep() {
        Action action = action();
        skillCooldown--;
        softLeft--;
        // 에메랄드는 떨어뜨린 만큼 머리카락이 줄어 있다가 기절한 뒤에 모두 돌아온다.
        if (action != Action.BALD && form() != MedusaForm.EMERALD) {
            for (int i = 0; i < form().heads; i++) if (!hasHair(i) && --regrow[i] <= 0) setHair(i, true);
        }
        if (tickCount % 5 == 0) countSnakes();
        emerald.tick();
        // 막 불러온 월드에서는 뱀이 아직 안 보일 수 있다.
        if (action == Action.NONE && isAtFloor()) meetFloor();
        else if (isOutOfSnakes() && tickCount > 40 && canGoBald(action)) goBald();
        else if (action == Action.NONE && shed < form().shedsDue(getHealth() / getMaxHealth())) startShed();
        super.customServerAiStep();
    }

    private void meetFloor() {
        if (form() == MedusaForm.MARBLE) marble.meetFate();
        else start(Action.SLOUGH);
    }

    private void countSnakes() {
        living = headSnakes().size();
        AttributeInstance speed = getAttribute(Attributes.MOVEMENT_SPEED);
        speed.removeModifier(SPEED_ID);
        // 대리석은 뱀이 많아도 빨라지지 않는다.
        if (living > 0 && form() != MedusaForm.MARBLE) speed.addTransientModifier(new AttributeModifier(SPEED_ID, "levelzombies.head_snakes", SPEED_PER_SNAKE * Math.min(MOST_SPEED, living), Operation.MULTIPLY_BASE));
    }

    private void startShed() {
        shed++;
        if (living >= form().heads || hairCount() == 0) return;
        start(Action.SHED);
    }

    private void shedSnakes() {
        int count = Math.min(form().falls, form().heads - living), left = count, order = 0;
        for (int index : form() == MedusaForm.EMERALD ? SHED_MANY : SHED_ORDER) {
            if (left == 0) break;
            if (!hasHair(index)) continue;
            HeadSnake snake = ModMobs.HEAD_SNAKE.get().create(level());
            if (snake == null) return;
            left--;
            setHair(index, false);
            // 가운데부터 양옆으로 번갈아 놓는다.
            double side = count == 3 ? new int[]{0, 50, -50}[order] : ((order & 1) == 0 ? 1 : -1) * (14 + 32 * (order >> 1));
            Vec3 way = facing().yRot((float) Math.toRadians(side));
            Vec3 place = position().add(way.scale(count == 3 ? 1.6 : 2 + 0.3 * (order >> 1 & 1)));
            order++;
            if (!level().noCollision(snake.getType().getAABB(place.x, place.y, place.z))) place = position();
            float yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
            snake.moveTo(place.x, place.y, place.z, yaw, 0);
            snake.yBodyRot = snake.yHeadRot = yaw;
            snake.fallFrom(this);
            level().addFreshEntity(snake);
            living++;
            hadSnakes = true;
        }
    }

    // ---- 비어 버린 머리 ----

    /** 에메랄드는 스물네 마리를 다 떨어뜨리고 다 잃어야 한다. */
    private boolean isOutOfSnakes() {
        return hadSnakes && living == 0 && (form() != MedusaForm.EMERALD || shed >= form().sheds());
    }

    /** 이 동작들은 끊지 않고 끝난 다음에 머리가 빈다. */
    private static boolean canGoBald(Action action) {
        return switch (action) {
            case RISE, SHED, STONED, BALD, SLOUGH, STEP, GIANT, REVIVE, DENIED -> false;
            default -> true;
        };
    }

    private void goBald() {
        hadSnakes = false;
        shielded.clear();
        entityData.set(HAIR, 0);
        start(Action.BALD);
    }

    @Override
    int ticks(Action action) {
        return action == Action.BALD && form() == MedusaForm.EMERALD ? LONG_BALD_TICKS : super.ticks(action);
    }

    @Override
    Action next(Action action) {
        switch (action) {
            case BALD -> entityData.set(HAIR, form().allHair());
            case SLOUGH -> {
                softLeft = SOFT_TICKS;
                skillCooldown = 20;
                gazeCooldown = Math.max(gazeCooldown, 160);
                // 빈 허물에서 옆으로 비켜난다.
                setDeltaMovement(facing().yRot(Mth.HALF_PI).scale(0.5));
            }
            case REVIVE, DENIED -> {
                revived = true;
                skillCooldown = Math.max(skillCooldown, 60);
            }
            default -> {
            }
        }
        return action == Action.SHUT ? Action.GAZE_READY : super.next(action);
    }

    @Override
    boolean molts() {
        return false;
    }

    /** 지금 아무도 다치게 할 수 없는가 */
    private boolean isSafe() {
        int age = tickCount - actionStart();
        return switch (action()) {
            case RISE, SLOUGH, REVIVE -> true;
            case STEP -> MedusaStep.isUnder(age);
            // 정해 둔 체력에 닿았으면 하던 동작을 마칠 때까지 기다린다.
            default -> isAtFloor() && action() != Action.DENIED;
        };
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (Harm.isAbsolute(source)) {
            mortal = true;
            return super.hurt(source, amount);
        }
        if (isSafe()) return false;
        return super.hurt(source, amount * weakness());
    }

    private float weakness() {
        return switch (action()) {
            case BALD -> WEAK_DAMAGE;
            case DENIED -> tickCount - actionStart() >= DENIED_STANDS ? WEAK_DAMAGE : 1;
            default -> softLeft > 0 ? SOFT_DAMAGE : 1;
        };
    }

    // ---- 기술 ----

    boolean skillReady() {
        return skillCooldown <= 0;
    }

    /** 이 모습에서 큰 기술을 쓴 횟수 */
    int turn() {
        return turn;
    }

    void useSkill(int cooldown) {
        turn++;
        skillCooldown = cooldown;
        // 큰 기술과 시선은 겹치지 않는다.
        gazeCooldown = Math.max(gazeCooldown, 60);
    }

    /** 하던 동작을 멈추고 비틀거린다. */
    void stagger(Action action) {
        shielded.clear();
        start(action);
    }

    void onShadeBroken() {
        obsidian.onShadeBroken();
    }

    /** 되살아날 기회가 지나기 전에는 기둥을 한 번만 세운다. */
    boolean mayPlant() {
        return revived || !planted;
    }

    void planted() {
        planted = true;
    }

    boolean isNearRevival() {
        return form() == MedusaForm.MARBLE && !revived && getHealth() <= getMaxHealth() * WARN_AT;
    }

    @Override
    boolean canGaze(LivingEntity target) {
        return !gazeHeld && super.canGaze(target) && !StatueGarden.hides(level(), getEyePosition(), target.getEyePosition());
    }

    @Override
    void choose(LivingEntity target) {
        boolean used = switch (form()) {
            case OBSIDIAN -> obsidian.choose(target);
            case EMERALD -> emerald.choose(target);
            case MARBLE -> marble.choose(target);
        };
        if (used) return;
        // 가짜가 있으면 시선도 셋이 차례로 쓴다.
        gazeHeld = form() == MedusaForm.OBSIDIAN && !obsidian.shades().isEmpty();
        super.choose(target);
        gazeHeld = false;
    }

    @Override
    float gazePower() {
        return super.gazePower() * (form() == MedusaForm.MARBLE ? MARBLE_GAZE : 1);
    }

    @Override
    float turnSpeed(Action action) {
        float normal = super.turnSpeed(action);
        return form() == MedusaForm.MARBLE ? Math.min(MARBLE_TURN, normal) : normal;
    }

    // ---- 동작 ----

    @Override
    public void start(Action action) {
        super.start(action);
        switch (action) {
            case RISE -> playSound(ModSounds.MEDUSA_RISE, 2, 1);
            // 진짜 시선의 경고음과 달라서 귀로도 속임수를 알 수 있다.
            case SHUT -> playSound(ModSounds.MEDUSA_SHUT, 2, 1);
            case SHED -> playSound(ModSounds.MEDUSA_SHED, 2, 1);
            case BALD, DAZE, FOILED -> playSound(ModSounds.MEDUSA_BALD, 2, 1);
            case SLOUGH -> playSound(ModSounds.MEDUSA_SHUT, 2, 0.7F);
            case SPLIT -> playSound(ModSounds.MEDUSA_RELEASE, 2, 0.7F);
            case GARDEN -> playSound(ModSounds.MEDUSA_RELEASE, 2, 0.6F);
            default -> {
            }
        }
    }

    @Override
    void act(Action action, int age) {
        switch (action) {
            case RISE -> rise(age);
            case SHUT -> {
                if (age >= SHUT_START && age < SHUT_END) foolShields();
            }
            case SHED -> {
                if (age == SHED_AT) shedSnakes();
            }
            case SLOUGH -> slough(age);
            case SPLIT, STEP, BEAM -> obsidian.act(action, age);
            case EGGS, RAIN, GIANT -> emerald.act(action, age);
            case GARDEN, ARISE, REVIVE, DENIED -> marble.act(action, age);
            default -> {
            }
        }
        super.act(action, age);
    }

    private void rise(int age) {
        setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
        if (age > 44) return;
        boolean wet = isInWater();
        ((ServerLevel) level()).sendParticles(wet ? ParticleTypes.SPLASH : new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState()),
                getX(), getY() + (wet ? 0.8 : 0.1), getZ(), 12, 0.9, 0.1, 0.9, 0.1);
    }

    /** 눈을 뜰 때가 있고 감을 때가 있다. 두 번 이어서 속이지는 않고, 가짜가 있는 동안에는 속이지 않는다. */
    @Override
    void startGaze() {
        float chance = form() != MedusaForm.OBSIDIAN ? SHUT_CHANCE : obsidian.shades().isEmpty() ? OFTEN_SHUT_CHANCE : 0;
        feinted = !feinted && random.nextFloat() < chance;
        if (feinted) start(Action.SHUT);
        else super.startGaze();
    }

    /** 감은 눈은 반사되지 않는다. 이때 든 방패는 헛되이 굳고, 곧 진짜 시선이 온다. */
    private void foolShields() {
        for (Player player : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(GAZE_RANGE))) {
            if (!player.isSpectator() && isInGaze(player) && isShielding(player)) shielded.add(player);
        }
        if (!shielded.isEmpty()) finishGaze();
    }

    /** 돌이 된 모습은 텍스처를 통째로 바꿔서 보여 준다. */
    @Override
    void showStone(int percent) {
    }

    /** 살아 있는 뱀 넷마다 독이 한 겹씩 더 쌓인다. 돌이 된 몸은 물지 못한다. */
    @Override
    int biteStacks() {
        return Math.min(MOST_BITE, 1 + living / 4);
    }

    @Override
    void bite() {
        if (getTarget() != null && !Petrify.isStatue(getTarget())) super.bite();
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (form() == MedusaForm.MARBLE && flat(target.position().subtract(position())).dot(facing()) < MARBLE_FRONT) return false;
        showClaw();
        return super.doHurtTarget(target);
    }

    @Override
    void showClaw() {
        level().broadcastEntityEvent(this, CLAW_EVENT);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == CLAW_EVENT) clawStart = tickCount;
        else super.handleEntityEvent(id);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (reason.shouldDestroy() && !level().isClientSide) {
            obsidian.forget();
            emerald.forget();
            marble.forget();
        }
        super.remove(reason);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Form", form().name());
        tag.putInt("Hair", entityData.get(HAIR));
        tag.putIntArray("Regrow", regrow);
        tag.putInt("Shed", shed);
        tag.putInt("Turn", turn);
        tag.putBoolean("HadSnakes", hadSnakes);
        tag.putBoolean("Revived", revived);
        tag.putBoolean("Planted", planted);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        // 체력을 읽기 전에 모습을 알아야 그 모습의 체력에서 멈추지 않는다.
        mortal = true;
        super.readAdditionalSaveData(tag);
        mortal = false;
        if (!tag.contains("Hair")) return;
        if (tag.contains("Form")) {
            entityData.set(FORM, MedusaForm.named(tag.getString("Form")).ordinal());
            shed = tag.getInt("Shed");
            entityData.set(HAIR, tag.getInt("Hair"));
            hadSnakes = tag.getBoolean("HadSnakes");
        } else {
            // 허물을 벗지 않던 때에 저장한 메두사
            become(MedusaForm.of(getHealth() / getMaxHealth()));
            shed = form().shedsDue(getHealth() / getMaxHealth());
        }
        colorBar();
        int[] saved = tag.getIntArray("Regrow");
        System.arraycopy(saved, 0, regrow, 0, Math.min(saved.length, MOST_HEADS));
        turn = tag.getInt("Turn");
        revived = tag.getBoolean("Revived");
        planted = tag.getBoolean("Planted");
    }

    /** 시험에서 그 모습으로 바로 만든다. */
    public void skipTo(MedusaForm form) {
        become(form);
        setHealth(getMaxHealth() * (form == MedusaForm.OBSIDIAN ? 1 : form == MedusaForm.EMERALD ? MedusaForm.OBSIDIAN.until : MedusaForm.EMERALD.until));
    }

    /** 시험에서 재사용 시간을 기다리지 않게 한다. */
    public void readySkill(int turn) {
        this.turn = turn;
        skillCooldown = 0;
    }

    /** 상대가 자기 기둥 뒤에 숨으면 기둥을 부수지 않고 돌아서 다가간다. */
    private class GoRoundGoal extends Goal {
        private static final double WIDE = 2.4;
        private int side = 1;
        private int again;

        private GoRoundGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Nullable
        private StonePillar wall() {
            LivingEntity target = getTarget();
            if (form() != MedusaForm.MARBLE || target == null || action() != Action.NONE || distanceTo(target) < 2) return null;
            for (StonePillar pillar : marble.pillars()) if (pillar.getBoundingBox().inflate(0.3, 0, 0.3).clip(position().add(0, 1, 0), target.position().add(0, 1, 0)).isPresent()) return pillar;
            return null;
        }

        @Override
        public boolean canUse() {
            if (wall() == null) return false;
            side = random.nextBoolean() ? 1 : -1;
            again = 0;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return wall() != null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            StonePillar wall = wall();
            LivingEntity target = getTarget();
            if (wall == null || target == null) return;
            getLookControl().setLookAt(target, 30, 30);
            if (again-- > 0) return;
            again = 10;
            Vec3 way = flat(target.position().subtract(position()));
            Vec3 place = wall.position().add(new Vec3(-way.z, 0, way.x).scale(side * WIDE)).add(way.scale(0.8));
            if (!getNavigation().moveTo(place.x, place.y, place.z, 1)) side = -side;
        }
    }
}
