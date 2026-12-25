package levelzombies.client.myth;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.LevelZombies;
import levelzombies.myth.AnvilRecipe;
import levelzombies.myth.GodsAnvilEntity;
import levelzombies.myth.MythItems;
import levelzombies.net.MythAction;
import levelzombies.net.Network;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.List;

/** [신들의 모루]의 창. 재료는 가방에서 바로 가져간다. */
public final class AnvilScreen extends Screen {
    private static final int WIDTH = 272;
    private static final int HEIGHT = 186;
    private static final ResourceLocation CRAFT = LevelZombies.id("textures/gui/gods_anvil_craft.png");
    /** 아직 제작만 열려 있다. */
    private static final String[] TABS = {"craft", "star", "potential", "repair"};
    private static final int ENOUGH = 0x9BF58A;
    private static final int SHORT = 0xFF7A6A;
    private static final int GOLD = 0xFFD866;

    private final BlockPos pos;
    private AnvilRecipe chosen = AnvilRecipe.ZEUS_SWORD;
    private int left;
    private int top;

    private AnvilScreen(BlockPos pos) {
        super(new TranslatableComponent("block.levelzombies.gods_anvil"));
        this.pos = pos;
    }

    public static void open(BlockPos pos) {
        Minecraft.getInstance().setScreen(new AnvilScreen(pos));
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Nullable
    private GodsAnvilEntity anvil() {
        return minecraft.level.getBlockEntity(pos) instanceof GodsAnvilEntity anvil ? anvil : null;
    }

    @Override
    public void tick() {
        GodsAnvilEntity anvil = anvil();
        if (anvil == null || !anvil.isNear(minecraft.player)) onClose();
    }

    private boolean isReady() {
        GodsAnvilEntity anvil = anvil();
        return anvil != null && anvil.work() == GodsAnvilEntity.Work.NONE && chosen.canMake(minecraft.player.getInventory());
    }

    // ---- 그리기 ----

    @Override
    public void render(PoseStack pose, int mouseX, int mouseY, float partial) {
        renderBackground(pose);
        RenderSystem.setShaderTexture(0, CRAFT);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        blit(pose, left, top, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);
        Inventory bag = minecraft.player.getInventory();
        ItemStack fragment = chosen.fragmentIcon((int) (minecraft.level.getGameTime() / 20));
        item(pose, fragment, 21, 49, 2);
        item(pose, new ItemStack(MythItems.ESSENCE.get()), 21, 97, 2);
        item(pose, chosen.result(), 151, 57, 4);
        count(pose, chosen.fragmentsIn(bag), chosen.fragments(), 62, 60);
        count(pose, AnvilRecipe.essenceIn(bag), AnvilRecipe.ESSENCE, 62, 108);
        for (int tab = 0; tab < TABS.length; tab++) middle(pose, new TranslatableComponent("levelzombies.anvil." + TABS[tab]), 34 + tab * 68, tab == 0 ? 10 : 11, tab == 0 ? 0xFFF6C4 : 0x6A6278);
        middle(pose, chosen.result().getHoverName(), 183, 132, GOLD);
        if (!isReady()) fill(pose, left + 149, top + 151, left + 217, top + 171, 0x90101010);
        middle(pose, new TranslatableComponent("levelzombies.anvil.make"), 183, 157, isReady() ? 0xFFFFFF : 0x9A92A8);
        for (AnvilRecipe recipe : AnvilRecipe.values()) {
            int x = choiceX(recipe), y = choiceY(recipe);
            if (recipe == chosen) outline(pose, x, y, 20, 20, 0xFFFFF6C4);
            item(pose, recipe.result(), x + 2, y + 2, 1);
        }
        super.render(pose, mouseX, mouseY, partial);
        tooltips(pose, mouseX, mouseY, fragment);
    }

    private void tooltips(PoseStack pose, int mouseX, int mouseY, ItemStack fragment) {
        for (AnvilRecipe recipe : AnvilRecipe.values()) {
            if (isOver(mouseX, mouseY, choiceX(recipe), choiceY(recipe), 20, 20)) renderTooltip(pose, recipe.result(), mouseX, mouseY);
        }
        if (isOver(mouseX, mouseY, 148, 54, 70, 70)) renderTooltip(pose, chosen.result(), mouseX, mouseY);
        if (isOver(mouseX, mouseY, 18, 94, 38, 38)) renderTooltip(pose, new ItemStack(MythItems.ESSENCE.get()), mouseX, mouseY);
        if (isOver(mouseX, mouseY, 68, 3, 204, 22)) renderTooltip(pose, new TranslatableComponent("levelzombies.anvil.soon"), mouseX, mouseY);
        if (!isOver(mouseX, mouseY, 18, 46, 38, 38)) return;
        if (chosen.isMixed()) renderComponentTooltip(pose, List.of(new TranslatableComponent("levelzombies.anvil.any_fragment"),
                new TranslatableComponent("levelzombies.anvil.any_fragment.hint").withStyle(net.minecraft.ChatFormatting.GRAY)), mouseX, mouseY);
        else renderTooltip(pose, fragment, mouseX, mouseY);
    }

    private static int choiceX(AnvilRecipe recipe) {
        return 18 + recipe.ordinal() % 4 * 22;
    }

    private static int choiceY(AnvilRecipe recipe) {
        return 135 + recipe.ordinal() / 4 * 21;
    }

    private void item(PoseStack pose, ItemStack stack, int x, int y, int scale) {
        PoseStack model = RenderSystem.getModelViewStack();
        model.pushPose();
        model.translate(left + x, top + y, 0);
        model.scale(scale, scale, 1);
        RenderSystem.applyModelViewMatrix();
        itemRenderer.renderAndDecorateFakeItem(stack, 0, 0);
        model.popPose();
        RenderSystem.applyModelViewMatrix();
    }

    private void count(PoseStack pose, int have, int need, int x, int y) {
        font.drawShadow(pose, Math.min(have, 999) + "/" + need, left + x, top + y, have >= need || minecraft.player.isCreative() ? ENOUGH : SHORT);
    }

    private void middle(PoseStack pose, Component text, int x, int y, int color) {
        font.drawShadow(pose, text, left + x - font.width(text) / 2F, top + y, color);
    }

    private void outline(PoseStack pose, int x, int y, int wide, int high, int color) {
        int x0 = left + x, y0 = top + y;
        fill(pose, x0, y0, x0 + wide, y0 + 1, color);
        fill(pose, x0, y0 + high - 1, x0 + wide, y0 + high, color);
        fill(pose, x0, y0, x0 + 1, y0 + high, color);
        fill(pose, x0 + wide - 1, y0, x0 + wide, y0 + high, color);
    }

    // ---- 누르기 ----

    private boolean isOver(double mouseX, double mouseY, int x, int y, int wide, int high) {
        return mouseX >= left + x && mouseX < left + x + wide && mouseY >= top + y && mouseY < top + y + high;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (AnvilRecipe recipe : AnvilRecipe.values()) {
            if (!isOver(mouseX, mouseY, choiceX(recipe), choiceY(recipe), 20, 20)) continue;
            chosen = recipe;
            click();
            return true;
        }
        if (isOver(mouseX, mouseY, 148, 150, 70, 22) && isReady()) {
            click();
            Network.act(new MythAction(MythAction.Kind.CRAFT, pos, chosen.ordinal()));
            // 망치질을 볼 수 있게 창을 닫는다.
            onClose();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
    }
}
