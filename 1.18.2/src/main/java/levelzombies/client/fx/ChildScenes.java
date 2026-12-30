package levelzombies.client.fx;

import levelzombies.child.ChildCue;
import levelzombies.net.Show;
import net.minecraft.world.entity.Entity;

import javax.annotation.Nullable;

/** 아기 클로리스의 장면을 고른다. 그리는 것은 저마다의 이펙트가 한다. */
final class ChildScenes {
    private ChildScenes() {
    }

    static void fill(SceneView view, Show show, @Nullable Entity source) {
        ChildCue cue = ChildCue.of(show.number());
        ChildStage stage = new ChildStage(view, show, source);
        view.add(cue != ChildCue.ACT ? new ChildMoods(stage, cue) : switch (stage.act().group) {
            case YOUNG -> new ChildYoung(stage);
            case LEARNED -> new ChildMoves(stage);
            case FIRE -> new ChildFlames(stage);
            case HIDDEN -> new ChildSecrets(stage);
            default -> new ChildArts(stage);
        });
        if (cue != ChildCue.ACT) view.weigh(SceneView.Weight.DECOR);
    }
}
