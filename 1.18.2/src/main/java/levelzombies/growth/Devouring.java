package levelzombies.growth;

import levelzombies.LevelZombies;
import levelzombies.ModSounds;
import levelzombies.ability.HighAbilities;
import levelzombies.ability.Minions;
import levelzombies.bounty.BountyEvents;
import levelzombies.data.KeptZombies;
import levelzombies.data.Stomach;
import levelzombies.data.ZombieData;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.Util;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityLeaveWorldEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.player.PlayerXpEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

/**
 * [흡수] 플레이어를 죽이면 삼킨다. 높은 단계는 아래 단계의 효과도 가진다.
 * 1 체력, 2 공격력과 방어력, 3 경험치를 복사하고, 4 경험치, 5 핫바, 6 나머지 전부를 가져간다.
 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class Devouring {
    private static final int POWER = 2, COPY_EXPERIENCE = 3, TAKE_EXPERIENCE = 4, TAKE_HOTBAR = 5, TAKE_ALL = 6;
    /** 구슬이 땅에 흩어지는 것을 보여 준 뒤에 끌어당긴다. */
    private static final int SCATTER = 15;
    /** 이만큼 지나도 닿지 못하면 바로 준다. */
    private static final int LIMIT = 100;
    private static final int MAX_ORBS = 12;
    private static final double REACH = 0.8;
    private static final String ARROWS = "↑↗→↘↓↙←↖";

    /** 방금 일어난 죽음. 아이템과 경험치는 죽은 다음에 떨어지므로 그때까지 기억한다. */
    private record Bite(Player player, Zombie eater, int stage, boolean keeps, List<ItemStack> hotbar) {
    }

    private static final class Pull {
        final ExperienceOrb orb;
        final Zombie eater;
        int age;

        Pull(ExperienceOrb orb, Zombie eater) {
            this.orb = orb;
            this.eater = eater;
        }
    }

    // 서버 스레드에서만 쓴다. 서버가 꺼지면 끌려가던 구슬은 보통 구슬이 된다.
    @Nullable
    private static Bite bite;
    private static final List<Pull> PULLS = new ArrayList<>();

    private Devouring() {
    }

    // ---- 삼키기 ----

    /** 죽음을 막는 것들이 모두 끝난 뒤 */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlayerDeath(LivingDeathEvent event) {
        if (!(event.getEntityLiving() instanceof Player player) || player instanceof FakePlayer || player.level.isClientSide) return;
        // 서버에 접속하지 않은 가짜 플레이어는 한 번 죽을 때 두 번 불린다.
        if (bite != null && bite.player == player) return;
        Zombie eater = eaterOf(player);
        if (eater == null) return;
        ZombieData data = ZombieData.ready(eater);
        int stage = data.level(HighAbilities.ABSORPTION);
        boolean keeps = player.level.getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY);
        bite = new Bite(player, eater, stage, keeps, IntStream.range(0, Inventory.getSelectionSize()).mapToObj(player.getInventory()::getItem).toList());

        data.stomach().swallow(player.getUUID(), new Stomach.Victim(player.getGameProfile().getName(), player.getMaxHealth(),
                stage >= POWER ? player.getAttributeValue(Attributes.ATTACK_DAMAGE) : 0, stage >= POWER ? player.getArmorValue() : 0,
                !keeps && stage >= TAKE_EXPERIENCE));
        // 다음 사람부터 한 단계 더 가져간다.
        data.setAbility(HighAbilities.ABSORPTION, data.ownLevel(HighAbilities.ABSORPTION) + 1);
        remember(eater, data);
        BountyEvents.onSwallow(eater, player);
        ZombieStats.refresh(eater, data);
        eater.setPersistenceRequired();
        KeptZombies.get(eater.getServer()).update(eater, data);
        Stage.show(Scene.SWALLOW, player, eater, keeps ? 1 : 0, stage, List.of());
        eater.playSound(ModSounds.ABSORB, 1.2F, 0.7F);
        if (stage == COPY_EXPERIENCE || keeps && stage > COPY_EXPERIENCE) Growth.addExperience(eater, data, Math.min(player.experienceLevel * 7, 100));
        if (!keeps && stage >= TAKE_EXPERIENCE && player instanceof ServerPlayer victim) {
            victim.sendMessage(new TranslatableComponent("message.levelzombies.devoured", data.level(), eater.getBlockX(), eater.getBlockY(), eater.getBlockZ()), Util.NIL_UUID);
        }
    }

    /** 마지막으로 때린 좀비. 그 좀비의 독이나 불로 죽어도 같다. 소환수가 죽였으면 부른 좀비가 삼킨다. */
    @Nullable
    private static Zombie eaterOf(Player player) {
        if (!(player.getLastHurtByMob() instanceof Zombie zombie)) return null;
        ZombieData data = ZombieData.ready(zombie);
        if (data != null && data.isMinion()) {
            zombie = Minions.ownerOf(zombie, data);
            data = ZombieData.ready(zombie);
        }
        return data != null && zombie.isAlive() && zombie.level == player.level && data.level(HighAbilities.ABSORPTION) > 0 ? zombie : null;
    }

    /** 떨어지려던 아이템만 가져간다. 다른 모드가 지켜 준 아이템은 여기에 없다. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlayerDrops(LivingDropsEvent event) {
        if (bite == null || event.getEntity() != bite.player || bite.keeps || bite.stage < TAKE_HOTBAR) return;
        Stomach stomach = ZombieData.get(bite.eater).stomach();
        event.getDrops().removeIf(drop -> {
            ItemStack stack = drop.getItem();
            if (bite.stage < TAKE_ALL && bite.hotbar.stream().noneMatch(slot -> slot == stack)) return false;
            stomach.keep(stack.copy());
            return true;
        });
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlayerExperience(LivingExperienceDropEvent event) {
        if (bite == null || event.getEntity() != bite.player || bite.keeps || bite.stage < TAKE_EXPERIENCE) return;
        Player player = bite.player;
        int total = event.getDroppedExperience();
        int orbs = Math.min(total, MAX_ORBS);
        event.setDroppedExperience(0);
        for (int i = 0; i < orbs; i++) {
            int value = total / orbs + (i < total % orbs ? 1 : 0);
            ExperienceOrb orb = new ExperienceOrb(player.level, player.getX(), player.getY(), player.getZ(), value);
            if (player.level.addFreshEntity(orb)) PULLS.add(new Pull(orb, bite.eater));
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        bite = null;
        if (!PULLS.isEmpty()) PULLS.removeIf(Devouring::pull);
    }

    /** 끝났으면 true. 좀비가 먼저 죽으면 남은 구슬은 땅에 남아 누구나 줍는다. */
    private static boolean pull(Pull pull) {
        ExperienceOrb orb = pull.orb;
        Zombie eater = pull.eater;
        if (orb.isRemoved()) return true;
        ZombieData data = ZombieData.ready(eater);
        if (data == null || !eater.isAlive() || eater.level != orb.level) {
            orb.noPhysics = false;
            orb.setNoGravity(false);
            return true;
        }
        if (++pull.age < SCATTER) return false;
        Vec3 way = eater.position().add(0, eater.getBbHeight() * 0.6, 0).subtract(orb.position());
        double distance = way.length();
        if (distance > REACH + eater.getBbWidth() / 2 && pull.age < LIMIT) {
            // 벽이 있어도 지나가고, 갈수록 빨라진다.
            orb.noPhysics = true;
            orb.setNoGravity(true);
            orb.setDeltaMovement(way.scale(Math.min(distance, 0.2 + (pull.age - SCATTER) * 0.03) / distance));
            orb.hasImpulse = true;
            return false;
        }
        int value = orb.getValue();
        orb.discard();
        eater.level.playSound(null, eater.getX(), eater.getY(), eater.getZ(), SoundEvents.EXPERIENCE_ORB_PICKUP, eater.getSoundSource(),
                0.3F, 0.6F + eater.getRandom().nextFloat() * 0.3F);
        data.stomach().keep(value);
        Growth.addExperience(eater, data, value);
        return true;
    }

    /** 빨려 가는 구슬은 곁의 플레이어가 가로채지 못한다. */
    @SubscribeEvent
    public static void onPickup(PlayerXpEvent.PickupXp event) {
        if (PULLS.stream().anyMatch(pull -> pull.orb == event.getOrb())) event.setCanceled(true);
    }

    // ---- 되찾기 ----

    /** 되살리는 능력들(LOWEST)이 시체를 기억하기 전에 토해야 두 번 나오지 않는다. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onZombieDeath(LivingDeathEvent event) {
        ZombieData data = ZombieData.ready(event.getEntity());
        if (data != null && event.getEntity().level instanceof ServerLevel level) {
            showSpill(event.getEntity(), data.stomach());
            spill(level, event.getEntity().position(), data.stomach());
        }
    }

    /** 평화로움, 석상, 영혼 담기처럼 죽지 않고 사라질 때도 돌려준다. 드라운드로 변할 때는 새 몸이 먼저 넘겨받는다. */
    @SubscribeEvent
    public static void onLeave(EntityLeaveWorldEvent event) {
        Entity entity = event.getEntity();
        ZombieData data = ZombieData.ready(entity);
        if (data == null || data.stomach().isEmpty() || !(event.getWorld() instanceof ServerLevel level)) return;
        Entity.RemovalReason reason = entity.getRemovalReason();
        if (reason == null || !reason.shouldDestroy()) return;
        Stomach stomach = data.stomach();
        TickEndQueue.add(() -> spill(level, entity.position(), stomach));
    }

    /** 살아 있는 채로 토하게 한다. */
    public static void spill(Zombie zombie) {
        ZombieData data = ZombieData.ready(zombie);
        if (data != null && zombie.level instanceof ServerLevel level) {
            showSpill(zombie, data.stomach());
            spill(level, zombie.position(), data.stomach());
        }
    }

    private static void showSpill(Entity zombie, Stomach stomach) {
        if (!stomach.isEmpty() && !stomach.victims().isEmpty()) Stage.show(Scene.SPILL, zombie, 0, Math.min(stomach.items().size(), 99) * 2 + (stomach.experience() > 0 ? 1 : 0));
    }

    private static void spill(ServerLevel level, Vec3 place, Stomach stomach) {
        if (stomach.isEmpty()) return;
        boolean moved = isBottomless(level, place);
        if (moved) {
            GlobalPos ground = stomach.ground();
            ServerLevel there = ground == null ? null : level.getServer().getLevel(ground.dimension());
            if (there == null || isBottomless(there, Vec3.atBottomCenterOf(ground.pos()))) {
                level = level.getServer().overworld();
                place = Vec3.atBottomCenterOf(level.getSharedSpawnPos());
            } else {
                level = there;
                place = Vec3.atBottomCenterOf(ground.pos());
            }
        }
        for (ItemStack stack : stomach.items()) {
            ItemEntity item = new ItemEntity(level, place.x, place.y + 0.5, place.z, stack);
            // 햇빛에 멀리서 죽거나 용암에 빠져 죽어도 잃지 않는다.
            item.setUnlimitedLifetime();
            item.setInvulnerable(true);
            item.setDefaultPickUpDelay();
            // 옮겨 온 자리는 벼랑 끝일 수 있다.
            if (moved) item.setDeltaMovement(Vec3.ZERO);
            level.addFreshEntity(item);
        }
        ExperienceOrb.award(level, place, stomach.experience());
        stomach.empty();
    }

    /** 밑에 아무것도 없어서 떨어뜨린 것이 공허로 사라지는 자리인가 */
    private static boolean isBottomless(ServerLevel level, Vec3 place) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(place.x, place.y + 0.5, place.z);
        for (; pos.getY() >= level.getMinBuildHeight(); pos.move(0, -1, 0)) {
            BlockState state = level.getBlockState(pos);
            if (!state.getFluidState().isEmpty() || !state.getCollisionShape(level, pos).isEmpty()) return false;
        }
        return true;
    }

    /** 디디고 선 단단한 땅을 기억한다. */
    private static void remember(Zombie zombie, ZombieData data) {
        if (!zombie.isOnGround()) return;
        BlockPos below = zombie.getOnPos();
        if (zombie.level.getBlockState(below).getCollisionShape(zombie.level, below).isEmpty()) return;
        data.stomach().stand(GlobalPos.of(zombie.level.dimension(), below.above()));
    }

    // ---- 찾기 ----

    /** 빼앗긴 사람에게 어느 쪽에 있는지 알려 준다. 2초마다 */
    public static void guide(Zombie zombie, ZombieData data) {
        if (data.stomach().isEmpty()) return;
        remember(zombie, data);
        if (zombie.tickCount % 40 != 0) return;
        data.stomach().victims().forEach((id, victim) -> {
            ServerPlayer player = victim.robbed() ? zombie.getServer().getPlayerList().getPlayer(id) : null;
            if (player == null || !player.isAlive() || player.level != zombie.level) return;
            Vec3 way = zombie.position().subtract(player.position());
            player.displayClientMessage(new TranslatableComponent("message.levelzombies.devourer", arrow(way, player.getYRot()),
                    (int) way.length(), zombie.getBlockX(), zombie.getBlockY(), zombie.getBlockZ()), true);
        });
    }

    /** 보는 쪽을 위로 놓은 화살표 */
    public static String arrow(Vec3 way, float yaw) {
        double turn = Math.toDegrees(Math.atan2(-way.x, way.z)) - yaw;
        int index = Math.floorMod(Mth.floor(turn / 45 + 0.5), 8);
        return ARROWS.substring(index, index + 1);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        bite = null;
        PULLS.clear();
    }
}
