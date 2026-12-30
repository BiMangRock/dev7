package levelzombies.lord;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import levelzombies.data.Kind;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.phys.AABB;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/** 시험용 명령어 /levelzombies lord */
public final class LordCommand {
    private static final double CAST_RANGE = 48;
    private static final SimpleCommandExceptionType CANNOT_CAST = new SimpleCommandExceptionType(new TranslatableComponent("levelzombies.command.lord_cast"));

    private LordCommand() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> tree() {
        return Commands.literal("lord")
                .then(Commands.literal("summon").then(Commands.argument("count", IntegerArgumentType.integer(Lords.LEAST, Lords.MOST))
                        .executes(context -> summon(context.getSource(), IntegerArgumentType.getInteger(context, "count"), "", Mutant.NONE))
                        .then(Commands.argument("kinds", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(Arrays.stream(Kind.values()).map(Kind::id), builder))
                                .executes(context -> summon(context.getSource(), IntegerArgumentType.getInteger(context, "count"),
                                        StringArgumentType.getString(context, "kinds"), Mutant.NONE))
                                .then(Commands.argument("mutant", StringArgumentType.word())
                                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(Arrays.stream(Mutant.values()).map(Mutant::id), builder))
                                        .executes(context -> summon(context.getSource(), IntegerArgumentType.getInteger(context, "count"),
                                                StringArgumentType.getString(context, "kinds"), Mutant.byId(StringArgumentType.getString(context, "mutant"))))))))
                .then(Commands.literal("gather").then(Commands.argument("count", IntegerArgumentType.integer(Lords.LEAST, Lords.MOST))
                        .then(Commands.argument("scene", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(Arrays.stream(Rise.values()).map(Rise::id), builder))
                                .executes(context -> gather(context.getSource(), IntegerArgumentType.getInteger(context, "count"), StringArgumentType.getString(context, "scene"), Mutant.NONE))
                                .then(Commands.argument("mutant", StringArgumentType.word())
                                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(Arrays.stream(Mutant.values()).map(Mutant::id), builder))
                                        .executes(context -> gather(context.getSource(), IntegerArgumentType.getInteger(context, "count"),
                                                StringArgumentType.getString(context, "scene"), Mutant.byId(StringArgumentType.getString(context, "mutant"))))))))
                .then(Commands.literal("cast").then(Commands.argument("skill", StringArgumentType.word())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(Arrays.stream(Skill.values()).map(Skill::id), builder))
                        .executes(context -> cast(context.getSource(), Skill.byId(StringArgumentType.getString(context, "skill"))))));
    }

    /** kinds는 "killer+healer"처럼 많이 섞을 것부터 최대 셋. normal이면 일반 좀비만 */
    private static int summon(CommandSourceStack source, int count, String kinds, Mutant mutant) {
        List<Kind> picked = kinds.isEmpty() ? List.of() : Arrays.stream(kinds.split("\\+")).map(Kind::byId)
                .filter(kind -> kind != Kind.NECROMANCER).distinct().limit(3).toList();
        if (Lords.summon(source.getLevel(), source.getPosition(), source.getRotation().y, count, picked, mutant) == null) return 0;
        source.sendSuccess(new TranslatableComponent("levelzombies.command.done", 1), true);
        return 1;
    }

    /** 합쳐지는 장면을 골라서 처음부터 본다. 없는 이름이면 무작위다. */
    private static int gather(CommandSourceStack source, int count, String scene, Mutant mutant) {
        Lords.call(source.getLevel(), source.getPosition(), source.getRotation().y, count, List.of(), mutant, Rise.byId(scene));
        source.sendSuccess(new TranslatableComponent("levelzombies.command.done", 1), true);
        return 1;
    }

    private static int cast(CommandSourceStack source, Skill skill) throws CommandSyntaxException {
        DeadLord lord = source.getLevel().getEntitiesOfClass(DeadLord.class, AABB.ofSize(source.getPosition(), CAST_RANGE, CAST_RANGE, CAST_RANGE), DeadLord::isAlive)
                .stream().min(Comparator.comparingDouble(each -> each.distanceToSqr(source.getPosition()))).orElse(null);
        if (lord == null || skill == null || lord.getTarget() == null || !lord.cast(skill, lord.getTarget())) throw CANNOT_CAST.create();
        return 1;
    }
}
