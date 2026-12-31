package levelzombies.myth;

import net.minecraft.world.level.Level;
import net.minecraft.core.registries.BuiltInRegistries;
import levelzombies.ModSounds;
import levelzombies.data.ZombieData;
import levelzombies.growth.TickEndQueue;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

/** [하데스의 낫] 넓게 베고 영혼을 모은다. 영혼 발사, 저승문 */
public final class HadesScythe extends MythWeapon.Blade {
    static final int MAX_SOULS = 5;
    private static final double SWEEP_RANGE = 4;
    private static final double SWEEP_ANGLE = 75;
    private static final float SWEEP_DAMAGE = 0.6F;
    private static final int SHOOT_COOLDOWN = 60;
    private static final double SHOOT_RANGE = 20;
    private static final double BURST_RANGE = 2.5;
    /** 문이 열릴 때까지와 죽은 좀비가 싸우는 시간 */
    private static final int GATE_OPEN_TICKS = 55;
    /** 뒤에서 보는 3인칭 화면을 가리지 않을 만큼 떨어져서 솟는다. */
    private static final double GATE_BEHIND = 5.5;
    static final int GATE_TICKS = 300;
    /** 기억하는 죽은 좀비의 수. 25레벨에는 모두 나온다. */
    private static final int MAX_DEAD = 6;

    HadesScythe(Properties properties) {
        super(properties, 9, 1.1);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity victim, LivingEntity attacker) {
        if (!(attacker instanceof Player player) || !MythEvents.wasFullHit(player)) return true;
        List<LivingEntity> others = Foes.inFront(player, SWEEP_RANGE, SWEEP_ANGLE);
        others.remove(victim);
        for (LivingEntity other : others) MythDamage.strike(player, stack, other, MythWeapon.damage(stack) * SWEEP_DAMAGE);
        player.level().playSound(null, player.blockPosition(), ModSounds.SLASH, SoundSource.PLAYERS, 0.8F, 0.75F);
        return true;
    }

    // ---- 영혼 ----

    public static int souls(ItemStack stack) {
        return MythGear.data(stack).getInt("Souls");
    }

    static void setSouls(ItemStack stack, int souls) {
        MythGear.edit(stack).putInt("Souls", Mth.clamp(souls, 0, MAX_SOULS));
    }

    static void onKill(Player player, ItemStack stack, LivingEntity victim) {
        if (souls(stack) < MAX_SOULS) {
            Stage.show(Scene.SOUL_TAKEN, player, victim, 0, souls(stack), List.of(victim.position()));
            setSouls(stack, souls(stack) + 1);
            victim.level().playSound(null, victim.blockPosition(), ModSounds.SOUL_HARVEST, SoundSource.PLAYERS, 0.8F, 1.2F);
        }
        if (victim instanceof Zombie zombie) remember(stack, zombie);
    }

    /** 저승문에서 다시 나올 수 있게 모습과 세기를 적어 둔다. */
    private static void remember(ItemStack stack, Zombie zombie) {
        ZombieData data = ZombieData.ready(zombie);
        if (data != null && (data.isMinion() || data.decoy() > 0)) return;
        CompoundTag dead = new CompoundTag();
        dead.putInt("Grade", data == null ? 0 : data.grade());
        dead.putInt("Level", data == null ? 1 : data.level());
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack worn = zombie.getItemBySlot(slot);
            if (!worn.isEmpty()) dead.putString(slot.getName(), BuiltInRegistries.ITEM.getKey(worn.getItem()).toString());
        }
        ListTag list = dead(stack);
        list.add(dead);
        // 자리가 모자라면 가장 약한 것부터 잊는다.
        while (list.size() > MAX_DEAD) {
            Tag weakest = list.stream().min(Comparator.comparingInt(tag -> power((CompoundTag) tag))).orElseThrow();
            list.remove(weakest);
        }
        MythGear.edit(stack).put("Dead", list);
    }

    private static ListTag dead(ItemStack stack) {
        return MythGear.data(stack).getList("Dead", Tag.TAG_COMPOUND);
    }

    private static int power(CompoundTag dead) {
        return dead.getInt("Grade") * 10 + dead.getInt("Level");
    }

    // ---- 영혼 발사 ----

    @Override
    boolean canUseSkill(ItemStack stack) {
        return super.canUseSkill(stack) && souls(stack) > 0;
    }

    @Override
    int skill(Player player, ItemStack stack) {
        int souls = souls(stack);
        setSouls(stack, 0);
        List<LivingEntity> targets = Foes.around(player, player.position(), SHOOT_RANGE);
        targets.removeIf(foe -> !player.hasLineOfSight(foe));
        Vec3 look = player.getLookAngle();
        targets.sort(Comparator.comparingDouble(foe -> -Foes.middle(foe).subtract(player.getEyePosition()).normalize().dot(look)));
        targets = targets.subList(0, Math.min(3, targets.size()));
        float damage = 6 + 2 * MythGear.rank(stack);
        for (int i = 0; i < souls; i++) {
            LivingEntity target = targets.isEmpty() ? null : targets.get(i % targets.size());
            Vec3 place = target != null ? target.position() : player.position().add(look.multiply(1, 0, 1).normalize().scale(8));
            int leave = i * 3, flight = 12;
            Stage.show(Scene.SOUL_SHOT, player, target, flight / 20.0, i, List.of(place));
            TickEndQueue.add(leave + flight, () -> burst(player, stack, target != null && target.isAlive() ? target.position() : place, damage));
        }
        player.level().playSound(null, player.blockPosition(), ModSounds.HADES_SCYTHE_SHOT, SoundSource.PLAYERS, 1, 1);
        return SHOOT_COOLDOWN;
    }

    private static void burst(Player player, ItemStack stack, Vec3 place, float damage) {
        Stage.showAt(Scene.SOUL_BURST, player, place, 0, BURST_RANGE);
        player.level().playSound(null, place.x, place.y, place.z, ModSounds.HADES_SCYTHE_BURST, SoundSource.PLAYERS, 0.8F, 0.9F + player.getRandom().nextFloat() * 0.2F);
        for (LivingEntity foe : Foes.around(player, place.add(0, 1, 0), BURST_RANGE)) MythDamage.strike(player, stack, foe, damage);
    }

    // ---- 저승문 ----

    @Override
    void ultimate(Player player, ItemStack stack) {
        // 문은 등 뒤에서 솟고, 죽은 좀비가 앞으로 걸어 나온다.
        Vec3 front = Vec3.directionFromRotation(0, player.getYRot());
        Vec3 gate = player.position().subtract(front.scale(GATE_BEHIND));
        Stage.showFrom(Scene.GATE, player, player.position(), player.position().add(front), (GATE_OPEN_TICKS + GATE_TICKS) / 20.0, 0, List.of());
        player.level().playSound(null, gate.x, gate.y, gate.z, ModSounds.HADES_SCYTHE_GATE, SoundSource.PLAYERS, 1.5F, 1);
        ListTag dead = dead(stack);
        dead.sort(Comparator.comparingInt(tag -> -power((CompoundTag) tag)));
        int count = MythGear.level(stack) >= MAX_LEVEL ? 6 : 4;
        for (int i = 0; i < count; i++) {
            CompoundTag body = i < dead.size() ? dead.getCompound(i) : new CompoundTag();
            Vec3 side = new Vec3(-front.z, 0, front.x).scale(((i % 3) - 1) * 0.9);
            TickEndQueue.add(GATE_OPEN_TICKS + i * 6, () -> {
                if (!player.isAlive()) return;
                Vec3 place = gate.add(side).add(front.scale(0.6));
                if (!canStand(player, place)) place = player.position();
                Revenant.raise(player, place, body, GATE_TICKS, MythGear.rank(stack));
            });
        }
    }

    /** 벽 속이거나 낭떠러지면 false. 그때는 주인 곁에서 나온다. */
    private static boolean canStand(Player player, Vec3 place) {
        AABB body = MythItems.REVENANT.get().getDimensions().makeBoundingBox(place);
        return player.level().noCollision(body) && !player.level().noCollision(body.expandTowards(0, -3, 0));
    }

    // ---- 죽음 버티기 ----

    /** 영혼 다섯 개가 죽을 피해를 한 번 막는다. */
    public static boolean endure(Player player) {
        ItemStack stack = MythGear.held(player, MythItems.HADES_SCYTHE.get());
        if (stack.isEmpty() || souls(stack) < MAX_SOULS) return false;
        setSouls(stack, 0);
        player.setHealth(Math.max(1, player.getMaxHealth() * 0.2F));
        player.invulnerableTime = 40;
        Stage.show(Scene.ENDURE, player);
        player.level().playSound(null, player.blockPosition(), ModSounds.HADES_SCYTHE_ENDURE, SoundSource.PLAYERS, 1, 1);
        return true;
    }
}
