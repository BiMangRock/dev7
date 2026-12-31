package levelzombies.moon;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import levelzombies.dex.Dex;
import levelzombies.dex.DexNotes;
import levelzombies.dex.DexEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * 시험용 명령어
 * /levelzombies moon rise: 오늘 밤으로 옮겨 붉은 달을 띄운다. wave 번호: 그 물결로 넘어간다. dawn: 새벽으로 넘어간다.
 * /levelzombies dex fill 퍼센트|clear: 자기 도감을 채우거나 비운다.
 */
public final class MoonCommand {
    private MoonCommand() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> moon() {
        return Commands.literal("moon")
                .then(Commands.literal("rise").executes(context -> jump(context.getSource(), RedMoon.RISE)))
                .then(Commands.literal("wave").then(Commands.argument("number", IntegerArgumentType.integer(1, RedMoon.WAVES))
                        .executes(context -> jump(context.getSource(), RedMoon.STARTS[IntegerArgumentType.getInteger(context, "number") - 1]))))
                .then(Commands.literal("dawn").executes(context -> {
                    ServerLevel level = context.getSource().getServer().overworld();
                    level.setDayTime((RedMoon.day(level.getDayTime()) - 1) * RedMoon.DAY + RedMoon.DAWN);
                    return 1;
                }));
    }

    private static int jump(CommandSourceStack source, int hour) {
        ServerLevel level = source.getServer().overworld();
        long day = RedMoon.day(level.getDayTime());
        RedMoon moon = RedMoon.get(source.getServer());
        if (!moon.isUp()) moon.call(day);
        level.setDayTime((day - 1) * RedMoon.DAY + hour);
        return 1;
    }

    public static LiteralArgumentBuilder<CommandSourceStack> dex() {
        return Commands.literal("dex")
                .then(Commands.literal("fill").then(Commands.argument("percent", IntegerArgumentType.integer(1, 100)).executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    DexNotes.fill(player, IntegerArgumentType.getInteger(context, "percent"));
                    DexEvents.open(player);
                    return DexNotes.all(player).size();
                })))
                .then(Commands.literal("clear").executes(context -> {
                    DexNotes.clear(context.getSource().getPlayerOrException());
                    return Dex.size();
                }));
    }
}
