package levelzombies.client.bounty;

import levelzombies.client.ClientZombies;
import levelzombies.data.Kind;
import levelzombies.net.ZombieSync;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;

import org.joml.Quaternionf;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;

/** 전단에 그리는 좀비의 얼굴. 세계에는 없는 몹이라 번호가 음수다. */
final class Portraits {
    private static final int FIRST_ID = -5_000;
    private static final Map<Kind, Zombie> SITTERS = new EnumMap<>(Kind.class);

    private Portraits() {
    }

    static void clear() {
        SITTERS.clear();
    }

    @Nullable
    private static Zombie sitter(Kind kind, int grade) {
        Minecraft game = Minecraft.getInstance();
        Zombie zombie = SITTERS.get(kind);
        if (zombie == null || zombie.level() != game.level) {
            if (game.level == null) return null;
            zombie = EntityType.ZOMBIE.create(game.level);
            if (zombie == null) return null;
            zombie.setId(FIRST_ID - kind.ordinal());
            if (kind.weapon() != null) zombie.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(kind.weapon()));
            SITTERS.put(kind, zombie);
        }
        ClientZombies.receive(new ZombieSync(zombie.getId(), kind, false, false, false, false, grade, 1, 1, 1, 0, true, false, Set.of(), 0, Map.of(), Set.of()));
        return zombie;
    }

    /** 네모 안에 상반신만 그린다. */
    static void draw(Ink ink, Kind kind, int grade, int x, int y, int wide, int high, float turn) {
        Zombie zombie = sitter(kind, grade);
        if (zombie == null) return;
        zombie.setYRot(180 + turn);
        zombie.yRotO = zombie.yBodyRot = zombie.yBodyRotO = zombie.yHeadRot = zombie.yHeadRotO = 180 + turn;
        ink.clip(x, y, wide, high);
        paint(ink, zombie, x + wide / 2, y + (int) (high * 1.75F), high * 0.8F);
        ink.noClip();
    }

    private static void paint(Ink ink, Zombie zombie, int x, int y, float size) {
        Quaternionf tilt = new Quaternionf().rotateX((float) Math.toRadians(-8));
        Quaternionf flip = new Quaternionf().rotateZ((float) Math.PI).mul(tilt);
        InventoryScreen.renderEntityInInventory(ink.gui(), x, y, Math.round(size), flip, tilt.conjugate(new Quaternionf()), zombie);
    }
}
