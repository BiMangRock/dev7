package levelzombies.jack;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.Comparator;
import java.util.Locale;

/** 시험용 명령어 /levelzombies circus, /levelzombies jack */
public final class JackCommand {
    private static final double CAST_RANGE = 48;
    private static final int AHEAD = 20;
    private static final SimpleCommandExceptionType CANNOT_CAST = new SimpleCommandExceptionType(new TranslatableComponent("levelzombies.command.jack_cast"));

    private JackCommand() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> tent() {
        return Commands.literal("circus")
                .then(Commands.literal("build").executes(context -> build(context.getSource())))
                .then(Commands.literal("remove").executes(context -> remove(context.getSource())));
    }

    public static LiteralArgumentBuilder<CommandSourceStack> tree() {
        return Commands.literal("jack").then(Commands.literal("cast").then(Commands.argument("skill", StringArgumentType.word())
                .suggests((context, builder) -> SharedSuggestionProvider.suggest(Arrays.stream(Jack.Skill.values()).map(skill -> skill.name().toLowerCase(Locale.ROOT)), builder))
                .executes(context -> cast(context.getSource(), StringArgumentType.getString(context, "skill")))));
    }

    /** 보는 쪽 앞에 세운다. 이미 있으면 치우고 다시 세운다. */
    private static int build(CommandSourceStack source) {
        ServerLevel level = source.getServer().overworld();
        CircusTent tent = CircusTent.of(level);
        tent.remove(level);
        Vec3 place = source.getPosition().add(Vec3.directionFromRotation(0, source.getRotation().y).scale(AHEAD));
        BlockPos floor = new BlockPos(place.x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(place.x), (int) Math.floor(place.z)), place.z);
        tent.build(level, floor);
        source.sendSuccess(new TranslatableComponent("levelzombies.command.done", 1), true);
        return 1;
    }

    private static int remove(CommandSourceStack source) {
        ServerLevel level = source.getServer().overworld();
        CircusTent.of(level).remove(level);
        source.sendSuccess(new TranslatableComponent("levelzombies.command.done", 1), true);
        return 1;
    }

    private static int cast(CommandSourceStack source, String name) throws CommandSyntaxException {
        Jack jack = source.getLevel().getEntitiesOfClass(Jack.class, AABB.ofSize(source.getPosition(), CAST_RANGE, CAST_RANGE, CAST_RANGE), one -> one.isAlive() && one.isMain())
                .stream().min(Comparator.comparingDouble(each -> each.distanceToSqr(source.getPosition()))).orElse(null);
        Jack.Skill skill = Arrays.stream(Jack.Skill.values()).filter(one -> one.name().equalsIgnoreCase(name)).findFirst().orElse(null);
        if (jack == null || skill == null || !jack.canUse(skill)) throw CANNOT_CAST.create();
        jack.useNext(skill);
        return 1;
    }
}
