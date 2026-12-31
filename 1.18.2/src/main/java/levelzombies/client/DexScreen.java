package levelzombies.client;

import levelzombies.client.bounty.Ink;
import levelzombies.client.bounty.Portraits;
import levelzombies.dex.Dex;
import levelzombies.dex.Dex.Chapter;
import levelzombies.dex.Dex.Entry;
import levelzombies.dex.DexNotes;
import levelzombies.dex.DexNotes.Note;
import levelzombies.myth.God;
import levelzombies.myth.MythItems;
import levelzombies.net.DexGift;
import levelzombies.net.DexSheet;
import levelzombies.net.Network;
import levelzombies.relic.RelicItems;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** 펼친 좀비 도감. 왼쪽에서 고르면 오른쪽에 그림과 설명이 나온다. */
public final class DexScreen extends Screen {
    private static final int WIDE = 316, HIGH = 214;
    private static final int PAGE = 142;
    private static final int PER_ROW = 7;
    /** 좀비 칸과 능력 칸의 크기 */
    private static final int BIG = 20, SMALL = 19;
    private static final int INK = 0xFF3A2415, PALE = 0xFF8A6A44, RED = 0xFF9A2A1E;
    /** 능력은 묶음을 네 장에 나눠 싣는다. */
    private static final int[][] LEAVES = {{0, 1}, {2, 6}, {3, 4}, {5}};

    private static boolean abilities;
    private static int leaf;
    private static String picked = "foe_grade_0";

    private DexSheet sheet;
    private int left;
    private int top;

    private DexScreen(DexSheet sheet) {
        super(new TranslatableComponent("levelzombies.dex.title"));
        this.sheet = sheet;
    }

    public static void receive(DexSheet sheet) {
        Minecraft game = Minecraft.getInstance();
        if (game.screen instanceof DexScreen open) open.sheet = sheet;
        else {
            game.setScreen(new DexScreen(sheet));
            game.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 0.9F));
        }
    }

    @Override
    protected void init() {
        left = (width - WIDE) / 2;
        top = Math.max(0, (height - HIGH) / 2);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---- 자리 ----

    private record Spot(int x, int y, int wide, int high) {
        private boolean has(double x, double y) {
            return x >= this.x && x < this.x + wide && y >= this.y && y < this.y + high;
        }
    }

    private interface Cells {
        void at(Chapter chapter, int index, Spot spot);
    }

    private List<Chapter> shown() {
        if (!abilities) return Dex.FOES;
        return java.util.Arrays.stream(LEAVES[leaf]).mapToObj(Dex.ABILITIES::get).toList();
    }

    /** 보이는 칸을 차례로 돈다. 묶음의 제목은 index가 -1이다. */
    private void cells(Cells action) {
        int size = abilities ? SMALL : BIG, y = top + 29;
        for (Chapter chapter : shown()) {
            action.at(chapter, -1, new Spot(left + 11, y, PAGE, 9));
            y += abilities ? 12 : 13;
            for (int i = 0; i < chapter.entries().size(); i++) {
                action.at(chapter, i, new Spot(left + 11 + i % PER_ROW * size, y + i / PER_ROW * size, size - 1, size - 1));
            }
            y += (chapter.entries().size() + PER_ROW - 1) / PER_ROW * size + (abilities ? 3 : 12);
        }
    }

    private Spot tab(boolean second) {
        return new Spot(left + (second ? 50 : 11), top + 10, 37, 14);
    }

    private Spot turn(boolean next) {
        return new Spot(left + (next ? 139 : 99), top + 10, 14, 14);
    }

    private Spot gift(int goal) {
        int at = left + 12 + (WIDE - 24) * DexNotes.GOALS[goal] / 100;
        return new Spot(Math.min(at - 9, left + WIDE - 30), top + HIGH - 38, 18, 18);
    }

    private Note note(String id) {
        return sheet.notes().getOrDefault(id, Note.NONE);
    }

    private boolean isReady(int goal) {
        return !isTaken(goal) && DexNotes.percent(sheet.notes().size()) >= DexNotes.GOALS[goal];
    }

    private boolean isTaken(int goal) {
        return (sheet.gifts() >> goal & 1) != 0;
    }

    // ---- 그리기 ----

    @Override
    public void render(PoseStack gui, int mouseX, int mouseY, float partial) {
        renderBackground(gui);
        draw(new Ink(gui), mouseX, mouseY);
        super.render(gui, mouseX, mouseY, partial);
    }

    private void draw(Ink ink, int mouseX, int mouseY) {
        paper(ink);
        for (boolean second : new boolean[]{false, true}) {
            Spot spot = tab(second);
            boolean on = abilities == second;
            ink.box(spot.x, spot.y, spot.wide, spot.high, 0xFF5A3A24);
            ink.box(spot.x + 1, spot.y + 1, spot.wide - 2, spot.high - 2, on ? 0xFF8C2C20 : spot.has(mouseX, mouseY) ? 0xFFD8BC84 : 0xFFC4A468);
            ink.middle(new TranslatableComponent(second ? "levelzombies.dex.tab.ability" : "levelzombies.dex.tab.foe"), spot.x + spot.wide / 2F, spot.y + 3, 1, spot.wide - 4, on ? 0xFFFFF0C8 : INK, on);
        }
        if (abilities) {
            for (boolean next : new boolean[]{false, true}) {
                Spot spot = turn(next);
                boolean ready = next ? leaf < LEAVES.length - 1 : leaf > 0;
                ink.middle(new TextComponent(next ? "▶" : "◀"), spot.x + 7, spot.y + 3, 1, 12, !ready ? 0xFFC0A878 : spot.has(mouseX, mouseY) ? RED : INK, false);
            }
            ink.middle(new TextComponent(leaf + 1 + "/" + LEAVES.length), left + 126, top + 13, 1, 24, INK, false);
        }
        cells((chapter, index, spot) -> cell(ink, chapter, index, spot, spot.has(mouseX, mouseY)));
        page(ink, Dex.all().get(picked));
        meter(ink, mouseX, mouseY);
    }

    private void cell(Ink ink, Chapter chapter, int index, Spot spot, boolean over) {
        if (index < 0) {
            long met = chapter.entries().stream().filter(entry -> note(entry.id()).met() > 0).count();
            Component count = new TextComponent(met + "/" + chapter.entries().size());
            ink.left(chapter.title(), spot.x, spot.y, 1, 100, INK, false);
            ink.write(count, spot.x + PER_ROW * (abilities ? SMALL : BIG) - 1 - Ink.font().width(count), spot.y, met == chapter.entries().size() ? RED : PALE, false);
            return;
        }
        Entry entry = chapter.entries().get(index);
        boolean met = note(entry.id()).met() > 0, chosen = entry.id().equals(picked);
        ink.box(spot.x, spot.y, spot.wide, spot.high, chosen ? 0xFFE03A24 : over ? 0xFFFFF4D0 : !met ? 0xFFA88A58 : entry.isFoe() ? 0xFF7A5A38 : AbilityIcons.border(entry.ability().tier));
        ink.box(spot.x + 1, spot.y + 1, spot.wide - 2, spot.high - 2, !met ? 0xFFB89A66 : entry.isFoe() ? 0xFFE8D4A0 : 0xFF34373D);
        int in = (spot.wide - 16) / 2;
        if (met) ink.image(entry.icon(), spot.x + in, spot.y + in, 16, 16, 1);
        else if (entry.isFoe()) ink.shade(entry.icon(), spot.x + in, spot.y + in, 16, 16, 0.25F);
        else ink.middle(new TextComponent("?"), spot.x + spot.wide / 2F + 0.5F, spot.y + spot.high / 2F - 4, 1, 12, 0xFF7A5C34, false);
    }

    private void page(Ink ink, Entry entry) {
        Note note = note(entry.id());
        boolean met = note.met() > 0, foe = entry.isFoe(), known = note.known() || met && !foe;
        int x = left + 163, y = top + 10;
        ink.box(x, y, PAGE, 62, 0xFF5A3A24);
        ink.box(x + 1, y + 1, PAGE - 2, 60, met ? 0xFF3A4A44 : 0xFF6A5232);
        if (met && foe && !entry.isBoss()) {
            Portraits.drawFar(ink, entry.kind(), entry.grade(), x + 1, y + 1, PAGE - 2, 60, 22 * Mth.sin((net.minecraft.Util.getMillis() % 1_000_000) / 900F));
        } else {
            ResourceLocation icon = entry.icon();
            if (met) ink.image(icon, x + PAGE / 2 - 24, y + 7, 48, 48, 1);
            else ink.shade(icon, x + PAGE / 2 - 24, y + 7, 48, 48, 0.12F);
        }
        ink.push(0, 0, 1);
        ink.forward(300);
        ink.left(met ? entry.name() : new TranslatableComponent("levelzombies.dex.unknown"), x, y + 68, 1, PAGE, met ? RED : INK, false);
        ink.box(x, y + 78, PAGE, 1, 0xFFB08E54);
        Component text = known ? entry.text() : new TranslatableComponent(!met ? foe ? "levelzombies.dex.unknown.foe" : "levelzombies.dex.unknown.ability" : "levelzombies.dex.unslain");
        ink.wrap(text, x, y + 83, PAGE, known ? INK : PALE);
        if (met) {
            ink.box(x, y + 131, PAGE, 1, 0xFFB08E54);
            row(ink, foe ? "levelzombies.dex.trait" : "levelzombies.dex.size", known ? entry.size() : new TranslatableComponent("levelzombies.dex.unknown"), x, y + 135);
            ink.left(count("levelzombies.dex.met", note.met()), x, y + 146, 1, PAGE / 2F - 4, INK, false);
            ink.left(count("levelzombies.dex.slain", note.slain()), x + PAGE / 2F, y + 146, 1, PAGE / 2F, INK, false);
        }
        ink.pop();
    }

    private static Component count(String key, int number) {
        return new TranslatableComponent(key).append(" " + number);
    }

    private static void row(Ink ink, String key, Component value, int x, int y) {
        Component name = new TranslatableComponent(key);
        int wide = Ink.font().width(name) + 5;
        ink.write(name, x, y, PALE, false);
        ink.left(value, x + wide, y, 1, PAGE - wide, INK, false);
    }

    private void meter(Ink ink, int mouseX, int mouseY) {
        int met = sheet.notes().size(), x = left + 12, y = top + HIGH - 18, wide = WIDE - 24;
        ink.left(new TextComponent("").append(title).append(" " + met + " / " + Dex.size()), x, y - 14, 1, 62, INK, false);
        ink.box(x - 1, y - 1, wide + 2, 8, 0xFF3A2415);
        ink.box(x, y, wide, 6, 0xFF8A6A44);
        ink.box(x, y, wide * met / Dex.size(), 6, 0xFFC8362A);
        ink.box(x, y, wide * met / Dex.size(), 2, 0xFFF0705A);
        ItemStack[] prizes = {new ItemStack(MythItems.ESSENCE.get()), new ItemStack(MythItems.CUBE.get()), new ItemStack(MythItems.fragment(God.TITAN)), new ItemStack(RelicItems.TOKEN.get())};
        int over = -1;
        for (int goal = 0; goal < prizes.length; goal++) {
            Spot spot = gift(goal);
            boolean ready = isReady(goal), blink = ready && net.minecraft.Util.getMillis() / 400 % 2 == 0;
            ink.box(spot.x, spot.y, spot.wide, spot.high, blink ? 0xFFFFD84A : ready ? 0xFFE0A028 : 0xFF5A3A24);
            ink.box(spot.x + 1, spot.y + 1, spot.wide - 2, spot.high - 2, isTaken(goal) ? 0xFF9ABA6A : 0xFFE8D4A0);
            ink.item(prizes[goal], spot.x + 1, spot.y + 1);
            if (spot.has(mouseX, mouseY)) over = goal;
        }
        if (over < 0) return;
        Component state = isTaken(over) ? new TranslatableComponent("levelzombies.dex.gift.taken") : isReady(over) ? new TranslatableComponent("levelzombies.dex.gift.ready") : new TextComponent(DexNotes.GOALS[over] + "%");
        Component tip = new TranslatableComponent("levelzombies.dex.gift." + over).append(" · ").append(state);
        int size = Ink.font().width(tip) + 8, at = Mth.clamp(gift(over).x + 9 - size / 2, 2, Math.max(2, width - size - 2));
        ink.push(0, 0, 1);
        ink.forward(400);
        ink.box(at, gift(over).y - 16, size, 14, 0xFF1A0F0A);
        ink.outline(at, gift(over).y - 16, size, 14, 0xFF8C2C20);
        ink.write(tip, at + 4, gift(over).y - 13, 0xFFFFF0C8, true);
        ink.pop();
    }

    /** 가죽 표지 위의 종이 두 장 */
    private void paper(Ink ink) {
        ink.box(left - 1, top - 1, WIDE + 2, HIGH + 2, 0xFF1E100A);
        ink.box(left, top, WIDE, HIGH, 0xFF6A2A1E);
        ink.box(left + 1, top + 1, WIDE - 2, 1, 0xFF9A4A34);
        ink.box(left + 4, top + 4, WIDE - 8, HIGH - 8, 0xFFB09058);
        ink.box(left + 5, top + 5, WIDE / 2 - 6, HIGH - 10, 0xFFDCC48C);
        ink.box(left + WIDE / 2 + 1, top + 5, WIDE / 2 - 6, HIGH - 10, 0xFFDCC48C);
        for (int i = 0; i < 6; i++) {
            int dark = (10 + i * 9) << 24 | 0x4A2F10;
            ink.box(left + WIDE / 2 - 7 + i, top + 5, 1, HIGH - 10, dark);
            ink.box(left + WIDE / 2 + 6 - i, top + 5, 1, HIGH - 10, dark);
        }
    }

    // ---- 누르기 ----

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int goal = 0; goal < DexNotes.GOALS.length; goal++) {
            if (!gift(goal).has(mouseX, mouseY)) continue;
            if (isReady(goal)) Network.act(new DexGift(goal));
            return true;
        }
        for (boolean second : new boolean[]{false, true}) {
            if (!tab(second).has(mouseX, mouseY)) continue;
            if (abilities != second) {
                abilities = second;
                pickFirst();
            }
            return true;
        }
        if (abilities) for (boolean next : new boolean[]{false, true}) {
            if (turn(next).has(mouseX, mouseY)) return flip(next ? 1 : -1);
        }
        boolean[] hit = new boolean[1];
        cells((chapter, index, spot) -> {
            if (index < 0 || !spot.has(mouseX, mouseY)) return;
            picked = chapter.entries().get(index).id();
            hit[0] = true;
        });
        if (hit[0]) play(1.3F);
        return hit[0] || super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        return abilities && amount != 0 && flip(amount > 0 ? -1 : 1);
    }

    private boolean flip(int by) {
        int next = Mth.clamp(leaf + by, 0, LEAVES.length - 1);
        if (next == leaf) return true;
        leaf = next;
        pickFirst();
        return true;
    }

    private void pickFirst() {
        play(1);
        picked = shown().get(0).entries().get(0).id();
        for (Chapter chapter : shown()) for (Entry entry : chapter.entries()) {
            if (note(entry.id()).met() == 0) continue;
            picked = entry.id();
            return;
        }
    }

    private void play(float pitch) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, pitch));
    }
}
