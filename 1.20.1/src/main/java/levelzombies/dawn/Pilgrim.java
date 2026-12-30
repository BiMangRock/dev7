package levelzombies.dawn;

import levelzombies.LevelZombies;
import levelzombies.ModSounds;
import levelzombies.hostage.Hostage;
import levelzombies.hostage.Hostages;
import levelzombies.mob.ModMobs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.util.RandomSource;

/**
 * 교회 밖을 떠도는 신자. 마을 주민에게 말을 걸어 하얀 두건을 씌우고 예배당으로 데려간다.
 * 두건을 쓰기 전에 주민을 말리거나 신자를 밀쳐내면 막을 수 있다. 베면 예배당의 위치가 적힌 초대장을 떨어뜨린다.
 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public class Pilgrim extends Follower {
    public enum Scene {
        /** 마을을 떠돌며 말 걸 사람을 찾는다. */
        ROAM,
        TALK,
        /** 누가 말렸다. */
        REFUSED,
        /** 교회로 떠난다. */
        LEAVE
    }

    /**
     * 말풍선 하나
     *
     * @param mine 신자의 말인가. 아니면 주민의 말이다.
     */
    public record Speech(String key, boolean mine) {
    }

    private record Cue(int from, int to, String key, boolean mine) {
    }

    private static final List<Cue> TALK = List.of(new Cue(4, 34, "hello", true), new Cue(34, 60, "who", false), new Cue(60, 96, "light", true), new Cue(96, 118, "doubt", false),
            new Cue(120, 160, "hood", true), new Cue(178, 212, "follow", false));
    private static final List<Cue> REFUSAL = List.of(new Cue(6, 40, "thanks", false), new Cue(40, 84, "again", true));

    private static final EntityDataAccessor<Integer> SCENE = SynchedEntityData.defineId(Pilgrim.class, EntityDataSerializers.INT);
    /** 이야기하는 상대의 번호 */
    private static final EntityDataAccessor<Integer> PARTNER = SynchedEntityData.defineId(Pilgrim.class, EntityDataSerializers.INT);

    private static final Kind[] KINDS = {Kind.CANDLE, Kind.CHOIR, Kind.CONFESSOR};
    /** 두 손에 빛을 담아 내미는 동안 */
    public static final int LIGHT_FROM = 82;
    /** 하얀 두건이 내려오기 시작하는 때와 머리에 씌워지는 때 */
    public static final int HOOD_FROM = 142;
    public static final int HOODED_AT = 170;
    private static final int GO_AT = 218;
    private static final int LEAVE_TICKS = 130;
    private static final int GIVE_UP_AT = 90;
    private static final int LIFE = 12000;
    private static final int REST = 100;
    private static final int PUSHED_TICKS = 32;
    private static final double MEET_RANGE = 20;
    private static final double TALK_RANGE = 2.4;
    private static final double HUSH_RANGE = 7;

    private int sceneStart;
    private int nextMeeting = REST;
    /** 말을 걸러 가고 있는 주민 */
    @Nullable
    private AbstractVillager met;
    @Nullable
    private Hostage convert;
    private Vec3 way = Vec3.ZERO;

    public Pilgrim(EntityType<? extends Pilgrim> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(SCENE, 0);
        entityData.define(PARTNER, -1);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PreachGoal());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
    }

    // ---- 이야기 ----

    public Scene scene() {
        return Scene.values()[entityData.get(SCENE)];
    }

    public int sceneAge() {
        return tickCount - sceneStart;
    }

    @Nullable
    public Entity partner() {
        return level().getEntity(entityData.get(PARTNER));
    }

    /** 지금 떠 있는 말풍선 */
    @Nullable
    public Speech speech() {
        List<Cue> cues = scene() == Scene.TALK ? TALK : scene() == Scene.REFUSED ? REFUSAL : List.of();
        for (Cue cue : cues) if (sceneAge() >= cue.from && sceneAge() < cue.to) return new Speech("talk.levelzombies.pilgrim." + cue.key, cue.mine);
        return null;
    }

    private void enter(Scene scene) {
        entityData.set(SCENE, scene.ordinal());
        sceneStart = tickCount;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SCENE.equals(key) && level().isClientSide) sceneStart = tickCount;
    }

    /** 아직 두건을 쓰지 않은 이 주민과 이야기하는 중인가 */
    public static boolean isTalkingTo(AbstractVillager villager) {
        return listener(villager) != null;
    }

    @Nullable
    private static Pilgrim listener(Entity villager) {
        return villager.level().getEntitiesOfClass(Pilgrim.class, villager.getBoundingBox().inflate(6), pilgrim -> pilgrim.isAlive() && pilgrim.scene() == Scene.TALK && pilgrim.partner() == villager)
                .stream().findFirst().orElse(null);
    }

    @Override
    protected void customServerAiStep() {
        if (doing() == Act.PUSHED && tickCount - actStart() > PUSHED_TICKS) start(Act.IDLE);
        int age = sceneAge();
        switch (scene()) {
            case ROAM -> {
                if (tickCount > LIFE) vanish();
                else if (met != null && (!met.isAlive() || distanceTo(met) > MEET_RANGE + 6)) met = null;
                else if (met == null && tickCount >= nextMeeting && tickCount % 20 == 0) met = Hostages.meet(this, MEET_RANGE);
            }
            case TALK -> talk(age);
            case REFUSED -> {
                if (partner() instanceof AbstractVillager villager && age < 40) listen(villager);
                if (age >= GIVE_UP_AT) leave();
            }
            case LEAVE -> {
                if (age < LEAVE_TICKS) return;
                if (convert != null && convert.isBound()) convert.ascend();
                vanish();
            }
        }
    }

    /** 멈춰 서서 신자를 바라보게 한다. */
    private void listen(AbstractVillager villager) {
        Hostages.call(villager, villager.position());
        villager.getLookControl().setLookAt(this, 30, 30);
    }

    private void talk(int age) {
        if (age < HOODED_AT) {
            if (!(partner() instanceof AbstractVillager villager) || !villager.isAlive() || distanceTo(villager) > TALK_RANGE + 3) {
                leave();
                return;
            }
            listen(villager);
            if (age == LIGHT_FROM) {
                start(Act.EMBRACE);
                playSound(ModSounds.DAWN_CANDLE, 1, 1);
            }
            if (age == HOOD_FROM) playSound(ModSounds.DAWN_CHOIR, 1, 1.2F);
            if (age == HOODED_AT - 1) {
                entityData.set(PARTNER, -1);
                convert = Hostages.convert(this, villager);
                start(Act.IDLE);
                if (convert == null) {
                    leave();
                    return;
                }
                entityData.set(PARTNER, convert.getId());
                playSound(ModSounds.DAWN_CONFESS, 1.2F, 1);
                ((ServerLevel) level()).sendParticles(ParticleTypes.END_ROD, convert.getX(), convert.getY(0.9), convert.getZ(), 20, 0.3, 0.3, 0.3, 0.05);
            }
        } else if (convert == null || !convert.isBound()) enter(Scene.REFUSED);
        else if (age >= GO_AT) leave();
    }

    private void leave() {
        LivingEntity from = convert != null ? convert : met;
        way = from == null ? Vec3.directionFromRotation(0, getYRot()) : position().subtract(from.position()).multiply(1, 0, 1).normalize();
        met = null;
        if (doing() == Act.EMBRACE) start(Act.IDLE);
        enter(Scene.LEAVE);
    }

    /** 누가 주민을 말렸다. 이미 두건을 썼으면 벗겨진다. */
    private void refuse(LivingEntity by) {
        if (scene() != Scene.TALK && scene() != Scene.LEAVE) return;
        if (convert != null) {
            if (convert.isBound()) convert.free(by);
        } else if (scene() == Scene.TALK && partner() instanceof AbstractVillager villager) {
            villager.playSound(SoundEvents.VILLAGER_YES, 1, 1);
            ((ServerLevel) level()).sendParticles(ParticleTypes.HAPPY_VILLAGER, villager.getX(), villager.getY(0.9), villager.getZ(), 12, 0.4, 0.4, 0.4, 0);
        }
        if (scene() == Scene.LEAVE) return;
        if (doing() == Act.EMBRACE) start(Act.IDLE);
        enter(Scene.REFUSED);
    }

    /** 주민에게 말을 걸어 말린다. */
    @SubscribeEvent
    public static void onTalk(PlayerInteractEvent.EntityInteract event) {
        Pilgrim pilgrim = event.getTarget() instanceof AbstractVillager ? listener(event.getTarget()) : null;
        if (pilgrim == null) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (pilgrim.level().isClientSide) return;
        event.getEntity().displayClientMessage(Component.translatable("talk.levelzombies.pilgrim.stop"), true);
        pilgrim.refuse(event.getEntity());
    }

    @Override
    void push(LivingEntity by) {
        super.push(by);
        refuse(by);
    }

    @Override
    public void die(DamageSource source) {
        if (level().isClientSide || !isAlive() && deathTime > 0) return;
        boolean first = !dead;
        super.die(source);
        if (!first) return;
        LivingEntity killer = getKillCredit();
        if (convert != null && convert.isBound()) convert.free(killer);
        if (source.getEntity() instanceof Player || killer instanceof Player) spawnAtLocation(ChapelLetter.create((ServerLevel) level(), blockPosition()), 0.5F);
    }

    /** 골렘이나 좀비가 노리지 않는다. */
    @Override
    public boolean canBeSeenAsEnemy() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceSquared) {
        return false;
    }

    /** 주민에게 걸어가 말을 걸고, 끝나면 멀어진다. */
    private class PreachGoal extends Goal {
        private PreachGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return met != null || scene() != Scene.ROAM;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (doing() == Act.PUSHED) return;
            switch (scene()) {
                case ROAM -> {
                    if (met == null) return;
                    getLookControl().setLookAt(met, 30, 30);
                    double far = distanceTo(met);
                    if (far < HUSH_RANGE) listen(met);
                    if (far < TALK_RANGE) {
                        getNavigation().stop();
                        entityData.set(PARTNER, met.getId());
                        enter(Scene.TALK);
                    } else if (tickCount % 5 == 0) getNavigation().moveTo(met, 0.8);
                }
                case LEAVE -> {
                    if (tickCount % 10 != 0) return;
                    Vec3 to = position().add(way.scale(8));
                    getNavigation().moveTo(to.x, to.y, to.z, 0.7);
                }
                default -> {
                    getNavigation().stop();
                    if (partner() != null) getLookControl().setLookAt(partner(), 30, 30);
                }
            }
        }
    }

    // ---- 나타나기 ----

    private static final int CHECK_EVERY = 1200;
    private static final float NEAR_VILLAGE = 0.15F;
    private static final float ANYWHERE = 0.05F;
    private static final int LAST_LIGHT = 12500;
    private static final double VILLAGE_RANGE = 64;
    private static final double ALONE = 160;

    /** 낮에 가끔 플레이어의 가까이에 한 명씩 나타난다. 마을이 있으면 더 자주 온다. */
    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD || level.getGameTime() % CHECK_EVERY != 0) return;
        if (level.getDifficulty() == Difficulty.PEACEFUL || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING) || level.getDayTime() % 24000 > LAST_LIGHT) return;
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || !level.getEntitiesOfClass(Pilgrim.class, player.getBoundingBox().inflate(ALONE)).isEmpty()) continue;
            List<AbstractVillager> village = level.getEntitiesOfClass(AbstractVillager.class, player.getBoundingBox().inflate(VILLAGE_RANGE, 24, VILLAGE_RANGE), villager -> !villager.isBaby());
            if (level.random.nextFloat() > (village.isEmpty() ? ANYWHERE : NEAR_VILLAGE)) continue;
            Vec3 around = village.isEmpty() ? player.position() : village.get(level.random.nextInt(village.size())).position();
            arrive(level, around, village.isEmpty() ? 28 : 16);
        }
    }

    /** around에서 distance쯤 떨어진 풀밭에 나타난다. 자리가 없으면 null */
    @Nullable
    public static Pilgrim arrive(ServerLevel level, Vec3 around, double distance) {
        RandomSource random = level.random;
        for (int i = 0; i < 12; i++) {
            Vec3 way = Vec3.directionFromRotation(0, random.nextFloat() * 360).scale(distance + random.nextInt(6));
            BlockPos column = BlockPos.containing(around.add(way));
            if (!level.isLoaded(column)) continue;
            BlockPos place = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
            if (!level.getBlockState(place.below()).is(BlockTags.VALID_SPAWN) && !level.getBlockState(place.below()).is(BlockTags.DIRT)) continue;
            Pilgrim pilgrim = at(level, Vec3.atBottomCenterOf(place));
            if (pilgrim != null) return pilgrim;
        }
        return null;
    }

    @Nullable
    public static Pilgrim at(ServerLevel level, Vec3 place) {
        Pilgrim pilgrim = ModMobs.DAWN_PILGRIM.get().create(level);
        if (pilgrim == null) return null;
        pilgrim.join(null, KINDS[level.random.nextInt(KINDS.length)]);
        pilgrim.moveTo(place.x, place.y, place.z, level.random.nextFloat() * 360, 0);
        if (!level.noCollision(pilgrim)) return null;
        level.addFreshEntity(pilgrim);
        return pilgrim;
    }
}
