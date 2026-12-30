package levelzombies.child;

import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** 아기 클로리스의 장면. 어떤 아이인지는 수 하나에 담아 보낸다({@link Look}). */
public enum ChildCue {
    /** 기술 하나를 처음부터 끝까지 */
    ACT,
    BORN, FED, GROWN, CHANGED, RANKED, LEARNED, ROOM, SECRET,
    /** 배운 기술과 상관없이 그때그때 나오는 것 */
    BLOCKED, FLARE, FLAME_BLOOM, MERCY, LEAVING, FAREWELL;

    /** 장면이 알아야 하는 아이의 겉모습 */
    public record Look(Form form, Age age, boolean fire, int rank, int level, int path, Act act) {
        int code() {
            return form.ordinal() + 8 * (age.ordinal() + 8 * ((fire ? 1 : 0) + 2 * (rank + 4 * (level + 4 * (path + 4 * act.ordinal())))));
        }

        public static Look of(double value) {
            int code = (int) value;
            return new Look(Form.of(code & 7), Age.values()[Math.min(4, code >> 3 & 7)], (code >> 6 & 1) > 0, code >> 7 & 3, code >> 9 & 3, code >> 11 & 3, Act.of(code >> 13));
        }
    }

    public static ChildCue of(float number) {
        return values()[(int) number];
    }

    void show(Child child) {
        show(child, Act.NONE, List.of(), child.position().add(Vec3.directionFromRotation(0, child.yBodyRot)));
    }

    void show(Child child, Vec3 toward) {
        show(child, Act.NONE, List.of(), toward);
    }

    /** places의 첫 자리는 주인의 번호, 그 뒤는 상대마다 번호와 자리 */
    void show(Child child, Act act, List<? extends LivingEntity> foes, Vec3 toward) {
        List<Vec3> places = new ArrayList<>();
        Player owner = child.owner();
        places.add(new Vec3(owner == null ? -1 : owner.getId(), 0, 0));
        places.add(owner == null ? child.position() : owner.position());
        for (LivingEntity foe : foes) {
            places.add(new Vec3(foe.getId(), 0, 0));
            places.add(foe.position());
        }
        Stage.showFrom(Scene.CHILD, child, child.position(), toward, child.look(act).code(), ordinal(), places);
    }

    /** 적이나 땅의 한 자리에서 벌어지는 장면 */
    void showAt(Child child, Entity where) {
        Stage.showAt(Scene.CHILD, where, where.position().add(0, where.getBbHeight() / 2, 0), child.look(Act.NONE).code(), ordinal());
    }
}
