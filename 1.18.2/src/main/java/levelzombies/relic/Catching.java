package levelzombies.relic;

import net.minecraft.world.entity.monster.Zombie;
import levelzombies.growth.Devouring;
import levelzombies.data.ZombieData;
import levelzombies.LevelZombies;
import levelzombies.ModSounds;
import levelzombies.ability.Mount;
import levelzombies.data.KeptZombies;
import levelzombies.growth.TickEndQueue;
import levelzombies.mixin.MobAccess;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** 왕관이 영혼을 빨아들이는 동안. 몹은 태그로 옮겨 두었다가, 실패하면 그 자리에 다시 내놓는다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
final class Catching {
    static final int TICKS = 56;
    /** 왕관이 들썩이는 때 */
    private static final int[] WOBBLES = {16, 28, 40};
    private static final int ANGRY_TICKS = 200;
    private static final List<Catching> RUNNING = new ArrayList<>();

    private final ServerLevel level;
    private final UUID player;
    private final UUID mob;
    private final CompoundTag body = new CompoundTag();
    private final Vec3 place;
    private final Breed breed;
    private final int grown;

    private Catching(Player player, Mob mob, Breed breed, int grown) {
        this.level = (ServerLevel) player.level;
        this.player = player.getUUID();
        this.mob = mob.getUUID();
        this.breed = breed;
        this.grown = grown;
        this.place = mob.position();
    }

    static void start(Player player, Mob mob, Breed breed, int level, boolean caught) {
        Catching one = new Catching(player, mob, breed, level);
        mob.ejectPassengers();
        // 기마병은 말과 함께 담긴다.
        Entity root = mob.getVehicle() != null && Mount.isMount(mob.getVehicle()) ? mob.getVehicle() : mob;
        if (root == mob) mob.stopRiding();
        // 저장한 몸은 놓치면 되돌아온다. 삼킨 것이 두 번 나오지 않게, 담기면 먼저 토하고 놓치면 저장한 몸만 갖는다.
        if (caught && mob instanceof Zombie zombie) Devouring.spill(zombie);
        if (!root.save(one.body)) return;
        if (ZombieData.ready(mob) != null) ZombieData.ready(mob).stomach().empty();
        RUNNING.add(one);
        int end = caught ? TICKS : WOBBLES[player.getRandom().nextInt(WOBBLES.length)] + 10;
        RelicCue.CATCH.show(player, null, end / 20.0, List.of(one.place.add(0, mob.getBbHeight() / 2, 0)));
        if (caught) dropBorrowed(mob);
        root.getIndirectPassengers().forEach(Entity::discard);
        root.discard();
        Crown.sound(player, ModSounds.SOUL_HARVEST, 1, 0.8F);
        for (int i = 0; i < WOBBLES.length && WOBBLES[i] < end; i++) {
            float pitch = 0.9F + 0.15F * i;
            TickEndQueue.add(WOBBLES[i], () -> {
                if (one.owner() != null) Crown.sound(one.owner(), ModSounds.STATUE_CLINK, 1, pitch);
            });
        }
        TickEndQueue.add(end, () -> one.finish(caught));
    }

    /** 플레이어에게서 주운 것은 담길 때 떨어뜨린다. */
    private static void dropBorrowed(Mob mob) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (((MobAccess) mob).levelzombies$dropChance(slot) > 1 && !mob.getItemBySlot(slot).isEmpty()) mob.spawnAtLocation(mob.getItemBySlot(slot).copy());
        }
    }

    private Player owner() {
        Player here = level.getPlayerByUUID(player);
        return here != null ? here : level.getServer().getPlayerList().getPlayer(player);
    }

    private void finish(boolean caught) {
        if (!RUNNING.remove(this)) return;
        Player owner = owner() == null || !owner().isAlive() ? null : owner();
        ItemStack crown = owner == null ? ItemStack.EMPTY : Crown.find(owner);
        if (!caught || crown.isEmpty() || Crown.captives(crown).size() >= Crown.MOST) {
            escape(owner);
            return;
        }
        KeptZombies.get(level.getServer()).remove(mob);
        Crown.add(owner, crown, breed, grown);
        owner.displayClientMessage(new TranslatableComponent("levelzombies.crown.caught", breed.title()).withStyle(ChatFormatting.GREEN), true);
        RelicCue.CAUGHT.show(owner);
        Crown.sound(owner, ModSounds.PROMOTE, 0.8F, 1.3F);
    }

    /** 화가 나서 더 세게 덤빈다. */
    private void escape(Player owner) {
        Entity back = EntityType.loadEntityRecursive(body, level, entity -> {
            entity.moveTo(place.x, place.y, place.z, entity.getYRot(), entity.getXRot());
            return entity;
        });
        if (back == null) return;
        level.addFreshEntityWithPassengers(back);
        RelicCue.ESCAPED.showAt(back, place, 0);
        Crown.sound(back, ModSounds.BARRIER_BREAK, 1, 0.9F);
        back.getSelfAndPassengers().filter(entity -> entity instanceof Mob).map(entity -> (Mob) entity).forEach(angry -> {
            angry.heal(angry.getMaxHealth() * 0.25F);
            angry.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, ANGRY_TICKS));
            angry.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, ANGRY_TICKS));
            if (owner != null && !owner.isCreative()) angry.setTarget(owner);
        });
        if (owner != null) owner.displayClientMessage(new TranslatableComponent("levelzombies.crown.escaped", breed.title()).withStyle(ChatFormatting.RED), true);
    }

    /** 담는 도중에 서버를 꺼도 몹이 없어지지 않는다. */
    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent event) {
        List.copyOf(RUNNING).forEach(one -> one.finish(false));
        RUNNING.clear();
    }
}
