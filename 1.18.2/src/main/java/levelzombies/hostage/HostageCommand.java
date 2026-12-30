package levelzombies.hostage;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.phys.AABB;

import java.util.Comparator;

/** 시험용 명령어 /levelzombies hostage */
public final class HostageCommand {
    private static final double RANGE = 64;
    private static final SimpleCommandExceptionType NOBODY = new SimpleCommandExceptionType(new TranslatableComponent("levelzombies.command.no_hostage"));

    private HostageCommand() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> tree() {
        return Commands.literal("hostage")
                .then(Commands.literal("start").executes(context -> {
                    nearest(context.getSource(), Hostage.State.HELD).hurry();
                    return 1;
                }));
    }

    private static Hostage nearest(CommandSourceStack source, Hostage.State state) throws CommandSyntaxException {
        return source.getLevel().getEntitiesOfClass(Hostage.class, AABB.ofSize(source.getPosition(), RANGE, RANGE, RANGE), hostage -> hostage.isAlive() && hostage.state() == state)
                .stream().min(Comparator.comparingDouble(each -> each.distanceToSqr(source.getPosition()))).orElseThrow(NOBODY::create);
    }
}
