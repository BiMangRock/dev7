package levelzombies.growth;

import levelzombies.LevelZombies;
import levelzombies.data.ZombieData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 잡으면 주는 것 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class RewardEvents {
    private static final double[] DIAMOND = {0, 0, 0, 0.05, 0.10, 0.20};
    private static final double[] NETHERITE_SCRAP = {0, 0, 0, 0, 0.02, 0.05};

    private RewardEvents() {
    }

    @SubscribeEvent
    public static void onExperience(LivingExperienceDropEvent event) {
        ZombieData data = ZombieData.ready(event.getEntity());
        if (data != null) event.setDroppedExperience(5 * (data.grade() + 1) + data.level() * 2);
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        ZombieData data = ZombieData.ready(event.getEntity());
        Entity killer = event.getSource().getEntity();
        if (data == null || !(killer instanceof Player) || killer instanceof FakePlayer) return;
        roll(event, Items.DIAMOND, DIAMOND[data.grade()]);
        roll(event, Items.NETHERITE_SCRAP, NETHERITE_SCRAP[data.grade()]);
    }

    private static void roll(LivingDropsEvent event, Item item, double chance) {
        Entity zombie = event.getEntity();
        if (chance <= 0 || event.getEntityLiving().getRandom().nextDouble() >= chance + 0.01 * event.getLootingLevel()) return;
        event.getDrops().add(new ItemEntity(zombie.level, zombie.getX(), zombie.getY(), zombie.getZ(), new ItemStack(item)));
    }
}
