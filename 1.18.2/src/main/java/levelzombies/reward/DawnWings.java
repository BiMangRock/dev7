package levelzombies.reward;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import levelzombies.ModSounds;
import levelzombies.myth.Foes;
import levelzombies.net.Vision;
import levelzombies.relic.RelicEvents;
import levelzombies.relic.RelicItems;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/** [여명의 날개] 등에 메고 적을 밀쳐내거나, 솟아올라 프리즘과 함께 내려찍는다. 많이 구했을수록 희고 세다. */
public final class DawnWings extends DawnRelic {
    private static final UUID ARMOR = UUID.fromString("0c0e6f5c-6b1d-4d1f-9f0b-2f6c4be0d3a1");
    private static final String SAVED = "DawnSaved";
    public static final int MOST = 5;

    static final int GUST_REST = 120;
    static final int SLAM_REST = 240;
    private static final int GUST_HIT = 16;
    private static final double GUST_REACH = 6;
    private static final double GUST_ANGLE = 55;
    private static final float GUST_DAMAGE = 5;

    DawnWings(Properties properties) {
        super(properties);
    }

    /** 구한 신도의 수. 1에서 5까지 */
    public static int saved(ItemStack stack) {
        return Mth.clamp(stack.hasTag() ? stack.getTag().getInt(SAVED) : 1, 1, MOST);
    }

    public static ItemStack of(int saved) {
        ItemStack stack = new ItemStack(Rewards.WINGS.get());
        stack.getOrCreateTag().putInt(SAVED, Mth.clamp(saved, 1, MOST));
        return stack;
    }

    public static ItemStack worn(LivingEntity entity) {
        ItemStack stack = entity.getItemBySlot(EquipmentSlot.CHEST);
        return stack.getItem() instanceof DawnWings ? stack : ItemStack.EMPTY;
    }

    @Override
    public List<Stat> stats(ItemStack stack, int level) {
        int saved = saved(stack);
        return List.of(new Stat("push", "blocks", Powers.Wings.push(saved, level)), new Stat("slam", "blocks", Powers.Wings.wide(saved, level)),
                new Stat("air", "seconds", Powers.Wings.air(level)), new Stat("prisms", "count", Powers.Wings.prisms(saved, level)), new Stat("damage", "percent", 100 * Powers.might(level)));
    }

    @Override
    public String model(ItemStack stack) {
        return "dawn_wings_" + saved(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(new TranslatableComponent("item.levelzombies.dawn_wings.saved", saved(stack)).withStyle(style -> style.withColor(0xFFDC84)));
        super.appendHoverText(stack, level, lines, flag);
    }

    /** 크리에이티브 탭에는 다섯 가지를 모두 놓는다. */
    @Override
    public void fillItemCategory(CreativeModeTab tab, NonNullList<ItemStack> items) {
        if (allowdedIn(tab)) for (int saved = 1; saved <= MOST; saved++) items.add(of(saved));
    }

    // ---- 등에 메기 ----

    @Override
    public EquipmentSlot getEquipmentSlot(ItemStack stack) {
        return EquipmentSlot.CHEST;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return RelicItems.wear(level, player, hand, EquipmentSlot.CHEST);
    }

    /** 갑옷을 벗어야 하므로 꽃의 날개처럼 다이아몬드 갑옷만큼 막아 준다. */
    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        if (slot != EquipmentSlot.CHEST) return ImmutableMultimap.of();
        return ImmutableMultimap.of(Attributes.ARMOR, new AttributeModifier(ARMOR, "Armor modifier", 8, AttributeModifier.Operation.ADDITION),
                Attributes.ARMOR_TOUGHNESS, new AttributeModifier(ARMOR, "Armor toughness", 2, AttributeModifier.Operation.ADDITION));
    }

    /** 겉날개처럼 미끄러져 난다. */
    @Override
    public boolean canElytraFly(ItemStack stack, LivingEntity entity) {
        return true;
    }

    @Override
    public boolean elytraFlightTick(ItemStack stack, LivingEntity entity, int flown) {
        return true;
    }

    // ---- 스킬 ----

    static void gust(ServerPlayer player) {
        ItemStack wings = worn(player);
        if (wings.isEmpty() || Deeds.of(player, Slam.class) != null || !Slots.of(player).use(player, Slots.Slot.GUST, GUST_REST)) return;
        Deeds.add(new Gust(player, wings));
    }

    static void slam(ServerPlayer player) {
        ItemStack wings = worn(player);
        if (wings.isEmpty() || player.isPassenger() || player.isFallFlying() || Deeds.of(player, Slam.class) != null || !Slots.of(player).use(player, Slots.Slot.SLAM, SLAM_REST)) return;
        Deeds.add(new Slam(player, wings));
    }

    /** 날개를 뒤로 모았다가 앞으로 휘두른다. */
    private static final class Gust extends Deed {
        private final double push;
        private final float damage;

        private Gust(ServerPlayer player, ItemStack wings) {
            super(player);
            int n = level(wings);
            push = Powers.Wings.push(saved(wings), n);
            damage = (float) (GUST_DAMAGE * Powers.might(n));
            show(player, Vision.Kind.WING_GUST, player.position(), push, new Vec3(saved(wings), n, 0));
            level.playSound(null, player, ModSounds.DAWN_WINGS, SoundSource.PLAYERS, 1, 1.2F);
        }

        @Override
        boolean tick() {
            if (age < GUST_HIT) return true;
            List<LivingEntity> foes = Foes.inFront(player, GUST_REACH, GUST_ANGLE);
            Deeds.sweep(player, foes, foe -> {
                RelicEvents.strike(player, foe, damage);
                Shove.start(player, foe, away(player, player.position(), foe), push);
            });
            return false;
        }
    }

    /** 솟아올라 떠 있다가, 프리즘이 떨어진 적 한가운데로 내려찍는다. */
    public static final class Slam extends Deed {
        private static final int RISE = 24;
        private static final int DIVE = 6;
        /** 땅에 닿은 뒤에도 떨어진 피해를 막아 주는 동안 */
        private static final int SAFE = 30;
        private static final double UP = 0.22;
        private static final double REACH = 16;
        private static final float DAMAGE = 14;
        private static final float PRISM_DAMAGE = 4;
        private static final double PRISM_WIDE = 1.3;
        /** 자리를 하나씩 셈하는 프리즘의 수 */
        private static final int MOST_PRISMS = 4096;

        private final int saved;
        private final int upgrade;
        private final double wide;
        private final int hanging;
        private final int prisms;
        private final Vec3 target;

        private Slam(ServerPlayer player, ItemStack wings) {
            super(player);
            saved = saved(wings);
            upgrade = level(wings);
            wide = Powers.Wings.wide(saved, upgrade);
            hanging = Powers.ticks(Powers.Wings.air(upgrade));
            prisms = (int) Math.min(MOST_PRISMS, Powers.Wings.prisms(saved, upgrade));
            target = aim(player, REACH);
            show(player, Vision.Kind.WING_SLAM, target, wide, new Vec3(saved, upgrade, prisms), new Vec3(RISE / 20.0, hanging / 20.0, DIVE / 20.0));
            level.playSound(null, player, ModSounds.DAWN_ASCEND, SoundSource.PLAYERS, 0.8F, 1.4F);
        }

        /** i번째 프리즘이 떨어지는 자리. 화면에서도 같은 식으로 그린다. */
        public static Vec3 prism(int i, int count, double wide) {
            double a = i * 2.4, far = i == 0 ? 0 : wide * Math.sqrt((i + 0.5) / count);
            return new Vec3(Math.sin(a) * far, 0, Math.cos(a) * far);
        }

        @Override
        boolean tick() {
            player.fallDistance = 0;
            int hang = RISE + hanging, hit = hang + DIVE;
            if (age <= hit) {
                // 공중에 오래 떠 있다고 서버가 내쫓지 않게 한다.
                player.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 4, 0, true, false, false));
                move(age <= RISE ? new Vec3(0, UP, 0) : age <= hang ? Vec3.ZERO : target.subtract(player.position()).scale(1.0 / Math.max(1, hit - age + 1)));
            }
            if (age == hang) {
                level.playSound(null, target.x, target.y, target.z, ModSounds.DAWN_GLASS_FALL, SoundSource.PLAYERS, 1.4F, 1.1F);
                Deeds.sweep(player, foes(player, target, wide + PRISM_WIDE, 4), foe -> {
                    int hits = 0;
                    for (int i = 0; i < prisms; i++) if (flat(target.add(prism(i, prisms, wide)), foe.position()) <= PRISM_WIDE + foe.getBbWidth() / 2) hits++;
                    if (hits > 0) RelicEvents.strike(player, foe, (float) (PRISM_DAMAGE * hits * Powers.might(upgrade)));
                });
            }
            if (age == hit) {
                player.removeEffect(MobEffects.LEVITATION);
                move(Vec3.ZERO);
                level.playSound(null, target.x, target.y, target.z, ModSounds.DAWN_PILLAR, SoundSource.PLAYERS, 1.6F, 0.9F);
                Deeds.sweep(player, foes(player, target, wide, 4), foe -> {
                    RelicEvents.strike(player, foe, (float) (DAMAGE * Powers.might(upgrade)));
                    Shove.start(player, foe, away(player, target, foe), 1.4 + 0.4 * saved);
                });
            }
            return age < hit + SAFE;
        }

        private void move(Vec3 speed) {
            player.setDeltaMovement(speed);
            player.hurtMarked = true;
        }

        @Override
        void end() {
            if (age < RISE + hanging + DIVE) player.removeEffect(MobEffects.LEVITATION);
        }
    }
}
