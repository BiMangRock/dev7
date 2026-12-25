package levelzombies.mixin;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Mob.class)
public interface MobAccess {
    @Invoker("getEquipmentDropChance")
    float levelzombies$dropChance(EquipmentSlot slot);

    @Accessor("lootTable")
    void levelzombies$setLootTable(ResourceLocation table);
}
