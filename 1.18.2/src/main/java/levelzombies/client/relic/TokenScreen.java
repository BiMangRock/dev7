package levelzombies.client.relic;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.net.RelicAction;
import levelzombies.relic.RelicItems;
import levelzombies.relic.Token;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** 보스 증표를 원하는 유물로 바꾸는 창 */
public final class TokenScreen extends RelicScreen {
    private static final Area CHANGE = new Area(65, 118, 100, 20);

    private int chosen;

    private TokenScreen() {
        super(new TranslatableComponent("levelzombies.token.title"), 230, 146);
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
    public void render(PoseStack pose, int mouseX, int mouseY, float partial) {
        panel(pose);
        List<Item> relics = RelicItems.relics();
        for (int i = 0; i < relics.size(); i++) {
            Area area = area(i);
            cell(pose, area, i == chosen ? BRIGHT : 0);
            item(new ItemStack(relics.get(i)), area.x() + 7, area.y() + 7);
        }
        middle(pose, new ItemStack(relics.get(chosen)).getHoverName(), 115, 82, 0xFFE07A);
        int have = Token.count(minecraft.player);
        middle(pose, new TranslatableComponent("levelzombies.token.count", have, Token.PRICE), 115, 98, isReady() ? 0x9BF58A : 0xFF7A6A);
        button(pose, CHANGE, new TranslatableComponent("levelzombies.token.change"), isReady(), mouseX, mouseY);
        super.render(pose, mouseX, mouseY, partial);
        for (int i = 0; i < relics.size(); i++) if (isOver(mouseX, mouseY, area(i))) renderTooltip(pose, new ItemStack(relics.get(i)), mouseX, mouseY);
    }

    private void item(ItemStack stack, int x, int y) {
        PoseStack model = RenderSystem.getModelViewStack();
        model.pushPose();
        model.translate(left + x, top + y, 0);
        model.scale(2, 2, 1);
        RenderSystem.applyModelViewMatrix();
        itemRenderer.renderAndDecorateFakeItem(stack, 0, 0);
        model.popPose();
        RenderSystem.applyModelViewMatrix();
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
