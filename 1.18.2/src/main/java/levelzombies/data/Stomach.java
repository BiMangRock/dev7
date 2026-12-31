package levelzombies.data;

import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** [흡수]로 삼킨 플레이어들. 복사한 힘은 남고, 빼앗은 것은 좀비가 죽으면 모두 나온다. */
public final class Stomach {
    /** robbed면 빼앗은 것이 아직 뱃속에 있다. */
    public record Victim(String name, double health, double attack, double armor, boolean robbed) {
    }

    private final Map<UUID, Victim> victims = new LinkedHashMap<>();
    private final List<ItemStack> items = new ArrayList<>();
    private int experience;
    private String last = "";
    /** 마지막으로 딛고 선 땅. 공허에 떨어져 죽으면 여기에 토한다. */
    @Nullable
    private GlobalPos ground;

    /** 같은 사람을 또 삼키면 더 높은 값만 남는다. */
    public void swallow(UUID id, Victim one) {
        victims.merge(id, one, (old, now) -> new Victim(now.name, Math.max(old.health, now.health), Math.max(old.attack, now.attack),
                Math.max(old.armor, now.armor), old.robbed || now.robbed));
        last = one.name;
    }

    public Map<UUID, Victim> victims() {
        return victims;
    }

    /** 마지막으로 삼킨 사람. 없으면 빈 글 */
    public String last() {
        return last;
    }

    public void stand(GlobalPos place) {
        ground = place;
    }

    @Nullable
    public GlobalPos ground() {
        return ground;
    }

    public double health() {
        return victims.values().stream().mapToDouble(Victim::health).sum();
    }

    public double attack() {
        return victims.values().stream().mapToDouble(Victim::attack).sum();
    }

    public double armor() {
        return victims.values().stream().mapToDouble(Victim::armor).sum();
    }

    public void keep(ItemStack stack) {
        items.add(stack);
    }

    public void keep(int amount) {
        experience += amount;
    }

    public List<ItemStack> items() {
        return items;
    }

    public int experience() {
        return experience;
    }

    public boolean isEmpty() {
        return items.isEmpty() && experience == 0;
    }

    /** 다 토해 냈거나, 복사해서 만든 좀비라서 빼앗은 것이 없다. */
    public void empty() {
        items.clear();
        experience = 0;
        victims.replaceAll((id, victim) -> new Victim(victim.name, victim.health, victim.attack, victim.armor, false));
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        ListTag people = new ListTag();
        victims.forEach((id, victim) -> {
            CompoundTag one = new CompoundTag();
            one.putUUID("Id", id);
            one.putString("Name", victim.name);
            one.putDouble("Health", victim.health);
            one.putDouble("Attack", victim.attack);
            one.putDouble("Armor", victim.armor);
            one.putBoolean("Robbed", victim.robbed);
            people.add(one);
        });
        ListTag stacks = new ListTag();
        items.forEach(stack -> stacks.add(stack.save(new CompoundTag())));
        tag.put("Victims", people);
        tag.put("Items", stacks);
        tag.putInt("Experience", experience);
        tag.putString("Last", last);
        if (ground != null) GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, ground).result().ifPresent(place -> tag.put("Ground", place));
        return tag;
    }

    void load(CompoundTag tag) {
        victims.clear();
        items.clear();
        for (Tag element : tag.getList("Victims", Tag.TAG_COMPOUND)) {
            CompoundTag one = (CompoundTag) element;
            victims.put(one.getUUID("Id"), new Victim(one.getString("Name"), one.getDouble("Health"), one.getDouble("Attack"), one.getDouble("Armor"), one.getBoolean("Robbed")));
        }
        for (Tag element : tag.getList("Items", Tag.TAG_COMPOUND)) {
            ItemStack stack = ItemStack.of((CompoundTag) element);
            if (!stack.isEmpty()) items.add(stack);
        }
        experience = tag.getInt("Experience");
        last = tag.getString("Last");
        ground = tag.contains("Ground") ? GlobalPos.CODEC.parse(NbtOps.INSTANCE, tag.get("Ground")).result().orElse(null) : null;
    }
}
