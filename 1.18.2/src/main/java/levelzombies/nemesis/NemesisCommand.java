package levelzombies.nemesis;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import levelzombies.data.Kind;
import levelzombies.data.ZombieData;
import levelzombies.growth.Growth;
import levelzombies.moon.RedMoon;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * 시험용 명령어. 모두 쓴 사람의 숙적에게 한다.
 * /levelzombies nemesis make [단계]: 가까운 좀비가, 없으면 새 좀비가 내 이름을 기억한다.
 * /levelzombies nemesis letter|raid: 편지가 오는 저녁, 쳐들어오는 밤으로 시계를 옮긴다.
 * /levelzombies nemesis flag 모양|token 단계|clear
 * /levelzombies nemesis fellow 횟수: 가까운 [동료애] 좀비가 그만큼 동료를 잃은 것으로 친다.
 */
public final class NemesisCommand {
    private static final SimpleCommandExceptionType NONE = new SimpleCommandExceptionType(new TranslatableComponent("levelzombies.nemesis.none"));
    private static final double NEAR = 24;

    private NemesisCommand() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> tree() {
        return Commands.literal("nemesis")
                .then(Commands.literal("make").executes(context -> make(context, 0))
                        .then(Commands.argument("stage", IntegerArgumentType.integer(0, Grudge.LAST)).executes(context -> make(context, IntegerArgumentType.getInteger(context, "stage")))))
                .then(Commands.literal("letter").executes(context -> plan(context, NemesisEvents.LETTER, 1)))
                .then(Commands.literal("raid").executes(context -> plan(context, NemesisEvents.COME, 0)))
                .then(Commands.literal("flag").then(Commands.argument("style", StringArgumentType.word())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(Arrays.stream(FlagStyle.values()).map(FlagStyle::id), builder))
                        .executes(NemesisCommand::flag)))
                .then(Commands.literal("token").then(Commands.argument("powers", IntegerArgumentType.integer(1, 7)).executes(context -> {
                    context.getSource().getPlayerOrException().getInventory().add(NemesisToken.of(1, Lesson.unpack(IntegerArgumentType.getInteger(context, "powers"))));
                    return 1;
                })))
                .then(Commands.literal("fellow").then(Commands.argument("times", IntegerArgumentType.integer(1, Fellows.MOST)).executes(NemesisCommand::fellow)))
                .then(Commands.literal("clear").executes(context -> {
                    Nemeses nemeses = Nemeses.get(context.getSource().getServer());
                    nemeses.end(feud(context));
                    return 1;
                }));
    }

    private static Nemeses.Feud feud(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Nemeses.Feud feud = Nemeses.get(context.getSource().getServer()).of(context.getSource().getPlayerOrException().getUUID());
        if (feud == null) throw NONE.create();
        return feud;
    }

    private static int make(CommandContext<CommandSourceStack> context, int stage) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        ServerLevel level = context.getSource().getLevel();
        Nemeses nemeses = Nemeses.get(level.getServer());
        if (nemeses.of(player.getUUID()) != null) nemeses.end(nemeses.of(player.getUUID()));
        Zombie zombie = level.getEntitiesOfClass(Zombie.class, player.getBoundingBox().inflate(NEAR), one -> {
            ZombieData data = ZombieData.ready(one);
            return one.isAlive() && data != null && !data.isMinion() && !data.grudge.isNemesis() && data.grudge.gang() == null;
        }).stream().min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
        if (zombie == null) {
            Vec3 way = Vec3.directionFromRotation(0, player.getYRot());
            zombie = Growth.summon(level, player.position().add(way.scale(4)), player.getYRot() + 180, 2, 5, Kind.NORMAL, MobSpawnType.COMMAND);
        }
        if (zombie == null) throw NONE.create();
        ZombieData data = ZombieData.get(zombie);
        Nemeses.Feud feud = nemeses.remember(player, zombie, data);
        feud.stage = stage;
        feud.met = Nemeses.today(level.getServer()) - Math.min(stage, 2);
        nemeses.catchUp(feud, zombie, data);
        return 1;
    }

    /** 며칠 안에 오는 때로 시계를 옮긴다. 붉은 달이 오는 밤은 건너뛴다. */
    private static int plan(CommandContext<CommandSourceStack> context, int hour, int later) throws CommandSyntaxException {
        Nemeses.Feud feud = feud(context);
        ServerLevel level = context.getSource().getServer().overworld();
        RedMoon moon = RedMoon.get(level.getServer());
        long day = RedMoon.day(level.getDayTime());
        if (Math.floorMod(level.getDayTime(), (long) RedMoon.DAY) >= hour) day++;
        while (moon.isComing(day + later)) day++;
        Nemeses.get(level.getServer()).put(feud, day + later, later == 0);
        level.setDayTime((day - 1) * RedMoon.DAY + hour);
        return 1;
    }

    private static int flag(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        String id = StringArgumentType.getString(context, "style");
        FlagStyle style = Arrays.stream(FlagStyle.values()).filter(one -> one.id().equals(id.toLowerCase(Locale.ROOT))).findFirst().orElse(FlagStyle.NORMAL);
        ItemStack flag = NemesisFlag.of(style, player.getUUID(), player.getGameProfile().getName(), 1);
        player.getInventory().add(flag);
        return 1;
    }

    private static int fellow(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        int times = IntegerArgumentType.getInteger(context, "times"), done = 0;
        List<Zombie> zombies = context.getSource().getLevel().getEntitiesOfClass(Zombie.class, player.getBoundingBox().inflate(NEAR), one -> {
            ZombieData data = ZombieData.ready(one);
            return one.isAlive() && data != null && data.level(levelzombies.ability.MidAbilities.FELLOWSHIP) > 0;
        });
        if (zombies.isEmpty()) throw NONE.create();
        for (Zombie zombie : zombies) {
            ZombieData data = ZombieData.get(zombie);
            for (int i = 0; i < times && data.fellows.count() < Fellows.MOST; i++, done++) Fellows.inherit(zombie, data);
        }
        return done;
    }
}
