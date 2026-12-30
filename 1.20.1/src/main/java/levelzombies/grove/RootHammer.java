package levelzombies.grove;

import levelzombies.growth.TickEndQueue;
import levelzombies.myth.Foes;
import levelzombies.relic.RelicEvents;
import levelzombies.reward.DawnRelic;
import levelzombies.reward.Rest;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 땅을 내려찍으면 금이 간 줄을 따라 뿌리가 솟는다. 단계마다 갈래가 하나씩 늘고 5단계는 사방으로 솟는다. */
public final class RootHammer extends DawnRelic {
    /** 솟는 뿌리 하나. 쓴 사람이 보는 쪽에서 angle도, far블록. delay는 내려친 뒤의 틱 */
    public record Root(double angle, double far, int delay) {
    }

    public static final int STAGES = 5;
    /** 쓴 다음 내려칠 때까지 */
    static final int HEAVE_TICKS = 16;
    static final float DAMAGE = 8;
    private static final int REST = 120;
    private static final double WIDE = 1.05;
    private static final double[][] FANS = {{0}, {-14, 14}, {-27, 0, 27}, {-42, -14, 14, 42}};

    RootHammer(Properties properties) {
        super(properties);
    }

    public static int stage(ItemStack stack) {
        return Math.min(STAGES, level(stack) + 1);
    }

    /** 그 단계에서 솟는 뿌리들. 화면도 이것을 보고 그린다. */
    public static List<Root> roots(int stage) {
        List<Root> roots = new ArrayList<>();
        if (stage < STAGES) {
            for (double angle : FANS[stage - 1]) for (int i = 0; i < 6; i++) roots.add(new Root(angle, 2.4 + 1.06 * i, 5 + (int) Math.round(1.8 * i)));
            return roots;
        }
        int[] count = {7, 11, 14};
        for (int wave = 0; wave < 2; wave++) {
            for (int ring = 0; ring < 3; ring++) {
                for (int i = 0; i < count[ring]; i++) roots.add(new Root((i + (wave + ring % 2) * 0.5) * 360 / count[ring], 2 + 1.5 * ring, 4 + 4 * ring + 24 * wave));
            }
        }
        return roots;
    }

    @Override
    public int most() {
        return STAGES - 1;
    }

    @Override
    public long cost(int level) {
        return level + 1;
    }

    @Override
    public List<Stat> stats(ItemStack stack, int level) {
        int stage = Math.min(STAGES, level + 1);
        return List.of(new Stat(stage == STAGES ? "roots_around" : "roots", "count", stage == STAGES ? 32 : stage), new Stat("root_damage", "plain", DAMAGE));
    }

    @Override
    public String model(ItemStack stack) {
        return "grove/hammer";
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer server)) return InteractionResultHolder.consume(stack);
        if (Rest.ROOT_HAMMER.left(player) > 0 && !player.isCreative()) return InteractionResultHolder.fail(stack);
        int stage = stage(stack);
        GroveCue.HEAVE.show(player, null, HEAVE_TICKS / 20.0);
        level.playSound(null, player, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1, 0.5F);
        if (player.isCreative()) player.getCooldowns().addCooldown(this, 30);
        else Rest.ROOT_HAMMER.start(server, REST);
        TickEndQueue.add(HEAVE_TICKS, () -> {
            if (server.isAlive() && !server.isRemoved() && server.level() == level) slam(server, stage);
        });
        return InteractionResultHolder.consume(stack);
    }

    private static void slam(ServerPlayer player, int stage) {
        Vec3 from = player.position(), front = Vec3.directionFromRotation(0, player.getYRot());
        float yaw = player.getYRot();
        GroveCue.SLAM.showFrom(player, from, from.add(front), stage);
        player.level().playSound(null, player, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.PLAYERS, 2, 0.6F);
        player.level().playSound(null, player, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.5F, 0.6F);
        // 한 번 내려찍을 때 적 하나는 한 번만 맞는다.
        Set<LivingEntity> hit = new HashSet<>();
        for (Root root : roots(stage)) {
            Vec3 place = from.add(Vec3.directionFromRotation(0, yaw + (float) root.angle()).scale(root.far()));
            TickEndQueue.add(root.delay(), () -> {
                if (player.isRemoved() || player.hasDisconnected()) return;
                for (LivingEntity foe : player.level().getEntitiesOfClass(LivingEntity.class, new AABB(place, place).inflate(WIDE, 2, WIDE), foe -> Foes.isFoe(player, foe))) {
                    if (foe.position().subtract(place).horizontalDistance() > WIDE + foe.getBbWidth() / 2 || !hit.add(foe)) continue;
                    RelicEvents.strike(player, foe, DAMAGE);
                    if (!Foes.isBoss(foe)) Beast.push(foe, new Vec3(front.x * 0.1, 0.72, front.z * 0.1));
                    player.level().playSound(null, foe, SoundEvents.ROOTED_DIRT_HIT, SoundSource.PLAYERS, 1.4F, 0.8F);
                }
            });
        }
    }
}
