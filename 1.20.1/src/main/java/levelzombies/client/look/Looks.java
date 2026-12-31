package levelzombies.client.look;

import levelzombies.LevelZombies;
import levelzombies.ability.Abilities;
import levelzombies.ability.Ability;
import levelzombies.ability.HealingTotem;
import levelzombies.ability.HighAbilities;
import levelzombies.ability.Tier;
import levelzombies.client.ClientZombies;
import levelzombies.client.PetrifyView;
import levelzombies.client.StoneView;
import levelzombies.client.fx.EffectScreen;
import levelzombies.data.Kind;
import levelzombies.data.ZombieData;
import levelzombies.growth.Gear;
import levelzombies.net.ZombieSync;
import levelzombies.client.mob.OfferingRenderer;
import levelzombies.ability.Offerings;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.horse.SkeletonHorse;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** 좀비의 종류, 등급, 능력에 맞는 모습을 고른다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class Looks {
    private static final int MAX_GRADE = 5;
    /** 승급 장면에서 빛이 가장 밝을 때 갑옷이 바뀐다. */
    private static final double PROMOTE_PEAK = 0.9;

    private static final Map<Kind, SpecialRenderer> BODIES = new EnumMap<>(Kind.class);
    private static final Map<String, Decoration> MYTHICS = new HashMap<>();
    /** 등급마다의 갑옷 */
    private static final List<Map<EquipmentSlot, Decoration>> ARMORS = new ArrayList<>();
    private static HorseRenderer horses;
    private static ShotRenderer trident;
    private static ShotRenderer stormTrident;
    private static ShotRenderer arrow;
    private static TotemRenderer totem;
    private static OfferingRenderer offering;
    private static Decoration bloodCrown;

    /** 주인이 죽어도 말과 날아가던 화살의 모습은 바뀌지 않는다. */
    private static final Map<Entity, EntityRenderer<?>> CHOSEN = new WeakHashMap<>();
    private static final Map<Integer, Grade> GRADES = new HashMap<>();

    /** 죽는 모습을 장면이 대신 그리는 몸 */
    private static final Set<Integer> GONE = new HashSet<>();

    /** 지금 등급과, 그 전 등급의 모습으로 보이는 시각 */
    private record Grade(int now, int before, double until) {
    }

    private Looks() {
    }

    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        Minecraft game = Minecraft.getInstance();
        ResourceManager resources = game.getResourceManager();
        EntityRendererProvider.Context context = new EntityRendererProvider.Context(game.getEntityRenderDispatcher(), game.getItemRenderer(), game.getBlockRenderer(), game.gameRenderer.itemInHandRenderer,
                resources, event.getEntityModels(), game.font);
        CHOSEN.clear();
        horses = new HorseRenderer(context);
        for (Kind kind : Kind.values()) if (kind != Kind.NORMAL) BODIES.put(kind, new SpecialRenderer(context, kind, horses));
        trident = new ShotRenderer(context, "trident_projectile");
        stormTrident = new ShotRenderer(context, "storm_trident_projectile");
        arrow = new ShotRenderer(context, "raider_arrow");
        totem = new TotemRenderer(context);
        offering = new OfferingRenderer(context);
        Abilities.all().stream().filter(ability -> ability.tier == Tier.MYTHIC)
                .forEach(ability -> MYTHICS.put(ability.id, new Decoration(resources, "myth_" + ability.id, box -> true)));
        bloodCrown = new Decoration(resources, "blood_crown", box -> true);
        ARMORS.clear();
        for (int grade = 1; grade <= MAX_GRADE; grade++) {
            Map<EquipmentSlot, Decoration> set = new EnumMap<>(EquipmentSlot.class);
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                if (slot.getType() == EquipmentSlot.Type.ARMOR) set.put(slot, new Decoration(resources, "armor_grade" + grade, box -> slotOf(box) == slot));
            }
            ARMORS.add(set);
        }
        addLayer(event, EntityType.ZOMBIE);
        addLayer(event, EntityType.HUSK);
        addLayer(event, EntityType.DROWNED);
        addLayer(event, EntityType.ZOMBIE_VILLAGER);
    }

    private static <T extends Zombie, M extends HumanoidModel<T>> void addLayer(EntityRenderersEvent.AddLayers event, EntityType<T> type) {
        LivingEntityRenderer<T, M> renderer = event.getRenderer(type);
        if (renderer != null) renderer.addLayer(new ZombieLayer<>(renderer));
    }

    /** 갑옷 모델의 상자가 어느 장비의 것인지 */
    private static EquipmentSlot slotOf(String box) {
        return switch (box) {
            case "helmet", "crest" -> EquipmentSlot.HEAD;
            case "waist", "right_leg", "left_leg" -> EquipmentSlot.LEGS;
            case "right_boot", "left_boot" -> EquipmentSlot.FEET;
            default -> EquipmentSlot.CHEST;
        };
    }

    // ---- 무엇으로 그릴까 ----

    /** 게임의 모습 대신 쓸 것. 없으면 null */
    @Nullable
    public static EntityRenderer<?> rendererOf(Entity entity) {
        if (entity instanceof Zombie) {
            ZombieSync info = ZombieData.isTarget(entity) ? ClientZombies.get(entity) : null;
            return info == null ? null : BODIES.get(info.kind());
        }
        if (entity instanceof Villager villager) return Offerings.looksLikeOffering(villager) ? offering : null;
        if (entity instanceof ArmorStand stand) return HealingTotem.looksLikeTotem(stand) ? totem : null;
        if (entity.getClass() != SkeletonHorse.class && !(entity instanceof AbstractArrow)) return null;
        EntityRenderer<?> chosen = CHOSEN.get(entity);
        if (chosen == null) {
            chosen = entity instanceof AbstractArrow shot ? choose(shot) : kindOf(entity.getFirstPassenger()) == Kind.HORSEMAN ? horses : null;
            if (chosen != null) CHOSEN.put(entity, chosen);
        }
        return chosen;
    }

    @Nullable
    private static EntityRenderer<?> choose(AbstractArrow shot) {
        Kind kind = kindOf(shot.getOwner());
        if (kind == null) return null;
        if (shot instanceof ThrownTrident) return kind == Kind.STORM_TRIDENT ? stormTrident : trident;
        return kind == Kind.HORSEMAN ? arrow : null;
    }

    @Nullable
    private static Kind kindOf(@Nullable Entity entity) {
        ZombieSync info = entity instanceof Zombie ? ClientZombies.get(entity) : null;
        return info == null ? null : info.kind();
    }

    // ---- 능력과 등급이 드러나는 몸 ----

    /** 몸의 모습이 따로 있는 능력 */
    private static final Set<String> SHOWN = Set.of("venom", "blazing", "frost", "thorns", "cursed", "vampiric", "explosive", "infectious", "absorption",
            "adapt", "domain", "copy", "doom", "seal");
    /** 게임의 몸을 그리지 않고 건너뛴 좀비. 바로 이어서 그리는 ZombieLayer가 새 몸을 그린다. */
    @Nullable
    private static Entity bare;

    /** 몸의 모습을 정하는 능력. 모습이 있는 것 가운데 가장 먼저 얻은 것이고, 나중에 다른 능력을 얻어도 바뀌지 않는다. */
    @Nullable
    public static String body(ZombieSync info) {
        if (info.kind() != Kind.NORMAL) return null;
        for (Ability ability : info.abilities().keySet()) if (SHOWN.contains(ability.id) && !isBorrowed(info, ability)) return ability.id;
        return null;
    }

    /** [복사]로 잠깐 얻은 능력은 복사 좀비의 모습을 바꾸지 않는다. */
    private static boolean isBorrowed(ZombieSync info, Ability ability) {
        return info.grim().copied().contains(ability);
    }

    public static int level(@Nullable ZombieSync info, String ability) {
        if (info != null) for (Map.Entry<Ability, Integer> one : info.abilities().entrySet()) if (one.getKey().id.equals(ability)) return one.getValue();
        return 1;
    }

    /** 작은 조각으로만 보이는 능력. 가장 나중에 얻은 둘까지다. */
    public static List<String> hints(ZombieSync info) {
        String body = body(info);
        List<String> all = info.abilities().keySet().stream().filter(ability -> !isBorrowed(info, ability)).map(ability -> ability.id).filter(id -> SHOWN.contains(id) && !id.equals(body) && !id.equals("absorption")).toList();
        return all.subList(Math.max(0, all.size() - 2), all.size());
    }

    /** 게임의 좀비 대신, 또는 그 위에 입힐 몸의 이름. 없으면 null */
    @Nullable
    static String costume(Zombie zombie) {
        ZombieSync info = ZombieData.isTarget(zombie) ? ClientZombies.get(zombie) : null;
        // 돌이 번지는 몸은 게임의 모델 위에 덮어 그린다.
        if (info == null || info.kind() != Kind.NORMAL || StoneView.isStill(zombie) || PetrifyView.overlay(zombie) != null) return null;
        String ability = body(info);
        if (ability != null && (replacesBody(zombie) || !ability.equals("absorption"))) return "zombie_" + ability;
        int grade = Math.min(grade(info), MAX_GRADE);
        return grade > 0 && zombie.getType() == EntityType.ZOMBIE ? "zombie_grade" + grade : null;
    }

    // ---- 배에 열린 입 ----

    /** 배의 입이 튀어나온 거리: 흡수의 몸, 다른 몸, 갑옷 위 */
    private static final double GLUTTON = 7.4, MAW = 5.3, ARMORED = 5.9;

    /** [흡수]를 얻어서 배에 입이 있는가 */
    public static boolean absorbs(ZombieSync info) {
        return info.kind() == Kind.NORMAL && info.abilities().getOrDefault(HighAbilities.ABSORPTION, 0) > 0;
    }

    /** [흡수]가 첫 능력이라서 몸 전체가 그 모습인가 */
    public static boolean isGlutton(LivingEntity zombie) {
        ZombieSync info = ClientZombies.get(zombie);
        return info != null && zombie instanceof Zombie body && replacesBody(body) && "absorption".equals(body(info));
    }

    static boolean showsMaw(Zombie zombie) {
        ZombieSync info = ClientZombies.get(zombie);
        return info != null && absorbs(info) && !isGlutton(zombie) && !StoneView.isStill(zombie) && PetrifyView.overlay(zombie) == null;
    }

    /** 몸 가운데에서 배의 입까지의 거리 (1/16블록) */
    public static double mouth(LivingEntity zombie) {
        return isGlutton(zombie) ? GLUTTON : Gear.isGear(zombie.getItemBySlot(EquipmentSlot.CHEST)) ? ARMORED : MAW;
    }

    /** 드라운드와 주민 좀비는 제 몸을 그대로 두고 장식만 걸친다. */
    static boolean replacesBody(Zombie zombie) {
        return zombie.getType() == EntityType.ZOMBIE || zombie.getType() == EntityType.HUSK;
    }

    /** 게임의 몸을 그리지 말아야 하는가. 그렇다면 새 몸을 그릴 차례로 적어 둔다. */
    public static boolean skipBody(Entity entity) {
        bare = null;
        if (!(entity instanceof Zombie zombie) || !replacesBody(zombie) || costume(zombie) == null) return false;
        bare = entity;
        return true;
    }

    static boolean takeBare(Entity entity) {
        boolean mine = bare == entity;
        bare = null;
        return mine;
    }

    // ---- 걸친 것 ----

    /** 화면에 보이는 등급. 승급 장면이 절정에 이르기 전에는 그 전 등급이다. */
    public static int grade(ZombieSync info) {
        double now = EffectScreen.now();
        Grade shown = GRADES.get(info.entityId());
        if (shown == null || shown.now > info.grade()) shown = new Grade(info.grade(), info.grade(), 0);
        else if (shown.now < info.grade()) shown = new Grade(info.grade(), shown.now, now + PROMOTE_PEAK);
        GRADES.put(info.entityId(), shown);
        return now < shown.until ? shown.before : shown.now;
    }

    /** 이제부터 이 몸은 그리지 않는다. 장면이 마지막 모습을 이어서 그릴 때 부른다. */
    public static void hide(int entity) {
        GONE.add(entity);
    }

    static void unhide(int entity) {
        GONE.remove(entity);
    }

    public static boolean isGone(int entity) {
        return GONE.contains(entity);
    }

    @Nullable
    static Decoration armor(int grade, EquipmentSlot slot) {
        return grade < 1 ? null : ARMORS.get(Math.min(grade, MAX_GRADE) - 1).get(slot);
    }

    /** 핏빛 대장의 왕관 */
    static Decoration bloodCrown() {
        return bloodCrown;
    }

    @Nullable
    static Decoration mythic(ZombieSync info) {
        return MYTHICS.get(Decoration.mythic(info));
    }

    /** 이벤트는 게임의 버스로 오므로 따로 받는다. */
    @Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
    static final class Hiding {
        private Hiding() {
        }

        /** 죽는 모습을 장면이 대신 그리는 몸은 그리지 않는다. */
        @SubscribeEvent
        public static void onRender(RenderLivingEvent.Pre<?, ?> event) {
            if (!GONE.isEmpty() && isGone(event.getEntity().getId())) event.setCanceled(true);
        }
    }

    public static void forget(int entity) {
        GRADES.remove(entity);
        Acts.forget(entity);
        Grips.forget(entity);
        Gulps.forget(entity);
        GONE.remove(entity);
    }

    public static void clear() {
        CHOSEN.clear();
        GRADES.clear();
        Acts.clear();
        Grips.clear();
        Gulps.clear();
        GONE.clear();
    }
}
