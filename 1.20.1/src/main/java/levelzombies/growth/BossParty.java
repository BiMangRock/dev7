package levelzombies.growth;

import levelzombies.LevelZombies;
import levelzombies.dawn.DawnPriest;
import levelzombies.jack.Jack;
import levelzombies.lord.DeadLord;
import levelzombies.mob.Chloris;
import levelzombies.mob.ChlorisMirage;
import levelzombies.mob.Medusa;
import levelzombies.mob.ShadeMedusa;
import levelzombies.myth.MythConfig;
import levelzombies.myth.MythItems;
import levelzombies.relic.RelicItems;
import levelzombies.reward.DawnRelic;
import levelzombies.scroll.ScrollItems;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** 보스 가까이에 있는 사람이 한 명 늘 때마다 보스의 체력과 보상의 양이 한 배씩 늘어난다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class BossParty {
    public static final double RANGE = 40;
    private static final UUID ID = UUID.fromString("5d6f0f2e-6d5c-4d0b-9f0e-3b8f8f2f6c11");
    private static final String KEY = "LevelZombiesParty";
    private static final String CHARMED = "LevelZombiesCharmed";
    /** 하드 보스를 처음 잡은 뒤에 부적이 나올 확률 */
    private static final float CHARM_CHANCE = 0.25F;

    private BossParty() {
    }

    /** 사람 수를 세는 보스. 분신과 그림자는 아니다. */
    public static boolean counts(LivingEntity entity) {
        return entity instanceof Medusa && !(entity instanceof ShadeMedusa) || entity instanceof Chloris && !(entity instanceof ChlorisMirage)
                || entity instanceof Jack && !ForgeRegistries.ENTITY_TYPES.getKey(entity.getType()).getPath().equals("jack_clone") || entity instanceof DeadLord || entity instanceof DawnPriest;
    }

    /** 이 싸움에 가장 많이 모였던 사람의 수 */
    public static int size(LivingEntity boss) {
        return Math.max(1, boss.getPersistentData().getCompound(KEY).getInt("Size"));
    }

    /** 원래 되어야 할 체력 / 실제 체력. 게임 상한 1024를 넘을 때만 1보다 크다. */
    private static float lack(LivingEntity boss) {
        CompoundTag data = boss.getPersistentData().getCompound(KEY);
        return data.contains("Lack") ? Math.max(1, data.getFloat("Lack")) : 1;
    }

    public static List<ServerPlayer> near(LivingEntity boss) {
        return ((ServerLevel) boss.level()).players().stream().filter(player -> player.isAlive() && !player.isSpectator() && !player.isCreative() && player.distanceToSqr(boss) <= RANGE * RANGE).toList();
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent event) {
        LivingEntity boss = event.getEntity();
        if (boss.tickCount % 20 != 1 || boss.level().isClientSide || !counts(boss) || !boss.isAlive()) return;
        update(boss, Math.max(size(boss), near(boss).size()));
    }

    /** 사람이 늘면 이미 깎은 만큼은 그대로 두고 체력만 더한다. 사람이 줄어도 줄어들지 않는다. 설정의 체력 배율도 여기서 곱한다. */
    public static void update(LivingEntity boss, int size) {
        int before = size(boss);
        double times = size * MythConfig.BOSS_HEALTH.get();
        AttributeInstance attribute = boss.getAttribute(Attributes.MAX_HEALTH);
        if (times == 1 && attribute.getModifier(ID) == null) return;
        float health = boss.getHealth(), most = boss.getMaxHealth(), oldLack = lack(boss);
        AttributeModifier old = attribute.getModifier(ID);
        double base = most / (old == null ? 1 : 1 + old.getAmount());
        double wanted = base * times, real = Math.min(ZombieStats.GAME_HEALTH_LIMIT, wanted);
        float lack = (float) (wanted / real);
        if (size == before && Math.abs(real - most) < 0.5) return;
        attribute.removeModifier(ID);
        attribute.addPermanentModifier(new AttributeModifier(ID, "levelzombies.party", real / base - 1, AttributeModifier.Operation.MULTIPLY_TOTAL));
        CompoundTag data = new CompoundTag();
        data.putInt("Size", size);
        data.putFloat("Lack", lack);
        boss.getPersistentData().put(KEY, data);
        // 보스가 모습을 바꾸거나 설정이 바뀌었을 뿐이면 비율을 지킨다.
        double dealt = (most - health) * oldLack;
        boss.setHealth((float) (size == before ? health / most * real : Math.max(1, (wanted - dealt) / lack)));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent event) {
        if (!event.getEntity().level().isClientSide && counts(event.getEntity())) event.setAmount(event.getAmount() / lack(event.getEntity()));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHeal(LivingHealEvent event) {
        if (!event.getEntity().level().isClientSide && counts(event.getEntity())) event.setAmount(event.getAmount() / lack(event.getEntity()));
    }

    // ---- 보상 ----

    /** 여명 교단은 이미 한 사람마다 따로 준다. */
    private static int share(LivingEntity boss) {
        return counts(boss) && !(boss instanceof DawnPriest) ? size(boss) : 1;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onExperience(LivingExperienceDropEvent event) {
        if (!event.getEntity().level().isClientSide) event.setDroppedExperience(event.getDroppedExperience() * share(event.getEntity()));
    }

    /** 다른 전리품이 모두 정해진 뒤에 양만 늘린다. 유물처럼 하나뿐인 것은 늘지 않는다. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDrops(LivingDropsEvent event) {
        LivingEntity boss = event.getEntity();
        int share = boss.level().isClientSide ? 1 : share(boss);
        if (share > 1) event.getDrops().addAll(more(event.getDrops(), share));
        if (!boss.level().isClientSide) charms(event, boss);
    }

    private static List<ItemEntity> more(Iterable<ItemEntity> drops, int share) {
        List<ItemEntity> more = new ArrayList<>();
        for (ItemEntity drop : drops) {
            ItemStack stack = drop.getItem();
            if (isSingle(stack)) continue;
            for (int left = stack.getCount() * (share - 1); left > 0; ) {
                ItemStack one = stack.copy();
                one.setCount(Math.min(left, stack.getMaxStackSize()));
                left -= one.getCount();
                ItemEntity item = new ItemEntity(drop.level(), drop.getX(), drop.getY(), drop.getZ(), one);
                item.setDefaultPickUpDelay();
                item.setUnlimitedLifetime();
                more.add(item);
            }
        }
        return more;
    }

    private static boolean isSingle(ItemStack stack) {
        return stack.isDamageableItem() || RelicItems.relics().contains(stack.getItem()) || stack.is(RelicItems.TOKEN.get()) || stack.getItem() instanceof DawnRelic
                || stack.is(ScrollItems.BLOOD_FLOWER.get()) || stack.is(ScrollItems.MERCY_FLOWER.get()) || ForgeRegistries.ITEMS.getKey(stack.getItem()).getPath().startsWith("sprout");
    }

    // ---- 헤파이스토스의 부적 ----

    /** 하드 보스를 처음 잡은 사람에게는 반드시, 그 뒤로는 25%로 나온다. */
    private static void charms(LivingDropsEvent event, LivingEntity boss) {
        if (!counts(boss) || !ForgeRegistries.ENTITY_TYPES.getKey(boss.getType()).getPath().endsWith("_hard")) return;
        List<ServerPlayer> winners = new ArrayList<>(near(boss));
        if (boss.getKillCredit() instanceof ServerPlayer killer && !winners.contains(killer)) winners.add(killer);
        for (ServerPlayer player : winners) {
            CompoundTag kept = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
            boolean first = !kept.getBoolean(CHARMED);
            if (!first && player.getRandom().nextFloat() >= CHARM_CHANCE) continue;
            kept.putBoolean(CHARMED, true);
            player.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
            ItemEntity item = new ItemEntity(boss.level(), boss.getX(), boss.getY(0.5), boss.getZ(), new ItemStack(MythItems.CHARM.get()));
            item.setTarget(player.getUUID());
            item.setDefaultPickUpDelay();
            item.setUnlimitedLifetime();
            event.getDrops().add(item);
        }
    }
}
