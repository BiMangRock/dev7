package levelzombies.net;

import levelzombies.LevelZombies;
import levelzombies.ability.Fishing;
import levelzombies.ability.Treasure;
import levelzombies.ability.Ability;
import levelzombies.ability.HighAbilities;
import levelzombies.ability.MythicAbilities;
import levelzombies.client.DexScreen;
import levelzombies.client.HexView;
import levelzombies.client.MoonView;
import levelzombies.client.bounty.BountyHud;
import levelzombies.client.bounty.BountyScreen;
import levelzombies.client.bounty.GuideView;
import levelzombies.client.ChlorisView;
import levelzombies.client.ClientZombies;
import levelzombies.client.JackView;
import levelzombies.client.PetrifyView;
import levelzombies.client.StoneView;
import levelzombies.client.SleepView;
import levelzombies.client.StunView;
import levelzombies.client.relic.ChildScreen;
import levelzombies.client.dawn.DawnView;
import levelzombies.client.fx.EffectScreen;
import levelzombies.client.nemesis.Marks;
import levelzombies.client.nemesis.NemesisHud;
import levelzombies.data.ZombieData;
import levelzombies.dex.DexEvents;
import levelzombies.growth.Gear;
import levelzombies.mob.Petrify;
import levelzombies.mob.StonePose;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class Network {
    private static final String VERSION = "29";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            LevelZombies.id("main"), () -> VERSION, VERSION::equals, VERSION::equals);

    private Network() {
    }

    public static void init() {
        CHANNEL.registerMessage(0, ZombieSync.class, ZombieSync::write, ZombieSync::read, (message, context) -> {
            context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientZombies.receive(message)));
            context.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(1, Push.class, Push::write, Push::read, (message, context) -> {
            context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientZombies.push(message)));
            context.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(2, Stun.class, Stun::write, Stun::read, (message, context) -> {
            context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> StunView.start(message)));
            context.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(3, Petrified.class, Petrified::write, Petrified::read, (message, context) -> {
            context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> PetrifyView.receive(message)));
            context.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(4, Struggle.class, Struggle::write, Struggle::read, (message, context) -> {
            ServerPlayer player = context.get().getSender();
            if (player != null) context.get().enqueueWork(() -> Petrify.struggle(player));
            context.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(14, Stoned.class, Stoned::write, Stoned::read, (message, context) -> {
            context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> StoneView.receive(message)));
            context.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(10, Charmed.class, Charmed::write, Charmed::read, (message, context) -> {
            context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ChlorisView.charm(message)));
            context.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(11, Drowsy.class, Drowsy::write, Drowsy::read, (message, context) -> {
            context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> SleepView.receive(message)));
            context.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(12, Trick.class, Trick::write, Trick::read, (message, context) -> {
            context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> JackView.receive(message)));
            context.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(13, Vision.class, Vision::write, Vision::read, (message, context) -> {
            context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> DawnView.receive(message)));
            context.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(5, Show.class, Show::write, Show::read, (message, context) -> {
            context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> EffectScreen.receive(message)));
            context.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(6, MythAction.class, MythAction::write, MythAction::read, (message, context) -> {
            ServerPlayer player = context.get().getSender();
            if (player != null) context.get().enqueueWork(() -> message.run(player));
            context.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(20, RelicAction.class, RelicAction::write, RelicAction::read, (message, context) -> {
            ServerPlayer player = context.get().getSender();
            if (player != null) context.get().enqueueWork(() -> message.run(player));
            context.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(30, ChildAction.class, ChildAction::write, ChildAction::read, (message, context) -> {
            ServerPlayer player = context.get().getSender();
            if (player != null) context.get().enqueueWork(() -> message.run(player));
            context.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(31, ChildSheet.class, ChildSheet::write, ChildSheet::read, (message, context) -> {
            context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ChildScreen.receive(message)));
            context.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(40, BountySheet.class, BountySheet::write, BountySheet::read, (message, context) -> {
            context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> BountyScreen.receive(message)));
            context.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(41, BountyNews.class, BountyNews::write, BountyNews::read, (message, context) -> {
            context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> BountyHud.news(message)));
            context.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(42, BountyPayout.class, BountyPayout::write, BountyPayout::read, (message, context) -> {
            context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> BountyHud.payout(message)));
            context.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(43, BountyGuide.class, BountyGuide::write, BountyGuide::read, (message, context) -> {
            context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> GuideView.receive(message)));
            context.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(44, BountyAction.class, BountyAction::write, BountyAction::read, (message, context) -> {
            ServerPlayer player = context.get().getSender();
            if (player != null) context.get().enqueueWork(() -> message.run(player));
            context.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(60, Hex.class, Hex::write, Hex::read, (message, context) -> {
            context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> HexView.receive(message)));
            context.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(50, DexSheet.class, DexSheet::write, DexSheet::read, (message, context) -> {
            context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> DexScreen.receive(message)));
            context.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(51, DexGift.class, DexGift::write, DexGift::read, (message, context) -> {
            ServerPlayer player = context.get().getSender();
            if (player != null) context.get().enqueueWork(() -> DexEvents.claim(player, message.goal()));
            context.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(52, MoonGlow.class, MoonGlow::write, MoonGlow::read, (message, context) -> {
            context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> MoonView.receive(message)));
            context.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(70, NemesisSync.class, NemesisSync::write, NemesisSync::read, (message, context) -> {
            context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> Marks.receive(message)));
            context.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(71, NemesisNote.class, NemesisNote::write, NemesisNote::read, (message, context) -> {
            context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> NemesisHud.receive(message)));
            context.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void note(ServerPlayer player, NemesisNote note) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), note);
    }

    /** 숙적이나 동료애의 모습이 바뀌었다. */
    public static void nemesis(Zombie zombie, ZombieData data) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> zombie), NemesisSync.of(zombie, data));
    }

    public static void nemesis(ServerPlayer player, NemesisSync sync) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), sync);
    }

    /** 걸린 봉인과 사망 선고를 화면에 보여 준다. */
    public static void hex(ServerPlayer player, Hex hex) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), hex);
    }

    /** 받으면 도감이 펼쳐진다. */
    public static void dex(ServerPlayer player, DexSheet sheet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), sheet);
    }

    public static void act(DexGift gift) {
        CHANNEL.sendToServer(gift);
    }

    public static void glow(ServerPlayer player, float strength) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new MoonGlow(strength));
    }

    public static void act(BountyAction action) {
        CHANNEL.sendToServer(action);
    }

    /** 받으면 게시판 창이 열린다. */
    public static void sheet(ServerPlayer player, BountySheet sheet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), sheet);
    }

    public static void news(ServerPlayer player, BountyNews news) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), news);
    }

    public static void payout(ServerPlayer player, BountyPayout payout) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), payout);
    }

    public static void guide(ServerPlayer player, BountyGuide guide) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), guide);
    }

    public static void act(ChildAction action) {
        CHANNEL.sendToServer(action);
    }

    public static void sheet(ServerPlayer player, ChildSheet sheet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), sheet);
    }

    public static void act(RelicAction action) {
        CHANNEL.sendToServer(action);
    }

    public static void act(MythAction action) {
        CHANNEL.sendToServer(action);
    }

    static void show(Entity source, Show show) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> source), show);
    }

    /** 접속한 모두에게 알린다. */
    static void showAll(Show show) {
        CHANNEL.send(PacketDistributor.ALL.noArg(), show);
    }

    public static void stun(ServerPlayer player, int ticks) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Stun(ticks));
    }

    /** 그동안 그 몹 쪽으로 걸어가게 한다. */
    public static void charm(ServerPlayer player, Entity charmer, int ticks) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Charmed(charmer.getId(), ticks));
    }

    public static void drowsy(ServerPlayer player, int amount, int asleepTicks) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Drowsy(amount, asleepTicks));
    }

    /** 장난에 걸린 모습은 보고 있는 모두에게 알린다. */
    public static void trick(LivingEntity victim, Trick trick) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> victim), trick);
    }

    /** 늦게 온 사람에게 알린다. */
    public static void trick(ServerPlayer watcher, Trick trick) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> watcher), trick);
    }

    /** 여명 교단의 싸움을 보고 있는 모두에게 알린다. */
    public static void vision(Entity source, Vision vision) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> source), vision);
    }

    public static void vision(ServerPlayer player, Vision vision) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), vision);
    }

    public static void petrify(LivingEntity entity, int percent) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity), new Petrified(entity.getId(), percent));
    }

    public static void stoned(LivingEntity entity, int age, StonePose pose) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> entity), new Stoned(entity.getId(), age, pose));
    }

    public static void struggle() {
        CHANNEL.sendToServer(new Struggle());
    }

    /** 플레이어를 그 방향으로 민다. 플레이어가 움직이던 속도에 더해진다. */
    public static void push(ServerPlayer player, Vec3 speed) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Push(speed));
    }

    public static void sendToTracking(Zombie zombie, ZombieData data) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> zombie), message(zombie, data));
    }

    public static void sendTo(ServerPlayer player, Zombie zombie, ZombieData data) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message(zombie, data));
    }

    private static ZombieSync message(Zombie zombie, ZombieData data) {
        Map<Ability, Integer> abilities = new LinkedHashMap<>(data.abilities());
        // 중첩은 레벨이 없으므로 대신 마법부여 수를 보여 준다.
        abilities.computeIfPresent(HighAbilities.STACKING, (ability, lv) -> Gear.countEnchantments(zombie));
        return new ZombieSync(zombie.getId(), data.kind(), data.isRaging(), data.feastUntil > 0, data.smellsBlood, data.huntsOffering, data.grade(), data.level(), data.healthScale(),
                data.bodyScale(), data.barrier(), data.revealed, data.level(MythicAbilities.HADES) > 0 && !data.revived(), data.states, data.minionCount,
                abilities, data.night().keySet(), data.bounty.badge(data.kind()), data.stomach().last(), data.captain() > 0, Grim.of(data, zombie.level().getGameTime()), List.copyOf(data.dice()),
                Treasure.seconds(data), Fishing.loot(data));
    }
}
