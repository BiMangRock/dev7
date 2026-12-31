package levelzombies.client.look;

import levelzombies.client.fx.EffectScreen;
import levelzombies.client.mob.BoneModel;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** [흡수]로 플레이어를 삼키고 있는 좀비. 배의 입이 벌어졌다 닫히고, 다 삼킨 다음에 빼앗은 것이 늘어난다. */
public final class Gulps {
    /** 입이 닫히는 순간과, 빼앗은 것이 몸에 붙는 순간과, 모두 끝나는 순간 */
    public static final double SHUT = 1.8, GAIN = 2.3, END = 3.2;
    /** 입을 벌린 채로 굳혀 둔 각도 (라디안) */
    private static final double REST = 0.716;

    /** 삼켜진 사람의 화면에서는 1초 뒤에 모두 사라지므로, 그 전에 입이 닫히게 빨리 보여 준다. */
    private static final double HURRY = 1.9;

    /** before는 삼키기 전의 단계, speed는 보여 주는 빠르기 */
    private record Gulp(int victim, double start, int before, double speed) {
        double age() {
            return (EffectScreen.now() - start) * speed;
        }
    }

    private static final Map<Integer, Gulp> GULPS = new HashMap<>();

    private Gulps() {
    }

    /** 장면을 보여 줄 빠르기를 돌려준다. */
    public static double begin(int eater, int victim, int before) {
        Entity viewer = Minecraft.getInstance().getCameraEntity();
        double speed = viewer != null && viewer.getId() == victim ? HURRY : 1;
        GULPS.put(eater, new Gulp(victim, EffectScreen.now(), before, speed));
        Looks.hide(victim);
        // 몸은 장면이 그리므로 그림자도 남기지 않는다.
        if (Minecraft.getInstance().level.getEntity(victim) instanceof LivingEntity body) body.setInvisible(true);
        return speed;
    }

    /** 삼키기 시작한 뒤 지난 장면의 시간. 삼키고 있지 않으면 음수 */
    public static double age(int zombie) {
        Gulp gulp = GULPS.get(zombie);
        return gulp == null ? -1 : gulp.age();
    }

    /** 몸에 보이는 단계 */
    public static int stage(int zombie, int level) {
        double age = age(zombie);
        return Math.max(1, age >= 0 && age < GAIN ? Math.min(level, GULPS.get(zombie).before) : level);
    }

    static boolean isBusy(int zombie) {
        return GULPS.containsKey(zombie);
    }

    static void pose(BoneModel bones, int zombie) {
        double t = age(zombie);
        if (t < 0 || t > END) return;
        double shut = ramp(SHUT - 0.08, SHUT, t), open = (t < SHUT - 0.08 ? 0.35 + 0.8 * ramp(0.1, 0.6, t) : 1.15 - 1.13 * shut) + 0.7 * ramp(2.7, END, t);
        double turn = Math.toDegrees(open - REST);
        bones.bone("lipR").rotation[1] = (float) -turn;
        bones.bone("lipL").rotation[1] = (float) turn;
        // 혀는 장면이 길게 그린다.
        if (t > 0.22 && t < 2.8) bones.bone("tong0").scale[0] = bones.bone("tong0").scale[1] = bones.bone("tong0").scale[2] = 0.02F;
        double gulp = t > SHUT ? Math.exp(-(t - SHUT) * 3) * Math.sin((t - SHUT) * 16) : 0;
        float[] body = bones.bone("body").scale;
        body[0] = body[2] = (float) (1 + 0.09 * gulp);
        body[1] = (float) (1 - 0.05 * gulp);
    }

    private static double ramp(double from, double to, double t) {
        double k = Math.max(0, Math.min(1, (t - from) / (to - from)));
        return k * k * (3 - 2 * k);
    }

    /** 삼키는 동안에는 삼켜지는 쪽을 본다. */
    public static void onTick() {
        Minecraft game = Minecraft.getInstance();
        for (Iterator<Map.Entry<Integer, Gulp>> all = GULPS.entrySet().iterator(); all.hasNext(); ) {
            Map.Entry<Integer, Gulp> one = all.next();
            double age = one.getValue().age();
            boolean here = game.level.getEntity(one.getValue().victim) instanceof LivingEntity;
            // 죽음이 없던 일이 됐으면 다시 보여 준다.
            if (here && age > 1 && Looks.isGone(one.getValue().victim) && ((LivingEntity) game.level.getEntity(one.getValue().victim)).isAlive()) {
                Looks.unhide(one.getValue().victim);
                game.level.getEntity(one.getValue().victim).setInvisible(false);
            }
            if (age > END) {
                all.remove();
                continue;
            }
            if (!here || age > SHUT || !(game.level.getEntity(one.getKey()) instanceof LivingEntity eater) || !eater.isAlive()) continue;
            LivingEntity victim = (LivingEntity) game.level.getEntity(one.getValue().victim);
            double x = victim.getX() - eater.getX(), z = victim.getZ() - eater.getZ();
            if (x * x + z * z > 0.04) eater.yBodyRot = eater.yHeadRot = (float) Math.toDegrees(Math.atan2(-x, z));
        }
    }

    static void forget(int zombie) {
        GULPS.remove(zombie);
    }

    static void clear() {
        GULPS.clear();
    }
}
