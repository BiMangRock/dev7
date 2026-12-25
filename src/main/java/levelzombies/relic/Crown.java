package levelzombies.relic;

import levelzombies.ModSounds;
import levelzombies.client.relic.CrownScreen;
import levelzombies.ability.Mount;
import levelzombies.data.Kind;
import levelzombies.data.ZombieData;
import levelzombies.myth.MythGear;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** [망자의 왕관] 힘이 빠진 몹의 영혼을 담았다가 부하로 부른다. 부하와 왕관은 함께 큰다. */
public final class Crown extends MythGear.Base {
    /** 담아 둘 수 있는 수 */
    public static final int MOST = 24;
    /** 쓰러진 부하가 쉬는 시간 */
    static final int REST_TICKS = 1200;
    /** 부하 셋을 합칠 수 있는 레벨 */
    public static final int FUSE_LEVEL = 25;
    public static final int FUSED = 3;
    private static final double REACH = 8;
    private static final int CATCH_EXPERIENCE = 20;

    Crown(Properties properties) {
        super(properties);
    }

    @Override
    public int experienceToNext(int level) {
        return 60 + 30 * (level - 1);
    }

    @Override
    public int[] unlocks() {
        return new int[]{1, 5, 10, 15, 20, 25};
    }

    /** 한꺼번에 부를 수 있는 수 */
    public static int room(int level) {
        return 1 + level / 5;
    }

    @Override
    public EquipmentSlot getEquipmentSlot(ItemStack stack) {
        return EquipmentSlot.HEAD;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        lines.add(new TranslatableComponent("levelzombies.crown.kept", captives(stack).size(), MOST).withStyle(ChatFormatting.DARK_AQUA));
        lines.add(new TranslatableComponent("levelzombies.crown.hint").withStyle(ChatFormatting.DARK_GRAY));
    }

    // ---- 담긴 몹 ----

    public static List<Captive> captives(ItemStack stack) {
        List<Captive> found = new ArrayList<>();
        for (Tag tag : MythGear.data(stack).getList("Captives", Tag.TAG_COMPOUND)) found.add(new Captive((CompoundTag) tag));
        return found;
    }

    @Nullable
    public static Captive captive(ItemStack stack, UUID id) {
        return captives(stack).stream().filter(captive -> captive.id().equals(id)).findFirst().orElse(null);
    }

    private static ListTag list(ItemStack stack) {
        CompoundTag data = MythGear.edit(stack);
        if (!data.contains("Captives", Tag.TAG_LIST)) data.put("Captives", new ListTag());
        return data.getList("Captives", Tag.TAG_COMPOUND);
    }

    private static void remove(ItemStack stack, UUID id) {
        list(stack).removeIf(tag -> ((CompoundTag) tag).getUUID("Id").equals(id));
    }

    /** 손, 머리, 가방의 순서로 찾은 왕관. 없으면 빈 스택 */
    public static ItemStack find(Player player) {
        ItemStack held = MythGear.held(player, RelicItems.CROWN.get());
        if (!held.isEmpty()) return held;
        ItemStack worn = player.getItemBySlot(EquipmentSlot.HEAD);
        if (worn.is(RelicItems.CROWN.get())) return worn;
        for (ItemStack stack : player.getInventory().items) if (stack.is(RelicItems.CROWN.get())) return stack;
        return ItemStack.EMPTY;
    }

    /** 그 부하가 담긴 왕관. 왕관이 여럿일 수 있다. */
    static ItemStack findHome(Player player, UUID captive) {
        List<ItemStack> all = new ArrayList<>(player.getInventory().items);
        all.addAll(player.getInventory().armor);
        all.addAll(player.getInventory().offhand);
        // 가방에서 집어 옮기는 동안에도 부하가 사라지지 않게 한다.
        all.add(player.containerMenu.getCarried());
        for (ItemStack stack : all) if (stack.is(RelicItems.CROWN.get()) && captive(stack, captive) != null) return stack;
        return ItemStack.EMPTY;
    }

    private static int picked(ItemStack stack) {
        return (int) captives(stack).stream().filter(Captive::isPicked).count();
    }

    static Captive add(Player player, ItemStack stack, Breed breed, int level) {
        Captive captive = Captive.create(breed, level);
        captive.pick(picked(stack) < room(MythGear.level(stack)));
        list(stack).add(captive.tag());
        MythGear.addExperience(player, stack, CATCH_EXPERIENCE);
        return captive;
    }

    // ---- 담기 ----

    /** 힘이 빠질수록 잘 담긴다. 체력이 15%면 72%, 90%면 9% */
    public static float chance(int crownLevel, Breed breed, float health, int grade) {
        return Mth.clamp(0.846F - 0.84F * health - 0.03F * grade + 0.01F * (crownLevel - breed.crownLevel), 0.03F, 0.95F);
    }

    /** 바라보고 있는 몹. 벽 뒤는 보지 않는다. */
    @Nullable
    public static Mob lookedAt(Player player) {
        Vec3 eye = player.getEyePosition(), end = eye.add(player.getLookAngle().scale(REACH));
        HitResult wall = player.level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (wall.getType() != HitResult.Type.MISS) end = wall.getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player.level, player, eye, end, player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1),
                entity -> entity instanceof Mob mob && mob.isAlive() && !(entity instanceof Friend) && !entity.isSpectator());
        if (hit == null) return null;
        // 기마병의 말을 봐도 기마병을 본 것이다.
        return Mount.isMount(hit.getEntity()) && hit.getEntity().getFirstPassenger() instanceof Mob rider ? rider : (Mob) hit.getEntity();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) {
            if (level.isClientSide) DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> CrownScreen::open);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        Mob mob = lookedAt(player);
        if (mob == null) return InteractionResultHolder.pass(stack);
        if (!level.isClientSide) tryCatch(player, stack, mob);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private void tryCatch(Player player, ItemStack stack, Mob mob) {
        ZombieData data = ZombieData.ready(mob);
        Breed breed = Breed.of(mob, data == null ? Kind.NORMAL : data.kind());
        int level = MythGear.level(stack);
        if (breed == null || data != null && (data.isMinion() || data.decoy() > 0 || data.isRewardless())) {
            refuse(player, new TranslatableComponent("levelzombies.crown.cannot", mob.getDisplayName()));
        } else if (level < breed.crownLevel) {
            refuse(player, new TranslatableComponent("levelzombies.crown.too_strong", breed.title(), breed.crownLevel));
        } else if (captives(stack).size() >= MOST) {
            refuse(player, new TranslatableComponent("levelzombies.crown.full", MOST));
        } else {
            int grade = data == null ? 0 : data.grade();
            boolean caught = player.getRandom().nextFloat() < chance(level, breed, mob.getHealth() / mob.getMaxHealth(), grade);
            player.getCooldowns().addCooldown(this, Catching.TICKS);
            Catching.start(player, mob, breed, 1 + grade, caught);
        }
    }

    static void refuse(Player player, Component why) {
        player.displayClientMessage(why.copy().withStyle(ChatFormatting.RED), true);
        sound(player, ModSounds.CAST_FAIL, 0.7F, 1);
    }

    static void sound(Entity at, SoundEvent sound, float volume, float pitch) {
        at.level.playSound(null, at.getX(), at.getY(), at.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    // ---- 몹 고르기 ----

    /** 함께 부르기에 넣거나 뺀다. */
    static void toggle(Player player, ItemStack stack, UUID id) {
        Captive captive = captive(stack, id);
        if (captive == null) return;
        if (captive.isPicked()) captive.pick(false);
        else if (picked(stack) < room(MythGear.level(stack))) captive.pick(true);
    }

    /** 고른 부하 가운데 쉬지 않는 것을 모두 부른다. */
    static void call(Player player, ItemStack stack) {
        List<Captive> ready = new ArrayList<>();
        int out = 0;
        for (Captive captive : captives(stack)) {
            if (isOut(player, captive)) {
                out++;
                // 빼 놓은 부하는 돌려보내고 자리를 만든다.
                if (!captive.isPicked() && leave(player, captive)) out--;
            } else if (captive.isPicked() && captive.restLeft(player.level.getGameTime()) == 0) {
                ready.add(captive);
            }
        }
        int count = Math.min(ready.size(), room(MythGear.level(stack)) - out);
        if (count <= 0) {
            refuse(player, new TranslatableComponent("levelzombies.crown.nobody"));
            return;
        }
        for (int i = 0; i < count; i++) Follower.call(player, ready.get(i), (i + 1.0) / (count + 1));
        sound(player, ModSounds.RAISE_DEAD, 1, 1.1F);
    }

    private static boolean isOut(Player player, Captive captive) {
        return captive.out() != null && ((ServerLevel) player.level).getEntity(captive.out()) instanceof Follower follower && follower.isAlive();
    }

    private static boolean leave(Player player, Captive captive) {
        if (captive.out() == null || !(((ServerLevel) player.level).getEntity(captive.out()) instanceof Follower follower)) return false;
        follower.leave();
        captive.setOut(null);
        return true;
    }

    static void recall(Player player, ItemStack stack) {
        boolean any = false;
        for (Captive captive : captives(stack)) any |= leave(player, captive);
        if (any) sound(player, ModSounds.SOUL_HARVEST, 1, 0.8F);
    }

    /** 다시는 돌아오지 않는다. */
    static void release(Player player, ItemStack stack, UUID id) {
        Captive captive = captive(stack, id);
        if (captive == null) return;
        leave(player, captive);
        remove(stack, id);
        player.displayClientMessage(new TranslatableComponent("levelzombies.crown.released", captive.breed().title()), true);
        sound(player, ModSounds.VANISH, 0.8F, 1.2F);
    }

    /** 고른 셋을 합쳐 내 편 [망자의 군주]를 만든다. */
    static void fuse(Player player, ItemStack stack) {
        List<Captive> crew = fusable(stack);
        if (MythGear.level(stack) < FUSE_LEVEL || crew.size() != FUSED) return;
        int total = 0;
        ListTag bodies = new ListTag();
        for (Captive captive : crew) {
            leave(player, captive);
            total += captive.level();
            captive.pick(false);
            bodies.add(captive.tag().copy());
            remove(stack, captive.id());
        }
        Captive lord = Captive.create(Breed.LORD, Math.round(total / (float) FUSED));
        lord.tag().put("Crew", bodies);
        lord.tag().putInt("Born", lord.level());
        lord.pick(true);
        list(stack).add(lord.tag());
        player.displayClientMessage(new TranslatableComponent("levelzombies.crown.fused").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        sound(player, ModSounds.NECRO_LORD, 1, 1);
        RelicCue.FUSE.show(player);
    }

    /** 합칠 수 있게 고른 부하. 이미 합친 군주는 뺀다. */
    public static List<Captive> fusable(ItemStack stack) {
        return captives(stack).stream().filter(captive -> captive.isPicked() && captive.breed() != Breed.LORD).toList();
    }

    /** 합친 셋을 다시 나눈다. 군주가 큰 만큼 셋도 큰다. */
    static void split(Player player, ItemStack stack, UUID id) {
        Captive lord = captive(stack, id);
        if (lord == null || lord.crew().isEmpty() || captives(stack).size() + FUSED - 1 > MOST) return;
        leave(player, lord);
        int grown = Math.max(0, lord.level() - lord.tag().getInt("Born"));
        long rest = lord.tag().getLong("Rest");
        ListTag crew = lord.crew().copy();
        remove(stack, id);
        for (Tag tag : crew) {
            Captive captive = new Captive((CompoundTag) tag);
            captive.setLevel(captive.level() + grown);
            // 쓰러진 군주를 나누어 쉬는 시간을 건너뛰지 못하게 한다.
            captive.rest(rest);
            list(stack).add(captive.tag());
        }
        sound(player, ModSounds.SPLIT, 1, 1);
    }

    /** 사라진 부하를 다시 부를 수 있게 한다. 접속을 끊거나 다른 세계로 가면 부하는 말없이 사라진다. */
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
        if (level.isClientSide || !(holder instanceof Player player) || holder.tickCount % 20 != 0) return;
        for (Captive captive : captives(stack)) if (captive.out() != null && !isOut(player, captive)) captive.setOut(null);
    }

    /** 부하가 적을 잡았을 때. 부하와 왕관이 함께 큰다. */
    static void reward(Player player, Follower follower, LivingEntity victim) {
        float amount = 10 + Math.min(140, victim.getMaxHealth());
        ItemStack stack = follower.captive() == null ? find(player) : findHome(player, follower.captive());
        if (stack.isEmpty()) return;
        MythGear.addExperience(player, stack, amount);
        RelicCue.REWARD.show(follower);
        Captive captive = follower.captive() == null ? null : captive(stack, follower.captive());
        if (captive != null) follower.grow(player, captive, amount);
    }
}
