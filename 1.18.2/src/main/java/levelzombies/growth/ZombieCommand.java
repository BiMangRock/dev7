package levelzombies.growth;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import levelzombies.LevelZombies;
import levelzombies.ability.Abilities;
import levelzombies.ability.Ability;
import levelzombies.bounty.BountyCommand;
import levelzombies.child.ChildCommand;
import levelzombies.data.Kind;
import levelzombies.data.ZombieData;
import levelzombies.dawn.DawnCommand;
import levelzombies.hostage.HostageCommand;
import levelzombies.jack.JackCommand;
import levelzombies.lord.LordCommand;
import levelzombies.moon.MoonCommand;
import levelzombies.myth.MythGear;
import levelzombies.myth.MythWeapon;
import levelzombies.scroll.Carving;
import levelzombies.scroll.Engraving;
import levelzombies.scroll.Rune;
import levelzombies.scroll.ScrollCue;
import levelzombies.nemesis.NemesisCommand;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Arrays;

/**
 * 시험용 명령어. 치트가 켜져 있어야 쓸 수 있다.
 * /levelzombies summon 등급 [레벨] [종류]
 * /levelzombies lord summon 마릿수 [종류+종류+종류] [돌연변이]: 망자의 군주
 * /levelzombies lord cast 스킬: 가까운 망자의 군주가 그 스킬을 쓴다.
 * /levelzombies levelup 대상 횟수
 * /levelzombies ability 대상 능력 레벨
 * /levelzombies clear 대상
 * /levelzombies myth level 레벨, /levelzombies myth gauge: 손에 든 신화 아이템
 * /levelzombies scroll carve 보스 확률 [강화], /levelzombies scroll sign 보스: 보스 주문서
 * /levelzombies bounty board|pay 등급 배수|village: 현상수배
 * /levelzombies child begin|grow|form|points|learn|ready|cast|merchant: 아기 클로리스
 * /levelzombies moon rise|wave 번호|dawn: 붉은 달
 * /levelzombies dex fill 퍼센트|clear: 좀비 도감
 * /levelzombies nemesis make [단계]|letter|raid|flag 모양|token 힘|fellow 횟수|clear: 숙적과 동료애
 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class ZombieCommand {
    private static final int MAX_LEVELS = 200;
    private static final DynamicCommandExceptionType UNKNOWN_ABILITY = new DynamicCommandExceptionType(
            id -> new TranslatableComponent("levelzombies.command.unknown_ability", id));

    private static final SimpleCommandExceptionType NO_MYTH = new SimpleCommandExceptionType(new TranslatableComponent("levelzombies.command.no_myth"));

    private static final DynamicCommandExceptionType UNKNOWN_SCROLL = new DynamicCommandExceptionType(id -> new TranslatableComponent("levelzombies.command.unknown_scroll", id));
    private static final SimpleCommandExceptionType NO_WEAPON = new SimpleCommandExceptionType(new TranslatableComponent("levelzombies.command.no_weapon"));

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
                .then(LordCommand.tree()).then(JackCommand.tent()).then(JackCommand.tree()).then(DawnCommand.tree()).then(HostageCommand.tree()).then(ChildCommand.tree()).then(BountyCommand.tree()).then(MoonCommand.moon()).then(MoonCommand.dex()).then(NemesisCommand.tree())
                .then(Commands.literal("levelup")
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .then(Commands.argument("times", IntegerArgumentType.integer(1, MAX_LEVELS))
                                        .executes(ZombieCommand::levelUp))))
                .then(Commands.literal("clear")
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .executes(ZombieCommand::clear)))
                .then(Commands.literal("myth")
                        .then(Commands.literal("level")
                                .then(Commands.argument("level", IntegerArgumentType.integer(1, MythGear.MAX_LEVEL))
                                        .executes(context -> myth(context, IntegerArgumentType.getInteger(context, "level")))))
                        .then(Commands.literal("gauge").executes(context -> myth(context, 0))))
                .then(Commands.literal("scroll")
                        .then(Commands.literal("carve").then(engraving().then(Commands.argument("chance", IntegerArgumentType.integer(1, 100))
                                .executes(context -> carve(context, 0))
                                .then(Commands.argument("level", IntegerArgumentType.integer(0))
                                        .executes(context -> carve(context, IntegerArgumentType.getInteger(context, "level")))))))
                        .then(Commands.literal("sign").then(engraving().executes(ZombieCommand::sign))))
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
        Zombie zombie = Growth.summon(source.getLevel(), source.getPosition(), source.getRotation().y,
                IntegerArgumentType.getInteger(context, "grade"), level, kind, MobSpawnType.COMMAND);
        if (zombie == null) return 0;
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

    /** 손에 든 신화 아이템의 레벨을 정하거나, level이 0이면 게이지와 영혼을 채운다. */
    private static int myth(CommandContext<CommandSourceStack> context, int level) throws CommandSyntaxException {
        ItemStack stack = context.getSource().getPlayerOrException().getMainHandItem();
        if (!MythGear.is(stack)) throw NO_MYTH.create();
        if (level > 0) MythGear.setLevel(stack, level);
        else MythWeapon.fill(stack);
        context.getSource().sendSuccess(new TranslatableComponent("levelzombies.command.myth", stack.getHoverName(), MythGear.level(stack)), true);
        return 1;
    }

    // ---- 보스 주문서 ----

    private static RequiredArgumentBuilder<CommandSourceStack, String> engraving() {
        return Commands.argument("boss", StringArgumentType.word()).suggests((context, builder) -> SharedSuggestionProvider.suggest(Arrays.stream(Engraving.values()).map(Engraving::id), builder));
    }

    private static Engraving engraving(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String id = StringArgumentType.getString(context, "boss");
        Engraving kind = Engraving.byId(id);
        if (kind == null) throw UNKNOWN_SCROLL.create(id);
        return kind;
    }

    private static int carve(CommandContext<CommandSourceStack> context, int level) throws CommandSyntaxException {
        ItemStack weapon = context.getSource().getPlayerOrException().getMainHandItem();
        Engraving kind = engraving(context);
        if (!Carving.fits(weapon)) throw NO_WEAPON.create();
        Rune rune = new Rune(kind, IntegerArgumentType.getInteger(context, "chance"), level);
        context.getSource().sendSuccess(rune.addLine(weapon).title(), true);
        return 1;
    }

    private static int sign(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ScrollCue.SIGN.showAll(context.getSource().getPlayerOrException(), engraving(context).ordinal());
        return 1;
    }

    private static int done(CommandSourceStack source, int count) {
        source.sendSuccess(new TranslatableComponent("levelzombies.command.done", count), true);
        return count;
    }
}
