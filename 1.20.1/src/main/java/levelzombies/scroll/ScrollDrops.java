package levelzombies.scroll;

import net.minecraft.core.registries.BuiltInRegistries;
import levelzombies.LevelZombies;
import levelzombies.ModSounds;
import levelzombies.lord.DeadLord;
import levelzombies.mob.Chloris;
import levelzombies.mob.ChlorisMirage;
import levelzombies.myth.MythEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import net.minecraft.util.RandomSource;

/** 보스가 주문서를 주는 일과, 광폭화한 클로리스가 남기는 꽃. 지금까지의 보상은 그대로 두고 따로 나온다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class ScrollDrops {
    static final double EASY = 0.2;
    static final double HARD = 0.5;
    /** 나온 주문서가 100%, 60%짜리일 확률. 나머지는 10%짜리다. */
    private static final double WEAK = 0.5;
    private static final double MIDDLE = 0.35;
    private static final String ROLLED = "BossScrollRolled";

    private ScrollDrops() {
    }

    /** 확률까지 뽑은 주문서 한 장 */
    public static ItemStack roll(RandomSource random, Engraving kind) {
        double dice = random.nextDouble();
        return new ItemStack(ScrollItems.scroll(kind, dice < WEAK ? 100 : dice < WEAK + MIDDLE ? 60 : 10));
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide || !isEarned(event)) return;
        switch (BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()).toString()) {
            case "levelzombies:medusa" -> scroll(event, Engraving.STONE, EASY);
            case "levelzombies:medusa_hard" -> scroll(event, Engraving.STONE, HARD);
            case "levelzombies:chloris" -> scroll(event, Engraving.BLOOM, EASY);
            case "levelzombies:chloris_hard" -> scroll(event, Engraving.BLOOM, HARD);
            case "levelzombies:jack" -> scroll(event, Engraving.JEST, EASY);
            case "levelzombies:jack_hard" -> scroll(event, Engraving.JEST, HARD);
            default -> { }
        }
        if (victim instanceof DeadLord lord) lord(event, lord);
        if (victim instanceof Chloris chloris && !(victim instanceof ChlorisMirage)) flower(event, chloris);
    }

    /** 한 네크로맨서를 살려 두고 왕을 거듭 만들게 해도 한 번만 노릴 수 있다. */
    private static void lord(LivingDropsEvent event, DeadLord lord) {
        Entity maker = lord.maker();
        if (maker != null && maker.getPersistentData().getBoolean(ROLLED)) return;
        if (maker != null) maker.getPersistentData().putBoolean(ROLLED, true);
        scroll(event, Engraving.WRAITH, HARD);
    }

    /** 여명 교단은 이길 때마다 한 장을 준다. 신도를 한 명도 구하지 못했으면 타락한 신성이다. */
    public static void dawn(Level level, Vec3 place, int saved) {
        level.addFreshEntity(item(level, place.add(0, 1, 0), roll(level.random, saved > 0 ? Engraving.HOLY : Engraving.FALLEN)));
    }

    /** 광폭화한 채로 이기면 핏빛 꽃, 꽃을 심어 잠재우고 이기면 용서의 꽃. 한 싸움에 한 송이만 나온다. */
    private static void flower(LivingDropsEvent event, Chloris chloris) {
        if (!chloris.isRaging() && !chloris.wasCalmed()) return;
        boolean blood = chloris.isRaging();
        drop(event, (blood ? ScrollItems.BLOOD_FLOWER : ScrollItems.MERCY_FLOWER).get());
        (blood ? ScrollCue.BLOOD_FLOWER : ScrollCue.MERCY_FLOWER).showAt(chloris, chloris.position(), 0);
    }

    private static boolean isEarned(LivingDropsEvent event) {
        if (MythEvents.isKilledByPlayer(event.getSource())) return true;
        return event.getEntity().getKillCredit() instanceof Player player && !(player instanceof FakePlayer);
    }

    private static void scroll(LivingDropsEvent event, Engraving kind, double chance) {
        RandomSource random = event.getEntity().getRandom();
        if (random.nextDouble() < chance) drop(event, roll(random, kind).getItem());
    }

    private static void drop(LivingDropsEvent event, Item item) {
        LivingEntity victim = event.getEntity();
        event.getDrops().add(item(victim.level(), victim.position().add(0, victim.getBbHeight() / 2, 0), new ItemStack(item)));
        victim.level().playSound(null, victim.blockPosition(), ModSounds.MYTHIC, SoundSource.PLAYERS, 1, 1.1F);
    }

    private static ItemEntity item(Level level, Vec3 place, ItemStack stack) {
        ItemEntity item = new ItemEntity(level, place.x, place.y, place.z, stack);
        item.setDefaultPickUpDelay();
        item.setUnlimitedLifetime();
        return item;
    }
}
