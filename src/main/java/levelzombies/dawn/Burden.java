package levelzombies.dawn;

import levelzombies.net.Network;
import levelzombies.net.Vision;
import levelzombies.net.Vision.Kind;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** 몸에 지워지는 짐. 플레이어는 화면 쪽에서 스스로 느려지고, 몹은 느려지는 효과를 받는다. */
final class Burden {
    private static final double HEAVY = 0.35;
    private static final double LIGHT = 0.72;
    private static final int ROOTED = 9;

    private Burden() {
    }

    /** 걸음이 pace배로 느려지고 뛰거나 달리지 못한다. */
    static void weigh(LivingEntity victim, double pace, int ticks) {
        if (victim instanceof ServerPlayer player) Network.vision(player, new Vision(Kind.WEIGHED, -1, player.getId(), player.position(), ticks, List.of(new Vec3(pace, 0, 0))));
        else victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, (int) Math.round((1 - pace) / 0.15) - 1, false, false));
    }

    /** ticks가 0이면 풀어 준다. */
    static void bind(LivingEntity victim, int ticks) {
        if (victim instanceof ServerPlayer player) Network.vision(player, new Vision(Kind.BOUND, -1, player.getId(), player.position(), ticks, List.of()));
        else if (ticks > 0) victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, ROOTED, false, false));
        else victim.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
    }

    /** 장비가 좋을수록 느리다. 맨몸이면 0.72배, 네더라이트로 감싸면 0.35배 가까이로 걷는다. */
    static double pace(LivingEntity victim) {
        double gear = (victim.getAttributeValue(Attributes.ARMOR) + victim.getAttributeValue(Attributes.ARMOR_TOUGHNESS)) / 32;
        for (ItemStack stack : victim.getAllSlots()) if (stack.isEnchanted()) gear += 0.05;
        return LIGHT - (LIGHT - HEAVY) * Math.min(1, gear);
    }

    static boolean holdsTotem(LivingEntity victim) {
        return victim.getMainHandItem().is(Items.TOTEM_OF_UNDYING) || victim.getOffhandItem().is(Items.TOTEM_OF_UNDYING);
    }
}
