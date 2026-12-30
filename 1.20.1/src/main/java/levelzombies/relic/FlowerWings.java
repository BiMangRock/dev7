package levelzombies.relic;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import levelzombies.ModSounds;
import levelzombies.growth.TickEndQueue;
import levelzombies.myth.Foes;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/** [꽃의 날개] 겉날개처럼 날고, 지나간 자리에 핀 꽃이 떨어져 터진다. */
public final class FlowerWings extends Relic {
    private static final UUID ARMOR = UUID.fromString("5d2f7b0a-0c51-4f0b-8b0b-6d5f2a9d7c31");
    /** 점프를 누르고 있을 때의 날갯짓 */
    private static final double FLAP = 0.055;
    private static final double MOST_SPEED = 1.15;
    private static final int EVERY = 7;
    private static final double DEEPEST = 48;
    private static final double LOWEST = 3;
    private static final double BLAST = 3.2;
    private static final float DAMAGE = 9;

    FlowerWings(Properties properties) {
        super(properties);
    }

    @Override
    public EquipmentSlot getEquipmentSlot(ItemStack stack) {
        return EquipmentSlot.CHEST;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return RelicItems.wear(level, player, hand, EquipmentSlot.CHEST);
    }

    /** 갑옷을 벗어야 하므로 다이아몬드 갑옷만큼 막아 준다. */
    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        if (slot != EquipmentSlot.CHEST) return ImmutableMultimap.of();
        return ImmutableMultimap.of(Attributes.ARMOR, new AttributeModifier(ARMOR, "Armor modifier", 8, AttributeModifier.Operation.ADDITION),
                Attributes.ARMOR_TOUGHNESS, new AttributeModifier(ARMOR, "Armor toughness", 2, AttributeModifier.Operation.ADDITION));
    }

    @Override
    public boolean canElytraFly(ItemStack stack, LivingEntity entity) {
        return true;
    }

    @Override
    public boolean elytraFlightTick(ItemStack stack, LivingEntity entity, int flown) {
        if (!(entity instanceof Player player)) return true;
        if (player.level().isClientSide) {
            if (levelzombies.client.relic.RelicClient.isFlapping(player)) flap(player);
        } else if (flown % EVERY == 0) {
            drop(player);
        }
        return true;
    }

    private static void flap(Player player) {
        Vec3 speed = player.getDeltaMovement(), look = player.getLookAngle();
        if (speed.length() > MOST_SPEED && speed.normalize().dot(look) > 0.6) return;
        player.setDeltaMovement(speed.add(look.scale(FLAP)).add(0, FLAP * 0.6, 0));
    }

    private static void drop(Player player) {
        Vec3 from = player.position();
        BlockHitResult floor = player.level().clip(new ClipContext(from, from.add(0, -DEEPEST, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, player));
        double high = from.y - floor.getLocation().y;
        if (floor.getType() == HitResult.Type.MISS || high < LOWEST) return;
        Vec3 place = floor.getLocation();
        int fall = (int) Math.ceil(Math.sqrt(high / 0.02));
        RelicCue.FLOWER.showFrom(player, from, place, fall / 20.0);
        TickEndQueue.add(fall, () -> {
            boolean any = false;
            for (LivingEntity foe : Foes.around(player, place.add(0, 0.8, 0), BLAST)) any |= RelicEvents.strike(player, foe, DAMAGE);
            ModSounds.playAt(player.level(), place, ModSounds.POLLEN_BURST, any ? 1 : 0.4F, 1.3F);
        });
    }
}
