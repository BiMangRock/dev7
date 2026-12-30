package levelzombies.ability;

import levelzombies.data.Kind;
import levelzombies.data.ZombieData;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.Zombie;

import java.util.EnumSet;
import java.util.Set;

import static levelzombies.ability.Abilities.add;

/** 정해진 종류의 좀비만 뽑는 능력. 수치만 있는 것은 쓰는 곳에서 레벨을 읽는다. */
public final class KindAbilities {
    private static final Set<Kind> THROWERS = EnumSet.of(Kind.TRIDENT, Kind.STORM_TRIDENT);
    private static final Set<Kind> HORSEMEN = EnumSet.of(Kind.HORSEMAN);

    // ---- 삼지창 ----
    public static final Ability TRIDENT_VOLLEY = add(new Exclusive("trident_volley", EnumSet.of(Kind.STORM_TRIDENT)));
    public static final Ability THROW_DAMAGE = add(new Exclusive("throw_damage", THROWERS));
    public static final Ability RANGE = add(new Exclusive("range", THROWERS));
    public static final Ability QUICK_AIM = add(new Exclusive("quick_aim", THROWERS));
    public static final Ability LIGHTNING = add(new Exclusive("lightning", THROWERS));
    public static final Ability PIERCE = add(new Exclusive("pierce", THROWERS));

    // ---- 기마병 ----
    public static final Ability PRECISE_SHOT = add(new Exclusive("precise_shot", HORSEMEN));
    public static final Ability RAPID_VOLLEY = add(new Exclusive("rapid_volley", HORSEMEN));
    public static final Ability WAR_HORSE = add(new Exclusive("war_horse", HORSEMEN) {
        @Override
        public boolean canDraw(Zombie zombie, ZombieData data) {
            return data.horseState() != ZombieData.HORSE_LOST && super.canDraw(zombie, data);
        }

        @Override
        public void onGain(Zombie zombie, ZombieData data, int lv) {
            Mount.refresh(zombie, data);
        }
    });

    /** 같은 편도 공격한다. 맞은 좀비가 반격하는 것은 게임의 원래 행동이다. */
    public static final Ability CRUELTY = add(new Ability("cruelty", Tier.HIGH, 1) {
        private static final double RANGE = 8;

        @Override
        public boolean canDraw(Zombie zombie, ZombieData data) {
            return (THROWERS.contains(data.kind()) || HORSEMEN.contains(data.kind())) && super.canDraw(zombie, data);
        }

        @Override
        public void onSecond(Zombie zombie, ZombieData data, int lv) {
            LivingEntity target = zombie.getTarget();
            if (target != null && target.isAlive() || zombie.isNoAi()) return;
            Zombie prey = zombie.level().getNearestEntity(Zombie.class, TargetingConditions.forCombat().range(RANGE), zombie,
                    zombie.getX(), zombie.getY(), zombie.getZ(), zombie.getBoundingBox().inflate(RANGE));
            if (prey == null || prey == zombie || prey.getUUID().equals(data.owner())) return;
            zombie.setTarget(prey);
        }
    });

    private static class Exclusive extends Ability {
        private final Set<Kind> kinds;

        private Exclusive(String id, Set<Kind> kinds) {
            super(id, Tier.SPECIAL, 5);
            this.kinds = kinds;
        }

        @Override
        public boolean canDraw(Zombie zombie, ZombieData data) {
            return kinds.contains(data.kind()) && super.canDraw(zombie, data);
        }
    }

    private KindAbilities() {
    }

    static void init() {
    }
}
