package levelzombies.client.bounty;

import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.bounty.Notice;
import levelzombies.net.BountyAction;
import levelzombies.net.BountySheet;
import levelzombies.net.Network;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.sounds.SoundEvents;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;

/** 현상수배 게시판. 전단을 고르고 길 안내를 켠다. */
public final class BountyScreen extends Screen {
    private static final int WIDE = 304;
    private static final int HIGH = 232;
    private static final int COLUMNS = 4;
    private static final int PER_PAGE = 8;
    private static final int GAP = 5;

    private record Spot(int x, int y, int wide, int high) {
        private boolean has(double x, double y) {
            return x >= this.x && x < this.x + wide && y >= this.y && y < this.y + high;
        }
    }

    private BountySheet sheet;
    private boolean nearest;
    private int page;
    @Nullable
    private UUID picked;
    private int left;
    private int top;

    private BountyScreen(BountySheet sheet) {
        super(new TranslatableComponent("levelzombies.bounty.board"));
        this.sheet = sheet;
        this.picked = sheet.chosen();
    }

    public static void receive(BountySheet sheet) {
        Minecraft game = Minecraft.getInstance();
        if (game.screen instanceof BountyScreen open) open.sheet = sheet;
        else game.setScreen(new BountyScreen(sheet));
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

    private List<Notice> notices() {
        if (!nearest) return sheet.notices();
        return sheet.notices().stream().sorted(Comparator.comparing((Notice notice) -> !notice.id().equals(sheet.nemesis())).thenComparing(Notice::isCaught).thenComparingDouble(GuideView::distance)).toList();
    }

    @Nullable
    private Notice picked() {
        for (Notice notice : sheet.notices()) if (notice.id().equals(picked)) return notice;
        return sheet.notices().isEmpty() ? null : notices().get(0);
    }

    private Spot poster(int index) {
        return new Spot(left + 8 + index % COLUMNS * (Poster.WIDE + GAP), top + 23 + index / COLUMNS * (Poster.HIGH + GAP), Poster.WIDE, Poster.HIGH);
    }

    private Spot sort() {
        return new Spot(left + WIDE - 88, top + 3, 82, 13);
    }

    private Spot turn(boolean next) {
        return new Spot(left + (next ? 40 : 6), top + 3, 14, 13);
    }

    private Spot go() {
        return new Spot(left + WIDE - 84, top + HIGH - 26, 76, 18);
    }

    // ---- 그리기 ----

    @Override
    public void render(PoseStack pose, int mouseX, int mouseY, float partial) {
        renderBackground(pose);
        draw(new Ink(pose), mouseX, mouseY);
        super.render(pose, mouseX, mouseY, partial);
    }

    private void draw(Ink ink, int mouseX, int mouseY) {
        wood(ink);
        ink.middle(title, left + WIDE / 2F, top + 5, 1, 110, 0xFFFFE07A, true);
        button(ink, sort(), new TranslatableComponent(nearest ? "levelzombies.bounty.by_distance" : "levelzombies.bounty.by_amount"), true, mouseX, mouseY);
        List<Notice> all = notices();
        int pages = Math.max(1, (all.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.min(page, pages - 1);
        if (pages > 1) {
            button(ink, turn(false), new TextComponent("<"), page > 0, mouseX, mouseY);
            ink.middle(new TextComponent(page + 1 + "/" + pages), left + 30, top + 6, 1, 18, 0xFFE8DCC0, true);
            button(ink, turn(true), new TextComponent(">"), page < pages - 1, mouseX, mouseY);
        }
        Notice chosen = picked();
        for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < all.size(); i++) {
            Notice notice = all.get(page * PER_PAGE + i);
            Spot spot = poster(i);
            if (notice.id().equals(sheet.nemesis())) ink.box(spot.x - 4, spot.y - 3, spot.wide + 8, spot.high + 7, 0xFFFF3A24);
            Poster.draw(ink, spot.x, spot.y, notice.badge(), notice.kind(), notice.grade(), notice.level(), spot.has(mouseX, mouseY), notice == chosen, notice.isCaught());
        }
        ink.push(0, 0, 1);
        ink.forward(300);
        if (all.isEmpty()) ink.middle(new TranslatableComponent("levelzombies.bounty.empty"), left + WIDE / 2F, top + 96, 1, WIDE - 20, 0xFFE8DCC0, true);
        ink.box(left + 5, top + HIGH - 33, WIDE - 10, 28, 0xD0201510);
        if (chosen != null) detail(ink, chosen, mouseX, mouseY);
        else if (!sheet.constable()) ink.middle(new TranslatableComponent("levelzombies.bounty.no_constable"), left + WIDE / 2F, top + HIGH - 23, 1, WIDE - 20, 0xFFFFB08A, true);
        ink.pop();
    }

    private void detail(Ink ink, Notice notice, int mouseX, int mouseY) {
        int x = left + 10, y = top + HIGH - 29, most = WIDE - 104;
        boolean mine = notice.id().equals(sheet.nemesis());
        ink.left(mine ? new TranslatableComponent("levelzombies.nemesis.mine", notice.badge().alias()) : notice.badge().alias(), x, y, 1, most, mine ? 0xFFFF8A78 : 0xFFFFE07A, true);
        Component where = notice.isCaught() ? new TranslatableComponent("levelzombies.bounty.caught_by", notice.caughtBy()) : where(notice);
        ink.left(where, x, y + 12, 0.85F, most, 0xFFE8DCC0, true);
        boolean on = notice.id().equals(sheet.chosen());
        button(ink, go(), new TranslatableComponent(on ? "levelzombies.bounty.guide_off" : "levelzombies.bounty.guide_on"), !notice.isCaught(), mouseX, mouseY);
    }

    /** 북동쪽 412칸 · 방금 봄 */
    private Component where(Notice notice) {
        long minutes = Math.max(0, sheet.now() - notice.seenAt()) / 1200;
        Component seen = minutes == 0 ? new TranslatableComponent("levelzombies.bounty.seen_now") : new TranslatableComponent("levelzombies.bounty.seen", minutes);
        double distance = GuideView.distance(notice);
        if (distance == Double.MAX_VALUE) return new TranslatableComponent("levelzombies.bounty.where", new TranslatableComponent("levelzombies.bounty.other_world"), seen);
        Component place = new TranslatableComponent("levelzombies.bounty.way." + GuideView.way(notice.place().getX() + 0.5, notice.place().getZ() + 0.5), Math.round(distance));
        return new TranslatableComponent("levelzombies.bounty.where", place, seen);
    }

    private void wood(Ink ink) {
        ink.box(left - 3, top - 3, WIDE + 6, HIGH + 6, 0xFF1A0F0A);
        ink.box(left - 2, top - 2, WIDE + 4, HIGH + 4, 0xFF7A4F2B);
        ink.box(left - 2, top - 2, WIDE + 4, 1, 0xFFB98552);
        ink.box(left, top, WIDE, HIGH, 0xFF4A2F1D);
        for (int y = 0; y < HIGH; y += 21) {
            ink.box(left, top + y, WIDE, Math.min(20, HIGH - y), y / 21 % 2 == 0 ? 0xFF5A3A24 : 0xFF543521);
            ink.box(left, top + y, WIDE, 1, 0xFF6B4730);
            // 널빤지의 결
            for (int i = 0; i < 4; i++) ink.box(left + (y * 37 + i * 83) % (WIDE - 40), top + y + 5 + i * 4 % 13, 34, 1, 0xFF4A2F1D);
        }
        ink.box(left, top, WIDE, 19, 0xFF7C2A1E);
        ink.box(left, top + 18, WIDE, 1, 0xFF3A130E);
    }

    private static void button(Ink ink, Spot spot, Component text, boolean ready, int mouseX, int mouseY) {
        boolean over = ready && spot.has(mouseX, mouseY);
        ink.box(spot.x, spot.y, spot.wide, spot.high, 0xFF1A0F0A);
        ink.box(spot.x + 1, spot.y + 1, spot.wide - 2, spot.high - 2, !ready ? 0xFF3A2E26 : over ? 0xFFE0A93A : 0xFFB8812A);
        if (ready) ink.box(spot.x + 1, spot.y + 1, spot.wide - 2, 1, 0xFFFFDC80);
        ink.middle(text, spot.x + spot.wide / 2F, spot.y + (spot.high - 8) / 2F, 1, spot.wide - 6, ready ? 0xFFFFFFFF : 0xFF8A7A6A, true);
    }

    // ---- 누르기 ----

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        List<Notice> all = notices();
        for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < all.size(); i++) {
            if (!poster(i).has(mouseX, mouseY)) continue;
            Notice notice = all.get(page * PER_PAGE + i);
            // 이미 고른 전단을 한 번 더 누르면 바로 길 안내가 켜진다.
            if (notice.id().equals(picked) && !notice.isCaught()) guide(notice);
            else play(1);
            picked = notice.id();
            return true;
        }
        Notice notice = picked();
        if (notice != null && !notice.isCaught() && go().has(mouseX, mouseY)) {
            guide(notice);
            return true;
        }
        if (sort().has(mouseX, mouseY)) {
            nearest = !nearest;
            page = 0;
            play(1);
            return true;
        }
        int pages = Math.max(1, (all.size() + PER_PAGE - 1) / PER_PAGE);
        for (boolean next : new boolean[]{false, true}) {
            if (pages < 2 || !turn(next).has(mouseX, mouseY)) continue;
            page = Math.max(0, Math.min(pages - 1, page + (next ? 1 : -1)));
            play(1);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void guide(Notice notice) {
        boolean on = notice.id().equals(sheet.chosen());
        Network.act(new BountyAction(notice.id()));
        sheet = new BountySheet(sheet.notices(), on ? null : notice.id(), sheet.nemesis(), sheet.constable(), sheet.now());
        play(on ? 0.8F : 1.4F);
    }

    private void play(float pitch) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, pitch));
    }
}
