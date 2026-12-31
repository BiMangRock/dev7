package levelzombies.nemesis;

import levelzombies.LevelZombies;
import levelzombies.ModSounds;
import levelzombies.ability.Abilities;
import levelzombies.ability.Ability;
import levelzombies.ability.MidAbilities;
import levelzombies.data.ZombieData;
import levelzombies.growth.Growth;
import levelzombies.growth.TickEndQueue;
import levelzombies.growth.ZombieStats;
import levelzombies.net.NemesisNote;
import levelzombies.net.Network;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** [동료애] 곁에서 쓰러진 동료가 남긴 것. ZombieData와 함께 저장된다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class Fellows {
    /** 한 마리가 얻는 횟수 */
    public static final int MOST = 10;
    private static final double HEALTH = 5, SIZE = 0.018;
    /** 넋이 날아가는 시간(틱). 도착해야 얻는다. */
    static final int FLIGHT = 16;
    private static final double SEEN = 20;

    /** 얻은 차례대로. 뽑을 것이 없었으면 빈 글 */
    private final List<String> gained = new ArrayList<>();
    public boolean dirty;

    public int count() {
        return gained.size();
    }

    public List<String> gained() {
        return List.copyOf(gained);
    }

    public double health() {
        return HEALTH * gained.size();
    }

    public double size() {
        return 1 + SIZE * gained.size();
    }

    public ListTag save() {
        ListTag list = new ListTag();
        for (String id : gained) list.add(StringTag.valueOf(id));
        return list;
    }

    public void load(ListTag list) {
        gained.clear();
        for (int i = 0; i < Math.min(MOST, list.size()); i++) gained.add(list.getString(i));
        dirty = true;
    }

    public static ListTag of(CompoundTag tag, String key) {
        return tag.getList(key, Tag.TAG_STRING);
    }

    /** 단계가 오르면 6칸에서 14칸까지 넓어진다. */
    public static double range(int lv) {
        return 4 + 2 * lv;
    }

    /** 누가 죽였든, 햇빛에 탔든 센다. 불려 나온 좀비가 죽은 것은 세지 않는다. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntityLiving();
        ZombieData fallen = ZombieData.ready(dead);
        if (fallen == null || fallen.isMinion() || fallen.decoy() > 0 || fallen.isResurrected() || !(dead.level instanceof ServerLevel level)) return;
        double most = range(MidAbilities.FELLOWSHIP.maxLevel);
        for (Zombie zombie : level.getEntitiesOfClass(Zombie.class, dead.getBoundingBox().inflate(most), one -> one != dead && one.isAlive())) {
            ZombieData data = ZombieData.ready(zombie);
            int lv = data == null || data.isMinion() ? 0 : data.level(MidAbilities.FELLOWSHIP);
            if (lv == 0 || data.fellows.count() >= MOST || zombie.distanceToSqr(dead) > range(lv) * range(lv)) continue;
            Stage.showFrom(Scene.FELLOW, zombie, zombie, dead.position(), FLIGHT / 20.0, List.of(zombie.position()));
            TickEndQueue.add(FLIGHT, () -> {
                if (zombie.isAlive() && !zombie.isRemoved()) inherit(zombie, data);
            });
        }
    }

    /** 레벨업할 때와 같은 확률로 능력 하나를 얻고 최대 체력이 5 는다. 레벨은 그대로다. */
    @Nullable
    public static Ability inherit(Zombie zombie, ZombieData data) {
        if (data.fellows.count() >= MOST) return null;
        Ability ability = Growth.drawAbility(zombie, data, true);
        data.fellows.gained.add(ability == null ? "" : ability.id);
        data.fellows.dirty = true;
        ZombieStats.refresh(zombie, data);
        Stage.show(Scene.FELLOW_GAIN, zombie, range(data.level(MidAbilities.FELLOWSHIP)), data.fellows.count());
        zombie.playSound(ModSounds.SOUL_HARVEST, 1.2F, 0.7F + 0.05F * data.fellows.count());
        NemesisNote note = NemesisNote.fellow(ability, ability == null ? 0 : data.ownLevel(ability));
        for (ServerPlayer player : ((ServerLevel) zombie.level).players()) if (player.distanceToSqr(zombie) <= SEEN * SEEN) Network.note(player, note);
        return ability;
    }

    @Nullable
    public static Ability ability(String id) {
        return id.isEmpty() ? null : Abilities.byId(id);
    }
}
