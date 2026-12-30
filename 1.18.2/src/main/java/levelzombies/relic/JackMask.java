package levelzombies.relic;

import levelzombies.ModSounds;
import levelzombies.growth.TickEndQueue;
import levelzombies.lord.DeadLord;
import levelzombies.mob.Chloris;
import levelzombies.mob.Medusa;
import levelzombies.mob.Petrify;
import levelzombies.myth.Foes;
import levelzombies.myth.MythDamage;
import levelzombies.myth.MythGear;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.KeybindComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** [잭의 가면] 머리에 쓴다. 연기로 피하고, 분신을 부르고, 보스의 스킬을 훔치고, 죽을 때 거대 잭이 된다. */
public final class JackMask extends MythGear.Base {
    public static final int SHOW_LEVEL = 5;
    public static final int MIMIC_LEVEL = 10;
    public static final int ENCORE_LEVEL = 15;
    private static final int DODGE_COOLDOWN = 60;
    private static final int SHOW_COOLDOWN = 800;
    private static final int SHOW_TICKS = 260;
    private static final int SWAP_COOLDOWN = 12;
    private static final int MIMIC_COOLDOWN = 200;
    private static final int ENCORE_COOLDOWN = 12000;
    /** 쓰러진 척하는 시간과 거대 잭으로 있는 시간 */
    public static final int FAKE_TICKS = 30;
    private static final int GIANT_TICKS = 200;

    /** [흉내]로 훔친 스킬 */
    public enum Mimic {
        PETRIFY, FLOWERS, SLAM;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    JackMask(Properties properties) {
        super(properties);
    }

    @Override
    public int experienceToNext(int level) {
        return 80 + 30 * (level - 1);
    }

    @Override
    public int[] unlocks() {
        return new int[]{1, SHOW_LEVEL, MIMIC_LEVEL, ENCORE_LEVEL, 25};
    }

    @Override
    public EquipmentSlot getEquipmentSlot(ItemStack stack) {
        return EquipmentSlot.HEAD;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return RelicItems.wear(level, player, hand, EquipmentSlot.HEAD);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        Mimic stolen = stolen(stack);
        if (stolen != null) lines.add(new TranslatableComponent("levelzombies.mask.stolen", new TranslatableComponent("levelzombies.mimic." + stolen.id())).withStyle(ChatFormatting.LIGHT_PURPLE));
        lines.add(new TranslatableComponent("levelzombies.mask.hint", new KeybindComponent("key.levelzombies.show"), new KeybindComponent("key.levelzombies.mimic")).withStyle(ChatFormatting.DARK_GRAY));
    }

    /** 쓰고 있는 가면. 없으면 빈 스택 */
    public static ItemStack worn(LivingEntity entity) {
        ItemStack head = entity.getItemBySlot(EquipmentSlot.HEAD);
        return head.is(RelicItems.MASK.get()) ? head : ItemStack.EMPTY;
    }

    // ---- 다시 쓸 때까지 ----

    public enum Timer {
        DODGE(DODGE_COOLDOWN), SHOW(SHOW_COOLDOWN), SWAP(SWAP_COOLDOWN), MIMIC(MIMIC_COOLDOWN), ENCORE(ENCORE_COOLDOWN);

        private final int most;

        Timer(int most) {
            this.most = most;
        }

        private String key() {
            return "Ready" + name();
        }
    }

    /** 다시 쓸 수 있을 때까지의 틱. 시각을 되돌린 월드에서도 원래보다 길어지지 않는다. */
    public static int left(ItemStack mask, Level level, Timer timer) {
        long left = MythGear.data(mask).getLong(timer.key()) - level.getGameTime();
        return left <= 0 || left > timer.most ? 0 : (int) left;
    }

    private static void start(ItemStack mask, Level level, Timer timer) {
        MythGear.edit(mask).putLong(timer.key(), level.getGameTime() + timer.most);
    }

    // ---- 연기로 피하기 ----

    static boolean dodge(Player player, Entity attacker) {
        ItemStack mask = worn(player);
        if (mask.isEmpty() || left(mask, player.level, Timer.DODGE) > 0 || player.getRandom().nextFloat() >= 0.15F + 0.004F * MythGear.level(mask)) return false;
        start(mask, player.level, Timer.DODGE);
        Vec3 place = player.position(), away = place.subtract(attacker.position()).multiply(1, 0, 1).normalize();
        RelicCue.BOX.showAt(player, place, 0);
        Crown.sound(player, ModSounds.DECOY, 1, 1.2F);
        for (int i = 0; i < 6; i++) {
            Vec3 goal = place.add(away.yRot((float) Math.toRadians((i + 1) / 2 * (i % 2 == 0 ? 35 : -35))).scale(3.5));
            if (player.randomTeleport(goal.x, goal.y + 0.5, goal.z, false)) break;
        }
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 30, 0, false, false));
        TickEndQueue.add(12, () -> {
            player.level.playSound(null, place.x, place.y, place.z, SoundEvents.WITCH_CELEBRATE, player.getSoundSource(), 1, 1.5F);
            for (LivingEntity foe : Foes.around(player, place.add(0, 1, 0), 5)) if (foe instanceof Mob mob && !Foes.isBoss(foe)) Scare.scare(mob, place, 70);
        });
        MythGear.addExperience(player, mask, 10);
        return true;
    }

    // ---- 분신 쇼 ----

    private static List<JackClone> clones(Player player) {
        return player.level.getEntitiesOfClass(JackClone.class, player.getBoundingBox().inflate(40), clone -> clone.isOwnedBy(player) && clone.isAlive());
    }

    /** 분신이 나와 있으면 자리를 바꾸고, 없으면 부른다. */
    static void show(Player player) {
        ItemStack mask = worn(player);
        if (mask.isEmpty()) return;
        int level = MythGear.level(mask);
        if (level < SHOW_LEVEL) {
            Crown.refuse(player, new TranslatableComponent("levelzombies.relic.need_level", SHOW_LEVEL));
            return;
        }
        List<JackClone> out = clones(player);
        if (!out.isEmpty()) {
            swap(player, mask, out);
            return;
        }
        int left = left(mask, player.level, Timer.SHOW);
        if (left > 0) {
            wait(player, left);
            return;
        }
        start(mask, player.level, Timer.SHOW);
        int count = level >= 25 ? 3 : 2;
        for (int i = 0; i < count; i++) JackClone.call(player, i, i == 0 ? 90 : i == 1 ? -90 : 180, SHOW_TICKS, 4 + 0.3F * level);
        RelicCue.SHOW.show(player);
        Crown.sound(player, SoundEvents.WITCH_CELEBRATE, 1.2F, 1.2F);
        Crown.sound(player, ModSounds.TWIN_RAGE, 0.6F, 1.4F);
    }

    static void wait(Player player, int ticks) {
        Crown.refuse(player, new TranslatableComponent("levelzombies.relic.wait", (ticks + 19) / 20));
    }

    /** 바라보는 쪽에 가장 가까운 분신과 바꾼다. */
    private static void swap(Player player, ItemStack mask, List<JackClone> out) {
        if (left(mask, player.level, Timer.SWAP) > 0) return;
        start(mask, player.level, Timer.SWAP);
        Vec3 look = player.getLookAngle();
        JackClone clone = out.stream().max(Comparator.comparingDouble(one -> one.position().add(0, 1, 0).subtract(player.getEyePosition()).normalize().dot(look))).orElseThrow();
        Vec3 mine = player.position(), other = clone.position();
        player.teleportTo(other.x, other.y, other.z);
        clone.moveTo(mine.x, mine.y, mine.z, player.getYRot(), 0);
        player.fallDistance = 0;
        player.invulnerableTime = Math.max(player.invulnerableTime, 10);
        RelicCue.SWAP.showFrom(player, mine, other, 0);
        Crown.sound(player, ModSounds.BLINK, 1, 1.3F);
        // 나를 쫓던 적이 분신에게 속는다.
        for (LivingEntity foe : Foes.around(player, mine, 10)) if (foe instanceof Mob mob && !Foes.isBoss(foe) && mob.getTarget() == player) mob.setTarget(clone);
    }

    // ---- 흉내 ----

    @Nullable
    public static Mimic stolen(ItemStack mask) {
        String id = MythGear.data(mask).getString("Mimic");
        for (Mimic mimic : Mimic.values()) if (mimic.id().equals(id)) return mimic;
        return null;
    }

    /** 보스에게 맞으면 그 보스의 스킬을 훔친다. */
    static void steal(Player player, LivingEntity boss) {
        ItemStack mask = worn(player);
        if (mask.isEmpty() || MythGear.level(mask) < MIMIC_LEVEL || left(mask, player.level, Timer.MIMIC) > 0) return;
        Mimic mimic = boss instanceof Medusa ? Mimic.PETRIFY : boss instanceof Chloris ? Mimic.FLOWERS : boss instanceof DeadLord || RelicDrops.isHardBoss(boss) ? Mimic.SLAM : null;
        if (mimic == null || mimic == stolen(mask)) return;
        MythGear.edit(mask).putString("Mimic", mimic.id());
        RelicCue.MIMIC_TAKEN.show(player, boss, 0, List.of(boss.position()));
        Crown.sound(player, ModSounds.ABSORB, 1, 1.2F);
        player.displayClientMessage(new TranslatableComponent("levelzombies.mask.stole", new TranslatableComponent("levelzombies.mimic." + mimic.id())).withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    static void mimic(Player player) {
        ItemStack mask = worn(player);
        if (mask.isEmpty()) return;
        Mimic mimic = stolen(mask);
        if (mimic == null) {
            Crown.refuse(player, new TranslatableComponent(MythGear.level(mask) < MIMIC_LEVEL ? "levelzombies.relic.need_level" : "levelzombies.mask.nothing", MIMIC_LEVEL));
            return;
        }
        MythGear.edit(mask).remove("Mimic");
        start(mask, player.level, Timer.MIMIC);
        float damage = 10 + 0.6F * MythGear.level(mask);
        switch (mimic) {
            case PETRIFY -> {
                RelicCue.MIMIC_PETRIFY.show(player, null, 11, List.of());
                Crown.sound(player, ModSounds.MEDUSA_SHIELD_GAZE, 1.2F, 1);
                for (LivingEntity foe : Foes.inFront(player, 11, 45)) {
                    if (Foes.isBoss(foe)) MythDamage.strike(player, mask, foe, damage);
                    else Petrify.gain(foe, 100);
                }
            }
            case FLOWERS -> {
                List<LivingEntity> foes = Foes.around(player, player.position(), 12);
                List<LivingEntity> hit = List.copyOf(foes.subList(0, Math.min(8, foes.size())));
                RelicCue.MIMIC_FLOWERS.show(player, null, 0, hit.stream().map(LivingEntity::position).toList());
                Crown.sound(player, ModSounds.CHLORIS_BLOOM, 1, 1);
                TickEndQueue.add(14, () -> hit.forEach(foe -> MythDamage.strike(player, mask, foe, damage)));
            }
            case SLAM -> {
                RelicCue.SLAM.showAt(player, player.position(), 7);
                Crown.sound(player, ModSounds.LORD_SLAM, 1.2F, 1);
                for (LivingEntity foe : Foes.around(player, player.position(), 7)) {
                    if (!MythDamage.strike(player, mask, foe, damage) || Foes.isBoss(foe)) continue;
                    foe.setDeltaMovement(foe.getDeltaMovement().add(0, 0.6, 0));
                    foe.hurtMarked = true;
                }
            }
        }
    }

    // ---- 앙코르 ----

    /** 지금 거대 잭인가. 쓰러진 척하는 동안은 아니다. */
    public static boolean isGiant(LivingEntity entity) {
        int left = giantLeft(entity);
        return left > 0 && left <= GIANT_TICKS;
    }

    /** 쓰러진 척하고 있는가 */
    public static boolean isFaking(LivingEntity entity) {
        return giantLeft(entity) > GIANT_TICKS;
    }

    public static int giantLeft(LivingEntity entity) {
        ItemStack mask = worn(entity);
        if (mask.isEmpty()) return 0;
        long left = MythGear.data(mask).getLong("GiantUntil") - entity.level.getGameTime();
        return left <= 0 || left > FAKE_TICKS + GIANT_TICKS ? 0 : (int) left;
    }

    static boolean encore(Player player) {
        ItemStack mask = worn(player);
        if (mask.isEmpty() || MythGear.level(mask) < ENCORE_LEVEL || left(mask, player.level, Timer.ENCORE) > 0) return false;
        start(mask, player.level, Timer.ENCORE);
        MythGear.edit(mask).putLong("GiantUntil", player.level.getGameTime() + FAKE_TICKS + GIANT_TICKS);
        player.setHealth(player.getMaxHealth() * 0.6F);
        player.invulnerableTime = 20 + FAKE_TICKS;
        player.clearFire();
        int ticks = FAKE_TICKS + GIANT_TICKS;
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, ticks, 2, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, ticks, 2, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, ticks, 1, false, false));
        RelicCue.ENCORE.show(player, null, FAKE_TICKS / 20.0, List.of());
        Crown.sound(player, SoundEvents.WITCH_DEATH, 1, 1.2F);
        for (LivingEntity foe : Foes.around(player, player.position(), 16)) if (foe instanceof Mob mob && mob.getTarget() == player) mob.setTarget(null);
        TickEndQueue.add(FAKE_TICKS, () -> {
            if (!player.isAlive()) return;
            RelicCue.SLAM.showAt(player, player.position(), 6);
            Crown.sound(player, ModSounds.TWIN_RAGE, 1.5F, 0.7F);
            for (LivingEntity foe : Foes.around(player, player.position(), 6)) {
                MythDamage.strike(player, mask, foe, 8);
                foe.knockback(1.2, player.getX() - foe.getX(), player.getZ() - foe.getZ());
            }
        });
        player.displayClientMessage(new TranslatableComponent("levelzombies.mask.encore").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        return true;
    }

    /** 거대 잭은 쉬지 않고 물약을 뿌린다. */
    static void onTick(Player player) {
        int left = giantLeft(player);
        if (left == 1) {
            RelicCue.GIANT_END.showAt(player, player.position(), 0);
            Crown.sound(player, ModSounds.VANISH, 1, 0.8F);
        }
        if (!isGiant(player) || left % 8 != 0) return;
        ItemStack mask = worn(player);
        List<LivingEntity> foes = Foes.around(player, player.position(), 14);
        Vec3 goal = foes.isEmpty() ? player.position().add((player.getRandom().nextDouble() - 0.5) * 14, 0, (player.getRandom().nextDouble() - 0.5) * 14)
                : foes.get(player.getRandom().nextInt(Math.min(5, foes.size()))).position();
        RelicCue.GIANT_THROW.show(player, null, 0.6, List.of(goal));
        TickEndQueue.add(12, () -> {
            player.level.playSound(null, goal.x, goal.y, goal.z, SoundEvents.SPLASH_POTION_BREAK, player.getSoundSource(), 0.8F, 1);
            for (LivingEntity foe : Foes.around(player, goal.add(0, 0.8, 0), 3)) {
                MythDamage.strike(player, mask, foe, 6 + 0.3F * MythGear.level(mask));
                foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), player);
            }
        });
    }
}
