package levelzombies.client.bounty;

import levelzombies.LevelZombies;
import levelzombies.bounty.Badge;
import levelzombies.data.Kind;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.resources.ResourceLocation;

/** 전단 한 장의 그림. 게시판과 새 수배 알림이 함께 쓴다. */
final class Poster {
    static final int WIDE = 68;
    static final int HIGH = 84;
    static final ResourceLocation ESSENCE = LevelZombies.id("textures/item/essence.png");
    private static final ResourceLocation PAPER = LevelZombies.id("textures/gui/bounty_paper.png");
    private static final int INK = 0xFF33211A;
    private static final int RED = 0xFFA3271D;

    private Poster() {
    }

    static void draw(Ink ink, int x, int y, Badge badge, Kind kind, int grade, int level, boolean over, boolean chosen, boolean caught) {
        ink.box(x + 2, y + 3, WIDE - 2, HIGH - 2, 0x50000000);
        if (chosen) ink.box(x - 2, y - 2, WIDE + 4, HIGH + 4, 0xFFFFD23E);
        ink.image(PAPER, x, y, WIDE, HIGH, 1);
        Component title = new TranslatableComponent(badge.rank().key()).withStyle(ChatFormatting.BOLD);
        ink.middle(title, x + WIDE / 2F, y + 5, 1, WIDE - 12, RED, false);
        ink.box(x + 9, y + 15, 50, 34, 0xFF4B3A28);
        ink.box(x + 10, y + 16, 48, 32, 0xFF8C7A56);
        ink.box(x + 10, y + 32, 48, 16, 0xFF7A6846);
        Portraits.draw(ink, kind, grade, x + 10, y + 16, 48, 32, 18);
        // 몹의 그림보다 앞에 쓴다.
        ink.push(0, 0, 1);
        ink.forward(300);
        ink.middle(badge.alias(), x + WIDE / 2F, y + 52, 0.85F, WIDE - 10, INK, false);
        ink.middle(new TextComponent("Lv." + level + (grade > 0 ? "  ★" + grade : "")), x + WIDE / 2F, y + 61, 0.75F, WIDE - 12, 0xFF6B4A2C, false);
        Component amount = new TextComponent(String.valueOf(badge.amount())).withStyle(ChatFormatting.BOLD);
        int left = x + (WIDE - 12 - Ink.font().width(amount)) / 2;
        ink.image(ESSENCE, left, y + 69, 10, 10, 1);
        ink.write(amount, left + 12, y + 70, RED, false);
        if (over && !caught) ink.box(x + 2, y + 2, WIDE - 4, HIGH - 4, 0x30FFFFFF);
        if (caught) stamp(ink, x, y);
        ink.pop();
    }

    private static void stamp(Ink ink, int x, int y) {
        ink.box(x + 2, y + 2, WIDE - 4, HIGH - 4, 0x704A3A2A);
        ink.push(x + WIDE / 2F, y + HIGH / 2F - 4, 1.8F);
        ink.turn(-14);
        Component text = new TranslatableComponent("levelzombies.bounty.caught").withStyle(ChatFormatting.BOLD);
        int half = Ink.font().width(text) / 2 + 4;
        ink.outline(-half, -7, half * 2, 14, 0xFFC8281C);
        ink.write(text, -Ink.font().width(text) / 2F, -4, 0xFFC8281C, false);
        ink.pop();
    }
}
