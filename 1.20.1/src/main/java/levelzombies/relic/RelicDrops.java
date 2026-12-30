package levelzombies.relic;

import net.minecraft.core.registries.BuiltInRegistries;
import levelzombies.LevelZombies;
import levelzombies.ModSounds;
import levelzombies.data.ZombieData;
import levelzombies.grove.Grove;
import levelzombies.lord.DeadLord;
import levelzombies.lord.Lords;
import levelzombies.lord.Mutant;
import levelzombies.myth.MythConfig;
import levelzombies.myth.MythEvents;
import levelzombies.reward.DawnRelic;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 유물, 증표, 영혼이 떨어지는 일과 [메두사의 눈]으로 두 배가 되는 전리품 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class RelicDrops {
    /** 한 네크로맨서가 만든 왕에게서 왕관은 한 번만 노릴 수 있다. */
    private static final String ROLLED = "LevelZombiesCrownRolled";
    private static final String CARRIED = "LevelZombiesCarried";

    private RelicDrops() {
    }

    /** 그 보스가 주는 유물. 유물을 주는 보스가 아니면 null */
    @Nullable
    private static Item relicOf(LivingEntity boss) {
        if (boss instanceof DeadLord lord) return lord.born() >= Lords.MOST ? RelicItems.CROWN.get() : null;
        return switch (BuiltInRegistries.ENTITY_TYPE.getKey(boss.getType()).toString()) {
            case "levelzombies:medusa_hard" -> RelicItems.EYE.get();
            case "levelzombies:jack_hard" -> RelicItems.MASK.get();
            case "levelzombies:chloris_hard" -> RelicItems.WINGS.get();
            default -> null;
        };
    }

    static boolean isHardBoss(LivingEntity entity) {
        return relicOf(entity) != null;
    }

    private static boolean isEarned(LivingDropsEvent event) {
        if (MythEvents.isKilledByPlayer(event.getSource())) return true;
        return event.getEntity().getKillCredit() instanceof Player player && !(player instanceof FakePlayer);
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide || !isEarned(event)) return;
        double luck = 0.01 * event.getLootingLevel();
        grove(event, victim, luck);
        Item relic = relicOf(victim);
        if (relic != null) {
            boss(event, victim, relic, luck);
            return;
        }
        ZombieData data = ZombieData.ready(victim);
        if (data == null || data.isRewardless() || data.isMinion() || data.decoy() > 0) return;
        Soul soul = Soul.of(data.kind());
        // 등급이 높을수록 조금 더 잘 나온다.
        double chance = MythConfig.SOUL_CHANCE.get() / 100.0 * (1 + 0.5 * Math.max(0, data.grade() - 3)) + luck;
        if (soul != null && victim.getRandom().nextDouble() < chance) drop(event, new ItemStack(RelicItems.soul(soul)));
    }

    /** 클로리스의 무기는 다른 유물과 따로 뽑는다. */
    private static void grove(LivingDropsEvent event, LivingEntity boss, double luck) {
        List<Item> weapons = Grove.dropsOf(boss.getType());
        if (weapons.isEmpty() || boss.getRandom().nextDouble() >= Grove.chance(boss.getType()) + luck) return;
        drop(event, new ItemStack(weapons.get(boss.getRandom().nextInt(weapons.size()))));
    }

    private static void boss(LivingDropsEvent event, LivingEntity boss, Item relic, double luck) {
        double chance = MythConfig.RELIC_CHANCE.get() / 100.0 + luck;
        if (boss instanceof DeadLord lord) {
            // 네크로맨서를 살려 두고 왕을 거듭 만들게 하는 일을 막는다.
            Entity maker = lord.maker();
            if (maker != null && maker.getPersistentData().getBoolean(ROLLED)) return;
            if (maker != null) maker.getPersistentData().putBoolean(ROLLED, true);
            if (lord.mutant() != Mutant.NONE) chance *= 2;
        }
        drop(event, new ItemStack(boss.getRandom().nextDouble() < chance ? relic : RelicItems.TOKEN.get()));
    }

    private static void drop(LivingDropsEvent event, ItemStack stack) {
        LivingEntity victim = event.getEntity();
        ItemEntity item = new ItemEntity(victim.level(), victim.getX(), victim.getY(0.5), victim.getZ(), stack);
        item.setDefaultPickUpDelay();
        item.setUnlimitedLifetime();
        event.getDrops().add(item);
        boolean relic = RelicItems.relics().contains(stack.getItem()) || stack.getItem() instanceof DawnRelic;
        victim.level().playSound(null, victim.blockPosition(), relic ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : ModSounds.MYTHIC, SoundSource.PLAYERS, relic ? 2 : 1, 1);
    }

    // ---- 메두사의 눈 ----

    /** 주워 든 물건은 떨어진 뒤에는 알 수 없으므로 죽는 순간에 적어 둔다. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide || victim instanceof Player || !MedusaEye.isStoned(victim)) return;
        doubleLoot(victim);
    }

    /** 이제 죽는 이 몹의 전리품을 두 배로 만든다. */
    public static void doubleLoot(LivingEntity victim) {
        List<String> carried = new ArrayList<>();
        for (ItemStack stack : victim.getAllSlots()) if (!stack.isEmpty()) carried.add(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        victim.getPersistentData().putString(CARRIED, String.join(",", carried));
    }

    /** 돌이 된 적을 깨면 두 배로 나온다. 들고 있던 것은 플레이어가 준 것일 수 있어 그대로 둔다. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onStoneDrops(LivingDropsEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide || !victim.getPersistentData().contains(CARRIED) || !isEarned(event)) return;
        Set<String> carried = new HashSet<>(List.of(victim.getPersistentData().getString(CARRIED).split(",")));
        List<ItemEntity> more = new ArrayList<>();
        for (ItemEntity drop : event.getDrops()) {
            ItemStack stack = drop.getItem();
            if (stack.getMaxStackSize() == 1 || stack.is(RelicItems.TOKEN.get()) || carried.contains(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString())) continue;
            more.add(new ItemEntity(victim.level(), drop.getX(), drop.getY(), drop.getZ(), stack.copy()));
        }
        if (more.isEmpty()) return;
        more.forEach(ItemEntity::setDefaultPickUpDelay);
        event.getDrops().addAll(more);
        RelicCue.DROPPED.showAt(victim, victim.position(), 0);
    }
}
