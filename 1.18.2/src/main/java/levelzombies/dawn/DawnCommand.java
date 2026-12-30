package levelzombies.dawn;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import levelzombies.reward.DawnRelic;
import levelzombies.reward.Rest;
import levelzombies.reward.Rewards;
import levelzombies.reward.Spoils;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

import java.util.Arrays;
import java.util.Comparator;
import java.util.Locale;

/** 시험용 명령어 /levelzombies dawn */
public final class DawnCommand {
    private static final double CAST_RANGE = 64;
    private static final SimpleCommandExceptionType CANNOT_CAST = new SimpleCommandExceptionType(new TranslatableComponent("levelzombies.command.dawn_cast"));
    private static final SimpleCommandExceptionType NO_RELIC = new SimpleCommandExceptionType(new TranslatableComponent("levelzombies.command.dawn_relic"));

    private DawnCommand() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> tree() {
        return Commands.literal("dawn")
                .then(Commands.literal("call").executes(context -> call(context.getSource())))
                .then(Commands.literal("remove").executes(context -> remove(context.getSource())))
                .then(Commands.literal("unmask").executes(context -> unmask(context.getSource())))
                .then(Commands.literal("pilgrim").executes(context -> pilgrim(context.getSource())))
                .then(Commands.literal("start").executes(context -> start(context.getSource())))
                .then(Commands.literal("last").executes(context -> last(context.getSource())))
                .then(Commands.literal("saved").then(Commands.argument("count", IntegerArgumentType.integer(0, Congregation.BOOTHS)).executes(context -> saved(context.getSource(), IntegerArgumentType.getInteger(context, "count")))))
                .then(Commands.literal("gift").then(Commands.argument("saved", IntegerArgumentType.integer(0, Congregation.BOOTHS)).executes(context -> gift(context.getSource(), IntegerArgumentType.getInteger(context, "saved")))))
                .then(Commands.literal("upgrade").then(Commands.argument("level", IntegerArgumentType.integer(0)).executes(context -> upgrade(context.getSource(), IntegerArgumentType.getInteger(context, "level")))))
                .then(Commands.literal("rested").executes(context -> rested(context.getSource())))
                .then(Commands.literal("cast").then(Commands.argument("skill", StringArgumentType.word())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(Arrays.stream(DawnPriest.Skill.values()).map(skill -> skill.name().toLowerCase(Locale.ROOT)), builder))
                        .executes(context -> cast(context.getSource(), StringArgumentType.getString(context, "skill")))));
    }

    private static int done(CommandSourceStack source) {
        source.sendSuccess(new TranslatableComponent("levelzombies.command.done", 1), true);
        return 1;
    }

    private static int call(CommandSourceStack source) throws CommandSyntaxException {
        Chapel.Answer answer = Chapel.call(source.getLevel(), source.getPlayerOrException());
        if (answer != Chapel.Answer.CALLED) throw new SimpleCommandExceptionType(new TranslatableComponent("message.levelzombies.chapel." + answer.name().toLowerCase(Locale.ROOT))).create();
        return done(source);
    }

    private static int remove(CommandSourceStack source) {
        ServerLevel level = source.getServer().overworld();
        Chapel.of(level).remove(level);
        return done(source);
    }

    /** 가까이에 떠도는 신자를 부른다. */
    private static int pilgrim(CommandSourceStack source) {
        return Pilgrim.at(source.getLevel(), source.getPosition()) == null ? 0 : done(source);
    }

    private static DawnPriest nearest(CommandSourceStack source) throws CommandSyntaxException {
        return source.getLevel().getEntitiesOfClass(DawnPriest.class, AABB.ofSize(source.getPosition(), CAST_RANGE, CAST_RANGE, CAST_RANGE), DawnPriest::isAlive)
                .stream().min(Comparator.comparingDouble(each -> each.distanceToSqr(source.getPosition()))).orElseThrow(CANNOT_CAST::create);
    }

    /** 바로 가면을 벗게 한다. */
    private static int unmask(CommandSourceStack source) throws CommandSyntaxException {
        DawnPriest priest = nearest(source);
        if (priest.phase() != DawnPriest.Phase.LAW) throw CANNOT_CAST.create();
        priest.setHealth(1);
        return done(source);
    }

    /** 유물을 깬 것처럼 바로 싸움을 시작한다. */
    private static int start(CommandSourceStack source) throws CommandSyntaxException {
        DawnPriest priest = nearest(source);
        if (priest.phase() != DawnPriest.Phase.VIGIL) throw CANNOT_CAST.create();
        priest.wake(Line.DARE);
        return done(source);
    }

    /** 마지막 제물부터 이어지는 최종 단계로 건너뛴다. */
    private static int last(CommandSourceStack source) throws CommandSyntaxException {
        DawnPriest priest = nearest(source);
        if (priest.phase() == DawnPriest.Phase.ENDING) throw CANNOT_CAST.create();
        priest.skipToLast();
        return done(source);
    }

    /** 구한 신도의 수를 정한다. */
    private static int saved(CommandSourceStack source, int count) throws CommandSyntaxException {
        nearest(source).setSaved(count);
        return done(source);
    }

    /** 그만큼 구했을 때의 유물과 여신의 조각을 준다. */
    private static int gift(CommandSourceStack source, int saved) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        player.getInventory().placeItemBackInInventory(Spoils.relic(saved, player.getRandom()));
        player.getInventory().placeItemBackInInventory(new ItemStack(Rewards.SHARD.get(), 5));
        return done(source);
    }

    /** 손에 든 여명의 유물의 강화 수를 정한다. */
    private static int upgrade(CommandSourceStack source, int level) throws CommandSyntaxException {
        ItemStack stack = source.getPlayerOrException().getMainHandItem();
        if (!(stack.getItem() instanceof DawnRelic)) throw NO_RELIC.create();
        DawnRelic.setLevel(stack, level);
        return done(source);
    }

    /** 여명의 유물을 기다리지 않고 다시 쓸 수 있게 한다. */
    private static int rested(CommandSourceStack source) throws CommandSyntaxException {
        Rest.clear(source.getPlayerOrException());
        return done(source);
    }

    private static int cast(CommandSourceStack source, String name) throws CommandSyntaxException {
        DawnPriest priest = nearest(source);
        DawnPriest.Skill skill = Arrays.stream(DawnPriest.Skill.values()).filter(one -> one.name().equalsIgnoreCase(name)).findFirst().orElse(null);
        if (skill == null || !priest.canUse(skill)) throw CANNOT_CAST.create();
        priest.useNext(skill);
        return 1;
    }
}
