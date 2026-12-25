package levelzombies.ability;

import levelzombies.LevelZombies;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** [응급 토템] 주변 좀비를 치유하는 작은 갑옷 거치대. 한 번 때리거나 쏘면 부서진다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class HealingTotem {
    private static final String TOTEM = "LevelZombiesTotem";
    private static final double HEAL_RANGE = 6;
    private static final double HURT_RANGE = 4;

    private HealingTotem() {
    }

    private static boolean isTotem(Entity entity) {
        return entity instanceof ArmorStand && entity.getPersistentData().contains(TOTEM);
    }

    /** 화면 쪽에서 알아보는 방법. 차림이 똑같은 거치대는 이 모드만 만든다. */
    public static boolean looksLikeTotem(ArmorStand stand) {
        return stand.isSmall() && stand.isShowArms() && stand.getItemBySlot(EquipmentSlot.HEAD).is(Items.GOLD_BLOCK)
                && stand.getItemBySlot(EquipmentSlot.MAINHAND).is(Items.TOTEM_OF_UNDYING);
    }

    static void place(Zombie zombie, int lv) {
        Vec3 place = Motion.randomFloor(zombie, 1, 2.5);
        ArmorStand stand = EntityType.ARMOR_STAND.create(zombie.level);
        if (stand == null) return;
        CompoundTag shape = new CompoundTag();
        shape.putBoolean("Small", true);
        shape.putBoolean("ShowArms", true);
        stand.readAdditionalSaveData(shape);
        stand.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.GOLD_BLOCK));
        stand.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        // 부서질 때 아이템이 떨어지지 않도록 게임의 피해는 막고 아래에서 직접 없앤다.
        stand.setInvulnerable(true);
        CompoundTag tag = new CompoundTag();
        tag.putInt("Level", lv);
        tag.putUUID("Zombie", zombie.getUUID());
        tag.putLong("Until", zombie.level.getGameTime() + (int) Ability.at(lv, 160, 200, 240, 300, 400));
        stand.getPersistentData().put(TOTEM, tag);
        stand.moveTo(place == null ? zombie.position() : place);
        zombie.level.addFreshEntity(stand);
        stand.playSound(SoundEvents.TOTEM_USE, 0.5F, 1.5F);
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingUpdateEvent event) {
        Entity stand = event.getEntity();
        if (!(stand.level instanceof ServerLevel level) || !isTotem(stand)) return;
        CompoundTag tag = stand.getPersistentData().getCompound(TOTEM);
        if (level.getGameTime() >= tag.getLong("Until")) {
            shatter(stand);
            return;
        }
        if (stand.tickCount % 20 != 1) return;
        int lv = tag.getInt("Level");
        Stage.show(Scene.TOTEM, stand, 1, HEAL_RANGE);
        Nearby.zombies(stand, HEAL_RANGE, (zombie, data) -> {
            if (zombie.getHealth() < zombie.getMaxHealth()) zombie.heal((float) Ability.at(lv, 1, 1, 1.5, 1.5, 2));
        });
        if (lv >= 5 && level.getEntity(tag.getUUID("Zombie")) instanceof Zombie zombie && zombie.isAlive()) {
            for (LivingEntity foe : Nearby.foes(zombie, stand.position(), HURT_RANGE)) Sides.strike(zombie, foe, 2);
        }
    }

    private static void shatter(Entity stand) {
        Stage.show(Scene.TOTEM_BREAK, stand);
        stand.playSound(SoundEvents.ARMOR_STAND_BREAK, 1, 1);
        stand.discard();
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (event.getPlayer().level.isClientSide || !isTotem(event.getTarget())) return;
        event.setCanceled(true);
        shatter(event.getTarget());
    }

    @SubscribeEvent
    public static void onShot(ProjectileImpactEvent event) {
        if (event.getEntity().level.isClientSide || !(event.getRayTraceResult() instanceof EntityHitResult hit) || !isTotem(hit.getEntity())) return;
        // 좀비 편이 쏜 것은 지나간다.
        event.setCanceled(true);
        if (event.getProjectile().getOwner() == null || !Sides.isAlly(event.getProjectile().getOwner())) shatter(hit.getEntity());
    }

    /** 들고 있는 아이템을 가져가지 못하게 한다. */
    @SubscribeEvent
    public static void onTake(PlayerInteractEvent.EntityInteractSpecific event) {
        if (isTotem(event.getTarget())) event.setCanceled(true);
    }
}
