package levelzombies.myth;

import net.minecraft.world.damagesource.DamageTypes;
import levelzombies.Harm;
import levelzombies.LevelZombies;
import levelzombies.data.ZombieData;
import levelzombies.jack.HardJack;
import levelzombies.jack.Jack;
import levelzombies.jack.JackClone;
import levelzombies.mob.Chloris;
import levelzombies.mob.HardChloris;
import levelzombies.mob.HardMedusa;
import levelzombies.mob.Medusa;
import levelzombies.mob.ModMobs;
import levelzombies.myth.Potential.Option;
import levelzombies.relic.Friend;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Collection;
import java.util.Map;
import net.minecraft.util.RandomSource;
import java.util.WeakHashMap;

/** 신화 무기가 크는 일, 평소 효과, 재료가 떨어지는 일 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class MythEvents {
    private static final float FULL_HIT = 0.8F;
    /** 게이지가 다 차는 피해량 */
    private static final float DAMAGE_PER_GAUGE = 1.6F;
    /** 한 번에 빨아들이는 체력의 최대 */
    private static final float MAX_DRAIN = 2;
    /** 좀비 등급마다 큐브가 나올 확률 */
    private static final double[] CUBE = {0.01, 0.02, 0.04, 0.08, 0.12, 0.2};
    /** 좀비 등급마다 나오는 정수의 평균 개수 */
    private static final double[] ESSENCE = {0.2, 0.35, 0.6, 1, 1.5, 2.5};

    private static final int BONUS_LEVEL = 25;

    private static final Map<Player, Float> STRENGTH = new WeakHashMap<>();

    private MythEvents() {
    }

    // ---- 때리기 ----

    /** 때리는 순간의 힘. 아이템의 hurtEnemy가 불릴 때는 이미 0이 되어 있다. */
    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (!event.getEntity().level().isClientSide) STRENGTH.put(event.getEntity(), event.getEntity().getAttackStrengthScale(0.5F));
    }

    static boolean wasFullHit(Player player) {
        return STRENGTH.getOrDefault(player, 1F) >= FULL_HIT;
    }

    /** 이 피해를 준 신화 무기. 없으면 빈 스택 */
    public static ItemStack weaponOf(DamageSource source) {
        if (source instanceof MythDamage skill) return skill.weapon;
        boolean melee = source.getDirectEntity() instanceof Player && "player".equals(source.getMsgId());
        ItemStack held = melee ? ((Player) source.getDirectEntity()).getMainHandItem() : ItemStack.EMPTY;
        return held.getItem() instanceof MythWeapon ? held : ItemStack.EMPTY;
    }

    @SubscribeEvent
    public static void onBossHurt(LivingHurtEvent event) {
        ItemStack weapon = weaponOf(event.getSource());
        if (!weapon.isEmpty() && Foes.isBoss(event.getEntity())) event.setAmount(event.getAmount() * Potential.more(weapon, Option.BOSS));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide || !(event.getSource().getEntity() instanceof Player player)) return;
        ItemStack weapon = weaponOf(event.getSource());
        // 가축을 때려서는 크지 않는다.
        if (weapon.isEmpty() || !(victim instanceof Enemy) || victim instanceof Revenant) return;
        float dealt = Math.min(event.getAmount(), victim.getHealth());
        MythGear.addExperience(player, weapon, dealt);
        int drain = Potential.sum(weapon, Option.DRAIN);
        if (drain > 0) player.heal(Math.min(MAX_DRAIN, dealt * drain / 100));
        if (!(event.getSource() instanceof MythDamage skill && skill.ultimate)) MythWeapon.addGauge(weapon, dealt / DAMAGE_PER_GAUGE);
    }

    // ---- 죽음 ----

    /** 다른 규칙이 모두 끝난 뒤에 본다. 되살아난 좀비의 영혼은 거두지 않는다. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) return;
        if (victim instanceof Player player && !Harm.isAbsolute(event.getSource()) && HadesScythe.endure(player)) {
            event.setCanceled(true);
            return;
        }
        if (!(event.getSource().getEntity() instanceof Player player) || !(victim instanceof Enemy)) return;
        ItemStack weapon = weaponOf(event.getSource());
        if (weapon.is(MythItems.HADES_SCYTHE.get())) HadesScythe.onKill(player, weapon, victim);
    }

    // ---- 평소 효과 ----

    @SubscribeEvent
    public static void onHurt(LivingAttackEvent event) {
        String kind = event.getSource().getMsgId();
        if (!event.getSource().is(DamageTypes.LIGHTNING_BOLT) && !"lightningBolt".equals(kind) && !"levelzombies.lightning".equals(kind)) return;
        if (!MythGear.held(event.getEntity(), MythItems.ZEUS_SWORD.get()).isEmpty()) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onEffect(MobEffectEvent.Applicable event) {
        MobEffect effect = event.getEffectInstance().getEffect();
        if (effect != MobEffects.POISON && effect != ModMobs.VENOM.get() || !MedusaShield.isHeldBy(event.getEntity())) return;
        event.setResult(Event.Result.DENY);
        if (!event.getEntity().level().isClientSide) MedusaShield.showImmune(event.getEntity());
    }

    /** 비를 맞고 있으면 [제우스의 검]의 게이지가 찬다. */
    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (event.phase != TickEvent.Phase.END || player.level().isClientSide || player.tickCount % 20 != 0) return;
        ItemStack sword = MythGear.held(player, MythItems.ZEUS_SWORD.get());
        if (!sword.isEmpty() && player.level().isRainingAt(player.blockPosition().above())) MythWeapon.addGauge(sword, player.level().isThundering() ? 4 : 2);
    }

    @SubscribeEvent
    public static void onBlock(ShieldBlockEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.getUseItem().getItem() instanceof MedusaShield)) return;
        LivingEntity attacker = event.getDamageSource().getDirectEntity() instanceof LivingEntity living ? living : null;
        MedusaShield.onBlock(player, player.getUseItem(), attacker, event.getBlockedDamage());
    }

    // ---- 떨어지는 재료 ----

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (isKilledByPlayer(event.getEntity(), event.getSource())) addDrops(event.getEntity(), event.getDrops(), event.getLootingLevel());
    }

    public static void addDrops(LivingEntity victim, Collection<ItemEntity> drops, int looting) {
        RandomSource random = victim.getRandom();
        if (victim instanceof HardMedusa) {
            drop(victim, drops, MythItems.fragment(God.MEDUSA), 10 + random.nextInt(5) + random.nextInt(looting + 1));
            drop(victim, drops, MythItems.ESSENCE.get(), 14 + random.nextInt(7));
            drop(victim, drops, MythItems.CUBE.get(), 3);
            return;
        }
        if (victim instanceof Medusa) {
            drop(victim, drops, MythItems.fragment(God.MEDUSA), 4 + random.nextInt(3) + random.nextInt(looting + 1));
            drop(victim, drops, MythItems.ESSENCE.get(), 5 + random.nextInt(4));
            drop(victim, drops, MythItems.CUBE.get(), 1);
            return;
        }
        if (victim instanceof HardChloris chloris) {
            float share = chloris.soil().reward;
            drop(victim, drops, MythItems.fragment(God.APHRODITE), roll(random, share * (10 + random.nextInt(5) + random.nextInt(looting + 1))));
            drop(victim, drops, MythItems.ESSENCE.get(), roll(random, share * (14 + random.nextInt(7))));
            drop(victim, drops, MythItems.CUBE.get(), roll(random, share * 3));
            return;
        }
        if (victim instanceof Chloris chloris) {
            float share = chloris.soil().reward;
            // 꽃과 사랑의 신의 조각. 생활 도구의 재료다.
            drop(victim, drops, MythItems.fragment(God.APHRODITE), roll(random, share * (3 + random.nextInt(3) + random.nextInt(looting + 1))));
            drop(victim, drops, MythItems.ESSENCE.get(), roll(random, share * (5 + random.nextInt(4))));
            drop(victim, drops, MythItems.CUBE.get(), roll(random, share));
            // 심으면 하드가 피어난다.
            drop(victim, drops, ModMobs.BLACK_SEED.get(), 1);
            return;
        }
        if (victim instanceof JackClone) return;
        if (victim instanceof Jack) {
            boolean hard = victim instanceof HardJack;
            drop(victim, drops, MythItems.ESSENCE.get(), (hard ? 16 : 6) + random.nextInt(hard ? 8 : 4) + random.nextInt(looting + 1));
            drop(victim, drops, MythItems.CUBE.get(), hard ? 3 : 1);
            return;
        }
        ZombieData data = ZombieData.ready(victim);
        if (data == null || data.isRewardless()) return;
        double grown = levelBonus(data.level());
        drop(victim, drops, MythItems.ESSENCE.get(), roll(random, ESSENCE[data.grade()] * grown * (1 + 0.15 * looting)));
        drop(victim, drops, MythItems.CUBE.get(), roll(random, CUBE[data.grade()] * grown * (1 + 0.15 * looting)));
        for (God god : God.values()) {
            int level = god.ability() == null ? 0 : data.ownLevel(god.ability());
            // 신화 능력은 드물어서 하나는 반드시 준다.
            if (level > 0) drop(victim, drops, MythItems.fragment(god), 1 + roll(random, 0.25 * (level - 1) + 0.15 * looting));
        }
    }

    /** 저승문의 좀비와 왕관의 부하가 잡은 것도 주인이 잡은 것으로 친다. */
    public static boolean isKilledByPlayer(DamageSource source) {
        Entity killer = source.getEntity();
        return killer instanceof Player && !(killer instanceof FakePlayer) || killer instanceof Revenant revenant && revenant.owner() != null
                || killer instanceof Friend friend && friend.owner() != null;
    }

    /** 마지막이 불이나 독이어도, 조금 전까지 플레이어와 싸우고 있었으면 플레이어가 잡은 것이다. 혼자 햇빛에 탄 것은 아니다. */
    public static boolean isKilledByPlayer(LivingEntity victim, DamageSource source) {
        if (isKilledByPlayer(source) || victim.getKillCredit() instanceof Player player && !(player instanceof FakePlayer)) return true;
        // 불과 독은 게임이 때린 사람을 잊은 뒤까지 탈 수 있다.
        ZombieData data = ZombieData.ready(victim);
        return data != null && data.bounty.isHunted(victim.level().getGameTime());
    }

    /** 레벨이 오를수록 정수와 큐브가 4%씩 더 나온다. 25레벨이면 약 두 배이고 더는 늘지 않는다. */
    public static double levelBonus(int level) {
        return 1 + 0.04 * (Math.min(BONUS_LEVEL, level) - 1);
    }

    /** 평균이 average인 개수 */
    static int roll(RandomSource random, double average) {
        int sure = (int) average;
        return sure + (random.nextDouble() < average - sure ? 1 : 0);
    }

    /** 설정의 배율을 곱한 개수 */
    public static int amount(Item item, int count, RandomSource random) {
        double times = item == MythItems.ESSENCE.get() ? MythConfig.ESSENCE.get() : item == MythItems.CUBE.get() ? MythConfig.CUBE.get()
                : item == ModMobs.BLACK_SEED.get() ? 1 : MythConfig.FRAGMENT.get();
        return times == 1 ? count : roll(random, count * times);
    }

    private static void drop(Entity victim, Collection<ItemEntity> drops, Item item, int count) {
        for (int left = amount(item, count, victim.level().random); left > 0; left -= item.getMaxStackSize()) {
            drops.add(new ItemEntity(victim.level(), victim.getX(), victim.getY(0.4), victim.getZ(), new ItemStack(item, Math.min(left, item.getMaxStackSize()))));
        }
    }

    // ---- 판의 낫이 부른 동물 ----

    @SubscribeEvent
    public static void onBreed(net.minecraftforge.event.entity.living.BabyEntitySpawnEvent event) {
        if (PanSickle.isCalled(event.getParentA()) || PanSickle.isCalled(event.getParentB())) event.setCanceled(true);
    }
}
