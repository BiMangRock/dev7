package levelzombies.reward;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import levelzombies.ModSounds;
import levelzombies.data.ZombieData;
import levelzombies.myth.Foes;
import levelzombies.net.Network;
import levelzombies.net.Vision;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.EntityDamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/** [금 간 제단의 검] 땅에 꽂고 5초를 버티면 천지개벽이 터진다. 게임 속 하루에 한 번이다. */
public final class CrackedSword extends DawnRelic {
    /** 게임 속 하루. 사람에게 저장하므로 검을 새로 얻어도 그대로다. */
    static final int REST = 24000;
    /** 끊겼을 때 다시 꽂기까지 */
    static final int BROKEN_REST = 600;
    static final int CAST = 100;
    /** 한 번에 최대 체력의 이만큼 넘게 다치면 끊긴다. */
    static final float HEAVY = 0.15F;

    CrackedSword(Properties properties) {
        super(properties);
    }

    @Override
    public List<Stat> stats(ItemStack stack, int level) {
        return List.of(new Stat("wide", "blocks", Powers.Sword.wide(level)), new Stat("cut", "percent", 100 * Powers.Sword.cut(level)), new Stat("boss", "percent", 100 * Powers.Sword.boss(level)),
                new Stat("execute", "below", 100 * Powers.Sword.execute(level)));
    }

    @Override
    public String model(ItemStack stack) {
        return "cracked_sword_" + Powers.look(level(stack));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        lines.add(rank(level(stack)).withStyle(ChatFormatting.GOLD));
    }

    /** 레벨로 즉사하는 조건을 설명하는 글 */
    public static TranslatableComponent rank(int n) {
        return n < 10 ? new TranslatableComponent("levelzombies.upgrade.rank_locked") : n == 10 ? new TranslatableComponent("levelzombies.upgrade.rank_lower") : new TranslatableComponent("levelzombies.upgrade.rank_over", n - 10);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        if (slot != EquipmentSlot.MAINHAND) return ImmutableMultimap.of();
        return ImmutableMultimap.of(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", 7, AttributeModifier.Operation.ADDITION),
                Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier", -2.6, AttributeModifier.Operation.ADDITION));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer server)) return InteractionResultHolder.consume(stack);
        if (Rest.SWORD.left(player) > 0 || !player.isOnGround() || Deeds.of(player, Rapture.class) != null) return InteractionResultHolder.fail(stack);
        Deeds.add(new Rapture(server, level(stack)));
        player.swing(hand, true);
        return InteractionResultHolder.consume(stack);
    }

    /** 천지개벽 */
    static final class Rapture extends Deed {
        private static final double DRIFT = 0.4;
        private static final double HIGH = 12;

        private final int upgrade;
        private final Vec3 place;
        private boolean broken;
        private boolean done;

        private Rapture(ServerPlayer player, int upgrade) {
            super(player);
            this.upgrade = upgrade;
            place = player.position();
            show(player, Vision.Kind.RAPTURE, place, Powers.Sword.wide(upgrade), new Vec3(upgrade, CAST / 20.0, 0));
            Network.vision(player, new Vision(Vision.Kind.BOUND, -1, player.getId(), place, CAST, List.of()));
            level.playSound(null, player, ModSounds.DAWN_SWORD_PLANT, SoundSource.PLAYERS, 1, 1);
            level.playSound(null, player, ModSounds.DAWN_GENESIS_CHARGE, SoundSource.PLAYERS, 1, 1);
        }

        /** 다쳤다. 세게 맞았으면 끊긴다. */
        void struck(float amount) {
            if (amount > player.getMaxHealth() * HEAVY) broken = true;
        }

        @Override
        boolean tick() {
            if (broken) return false;
            // 이 사이에는 움직이지 못한다. 억지로 벗어나면 제자리로 돌려놓는다.
            if (flat(player.position(), place) > DRIFT) player.teleportTo(place.x, place.y, place.z);
            if (age < CAST) return true;
            done = true;
            level.playSound(null, player, ModSounds.DAWN_GENESIS, SoundSource.PLAYERS, 1.6F, 1);
            int mine = player.experienceLevel;
            Deeds.sweep(player, foes(player, place, Powers.Sword.wide(upgrade), HIGH), foe -> judge(player, foe, upgrade, mine));
            return false;
        }

        @Override
        void end() {
            if (done) {
                Rest.SWORD.start(player, REST);
                return;
            }
            Network.vision((Entity) player, new Vision(Vision.Kind.STOP, player.getId(), player.getId(), place, 0, List.of()));
            Network.vision(player, new Vision(Vision.Kind.BOUND, -1, player.getId(), place, 0, List.of()));
            if (!broken) return;
            Rest.SWORD.start(player, BROKEN_REST);
            player.displayClientMessage(new TranslatableComponent("message.levelzombies.rapture_broken").withStyle(ChatFormatting.RED), true);
        }
    }

    /** 갑옷과 저항으로 줄지 않는다. */
    private static DamageSource wrath(Player player) {
        return new EntityDamageSource("levelzombies.relic", player).bypassArmor().bypassMagic();
    }

    private static int levelOf(LivingEntity foe) {
        ZombieData data = ZombieData.ready(foe);
        return data == null ? 1 : data.level();
    }

    static void judge(ServerPlayer player, LivingEntity foe, int upgrade, int mine) {
        foe.invulnerableTime = 0;
        if (Foes.isBoss(foe)) {
            // 보스는 즉사하지 않는다. 단계를 건너뛰지 않게 보스가 스스로 막는 길로만 다치게 한다.
            foe.hurt(wrath(player), (float) Math.min(foe.getMaxHealth(), foe.getMaxHealth() * Powers.Sword.boss(upgrade)));
            return;
        }
        float left = (float) (foe.getHealth() * (1 - Powers.Sword.cut(upgrade)));
        boolean dead = left < 0.01F || left < foe.getMaxHealth() * Powers.Sword.execute(upgrade) || Powers.Sword.outranks(upgrade, mine, levelOf(foe));
        foe.hurt(wrath(player), dead ? 10 * (foe.getMaxHealth() + foe.getAbsorptionAmount()) : foe.getHealth() - left + foe.getAbsorptionAmount());
    }
}
