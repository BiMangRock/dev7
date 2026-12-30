package levelzombies.reward;

import levelzombies.ModSounds;
import levelzombies.dawn.Follower.Kind;
import levelzombies.net.Network;
import levelzombies.net.Vision;
import levelzombies.relic.Friend;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/** [여섯 촛불]이 부른 신도. 싸우지 않고 주인을 돕다가 때가 되면 빛으로 돌아간다. 다치지 않는다. */
public final class Acolyte extends Friend {
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(Acolyte.class, EntityDataSerializers.INT);
    /** 마지막으로 도운 때. 동작을 다시 시작하는 데 쓴다. */
    private static final EntityDataAccessor<Integer> ACTS = SynchedEntityData.defineId(Acolyte.class, EntityDataSerializers.INT);
    private static final UUID HASTE = UUID.fromString("7f1d2c55-7a6e-4a53-9f58-8c1b0e6f42d9");
    /** 고해 사제가 다시 씻어 줄 수 있을 때까지 */
    private static final int WASH_AGAIN = 200;

    private int upgrade;
    private int stay = Integer.MAX_VALUE;
    /** 성기사와 순교자가 더 막을 수 있는 수 */
    private int guards;
    private int guardedAt;
    /** 힘을 준 사람. 다른 차원으로 가도 거두어야 하므로 따로 적어 둔다. */
    @Nullable
    private Player served;
    /** 성가대가 준 보호막 가운데 아직 남은 것 */
    private float shield;
    private int washAt;
    private int pureUntil;
    /** 화면 쪽에서 동작이 시작된 때 */
    private int actedAt = -100;

    public Acolyte(EntityType<? extends Acolyte> type, Level level) {
        super(type, level);
    }

    static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MOVEMENT_SPEED, 0.34).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(KIND, 0);
        entityData.define(ACTS, 0);
    }

    public Kind kind() {
        return Kind.values()[entityData.get(KIND)];
    }

    public int actedAt() {
        return actedAt;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ACTS.equals(key)) actedAt = tickCount;
    }

    /** 부르자마자 */
    void begin(Player owner, Kind kind, int upgrade) {
        setOwner(owner);
        served = owner;
        entityData.set(KIND, kind.ordinal());
        this.upgrade = upgrade;
        stay = Powers.ticks(Powers.Candles.stay(upgrade));
        guards = kind == Kind.KNIGHT ? Powers.Candles.blocks(upgrade) : kind == Kind.MARTYR ? Powers.Candles.instead(upgrade) : 0;
    }

    /** 나타난 뒤의 첫 도움 */
    private void arrive(Player owner) {
        switch (kind()) {
            case CHOIR -> {
                shield = (float) Powers.Candles.shield(upgrade);
                owner.setAbsorptionAmount(owner.getAbsorptionAmount() + shield);
                aid(owner, ModSounds.DAWN_CHOIR);
            }
            case BELL -> {
                AttributeInstance speed = owner.getAttribute(Attributes.MOVEMENT_SPEED);
                speed.removeModifier(HASTE);
                speed.addTransientModifier(new AttributeModifier(HASTE, "Dawn bell", Powers.Candles.haste(upgrade), AttributeModifier.Operation.MULTIPLY_TOTAL));
                aid(owner, ModSounds.DAWN_BELL);
            }
            default -> {
            }
        }
    }

    /** 한 번 도왔다고 보여 준다. */
    private void aid(Player owner, SoundEvent sound) {
        entityData.set(ACTS, entityData.get(ACTS) + 1);
        Network.vision((Entity) this, new Vision(Vision.Kind.AID, getId(), owner.getId(), owner.position(), kind().ordinal(), List.of()));
        ModSounds.playRarely(this, sound, 30, 0.7F, 1.1F);
    }

    @Override
    protected void support(Player owner) {
        if (tickCount >= stay) {
            leave();
            return;
        }
        if (tickCount == 10) arrive(owner);
        switch (kind()) {
            case CANDLE -> {
                if (tickCount % 20 != 0 || owner.getHealth() >= owner.getMaxHealth()) return;
                owner.heal((float) Powers.Candles.heal(upgrade));
                aid(owner, ModSounds.DAWN_CANDLE);
            }
            case CHOIR -> shield = Math.min(shield, owner.getAbsorptionAmount());
            case CONFESSOR -> {
                if (tickCount < washAt || owner.getActiveEffects().stream().allMatch(effect -> effect.getEffect().isBeneficial())) return;
                List<MobEffect> bad = owner.getActiveEffects().stream().map(MobEffectInstance::getEffect).filter(effect -> !effect.isBeneficial()).toList();
                bad.forEach(owner::removeEffect);
                washAt = tickCount + WASH_AGAIN;
                pureUntil = tickCount + Powers.ticks(Powers.Candles.pure(upgrade));
                aid(owner, ModSounds.DAWN_CONFESS);
            }
            default -> {
            }
        }
    }

    // ---- 주인에게 일어나는 일 ----

    /** 지금 나쁜 효과를 막아 주고 있는가 */
    boolean purifies() {
        return kind() == Kind.CONFESSOR && tickCount < pureUntil;
    }

    /** 주인이 맞을 공격을 대신 받는다. 더 막을 수 없으면 false */
    boolean guard(Player owner) {
        // 여럿이 한꺼번에 때려도 한 번으로 친다.
        if (guardedAt > 0 && tickCount - guardedAt < 10) return true;
        if (guards <= 0) return false;
        guards--;
        guardedAt = tickCount;
        aid(owner, kind() == Kind.KNIGHT ? ModSounds.DAWN_KNIGHT : ModSounds.DAWN_MARTYR);
        return true;
    }

    /** 주인 곁에 있는 그 신도. 없으면 null */
    @Nullable
    static Acolyte of(Player owner, Kind kind) {
        for (Acolyte one : all(owner)) if (one.kind() == kind) return one;
        return null;
    }

    static List<Acolyte> all(Player owner) {
        return owner.level.getEntitiesOfClass(Acolyte.class, owner.getBoundingBox().inflate(48), one -> one.isAlive() && one.isOwnedBy(owner));
    }

    // ---- 싸우지 않는다 ----

    @Override
    public boolean isPrey(LivingEntity entity) {
        return false;
    }

    @Override
    protected void fight(LivingEntity target) {
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return source.isBypassInvul() && super.hurt(source, amount);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    /** 준 힘을 거두고 빛으로 돌아간다. */
    @Override
    protected void leave() {
        ModSounds.playRarely(this, ModSounds.DAWN_FOLLOWER_ASCEND, 20, 0.6F, 1.2F);
        discard();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level.isClientSide && !isRemoved()) takeBack();
        super.remove(reason);
    }

    private void takeBack() {
        Player owner = served;
        if (owner == null) return;
        if (kind() == Kind.CHOIR && shield > 0) owner.setAbsorptionAmount(Math.max(0, owner.getAbsorptionAmount() - Math.min(shield, owner.getAbsorptionAmount())));
        if (kind() == Kind.BELL) owner.getAttribute(Attributes.MOVEMENT_SPEED).removeModifier(HASTE);
        shield = 0;
    }

    @Override
    protected Component getTypeName() {
        return new TranslatableComponent("levelzombies.acolyte." + kind().id());
    }
}
