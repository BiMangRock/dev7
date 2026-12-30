package levelzombies.client.relic;

import net.minecraft.client.gui.GuiGraphics;
import levelzombies.net.RelicAction;
import levelzombies.relic.RelicItems;
import levelzombies.relic.Token;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** 보스 증표를 원하는 유물로 바꾸는 창 */
public final class TokenScreen extends RelicScreen {
    private static final Area CHANGE = new Area(65, 118, 100, 20);

    private int chosen;

    private TokenScreen() {
        super(Component.translatable("levelzombies.token.title"), 230, 146);
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new TokenScreen());
    }

    private static Area area(int index) {
        return new Area(12 + index * 53, 28, 47, 47);
    }

    private boolean isReady() {
        return minecraft.player.isCreative() || Token.count(minecraft.player) >= Token.PRICE;
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partial) {
        panel(gui);
        List<Item> relics = RelicItems.relics();
        for (int i = 0; i < relics.size(); i++) {
            Area area = area(i);
            cell(gui, area, i == chosen ? BRIGHT : 0);
            item(gui, new ItemStack(relics.get(i)), area.x() + 7, area.y() + 7);
        }
        middle(gui, new ItemStack(relics.get(chosen)).getHoverName(), 115, 82, 0xFFE07A);
        int have = Token.count(minecraft.player);
        middle(gui, Component.translatable("levelzombies.token.count", have, Token.PRICE), 115, 98, isReady() ? 0x9BF58A : 0xFF7A6A);
        button(gui, CHANGE, Component.translatable("levelzombies.token.change"), isReady(), mouseX, mouseY);
        super.render(gui, mouseX, mouseY, partial);
        for (int i = 0; i < relics.size(); i++) if (isOver(mouseX, mouseY, area(i))) gui.renderTooltip(font, new ItemStack(relics.get(i)), mouseX, mouseY);
    }

    private void item(GuiGraphics gui, ItemStack stack, int x, int y) {
        gui.pose().pushPose();
        gui.pose().translate(left + x, top + y, 0);
        gui.pose().scale(2, 2, 1);
        gui.renderFakeItem(stack, 0, 0);
        gui.pose().popPose();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int i = 0; i < RelicItems.relics().size(); i++) {
            if (!isOver(mouseX, mouseY, area(i))) continue;
            chosen = i;
            click();
            return true;
        }
        if (!isOver(mouseX, mouseY, CHANGE) || !isReady()) return super.mouseClicked(mouseX, mouseY, button);
        click();
        RelicAction.send(RelicAction.Kind.EXCHANGE, Util.NIL_UUID, chosen);
        onClose();
        return true;
    }
}
