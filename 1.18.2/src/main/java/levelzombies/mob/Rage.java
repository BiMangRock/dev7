package levelzombies.mob;

import levelzombies.LevelZombies;
import levelzombies.ModSounds;
import levelzombies.mob.Chloris.Action;
import levelzombies.mob.Chloris.Temper;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 클로리스의 분노. 플레이어가 클로리스의 식물을 죽일수록 쌓이고, 다 쌓이면 “살인자!!!”를 외치며 광폭화한다.
 * 광폭화하면 계속 날면서 쏘다가 내리꽂으며 공격하고, 기절하지 않는다. 가져온 꽃 다섯 송이를 땅에 심으면 풀린다.
 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
final class Rage {
    /** 광폭화하기까지 죽인 식물의 수. 함께 싸우는 사람이 늘 때마다 EACH_PLAYER씩 는다. */
    static final int EASY_LIMIT = 10;
    static final int HARD_LIMIT = 15;
    private static final int EACH_PLAYER = 5;
    private static final double CROWD_RANGE = 40;
    /** 한 그루마다 쉬는 시간이 줄어드는 몫과, 광폭화하기 전에 가장 많이 줄어든 몫 */
    private static final float HASTE = 0.03F;
    private static final float HASTE_MOST = 0.6F;
    private static final float RAGING_PACE = 0.5F;

    /** 날면서 쏘는 동안 */
    private static final int AIR_TICKS = 200;
    private static final int REST = 24;
    private static final double DIVE_SPEED = 1.15;
    /** 이만큼 떨어지고도 땅에 닿지 못하면 거기서 멈춘다. */
    private static final int DIVE_MOST = 30;
    static final double DIVE_RANGE = 2.2;
    private static final float DIVE_DAMAGE = 6;
    private static final double SHOVE_RANGE = 7;

    static final double PLANT_RANGE = 12;
    static final double PLANT_GAP = 3;
    static final int FLOWERS = 5;

    private static final int LONELY = 200;

    /** 플레이어가 심은 꽃 한 송이 */
    private static final class Planted {
        private final BlockPos pos;
        private final BlockState state;
        private final int at;
        private boolean rooted;

        private Planted(BlockPos pos, BlockState state, int at) {
            this.pos = pos;
            this.state = state;
            this.at = at;
        }

        private Vec3 place() {
            return Vec3.atBottomCenterOf(pos);
        }
    }

    private final Chloris chloris;
    private int kills;
    /** 다 쌓였지만 하던 스킬이 끝나기를 기다리고 있다. */
    private boolean due;
    private final List<Planted> planted = new ArrayList<>();
    private float haste;
    /** 꽃을 심어 잠재운 뒤로 다시 광폭화하지 않았다. */
    private boolean calmed;

    private int airUntil;
    private int restUntil;
    private boolean busy;
    private boolean dived;
    @Nullable
    private Vec3 landing;
    private Action next = Action.SLAM;

    Rage(Chloris chloris) {
        this.chloris = chloris;
    }

    private int now() {
        return chloris.tickCount;
    }

    boolean isCalmed() {
        return calmed;
    }

    int kills() {
        return kills;
    }

    // ---- 쌓이기 ----

    /** 함께 싸우는 사람이 많을수록 늦게 광폭화한다. */
    int limit() {
        int players = chloris.level.getEntitiesOfClass(Player.class, chloris.getBoundingBox().inflate(CROWD_RANGE), EntitySelector.NO_CREATIVE_OR_SPECTATOR).size();
        return (chloris instanceof HardChloris ? HARD_LIMIT : EASY_LIMIT) + EACH_PLAYER * Math.max(0, players - 1);
    }

    private boolean isListening() {
        Action action = chloris.action();
        return chloris.isAlive() && chloris.isAwake() && !chloris.isRaging() && !due && action != Action.MURDER && action != Action.RISE && action != Action.REBIRTH;
    }

    /** 다 자란 식물이 누군가에게 죽었다. */
    void grieve(Vec3 place) {
        if (!isListening()) return;
        kills++;
        chloris.mourn(place);
        weigh();
        if (kills == 1) chloris.say(Chloris.Line.CHILD);
        else if (kills == 3) chloris.say(Chloris.Line.STOP);
    }

    /** 쌓인 만큼 단계를 바꾼다. */
    private void weigh() {
        int limit = limit();
        if (kills >= limit) {
            due = true;
            return;
        }
        Temper temper = kills >= (limit + 1) / 2 ? Temper.ANGRY : Temper.CALM;
        if (temper == chloris.temper()) return;
        chloris.setTemper(temper);
        if (temper != Temper.ANGRY) return;
        chloris.say(Chloris.Line.HEAR);
        chloris.playSound(ModSounds.CHLORIS_BREATH, 2, 1);
        ChlorisCue.ANGER.show(chloris);
    }

    /** 쉬는 시간과 재사용 시간을 화난 만큼 줄인다. */
    int pace(int ticks) {
        return Math.round(ticks * pace());
    }

    private float pace() {
        return chloris.isRaging() ? RAGING_PACE : Math.max(HASTE_MOST, 1 - HASTE * kills);
    }

    /** 이번 틱에 재사용 시간이 줄어드는 양 */
    int hurry() {
        haste += 1 / pace();
        int steps = (int) haste;
        haste -= steps;
        return steps;
    }

    // ---- 한 틱 ----

    /** 이번 틱에 다른 행동을 고르지 않아야 하면 true */
    boolean tick(int lonely) {
        tend();
        if (lonely == LONELY) reset();
        if (!due || chloris.action() != Action.NONE) return false;
        due = false;
        chloris.settleDown();
        chloris.start(Action.MURDER);
        ChlorisCue.MURDER.show(chloris);
        chloris.playSound(ModSounds.CHLORIS_BREATH, 2, 0.7F);
        return true;
    }

    /** 모두 쓰러지거나 떠나면 화가 풀린다. */
    void reset() {
        calmed = false;
        kills = 0;
        due = false;
        planted.clear();
        if (chloris.temper() == Temper.CALM) return;
        boolean raged = chloris.isRaging();
        chloris.setTemper(Temper.CALM);
        if (raged) chloris.land();
    }

    // ---- “살인자!!!” ----

    void murder(int age) {
        chloris.setDeltaMovement(0, chloris.getDeltaMovement().y, 0);
        if (age != ChlorisCue.ROAR_AT) return;
        calmed = false;
        chloris.setTemper(Temper.RAGING);
        chloris.say(Chloris.Line.MURDERER);
        chloris.playSound(ModSounds.CHLORIS_SCREAM, 4, 1);
        for (LivingEntity victim : chloris.level.getEntitiesOfClass(LivingEntity.class, chloris.getBoundingBox().inflate(SHOVE_RANGE, 3, SHOVE_RANGE), chloris::isFoe)) {
            Vec3 out = victim.position().subtract(chloris.position()).multiply(1, 0, 1);
            Chloris.toss(victim, (out.lengthSqr() < 0.01 ? chloris.getLookAngle() : out.normalize()).scale(1.3).add(0, 0.4, 0));
        }
        airUntil = now() + Action.MURDER.ticks - age + AIR_TICKS;
        busy = dived = false;
        restUntil = 0;
    }

    /** 외치는 동안에는 클로리스의 식물도 아무도 다치게 하지 못한다. */
    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (event.getSource().getEntity() instanceof Chloris chloris && chloris.action() == Action.MURDER) event.setCanceled(true);
    }

    // ---- 날면서 싸우기 ----

    /** 땅을 딛고 하는 스킬. 이것을 하는 동안에는 날지 않는다. */
    static boolean isGrounded(Action action) {
        return switch (action) {
            case MURDER, GUARD, BURST, WRAP, UNFOLD, FULL_BLOOM, DRAIN, SLAM, CUT, WHIP, SCOURGE, CAGE, GUST, RAISE, REBIRTH, RISE, BLOOM, HIDE, WARP -> true;
            default -> false;
        };
    }

    /** 기절하거나 지치는 동작. 광폭화한 동안에는 하지 않는다. */
    static boolean isStun(Action action) {
        return switch (action) {
            case STAGGER, TIRED, DIZZY, DAZED, FALLEN -> true;
            default -> false;
        };
    }

    /** 10초 동안 날면서 쏘고, 한 번 내려와 공격한 뒤 쉬지 않고 다시 난다. */
    void choose(@Nullable LivingEntity target) {
        if (!chloris.isFlying()) chloris.riseUp();
        if (busy) {
            busy = false;
            restUntil = now() + pace(REST);
            if (dived) airUntil = now() + AIR_TICKS;
            dived = false;
        }
        if (target == null || !target.isAlive() || now() < restUntil || Drowsiness.isAsleep(target) || !chloris.hasLineOfSight(target)) return;
        if (now() < airUntil) busy = chloris.attackAloft(target);
        else busy = dived = chloris.attackBelow(target);
    }

    /** 내리꽂은 자리에서 그 스킬을 쓴다. */
    void plunge(Action skill, LivingEntity target) {
        next = skill;
        landing = chloris.groundBelow(target.position().add(0, 1, 0));
        chloris.start(Action.DIVE);
        if (landing != null) ChlorisCue.DIVE.showFrom(chloris, List.of(landing));
    }

    /** 떨어질 자리를 노려보다가 곧장 내리꽂는다. */
    void dive(int age) {
        if (landing == null) {
            finishDive();
            return;
        }
        Vec3 left = landing.subtract(chloris.position());
        chloris.turnTo(left);
        if (age < ChlorisCue.DIVE_AT) {
            chloris.setDeltaMovement(0, 0.06, 0);
            return;
        }
        if (age == ChlorisCue.DIVE_AT) chloris.playSound(ModSounds.CHLORIS_DASH, 1.8F, 0.8F);
        if (left.length() > DIVE_SPEED && age < ChlorisCue.DIVE_AT + DIVE_MOST) {
            chloris.setDeltaMovement(left.normalize().scale(DIVE_SPEED));
            return;
        }
        chloris.setDeltaMovement(Vec3.ZERO);
        chloris.playSound(ModSounds.CHLORIS_STOMP, 1.8F, 0.8F);
        ChlorisCue.DIVED.showAt(chloris, chloris.position());
        for (LivingEntity victim : chloris.level.getEntitiesOfClass(LivingEntity.class, chloris.getBoundingBox().inflate(DIVE_RANGE, 1, DIVE_RANGE), chloris::isFoe)) {
            Vec3 out = victim.position().subtract(chloris.position()).multiply(1, 0, 1);
            if (out.length() > DIVE_RANGE || !victim.hurt(DamageSource.mobAttack(chloris), DIVE_DAMAGE)) continue;
            Chloris.toss(victim, out.normalize().scale(0.6).add(0, 0.35, 0));
        }
        ruin(chloris.position(), DIVE_RANGE);
        finishDive();
    }

    private void finishDive() {
        LivingEntity target = chloris.getTarget();
        landing = null;
        if (target == null) {
            chloris.start(Action.NONE);
            return;
        }
        chloris.faceTo(target);
        chloris.use(next, target);
    }

    // ---- 꽃을 심어 잠재우기 ----

    @SubscribeEvent
    public static void onPlant(BlockEvent.EntityPlaceEvent event) {
        BlockState state = event.getPlacedBlock();
        if (!(event.getEntity() instanceof Player player) || !(event.getWorld() instanceof ServerLevel level) || !state.is(BlockTags.SMALL_FLOWERS)) return;
        Vec3 place = Vec3.atBottomCenterOf(event.getPos());
        level.getEntitiesOfClass(Chloris.class, new AABB(event.getPos()).inflate(CROWD_RANGE), chloris -> chloris.isAlive() && chloris.isAwake() && !(chloris instanceof ChlorisMirage))
                .stream().min(Comparator.comparingDouble(chloris -> chloris.distanceToSqr(place))).ifPresent(chloris -> {
                    if (chloris.position().subtract(place).horizontalDistance() < PLANT_RANGE) chloris.rage.plant(event.getPos().immutable(), state, player);
                    else if (chloris.isRaging()) tell(player, new TranslatableComponent("levelzombies.chloris.plant.far", (int) PLANT_RANGE));
                });
    }

    private void plant(BlockPos pos, BlockState state, Player player) {
        if (state.is(Blocks.WITHER_ROSE)) {
            if (!isListening()) return;
            kills++;
            chloris.mourn(Vec3.atBottomCenterOf(pos));
            weigh();
            return;
        }
        if (!chloris.isRaging() && (kills == 0 || !isListening())) return;
        if (planted.stream().anyMatch(other -> other.place().subtract(Vec3.atBottomCenterOf(pos)).horizontalDistance() <= PLANT_GAP)) {
            tell(player, new TranslatableComponent("levelzombies.chloris.plant.near", (int) PLANT_GAP));
            return;
        }
        Planted flower = new Planted(pos, state, now());
        planted.add(flower);
        ChlorisCue.PLANTED.showAt(chloris, flower.place());
    }

    private static void tell(Player player, Component text) {
        player.displayClientMessage(text, true);
    }

    /** 심은 꽃이 3초 동안 뿌리내리는지 살핀다. 누가 캐 가면 세지 않는다. */
    private void tend() {
        for (Planted flower : List.copyOf(planted)) {
            if (chloris.level.getBlockState(flower.pos) != flower.state) {
                planted.remove(flower);
                continue;
            }
            if (flower.rooted || now() - flower.at < ChlorisCue.ROOTED) continue;
            flower.rooted = true;
            chloris.level.playSound(null, flower.pos, ModSounds.CHLORIS_FLOWERS, chloris.getSoundSource(), 1, 1.4F);
            if (chloris.isRaging()) {
                long count = planted.stream().filter(other -> other.rooted).count();
                if (count >= FLOWERS) {
                    calmDown();
                    return;
                }
                TranslatableComponent text = new TranslatableComponent("levelzombies.chloris.plant.rooted", count, FLOWERS);
                chloris.level.getEntitiesOfClass(Player.class, chloris.getBoundingBox().inflate(CROWD_RANGE)).forEach(player -> tell(player, text));
            } else {
                // 광폭화하기 전에는 한 송이마다 화가 조금 풀리고, 그 꽃은 바로 시든다.
                planted.remove(flower);
                wilt(flower);
                kills = Math.max(0, kills - 1);
                weigh();
            }
        }
    }

    private void wilt(Planted flower) {
        chloris.level.removeBlock(flower.pos, false);
    }

    /** 다섯 송이가 이어져 꽃밭이 번지고, 평소 모습으로 돌아온다. */
    private void calmDown() {
        List<Vec3> places = planted.stream().filter(flower -> flower.rooted).map(Planted::place).toList();
        planted.stream().filter(flower -> flower.rooted).forEach(this::wilt);
        ChlorisCue.CALMED.showAt(chloris, chloris.position(), places);
        planted.clear();
        kills = 0;
        calmed = true;
        chloris.setTemper(Temper.CALM);
        chloris.land();
        if (chloris.action() == Action.DIVE) chloris.start(Action.NONE);
        chloris.say(Chloris.Line.RETURNED);
        chloris.playSound(ModSounds.CHLORIS_MUSIC_BOX, 3, 1);
    }

    /** 아직 뿌리내리지 못한 꽃이 공격에 맞으면 뽑혀서 떨어진다. */
    void ruin(Vec3 place, double range) {
        for (Planted flower : List.copyOf(planted)) {
            Vec3 gap = flower.place().subtract(place);
            if (flower.rooted || gap.horizontalDistance() > range + 0.4 || Math.abs(gap.y) > 2) continue;
            planted.remove(flower);
            chloris.level.destroyBlock(flower.pos, true);
            ChlorisCue.UPROOTED.showAt(chloris, flower.place());
        }
    }

    // ---- 저장 ----

    void save(CompoundTag tag) {
        tag.putInt("Kills", kills);
        tag.putBoolean("Calmed", calmed);
        tag.putBoolean("Raging", chloris.isRaging() || due);
    }

    void load(CompoundTag tag) {
        kills = tag.getInt("Kills");
        calmed = tag.getBoolean("Calmed");
        if (tag.getBoolean("Raging")) {
            chloris.setTemper(Temper.RAGING);
            airUntil = AIR_TICKS;
        } else if (kills > 0) chloris.setTemper(kills >= ((chloris instanceof HardChloris ? HARD_LIMIT : EASY_LIMIT) + 1) / 2 ? Temper.ANGRY : Temper.CALM);
    }
}
