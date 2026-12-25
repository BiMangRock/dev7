package levelzombies.client.mob;

import levelzombies.mob.GardenStatue;
import levelzombies.mob.GardenStatue.State;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

import java.util.EnumMap;
import java.util.Map;

class GardenStatueRenderer extends FineRenderer<GardenStatue> {
    /** 풀려날 때 돌이 모두 벗겨지는 순간. 이때 먼지가 난다. */
    private static final int BARE_AT = 10;
    /** 깰 수 없는 석상은 속까지 돌이라서 조금 더 어둡다. */
    private static final float SOLID_SHADE = 0.68F;

    private final Map<GardenStatue.Person, BoneModel> people = new EnumMap<>(GardenStatue.Person.class);
    private final BoneModel relic;

    GardenStatueRenderer(EntityRendererProvider.Context context) {
        super(context, 0.5F);
        for (GardenStatue.Person person : GardenStatue.Person.values()) people.put(person, new BoneModel(context.getResourceManager(), "statue_" + person.id));
        relic = new BoneModel(context.getResourceManager(), "relic");
    }

    @Override
    BoneModel model(GardenStatue statue) {
        return statue.state() == State.RELIC ? relic : people.get(statue.person());
    }

    @Override
    String texture(GardenStatue statue) {
        State state = statue.state();
        String name = "statue_" + statue.person().id;
        if (state == State.RELIC) return "relic";
        if (state == State.TALKING || state == State.FREED || state == State.FREEING && statue.tickCount - statue.stateStart() >= BARE_AT) return name;
        int hits = Math.min(statue.hits(), GardenStatue.HITS_NEEDED - 1);
        if (hits == 0) return name + "_stone";
        // 살아 있으면 돌이 벗겨지며 색이 드러나고, 너무 오래되었으면 금만 깊어진다.
        boolean peels = statue.fate() == GardenStatue.Fate.ALIVE || statue.person() == GardenStatue.Person.GROOM;
        return name + (peels ? "_chip" : "_crack") + hits;
    }

    @Override
    String glow(GardenStatue statue) {
        return statue.state() == State.RELIC ? "relic_glow" : null;
    }

    @Override
    float shade(GardenStatue statue) {
        return statue.fate() == GardenStatue.Fate.SOLID ? SOLID_SHADE : 1;
    }

    @Override
    void animate(GardenStatue statue, BoneModel bones, float walk, float walkAmount, float age, float partial, float headYaw, float headPitch) {
        float time = (statue.tickCount - statue.stateStart() + partial) / 20;
        switch (statue.state()) {
            case STANDING -> bones.play("statue", 0, false, 1);
            case FREEING -> bones.play("free", time, false, 1);
            case TALKING -> bones.play("talk", time, false, 1);
            // 이야기를 마친 자세로 서 있는다.
            case FREED -> bones.play("free", bones.length("free"), false, 1);
            case CRUMBLING -> bones.play("crumble", time, false, 1);
            case RELIC -> bones.play("idle", age / 20, true, 1);
        }
    }
}
