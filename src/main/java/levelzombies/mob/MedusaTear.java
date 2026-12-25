package levelzombies.mob;

import levelzombies.client.mob.TearRenderer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraftforge.client.IItemRenderProperties;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

/** 메두사의 눈물. 이지를 잡으면 나오고, 늪의 물에 던지면 하드 메두사가 솟아오른다. */
public class MedusaTear extends Item {
    private static final int SINK_TICKS = 40;
    private static final String SUNK = "LevelZombiesSunk";

    MedusaTear(Properties properties) {
        super(properties);
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        if (!(entity.level instanceof ServerLevel level) || !entity.isInWater() || !canCall(level, entity.blockPosition())) return false;
        int sunk = entity.getPersistentData().getInt(SUNK) + 1;
        entity.getPersistentData().putInt(SUNK, sunk);
        level.sendParticles(ParticleTypes.GLOW, entity.getX(), entity.getY() + 0.4, entity.getZ(), 1 + sunk / 10, 0.3, 0.2, 0.3, 0);
        if (sunk < SINK_TICKS) return false;
        if (ModMobs.HARD_MEDUSA.get().spawn(level, null, null, null, entity.blockPosition(), MobSpawnType.TRIGGERED, false, false) == null) return false;
        level.playSound(null, entity.blockPosition(), SoundEvents.CAT_HISS, SoundSource.HOSTILE, 4, 0.4F);
        entity.discard();
        return true;
    }

    /** 늪이어야 하고, 하드 메두사는 한 마리만 있을 수 있다. */
    private static boolean canCall(ServerLevel level, BlockPos pos) {
        return level.getDifficulty() != Difficulty.PEACEFUL && level.getBiome(pos).is(Biomes.SWAMP)
                && level.getEntities(ModMobs.HARD_MEDUSA.get(), HardMedusa::isAlive).isEmpty();
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(new TranslatableComponent("item.levelzombies.medusa_tear.hint").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public void initializeClient(Consumer<IItemRenderProperties> consumer) {
        consumer.accept(TearRenderer.PROPERTIES);
    }
}
