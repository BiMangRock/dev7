package levelzombies.client.myth;

import levelzombies.client.Draw;
import net.minecraft.client.gui.GuiGraphics;
import com.mojang.blaze3d.systems.RenderSystem;
import levelzombies.LevelZombies;
import levelzombies.myth.AnvilRecipe;
import levelzombies.myth.BrokenWeapon;
import levelzombies.myth.GodsAnvilEntity;
import levelzombies.myth.MythGear;
import levelzombies.myth.MythItems;
import levelzombies.myth.Potential;
import levelzombies.myth.StarForce;
import levelzombies.net.MythAction;
import levelzombies.net.Network;
import levelzombies.reward.Boons;
import levelzombies.reward.CrackedSword;
import levelzombies.reward.DawnRelic;
import levelzombies.reward.Powers;
import levelzombies.reward.Rewards;
import levelzombies.scroll.Carving;
import levelzombies.scroll.Engraving;
import levelzombies.scroll.Rune;
import levelzombies.scroll.ScrollItems;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;

/** [신들의 모루]의 창. 재료는 가방에서 바로 가져간다. */
public final class AnvilScreen extends Screen {
    private enum Tab {
        CRAFT, STAR, POTENTIAL, REPAIR, DAWN, SCROLL, RUNE;

        private final ResourceLocation texture = LevelZombies.id("textures/gui/gods_anvil_" + id() + ".png");

        private String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** 누르는 자리 */
    private record Area(int x, int y, int wide, int high) {
    }

    private static final int WIDTH = 272;
    private static final int HEIGHT = 186;
    private static final int TAB_HEIGHT = 26;
    private static final Area CRAFT_BUTTON = new Area(148, 150, 70, 22);
    private static final Area SCROLL_BUTTON = new Area(148, 150, 70, 22);
    private static final Area STAR_BUTTON = new Area(150, 148, 80, 22);
    private static final Area CUBE_BUTTON = new Area(140, 150, 90, 22);
    private static final Area REPAIR_BUTTON = new Area(150, 150, 80, 22);
    private static final Area SHARD_BUTTON = new Area(19, 149, 78, 21);
    private static final Area EMERALD_BUTTON = new Area(105, 149, 78, 21);
    private static final Area CRUSH_BUTTON = new Area(191, 149, 64, 21);
    private static final Area RELIC = new Area(18, 44, 70, 70);
    private static final Area STAR_GEAR = new Area(18, 62, 70, 70);
    private static final Area CUBE_GEAR = new Area(18, 44, 70, 70);
    private static final Area CHARM = new Area(240, 146, 22, 22);
    private static final Area RUNE_GEAR = new Area(18, 44, 70, 70);
    private static final Area ERASE_BUTTON = new Area(98, 150, 78, 22);
    private static final Area RESTORE_BUTTON = new Area(182, 150, 78, 22);
    private static final Area BROKEN = new Area(18, 46, 54, 54);

    private static final int ENOUGH = 0x9BF58A;
    private static final int SHORT = 0xFF7A6A;
    private static final int GOLD = 0xFFD866;
    private static final int TITLE = 0xFFF6C4;
    private static final int PLAIN = 0xD2CDB8;
    private static final int DIM = 0x8F86A4;

    private final BlockPos pos;
    private Tab tab;
    private AnvilRecipe chosen = AnvilRecipe.ZEUS_SWORD;
    private Engraving wanted = Engraving.HOLY;
    /** 별을 붙이거나 잠재능력을 뽑을 것이 있는 가방의 칸. 없으면 -1 */
    private int slot;
    /** 지우려고 고른 줄. 없으면 -1 */
    private int line = -1;
    private int left;
    private int top;

    private AnvilScreen(BlockPos pos, Tab tab, int slot) {
        super(Component.translatable("block.levelzombies.gods_anvil"));
        this.pos = pos;
        this.tab = tab;
        this.slot = slot;
    }

    public static void open(BlockPos pos) {
        Minecraft game = Minecraft.getInstance();
        game.setScreen(new AnvilScreen(pos, Tab.CRAFT, game.player.getInventory().selected));
    }

    /** 망치질이 끝나면 하던 탭을 다시 열어 결과를 보여 준다. */
    static void reopen(BlockPos pos, int tab, int slot) {
        Minecraft.getInstance().setScreen(new AnvilScreen(pos, Tab.values()[tab], slot));
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        pick(false);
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
        else pick(false);
    }

    private Inventory bag() {
        return minecraft.player.getInventory();
    }

    // ---- 가방에서 고르기 ----

    private boolean fits(ItemStack stack) {
        return tab != Tab.SCROLL && (tab == Tab.RUNE ? Carving.fits(stack) : tab == Tab.DAWN ? stack.getItem() instanceof DawnRelic : tab == Tab.REPAIR ? !BrokenWeapon.repaired(stack).isEmpty() : MythGear.isForged(stack));
    }

    private ItemStack gear() {
        ItemStack stack = slot < 0 ? ItemStack.EMPTY : bag().getItem(slot);
        return fits(stack) ? stack : ItemStack.EMPTY;
    }

    /** 지금 고른 것이 맞지 않거나 next이면 그다음 것을 찾는다. */
    private void pick(boolean next) {
        if (tab == Tab.CRAFT || tab == Tab.SCROLL || !next && !gear().isEmpty()) return;
        int size = bag().getContainerSize(), start = Math.max(slot, 0);
        for (int i = next ? 1 : 0; i <= size; i++) {
            int found = (start + i) % size;
            if (!fits(bag().getItem(found))) continue;
            slot = found;
            return;
        }
        slot = -1;
    }

    private boolean isReady() {
        GodsAnvilEntity anvil = anvil();
        if (anvil == null || anvil.work() != GodsAnvilEntity.Work.NONE) return false;
        boolean free = minecraft.player.isCreative();
        ItemStack gear = gear();
        return switch (tab) {
            case CRAFT -> chosen.canMake(bag());
            case SCROLL -> free || ashes() >= GodsAnvilEntity.ASHES;
            case STAR -> !gear.isEmpty() && StarForce.stars(gear) < StarForce.MAX && (free || AnvilRecipe.essenceIn(bag()) >= StarForce.cost(gear));
            case POTENTIAL -> !gear.isEmpty() && (free || AnvilRecipe.cubesIn(bag()) > 0);
            case DAWN -> !gear.isEmpty();
            case RUNE -> !gear.isEmpty() && Carving.waiting(gear) == null;
            case REPAIR -> !gear.isEmpty() && (free || repairRecipe(gear).fragmentsIn(bag()) >= BrokenWeapon.FRAGMENTS);
        };
    }

    private static AnvilRecipe repairRecipe(ItemStack broken) {
        return AnvilRecipe.of(BrokenWeapon.repaired(broken));
    }

    // ---- 그리기 ----

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partial) {
        renderBackground(gui);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        gui.blit(tab.texture, left, top, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);
        for (Tab one : Tab.values()) {
            Component name = Component.translatable("levelzombies.anvil." + one.id());
            Area area = tabArea(one);
            int wide = Math.min(area.wide - 8, font.width(name));
            fitted(gui, name, area.x + (area.wide - wide) / 2, one == tab ? 10 : 12, wide, one == tab ? TITLE : DIM);
        }
        switch (tab) {
            case CRAFT -> drawCraft(gui);
            case STAR -> drawStar(gui);
            case POTENTIAL -> drawPotential(gui);
            case REPAIR -> drawRepair(gui);
            case DAWN -> drawDawn(gui);
            case SCROLL -> drawScroll(gui);
            case RUNE -> drawRune(gui);
        }
        super.render(gui, mouseX, mouseY, partial);
        tooltips(gui, mouseX, mouseY);
    }

    private void drawCraft(GuiGraphics gui) {
        item(gui, craftFragment(), 21, 49, 2);
        item(gui, new ItemStack(MythItems.ESSENCE.get()), 21, 97, 2);
        item(gui, chosen.result(), 151, 57, 4);
        count(gui, chosen.fragmentsIn(bag()), chosen.fragments(), 62, 60);
        count(gui, AnvilRecipe.essenceIn(bag()), chosen.essence(), 62, 108);
        if (chosen.isOffering()) {
            item(gui, new ItemStack(Items.EMERALD), 62, 74, 1);
            count(gui, AnvilRecipe.emeraldsIn(bag()), AnvilRecipe.EMERALDS, 80, 79);
        }
        middle(gui, chosen.result().getHoverName(), 183, 132, GOLD);
        button(gui, CRAFT_BUTTON, "levelzombies.anvil.make");
        for (AnvilRecipe recipe : AnvilRecipe.values()) {
            Area area = choice(recipe);
            if (recipe == chosen) outline(gui, area, 0xFF000000 | TITLE);
            item(gui, recipe.result(), area.x + 2, area.y + 2, 1);
        }
    }

    // ---- 주문서의 재 ----

    private int ashes() {
        return AnvilRecipe.count(bag(), stack -> stack.is(ScrollItems.ASH.get()));
    }

    /** 재로 만드는 것은 언제나 60%짜리다. */
    private static ItemStack scroll(Engraving kind) {
        return new ItemStack(ScrollItems.scroll(kind, 60));
    }

    private static Area choice(Engraving kind) {
        int index = Engraving.TRADED.indexOf(kind);
        return new Area(18 + index % 3 * 22, 116 + index / 3 * 22, 20, 20);
    }

    private void drawScroll(GuiGraphics gui) {
        item(gui, new ItemStack(ScrollItems.ASH.get()), 21, 49, 2);
        item(gui, scroll(wanted), 151, 57, 4);
        count(gui, ashes(), GodsAnvilEntity.ASHES, 62, 60);
        fitted(gui, Component.translatable("levelzombies.anvil.scroll_pick"), 18, 102, 110, PLAIN);
        middle(gui, wanted.title(), 183, 132, wanted.color);
        button(gui, SCROLL_BUTTON, "levelzombies.anvil.do_scroll");
        for (Engraving kind : Engraving.TRADED) {
            Area area = choice(kind);
            if (kind == wanted) outline(gui, area, 0xFF000000 | TITLE);
            item(gui, scroll(kind), area.x + 2, area.y + 2, 1);
        }
    }

    // ---- 각인 ----

    private static Area lineArea(int index) {
        return new Area(98, 62 + index * 14, 162, 13);
    }

    private boolean canErase() {
        return isReady() && line >= 0 && line < Rune.all(gear()).size();
    }

    private boolean canRestore() {
        return isReady() && Rune.burnt(gear()) > 0 && (minecraft.player.isCreative() || AnvilRecipe.cubesIn(bag()) >= Carving.CUBES);
    }

    /** 위에는 칸을, 아래에는 새긴 힘을 한 줄씩 보여 준다. */
    private void drawRune(GuiGraphics gui) {
        ItemStack gear = gear();
        button(gui, ERASE_BUTTON, "levelzombies.anvil.do_erase", canErase());
        button(gui, RESTORE_BUTTON, "levelzombies.anvil.do_restore", canRestore());
        item(gui, new ItemStack(MythItems.CUBE.get()), 21, 151, 1);
        count(gui, AnvilRecipe.cubesIn(bag()), Carving.CUBES, 44, 156);
        if (gear.isEmpty()) {
            nothing(gui, "levelzombies.anvil.no_weapon");
            return;
        }
        item(gui, gear, 21, 47, 4);
        List<Rune> runes = Rune.all(gear);
        int slots = Rune.slots(gear), x = 98;
        Component remaining = Component.translatable("levelzombies.scroll.slots", Rune.free(gear), slots);
        fitted(gui, remaining, 53 - Math.min(80, font.width(remaining)) / 2, 122, 80, TITLE);
        List<ItemStack> filled = new ArrayList<>();
        for (Rune rune : runes) for (int i = 0; i < Math.min(rune.size(), slots) && filled.size() < slots; i++) filled.add(new ItemStack(ScrollItems.scroll(rune.kind(), rune.chance())));
        for (int i = 0; i < Rune.burnt(gear) && filled.size() < slots; i++) filled.add(new ItemStack(ScrollItems.ASH.get()));
        for (int i = 0; i < slots; i++) {
            box(gui, x + i * 23, 38, 20, 20, 0xFF100C16);
            box(gui, x + i * 23 + 1, 39, 18, 18, 0xFF3A3446);
            if (i < filled.size()) item(gui, filled.get(i), x + i * 23 + 2, 40, 1);
        }
        if (runes.isEmpty()) write(gui, Component.translatable("levelzombies.anvil.no_rune"), 100, 66, DIM);
        for (int i = 0; i < runes.size(); i++) {
            Area area = lineArea(i);
            box(gui, area.x, area.y, area.wide, area.high, 0xFF000000 | (i == line ? 0x4A4260 : 0x322C40));
            if (i == line) outline(gui, area, 0xFF000000 | TITLE);
            fitted(gui, runes.get(i).title(), area.x + 4, area.y + 3, area.wide - 8, runes.get(i).kind().color);
        }
    }

    private void drawStar(GuiGraphics gui) {
        ItemStack gear = gear();
        GodsAnvilEntity anvil = anvil();
        int charms = anvil == null ? 0 : anvil.charms();
        middle(gui, Component.translatable("levelzombies.anvil.charm"), 251, 134, PLAIN);
        if (charms > 0) {
            item(gui, new ItemStack(MythItems.CHARM.get()), CHARM.x + 3, CHARM.y + 3, 1);
            // 아이템 그림이 앞에 그려지므로 숫자를 더 앞으로 가져온다.
            gui.pose().pushPose();
            gui.pose().translate(0, 0, 200);
            write(gui, Component.literal(Integer.toString(charms)), CHARM.x + 21 - font.width(Integer.toString(charms)), CHARM.y + 13, 0xFFFFFF);
            gui.pose().popPose();
        }
        button(gui, STAR_BUTTON, "levelzombies.anvil.do_star");
        item(gui, new ItemStack(MythItems.ESSENCE.get()), 21, 149, 1);
        if (gear.isEmpty()) {
            nothing(gui, "levelzombies.anvil.nothing");
            return;
        }
        int stars = StarForce.stars(gear);
        if (stars >= StarForce.FLOOR) {
            box(gui, 21 + 10 * 15 + 3, 37, 2, 20, 0xFF7FD6FF);
            write(gui, Component.translatable("levelzombies.anvil.floor"), 21 + 10 * 15 + 8, 54, 0x7FD6FF);
        }
        for (int i = 0; i < stars; i++) sprite(gui, "sf_on", 21 + i * 15 + i / 5 * 4, 40, 14, 14);
        item(gui, gear, 21, 65, 4);
        boolean top = stars >= StarForce.MAX;
        write(gui, top ? Component.translatable("levelzombies.anvil.top_star", stars) : Component.translatable("levelzombies.anvil.next_star", stars, stars + 1), 104, 64, TITLE);
        chance(gui, "success", top ? 0 : StarForce.success(gear), 0, 0xFFFFD866, 0xFFDC9C2A);
        chance(gui, "drop", top ? 0 : StarForce.dropping(gear), 1, 0xFF9AD4FF, 0xFF4A9CF0);
        chance(gui, "break", top ? 0 : StarForce.breaking(gear), 2, 0xFFFF5A4A, 0xFFC92A35);
        // 연달아 실패한 수
        for (int i = 0; i < Math.min(StarForce.FAILS, StarForce.fails(gear)); i++) box(gui, 109 + i * 12, 155, 7, 7, 0xFFFFD866);
        if (top) return;
        int have = AnvilRecipe.essenceIn(bag()), need = StarForce.cost(gear);
        write(gui, Component.translatable("levelzombies.anvil.essence", Math.min(have, 999), need), 44, 154, isEnough(have, need));
    }

    private void chance(GuiGraphics gui, String name, int percent, int row, int light, int dark) {
        int y = 82 + row * 18;
        write(gui, Component.translatable("levelzombies.anvil." + name), 104, y, PLAIN);
        int wide = percent == 0 ? 0 : Math.max(2, 60 * percent / 100);
        box(gui, 141, y + 2, wide, 7, dark);
        box(gui, 141, y + 2, wide, 2, light);
        String text = percent + "%";
        gui.drawString(font, text, left + 236 - font.width(text), top + y, 0xFFFFFF);
    }

    private void drawPotential(GuiGraphics gui) {
        ItemStack gear = gear();
        button(gui, CUBE_BUTTON, "levelzombies.anvil.do_cube");
        item(gui, new ItemStack(MythItems.CUBE.get()), 21, 151, 1);
        int cubes = AnvilRecipe.cubesIn(bag());
        write(gui, Component.translatable("levelzombies.anvil.cubes", Math.min(cubes, 999)), 46, 156, isEnough(cubes, 1));
        if (gear.isEmpty()) {
            nothing(gui, "levelzombies.anvil.nothing");
            return;
        }
        item(gui, gear, 21, 47, 4);
        Potential.Tier tier = Potential.tier(gear);
        middle(gui, tier == null ? Component.translatable("levelzombies.anvil.no_potential") : tier.title(), 166, 48, tier == null ? DIM : tier.color);
        if (tier == null) write(gui, Component.translatable("levelzombies.anvil.roll_hint"), 107, 72, DIM);
        List<Potential.Line> lines = Potential.lines(gear);
        for (int i = 0; i < lines.size(); i++) fitted(gui, lines.get(i).text(), 106, 72 + i * 22, 121, lines.get(i).tier().color);
    }

    // ---- 여명의 유물 ----

    private long price(boolean shards) {
        return ((DawnRelic) gear().getItem()).cost(DawnRelic.level(gear())) * (shards ? 1 : Powers.EMERALDS);
    }

    private int material(boolean shards) {
        return AnvilRecipe.count(bag(), stack -> stack.is(shards ? Rewards.SHARD.get() : Items.EMERALD));
    }

    private boolean canUpgrade(boolean shards) {
        return isReady() && !isFull(gear()) && (minecraft.player.isCreative() || material(shards) >= price(shards));
    }

    /** 더 올릴 단계가 없는가 */
    private static boolean isFull(ItemStack relic) {
        return relic.getItem() instanceof DawnRelic item && DawnRelic.level(relic) >= item.most();
    }

    private boolean canCrush() {
        return isReady() && Boons.canBreak(minecraft.player, slot);
    }

    /** 올리기 전에 "지금 → 다음" 숫자를 보여 준다. */
    private void drawDawn(GuiGraphics gui) {
        ItemStack relic = gear();
        button(gui, SHARD_BUTTON, "levelzombies.anvil.do_dawn_shard", canUpgrade(true));
        button(gui, EMERALD_BUTTON, "levelzombies.anvil.do_dawn_emerald", canUpgrade(false));
        button(gui, CRUSH_BUTTON, "levelzombies.anvil.do_dawn_crush", canCrush());
        item(gui, new ItemStack(Rewards.SHARD.get()), 21, 125, 1);
        item(gui, new ItemStack(Items.EMERALD), 107, 125, 1);
        if (relic.isEmpty()) {
            nothing(gui, "levelzombies.anvil.no_dawn");
            return;
        }
        item(gui, relic, 21, 47, 4);
        int level = DawnRelic.level(relic);
        DawnRelic item = (DawnRelic) relic.getItem();
        if (isFull(relic)) {
            write(gui, Component.translatable("levelzombies.anvil.dawn_full", level), 98, 40, TITLE);
            List<DawnRelic.Stat> stats = item.stats(relic, level);
            for (int i = 0; i < stats.size(); i++) fitted(gui, stats.get(i).now(), 98, 53 + i * 10, 158, PLAIN);
            return;
        }
        write(gui, Component.translatable("levelzombies.anvil.dawn_level", level, level + 1), 98, 40, TITLE);
        List<DawnRelic.Stat> now = item.stats(relic, level), next = item.stats(relic, level + 1);
        int y = 53;
        for (int i = 0; i < now.size(); i++, y += 10) fitted(gui, now.get(i).to(next.get(i)), 98, y, 158, PLAIN);
        if (item instanceof CrackedSword) {
            fitted(gui, CrackedSword.rank(level + 1), 98, y, 158, PLAIN);
            y += 10;
        }
        if (item.most() == Integer.MAX_VALUE && Powers.look(level + 1) != Powers.look(level)) fitted(gui, Component.translatable("levelzombies.anvil.dawn_look"), 98, y, 158, GOLD);
        long shards = price(true), emeralds = price(false);
        write(gui, Component.literal(Math.min(material(true), 9999) + "/" + shards), 44, 129, isEnough(material(true), (int) Math.min(Integer.MAX_VALUE, shards)));
        write(gui, Component.literal(Math.min(material(false), 9999) + "/" + emeralds), 130, 129, isEnough(material(false), (int) Math.min(Integer.MAX_VALUE, emeralds)));
    }

    private void drawRepair(GuiGraphics gui) {
        ItemStack broken = gear();
        button(gui, REPAIR_BUTTON, "levelzombies.anvil.do_repair");
        write(gui, Component.translatable("levelzombies.anvil.repair_1"), 24, 114, 0xFFB0A0);
        write(gui, Component.translatable("levelzombies.anvil.repair_2"), 24, 129, 0xD8F5B0);
        if (broken.isEmpty()) {
            write(gui, Component.translatable("levelzombies.anvil.no_broken"), 18, 34, DIM);
            return;
        }
        AnvilRecipe recipe = repairRecipe(broken);
        item(gui, broken, 21, 49, 3);
        item(gui, recipe.fragmentIcon(0), 87, 61, 1);
        item(gui, BrokenWeapon.repaired(broken), 159, 49, 3);
        count(gui, recipe.fragmentsIn(bag()), BrokenWeapon.FRAGMENTS, 82, 86);
    }

    private void tooltips(GuiGraphics gui, int mouseX, int mouseY) {
        ItemStack gear = gear();
        switch (tab) {
            case SCROLL -> {
                for (Engraving kind : Engraving.TRADED) if (isOver(mouseX, mouseY, choice(kind))) gui.renderTooltip(font, scroll(kind), mouseX, mouseY);
                if (isOver(mouseX, mouseY, new Area(148, 54, 70, 70))) gui.renderTooltip(font, scroll(wanted), mouseX, mouseY);
                if (isOver(mouseX, mouseY, new Area(18, 46, 38, 38))) gui.renderTooltip(font, new ItemStack(ScrollItems.ASH.get()), mouseX, mouseY);
            }
            case CRAFT -> {
                for (AnvilRecipe recipe : AnvilRecipe.values()) if (isOver(mouseX, mouseY, choice(recipe))) gui.renderTooltip(font, recipe.result(), mouseX, mouseY);
                if (isOver(mouseX, mouseY, new Area(148, 54, 70, 70))) gui.renderTooltip(font, chosen.result(), mouseX, mouseY);
                if (isOver(mouseX, mouseY, new Area(18, 94, 38, 38))) gui.renderTooltip(font, new ItemStack(MythItems.ESSENCE.get()), mouseX, mouseY);
                if (!isOver(mouseX, mouseY, new Area(18, 46, 38, 38))) return;
                if (chosen.isMixed()) gui.renderComponentTooltip(font, List.of(Component.translatable("levelzombies.anvil.any_fragment"),
                        Component.translatable("levelzombies.anvil.any_fragment.hint").withStyle(ChatFormatting.GRAY)), mouseX, mouseY);
                else gui.renderTooltip(font, craftFragment(), mouseX, mouseY);
            }
            case STAR -> {
                pickTooltip(gui, gear, STAR_GEAR, mouseX, mouseY);
                if (isOver(mouseX, mouseY, CHARM)) gui.renderComponentTooltip(font, List.of(Component.translatable("item.levelzombies.hephaestus_charm"),
                        Component.translatable("item.levelzombies.hephaestus_charm.hint").withStyle(ChatFormatting.GRAY),
                        Component.translatable("levelzombies.anvil.charm_how").withStyle(ChatFormatting.GREEN)), mouseX, mouseY);
                if (isOver(mouseX, mouseY, new Area(106, 152, 36, 13))) gui.renderTooltip(font, Component.translatable("levelzombies.anvil.sure"), mouseX, mouseY);
            }
            case RUNE -> {
                pickTooltip(gui, gear, RUNE_GEAR, mouseX, mouseY);
                List<Rune> runes = Rune.all(gear);
                for (int i = 0; i < runes.size(); i++) if (isOver(mouseX, mouseY, lineArea(i))) gui.renderComponentTooltip(font, runes.get(i).lines(), mouseX, mouseY);
                if (isOver(mouseX, mouseY, ERASE_BUTTON)) gui.renderTooltip(font, Component.translatable("levelzombies.anvil.erase_hint"), mouseX, mouseY);
                if (isOver(mouseX, mouseY, RESTORE_BUTTON)) gui.renderTooltip(font, Component.translatable("levelzombies.anvil.restore_hint", Carving.CUBES), mouseX, mouseY);
            }
            case POTENTIAL -> pickTooltip(gui, gear, CUBE_GEAR, mouseX, mouseY);
            case REPAIR -> pickTooltip(gui, gear, BROKEN, mouseX, mouseY);
            case DAWN -> {
                pickTooltip(gui, gear, RELIC, mouseX, mouseY);
                if (isOver(mouseX, mouseY, new Area(18, 122, 22, 22))) gui.renderTooltip(font, new ItemStack(Rewards.SHARD.get()), mouseX, mouseY);
                if (isOver(mouseX, mouseY, CRUSH_BUTTON)) gui.renderComponentTooltip(font, List.of(Component.translatable("levelzombies.anvil.dawn_crush.hint1", Powers.BROKEN),
                        Component.translatable("levelzombies.anvil.dawn_crush.hint2").withStyle(ChatFormatting.GRAY)), mouseX, mouseY);
            }
        }
    }

    private void pickTooltip(GuiGraphics gui, ItemStack gear, Area area, int mouseX, int mouseY) {
        if (gear.isEmpty() || !isOver(mouseX, mouseY, area)) return;
        List<Component> lines = getTooltipFromItem(minecraft, gear);
        lines.add(Component.translatable("levelzombies.anvil.pick").withStyle(ChatFormatting.GREEN));
        gui.renderComponentTooltip(font, lines, mouseX, mouseY);
    }

    /** 섞어 쓰는 조각은 1초마다 다른 것을 보여 준다. */
    private ItemStack craftFragment() {
        return chosen.fragmentIcon((int) (minecraft.level.getGameTime() / 20));
    }

    private static Area choice(AnvilRecipe recipe) {
        return new Area(18 + recipe.ordinal() % 4 * 22, 135 + recipe.ordinal() / 4 * 21, 20, 20);
    }

    private void nothing(GuiGraphics gui, String key) {
        fitted(gui, Component.translatable(key), 104, 64, 130, DIM);
    }

    private int isEnough(int have, int need) {
        return have >= need || minecraft.player.isCreative() ? ENOUGH : SHORT;
    }

    private void button(GuiGraphics gui, Area area, String key) {
        button(gui, area, key, isReady());
    }

    private void button(GuiGraphics gui, Area area, String key, boolean ready) {
        if (!ready) box(gui, area.x + 1, area.y + 1, area.wide - 2, area.high - 2, 0x90101010);
        middle(gui, Component.translatable(key), area.x + area.wide / 2, area.y + 7, ready ? 0xFFFFFF : 0x9A92A8);
    }

    private void item(GuiGraphics gui, ItemStack stack, int x, int y, int scale) {
        gui.pose().pushPose();
        gui.pose().translate(left + x, top + y, 0);
        gui.pose().scale(scale, scale, 1);
        gui.renderFakeItem(stack, 0, 0);
        gui.pose().popPose();
    }

    private void sprite(GuiGraphics gui, String name, int x, int y, int wide, int high) {
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.enableBlend();
        gui.blit(LevelZombies.id("textures/fx/" + name + ".png"), left + x, top + y, 0, 0, wide, high, wide, high);
    }

    private void count(GuiGraphics gui, int have, int need, int x, int y) {
        gui.drawString(font, Math.min(have, 999) + "/" + need, left + x, top + y, isEnough(have, need));
    }

    private void write(GuiGraphics gui, Component text, int x, int y, int color) {
        gui.drawString(font, text, left + x, top + y, color);
    }

    private void middle(GuiGraphics gui, Component text, int x, int y, int color) {
        Draw.text(gui, font, text, left + x - font.width(text) / 2F, top + y, color);
    }

    /** 칸보다 길면 줄여서 쓴다. */
    private void fitted(GuiGraphics gui, Component text, int x, int y, int wide, int color) {
        float scale = Math.min(1, wide / (float) font.width(text));
        gui.pose().pushPose();
        gui.pose().translate(left + x, top + y + 4 * (1 - scale), 0);
        gui.pose().scale(scale, scale, 1);
        gui.drawString(font, text, 0, 0, color);
        gui.pose().popPose();
    }

    private void box(GuiGraphics gui, int x, int y, int wide, int high, int color) {
        if (wide > 0) gui.fill(left + x, top + y, left + x + wide, top + y + high, color);
    }

    private void outline(GuiGraphics gui, Area area, int color) {
        box(gui, area.x, area.y, area.wide, 1, color);
        box(gui, area.x, area.y + area.high - 1, area.wide, 1, color);
        box(gui, area.x, area.y, 1, area.high, color);
        box(gui, area.x + area.wide - 1, area.y, 1, area.high, color);
    }

    // ---- 누르기 ----

    private static Area tabArea(Tab tab) {
        int count = Tab.values().length, from = Math.round(tab.ordinal() * WIDTH / (float) count);
        return new Area(from, 0, Math.round((tab.ordinal() + 1) * WIDTH / (float) count) - from, TAB_HEIGHT);
    }

    private boolean isOver(double mouseX, double mouseY, Area area) {
        return mouseX >= left + area.x && mouseX < left + area.x + area.wide && mouseY >= top + area.y && mouseY < top + area.y + area.high;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (Tab one : Tab.values()) {
            if (!isOver(mouseX, mouseY, tabArea(one))) continue;
            tab = one;
            line = -1;
            pick(false);
            click();
            return true;
        }
        if (tab == Tab.DAWN) {
            MythAction.Kind kind = isOver(mouseX, mouseY, SHARD_BUTTON) && canUpgrade(true) ? MythAction.Kind.DAWN_SHARDS
                    : isOver(mouseX, mouseY, EMERALD_BUTTON) && canUpgrade(false) ? MythAction.Kind.DAWN_EMERALDS : isOver(mouseX, mouseY, CRUSH_BUTTON) && canCrush() ? MythAction.Kind.DAWN_CRUSH : null;
            if (kind != null) {
                click();
                Network.act(new MythAction(kind, pos, slot));
                if (kind == MythAction.Kind.DAWN_CRUSH) return true;
                onClose();
                MythView.waitFor(pos, tab.ordinal(), slot);
                return true;
            }
        }
        if (tab == Tab.STAR && isOver(mouseX, mouseY, CHARM)) {
            GodsAnvilEntity anvil = anvil();
            boolean has = AnvilRecipe.count(bag(), stack -> stack.is(MythItems.CHARM.get())) > 0;
            if (anvil == null || !has && anvil.charms() == 0) return true;
            click();
            Network.act(new MythAction(has && button == 0 ? MythAction.Kind.CHARM_PUT : MythAction.Kind.CHARM_TAKE, pos, 0));
            return true;
        }
        if (tab == Tab.RUNE) {
            for (int i = 0; i < Rune.all(gear()).size(); i++) {
                if (!isOver(mouseX, mouseY, lineArea(i))) continue;
                line = line == i ? -1 : i;
                click();
                return true;
            }
            boolean erase = isOver(mouseX, mouseY, ERASE_BUTTON) && canErase();
            if (erase || isOver(mouseX, mouseY, RESTORE_BUTTON) && canRestore()) {
                click();
                Network.act(new MythAction(erase ? MythAction.Kind.ERASE : MythAction.Kind.RESTORE, pos, erase ? slot * 16 + line : slot));
                line = -1;
                return true;
            }
        }
        Area start = switch (tab) {
            case CRAFT -> CRAFT_BUTTON;
            case SCROLL -> SCROLL_BUTTON;
            case STAR -> STAR_BUTTON;
            case POTENTIAL -> CUBE_BUTTON;
            case REPAIR -> REPAIR_BUTTON;
            case DAWN, RUNE -> null;
        };
        if (start != null && isOver(mouseX, mouseY, start) && isReady()) {
            click();
            begin();
            return true;
        }
        if (tab == Tab.CRAFT) {
            for (AnvilRecipe recipe : AnvilRecipe.values()) {
                if (!isOver(mouseX, mouseY, choice(recipe))) continue;
                chosen = recipe;
                click();
                return true;
            }
        } else if (tab == Tab.SCROLL) {
            for (Engraving kind : Engraving.TRADED) {
                if (!isOver(mouseX, mouseY, choice(kind))) continue;
                wanted = kind;
                click();
                return true;
            }
        } else if (isOver(mouseX, mouseY, tab == Tab.DAWN ? RELIC : tab == Tab.RUNE ? RUNE_GEAR : tab == Tab.STAR ? STAR_GEAR : tab == Tab.POTENTIAL ? CUBE_GEAR : BROKEN)) {
            pick(true);
            line = -1;
            click();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** 망치질을 볼 수 있게 창을 닫는다. */
    private void begin() {
        MythAction.Kind kind = switch (tab) {
            case CRAFT -> MythAction.Kind.CRAFT;
            case STAR -> MythAction.Kind.STAR;
            case POTENTIAL -> MythAction.Kind.CUBE;
            case REPAIR -> MythAction.Kind.REPAIR;
            case DAWN -> MythAction.Kind.DAWN_SHARDS;
            case SCROLL -> MythAction.Kind.SCROLL;
            case RUNE -> throw new IllegalStateException();
        };
        Network.act(new MythAction(kind, pos, tab == Tab.CRAFT ? chosen.ordinal() : tab == Tab.SCROLL ? Engraving.TRADED.indexOf(wanted) : slot));
        onClose();
        // 별과 잠재능력은 이어서 여러 번 하므로 끝나면 다시 연다.
        if (tab == Tab.STAR || tab == Tab.POTENTIAL) MythView.waitFor(pos, tab.ordinal(), slot);
    }

    private void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
    }
}
