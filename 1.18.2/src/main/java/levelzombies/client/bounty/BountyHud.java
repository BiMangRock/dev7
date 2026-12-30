package levelzombies.client.bounty;

import levelzombies.LevelZombies;
import levelzombies.bounty.Payouts;
import levelzombies.myth.MythItems;
import levelzombies.net.BountyNews;
import levelzombies.net.BountyPayout;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayDeque;
import java.util.Deque;
import javax.annotation.Nullable;

/** 새 전단이 화면 옆에 붙었다 떨어지고, 현상금을 받을 때 그림 셋이 돈다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public final class BountyHud {
    private static final int NEWS_TIME = 110;
    private static final int SLIDE = 10;
    private static final int PAYOUT_TIME = 130;
    /** 그림마다 멈추는 시각 */
    private static final int[] STOPS = {14, 24, Payouts.REVEAL};
    private static final int CELL = 26;

    private static final Deque<BountyNews> NEWS = new ArrayDeque<>();
    private static int newsAge;
    @Nullable
    private static BountyPayout payout;
    private static int payoutAge;
    private static int seed;

    private BountyHud() {
    }

    public static void news(BountyNews message) {
        if (NEWS.size() < 4) NEWS.add(message);
    }

    public static void payout(BountyPayout message) {
        payout = message;
        payoutAge = 0;
        seed = (int) (Math.random() * 1000);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (Minecraft.getInstance().level == null) {
            NEWS.clear();
            payout = null;
            Portraits.clear();
            return;
        }
        if (Minecraft.getInstance().isPaused()) return;
        if (!NEWS.isEmpty()) {
            if (newsAge == 0) {
                play(SoundEvents.BOOK_PAGE_TURN, 0.8F, 1);
                play(SoundEvents.ANVIL_LAND, 1.6F, 0.25F);
            }
            if (++newsAge > NEWS_TIME) {
                NEWS.poll();
                newsAge = 0;
            }
        }
        if (payout == null) return;
        payoutAge++;
        if (payoutAge < STOPS[2] && payoutAge % 2 == 0) play(SoundEvents.NOTE_BLOCK_HAT, 1.4F, 0.35F);
        for (int i = 0; i < 3; i++) if (payoutAge == STOPS[i]) play(SoundEvents.NOTE_BLOCK_BELL, 1 + i * 0.25F, 0.8F);
        if (payoutAge == STOPS[2] && payout.times() > 1) play(SoundEvents.PLAYER_LEVELUP, payout.times() == 5 ? 1.4F : 1.1F, 0.9F);
        if (payoutAge > PAYOUT_TIME) payout = null;
    }

    private static void play(SoundEvent sound, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }

    @SubscribeEvent
    public static void onOverlay(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
        draw(new Ink(event.getMatrixStack()), event.getWindow().getGuiScaledWidth(), event.getWindow().getGuiScaledHeight(), event.getPartialTicks());
    }

    private static void draw(Ink ink, int width, int height, float partial) {
        Minecraft game = Minecraft.getInstance();
        if (game.player == null || game.options.hideGui) return;
        GuideView.drawPanel(ink, partial);
        if (!NEWS.isEmpty()) drawNews(ink, width, height, newsAge + partial);
        if (payout != null) drawPayout(ink, width, height, payoutAge + partial);
    }

    private static void drawNews(Ink ink, int width, int height, float age) {
        float in = Mth.clamp(age / SLIDE, 0, 1), out = Mth.clamp((NEWS_TIME - age) / SLIDE, 0, 1);
        float shown = 1 - (1 - in) * (1 - in);
        int x = width - Math.round((Poster.WIDE + 8) * shown * out), y = height / 2 - Poster.HIGH / 2 - 10;
        BountyNews one = NEWS.peek();
        Poster.draw(ink, x, y, one.badge(), one.kind(), one.grade(), one.level(), false, false, false);
    }

    // ---- 현상금 ----

    private static ItemStack symbol(int number) {
        return switch (number) {
            case 0 -> new ItemStack(MythItems.ESSENCE.get());
            case 1 -> new ItemStack(Items.ZOMBIE_HEAD);
            case 2 -> new ItemStack(MythItems.CUBE.get());
            case 3 -> new ItemStack(Items.EMERALD);
            default -> new ItemStack(Items.NETHER_STAR);
        };
    }

    /** 다섯 배면 별 셋, 두 배면 정수 셋, 아니면 서로 다른 그림 */
    private static int last(int reel, int times) {
        return times == 5 ? 4 : times == 2 ? 0 : (seed + reel) % 4;
    }

    private static void drawPayout(Ink ink, int width, int height, float age) {
        BountyPayout now = payout;
        boolean open = age >= STOPS[2];
        float gone = Mth.clamp((PAYOUT_TIME - age) / 12, 0, 1), in = Mth.clamp(age / 6, 0, 1);
        if (open && now.times() > 1) {
            float flash = Mth.clamp(1 - (age - STOPS[2]) / 14, 0, 1);
            if (flash > 0) ink.box(0, 0, width, height, (int) (flash * (now.times() == 5 ? 150 : 90)) << 24 | 0xFFD23E);
        }
        int x = width / 2 - CELL * 3 / 2 - 4, y = Math.round(height * 0.24F - 40 * (1 - in * gone));
        ink.middle(now.badge().alias(), width / 2F, y - 13, 1, 160, 0xFFFFE07A, true);
        ink.box(x - 4, y - 3, CELL * 3 + 16, CELL + 6, 0xFF1A0F0A);
        ink.box(x - 3, y - 2, CELL * 3 + 14, CELL + 4, open && now.times() > 1 && (int) (age / 3) % 2 == 0 ? 0xFFFFE98A : 0xFFC98A1E);
        for (int i = 0; i < 3; i++) {
            int left = x + i * (CELL + 4);
            ink.box(left, y, CELL, CELL, 0xFF2A1B2E);
            ink.box(left + 1, y + 1, CELL - 2, CELL - 2, age >= STOPS[i] ? 0xFF4A3358 : 0xFF38264A);
            ink.clip(left + 1, y + 1, CELL - 2, CELL - 2);
            if (age >= STOPS[i]) {
                float bounce = Math.max(0, 1 - (age - STOPS[i]) / 5) * 4;
                ink.item(symbol(last(i, now.times())), left + 5, y + 5 + Math.round(bounce));
            } else {
                float roll = age * (0.5F + i * 0.06F);
                int whole = Mth.floor(roll);
                int shift = Math.round((roll - whole) * CELL);
                ink.item(symbol(Math.floorMod(whole * 3 + i * 2 + seed, 5)), left + 5, y + 5 - CELL + shift);
                ink.item(symbol(Math.floorMod((whole - 1) * 3 + i * 2 + seed, 5)), left + 5, y + 5 + shift);
            }
            ink.noClip();
        }
        if (!open) return;
        // 숫자가 빠르게 올라간다.
        float part = Mth.clamp((age - STOPS[2]) / 24, 0, 1);
        int amount = Math.round(now.amount() * part);
        ink.push(0, 0, 1);
        ink.forward(300);
        if (now.times() > 1) {
            float swell = 2 + Math.max(0, 1 - (age - STOPS[2]) / 8) * 1.6F;
            ink.push(width / 2F + CELL * 1.5F + 26, y + CELL / 2F, swell);
            ink.turn(-10);
            Component times = new TextComponent("x" + now.times() + "!").withStyle(ChatFormatting.BOLD);
            ink.write(times, -Ink.font().width(times) / 2F, -4, now.times() == 5 ? 0xFFFF6A4A : 0xFFFFD23E, true);
            ink.pop();
        }
        Component text = new TranslatableComponent(now.mine() ? "levelzombies.bounty.earned" : "levelzombies.bounty.watched", amount).withStyle(ChatFormatting.BOLD);
        ink.middle(text, width / 2F, y + CELL + 8, 1.25F, 220, 0xFFFFF0C0, true);
        if (now.revenge()) ink.middle(new TranslatableComponent("levelzombies.bounty.revenge"), width / 2F, y + CELL + 21, 1, 220, 0xFFFF9A8A, true);
        ink.pop();
    }

}
