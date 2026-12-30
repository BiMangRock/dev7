package levelzombies.client.relic;

import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.myth.MythGear;
import levelzombies.net.RelicAction;
import levelzombies.relic.Breed;
import levelzombies.relic.Captive;
import levelzombies.relic.Crown;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** 왕관에 담긴 몹을 보고, 함께 부를 것을 고르는 창 */
public final class CrownScreen extends RelicScreen {
    private static final int COLUMNS = 6;
    private static final int CELL = 29;
    private static final Area DEX = new Area(8, 160, 174, 14);
    private static final Area CALL = new Area(8, 178, 56, 18);
    private static final Area RECALL = new Area(67, 178, 56, 18);
    private static final Area FUSE = new Area(126, 178, 56, 18);
    private static final Area PICTURE = new Area(192, 24, 110, 62);
    private static final Area JOIN = new Area(192, 178, 68, 18);
    private static final Area RELEASE = new Area(263, 178, 39, 18);

    /** 자세히 보고 있는 부하 */
    @Nullable
    private UUID chosen;
    /** 놓아주기를 한 번 눌렀는가 */
    private boolean sure;

    private CrownScreen() {
        super(new TranslatableComponent("item.levelzombies.dead_crown"), 310, 202);
    }

    public static void open() {
        Minecraft game = Minecraft.getInstance();
        if (game.player != null && !Crown.find(game.player).isEmpty()) game.setScreen(new CrownScreen());
    }

    private ItemStack crown() {
        return Crown.find(minecraft.player);
    }

    @Override
    public void tick() {
        if (crown().isEmpty()) onClose();
    }

    @Nullable
    private Captive captive(List<Captive> all) {
        for (Captive captive : all) if (captive.id().equals(chosen)) return captive;
        if (all.isEmpty()) return null;
        chosen = all.get(0).id();
        return all.get(0);
    }

    private static Area area(int index) {
        return new Area(8 + index % COLUMNS * CELL, 40 + index / COLUMNS * CELL, CELL - 1, CELL - 1);
    }

    private static boolean canFuse(ItemStack crown) {
        return MythGear.level(crown) >= Crown.FUSE_LEVEL && Crown.fusable(crown).size() == Crown.FUSED;
    }

    // ---- 그리기 ----

    @Override
    public void render(PoseStack pose, int mouseX, int mouseY, float partial) {
        ItemStack crown = crown();
        if (crown.isEmpty()) return;
        panel(pose);
        int level = MythGear.level(crown);
        List<Captive> all = Crown.captives(crown);
        long picked = all.stream().filter(Captive::isPicked).count();
        write(pose, new TranslatableComponent("levelzombies.crown.level", level), 8, 23, 0xFFE07A);
        bar(pose, 58, 26, 46, level >= MythGear.MAX_LEVEL ? 1 : MythGear.experience(crown) / ((MythGear) crown.getItem()).experienceToNext(level), 0xFF8AEA3A);
        Component party = new TranslatableComponent("levelzombies.crown.party", picked, Crown.room(level));
        write(pose, party, 182 - font.width(party), 23, PLAIN);
        float age = minecraft.player.tickCount + partial;
        Captive captive = captive(all);
        for (int i = 0; i < Crown.MOST; i++) {
            Area area = area(i);
            Captive one = i < all.size() ? all.get(i) : null;
            cell(pose, area, one != null && one.isPicked() ? GOLD : 0);
            if (one == null) continue;
            if (one == captive || captive != null && one.id().equals(captive.id())) outline(pose, new Area(area.x() + 1, area.y() + 1, area.wide() - 2, area.high() - 2), 0xFFFFFFFF);
            Puppets.draw(one.breed(), left + area.x() + 14, top + area.y() + 25, 21, 20, age);
        }
        pose.pushPose();
        // 몹의 그림보다 앞에 쓴다.
        pose.translate(0, 0, 300);
        for (int i = 0; i < all.size() && i < Crown.MOST; i++) badge(pose, all.get(i), area(i));
        dex(pose, level);
        pose.popPose();
        button(pose, CALL, new TranslatableComponent("levelzombies.crown.call"), picked > 0, mouseX, mouseY);
        button(pose, RECALL, new TranslatableComponent("levelzombies.crown.recall"), all.stream().anyMatch(one -> one.out() != null), mouseX, mouseY);
        button(pose, FUSE, new TranslatableComponent("levelzombies.crown.fuse"), canFuse(crown), mouseX, mouseY);
        if (captive == null) {
            List<net.minecraft.util.FormattedCharSequence> help = font.split(new TranslatableComponent("levelzombies.crown.empty"), 106);
            for (int i = 0; i < help.size(); i++) font.drawShadow(pose, help.get(i), left + 194, top + 40 + i * 11, PLAIN);
        } else {
            detail(pose, captive, level, picked, age, mouseX, mouseY);
        }
        super.render(pose, mouseX, mouseY, partial);
        tooltips(pose, crown, all, mouseX, mouseY);
    }

    /** 칸 안의 레벨과, 나와 있거나 쉬고 있는 표시 */
    private void badge(PoseStack pose, Captive one, Area area) {
        int rest = one.restLeft(minecraft.level.getGameTime());
        if (rest > 0) box(pose, area.x() + 1, area.y() + 1, area.wide() - 2, area.high() - 2, 0xB0140E1E);
        pose.pushPose();
        pose.translate(left + area.x() + 3, top + area.y() + 3, 0);
        pose.scale(0.7F, 0.7F, 1);
        font.drawShadow(pose, rest > 0 ? rest / 20 + 1 + "s" : "Lv" + one.level(), 0, 0, rest > 0 ? 0xFFB040 : 0xFFFFFF);
        pose.popPose();
        if (one.out() != null) box(pose, area.x() + area.wide() - 6, area.y() + 3, 3, 3, 0xFF7DF0FF);
    }

    /** 다음에 담을 수 있게 되는 종류. 마우스를 올리면 모두 보인다. */
    private void dex(PoseStack pose, int level) {
        Component text = new TranslatableComponent("levelzombies.crown.all_kinds");
        for (int unlock : new int[]{5, 10, 15, 20, 25}) {
            if (level >= unlock) continue;
            text = new TranslatableComponent("levelzombies.crown.next_kinds", unlock, kinds(unlock));
            break;
        }
        box(pose, DEX.x(), DEX.y(), DEX.wide(), DEX.high(), 0x60140E1E);
        fitted(pose, text, DEX.x() + DEX.wide() / 2, DEX.y() + 3, DEX.wide() - 6, 0x9BF0FF);
    }

    private static Component kinds(int unlock) {
        TextComponent names = new TextComponent("");
        for (Breed breed : Breed.values()) {
            if (breed.crownLevel != unlock) continue;
            if (!names.getSiblings().isEmpty()) names.append(", ");
            names.append(breed.title());
        }
        return names;
    }

    private void detail(PoseStack pose, Captive one, int crownLevel, long picked, float age, int mouseX, int mouseY) {
        cell(pose, PICTURE, 0);
        Puppets.draw(one.breed(), left + PICTURE.x() + PICTURE.wide() / 2, top + PICTURE.y() + 56, 48, age * 1.5F % 360, age);
        fitted(pose, one.breed().title(), 247, 90, 106, 0xFFE07A);
        write(pose, new TextComponent("Lv" + one.level()), 194, 102, 0xFFFFFF);
        bar(pose, 222, 105, 78, one.progress(), 0xFF8AEA3A);
        for (int i = 0; i < Breed.UNLOCKS.length; i++) {
            boolean open = one.knows(i);
            int y = 114 + i * 15;
            box(pose, 192, y, 110, 13, open ? 0xFF3A2C58 : 0xFF1E162C);
            Component text = open ? one.breed().ability(i) : new TranslatableComponent("levelzombies.crown.locked", Breed.UNLOCKS[i], one.breed().ability(i));
            fitted(pose, text, 247, y + 3, 104, open ? 0xFFFFFF : DIM);
        }
        int rest = one.restLeft(minecraft.level.getGameTime());
        Component state = rest > 0 ? new TranslatableComponent("levelzombies.crown.resting", rest / 20 + 1) : one.out() != null ? new TranslatableComponent("levelzombies.crown.is_out")
                : new TranslatableComponent(one.isPicked() ? "levelzombies.crown.is_picked" : "levelzombies.crown.waiting");
        fitted(pose, state, 247, 164, 104, rest > 0 ? 0xFFB040 : 0x9BF0FF);
        boolean room = one.isPicked() || picked < Crown.room(crownLevel);
        button(pose, JOIN, new TranslatableComponent(one.isPicked() ? "levelzombies.crown.drop" : "levelzombies.crown.join"), room, mouseX, mouseY);
        boolean lord = one.breed() == Breed.LORD;
        button(pose, RELEASE, new TranslatableComponent(lord ? "levelzombies.crown.split" : sure ? "levelzombies.crown.sure" : "levelzombies.crown.release"), true, mouseX, mouseY);
    }

    private void tooltips(PoseStack pose, ItemStack crown, List<Captive> all, int mouseX, int mouseY) {
        pose.pushPose();
        pose.translate(0, 0, 300);
        for (int i = 0; i < all.size() && i < Crown.MOST; i++) {
            if (isOver(mouseX, mouseY, area(i))) renderTooltip(pose, new TranslatableComponent("levelzombies.crown.one", all.get(i).breed().title(), all.get(i).level()), mouseX, mouseY);
        }
        if (isOver(mouseX, mouseY, DEX)) {
            List<Component> lines = new ArrayList<>();
            for (int unlock : new int[]{1, 5, 10, 15, 20, 25}) {
                lines.add(new TranslatableComponent("levelzombies.crown.kinds", unlock, kinds(unlock), Crown.room(unlock)).withStyle(MythGear.level(crown) >= unlock ? ChatFormatting.WHITE : ChatFormatting.DARK_GRAY));
            }
            renderComponentTooltip(pose, lines, mouseX, mouseY);
        }
        if (isOver(mouseX, mouseY, FUSE)) renderTooltip(pose, new TranslatableComponent("levelzombies.crown.fuse_hint", Crown.FUSE_LEVEL, Crown.FUSED), mouseX, mouseY);
        pose.popPose();
    }

    // ---- 누르기 ----

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        ItemStack crown = crown();
        List<Captive> all = Crown.captives(crown);
        Captive captive = captive(all);
        boolean wasSure = sure;
        sure = false;
        for (int i = 0; i < all.size() && i < Crown.MOST; i++) {
            if (!isOver(mouseX, mouseY, area(i))) continue;
            // 우클릭하거나 고른 것을 다시 누르면 바로 넣고 뺀다.
            boolean again = all.get(i).id().equals(chosen);
            chosen = all.get(i).id();
            if (button == 1 || again) RelicAction.send(RelicAction.Kind.PICK, chosen, 0);
            click();
            return true;
        }
        if (isOver(mouseX, mouseY, CALL) && all.stream().anyMatch(Captive::isPicked)) {
            click();
            RelicAction.send(RelicAction.Kind.CALL);
            onClose();
        } else if (isOver(mouseX, mouseY, RECALL)) {
            click();
            RelicAction.send(RelicAction.Kind.RECALL);
        } else if (isOver(mouseX, mouseY, FUSE) && canFuse(crown)) {
            click();
            RelicAction.send(RelicAction.Kind.FUSE);
            onClose();
        } else if (captive != null && isOver(mouseX, mouseY, JOIN)) {
            click();
            RelicAction.send(RelicAction.Kind.PICK, captive.id(), 0);
        } else if (captive != null && isOver(mouseX, mouseY, RELEASE)) {
            click();
            if (captive.breed() == Breed.LORD) RelicAction.send(RelicAction.Kind.SPLIT, captive.id(), 0);
            else if (wasSure) RelicAction.send(RelicAction.Kind.RELEASE, captive.id(), 0);
            else sure = true;
        } else {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key != GLFW.GLFW_KEY_ESCAPE && RelicClient.CROWN.matches(key, scan) || minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }
}
