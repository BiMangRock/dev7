package levelzombies.enchant;

import net.minecraftforge.registries.RegisterEvent;
import net.minecraft.core.registries.Registries;
import levelzombies.LevelZombies;
import levelzombies.ability.Ability;
import levelzombies.ability.GearPowers;
import levelzombies.data.ZombieData;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.RandomSource;

/** 모드 마법부여 목록과, 어느 장비에 붙는지 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class GearEnchantments {
    private static final List<Enchantment> ALL = new ArrayList<>();

    public static final Enchantment COWERING = add(GearPowers.COWERING);
    public static final Enchantment OVERCHARGE = add(GearPowers.OVERCHARGE);
    public static final Enchantment HUNGRY_BLADE = add(GearPowers.HUNGRY_BLADE);
    public static final Enchantment ALCHEMY = add(GearPowers.ALCHEMY);
    public static final Enchantment NEPTUNES_BOW = add(GearPowers.NEPTUNES_BOW);
    public static final Enchantment CHAIN_FIREWORK = add(GearPowers.CHAIN_FIREWORK);
    public static final Enchantment STREAK = add(GearPowers.STREAK);
    public static final Enchantment EMERGENCY_TOTEM = add(GearPowers.EMERGENCY_TOTEM);
    public static final Enchantment HIVE_ARMOR = add(GearPowers.HIVE_ARMOR);
    public static final Enchantment TAUNT = add(GearPowers.TAUNT);
    public static final Enchantment COMMANDERS_HELMET = add(GearPowers.COMMANDERS_HELMET);
    public static final Enchantment DECOY = add(GearPowers.DECOY);

    private GearEnchantments() {
    }

    private static Enchantment add(Ability power) {
        Enchantment enchantment = new GearEnchantment(power);
        ALL.add(enchantment);
        return enchantment;
    }

    public static void register(RegisterEvent event) {
        event.register(Registries.ENCHANTMENT, helper -> ALL.forEach(one -> helper.register(LevelZombies.id(((GearEnchantment) one).power.id), one)));
    }

    /** 그 장비에 붙을 수 있는 것 */
    public static List<Enchantment> pool(ItemStack stack, EquipmentSlot slot) {
        if (stack.getItem() instanceof TridentItem) return List.of(COWERING);
        if (stack.getItem() instanceof BowItem) return List.of(COWERING, NEPTUNES_BOW, CHAIN_FIREWORK, STREAK, ALCHEMY);
        return switch (slot) {
            case MAINHAND -> List.of(COWERING, OVERCHARGE, HUNGRY_BLADE);
            case HEAD -> List.of(TAUNT, EMERGENCY_TOTEM, ALCHEMY, COMMANDERS_HELMET);
            case CHEST -> List.of(TAUNT, EMERGENCY_TOTEM, ALCHEMY, HIVE_ARMOR);
            case FEET -> List.of(TAUNT, EMERGENCY_TOTEM, ALCHEMY, DECOY);
            default -> List.of(TAUNT, EMERGENCY_TOTEM, ALCHEMY);
        };
    }

    /** 1단계 50%, 2단계 30%, 3단계 15%, 4단계 4%, 5단계 1% */
    public static int rollLevel(RandomSource random) {
        int roll = random.nextInt(100);
        return roll < 50 ? 1 : roll < 80 ? 2 : roll < 95 ? 3 : roll < 99 ? 4 : 5;
    }

    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        ZombieData data = ZombieData.ready(event.getEntity());
        if (data != null) update((Zombie) event.getEntity(), data);
    }

    /** 장비의 마법부여를 효과로 옮긴다. 같은 것이 여러 장비에 있으면 가장 높은 하나만 쓴다. */
    public static void update(Zombie zombie, ZombieData data) {
        Map<Ability, Integer> powers = new HashMap<>();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = zombie.getItemBySlot(slot);
            if (!stack.isEnchanted()) continue;
            EnchantmentHelper.getEnchantments(stack).forEach((enchantment, lv) -> {
                if (enchantment instanceof GearEnchantment gear) powers.merge(gear.power, Math.min(lv, gear.power.maxLevel), Math::max);
            });
        }
        data.setGear(powers);
    }
}
