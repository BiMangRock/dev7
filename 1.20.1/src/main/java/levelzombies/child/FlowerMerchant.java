package levelzombies.child;

import levelzombies.Harm;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.OptionalInt;
import javax.annotation.Nullable;

/** 보스에게서 구해 준 상인. 가끔 꽃수레를 끌고 찾아와 기억의 주문서를 판다. */
public final class FlowerMerchant extends PathfinderMob implements Merchant {
    private static final int STAY_TICKS = 20 * 60 * 8;
    /** 다시 찾아올 때까지 하루에서 이틀 */
    private static final int REST_TICKS = 24000;
    private static final int[] PRICES = {32, 64, 128};
    private static final double NEAR = 48;

    private MerchantOffers offers = new MerchantOffers();
    @Nullable
    private Player customer;
    private int ticksLeft = STAY_TICKS;

    public FlowerMerchant(EntityType<? extends FlowerMerchant> type, Level level) {
        super(type, level);
    }

    static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    // ---- 찾아오기 ----

    /** 1초마다 부른다. 구해 준 적이 있고, 아이의 칸이 다 차지 않았으면 언젠가 온다. */
    static void visit(ServerPlayer player, ChildData data) {
        if (!data.savedTrader || !data.hasChild() || data.room >= ChildData.MOST_ROOM) return;
        long now = player.level().getGameTime();
        if (data.nextVisit == 0) data.nextVisit = now + 1200 + player.getRandom().nextInt(6000);
        if (now < data.nextVisit || !player.level().isDay() || player.getLastHurtByMob() != null || player.level().dimension() != Level.OVERWORLD) return;
        if (arrive(player)) data.nextVisit = now + REST_TICKS + player.getRandom().nextInt(REST_TICKS);
    }

    /** 땅 위의 빈자리를 찾아 나타난다. 찾지 못하면 다음에 다시 해 본다. */
    static boolean arrive(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        if (!level.getEntitiesOfClass(FlowerMerchant.class, player.getBoundingBox().inflate(NEAR)).isEmpty()) return false;
        FlowerMerchant merchant = ChildItems.MERCHANT.get().create(level);
        if (merchant == null) return false;
        for (int i = 0; i < 12; i++) {
            double turn = player.getRandom().nextDouble() * Math.PI * 2, far = 6 + player.getRandom().nextDouble() * 6;
            BlockPos spot = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(player.getX() + Math.sin(turn) * far, 0, player.getZ() + Math.cos(turn) * far));
            if (Math.abs(spot.getY() - player.getY()) > 6 || !level.getFluidState(spot.below()).isEmpty()) continue;
            merchant.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 0, 0);
            if (!level.noCollision(merchant, merchant.getBoundingBox().inflate(2, 0, 2))) continue;
            merchant.setYRot((float) Math.toDegrees(Math.atan2(merchant.getX() - player.getX(), player.getZ() - merchant.getZ())));
            merchant.yBodyRot = merchant.yHeadRot = merchant.getYRot();
            level.addFreshEntity(merchant);
            merchant.playSound(SoundEvents.NOTE_BLOCK_BELL.value(), 1.5F, 1.2F);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, merchant.getX(), merchant.getY(1), merchant.getZ(), 16, 0.8, 0.6, 0.8, 0);
            player.displayClientMessage(Component.translatable("levelzombies.child.merchant_here"), false);
            return true;
        }
        return false;
    }

    /** 수레가 보는 쪽. 상인은 자리를 옮기지 않으므로 몸을 돌려도 처음 그대로다. */
    public float cartYaw() {
        return getYRot();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 10));
        goalSelector.addGoal(2, new RandomLookAroundGoal(this));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        if (customer != null && (!customer.isAlive() || customer.distanceToSqr(this) > 64)) customer = null;
        if (--ticksLeft > 0 || customer != null) return;
        ((ServerLevel) level()).sendParticles(ParticleTypes.POOF, getX(), getY(0.5), getZ(), 14, 0.4, 0.6, 0.4, 0.02);
        discard();
    }

    // ---- 사고팔기 ----

    /** 그 사람의 아이가 지금 넓힐 수 있는 칸 하나만 판다. */
    static MerchantOffers offersFor(ChildData data) {
        MerchantOffers offers = new MerchantOffers();
        int step = data.room - ChildData.FIRST_ROOM;
        if (!data.hasChild() || step >= PRICES.length) return offers;
        ItemStack scroll = new ItemStack(ChildItems.SCROLL_MEMORY.get());
        scroll.getOrCreateTag().putInt("Room", data.room + 1);
        int price = PRICES[step];
        offers.add(new MerchantOffer(new ItemStack(Items.EMERALD, Math.min(64, price)), price > 64 ? new ItemStack(Items.EMERALD, price - 64) : ItemStack.EMPTY, scroll, 1, 0, 0));
        return offers;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !isAlive()) return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer server)) return InteractionResult.SUCCESS;
        if (customer != null) return InteractionResult.CONSUME;
        offers = offersFor(Children.data(player));
        if (offers.isEmpty()) {
            server.displayClientMessage(Component.translatable(Children.data(player).hasChild() ? "levelzombies.child.room_most" : "levelzombies.child.merchant_no_child"), true);
            playSound(SoundEvents.WANDERING_TRADER_NO, 1, 1);
            return InteractionResult.CONSUME;
        }
        customer = player;
        OptionalInt window = server.openMenu(new net.minecraft.world.SimpleMenuProvider((id, inventory, who) -> new net.minecraft.world.inventory.MerchantMenu(id, inventory, this), getDisplayName()));
        if (window.isPresent()) server.sendMerchantOffers(window.getAsInt(), offers, 1, 0, false, false);
        else customer = null;
        return InteractionResult.CONSUME;
    }

    @Override
    public void setTradingPlayer(@Nullable Player player) {
        customer = player;
    }

    @Nullable
    @Override
    public Player getTradingPlayer() {
        return customer;
    }

    @Override
    public MerchantOffers getOffers() {
        return offers;
    }

    @Override
    public void overrideOffers(MerchantOffers offers) {
        this.offers = offers;
    }

    @Override
    public void notifyTrade(MerchantOffer offer) {
        offer.increaseUses();
        playSound(SoundEvents.WANDERING_TRADER_YES, 1, 1);
    }

    @Override
    public void notifyTradeUpdated(ItemStack stack) {
    }

    @Override
    public int getVillagerXp() {
        return 0;
    }

    @Override
    public void overrideXp(int xp) {
    }

    @Override
    public boolean showProgressBar() {
        return false;
    }

    @Override
    public SoundEvent getNotifyTradeSound() {
        return SoundEvents.WANDERING_TRADER_YES;
    }

    @Override
    public boolean isClientSide() {
        return level().isClientSide;
    }

    // ---- 다치지 않는다 ----

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return Harm.isVoid(source) && super.hurt(source, amount);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean canBeLeashed(Player player) {
        return false;
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.WANDERING_TRADER_AMBIENT;
    }
}
