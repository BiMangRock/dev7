package levelzombies.mob;

import levelzombies.ModSounds;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.ToolActions;

/** 30초 넘게 굳어 있던 몬스터. 이끼가 끼고 다시는 풀리지 않는다. 곡괭이로 세 번 캐면 들고 가서 세워 둘 수 있다. */
public class OldStatue extends Mob {
    static final String BODY = "Body";
    /** 어떤 몹인지, 어떤 자세인지, 모습을 정하는 몇 가지 */
    private static final EntityDataAccessor<CompoundTag> SHAPE = SynchedEntityData.defineId(OldStatue.class, EntityDataSerializers.COMPOUND_TAG);
    /** 원래 몹에게서 그대로 옮기는 것. 가진 물건이나 능력은 옮기지 않는다. */
    private static final String[] LOOKS = {"IsBaby", "Size", "VillagerData", "Type", "Variant"};
    private static final int HITS_NEEDED = 3;
    private static final int SWING_TICKS = 6;

    private int hits;
    private long minedAt;

    public OldStatue(EntityType<? extends OldStatue> type, Level level) {
        super(type, level);
        setNoAi(true);
        setPersistenceRequired();
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(SHAPE, new CompoundTag());
    }

    /** 굳은 몹을 같은 자리의 석상으로 바꾼다. */
    static void replace(Mob victim, StonePose pose) {
        OldStatue statue = ModMobs.OLD_STATUE.get().create(victim.level);
        if (statue == null) return;
        CompoundTag shape = new CompoundTag();
        CompoundTag all = victim.saveWithoutId(new CompoundTag());
        CompoundTag looks = new CompoundTag();
        for (String key : LOOKS) if (all.contains(key)) looks.put(key, all.get(key));
        shape.putString("Mob", EntityType.getKey(victim.getType()).toString());
        shape.put("Looks", looks);
        shape.put("Pose", pose.save());
        shape.putFloat("Width", victim.getBbWidth());
        shape.putFloat("Height", victim.getBbHeight());
        statue.stand(shape, victim.getX(), victim.getY(), victim.getZ(), pose.body());
        victim.discard();
        victim.level.addFreshEntity(statue);
        statue.playSound(ModSounds.STONE_WAKE, 1, 0.6F);
        statue.dust(24);
    }

    void stand(CompoundTag shape, double x, double y, double z, float yaw) {
        entityData.set(SHAPE, shape.copy());
        refreshDimensions();
        moveTo(x, y, z, yaw, 0);
        yBodyRot = yBodyRotO = yHeadRot = yHeadRotO = yaw;
    }

    public CompoundTag shape() {
        return entityData.get(SHAPE);
    }

    static EntityType<?> typeOf(CompoundTag shape) {
        return EntityType.byString(shape.getString("Mob")).orElse(EntityType.ZOMBIE);
    }

    public EntityType<?> type() {
        return typeOf(shape());
    }

    static Component nameOf(CompoundTag shape) {
        return new TranslatableComponent("levelzombies.statue.of", typeOf(shape).getDescription());
    }

    @Override
    protected Component getTypeName() {
        return nameOf(shape());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SHAPE.equals(key)) refreshDimensions();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        if (entityData == null || !shape().contains("Width")) return super.getDimensions(pose);
        return EntityDimensions.scalable(shape().getFloat("Width"), shape().getFloat("Height"));
    }

    // ---- 캐기 ----

    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        if (!level.isClientSide && attacker instanceof Player player) mine(player);
        return true;
    }

    private void mine(Player player) {
        ItemStack tool = player.getMainHandItem();
        if (!player.getAbilities().instabuild && !tool.canPerformAction(ToolActions.PICKAXE_DIG)) {
            playSound(ModSounds.STATUE_CLINK, 1, 1);
            player.displayClientMessage(new TranslatableComponent("levelzombies.statue.need_pickaxe"), true);
            return;
        }
        if (level.getGameTime() - minedAt < SWING_TICKS) return;
        minedAt = level.getGameTime();
        tool.hurtAndBreak(1, player, broken -> broken.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        playSound(ModSounds.STATUE_CHIP, 1, 0.8F + 0.1F * hits);
        dust(15);
        if (++hits < HITS_NEEDED) return;
        playSound(ModSounds.STONE_BREAK, 1, 1.2F);
        dust(40);
        Stage.show(Scene.SHATTER, this);
        spawnAtLocation(item(shape()));
        discard();
    }

    static ItemStack item(CompoundTag shape) {
        ItemStack stack = new ItemStack(ModMobs.OLD_STATUE_ITEM.get());
        stack.getOrCreateTag().put(BODY, shape.copy());
        return stack;
    }

    @Override
    public ItemStack getPickResult() {
        return item(shape());
    }

    private void dust(int count) {
        ((ServerLevel) level).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MOSSY_COBBLESTONE.defaultBlockState()),
                getX(), getY(0.5), getZ(), count, getBbWidth() / 2, getBbHeight() / 3, getBbWidth() / 2, 0.05);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return source.isBypassInvul() && super.hurt(source, amount);
    }

    /** 스스로 움직이지는 않지만 받치던 땅이 없어지면 떨어진다. */
    @Override
    public void tick() {
        super.tick();
        LongStone.fall(this);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public boolean canBeCollidedWith() {
        return isAlive();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put(BODY, shape());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(SHAPE, tag.getCompound(BODY));
        refreshDimensions();
    }
}
