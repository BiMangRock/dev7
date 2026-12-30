package levelzombies.child;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerPlayer;

import java.util.Arrays;
import java.util.stream.Stream;

/** 시험용 명령어 /levelzombies child */
public final class ChildCommand {
    private static final SimpleCommandExceptionType NO_CHILD = new SimpleCommandExceptionType(new TranslatableComponent("levelzombies.command.no_child"));

    private interface Change {
        void apply(ServerPlayer player, Child child, ChildData data);
    }

    private ChildCommand() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> tree() {
        return Commands.literal("child")
                .then(Commands.literal("begin").then(Commands.literal("flower").executes(context -> begin(context, false))).then(Commands.literal("fire").executes(context -> begin(context, true))))
                .then(Commands.literal("grow").then(Commands.argument("kills", IntegerArgumentType.integer(0)).executes(context -> change(context, (player, child, data) -> {
                    data.kills = IntegerArgumentType.getInteger(context, "kills");
                    Children.grow(player, child, data);
                }))))
                .then(Commands.literal("form").then(Commands.argument("form", StringArgumentType.word())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(Stream.of(Form.values()).map(Form::id), builder))
                        .executes(context -> change(context, (player, child, data) -> setForm(child, data, StringArgumentType.getString(context, "form"))))))
                .then(Commands.literal("points").then(Commands.argument("points", IntegerArgumentType.integer(0)).executes(context -> change(context, (player, child, data) -> Children.addPoints(child, IntegerArgumentType.getInteger(context, "points"))))))
                .then(Commands.literal("learn").then(Commands.argument("skill", StringArgumentType.word())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(Stream.concat(Act.LEARNED.stream(), Act.HIDDEN.stream()).map(Act::id), builder))
                        .executes(context -> change(context, (player, child, data) -> learn(player, child, data, StringArgumentType.getString(context, "skill"))))))
                .then(Commands.literal("ready").executes(context -> change(context, (player, child, data) -> {
                    data.secretReady = 0;
                    data.petalDay = -1;
                    data.mealsToday = 0;
                    child.interrupt();
                    child.rested();
                })))
                .then(Commands.literal("cast").then(Commands.argument("skill", StringArgumentType.word())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(Arrays.stream(Act.values()).map(Act::id), builder))
                        .executes(context -> change(context, (player, child, data) -> cast(child, StringArgumentType.getString(context, "skill"))))))
                .then(Commands.literal("merchant").executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    Children.data(player).savedTrader = true;
                    return FlowerMerchant.arrive(player) ? done(context) : 0;
                }));
    }

    private static int begin(CommandContext<CommandSourceStack> context, boolean fire) throws CommandSyntaxException {
        return Children.begin(context.getSource().getPlayerOrException(), fire) ? done(context) : 0;
    }

    private static int change(CommandContext<CommandSourceStack> context, Change change) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        Child child = Children.of(player);
        if (child == null) throw NO_CHILD.create();
        change.apply(player, child, Children.data(player));
        child.refresh(false);
        Children.save(player);
        return done(context);
    }

    private static void setForm(Child child, ChildData data, String id) {
        for (Form form : Form.values()) {
            if (!form.id().equals(id)) continue;
            data.diet.clear();
            data.diet.add(form);
            data.meals = Math.max(1, data.meals);
            data.form = form;
        }
        child.refresh(false);
        if (data.age() == Age.ADULT) for (int i = 0; i <= data.rank(); i++) data.place(Act.values()[Act.ATTACK.ordinal() + i]);
        ChildCue.CHANGED.show(child);
    }

    private static void learn(ServerPlayer player, Child child, ChildData data, String id) {
        for (Act act : Act.LEARNED) if (act.id().equals(id)) Care.raise(player, child, data, act);
        for (Act act : Act.HIDDEN) {
            if (!act.id().equals(id)) continue;
            Secrets.find(player, child, data, act);
            data.secret = act;
        }
    }

    private static void cast(Child child, String id) {
        Arrays.stream(Act.values()).filter(act -> act.id().equals(id) && act != Act.NONE).findFirst().ifPresent(act -> {
            child.interrupt();
            if (act.group == Act.Group.MOOD) child.play(act, null);
            else Fights.begin(child, act, child.foes(child.position(), 16).stream().findFirst().orElse(null));
        });
    }

    private static int done(CommandContext<CommandSourceStack> context) {
        context.getSource().sendSuccess(new TranslatableComponent("levelzombies.command.done", 1), true);
        return 1;
    }
}
