package levelzombies.growth;

import levelzombies.LevelZombies;
import levelzombies.data.Kind;
import levelzombies.data.ZombieData;
import levelzombies.lord.DeadLord;
import levelzombies.lord.Form;
import levelzombies.myth.MythEvents;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 발전 과제 가운데 게임의 조건만으로는 알 수 없는 것. 보스를 잡으면 함께 싸운 사람이 모두 달성한다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class Deeds {
    private static final String DONE = "done";
    private static final double MEET_RANGE = 24;

    private Deeds() {
    }

    public static void award(ServerPlayer player, String id) {
        Advancement deed = player.getServer().getAdvancements().getAdvancement(LevelZombies.id(id));
        if (deed != null) player.getAdvancements().award(deed, DONE);
    }

    public static boolean has(ServerPlayer player, String id) {
        Advancement deed = player.getServer().getAdvancements().getAdvancement(LevelZombies.id(id));
        if (deed == null) return true;
        AdvancementProgress progress = player.getAdvancements().getOrStartProgress(deed);
        return progress.isDone();
    }

    public static void awardNear(ServerLevel level, Vec3 place, String id) {
        for (ServerPlayer player : level.players()) if (!player.isSpectator() && player.position().distanceTo(place) <= BossParty.RANGE) award(player, id);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel level) || !MythEvents.isKilledByPlayer(victim, event.getSource())) return;
        ZombieData data = ZombieData.ready(victim);
        if (data != null) {
            if (victim.getKillCredit() instanceof ServerPlayer player && !(player instanceof FakePlayer)) award(player, "root");
            return;
        }
        if (!BossParty.counts(victim)) return;
        String id = victim instanceof DeadLord lord ? lord.form() == Form.KING ? "king_of_dead" : "dead_lord" : ForgeRegistries.ENTITY_TYPES.getKey(victim.getType()).getPath();
        // 여명 교단은 의식이 다 끝난 뒤에 준다.
        if (!id.equals("dawn_priest")) awardNear(level, victim.position(), id);
        if (id.equals("king_of_dead")) awardNear(level, victim.position(), "dead_lord");
        if (victim.getKillCredit() instanceof ServerPlayer player && !(player instanceof FakePlayer)) award(player, id.equals("dawn_priest") ? "root" : id);
    }

    /** 네크로맨서를 만났는지 2초마다 본다. */
    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount % 40 != 0 || player.isSpectator() || player instanceof FakePlayer) return;
        if (has(player, "necromancer")) return;
        for (Zombie zombie : player.level().getEntitiesOfClass(Zombie.class, player.getBoundingBox().inflate(MEET_RANGE), LivingEntity::isAlive)) {
            ZombieData data = ZombieData.ready(zombie);
            if (data == null || data.kind() != Kind.NECROMANCER || !player.hasLineOfSight(zombie)) continue;
            award(player, "necromancer");
            return;
        }
    }
}
