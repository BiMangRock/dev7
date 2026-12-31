package levelzombies;

import levelzombies.ability.Abilities;
import levelzombies.ability.GhostHorse;
import levelzombies.bounty.BountyItems;
import levelzombies.dex.DexItems;
import levelzombies.child.ChildItems;
import levelzombies.data.ZombieData;
import levelzombies.dawn.DawnItems;
import levelzombies.enchant.GearEnchantments;
import levelzombies.grove.Grove;
import levelzombies.mob.ModMobs;
import levelzombies.mob.StoneBlocks;
import levelzombies.myth.MythConfig;
import levelzombies.myth.MythItems;
import levelzombies.nemesis.NemesisItems;
import levelzombies.net.Network;
import levelzombies.relic.RelicItems;
import levelzombies.reward.Rewards;
import levelzombies.scroll.ScrollItems;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(LevelZombies.ID)
public class LevelZombies {
    public static final String ID = "levelzombies";

    /** 등급과 레벨을 적용할 몹 목록. 데이터팩으로 바꿀 수 있다. */
    public static final TagKey<EntityType<?>> LEVELED =
            TagKey.create(Registry.ENTITY_TYPE_REGISTRY, id("leveled"));

    public LevelZombies() {
        Abilities.init();
        Network.init();
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        bus.addListener((RegisterCapabilitiesEvent event) -> event.register(ZombieData.class));
        GhostHorse.register(bus);
        ModMobs.register(bus);
        StoneBlocks.register(bus);
        MythItems.register(bus);
        RelicItems.register(bus);
        DawnItems.register(bus);
        Rewards.register(bus);
        Grove.register(bus);
        ScrollItems.register(bus);
        ChildItems.register(bus);
        BountyItems.register(bus);
        DexItems.register(bus);
        NemesisItems.register(bus);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, MythConfig.SPEC);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, levelzombies.client.Quality.SPEC));
        bus.addGenericListener(Enchantment.class, GearEnchantments::register);
        bus.addGenericListener(SoundEvent.class, ModSounds::register);
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(ID, path);
    }
}
