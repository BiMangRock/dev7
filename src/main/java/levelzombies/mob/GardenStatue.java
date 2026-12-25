package levelzombies.mob;

import levelzombies.ModSounds;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.ToolActions;

import javax.annotation.Nullable;
import java.util.UUID;
import java.util.function.Supplier;

/** 석상 정원에 서 있는 사람. 곡괭이로 다섯 번 캐면 풀려나거나, 부서지거나, 끄떡없다. */
public class GardenStatue extends Mob {
    /** 석상의 주인과 풀려났을 때의 선물, 부서졌을 때의 유품 */
    public enum Person {
        HUNTER("hunter", () -> new ItemStack(Items.ARROW, 16), () -> new ItemStack(Items.ARROW, 8)),
        BRIDE("bride", () -> new ItemStack(Items.GOLDEN_APPLE), () -> new ItemStack(Items.EMERALD, 3)),
        VETERAN("veteran", () -> new ItemStack(Items.EXPERIENCE_BOTTLE, 6), () -> new ItemStack(Items.IRON_INGOT, 4)),
        /** 신부의 약혼자. 언제나 너무 오래되었다. */
        GROOM("groom", () -> ItemStack.EMPTY, () -> new ItemStack(Items.DIAMOND));

        public final String id;
        private final Supplier<ItemStack> gift;
        private final Supplier<ItemStack> relic;

        Person(String id, Supplier<ItemStack> gift, Supplier<ItemStack> relic) {
            this.id = id;
            this.gift = gift;
            this.relic = relic;
        }
    }

    public enum Fate {
        /** 아직 살아 있어서 풀어 줄 수 있다. */
        ALIVE,
        /** 너무 오래되어 부서진다. */
        OLD,
        /** 속까지 돌이라 깰 수 없다. 하드에만 있다. */
        SOLID
    }

    public enum State {
        STANDING(0), FREEING(60), TALKING(80), FREED(300), CRUMBLING(60), RELIC(0);

        private final int ticks;

        State(int ticks) {
            this.ticks = ticks;
        }
    }

    private static final EntityDataAccessor<Integer> PERSON = SynchedEntityData.defineId(GardenStatue.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FATE = SynchedEntityData.defineId(GardenStatue.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(GardenStatue.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HITS = SynchedEntityData.defineId(GardenStatue.class, EntityDataSerializers.INT);

    public static final int HITS_NEEDED = 5;
    /** 이보다 서둘러 때리면 세지 않는다. */
    private static final int CAREFUL_TICKS = 10;
    private static final int HEARTBEAT_TICKS = 36;
    private static final double HEARTBEAT_RANGE = 6;
    private static final double TALK_RANGE = 24;
    private static final EntityDimensions RELIC_SIZE = EntityDimensions.scalable(0.8F, 0.5F);

    /** 이 정원의 메두사 */
    @Nullable
    private UUID owner;
    private int stateStart;
    private long minedAt;

    public GardenStatue(EntityType<? extends GardenStatue> type, Level level) {
        super(type, level);
        setNoAi(true);
        setPersistenceRequired();
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(PERSON, 0);
        entityData.define(FATE, 0);
        entityData.define(STATE, 0);
        entityData.define(HITS, 0);
    }

    void setUp(Person person, Fate fate, Medusa medusa) {
        entityData.set(PERSON, person.ordinal());
        entityData.set(FATE, fate.ordinal());
        owner = medusa.getUUID();
    }

    @Nullable
    UUID owner() {
        return owner;
    }

    public Person person() {
        return Person.values()[entityData.get(PERSON)];
    }

    public Fate fate() {
        return Fate.values()[entityData.get(FATE)];
    }

    public State state() {
        return State.values()[entityData.get(STATE)];
    }

    public int stateStart() {
        return stateStart;
    }

    public int hits() {
        return entityData.get(HITS);
    }

    private void start(State state) {
        entityData.set(STATE, state.ordinal());
        stateStart = tickCount;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (!STATE.equals(key)) return;
        refreshDimensions();
        if (level.isClientSide) stateStart = tickCount;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return entityData != null && state() == State.RELIC ? RELIC_SIZE : super.getDimensions(pose);
    }

    @Override
    protected Component getTypeName() {
        return new TranslatableComponent("levelzombies.statue." + person().id);
    }

    // ---- 캐기 ----

    /** 왼쪽 클릭. 평범한 공격으로는 이어지지 않는다. */
    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        if (!level.isClientSide && attacker instanceof Player player && state() == State.STANDING) mine(player);
        return true;
    }

    private void mine(Player player) {
        ItemStack tool = player.getMainHandItem();
        long now = level.getGameTime();
        if (!tool.canPerformAction(ToolActions.PICKAXE_DIG)) {
            clink(player, "levelzombies.statue.need_pickaxe");
        } else if (fate() == Fate.SOLID) {
            clink(player, "levelzombies.statue.solid");
        } else if (now - minedAt < CAREFUL_TICKS) {
            clink(player, "levelzombies.statue.careful");
        } else {
            minedAt = now;
            tool.hurtAndBreak(1, player, broken -> broken.broadcastBreakEvent(EquipmentSlot.MAINHAND));
            entityData.set(HITS, hits() + 1);
            playSound(ModSounds.STATUE_CHIP, 1, 0.9F + 0.05F * hits());
            dust(15);
            if (hits() < HITS_NEEDED) return;
            boolean alive = fate() == Fate.ALIVE;
            start(alive ? State.FREEING : State.CRUMBLING);
            playSound(alive ? ModSounds.STATUE_FREE : ModSounds.STONE_BREAK, 1, 1);
        }
    }

    /** 튕겨 나온다. */
    private void clink(Player player, String message) {
        level.playSound(null, blockPosition(), ModSounds.STATUE_CLINK, SoundSource.NEUTRAL, 1, 1);
        player.displayClientMessage(new TranslatableComponent(message), true);
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide) return;
        State state = state();
        if (state == State.STANDING) {
            if (fate() == Fate.ALIVE && tickCount % HEARTBEAT_TICKS == 0 && level.hasNearbyAlivePlayer(getX(), getY(), getZ(), HEARTBEAT_RANGE)) {
                level.playSound(null, blockPosition(), ModSounds.HEARTBEAT, SoundSource.NEUTRAL, 0.7F, 1);
            }
            return;
        }
        int age = tickCount - stateStart;
        if (state == State.FREEING && age == 10) dust(60);
        if (state == State.CRUMBLING && (age == 15 || age == 20 || age == 26 || age == 34)) {
            dust(25);
        }
        if (state.ticks == 0 || age < state.ticks) return;
        switch (state) {
            case FREEING -> {
                start(State.TALKING);
                say();
            }
            case TALKING -> {
                start(State.FREED);
                give(person().gift.get());
            }
            case CRUMBLING -> start(State.RELIC);
            case FREED -> {
                spawnAnim();
                discard();
            }
            default -> {
            }
        }
    }

    // ---- 사연과 유품 ----

    private void say() {
        Component line = new TranslatableComponent("chat.type.text", getDisplayName(), new TranslatableComponent("levelzombies.statue." + person().id + ".story"));
        for (Player player : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(TALK_RANGE))) player.displayClientMessage(line, false);
        playSound(SoundEvents.VILLAGER_AMBIENT, 1, person() == Person.BRIDE ? 1.3F : 0.8F);
    }

    private void give(ItemStack stack) {
        if (!stack.isEmpty()) spawnAtLocation(stack, 0.5F);
        playSound(SoundEvents.VILLAGER_YES, 1, person() == Person.BRIDE ? 1.3F : 0.8F);
    }

    /** 유품을 줍거나, 풀려난 사람의 이야기를 다시 듣는다. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        State state = state();
        if (hand != InteractionHand.MAIN_HAND || state != State.RELIC && state != State.FREED) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (state == State.FREED) {
            start(State.FREED);
            say();
        } else {
            spawnAtLocation(person().relic.get());
            spawnAtLocation(note());
            level.playSound(null, blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.6F, 0.8F);
            discard();
        }
        return InteractionResult.SUCCESS;
    }

    private ItemStack note() {
        ItemStack note = new ItemStack(Items.PAPER);
        note.setHoverName(new TranslatableComponent("levelzombies.statue." + person().id + ".note_name"));
        ListTag lines = new ListTag();
        lines.add(StringTag.valueOf(Component.Serializer.toJson(new TranslatableComponent("levelzombies.statue." + person().id + ".note"))));
        note.getOrCreateTagElement("display").put("Lore", lines);
        return note;
    }

    private void dust(int count) {
        ((ServerLevel) level).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()),
                getX(), getY(0.5), getZ(), count, getBbWidth() / 2, getBbHeight() / 3, getBbWidth() / 2, 0.05);
    }

    // ---- 석상답게 ----

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return source.isBypassInvul() && super.hurt(source, amount);
    }

    @Override
    public boolean canBeCollidedWith() {
        return isAlive() && state() == State.STANDING;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean canBeLeashed(Player player) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Person", entityData.get(PERSON));
        tag.putInt("Fate", entityData.get(FATE));
        tag.putInt("State", entityData.get(STATE));
        tag.putInt("Hits", hits());
        if (owner != null) tag.putUUID("Owner", owner);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(PERSON, tag.getInt("Person") % Person.values().length);
        entityData.set(FATE, tag.getInt("Fate") % Fate.values().length);
        entityData.set(STATE, tag.getInt("State") % State.values().length);
        entityData.set(HITS, tag.getInt("Hits"));
        if (tag.hasUUID("Owner")) owner = tag.getUUID("Owner");
        // 석상은 늘 가만히 서 있다. /summon으로 불러도 그렇다.
        setNoAi(true);
        setPersistenceRequired();
    }
}
