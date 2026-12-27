package levelzombies.myth;

import levelzombies.ModSounds;
import levelzombies.child.ChildItems;
import levelzombies.client.myth.GearRenderer;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import levelzombies.relic.RelicItems;
import levelzombies.relic.Soul;
import levelzombies.reward.DawnRelic;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.IItemRenderProperties;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

/** 신화 무기와 생활 도구가 함께 쓰는 것: 레벨, 경험치, 모습. 상태는 모두 아이템에 저장한다. */
public interface MythGear {
    String KEY = "Myth";
    int MAX_LEVEL = 25;
    int SKILL_LEVEL = 10;
    int ULTIMATE_LEVEL = 20;

    static boolean is(ItemStack stack) {
        return stack.getItem() instanceof MythGear;
    }

    /** 신들의 모루에서 별을 붙이고 큐브를 쓸 수 있는 것. 유물은 아니다. */
    static boolean isForged(ItemStack stack) {
        return is(stack) && AnvilRecipe.of(stack) != null;
    }

    /** 읽기만 할 때. 없으면 빈 것을 돌려준다. */
    static CompoundTag data(ItemStack stack) {
        CompoundTag tag = stack.getTagElement(KEY);
        return tag == null ? new CompoundTag() : tag;
    }

    static CompoundTag edit(ItemStack stack) {
        return stack.getOrCreateTagElement(KEY);
    }

    static int level(ItemStack stack) {
        return Mth.clamp(data(stack).getInt("Level"), 1, MAX_LEVEL);
    }

    static void setLevel(ItemStack stack, int level) {
        edit(stack).putInt("Level", Mth.clamp(level, 1, MAX_LEVEL));
        edit(stack).putFloat("Exp", 0);
    }

    /** 스킬의 세기. 5레벨마다 1씩 오른다. */
    static int rank(ItemStack stack) {
        return level(stack) / 5;
    }

    static float experience(ItemStack stack) {
        return data(stack).getFloat("Exp");
    }

    /** 다음 레벨까지 필요한 경험치 */
    int experienceToNext(int level);

    static void addExperience(Player player, ItemStack stack, float amount) {
        int level = level(stack);
        if (level >= MAX_LEVEL || amount <= 0 || player.level.isClientSide) return;
        MythGear gear = (MythGear) stack.getItem();
        float total = experience(stack) + amount * MythConfig.EXPERIENCE.get().floatValue();
        int before = level;
        while (level < MAX_LEVEL && total >= gear.experienceToNext(level)) total -= gear.experienceToNext(level++);
        CompoundTag tag = edit(stack);
        tag.putInt("Level", level);
        tag.putFloat("Exp", level == MAX_LEVEL ? 0 : total);
        if (level == before) return;
        Stage.show(Scene.MYTH_LEVEL_UP, player);
        player.level.playSound(null, player.blockPosition(), ModSounds.MYTH_LEVEL_UP, SoundSource.PLAYERS, 1, 1);
        if (!(player instanceof ServerPlayer server)) return;
        server.displayClientMessage(new TranslatableComponent("levelzombies.myth.level_up", stack.getHoverName(), level).withStyle(ChatFormatting.GOLD), true);
        for (int unlock : gear.unlocks()) {
            if (before < unlock && level >= unlock) {
                server.sendMessage(new TranslatableComponent("levelzombies.myth.unlocked", stack.getHoverName(),
                        new TranslatableComponent(stack.getDescriptionId() + ".at" + unlock)).withStyle(ChatFormatting.AQUA), net.minecraft.Util.NIL_UUID);
            }
        }
    }

    /** 새로운 것이 열리는 레벨. 설명은 언어 파일의 "아이템.at레벨"에 있다. */
    int[] unlocks();

    /** 무기와 도구를 설명하는 글 */
    static void describe(ItemStack stack, List<Component> lines) {
        MythGear gear = (MythGear) stack.getItem();
        int level = level(stack);
        lines.add(level == MAX_LEVEL ? new TranslatableComponent("levelzombies.myth.max_level", level).withStyle(ChatFormatting.GOLD)
                : new TranslatableComponent("levelzombies.myth.level", level, (int) (100 * experience(stack) / gear.experienceToNext(level))).withStyle(ChatFormatting.GOLD));
        int stars = StarForce.stars(stack);
        if (stars > 0) lines.add(new TextComponent("★".repeat(stars)).withStyle(ChatFormatting.YELLOW));
        for (int unlock : gear.unlocks()) {
            Component text = new TranslatableComponent(stack.getDescriptionId() + ".at" + unlock);
            lines.add(level >= unlock ? new TranslatableComponent("levelzombies.myth.open", text).withStyle(ChatFormatting.GRAY)
                    : new TranslatableComponent("levelzombies.myth.locked", unlock, text).withStyle(ChatFormatting.DARK_GRAY));
        }
        Soul soul = Soul.in(stack);
        if (soul != null) lines.add(soul.power().withStyle(style -> style.withColor(soul.color)));
        Potential.Tier tier = Potential.tier(stack);
        if (tier == null) return;
        lines.add(new TranslatableComponent("levelzombies.myth.potential", tier.title()).withStyle(style -> style.withColor(tier.color)));
        for (Potential.Line line : Potential.lines(stack)) {
            lines.add(new TextComponent(" ").append(line.text()).withStyle(style -> style.withColor(line.tier().color)));
        }
    }

    /** 손에 든 신화 아이템. 없으면 빈 스택 */
    static ItemStack held(LivingEntity entity, Item item) {
        if (entity.getMainHandItem().is(item)) return entity.getMainHandItem();
        return entity.getOffhandItem().is(item) ? entity.getOffhandItem() : ItemStack.EMPTY;
    }

    /** 같은 아이템의 상태만 바뀌었으면 손을 다시 들지 않는다. */
    static boolean isSwapped(ItemStack from, ItemStack to, boolean slotChanged) {
        return slotChanged || from.getItem() != to.getItem();
    }

    static void look(Consumer<IItemRenderProperties> consumer) {
        consumer.accept(GearRenderer.PROPERTIES);
    }

    /** 도구와 무기의 바탕 */
    abstract class Base extends Item implements MythGear {
        protected Base(Properties properties) {
            super(properties);
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
            describe(stack, lines);
        }

        @Override
        public boolean shouldCauseReequipAnimation(ItemStack from, ItemStack to, boolean slotChanged) {
            return isSwapped(from, to, slotChanged);
        }

        @Override
        public boolean shouldCauseBlockBreakReset(ItemStack from, ItemStack to) {
            return from.getItem() != to.getItem();
        }

        /** 쓰는 도중에 상태가 바뀌어도 이어진다. */
        @Override
        public boolean canContinueUsing(ItemStack from, ItemStack to) {
            return from.getItem() == to.getItem();
        }

        @Override
        public boolean isEnchantable(ItemStack stack) {
            return false;
        }

        @Override
        public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
            return false;
        }

        @Override
        public void initializeClient(Consumer<IItemRenderProperties> consumer) {
            look(consumer);
        }
    }

    static String modelName(ItemStack stack) {
        if (stack.getItem() instanceof DawnRelic relic) return relic.model(stack);
        if (ChildItems.has(stack.getItem())) return ChildItems.modelOf(stack);
        String name = stack.getItem().getRegistryName().getPath();
        if (stack.is(RelicItems.CROWN.get())) return level(stack) >= MAX_LEVEL ? "crown_25" : level(stack) >= SKILL_LEVEL ? "crown_10" : "crown_1";
        if (stack.is(RelicItems.MASK.get())) return level(stack) >= MAX_LEVEL ? "mask_25" : "mask_1";
        return stack.getItem() instanceof MythWeapon && level(stack) >= MAX_LEVEL ? name + "_25" : name;
    }

}
