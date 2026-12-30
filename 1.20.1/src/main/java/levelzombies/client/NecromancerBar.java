package levelzombies.client;

import net.minecraft.client.gui.GuiGraphics;
import com.mojang.blaze3d.systems.RenderSystem;
import levelzombies.LevelZombies;
import levelzombies.ability.EvolvedAbilities;
import levelzombies.ability.SpecialAbilities;
import levelzombies.client.fx.EffectScreen;
import levelzombies.client.fx.Sprite;
import levelzombies.data.Kind;
import levelzombies.net.State;
import levelzombies.net.ZombieSync;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Comparator;
import java.util.Objects;

/** 가까이 있는 네크로맨서의 체력을 화면 위에 보여 준다. 아래의 해골은 거느린 소환수의 수 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public final class NecromancerBar {
    private static final double RANGE = 20;
    private static final int LENGTH = 160;

    /** 게임의 보스 체력바가 있으면 그 아래에 그린다. */
    private static int top;

    private record Boss(LivingEntity zombie, ZombieSync info) {
    }

    private NecromancerBar() {
    }

    /** 우리 보스의 체력바는 게임의 것을 막고 따로 그리므로 막힌 것도 받는다. */
    @SubscribeEvent(receiveCanceled = true)
    public static void onBossBar(net.minecraftforge.client.event.CustomizeGuiOverlayEvent.BossEventProgress event) {
        top = Math.max(top, event.getY() + event.getIncrement() - 10);
    }

    @SubscribeEvent
    public static void onRender(RenderGuiEvent.Post event) {
        GuiGraphics gui = event.getGuiGraphics();
        int y = top + 3;
        top = 0;
        Minecraft game = Minecraft.getInstance();
        if (game.player == null || game.options.hideGui) return;
        ClientZombies.all().stream().filter(info -> info.kind() == Kind.NECROMANCER)
                .map(info -> game.level.getEntity(info.entityId()) instanceof LivingEntity zombie ? new Boss(zombie, info) : null)
                .filter(Objects::nonNull)
                .filter(boss -> boss.zombie.isAlive() && boss.zombie.distanceToSqr(game.player) < RANGE * RANGE && !ClientZombies.isHidden(boss.zombie))
                .min(Comparator.comparingDouble(boss -> boss.zombie.distanceToSqr(game.player)))
                .ifPresent(boss -> draw(gui, boss, event.getWindow().getGuiScaledWidth(), y));
    }

    private static void draw(GuiGraphics gui, Boss boss, int width, int y) {
        Minecraft game = Minecraft.getInstance();
        ZombieSync info = boss.info;
        Component name = ZombieText.name(boss.zombie, info);
        Draw.text(gui, game.font, name, (width - game.font.width(name)) / 2F, y, 0xA8F4FF);

        Sprite frame = Sprite.of("boss_necro");
        int x = (width - frame.width()) / 2;
        y += 9;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        gui.blit(frame.texture(), x, y, 0, 0, frame.width(), frame.height(), frame.width(), frame.height());

        float health = boss.zombie.getHealth() / boss.zombie.getMaxHealth();
        Gauge gauge = Gauge.of(boss.zombie.getId(), health);
        int left = x + 20, bar = y + 9;
        int filled = Math.round(LENGTH * health);
        gui.fill(left, bar, left + (int) Math.round(LENGTH * gauge.trail()), bar + 8, 0xFFFFF0D0);
        gui.fill(left, bar, left + filled, bar + 8, 0xFF2FB4D6);
        gui.fill(left, bar, left + filled, bar + 2, 0xFFA8F4FF);
        gui.fill(left, bar + 6, left + filled, bar + 8, 0xFF0D3B4D);
        double now = EffectScreen.now();
        // 비스듬한 빛이 막대를 훑고 지나간다.
        int shine = (int) (now * 60 % 240) - 40;
        for (int i = 0; i < 8; i++) {
            int from = Math.max(0, shine - i), to = Math.min(filled, shine - i + 10);
            if (from < to) gui.fill(left + from, bar + i, left + to, bar + i + 1, 0x47FFFFFF);
        }
        int shield = Math.min(LENGTH, Math.round(LENGTH * info.barrier() / (boss.zombie.getMaxHealth() * info.healthScale())));
        if (shield > 0) gui.fill(left, bar, left + shield, bar + 3, info.states().contains(State.OVERHEAL) ? 0xFFFFD866 : 0xFF4A9CF0);
        if (gauge.flashes()) gui.fill(left, bar, left + LENGTH, bar + 8, 0xA0FFFFFF);
        drawMinions(gui, info, width / 2, y + 23, now);
    }

    private static void drawMinions(GuiGraphics gui, ZombieSync info, int middle, int y, double now) {
        int lv = info.abilities().getOrDefault(SpecialAbilities.RAISE_DEAD, 0);
        int count = lv == 0 ? info.minions() : Math.max(info.minions(), SpecialAbilities.raiseLimit(info.kind(), info.grade(), info.level(), lv, info.abilities().containsKey(EvolvedAbilities.DEAD_LORD)));
        for (int i = 0; i < count; i++) {
            boolean alive = i < info.minions();
            int x = middle - count * 5 + i * 10 + 1;
            int top = y + (alive ? (int) Math.round(Math.sin(now * 5 + i)) : 1);
            int eye = alive ? 0xFFEAFFFF : 0xFF1B1626;
            gui.fill(x, top, x + 8, top + 8, 0xFF140E1E);
            gui.fill(x + 1, top + 1, x + 7, top + 7, alive ? 0xFF7DF0FF : 0xFF2A2438);
            gui.fill(x + 1, top + 3, x + 3, top + 5, eye);
            gui.fill(x + 5, top + 3, x + 7, top + 5, eye);
            gui.fill(x + 2, top + 6, x + 6, top + 7, 0xFF14607F);
        }
    }
}
