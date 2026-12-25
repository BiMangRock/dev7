package levelzombies.growth;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import levelzombies.LevelZombies;
import levelzombies.ability.Abilities;
import levelzombies.ability.Ability;
import levelzombies.data.Kind;
import levelzombies.data.ZombieData;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Arrays;

/**
 * 시험용 명령어. 치트가 켜져 있어야 쓸 수 있다.
 * /levelzombies summon 등급 [레벨] [종류]
 * /levelzombies levelup 대상 횟수
 * /levelzombies ability 대상 능력 레벨
 * /levelzombies clear 대상
 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class ZombieCommand {
    private static final int MAX_LEVELS = 200;
    private static final DynamicCommandExceptionType UNKNOWN_ABILITY = new DynamicCommandExceptionType(
            id -> new TranslatableComponent("levelzombies.command.unknown_ability", id));

    private ZombieCommand() {
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("levelzombies").requires(source -> source.hasPermission(2))
                .then(Commands.literal("summon")
                        .then(Commands.argument("grade", IntegerArgumentType.integer(0, ZombieData.MAX_GRADE))
                                .executes(context -> summon(context, 1, Kind.NORMAL))
                                .then(Commands.argument("level", IntegerArgumentType.integer(1, MAX_LEVELS))
                                        .executes(context -> summon(context, IntegerArgumentType.getInteger(context, "level"), Kind.NORMAL))
                                        .then(Commands.argument("kind", StringArgumentType.word())
                                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                                        Arrays.stream(Kind.values()).map(Kind::id), builder))
                                                .executes(context -> summon(context, IntegerArgumentType.getInteger(context, "level"),
                                                        Kind.byId(StringArgumentType.getString(context, "kind"))))))))
                .then(Commands.literal("levelup")
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .then(Commands.argument("times", IntegerArgumentType.integer(1, MAX_LEVELS))
                                        .executes(ZombieCommand::levelUp))))
                .then(Commands.literal("clear")
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .executes(ZombieCommand::clear)))
                .then(Commands.literal("ability")
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .then(Commands.argument("ability", StringArgumentType.word())
                                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                                Abilities.all().stream().map(ability -> ability.id), builder))
                                        .then(Commands.argument("level", IntegerArgumentType.integer(0, 100))
                                                .executes(ZombieCommand::ability))))));
    }

    private static int summon(CommandContext<CommandSourceStack> context, int level, Kind kind) {
        CommandSourceStack source = context.getSource();
        Zombie zombie = EntityType.ZOMBIE.create(source.getLevel());
        if (zombie == null) return 0;
        Vec3 position = source.getPosition();
        zombie.moveTo(position.x, position.y, position.z, source.getRotation().y, 0);
        zombie.finalizeSpawn(source.getLevel(), source.getLevel().getCurrentDifficultyAt(zombie.blockPosition()),
                MobSpawnType.COMMAND, null, null);
        ZombieData data = ZombieData.get(zombie);
        data.forceGrade(IntegerArgumentType.getInteger(context, "grade"));
        data.forceKind(kind);
        Growth.initialize(zombie, data);
        source.getLevel().addFreshEntityWithPassengers(zombie);
        for (int i = 1; i < level; i++) Growth.levelUp(zombie, data);
        zombie.setHealth(zombie.getMaxHealth());
        return done(source, 1);
    }

    private static int levelUp(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        int count = 0;
        for (Entity entity : EntityArgument.getEntities(context, "targets")) {
            ZombieData data = ZombieData.ready(entity);
            if (data == null || data.isMinion()) continue;
            for (int i = 0; i < IntegerArgumentType.getInteger(context, "times"); i++) Growth.levelUp((Zombie) entity, data);
            count++;
        }
        return done(context.getSource(), count);
    }

    private static int ability(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String id = StringArgumentType.getString(context, "ability");
        Ability ability = Abilities.byId(id);
        if (ability == null) throw UNKNOWN_ABILITY.create(id);
        int count = 0;
        for (Entity entity : EntityArgument.getEntities(context, "targets")) {
            ZombieData data = ZombieData.ready(entity);
            if (data == null) continue;
            int before = data.ownLevel(ability);
            data.setAbility(ability, IntegerArgumentType.getInteger(context, "level"));
            if (data.ownLevel(ability) > before) ability.onGain((Zombie) entity, data, data.ownLevel(ability));
            ZombieStats.refresh((Zombie) entity, data);
            count++;
        }
        return done(context.getSource(), count);
    }

    /** 능력을 모두 지운다. */
    private static int clear(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        int count = 0;
        for (Entity entity : EntityArgument.getEntities(context, "targets")) {
            ZombieData data = ZombieData.ready(entity);
            if (data == null) continue;
            data.clearNight();
            data.forEachAbility((ability, lv) -> data.setAbility(ability, 0));
            ZombieStats.refresh((Zombie) entity, data);
            count++;
        }
        return done(context.getSource(), count);
    }

    private static int done(CommandSourceStack source, int count) {
        source.sendSuccess(new TranslatableComponent("levelzombies.command.done", count), true);
        return count;
    }
}
