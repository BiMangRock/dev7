package levelzombies.client.fx;

import net.minecraft.core.registries.BuiltInRegistries;
import levelzombies.client.myth.Held;
import levelzombies.myth.MythGear;
import levelzombies.myth.MythItems;
import levelzombies.myth.MythWeapon;
import levelzombies.relic.Soul;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static levelzombies.client.fx.Effect.decal;
import static levelzombies.client.fx.Effect.parts;
import static levelzombies.client.fx.Effect.random;
import static levelzombies.client.fx.Effect.sheet;

/** 신화 아이템을 들고만 있어도 나는 빛. 무기는 레벨이 오를수록 화려해진다. */
final class MythGlow {
    private static final double RANGE = 40;
    private static final double CIRCLE = Math.PI * 2;
    private static final double STEP = 1.1;

    /** 1인칭에서는 무기가 눈앞에 있어서 빛도 작게 그린다. */
    private static final double CLOSE = 0.35;

    /** stage는 0, 10, 20, 25레벨 중 지금 모습. close는 1인칭으로 보는 내 것 */
    private record Key(int player, String item, int stage, @Nullable Soul soul, boolean close) {
    }

    private static final Map<Key, SceneView> SHOWN = new HashMap<>();
    /** 마지막 발자국의 자리 */
    private static final Map<Integer, Vec3> STEPS = new HashMap<>();
    private static final Map<Integer, Boolean> FEET = new HashMap<>();

    private MythGlow() {
    }

    static void clear() {
        SHOWN.clear();
        STEPS.clear();
        FEET.clear();
    }

    static void onTick() {
        Minecraft game = Minecraft.getInstance();
        Entity viewer = game.getCameraEntity();
        if (viewer == null || game.level == null) return;
        boolean firstPerson = game.options.getCameraType().isFirstPerson();
        Set<Key> wanted = new HashSet<>();
        for (Player player : game.level.players()) {
            if (!player.isAlive() || player.isInvisible() || player.isSpectator() || player.distanceToSqr(viewer) > RANGE * RANGE) continue;
            for (ItemStack stack : new ItemStack[]{player.getMainHandItem(), player.getOffhandItem()}) {
                if (!MythGear.is(stack)) continue;
                int level = MythGear.level(stack);
                int stage = level >= 25 ? 25 : level >= 20 ? 20 : level >= 10 ? 10 : 0;
                wanted.add(new Key(player.getId(), BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath(), stage, Soul.in(stack), firstPerson && player == viewer));
                if (stage == 25 && stack.getItem() instanceof MythWeapon) footprint(player, stack);
            }
        }
        for (Key key : wanted) {
            if (!SHOWN.containsKey(key) && game.level.getEntity(key.player) instanceof Player player) SHOWN.put(key, EffectScreen.add(create(key, player)));
        }
        SHOWN.entrySet().removeIf(entry -> {
            if (wanted.contains(entry.getKey())) return false;
            EffectScreen.remove(entry.getValue());
            return true;
        });
    }

    // ---- 발자국 ----

    private static void footprint(Player player, ItemStack stack) {
        Vec3 now = player.position(), last = STEPS.get(player.getId());
        if (!player.onGround() || last != null && last.distanceToSqr(now) < STEP * STEP) return;
        STEPS.put(player.getId(), now);
        if (last == null || last.distanceToSqr(now) > 9) return;
        boolean left = FEET.merge(player.getId(), true, (old, one) -> !old);
        String god = stack.is(MythItems.ZEUS_SWORD.get()) ? "zeus" : stack.is(MythItems.HADES_SCYTHE.get()) ? "hades" : "medusa";
        float yaw = levelzombies.net.Stage.yawTo(last, now);
        EffectScreen.add(new SceneView(new Spot(now, yaw, 1), now, player.getId(), false, EffectScreen.now())
                .add(decal("foot_" + god).at(new Vec3(left ? -2.5 : 2.5, 0, 0)).size(7).time(0, 3).grow(0.05)));
    }

    // ---- 늘 나는 빛 ----

    private static SceneView create(Key key, Player player) {
        SceneView view = new SceneView(new Spot(player.position(), 0, key.close ? CLOSE : 1), player.position(), key.player, false, EffectScreen.now()).follow(key.player).forever();
        // 몸 둘레의 것은 1인칭에서 눈앞을 가리므로 뺀다.
        boolean strong = key.stage >= 20, body = !key.close;
        if (key.soul != null) twinkle(view, player, key.soul.spark, 3, 7, 4);
        switch (key.item) {
            case "zeus_sword" -> {
                twinkle(view, player, "spark_yellow", key.stage < 10 ? 2 : 4, 6, 2);
                if (key.stage >= 10) view.add(new Trail(player, 0xFFB020, 0xFFF6A0, strong ? 0.28 : 0.18));
                if (strong) {
                    if (body) view.add(decal("circle_zeus").size(44).spin(24).alpha(0.45));
                    for (int i = 0; i < 2; i++) {
                        int index = i;
                        view.add(new Zap(blade(view, player, 0), blade(view, player, 1), 5, 0.7, i).spread(4)
                                .when(time -> Held.of(key.player) != null && random(Math.floor(time * 5) + index * 9) > 0.45));
                    }
                    for (int i = 0; body && i < 4; i++) view.add(arc(i));
                }
            }
            case "hades_scythe" -> {
                view.add(parts("soul_flame", 0).at(time -> along(view, player, 0.7 + 0.3 * random(Math.floor(time * 60)))).speed(0, 12, 0).size(key.stage < 10 ? 5 : 7).life(0.6)
                        .forever(key.stage < 10 ? 6 : 11));
                for (int i = 0; body && i < 5; i++) view.add(soul(player, i));
                if (key.stage >= 10) view.add(new Trail(player, 0x1F9FD0, 0xCFFAFF, strong ? 0.3 : 0.2));
                if (strong && body) {
                    view.add(decal("circle_hades").size(48).spin(-20).alpha(0.45), parts("mist", 0).at(0, 2, 0).spread(16, 1, 16).speed(0, 3, 0).size(9).life(1.4).forever(5));
                }
                if (key.stage == 25 && body) view.add(parts("black_flame", 0).at(0, 4, 0).spread(9, 3, 9).speed(0, 20, 0).size(10).life(0.8).forever(9));
            }
            case "medusa_shield" -> {
                twinkle(view, player, "spark_green", key.stage < 10 ? 2 : 4, 6, 8);
                if (key.stage >= 10) view.add(new Trail(player, 0x3F9F3A, 0xE0FF9A, 0.2));
                if (strong && body) view.add(decal("circle_garden").size(48).spin(20).alpha(0.45), parts("poison", 0).at(time -> along(view, player, 0.5)).spread(8, 8, 8).speed(0, 9, 0).size(7).life(1.1).forever(5));
            }
            case "pan_sickle" -> twinkle(view, player, "leaf", 2, 6, 5);
            case "persephone_staff" -> {
                if (body) falling(view, "petal", 4, 5);
                twinkle(view, player, "spark_pink", 2, 6, 3);
            }
            case "demeter_staff" -> {
                if (body) falling(view, "gold_mote", 7, 3.4);
                twinkle(view, player, "spark_gold", 2, 6, 3);
            }
            case "dionysus_cup" -> view.add(parts("grape", 0).at(time -> along(view, player, 1)).spread(2, 0, 2).jitter(4, 3, 4).speed(0, 13, 0).size(4.5).life(1.3).forever(3),
                    parts("note", 0).at(time -> along(view, player, 1)).spread(5, 2, 5).jitter(8, 2, 8).speed(0, 14, 0).size(7).life(1.5).forever(1.2));
            default -> { }
        }
        return view;
    }

    /** 손에서 무기 끝까지의 k 자리. 무기가 안 그려지고 있으면 몸 안에 숨긴다. */
    private static Vec3 along(SceneView view, Player player, double k) {
        Held held = Held.of(player.getId());
        if (held == null) return new Vec3(0, -900, 0);
        return view.local(held.hand().add(held.tip().subtract(held.hand()).scale(k)));
    }

    private static Effect.Place blade(SceneView view, Player player, double k) {
        return time -> along(view, player, k);
    }

    /** 무기를 따라 여기저기서 반짝인다. */
    private static void twinkle(SceneView view, Player player, String sprite, int count, double size, double reach) {
        for (int i = 0; i < count; i++) {
            int index = i;
            view.add(sheet(sprite).size(size).loop(7).at(time -> {
                double turn = Math.floor(time * 0.8 + index * 1.37);
                return along(view, player, 0.15 + 0.85 * random(turn * 7 + index * 3)).add((random(turn * 3 + index) - 0.5) * 2 * reach,
                        (random(turn * 3 + index + 9) - 0.5) * 2 * reach, (random(turn * 3 + index + 18) - 0.5) * 2 * reach);
            }));
        }
    }

    private static void falling(SceneView view, String sprite, double perSecond, double size) {
        view.add(parts(sprite, 0).path((index, age) -> {
            double angle = random(index * 3.1) * CIRCLE, far = 24 * Math.sqrt(random(index * 7.7));
            return new Vec3(Math.sin(angle) * far + Math.sin(age * 9 + index) * 4, 2 + 46 * (1 - age), Math.cos(angle) * far);
        }).size(size).life(2.6).forever(perSecond));
    }

    /** 낫에 모인 수만큼만 보인다. */
    private static Effect soul(Player player, int index) {
        return sheet("soul").size(9).loop(8).at(time -> {
            ItemStack stack = MythGear.held(player, MythItems.HADES_SCYTHE.get());
            if (MythGear.data(stack).getInt("Souls") <= index) return new Vec3(0, -900, 0);
            return MythScenes.orbit(EffectScreen.now(), index);
        });
    }

    /** 몸을 따라 튀는 전기 */
    private static Effect arc(int index) {
        return sheet("arc").size(13).frame(index % 2).at(time -> {
            double turn = Math.floor(time * 7 + index * 0.4);
            if (random(turn * 5 + index) <= 0.6) return new Vec3(0, -900, 0);
            double angle = random(turn + index * 9) * CIRCLE;
            return new Vec3(Math.sin(angle) * 13, 6 + random(turn * 3 + index) * 18 * 1.7, Math.cos(angle) * 13);
        });
    }
}
