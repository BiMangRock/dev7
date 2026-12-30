package levelzombies.mob;

import org.joml.Vector3f;
import levelzombies.LevelZombies;
import levelzombies.ModSounds;
import levelzombies.myth.HintItem;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import net.minecraft.util.RandomSource;
import java.util.UUID;
import javax.annotation.Nullable;

/** 뱀의 제물. 밤의 늪의 물에 던지면 가라앉아 메두사를 부른다. 가라앉은 제물이 의식을 끝까지 이끈다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class SnakeOffering extends HintItem {
    /** 다 가라앉아 되돌릴 수 없는 틱, 뱀이 모이는 틱, 메두사가 솟는 틱, 싸움이 시작되는 틱 */
    public static final int SUNK = 40, SNAKES = 72, RISE = 136, FIGHT = 180;
    private static final String AGE = "LevelZombiesOffering";
    private static final String TOLD = "LevelZombiesOfferingTold";
    private static final String SURFACE = "LevelZombiesOfferingTop";
    private static final String QUEEN = "LevelZombiesQueen";
    /** 물에서 솟는 동안에는 가만히 있고 다치지 않는다. */
    private static final String RISING = "LevelZombiesRising";
    private static final int SNAKE_COUNT = 4;
    private static final double DEPTH = 3;

    SnakeOffering(Properties properties) {
        super(properties);
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity item) {
        if (!(item.level() instanceof ServerLevel level)) return false;
        CompoundTag data = item.getPersistentData();
        int age = data.getInt(AGE);
        if (age == 0) {
            if (!item.isInWater()) {
                data.remove(TOLD);
                return false;
            }
            String why = refusal(level, item.blockPosition());
            if (why != null) {
                // 제물은 그대로 떠오른다.
                if (!data.getBoolean(TOLD)) tell(item, why);
                data.putBoolean(TOLD, true);
                return false;
            }
            // 한 번에 하나만 쓴다.
            if (stack.getCount() > 1) {
                ItemEntity rest = new ItemEntity(level, item.getX(), item.getY() + 0.3, item.getZ(), stack.split(stack.getCount() - 1));
                rest.getPersistentData().putBoolean(TOLD, true);
                rest.setDefaultPickUpDelay();
                level.addFreshEntity(rest);
                item.setItem(stack);
            }
            data.putDouble(SURFACE, surface(level, item));
            item.setNeverPickUp();
            item.setUnlimitedLifetime();
            item.setInvulnerable(true);
            item.setNoGravity(true);
        }
        data.putInt(AGE, ++age);
        rite(level, item, age, data);
        return true;
    }

    /** 부를 수 없는 까닭. 부를 수 있으면 null */
    @Nullable
    public static String refusal(ServerLevel level, BlockPos pos) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) return "peaceful";
        if (!Swamps.isAt(level, pos)) return "place";
        if (!level.isNight()) return "day";
        return level.getEntities(ModMobs.MEDUSA.get(), Entity::isAlive).isEmpty() && level.getEntities(net.minecraft.world.entity.EntityType.ITEM, other -> other.getPersistentData().getInt(AGE) > 0).isEmpty() ? null : "awake";
    }

    private static void tell(ItemEntity item, String why) {
        UUID thrower = item.getOwner() == null ? null : item.getOwner().getUUID();
        Player player = thrower == null ? item.level().getNearestPlayer(item, 16) : item.level().getPlayerByUUID(thrower);
        if (player != null) player.displayClientMessage(Component.translatable("levelzombies.offering." + why).withStyle(ChatFormatting.GREEN), true);
        item.level().playSound(null, item.blockPosition(), SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.NEUTRAL, 0.7F, 1.2F);
    }

    private static double surface(ServerLevel level, ItemEntity item) {
        BlockPos.MutableBlockPos pos = item.blockPosition().mutable();
        while (level.getFluidState(pos.above()).is(FluidTags.WATER)) pos.move(0, 1, 0);
        return pos.getY() + 0.9;
    }

    /** 땅속으로 뚫고 내려가지 않는 만큼만 가라앉는다. */
    private static void sink(ServerLevel level, ItemEntity item) {
        BlockPos below = BlockPos.containing(item.getX(), item.getY() - 0.1, item.getZ());
        boolean water = level.getFluidState(below).is(FluidTags.WATER);
        item.setDeltaMovement(Vec3.ZERO);
        if (water) item.setPos(item.getX(), item.getY() - 0.05, item.getZ());
        item.hasImpulse = true;
    }

    private static void rite(ServerLevel level, ItemEntity item, int age, CompoundTag data) {
        RandomSource random = level.getRandom();
        Vec3 top = new Vec3(item.getX(), data.getDouble(SURFACE), item.getZ());
        if (age == 1) {
            level.sendParticles(ParticleTypes.SPLASH, top.x, top.y + 0.1, top.z, 40, 0.4, 0.1, 0.4, 0.2);
            level.playSound(null, item.blockPosition(), SoundEvents.PLAYER_SPLASH, SoundSource.HOSTILE, 0.8F, 0.8F);
        }
        if (age < FIGHT) sink(level, item);
        if (age < SUNK) level.sendParticles(ParticleTypes.GLOW, item.getX(), item.getY() + 0.3, item.getZ(), 1 + age / 12, 0.3, 0.2, 0.3, 0);
        if (age == SUNK) level.playSound(null, item.blockPosition(), SoundEvents.CONDUIT_ACTIVATE, SoundSource.HOSTILE, 2, 0.7F);
        if (age >= SUNK - 16 && age < FIGHT) glow(level, top, age, random);
        if (age == SNAKES || age == SNAKES + 30) level.playSound(null, item.blockPosition(), ModSounds.MEDUSA_MOLT, SoundSource.HOSTILE, 1.5F, 1.4F);
        if (age >= SNAKES && age < RISE + 24) snakes(level, top, age);
        if (age == RISE) rise(level, top, data);
        if (age > RISE && !lift(level, top, age, data)) item.discard();
    }

    /** 물이 초록빛으로 물들고, 빛의 고리가 퍼져 나간다. */
    private static void glow(ServerLevel level, Vec3 top, int age, RandomSource random) {
        float strength = Math.min(1, (age - SUNK + 16) / 48F);
        ParticleOptions green = dust(0x3DFF7A, 1.6F), pale = dust(0xB8FF7A, 1);
        for (int i = 0; i < 10 * strength; i++) {
            double angle = random.nextDouble() * Math.PI * 2, far = Math.sqrt(random.nextDouble()) * 5 * strength;
            level.sendParticles(i % 4 == 0 ? pale : green, top.x + Math.cos(angle) * far, top.y + 0.08, top.z + Math.sin(angle) * far, 1, 0, 0.02, 0, 0);
        }
        if (age % 2 == 0) level.sendParticles(ParticleTypes.HAPPY_VILLAGER, top.x, top.y + 0.8, top.z, 1, 1.6, 0.6, 1.6, 0);
        int ring = age % 22;
        double wide = 0.6 + ring * 0.25;
        for (int i = 0; i < 14 * strength; i++) {
            double angle = i / 14.0 * Math.PI * 2 + ring;
            level.sendParticles(green, top.x + Math.cos(angle) * wide, top.y + 0.05, top.z + Math.sin(angle) * wide, 1, 0, 0, 0, 0);
        }
    }

    /** 뱀 네 마리의 등이 물 위를 구불거리며 맴돌고, 점점 가까워진다. */
    private static void snakes(ServerLevel level, Vec3 top, int age) {
        double near = Math.min(1, (age - SNAKES) / 64.0), far = 6.5 - 4.3 * near;
        for (int snake = 0; snake < SNAKE_COUNT; snake++) {
            for (int i = 0; i < 9; i++) {
                double back = i * 0.42 / far, angle = age * 0.075 * (1 + near) + snake * Math.PI * 2 / SNAKE_COUNT - back;
                double wave = far + Math.sin(i * 1.3 - age * 0.35) * 0.18;
                double x = top.x + Math.cos(angle) * wave, z = top.z + Math.sin(angle) * wave;
                int color = i == 0 ? 0x7EE04A : i % 4 == 3 ? 0xE2C83C : i % 2 == 0 ? 0x6AD045 : 0x2F7A34;
                level.sendParticles(dust(color, i == 0 ? 2.2F : 1.9F - i * 0.12F), x, top.y + (i == 0 ? 0.3 : 0.12), z, 1, 0, 0, 0, 0);
            }
            double head = age * 0.075 * (1 + near) + snake * Math.PI * 2 / SNAKE_COUNT;
            if (age % 4 == snake) level.sendParticles(ParticleTypes.SPLASH, top.x + Math.cos(head) * far, top.y + 0.1, top.z + Math.sin(head) * far, 3, 0.1, 0, 0.1, 0.05);
        }
    }

    private static DustParticleOptions dust(int color, float size) {
        return new DustParticleOptions(new Vector3f((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F), size);
    }

    // ---- 솟아오르기 ----

    private static void rise(ServerLevel level, Vec3 top, CompoundTag data) {
        Medusa queen = ModMobs.MEDUSA.get().create(level);
        if (queen == null) return;
        Player player = level.getNearestPlayer(top.x, top.y, top.z, 40, false);
        float yaw = player == null ? 0 : (float) Math.toDegrees(Math.atan2(top.x - player.getX(), player.getZ() - top.z));
        queen.moveTo(top.x, top.y - DEPTH, top.z, yaw, 0);
        queen.setYHeadRot(yaw);
        queen.setYBodyRot(yaw);
        queen.setNoAi(true);
        queen.setInvulnerable(true);
        queen.noPhysics = true;
        queen.getPersistentData().putBoolean(RISING, true);
        queen.finalizeSpawn(level, level.getCurrentDifficultyAt(queen.blockPosition()), net.minecraft.world.entity.MobSpawnType.TRIGGERED, null, null);
        level.addFreshEntity(queen);
        data.putUUID(QUEEN, queen.getUUID());
        ModSounds.playAt(level, top, ModSounds.MEDUSA_ARRIVE, 4, 1);
    }

    /** 의식이 끝났거나 메두사가 사라졌으면 false */
    private static boolean lift(ServerLevel level, Vec3 top, int age, CompoundTag data) {
        if (!data.hasUUID(QUEEN) || !(level.getEntity(data.getUUID(QUEEN)) instanceof Medusa queen) || !queen.isAlive()) return false;
        double k = Math.min(1, (age - RISE) / 40.0), up = k * k * (3 - 2 * k);
        queen.setDeltaMovement(Vec3.ZERO);
        queen.setPos(top.x, top.y - DEPTH * (1 - up), top.z);
        for (int i = 0; i < 6; i++) level.sendParticles(ParticleTypes.SPLASH, top.x, top.y + 0.2, top.z, 4, 0.9, 0.1, 0.9, 0.2);
        level.sendParticles(ParticleTypes.FALLING_WATER, top.x, top.y + 1.6 * up, top.z, 6, 0.5, 0.8, 0.5, 0);
        if (age < FIGHT) return true;
        wake(queen);
        return false;
    }

    private static void wake(Medusa queen) {
        queen.getPersistentData().remove(RISING);
        queen.setNoAi(false);
        queen.setInvulnerable(false);
        queen.noPhysics = false;
    }

    /** 솟는 도중에 저장된 세계를 다시 열면 바로 깨어난다. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && event.getEntity() instanceof Medusa queen && queen.getPersistentData().getBoolean(RISING)) wake(queen);
    }
}
