package levelzombies.bounty;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import levelzombies.data.Kind;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * 시험용 명령어 /levelzombies bounty
 * board: 전단을 본다. pay 등급 배수: 눈앞에서 현상금을 받아 본다. village: 이 자리를 마을의 종으로 보고 게시판과 포졸을 둔다.
 */
public final class BountyCommand {
    private BountyCommand() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> tree() {
        return Commands.literal("bounty")
                .then(Commands.literal("board").executes(context -> {
                    WantedBoard.open(context.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(Commands.literal("pay").then(Commands.argument("rank", IntegerArgumentType.integer(1, Rank.values().length - 1))
                        .then(Commands.argument("times", IntegerArgumentType.integer(1, 5)).executes(BountyCommand::pay))))
                .then(Commands.literal("village").executes(context -> Constables.settle(context.getSource().getLevel(), BlockPos.containing(context.getSource().getPosition())) ? 1 : 0));
    }

    private static int pay(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        Rank rank = Rank.values()[IntegerArgumentType.getInteger(context, "rank")];
        Badge badge = new Badge(rank, player.getRandom().nextInt(Bounty.NAMES), Badge.Deed.HERO, rank.base);
        int times = IntegerArgumentType.getInteger(context, "times");
        Payouts.start(player.serverLevel(), player.getEyePosition().add(player.getLookAngle().multiply(3, 0, 3)), badge, Kind.NORMAL, List.of(player), one -> false, times >= 5 ? 5 : Math.min(2, times));
        return 1;
    }
}
