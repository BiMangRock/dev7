package levelzombies.mob;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;

/** 뱀이 사는 늪 */
final class Swamps {
    private Swamps() {
    }

    static boolean isAt(Level level, BlockPos pos) {
        return level.getBiome(pos).is(Biomes.SWAMP) || level.getBiome(pos).is(Biomes.MANGROVE_SWAMP);
    }
}
