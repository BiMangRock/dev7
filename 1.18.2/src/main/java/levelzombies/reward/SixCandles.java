package levelzombies.reward;

import levelzombies.ModSounds;
import levelzombies.dawn.Follower.Kind;
import levelzombies.myth.MythGear;
import levelzombies.net.Vision;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/** [여섯 촛불] 구한 신도들을 불러 도움을 받는다. 촛대의 레벨이 오르면 한 번에 더 많이 온다. */
public final class SixCandles extends DawnRelic implements MythGear {
    /** 신도가 돌아간 뒤부터 센다. */
    static final int REST = 1200;
    /** 한 명씩 늘어나는 레벨. 촛불지기, 성가대, 성기사, 종지기, 고해 사제, 순교자 차례다. */
    private static final int[] COMES = {1, 5, 10, 15, 20, 25};
    /** 신도가 서는 자리: 주인의 오른쪽으로 잰 칸 */
    private static final double[] SIDES = {1.9, -1.9, 3.4, -3.4, 4.9, -4.9};

    SixCandles(Properties properties) {
        super(properties);
    }

    /** 한 번에 오는 신도의 수 */
    public static int callers(ItemStack stack) {
        int level = MythGear.level(stack), count = 0;
        for (int needed : COMES) if (level >= needed) count++;
        return count;
    }

    @Override
    public int experienceToNext(int level) {
        return 80 + 30 * (level - 1);
    }

    @Override
    public int[] unlocks() {
        return COMES.clone();
    }

    @Override
    public List<Stat> stats(ItemStack stack, int level) {
        return List.of(new Stat("stay", "seconds", Powers.Candles.stay(level)), new Stat("heal", "plain", Powers.Candles.heal(level)), new Stat("shield", "plain", Powers.Candles.shield(level)),
                new Stat("block", "times", Powers.Candles.blocks(level)), new Stat("haste", "more", 100 * Powers.Candles.haste(level)), new Stat("pure", "seconds", Powers.Candles.pure(level)),
                new Stat("instead", "times", Powers.Candles.instead(level)));
    }

    @Override
    public String model(ItemStack stack) {
        return "six_candles";
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        MythGear.describe(stack, lines);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer server)) return InteractionResultHolder.consume(stack);
        if (Rest.CANDLES.left(player) > 0 || !Acolyte.all(player).isEmpty()) return InteractionResultHolder.fail(stack);
        int count = callers(stack), upgrade = level(stack);
        Vec3 look = Vec3.directionFromRotation(0, player.getYRot()), side = new Vec3(-look.z, 0, look.x);
        for (int i = 0; i < count; i++) {
            Acolyte one = Rewards.ACOLYTE.get().create(level);
            Kind kind = Kind.values()[i];
            Vec3 place = player.position().add(side.scale(SIDES[i]));
            place = level.noCollision(one, one.getDimensions(one.getPose()).makeBoundingBox(place)) ? Deed.ground(server, place) : player.position();
            one.moveTo(place.x, place.y, place.z, player.getYRot(), 0);
            one.begin(player, kind, upgrade);
            level.addFreshEntity(one);
            Deed.show(server, Vision.Kind.CALLED, place, kind.ordinal(), new Vec3(one.getId(), 0, 0));
        }
        level.playSound(null, player, ModSounds.DAWN_HANDBELL, SoundSource.PLAYERS, 1, 1);
        Rest.CANDLES.start(server, Powers.ticks(Powers.Candles.stay(upgrade)) + REST);
        player.swing(hand, true);
        return InteractionResultHolder.consume(stack);
    }
}
