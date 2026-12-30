package levelzombies.client.dawn;

import levelzombies.dawn.DawnPriest;
import levelzombies.net.Vision;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/** 화면에 재생되는 빛 하나. 시간은 시작한 뒤의 초, 길이는 1/16블록이고 자리는 기준점에서 잰다. */
abstract class Sight {
    final Vision vision;
    final double life;
    /** 스킬이 끊기면 함께 사라지는가 */
    final boolean breaks;
    double start;
    /** 신이 종지기의 힘을 삼키면 스킬이 빨리 흐른다. */
    double pace = 1;
    /** 최종 단계의 빛깔. 물들이지 않으면 -1 */
    int tone = -1;
    private Vec3 lastBoss;
    private Vec3 lastSubject;

    Sight(Vision vision, double life, boolean breaks) {
        this.vision = vision;
        this.life = life;
        this.breaks = breaks;
        lastBoss = lastSubject = vision.origin();
    }

    /** 시작한 뒤 흐른 시간 */
    final double age(double now) {
        return (now - start) * pace;
    }

    /** 시작할 때 교주의 모습을 적어 둔다. */
    final void begin(double now) {
        start = now;
        DawnPriest priest = priest();
        if (priest == null || !priest.isLast()) return;
        tone = priest.saved();
        if (breaks) pace = priest.pace();
    }

    abstract void draw(Brush brush, double u);

    @Nullable
    private static Entity entity(int id) {
        return Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getEntity(id);
    }

    @Nullable
    final DawnPriest priest() {
        return entity(vision.boss()) instanceof DawnPriest priest ? priest : null;
    }

    /** 교주의 발밑. 사라졌으면 마지막 자리 */
    final Vec3 boss(Brush brush) {
        Entity boss = entity(vision.boss());
        if (boss != null) lastBoss = boss.getPosition(Minecraft.getInstance().getFrameTime());
        return brush.local(lastBoss);
    }

    /** 일을 당한 몸의 발밑 */
    final Vec3 subject(Brush brush) {
        Entity subject = entity(vision.subject());
        if (subject != null) lastSubject = subject.getPosition(Minecraft.getInstance().getFrameTime());
        return brush.local(lastSubject);
    }

    final boolean isTitan() {
        return priest() != null && priest().isTitan();
    }

    /** 내 몸에 일어난 일이고 1인칭으로 보고 있으면 눈앞을 가리는 것을 그리지 않는다. */
    final boolean isMine() {
        Minecraft game = Minecraft.getInstance();
        return game.player != null && game.player.getId() == vision.subject() && game.options.getCameraType().isFirstPerson();
    }

    final double yaw() {
        return priest() == null ? 0 : priest().getViewYRot(Minecraft.getInstance().getFrameTime());
    }
}
