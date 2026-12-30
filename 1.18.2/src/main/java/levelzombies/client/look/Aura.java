package levelzombies.client.look;

import com.mojang.blaze3d.vertex.VertexConsumer;
import levelzombies.ability.MythicAbilities;
import levelzombies.client.fx.EffectScreen;
import levelzombies.client.fx.Sprite;
import levelzombies.net.State;
import levelzombies.net.ZombieSync;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

import java.util.EnumSet;
import java.util.Set;

/** 몸을 감싸고 흐르는 무늬. 크리퍼가 충전됐을 때와 같은 방식으로 그린다. */
enum Aura {
    RAGE("aura_rage", 0.55F, 0.25, 0.6),
    SHIELD("aura_shield", 0.35F, 0.25, 0.6),
    OVERHEAL("aura_overheal", 0.35F, 0.25, 0.6),
    INVULNERABLE("aura_invuln", 0.8F, 0.25, 0.6),
    /** 5등급 장비의 마법부여 */
    ENCHANT("aura_enchant", 0.5F, 0.25, 0.6),
    /** [제우스의 힘] */
    BOLT("aura_bolt", 0.9F, 1.7, 2.3);

    private final Sprite sprite;
    private final float brightness;
    /** 1초에 무늬가 옆과 위로 흐르는 양 */
    private final double side;
    private final double up;

    Aura(String sprite, float brightness, double side, double up) {
        this.sprite = Sprite.of(sprite);
        this.brightness = brightness;
        this.side = side;
        this.up = up;
    }

    static Set<Aura> of(ZombieSync info) {
        Set<Aura> auras = EnumSet.noneOf(Aura.class);
        for (State state : info.states()) if (state != State.FLYING) auras.add(valueOf(state.name()));
        if (info.abilities().containsKey(MythicAbilities.ZEUS)) auras.add(BOLT);
        return auras;
    }

    VertexConsumer buffer(MultiBufferSource buffers) {
        double now = EffectScreen.now();
        return buffers.getBuffer(RenderType.energySwirl(sprite.texture(), (float) (now * side % 1), (float) (now * up % 1)));
    }

    float brightness() {
        return brightness * (float) (0.85 + 0.15 * Math.sin(EffectScreen.now() * 7));
    }
}
