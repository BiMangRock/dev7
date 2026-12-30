package levelzombies.child;

import levelzombies.ModSounds;
import levelzombies.scroll.ScrollItem;
import levelzombies.scroll.ScrollItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** 아이에게 무언가를 주는 일: 먹이, 보스 주문서, 기억의 주문서, 용서의 꽃, 남겨진 꽃 */
final class Care {
    /** 물려주는 몫 */
    private static final double INHERITED = 0.1;

    private Care() {
    }

    static boolean takes(ItemStack stack) {
        return Form.fedBy(stack) != null || stack.getItem() instanceof ScrollItem || stack.is(ChildItems.SCROLL_MEMORY.get()) || stack.is(ScrollItems.MERCY_FLOWER.get()) || stack.is(ChildItems.FLOWER_LEFT.get());
    }

    static void give(Player player, Child child, ItemStack stack) {
        ChildData data = child.data();
        if (data == null || child.isBusy()) return;
        boolean taken;
        if (stack.getItem() instanceof ScrollItem scroll) taken = teach(player, child, data, scroll);
        else if (stack.is(ChildItems.SCROLL_MEMORY.get())) taken = widen(player, child, data, stack);
        else if (stack.is(ScrollItems.MERCY_FLOWER.get())) taken = pardon(player, child, data);
        else if (stack.is(ChildItems.FLOWER_LEFT.get())) taken = remember(player, child, data, stack);
        else taken = feed(player, child, data, Form.fedBy(stack));
        if (!taken) return;
        if (!player.getAbilities().instabuild) stack.shrink(1);
        Children.save(player);
    }

    private static boolean refuse(Player player, String why, Object... values) {
        if (player instanceof ServerPlayer server && server.connection != null) server.displayClientMessage(new TranslatableComponent("levelzombies.child." + why, values), true);
        return false;
    }

    // ---- 먹이 ----

    static long day(Player player) {
        return Math.floorDiv(player.level.getDayTime(), 24000L);
    }

    private static boolean feed(Player player, Child child, ChildData data, Form food) {
        if (food == null) return false;
        if (!data.canEat(day(player))) return refuse(player, "full", child.getDisplayName());
        boolean changed = data.eat(food, day(player));
        data.fedAt = player.level.getGameTime();
        child.heal(child.getMaxHealth() * 0.25F);
        child.play(Act.EAT, player.position());
        ChildCue.FED.show(child, player.position());
        child.say(ModSounds.CHLORIS_FLOWERS, 1.6F);
        if (changed) child.after(1.2, () -> {
            child.refresh(false);
            if (!data.age().isAtLeast(Age.CHILD)) return;
            ChildCue.CHANGED.show(child);
            child.say(ModSounds.CHLORIS_BLOOM, 1.4F);
            if (data.age() == Age.ADULT) for (int i = 0; i <= data.rank(); i++) data.place(Act.values()[Act.ATTACK.ordinal() + i]);
            Child.tell(player, new TranslatableComponent("levelzombies.child.changed", child.getDisplayName(), data.form().title()));
        });
        return true;
    }

    // ---- 가르치기 ----

    /** 무기에 새기는 것과 달리 실패하지 않는다. */
    private static boolean teach(Player player, Child child, ChildData data, ScrollItem scroll) {
        if (data.age() != Age.ADULT) return refuse(player, "too_young");
        Act act = Act.taughtBy(scroll.rune.kind());
        return raise(player, child, data, act) || refuse(player, "mastered", act.title(data.form()));
    }

    /** 처음이면 배우고, 아는 것이면 한 단계 올린다. */
    static boolean raise(Player player, Child child, ChildData data, Act act) {
        boolean known = data.knows(act);
        if (known && data.level(act) >= ChildData.TOP_LEVEL) return false;
        data.levels.put(act, known ? data.level(act) + 1 : 0);
        if (!known) data.learn(act);
        child.play(Act.READ, player.position());
        ChildCue.LEARNED.show(child, act, java.util.List.of(), player.position());
        child.say(ModSounds.EVOLVE, 1.6F);
        boolean placed = data.slots.contains(act);
        Child.tell(player, new TranslatableComponent(known ? "levelzombies.child.raised" : placed ? "levelzombies.child.learned" : "levelzombies.child.noted", child.getDisplayName(), act.title(data.form()), data.level(act)));
        if (data.level(act) >= ChildData.TOP_LEVEL && data.path(act) == 0) Child.tell(player, new TranslatableComponent("levelzombies.child.choose", act.title(data.form())));
        Secrets.check(player, child, data);
        return true;
    }

    /** 주인이 하는 것을 곁에서 보았다. 100번마다 배우거나 한 단계 오른다. */
    static void show(Player player, Act act) {
        Child child = Children.of(player);
        ChildData data = Children.data(player);
        if (child == null || data.age() != Age.ADULT || child.isWaiting() || child.distanceToSqr(player) > 256 || data.level(act) >= ChildData.TOP_LEVEL) return;
        int seen = act == Act.ARROW ? ++data.bows : ++data.shields;
        if (seen < ChildData.SHOWN) return;
        if (act == Act.ARROW) data.bows = 0;
        else data.shields = 0;
        raise(player, child, data, act);
        Children.save(player);
    }

    // ---- 특별한 것 ----

    private static boolean widen(Player player, Child child, ChildData data, ItemStack stack) {
        int room = roomOf(stack);
        if (data.room >= ChildData.MOST_ROOM) return refuse(player, "room_most");
        if (room != 0 && room != data.room + 1) return refuse(player, "room_order", room);
        data.room++;
        child.play(Act.READ, player.position());
        ChildCue.ROOM.show(child, player.position());
        child.say(ModSounds.EVOLVE, 1.5F);
        for (Act act : Act.SLOTTED) if (data.knows(act)) data.place(act);
        Child.tell(player, new TranslatableComponent("levelzombies.child.room", child.getDisplayName(), data.room));
        return true;
    }

    /** 그 주문서가 넓혀 주는 칸의 수. 적혀 있지 않으면 0이고, 어느 것이든 한 칸 넓힌다. */
    static int roomOf(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getInt("Room") : 0;
    }

    private static boolean pardon(Player player, Child child, ChildData data) {
        if (data.mercyGiven) return refuse(player, "mercy_once");
        data.mercy = data.mercyGiven = true;
        child.play(Act.CHEER, player.position());
        ChildCue.FED.show(child, player.position());
        child.say(ModSounds.CHLORIS_BLOOM, 1.6F);
        Child.tell(player, new TranslatableComponent("levelzombies.child.mercy", child.getDisplayName()));
        return true;
    }

    /** 바로 앞 아이의 꽃만 힘을 물려준다. 명인이었던 아이의 꽃은 그 아이를 다시 부르게 해 준다. */
    private static boolean remember(Player player, Child child, ChildData data, ItemStack stack) {
        CompoundTag tag = stack.getOrCreateTag();
        boolean last = tag.hasUUID("Child") && tag.getUUID("Child").equals(data.lastId) && data.legacy == 0, master = tag.getBoolean("Master") && !data.found.contains(Act.GHOST);
        if (!last && !master) return refuse(player, "stranger");
        if (last) data.legacy = INHERITED * tag.getDouble("Power");
        if (master) data.friend = ChildItems.formOf(stack);
        child.refresh(false);
        child.play(Act.EAT, player.position());
        ChildCue.FED.show(child, player.position());
        if (last) Child.tell(player, new TranslatableComponent("levelzombies.child.inherited", child.getDisplayName()));
        if (master) Secrets.find(player, child, data, Act.GHOST);
        return true;
    }
}
