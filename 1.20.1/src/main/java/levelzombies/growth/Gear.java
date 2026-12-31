package levelzombies.growth;

import levelzombies.Shuffle;
import levelzombies.data.Kind;
import levelzombies.data.ZombieData;
import levelzombies.enchant.GearEnchantments;
import levelzombies.mixin.MobAccess;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.util.RandomSource;
import java.util.stream.Stream;

/** 등급에 맞는 장비를 입힌다. 장비는 떨어지지 않는다. */
public final class Gear {
    private static final String MARK = "LevelZombiesGear";

    /** 검, 투구, 흉갑, 레깅스, 부츠 순서. 5등급은 4등급 장비에 마법부여를 붙인다. */
    private static final Item[][] SETS = {
            {},
            {Items.WOODEN_SWORD, Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS},
            {Items.IRON_SWORD, Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS},
            {Items.DIAMOND_SWORD, Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS},
            {Items.NETHERITE_SWORD, Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS},
    };
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.MAINHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private Gear() {
    }

    public static void equip(Zombie zombie, int grade) {
        Item[] set = SETS[Math.min(grade, SETS.length - 1)];
        for (int i = 0; i < SLOTS.length; i++) {
            EquipmentSlot slot = SLOTS[i];
            ItemStack old = zombie.getItemBySlot(slot);
            // 활이나 삼지창처럼 원래 들고 있던 무기와 특수 좀비의 물건은 바꾸지 않는다.
            boolean keep = slot == EquipmentSlot.MAINHAND
                    && (old.getItem() instanceof TridentItem || old.getItem() instanceof BowItem || isKeepsake(old));
            ItemStack stack = keep ? old : set.length == 0 ? ItemStack.EMPTY : mark(new ItemStack(set[i]));
            if (grade >= 5) enchant(stack, slot, zombie.getRandom());
            if (keep) continue;
            dropIfPickedUp(zombie, slot, old);
            zombie.setItemSlot(slot, stack);
            zombie.setDropChance(slot, 0);
        }
        if (grade >= 5) addModEnchantments(zombie);
        GearEnchantments.update(zombie, ZombieData.get(zombie));
    }

    /** 화면에 그릴 때만 쓰는 좀비에게 그 등급의 갑옷을 입힌다. 0이면 벗긴다. */
    public static void dress(Zombie zombie, int grade) {
        Item[] set = SETS[Math.min(grade, SETS.length - 1)];
        for (int i = 1; i < SLOTS.length; i++) {
            Item wanted = set.length == 0 ? Items.AIR : set[i];
            if (!zombie.getItemBySlot(SLOTS[i]).is(wanted)) zombie.setItemSlot(SLOTS[i], wanted == Items.AIR ? ItemStack.EMPTY : mark(new ItemStack(wanted)));
        }
    }

    /** 장비마다 50% 확률로 모드 마법부여를 하나 더. 한 마리에 최소 하나는 붙는다. */
    private static void addModEnchantments(Zombie zombie) {
        RandomSource random = zombie.getRandom();
        // 손에 든 것이 무기가 아니면 갑옷에서만 고른다.
        int first = isKeepsake(zombie.getMainHandItem()) ? 1 : 0;
        int sure = first + random.nextInt(SLOTS.length - first);
        for (int i = first; i < SLOTS.length; i++) {
            ItemStack stack = zombie.getItemBySlot(SLOTS[i]);
            if (stack.isEmpty() || i != sure && random.nextBoolean()) continue;
            List<Enchantment> pool = GearEnchantments.pool(stack, SLOTS[i]);
            Map<Enchantment, Integer> owned = EnchantmentHelper.getEnchantments(stack);
            owned.put(pool.get(random.nextInt(pool.size())), GearEnchantments.rollLevel(random));
            EnchantmentHelper.setEnchantments(owned, stack);
        }
    }

    /** 종류마다 정해진 무기. 등급이 올라도 바뀌지 않는다. */
    static void giveWeapon(Zombie zombie, Kind kind) {
        Item weapon = kind.weapon();
        if (weapon == null) return;
        dropIfPickedUp(zombie, EquipmentSlot.MAINHAND, zombie.getMainHandItem());
        zombie.setItemSlot(EquipmentSlot.MAINHAND, mark(new ItemStack(weapon)));
        zombie.setDropChance(EquipmentSlot.MAINHAND, 0);
        zombie.setCanPickUpLoot(false);
    }

    /** 힐러의 사과처럼 무기가 아니라서 마법부여가 붙지 않는 것 */
    private static boolean isKeepsake(ItemStack stack) {
        return isGear(stack) && (stack.is(Items.GOLDEN_APPLE) || stack.is(Items.BONE) || stack.is(Items.RED_BANNER) || stack.is(Items.FISHING_ROD));
    }

    public static boolean isGear(ItemStack stack) {
        return stack.hasTag() && stack.getTag().getBoolean(MARK);
    }

    private static ItemStack mark(ItemStack stack) {
        stack.getOrCreateTag().putBoolean(MARK, true);
        // 투구가 햇빛에 닳아 부서지지 않게 한다.
        stack.getOrCreateTag().putBoolean("Unbreakable", true);
        return stack;
    }

    /** 플레이어가 떨어뜨린 것을 주워 입었으면 없애지 않고 돌려준다. */
    private static void dropIfPickedUp(Zombie zombie, EquipmentSlot slot, ItemStack old) {
        float chance = ((MobAccess) zombie).levelzombies$dropChance(slot);
        if (!old.isEmpty() && !isGear(old) && chance >= 1) {
            zombie.spawnAtLocation(old.copy());
        }
    }

    public static boolean hasEnchantedGear(Zombie zombie) {
        for (EquipmentSlot slot : SLOTS) {
            if (zombie.getItemBySlot(slot).isEnchanted()) return true;
        }
        return false;
    }

    public static int countEnchantments(Zombie zombie) {
        int count = 0;
        for (EquipmentSlot slot : SLOTS) count += EnchantmentHelper.getEnchantments(zombie.getItemBySlot(slot)).size();
        return count;
    }

    /** [중첩] 장비 하나를 골라 마법부여를 하나 붙이거나 한 단계 올린다. */
    public static void addEnchantment(Zombie zombie) {
        List<EquipmentSlot> slots = new ArrayList<>(List.of(SLOTS));
        Shuffle.of(slots, zombie.getRandom());
        for (EquipmentSlot slot : slots) {
            ItemStack stack = zombie.getItemBySlot(slot);
            if (stack.isEmpty() || isKeepsake(stack)) continue;
            Map<Enchantment, Integer> owned = EnchantmentHelper.getEnchantments(stack);
            List<Enchantment> open = Stream.concat(pool(stack, slot).stream(), GearEnchantments.pool(stack, slot).stream())
                    .filter(enchantment -> owned.getOrDefault(enchantment, 0) < maxLevel(enchantment)).toList();
            if (open.isEmpty()) continue;
            owned.merge(open.get(zombie.getRandom().nextInt(open.size())), 1, Integer::sum);
            EnchantmentHelper.setEnchantments(owned, stack);
            GearEnchantments.update(zombie, ZombieData.get(zombie));
            return;
        }
    }

    /** 중첩은 5단계까지 올린다. 발화, 밀어내기, 화염은 게임의 최대에서 멈춘다. */
    private static int maxLevel(Enchantment enchantment) {
        return enchantment.getMaxLevel() <= 2 ? enchantment.getMaxLevel() : 5;
    }

    /** 그 장비에 붙을 수 있는 게임의 마법부여 */
    private static List<Enchantment> pool(ItemStack stack, EquipmentSlot slot) {
        if (slot != EquipmentSlot.MAINHAND) {
            return List.of(Enchantments.ALL_DAMAGE_PROTECTION, Enchantments.PROJECTILE_PROTECTION, Enchantments.BLAST_PROTECTION);
        }
        if (stack.getItem() instanceof TridentItem) return List.of(Enchantments.IMPALING);
        if (stack.getItem() instanceof BowItem) {
            return List.of(Enchantments.POWER_ARROWS, Enchantments.FLAMING_ARROWS, Enchantments.PUNCH_ARROWS);
        }
        return List.of(Enchantments.SHARPNESS, Enchantments.FIRE_ASPECT);
    }

    /** 장비마다 기본 마법부여 하나, 2~4단계 */
    private static void enchant(ItemStack stack, EquipmentSlot slot, RandomSource random) {
        if (stack.isEmpty() || stack.isEnchanted() || isKeepsake(stack)) return;
        List<Enchantment> pool = pool(stack, slot);
        Enchantment enchantment = pool.get(random.nextInt(pool.size()));
        int level = Math.min(2 + random.nextInt(3), enchantment.getMaxLevel());
        EnchantmentHelper.setEnchantments(Map.of(enchantment, level), stack);
    }
}
