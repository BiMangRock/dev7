package levelzombies.child;

import levelzombies.ModSounds;
import levelzombies.ability.CrowdControl;
import levelzombies.growth.TickEndQueue;
import levelzombies.mob.Petrify;
import levelzombies.myth.Foes;
import levelzombies.relic.Friend;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;

/** 아이의 기술이 하는 일. 때리는 때는 도안의 동작에 맞춘 초다. 회복의 2는 하트 한 칸이다. */
final class Fights {
    private static final double SMALL = 3.2;
    private static final double WIDE = 5;
    private static final int EMBERS = 5;
    private static final double FLARE = 2.6;
    /** 보스는 오래 묶을 수 없어서 1초만 느려진다. */
    private static final int BOSS_SLOW = 20;

    private Fights() {
    }

    // ---- 고르기 ----

    /** 지금 쓸 기술. 쓸 것이 없으면 null. 다시 쓸 수 있게 된 히든 기술, 불꽃 기술, 배운 기술, 솜씨로 얻은 기술 차례로 먼저 쓴다. */
    @Nullable
    static Act choose(Child child, ChildData data, LivingEntity target, double far, boolean inReach) {
        Act secret = Secrets.ready(child, data);
        if (secret != null && far < reach(secret, data.form())) return secret;
        if (data.age() == Age.ADULT) {
            // 삐뚤어진 아이는 가끔 제멋대로 다른 것을 한다.
            if (data.form() == Form.WITHER && child.getRandom().nextInt(12) == 0) return child.isReady(Act.TRICK) ? Act.TRICK : null;
            if (data.fire && child.isReady(Act.EMBER) && far < 8) return Act.EMBER;
            List<Act> ready = new ArrayList<>(data.ready());
            ready.removeIf(act -> act == Act.ATTACK || !child.isReady(act) || far > reach(act, data.form()));
            Act learned = ready.stream().filter(act -> act.group == Act.Group.LEARNED).findFirst().orElse(null);
            // 솜씨로 얻은 것은 뒤에 얻은 것이 더 세다.
            if (learned != null) return learned;
            if (!ready.isEmpty()) return ready.stream().max(java.util.Comparator.naturalOrder()).get();
        }
        boolean helper = data.form() == Form.YELLOW;
        if (data.age().isAtLeast(Age.TEEN) && inReach && child.isReady(Act.ATTACK) && !helper && (data.age() != Age.ADULT || data.ready().contains(Act.ATTACK))) return Act.ATTACK;
        if (data.age().isAtLeast(Age.CHILD) && child.isReady(Act.TRICK) && data.form() != Form.YELLOW && far < 10) return Act.TRICK;
        if (data.age().isAtLeast(Age.BABY) && child.isReady(Act.THROW) && !(helper && data.meals > 0) && (data.age() != Age.ADULT || far > 5)) return Act.THROW;
        return data.age() == Age.SPROUT && data.fire && child.isReady(Act.HOP) && far < 8 ? Act.HOP : null;
    }

    private static double reach(Act act, Form form) {
        return switch (act) {
            case EXPERT, MASTER -> form == Form.RED && act == Act.EXPERT || form == Form.RAGE ? 5 : 10;
            case SKILLED -> form == Form.TREE || form == Form.RAGE ? 5 : 10;
            case HOLY, GUARD -> 6;
            case ARROW, STONE -> 14;
            default -> 10;
        };
    }

    /** 주인이 다치면 고쳐 준다. */
    static void care(Child child, ChildData data, Player owner) {
        if (owner.getHealth() >= owner.getMaxHealth() || child.distanceToSqr(owner) > 144) return;
        boolean healer = data.form() == Form.YELLOW && data.meals > 0;
        // 주인이 많이 다쳤으면 싸우지 않을 때에도 달빛 꽃밭을 편다.
        if (Secrets.ready(child, data) == Act.MOON && owner.getHealth() < owner.getMaxHealth() / 2) {
            begin(child, Act.MOON, null);
            return;
        }
        Act act = null;
        if (data.age() == Age.SPROUT) act = data.fire ? null : Act.HOP;
        else if (healer) act = data.age().isAtLeast(Age.TEEN) && child.isReady(Act.ATTACK) ? Act.ATTACK : data.age().isAtLeast(Age.CHILD) && child.isReady(Act.TRICK) ? Act.TRICK : Act.THROW;
        else if (data.form() == Form.RAINBOW && data.age().isAtLeast(Age.CHILD)) act = Act.TRICK;
        else if (!data.fire) act = Act.HOP;
        if (healer && data.age() == Age.ADULT) {
            for (Act better : new Act[]{Act.MASTER, Act.EXPERT, Act.SKILLED, Act.HOLY}) if (data.ready().contains(better) && child.isReady(better)) act = better;
        }
        // 다친 만큼만 서두른다. 살짝 긁힌 것은 어린 기술로 낫게 한다.
        if (act != null && child.isReady(act)) begin(child, act, null);
    }

    // ---- 쓰기 ----

    /** 기술 하나를 쓰는 동안의 정보 */
    private record Cast(Child child, ChildData data, Player owner, Act act, List<LivingEntity> foes, double power, double wide) {
        private LivingEntity foe(int index) {
            return foes.isEmpty() ? null : foes.get(index % foes.size());
        }

        private void at(double seconds, Runnable work) {
            child.after(seconds, work);
        }

        private void hitAt(double seconds, int index, double damage) {
            hitAt(seconds, index, damage, foe -> { });
        }

        private void hitAt(double seconds, int index, double damage, Consumer<LivingEntity> then) {
            LivingEntity foe = foe(index);
            if (foe == null) return;
            at(seconds, () -> {
                if (hit(foe, damage)) then.accept(foe);
            });
        }

        private boolean hit(LivingEntity foe, double damage) {
            boolean hit = child.hit(foe, damage * power * (act.group == Act.Group.HIDDEN && Foes.isBoss(foe) ? 0.5 : 1));
            if (hit && scores()) child.score();
            return hit;
        }

        /** 싸우는 것이 제 일인 모습만 때려서 솜씨가 는다. 화난 여신은 쓰러뜨려야 는다. */
        private boolean scores() {
            return data.form() == Form.RED || data.form() == Form.WITHER || data.form() == Form.RAINBOW;
        }

        private void sweepAt(double seconds, Vec3 center, double range, double damage) {
            sweepAt(seconds, center, range, damage, foe -> { });
        }

        private void sweepAt(double seconds, Vec3 center, double range, double damage, Consumer<LivingEntity> then) {
            at(seconds, () -> {
                for (LivingEntity foe : child.foes(center, range * wide)) if (hit(foe, damage)) then.accept(foe);
            });
        }

        /** 아이의 둘레에 있는 적 모두 */
        private void sweepFrom(double seconds, double range, double damage) {
            at(seconds, () -> {
                for (LivingEntity foe : child.foes(child.position().add(0, 0.8, 0), range * wide)) hit(foe, damage);
            });
        }

        private void sound(double seconds, SoundEvent sound, float pitch) {
            at(seconds, () -> child.say(sound, pitch));
        }

        private void heal(double hearts) {
            Fights.heal(child, owner, hearts * 2 * power);
        }

        /** 주인과, 가까이에 있는 같은 편 모두 */
        private void healAll(double hearts) {
            heal(hearts);
            for (Friend friend : child.level().getEntitiesOfClass(Friend.class, child.getBoundingBox().inflate(7), friend -> friend.isAlive() && friend.owner() == owner)) friend.heal((float) (hearts * 2 * power));
        }

        private Vec3 middle() {
            return foes.isEmpty() ? child.position() : foes.stream().map(LivingEntity::position).reduce(Vec3.ZERO, Vec3::add).scale(1.0 / foes.size());
        }
    }

    static void begin(Child child, Act act, @Nullable LivingEntity target) {
        ChildData data = child.data();
        Player owner = child.owner();
        if (data == null || owner == null) return;
        int level = data.level(act), path = act.group == Act.Group.LEARNED ? data.path(act) : 0;
        double power = child.strength();
        if (act.group == Act.Group.LEARNED) {
            power *= (level >= 1 ? 1.2 : 1) * (path == 1 ? 1.5 : 1) * (act.suits(data.form()) ? 1.3 : 1);
            if (data.form() == Form.RAINBOW) power *= 1.15;
        }
        double wide = path == 2 ? 1.5 : 1;
        List<LivingEntity> foes = new ArrayList<>(child.foes(target == null ? child.position() : target.position(), act.group == Act.Group.HIDDEN ? 12 : 6 * wide));
        if (target != null) {
            foes.remove(target);
            foes.add(0, target);
        }
        if (foes.size() > 6) foes = foes.subList(0, 6);
        double rest = act.rest * (act.group == Act.Group.LEARNED ? (level >= 2 ? 0.75 : 1) * (path == 3 ? 0.5 : 1) : 1);
        child.rest(act, rest);
        if (act.group == Act.Group.HIDDEN) Secrets.used(child, data, owner, act);
        Cast cast = new Cast(child, data, owner, act, foes, power, wide);
        Vec3 toward = target != null ? target.position() : owner.position();
        child.play(act, toward);
        ChildCue.ACT.show(child, act, foes, toward);
        switch (act) {
            case HOP -> hop(cast);
            case THROW -> toss(cast);
            case TRICK -> trick(cast);
            case ATTACK -> attack(cast);
            case SKILLED -> skilled(cast);
            case EXPERT -> expert(cast);
            case MASTER -> master(cast);
            case EMBER -> ember(cast);
            case GHOST, GODDESS, TIME, MOON, TOGETHER -> Secrets.cast(child, act, owner, foes, (seconds, center, range, damage) -> cast.sweepAt(seconds, center, range, damage), cast.middle());
            default -> learned(cast);
        }
    }

    // ---- 도구 ----

    static void heal(Child child, Player owner, double amount) {
        if (owner.getHealth() >= owner.getMaxHealth() || !owner.isAlive() || owner.level() != child.level()) return;
        owner.heal((float) amount);
        ChildData data = child.data();
        if (data != null && (data.form() == Form.YELLOW || data.form() == Form.RAINBOW)) child.score();
        ModSounds.playRarely(child, ModSounds.SUNFLOWER_HEAL, 20, 0.7F, 1.3F);
    }

    static void push(LivingEntity foe, Vec3 from, double power) {
        foe.knockback(power, from.x - foe.getX(), from.z - foe.getZ());
        foe.hurtMarked = true;
    }

    static void hold(LivingEntity foe, int ticks) {
        if (Foes.isBoss(foe)) slow(foe, BOSS_SLOW, 2);
        else CrowdControl.hold(foe, ticks);
    }

    static void slow(LivingEntity foe, int ticks, int level) {
        foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, level, false, false));
        CrowdControl.markSlowed(foe, ticks);
    }

    static void bless(LivingEntity friend, MobEffect effect, int ticks, int level) {
        friend.addEffect(new MobEffectInstance(effect, ticks, level, false, false, true));
    }

    /** 앞이 안 보여서 노리던 상대를 놓친다. */
    private static void blind(LivingEntity foe, int ticks) {
        slow(foe, ticks, 1);
        if (Foes.isBoss(foe) || !(foe instanceof Mob mob)) return;
        for (int i = 0; i < ticks; i += 10) TickEndQueue.add(i, () -> mob.setTarget(null));
    }

    /** 언데드도 걸리는 독. 모두 times번 아프다. */
    private static void venom(Cast cast, LivingEntity foe, double damage, int times) {
        for (int i = 1; i <= times; i++) cast.child.after(0.5 * i, () -> cast.hit(foe, damage));
    }

    /** 불꽃 새싹에게 맞을 때마다 불씨가 쌓이고, 다섯이 되면 불꽃이 피며 터진다. */
    static void kindle(Child child, LivingEntity foe) {
        if (foe.getRemainingFireTicks() < 60) foe.setSecondsOnFire(3);
        int count = child.embers.merge(foe, 1, Integer::sum);
        if (count < EMBERS) return;
        child.embers.remove(foe);
        ChildCue.FLARE.showAt(child, foe);
        child.say(ModSounds.CHLORIS_BURST, 1.5F);
        for (LivingEntity near : child.foes(foe.position(), FLARE)) child.strikeFlare(near, 8 * child.strength());
    }

    /** 달려들어 적 바로 앞까지 간다. */
    private static void dash(Cast cast, double seconds, int index) {
        LivingEntity foe = cast.foe(index);
        if (foe == null) return;
        cast.at(seconds, () -> {
            Child child = cast.child;
            Vec3 gap = foe.position().subtract(child.position());
            double left = gap.horizontalDistance() - 1.4 - foe.getBbWidth() / 2;
            child.aimAt(foe.position());
            if (left <= 0 || left > 9) return;
            Vec3 way = gap.multiply(1, 0, 1).normalize().scale(Math.min(1.6, left * 0.42));
            child.setDeltaMovement(way.x, child.flies() ? gap.y * 0.2 : 0.12, way.z);
        });
    }

    // ---- 자라면서 쓰는 것 ----

    private static void hop(Cast cast) {
        cast.sound(0.5, ModSounds.CHLORIS_FLOWERS, 1.7F);
        if (cast.data.fire) {
            if (cast.foes.isEmpty()) return;
            cast.hitAt(1.1, 0, 1, foe -> foe.setSecondsOnFire(3));
        } else cast.at(0.8, () -> cast.heal(0.5));
    }

    private static void toss(Cast cast) {
        cast.sound(0.45, ModSounds.CHLORIS_THROW, 1.7F);
        Form form = cast.data.meals == 0 ? Form.RED : cast.data.form();
        double damage = form == Form.RAGE ? 2 : cast.data.age() == Age.BABY ? 1.5 : 2;
        if (form == Form.YELLOW) {
            cast.at(0.95, () -> cast.heal(0.5));
            return;
        }
        cast.hitAt(0.95, 0, damage, foe -> {
            if (form == Form.TREE) push(foe, cast.child.position(), 1);
            if (form == Form.WITHER) slow(foe, 40, 1);
        });
        if (form == Form.RAINBOW) cast.at(1.05, () -> cast.heal(0.25));
    }

    private static void trick(Cast cast) {
        Form form = cast.data.form();
        cast.sound(0.7, ModSounds.CHLORIS_THROW, 1.4F);
        switch (form) {
            case RED -> {
                cast.hitAt(1.1, 0, 2.5);
                cast.hitAt(1.35, 1, 2.5);
                cast.hitAt(1.8, 0, 2);
            }
            case YELLOW -> cast.at(1.3, () -> cast.heal(1));
            case TREE -> {
                // 작은 나무가 막아선 자리로는 두 번 밀려난다.
                for (double t : new double[]{1.2, 1.75}) cast.at(t, () -> {
                    Vec3 tree = cast.child.position().add(Vec3.directionFromRotation(0, cast.child.yBodyRot).scale(1.3));
                    for (LivingEntity foe : cast.child.foes(tree, 2.4)) push(foe, cast.child.position(), 0.9);
                });
                cast.hitAt(1.75, 0, 2);
                cast.child.blockUntil = cast.child.tickCount + 60;
            }
            case WITHER -> cast.hitAt(1.25, 0, 2, foe -> blind(foe, 40));
            case RAINBOW -> {
                cast.hitAt(1.17, 0, 2);
                cast.at(1.39, () -> cast.heal(0.5));
                cast.at(1.61, () -> cast.child.blockUntil = cast.child.tickCount + 100);
            }
            case RAGE -> {
                cast.hitAt(1.3, 0, 3);
                cast.hitAt(1.55, 1, 3);
                cast.hitAt(1.7, 2, 3);
            }
        }
    }

    // ---- 기본 공격 ----

    /** 청소년은 어른의 절반만큼 세다. */
    private static void attack(Cast full) {
        Cast cast = full.data.age() == Age.ADULT ? full : new Cast(full.child, full.data, full.owner, full.act, full.foes, full.power * 0.5, full.wide);
        Child child = cast.child;
        switch (cast.data.form()) {
            case RED -> {
                double[] when = {0.56, 0.98, 1.92}, damage = {7, 7, 14};
                for (int i = 0; i < 3; i++) {
                    int turn = i;
                    dash(cast, when[i] - 0.2, 0);
                    cast.sound(when[i] - 0.06, ModSounds.SLASH, 1.3F + 0.1F * i);
                    cast.at(when[i], () -> {
                        for (LivingEntity foe : child.foes(child.position().add(0, 0.8, 0), turn == 2 ? SMALL : 2.8)) cast.hit(foe, damage[turn]);
                    });
                }
            }
            case YELLOW -> {
                cast.sound(1.72, ModSounds.CHLORIS_FLOWERS, 1.3F);
                cast.at(2.2, () -> cast.heal(3));
            }
            case TREE -> {
                child.blockUntil = child.tickCount + 34;
                dash(cast, 0.5, 0);
                cast.sound(1.7, ModSounds.CHLORIS_STOMP, 1.3F);
                cast.at(1.72, () -> {
                    for (LivingEntity foe : child.foes(child.position().add(0, 0.8, 0), SMALL)) {
                        if (cast.hit(foe, 5)) {
                            push(foe, child.position(), 1.5);
                            child.score();
                        }
                    }
                });
            }
            case WITHER -> {
                dash(cast, 0.85, 0);
                cast.sound(1.05, ModSounds.SLASH, 0.9F);
                cast.sweepFrom(1.12, SMALL, 9);
                cast.sound(2.05, ModSounds.CHLORIS_THROW, 1);
                cast.hitAt(2.53, 1, 2, foe -> venom(cast, foe, 2, 3));
            }
            case RAINBOW -> {
                child.allowScore(3);
                cast.sound(0.6, ModSounds.CHLORIS_THROW, 1.5F);
                cast.hitAt(0.95, 0, 4);
                cast.at(1.65, () -> cast.heal(1));
                cast.at(2.35, () -> child.blockUntil = child.tickCount + 160);
                cast.hitAt(2.8, 0, 2);
                cast.hitAt(2.85, 1, 2);
            }
            case RAGE -> {
                cast.sound(1.05, ModSounds.CHLORIS_BURST, 1.2F);
                // 제 체력을 조금 쓴다. 이것 때문에 위험해지지는 않는다.
                cast.at(1.1, () -> {
                    if (child.getHealth() > child.getMaxHealth() * 0.4) child.setHealth(child.getHealth() - 2);
                });
                cast.hitAt(1.76, 0, 12);
                cast.hitAt(2.36, 1, 12);
                cast.hitAt(2.92, 2, 24);
            }
        }
    }

    // ---- 솜씨로 얻는 기술 ----

    private static void skilled(Cast cast) {
        Child child = cast.child;
        switch (cast.data.form()) {
            case RED -> {
                double[] when = {0.62, 0.98, 1.98};
                for (int i = 0; i < 3; i++) {
                    int turn = i;
                    cast.sound(when[i] - 0.06, ModSounds.SLASH, 1.4F);
                    cast.at(when[i], () -> {
                        LivingEntity mark = cast.foe(turn);
                        if (mark != null) line(cast, mark.position(), 10, turn == 2 ? 2 : 1.4, 9, foe -> { });
                    });
                }
            }
            case YELLOW -> {
                cast.sound(1.72, ModSounds.CHLORIS_FLOWERS, 1.1F);
                cast.at(2.3, () -> cast.healAll(3));
            }
            case TREE -> {
                fence(cast);
                cast.sweepFrom(1.72, 4, 6);
            }
            case WITHER -> {
                for (int i = 0; i < 3; i++) cast.hitAt(1.75 + 0.2 * i, i, 8, foe -> slow(foe, 40, 1));
                cast.sound(1.7, ModSounds.CHLORIS_PETAL_TEAR, 0.9F);
            }
            case RAINBOW -> {
                child.allowScore(3);
                for (int i = 0; i < 3; i++) cast.hitAt(0.95 + 0.7 * i, i, 6);
                cast.at(1.65, () -> cast.heal(1.5));
                cast.at(2.35, () -> child.blockUntil = child.tickCount + 200);
            }
            case RAGE -> {
                cast.sound(1.4, ModSounds.CHLORIS_SPIN, 1.2F);
                cast.sweepFrom(1.65, WIDE, 16);
            }
        }
    }

    private static void expert(Cast cast) {
        Child child = cast.child;
        switch (cast.data.form()) {
            case RED -> {
                double[] when = {0.42, 0.72, 1.4, 1.95, 2.35};
                for (int i = 0; i < when.length; i++) {
                    dash(cast, when[i] - 0.18, i / 2);
                    cast.sound(when[i] - 0.05, ModSounds.SLASH, 1.2F + 0.1F * i);
                    cast.sweepFrom(when[i], SMALL, 9);
                }
            }
            case YELLOW -> {
                cast.at(1, () -> cast.healAll(2));
                double[] when = {1.6, 2.05, 2.5};
                for (int i = 0; i < 3; i++) cast.hitAt(when[i], i, 10, foe -> foe.setSecondsOnFire(2));
                cast.at(2.6, () -> cast.healAll(1.5));
            }
            case TREE -> {
                cast.sound(0.7, ModSounds.CHLORIS_RAISE, 1.2F);
                for (int i = 0; i < Math.min(5, cast.foes.size()); i++) {
                    LivingEntity foe = cast.foe(i);
                    cast.at(1.2, () -> {
                        hold(foe, 50);
                        child.score();
                    });
                    cast.hitAt(1.72 + 0.1 * i, i, 6);
                    cast.hitAt(2.3 + 0.1 * i, i, 6);
                }
            }
            case WITHER -> {
                // 제 그림자가 나와 다른 적을 함께 벤다.
                cast.sound(1.05, ModSounds.SLASH, 0.8F);
                cast.sweepFrom(1.12, SMALL, 9);
                cast.hitAt(1.4, 1, 9);
                cast.hitAt(2.2, 1, 9, foe -> venom(cast, foe, 2, 3));
            }
            case RAINBOW -> {
                child.allowScore(3);
                cast.sound(0.6, ModSounds.CHLORIS_BLOOM, 1.5F);
                cast.at(1.6, () -> {
                    for (LivingEntity friend : friends(cast, 9)) {
                        bless(friend, MobEffects.MOVEMENT_SPEED, 160, 1);
                        bless(friend, MobEffects.DAMAGE_RESISTANCE, 160, 0);
                    }
                    cast.heal(1);
                });
                for (int i = 0; i < 3; i++) cast.hitAt(2.2 + 0.2 * i, i, 8);
            }
            case RAGE -> {
                for (int i = 0; i < 3; i++) {
                    int wave = i;
                    cast.sound(1.5 + 0.25 * i, ModSounds.SLASH, 0.9F + 0.15F * i);
                    cast.sweepFrom(1.7 + 0.25 * wave, WIDE + 0.5, 9);
                }
            }
        }
    }

    private static void master(Cast cast) {
        Child child = cast.child;
        Vec3 middle = cast.middle();
        switch (cast.data.form()) {
            case RED -> {
                cast.sound(0.5, ModSounds.CHLORIS_BLOOM, 1.3F);
                for (int i = 0; i < 6; i++) {
                    cast.sound(1.3 + 0.05 * i, ModSounds.CHLORIS_THROW, 1.5F);
                    cast.hitAt(1.72 + 0.05 * i, i % 3, 12);
                }
            }
            case YELLOW -> {
                cast.sound(0.8, ModSounds.CHLORIS_SKY, 1.4F);
                for (int i = 0; i < 8; i++) cast.at(1.8 + 0.75 * i, () -> cast.healAll(0.75));
                for (int i = 0; i < 3; i++) cast.hitAt(2.4 + 0.4 * i, i, 12, foe -> foe.setSecondsOnFire(3));
            }
            case TREE -> {
                cast.sound(0.6, ModSounds.CHLORIS_RAISE, 0.9F);
                cast.at(1.2, () -> {
                    child.shade = cast.owner.position();
                    child.shadeUntil = child.tickCount + 160;
                    child.allowScore(5);
                });
                cast.sweepFrom(1.75, WIDE, 10);
            }
            case WITHER -> {
                cast.sound(1, ModSounds.CHLORIS_WITHER, 1.2F);
                for (int i = 0; i < 5; i++) {
                    cast.sweepAt(1.8 + 0.45 * i, middle, WIDE, 5, foe -> {
                        foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1, false, false));
                        slow(foe, 30, 1);
                        child.heal(1);
                    });
                }
            }
            case RAINBOW -> {
                child.allowScore(3);
                cast.sound(1.3, ModSounds.CHLORIS_SKY, 1.5F);
                for (int i = 0; i < 4; i++) cast.sweepAt(1.8 + 0.4 * i, middle, WIDE, 7);
                for (int i = 0; i < 3; i++) cast.at(1.8 + 0.5 * i, () -> cast.healAll(1));
                cast.at(2.8, () -> child.blockUntil = child.tickCount + 200);
            }
            case RAGE -> {
                cast.sound(1, ModSounds.CHLORIS_BLOOM, 0.9F);
                cast.sound(2.72, ModSounds.CHLORIS_BURST, 0.9F);
                cast.sweepAt(2.78, middle, WIDE + 0.5, 48, foe -> push(foe, middle, 1.2));
            }
        }
    }

    /** 아이의 자리에서 그 적 쪽으로 곧게 뻗은 길 위의 적 모두 */
    private static void line(Cast cast, Vec3 to, double length, double wide, double damage, Consumer<LivingEntity> then) {
        Vec3 from = cast.child.position(), way = to.subtract(from).multiply(1, 0, 1).normalize();
        for (LivingEntity foe : cast.child.foes(from, length)) {
            Vec3 gap = foe.position().subtract(from).multiply(1, 0, 1);
            double along = gap.dot(way);
            if (along > 0 && gap.subtract(way.scale(along)).length() < wide + foe.getBbWidth() / 2 && cast.hit(foe, damage)) then.accept(foe);
        }
    }

    /** 묘목 울타리를 넘으려는 적은 도로 밀려난다. 블록을 세우지는 않는다. */
    private static void fence(Cast cast) {
        Child child = cast.child;
        LivingEntity foe = cast.foe(0);
        if (foe == null) return;
        cast.sound(0.5, ModSounds.CHLORIS_RAISE, 1.4F);
        Vec3 way = foe.position().subtract(child.position()).multiply(1, 0, 1).normalize(), middle = child.position().add(way.scale(1.25)), side = new Vec3(way.z, 0, -way.x);
        for (int i = 0; i < 12; i++) {
            child.after(0.8 + 0.25 * i, () -> {
                for (LivingEntity near : child.foes(middle, 4)) {
                    Vec3 gap = near.position().subtract(middle);
                    if (Math.abs(gap.dot(side)) < 2.8 && Math.abs(gap.dot(way)) < 0.9 && !Foes.isBoss(near)) push(near, middle.subtract(way), 0.6);
                }
            });
        }
    }

    static List<LivingEntity> friends(Child child, Player owner, double range) {
        List<LivingEntity> friends = new ArrayList<>(child.level().getEntitiesOfClass(Friend.class, child.getBoundingBox().inflate(range), friend -> friend.isAlive() && friend.owner() == owner));
        if (owner.distanceToSqr(child) < range * range) friends.add(owner);
        return friends;
    }

    private static List<LivingEntity> friends(Cast cast, double range) {
        return friends(cast.child, cast.owner, range);
    }

    // ---- 배운 기술 ----

    private static void learned(Cast cast) {
        Child child = cast.child;
        Vec3 middle = cast.middle();
        // 넓게를 고르면 더 많은 적에게 닿는다.
        int count = cast.wide > 1 ? 5 : 3;
        switch (cast.act) {
            case BLOOM -> {
                cast.sound(1.2, ModSounds.CHLORIS_SKY, 1.3F);
                for (int i = 0; i < 4; i++) cast.sweepAt(1.7 + 0.4 * i, middle, 3.5, 4);
            }
            case STONE -> {
                for (int i = 0; i < (cast.wide > 1 ? 3 : 1); i++) {
                    LivingEntity foe = cast.foe(i);
                    if (foe == null || i >= cast.foes.size()) break;
                    cast.at(1.35, () -> {
                        if (Foes.isBoss(foe)) slow(foe, BOSS_SLOW, 2);
                        else Petrify.freeze(foe, 40, null, false);
                        cast.hit(foe, 3);
                    });
                }
            }
            case JEST -> jest(cast);
            case WRAITH -> {
                cast.sound(0.9, ModSounds.CHLORIS_RAISE, 0.8F);
                for (int i = 0; i < Math.min(count, cast.foes.size()); i++) {
                    LivingEntity foe = cast.foe(i);
                    cast.at(1.2 + 0.12 * i, () -> hold(foe, 40));
                    for (int j = 0; j < 3; j++) cast.hitAt(1.45 + 0.65 * j + 0.1 * i, i, 3);
                }
            }
            case HOLY -> {
                cast.sound(0.95, ModSounds.CHLORIS_BLOOM, 1.6F);
                cast.at(1.35, () -> cast.healAll(1));
                cast.at(1.45, () -> {
                    for (LivingEntity foe : child.foes(child.position(), 6 * cast.wide)) if (cast.hit(foe, 5)) push(foe, child.position(), 1.4);
                });
            }
            case ARROW -> {
                cast.sound(1.2, SoundEvents.ARROW_SHOOT, 1.4F);
                boolean pierces = cast.data.path(Act.ARROW) == 1;
                if (pierces) cast.at(1.4, () -> {
                    LivingEntity foe = cast.foe(0);
                    if (foe != null) line(cast, foe.position(), 16, 0.9, 10, hit -> { });
                });
                else for (int i = 0; i < Math.min(cast.wide > 1 ? 5 : 1, cast.foes.size()); i++) cast.hitAt(1.5, i, 10);
            }
            case GUARD -> {
                cast.sound(0.9, ModSounds.CHLORIS_GUARD, 1.5F);
                cast.at(1, () -> child.blockUntil = child.tickCount + (cast.power > 1.4 ? 200 : 120));
                if (cast.wide > 1) cast.at(1, () -> friends(cast, 7).forEach(friend -> bless(friend, MobEffects.DAMAGE_RESISTANCE, 100, 0)));
            }
            default -> { }
        }
    }

    /** 상자가 2초 동안 적의 눈길을 끌고 터진다. */
    private static void jest(Cast cast) {
        Child child = cast.child;
        LivingEntity first = cast.foe(0);
        if (first == null) return;
        Vec3 box = box(child.position(), first.position());
        double range = 8 * cast.wide;
        cast.sound(1.95, ModSounds.SUMMON, 1.5F);
        for (int i = 0; i < 9; i++) {
            cast.at(2 + 0.25 * i, () -> {
                for (LivingEntity foe : child.foes(box, range)) {
                    if (!(foe instanceof Mob mob) || Foes.isBoss(foe)) continue;
                    mob.setTarget(null);
                    mob.getNavigation().moveTo(box.x, box.y, box.z, 1.2);
                }
            });
        }
        // 상자가 터질 때 아이는 이미 다른 일을 하고 있을 수 있다.
        cast.sound(4.05, ModSounds.CHLORIS_BURST, 1.4F);
        cast.at(4.1, () -> {
            for (LivingEntity foe : child.foes(box, 3.5 * cast.wide)) if (cast.hit(foe, 8)) push(foe, box, 1);
        });
    }

    /** 상자가 놓이는 자리. 장면과 같은 자리여야 한다. */
    static Vec3 box(Vec3 child, Vec3 foe) {
        return child.add(foe.subtract(child).scale(0.85));
    }

    // ---- 불꽃 새싹의 기술 ----

    private static void ember(Cast cast) {
        Child child = cast.child;
        Vec3 middle = cast.middle();
        switch (cast.data.form()) {
            case RED -> {
                dash(cast, 0.35, 0);
                cast.sound(0.5, ModSounds.SLASH, 1.1F);
                cast.at(0.6, () -> {
                    LivingEntity foe = cast.foe(0);
                    if (foe != null) line(cast, foe.position(), 9, 1.6, 12, hit -> hit.setSecondsOnFire(5));
                });
                for (int i = 0; i < 6; i++) cast.at(1 + 0.4 * i, () -> {
                    LivingEntity foe = cast.foe(0);
                    if (foe != null) line(cast, foe.position(), 9, 1.4, 3, hit -> { });
                });
            }
            case YELLOW -> {
                cast.sound(0.9, ModSounds.CHLORIS_SKY, 1.2F);
                for (int i = 0; i < 12; i++) cast.at(1.6 + 0.5 * i, () -> {
                    cast.healAll(0.5);
                    for (LivingEntity foe : child.foes(child.position(), 6)) if (cast.hit(foe, 3)) foe.setSecondsOnFire(3);
                });
            }
            case TREE -> {
                cast.sound(0.8, ModSounds.CHLORIS_GUARD, 0.9F);
                cast.at(0.8, () -> child.coalUntil = child.tickCount + 200);
            }
            case WITHER -> {
                cast.sound(0.8, ModSounds.CHLORIS_WITHER, 1.5F);
                for (int i = 0; i < 6; i++) cast.hitAt(1.7 + 0.35 * i, i, 8, foe -> foe.setSecondsOnFire(4));
            }
            case RAINBOW -> {
                child.allowScore(3);
                for (int i = 0; i < 6; i++) {
                    LivingEntity foe = cast.foe(i);
                    if (foe == null) break;
                    double when = 1.5 + 0.3 * i;
                    cast.sound(when, SoundEvents.FIREWORK_ROCKET_BLAST, 1);
                    cast.at(when, () -> child.foes(foe.position(), 2.5).forEach(near -> cast.hit(near, 6)));
                }
                cast.at(2, () -> cast.healAll(1));
            }
            case RAGE -> {
                cast.sound(0.9, ModSounds.CHLORIS_SPIN, 0.9F);
                for (int i = 0; i < 7; i++) cast.sweepAt(1.2 + 0.35 * i, middle, 4, 8, foe -> {
                    foe.setSecondsOnFire(4);
                    // 회오리 가운데로 조금씩 끌려든다.
                    if (!Foes.isBoss(foe)) foe.setDeltaMovement(foe.getDeltaMovement().add(middle.subtract(foe.position()).multiply(1, 0, 1).scale(0.12)));
                });
            }
        }
    }
}
