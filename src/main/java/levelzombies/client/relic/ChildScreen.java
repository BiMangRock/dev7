package levelzombies.client.relic;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.LevelZombies;
import levelzombies.child.Act;
import levelzombies.child.Age;
import levelzombies.child.Child;
import levelzombies.child.ChildData;
import levelzombies.child.Form;
import levelzombies.net.ChildAction;
import levelzombies.net.ChildSheet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;

import java.util.List;
import java.util.stream.Stream;
import javax.annotation.Nullable;

/** 아이의 기술 수첩: 얼마나 자랐는지, 무엇을 할 줄 아는지, 어느 기술을 쓸지 */
public final class ChildScreen extends RelicScreen {
    private static final int WIDE = 330, HIGH = 222;
    private static final int SIDE = 120, STEP = 25, CELL = 23;
    private static final int SLOTS_Y = 34, OWN_Y = 73, LEARNED_Y = 98, SECRET_Y = 135;
    private static final Area PICTURE = new Area(8, 24, 104, 70);
    private static final Area WAIT = new Area(8, 196, 104, 18);
    private static final Area NOTE = new Area(SIDE, 164, 202, 50);
    private static final Area ACTION = new Area(SIDE + 118, 194, 80, 16);
    private static final int PATHS = 3;
    private static final int GREEN = 0xFF8AEA3A, PINK = 0xFFF8687C;

    private static final List<Act> OWN = List.of(Act.HOP, Act.THROW, Act.TRICK, Act.ATTACK, Act.SKILLED, Act.EXPERT, Act.MASTER, Act.EMBER);

    private ChildData data;
    private int mealsLeft;
    /** 히든 기술을 다시 쓸 수 있을 때까지 남은 틱과, 그것을 받은 때 */
    private long secretLeft;
    private long readAt;
    private Act chosen = Act.HOP;

    private ChildScreen(ChildSheet sheet) {
        super(new TranslatableComponent("levelzombies.child.sheet"), WIDE, HIGH);
        read(sheet);
        List<Act> used = data.used();
        chosen = data.undecided() != null ? data.undecided() : used.isEmpty() ? OWN.stream().filter(data::canDo).reduce(Act.HOP, (a, b) -> b) : used.get(0);
    }

    public static void receive(ChildSheet sheet) {
        Minecraft game = Minecraft.getInstance();
        if (game.player == null) return;
        if (sheet.open()) game.setScreen(new ChildScreen(sheet));
        else if (game.screen instanceof ChildScreen screen) screen.read(sheet);
    }

    private void read(ChildSheet sheet) {
        data = ChildData.of(sheet.data());
        mealsLeft = sheet.data().getInt("MealsLeft");
        secretLeft = sheet.data().getLong("SecretLeft");
        readAt = Minecraft.getInstance().level.getGameTime();
    }

    @Nullable
    private Child child() {
        for (Entity entity : minecraft.level.entitiesForRendering()) if (entity instanceof Child child && !child.isGhost() && child.isOwnedBy(minecraft.player)) return child;
        return null;
    }

    // ---- 자리 ----

    private static Area cell(int index, int y) {
        return new Area(SIDE + index * STEP, y, CELL, CELL);
    }

    /** 그 자리에 놓인 기술 */
    @Nullable
    private Act under(double mouseX, double mouseY) {
        List<Act> used = data.used();
        for (int i = 0; i < used.size(); i++) if (isOver(mouseX, mouseY, cell(i, SLOTS_Y))) return used.get(i);
        for (int i = 0; i < OWN.size(); i++) if ((OWN.get(i) != Act.EMBER || data.isFire()) && isOver(mouseX, mouseY, cell(i, OWN_Y))) return OWN.get(i);
        for (int i = 0; i < Act.LEARNED.size(); i++) if (isOver(mouseX, mouseY, cell(i, LEARNED_Y))) return Act.LEARNED.get(i);
        for (int i = 0; i < Act.HIDDEN.size(); i++) if (isOver(mouseX, mouseY, cell(i, SECRET_Y))) return Act.HIDDEN.get(i);
        return null;
    }

    private static Area path(int index) {
        return new Area(SIDE + 4 + index * 66, 194, 62, 16);
    }

    private boolean isChoosingPath() {
        return data.level(chosen) >= ChildData.TOP_LEVEL && data.path(chosen) == 0;
    }

    // ---- 그리기 ----

    @Override
    public void render(PoseStack pose, int mouseX, int mouseY, float partial) {
        panel(pose);
        Child child = child();
        cell(pose, PICTURE, 0);
        growth(pose);
        skills(pose);
        note(pose, mouseX, mouseY);
        button(pose, WAIT, new TranslatableComponent(data.isWaiting() ? "levelzombies.child.follow" : "levelzombies.child.wait"), true, mouseX, mouseY);
        if (child != null) picture(child, mouseX, mouseY);
        super.render(pose, mouseX, mouseY, partial);
        Act act = under(mouseX, mouseY);
        if (act != null) renderTooltip(pose, name(act), mouseX, mouseY);
    }

    private void picture(Child child, int mouseX, int mouseY) {
        int x = left + PICTURE.x() + PICTURE.wide() / 2, y = top + PICTURE.y() + PICTURE.high() - 6;
        int size = (int) Math.min(48, 52 / child.getBbHeight());
        InventoryScreen.renderEntityInInventory(x, y, size, x - mouseX, y - child.getEyeHeight() * size - mouseY, child);
    }

    private void growth(PoseStack pose) {
        Age age = data.age();
        Form form = data.form();
        int middle = PICTURE.x() + PICTURE.wide() / 2, wide = PICTURE.wide();
        Child child = child();
        Component kind = age.isAtLeast(Age.CHILD) ? form.title() : new TranslatableComponent(data.isFire() ? "item.levelzombies.sprout_fire" : "item.levelzombies.sprout_flower");
        fitted(pose, child != null && child.hasCustomName() ? child.getCustomName() : kind, middle, 98, wide, 0xFFE07A);
        fitted(pose, new TranslatableComponent("levelzombies.child.sheet.age", age.title(), kind), middle, 109, wide, PLAIN);
        if (age == Age.ADULT) {
            fitted(pose, new TranslatableComponent("levelzombies.child.sheet.kills", data.kills()), middle, 122, wide, PLAIN);
            double[] progress = data.progress();
            int stars = data.stars();
            Component rank = new TranslatableComponent("levelzombies.child.rank." + data.rank());
            fitted(pose, stars > 0 ? new TranslatableComponent("levelzombies.child.sheet.stars", rank, stars) : new TranslatableComponent("levelzombies.child.sheet.rank", rank), middle, 137, wide, 0xFFFFFF);
            bar(pose, 10, 149, 100, (float) (progress[0] / progress[1]), GOLD);
            fitted(pose, new TranslatableComponent("levelzombies.child.sheet.points", (int) progress[0], (int) progress[1]), middle, 156, wide, DIM);
        } else {
            int next = Age.values()[age.ordinal() + 1].kills;
            fitted(pose, new TranslatableComponent("levelzombies.child.sheet.next", Age.values()[age.ordinal() + 1].title()), middle, 124, wide, 0xFFFFFF);
            bar(pose, 10, 136, 100, (data.kills() - age.kills) / (float) (next - age.kills), GREEN);
            fitted(pose, new TranslatableComponent("levelzombies.child.sheet.zombies", data.kills(), next), middle, 143, wide, DIM);
        }
        write(pose, new TranslatableComponent("levelzombies.child.sheet.meals"), 10, 170, PLAIN);
        for (int i = 0; i < ChildData.MEALS; i++) {
            int x = 82 + i * 10, color = i < mealsLeft ? 0xFF000000 | form.color : 0xFF3E3154;
            box(pose, x + 2, 170, 3, 7, color);
            box(pose, x, 172, 7, 3, color);
            box(pose, x + 2, 172, 3, 3, i < mealsLeft ? 0xFFFFE9A0 : 0xFF5A4C74);
        }
        if (data.hasMercy()) fitted(pose, new TranslatableComponent("levelzombies.child.sheet.mercy"), middle, 183, wide, 0xFFC8D8);
    }

    private void skills(PoseStack pose) {
        List<Act> used = data.used();
        write(pose, new TranslatableComponent("levelzombies.child.sheet.slots", used.size(), data.room()), SIDE, 23, 0xFFE07A);
        Component own = new TranslatableComponent("levelzombies.child.sheet.by_itself");
        fittedRight(pose, own, SIDE + 200, 23, 118);
        for (int i = 0; i < ChildData.MOST_ROOM; i++) {
            Area area = cell(i, SLOTS_Y);
            cell(pose, area, i < used.size() ? GOLD : 0);
            if (i < used.size()) icon(pose, used.get(i), area, true);
            else if (i >= data.room()) box(pose, area.x() + 1, area.y() + 1, area.wide() - 2, area.high() - 2, 0xFF1A1226);
        }
        write(pose, new TranslatableComponent("levelzombies.child.sheet.known"), SIDE, 62, 0xFFE07A);
        for (int i = 0; i < OWN.size(); i++) if (OWN.get(i) != Act.EMBER || data.isFire()) skill(pose, OWN.get(i), cell(i, OWN_Y), data.canDo(OWN.get(i)));
        for (int i = 0; i < Act.LEARNED.size(); i++) skill(pose, Act.LEARNED.get(i), cell(i, LEARNED_Y), data.canDo(Act.LEARNED.get(i)));
        write(pose, new TranslatableComponent("levelzombies.child.sheet.hidden"), SIDE, 124, 0xFFE07A);
        for (int i = 0; i < Act.HIDDEN.size(); i++) {
            Act act = Act.HIDDEN.get(i);
            Area area = cell(i, SECRET_Y);
            if (data.canDo(act)) skill(pose, act, area, true);
            else {
                cell(pose, area, act == chosen ? 0xFFFFFFFF : 0);
                middle(pose, new TextComponent("?"), area.x() + CELL / 2 + 1, area.y() + 8, 0xB48CF0);
            }
        }
    }

    private void skill(PoseStack pose, Act act, Area area, boolean known) {
        boolean used = data.used().contains(act) || act == data.heldSecret();
        cell(pose, area, act == chosen ? 0xFFFFFFFF : used ? GOLD : 0);
        icon(pose, act, area, known);
        // 강화한 단계만큼 점을 찍는다.
        for (int i = 0; i < data.level(act); i++) box(pose, area.x() + 3 + i * 4, area.y() + CELL - 5, 3, 3, BRIGHT);
        for (int i = Act.ATTACK.ordinal(); known && i < act.ordinal() && act.group == Act.Group.OWN; i++) box(pose, area.x() + 3 + (i - Act.ATTACK.ordinal()) * 4, area.y() + CELL - 5, 3, 3, PINK);
    }

    private void icon(PoseStack pose, Act act, Area area, boolean known) {
        String file = act.group == Act.Group.OWN ? data.form().id() : act.id();
        RenderSystem.setShaderTexture(0, LevelZombies.id("textures/gui/child/" + file + ".png"));
        float shade = known ? 1 : 0.22F;
        RenderSystem.setShaderColor(shade, shade, shade, 1);
        RenderSystem.enableBlend();
        blit(pose, left + area.x() + 4, top + area.y() + 3, 16, 16, 0, 0, 32, 32, 32, 32);
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    private Component name(Act act) {
        return act.group == Act.Group.HIDDEN && !data.canDo(act) ? new TranslatableComponent("levelzombies.child.sheet.unknown") : act.title(data.form());
    }

    /** 고른 기술의 설명과, 그것으로 할 수 있는 일 */
    private void note(PoseStack pose, int mouseX, int mouseY) {
        cell(pose, NOTE, 0);
        boolean known = data.canDo(chosen);
        write(pose, name(chosen), SIDE + 5, 168, 0xFFE07A);
        Component state = state(known);
        if (state != null) fittedRight(pose, state, SIDE + 198, 168, 110);
        Component about = known || chosen.group != Act.Group.HIDDEN && chosen.group != Act.Group.LEARNED ? chosen.about(data.form()) : new TranslatableComponent("levelzombies.child.act." + chosen.id() + ".how");
        List<FormattedCharSequence> lines = font.split(about, 194);
        for (int i = 0; i < Math.min(2, lines.size()); i++) font.drawShadow(pose, lines.get(i), left + SIDE + 5, top + 180 + i * 10, PLAIN);
        if (isChoosingPath()) for (int i = 0; i < PATHS; i++) button(pose, path(i), pathTitle(i + 1), true, mouseX, mouseY);
        else if (action() != null) button(pose, ACTION, action(), canAct(), mouseX, mouseY);
    }

    private static Component pathTitle(int path) {
        return new TranslatableComponent("levelzombies.child.path." + path);
    }

    @Nullable
    private Component state(boolean known) {
        if (chosen.group == Act.Group.LEARNED) {
            if (known) return data.path(chosen) > 0 ? new TranslatableComponent("levelzombies.child.sheet.level_path", data.level(chosen), pathTitle(data.path(chosen))) : new TranslatableComponent("levelzombies.child.sheet.level", data.level(chosen));
            return chosen == Act.ARROW || chosen == Act.GUARD ? new TranslatableComponent("levelzombies.child.sheet.seen", data.seen(chosen), ChildData.SHOWN) : null;
        }
        if (chosen.group == Act.Group.HIDDEN) {
            if (chosen != data.heldSecret()) return null;
            long left = (secretLeft - (minecraft.level.getGameTime() - readAt) + 19) / 20;
            if (chosen == Act.PETAL) return new TranslatableComponent("levelzombies.child.sheet.daily");
            return left > 0 ? new TranslatableComponent("levelzombies.child.sheet.rests", left / 60, left % 60) : new TranslatableComponent("levelzombies.child.sheet.ready");
        }
        return known ? null : new TranslatableComponent("levelzombies.child.sheet.later." + chosen.id());
    }

    /** 고른 기술에 할 수 있는 일. 없으면 null */
    @Nullable
    private Component action() {
        if (chosen.group == Act.Group.HIDDEN) return data.canDo(chosen) ? new TranslatableComponent(chosen == data.heldSecret() ? "levelzombies.child.sheet.held" : "levelzombies.child.sheet.hold") : null;
        if (!Act.SLOTTED.contains(chosen) || data.age() != Age.ADULT || !data.canDo(chosen)) return null;
        return new TranslatableComponent(data.used().contains(chosen) ? "levelzombies.child.sheet.remove" : "levelzombies.child.sheet.put");
    }

    private boolean canAct() {
        if (chosen.group == Act.Group.HIDDEN) return chosen != data.heldSecret();
        return data.used().contains(chosen) ? data.used().size() > 1 : data.used().size() < data.room();
    }

    private void fittedRight(PoseStack pose, Component text, int right, int y, int most) {
        int wide = Math.min(most, font.width(text));
        fitted(pose, text, right - wide / 2, y, most, DIM);
    }

    // ---- 누르기 ----

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        Act act = under(mouseX, mouseY);
        if (act != null) {
            chosen = act;
            // 우클릭하면 바로 넣고 뺀다.
            if (button == 1 && !isChoosingPath() && action() != null && canAct()) act();
            click();
            return true;
        }
        if (isOver(mouseX, mouseY, WAIT)) {
            ChildAction.send(ChildAction.Kind.WAIT, Act.NONE, 0);
        } else if (isChoosingPath()) {
            int path = Stream.of(1, 2, 3).filter(i -> isOver(mouseX, mouseY, path(i - 1))).findFirst().orElse(0);
            if (path == 0) return super.mouseClicked(mouseX, mouseY, button);
            ChildAction.send(ChildAction.Kind.PATH, chosen, path);
        } else if (action() != null && canAct() && isOver(mouseX, mouseY, ACTION)) {
            act();
        } else {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        click();
        return true;
    }

    private void act() {
        ChildAction.send(chosen.group == Act.Group.HIDDEN ? ChildAction.Kind.HOLD : ChildAction.Kind.SLOT, chosen, 0);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }
}
