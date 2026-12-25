package levelzombies.growth;

import levelzombies.LevelZombies;
import levelzombies.data.ZombieData;
import levelzombies.mixin.MobAccess;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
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
        if (data == null) return;
        event.setDroppedExperience(data.isRewardless() ? 0 : 5 * (data.grade() + 1) + data.level() * 2);
    }

    /** 썩은 고기 같은 기본 전리품을 없앤다. 주워 입은 장비는 플레이어의 것일 수 있어 그대로 떨어진다. */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        ZombieData data = ZombieData.ready(event.getEntity());
        if (data != null && data.isRewardless()) ((MobAccess) event.getEntity()).levelzombies$setLootTable(BuiltInLootTables.EMPTY);
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        ZombieData data = ZombieData.ready(event.getEntity());
        Entity killer = event.getSource().getEntity();
        if (data == null || data.isRewardless() || !(killer instanceof Player) || killer instanceof FakePlayer) return;
        roll(event, Items.DIAMOND, DIAMOND[data.grade()]);
        roll(event, Items.NETHERITE_SCRAP, NETHERITE_SCRAP[data.grade()]);
    }

    private static void roll(LivingDropsEvent event, Item item, double chance) {
        Entity zombie = event.getEntity();
        if (chance <= 0 || event.getEntityLiving().getRandom().nextDouble() >= chance + 0.01 * event.getLootingLevel()) return;
        event.getDrops().add(new ItemEntity(zombie.level, zombie.getX(), zombie.getY(), zombie.getZ(), new ItemStack(item)));
    }
}
