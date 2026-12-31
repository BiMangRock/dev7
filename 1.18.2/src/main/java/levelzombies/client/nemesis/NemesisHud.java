package levelzombies.client.nemesis;

import levelzombies.LevelZombies;
import levelzombies.client.AbilityIcons;
import levelzombies.client.bounty.Ink;
import levelzombies.net.NemesisNote;
import levelzombies.nemesis.Fellows;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** 숙적의 한마디, 편지, 동료애로 얻은 능력. 조작 막대 위에 잠깐 뜬다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public final class NemesisHud {
    private static final int FADE = 8;

    private static final class Shown {
        private final NemesisNote note;
        private final int life;
        private int age;

        private Shown(NemesisNote note) {
            this.note = note;
            life = note.kind() == NemesisNote.Kind.LETTER ? 160 : note.kind() == NemesisNote.Kind.PLATE ? 80 : 50;
        }
    }

    private static final Deque<NemesisNote> WAITING = new ArrayDeque<>();
    /** 한꺼번에는 판이나 편지 하나, 동료애 하나만 보인다. */
    private static Shown plate, fellow;

    private NemesisHud() {
    }

    public static void receive(NemesisNote note) {
        if (note.kind() == NemesisNote.Kind.FELLOW) {
            fellow = new Shown(note);
            return;
        }
        WAITING.add(note);
        if (note.kind() == NemesisNote.Kind.LETTER && Minecraft.getInstance().player != null) Minecraft.getInstance().player.playSound(SoundEvents.BOOK_PAGE_TURN, 1, 0.7F);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || Minecraft.getInstance().isPaused()) return;
        if (plate != null && ++plate.age >= plate.life) plate = null;
        if (fellow != null && ++fellow.age >= fellow.life) fellow = null;
        if (plate == null && !WAITING.isEmpty()) plate = new Shown(WAITING.poll());
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggedOutEvent event) {
        WAITING.clear();
        plate = fellow = null;
    }

    @SubscribeEvent
    public static void onOverlay(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL || plate == null && fellow == null || Minecraft.getInstance().options.hideGui) return;
        Ink ink = new Ink(event.getMatrixStack());
        int wide = event.getWindow().getGuiScaledWidth(), high = event.getWindow().getGuiScaledHeight();
        if (plate != null) {
            float shown = shown(plate, event.getPartialTicks());
            if (plate.note.kind() == NemesisNote.Kind.LETTER) letter(ink, plate.note, wide, high, shown);
            else plate(ink, plate.note.text(), wide, high, shown);
        }
        if (fellow != null) fellow(ink, fellow.note, wide, high, shown(fellow, event.getPartialTicks()));
    }

    /** 나타나고 사라지는 정도 */
    private static float shown(Shown one, float partial) {
        float age = one.age + partial;
        return Math.max(0, Math.min(1, Math.min(age / FADE, (one.life - age) / FADE)));
    }

    private static int faded(int rgb, float shown, float alpha) {
        // 글자는 투명도가 아주 낮으면 거꾸로 또렷하게 그려진다.
        return Math.max(5, Math.round(255 * shown * alpha)) << 24 | rgb;
    }

    private static void plate(Ink ink, Component text, int wide, int high, float shown) {
        int most = Math.min(Ink.font().width(text) + 22, wide - 16), x = (wide - most) / 2, y = high - 94;
        ink.box(x, y, most, 20, faded(0x14060A, shown, 0.82F));
        ink.box(x, y, most, 1, faded(0xC62C26, shown, 1));
        ink.box(x, y + 19, most, 1, faded(0xC62C26, shown, 1));
        ink.middle(text, wide / 2F, y + 6, 1, most - 12, faded(0xFFD0B0, shown, 1), true);
    }

    private static void letter(Ink ink, NemesisNote note, int wide, int high, float shown) {
        List<Component> lines = new ArrayList<>(List.of(new TranslatableComponent("levelzombies.nemesis.letter.to", note.text()), new TranslatableComponent("levelzombies.nemesis.letter.body")));
        int w = 170;
        for (Component line : lines) w = Math.max(w, Ink.font().width(line) + 30);
        w = Math.min(w, wide - 12);
        int h = 62, x = (wide - w) / 2, y = high - 138 + Math.round(8 * (1 - shown));
        ink.box(x - 2, y - 2, w + 4, h + 4, faded(0x5A1414, shown, 1));
        ink.box(x, y, w, h, faded(0xE6D4A2, shown, 1));
        ink.box(x, y + h - 3, w, 3, faded(0xCDB87E, shown, 1));
        ink.box(x + w - 24, y + 8, 12, 12, faded(0xB3201F, shown, 1));
        ink.box(x + w - 20, y + 12, 4, 4, faded(0x7C1418, shown, 1));
        for (int i = 0; i < lines.size(); i++) ink.left(lines.get(i), x + 12, y + 10 + i * 17, 1, w - 40, faded(0x3A1A14, shown, 1), false);
        int from = Ink.font().width(note.from());
        ink.left(note.from(), x + w - 12 - from, y + 45, 1, from + 1, faded(0xA3271D, shown, 1), false);
    }

    private static void fellow(Ink ink, NemesisNote note, int wide, int high, float shown) {
        int w = Math.max(130, Ink.font().width(note.text()) + 54), h = 38, y = high - 138 + Math.round(10 * (1 - shown)) - (plate != null ? 48 : 0);
        w = Math.min(w, wide - 12);
        int x = (wide - w) / 2;
        ink.box(x - 2, y - 2, w + 4, h + 4, faded(0x060C1C, shown, 1));
        ink.box(x - 1, y - 1, w + 2, h + 2, faded(0x5C94E8, shown, 1));
        ink.box(x, y, w, h, faded(0x162850, shown, 1));
        ink.box(x + 5, y + 4, 30, 30, faded(0x0A1228, shown, 1));
        var ability = Fellows.ability(note.icon());
        if (ability != null) ink.image(AbilityIcons.texture(ability), x + 8, y + 7, 24, 24, shown);
        ink.left(note.text(), x + 42, y + 9, 1, w - 48, faded(0xFFE08A, shown, 1), true);
        ink.left(note.from(), x + 42, y + 22, 1, w - 48, faded(0xFF9A8A, shown, 1), true);
    }
}
