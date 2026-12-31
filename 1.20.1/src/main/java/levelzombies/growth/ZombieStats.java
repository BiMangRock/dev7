package levelzombies.growth;

import levelzombies.ability.Stats;
import levelzombies.data.ZombieData;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;

import java.util.UUID;

/** 레벨과 능력에서 나온 수치를 좀비에게 적용한다. 몇 번을 불러도 결과가 같다. */
public final class ZombieStats {
    /** 게임이 허용하는 최대 체력. 넘는 부분은 받는 피해를 줄여서 처리한다. */
    public static final double GAME_HEALTH_LIMIT = 1024;
    public static final double HEALTH_LIMIT = 4096;
    private static final double SPEED_LIMIT = 1;
    private static final double ATTACK_LIMIT = 2;
    private static final double CAPTAIN_HEALTH = 6;
    private static final double CAPTAIN_SIZE = 1.6;

    private static final UUID ID = UUID.fromString("6f1a9d0e-6a0c-4f0e-9d53-2f0f2f6f7a11");
    private static final UUID PERCENT_ID = UUID.fromString("0f2f0a43-3b1f-4c55-8a5e-9a3a4d2c7b22");

    private ZombieStats() {
    }

    public static void refresh(Zombie zombie, ZombieData data) {
        // 분신은 본체에게서 복사한 수치를 그대로 쓴다.
        if (data.decoy() > 0) return;
        Stats stats = new Stats();
        data.forEachAbility((ability, lv) -> ability.addStats(stats, data, lv));

        data.forEachBoost((boost, lv) -> boost.addStats(stats, lv));
        stats.healthMultiplier *= 1 + 0.1 * data.masterBone();
        stats.attackPercent += 0.1 * data.masterClaw();
        if (data.command > 0) {
            stats.attack += data.command;
            stats.speedPercent += 0.05 + 0.05 * data.command;
        }

        if (data.captain() > 0) {
            stats.healthMultiplier *= CAPTAIN_HEALTH * (1 + 0.5 * (data.captain() - 1));
            stats.attackPercent += 0.3;
            stats.knockbackResistance += 1;
            stats.bodyScale = Math.max(1, stats.bodyScale) * CAPTAIN_SIZE;
        }

        stats.bodyScale *= data.grudge.size() * data.fellows.size();

        if (data.isRaging()) stats.speedPercent += Math.min(0.5, 0.05 * data.rageStage());
        data.attackBonus = stats.attack;
        data.attackPercent = Math.min(stats.attackPercent, ATTACK_LIMIT);

        set(zombie, Attributes.ATTACK_DAMAGE, ID, stats.attack, Operation.ADDITION);
        set(zombie, Attributes.ATTACK_DAMAGE, PERCENT_ID, Math.min(stats.attackPercent, ATTACK_LIMIT), Operation.MULTIPLY_BASE);
        set(zombie, Attributes.MOVEMENT_SPEED, PERCENT_ID, Math.min(stats.speedPercent, SPEED_LIMIT), Operation.MULTIPLY_BASE);
        set(zombie, Attributes.ARMOR, ID, stats.armor, Operation.ADDITION);
        set(zombie, Attributes.KNOCKBACK_RESISTANCE, ID, stats.knockbackResistance, Operation.ADDITION);
        set(zombie, Attributes.ATTACK_KNOCKBACK, ID, stats.knockback, Operation.ADDITION);
        data.setBodyScale((float) stats.bodyScale);
        setMaxHealth(zombie, data, maxHealth(data, stats));
    }

    /** 게임 상한과 상관없이 원래 되어야 할 최대 체력 */
    static double maxHealth(ZombieData data, Stats stats) {
        double health = data.birthHealth() * (1 + stats.healthPercent) + (data.level() - 1) + stats.health + data.fellows.health() + data.absorbedHealth();
        return Math.min(HEALTH_LIMIT, health * Math.pow(1.5, data.promotions()) * stats.healthMultiplier + stats.copiedHealth);
    }

    /** 현재 체력은 채우지 않고 최대 체력만 바꾼다. */
    private static void setMaxHealth(Zombie zombie, ZombieData data, double wanted) {
        double shownHealth = zombie.getHealth() * (double) data.healthScale();
        double real = Math.min(GAME_HEALTH_LIMIT, wanted);

        AttributeInstance attribute = zombie.getAttribute(Attributes.MAX_HEALTH);
        attribute.removeModifier(PERCENT_ID);
        double withoutUs = attribute.getValue();
        set(zombie, Attributes.MAX_HEALTH, PERCENT_ID, real / withoutUs - 1, Operation.MULTIPLY_TOTAL);

        double scale = wanted / real;
        data.setHealthScale((float) scale);
        zombie.setHealth((float) (shownHealth / scale));
    }

    private static void set(Zombie zombie, Attribute type, UUID id, double amount, Operation operation) {
        AttributeInstance attribute = zombie.getAttribute(type);
        if (attribute == null) return;
        attribute.removeModifier(id);
        if (amount != 0) {
            attribute.addPermanentModifier(new AttributeModifier(id, "levelzombies", amount, operation));
        }
    }
}
