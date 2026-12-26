package levelzombies.mob;

import levelzombies.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.UUID;

/** 환각가루가 보여 주는 가짜 클로리스. 진짜를 흉내 내지만 그림자가 없고 아무도 다치게 하지 않는다. 때리면 무작위 가루가 터진다. */
public class ChlorisMirage extends HardChloris {
    private static final int LIFE_TICKS = 200;
    private static final Powder[] INSIDE = {Powder.SLEEP, Powder.TICKLE, Powder.EMBER};

    @Nullable
    private UUID owner;
    private int copiedStart = -1;

    public ChlorisMirage(EntityType<? extends ChlorisMirage> type, Level level) {
        super(type, level);
        xpReward = 0;
    }

    void copy(HardChloris chloris) {
        owner = chloris.getUUID();
        settle(chloris.soil());
        setWithered(chloris.isWithered());
        // 계절의 색도 같아야 한다.
        setHealth(getMaxHealth() * chloris.getHealth() / chloris.getMaxHealth());
        setTwirls(chloris.twirls());
        yBodyRot = yHeadRot = chloris.getYRot();
        start(Action.NONE);
    }

    boolean isOf(HardChloris chloris) {
        return isAlive() && chloris.getUUID().equals(owner);
    }

    @Override
    protected void customServerAiStep() {
        HardChloris chloris = owner != null && ((ServerLevel) level).getEntity(owner) instanceof HardChloris found && found.isAlive() ? found : null;
        if (chloris == null || tickCount > LIFE_TICKS || chloris.isFlying() || chloris.action() == Action.WARP || !chloris.isAwake()) {
            vanish();
            return;
        }
        setTarget(chloris.getTarget());
        // 드레스가 있고 없는 것으로 가짜를 알아볼 수 없게 한다.
        setGowned(chloris.isGowned());
        setTwirls(chloris.twirls());
        if (chloris.actionStart() != copiedStart) {
            copiedStart = chloris.actionStart();
            start(chloris.action());
        }
    }

    void vanish() {
        burstOfPetals(30);
        playSound(ModSounds.MIRAGE_VANISH, 1, 1);
        discard();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level.isClientSide || !isAlive()) return false;
        if (!source.isBypassInvul() && (!(source.getEntity() instanceof LivingEntity) || source.getEntity() instanceof Enemy)) return false;
        Entity real = owner == null ? null : ((ServerLevel) level).getEntity(owner);
        if (!source.isBypassInvul()) PollenCloud.release(level, position(), INSIDE[random.nextInt(INSIDE.length)], real);
        vanish();
        return true;
    }

    /** 체력바는 진짜에게만 있다. */
    @Override
    public void startSeenByPlayer(ServerPlayer player) {
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }
}
