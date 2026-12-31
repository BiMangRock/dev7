package levelzombies.dex;

import levelzombies.LevelZombies;
import levelzombies.ability.Abilities;
import levelzombies.ability.Ability;
import levelzombies.data.Kind;
import levelzombies.data.ZombieData;
import levelzombies.growth.BossParty;
import levelzombies.jack.Jack;
import levelzombies.lord.DeadLord;
import levelzombies.mob.Chloris;
import levelzombies.mob.Medusa;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 좀비 도감에 적히는 것 모두. 좀비 21종과 능력 102개 */
public final class Dex {
    /** 능력의 이름과 겹치지 않게 좀비 앞에 붙인다. */
    private static final String FOE = "foe_";

    /**
     * @param grade 등급이면 그 등급, 특수 좀비면 처음 나오는 등급, 보스면 -1
     * @param kind  보스가 아니면 그 종류
     */
    public record Entry(String id, @Nullable Ability ability, @Nullable Kind kind, int grade) {
        public boolean isFoe() {
            return ability == null;
        }

        public boolean isBoss() {
            return ability == null && kind == null;
        }

        public Component name() {
            if (ability != null) return ability.name();
            String own = id.substring(FOE.length());
            if (isBoss()) return new TranslatableComponent("entity.levelzombies." + (own.equals("king_of_dead") ? "dead_lord" : own));
            return kind == Kind.NORMAL ? new TranslatableComponent("levelzombies.dex." + id + ".name") : kind.displayName();
        }

        public MutableComponent text() {
            return new TranslatableComponent("levelzombies.dex." + id);
        }

        /** 능력의 세기나 좀비의 특징 */
        public MutableComponent size() {
            return new TranslatableComponent("levelzombies.dex." + id + ".size");
        }

        public ResourceLocation icon() {
            if (ability != null) return LevelZombies.id("textures/ability/" + id + ".png");
            String own = id.substring(FOE.length());
            return LevelZombies.id("textures/item/" + (kind == Kind.NORMAL ? "zombie_" : "") + own + "_spawn_egg.png");
        }
    }

    public record Chapter(String id, List<Entry> entries) {
        public Component title() {
            return new TranslatableComponent("levelzombies.dex.chapter." + id);
        }
    }

    public static final List<Chapter> FOES = List.of(
            new Chapter("grade", List.of(0, 1, 2, 3, 4, 5).stream().map(grade -> new Entry(FOE + "grade_" + grade, null, Kind.NORMAL, grade)).toList()),
            new Chapter("special", Arrays.stream(Kind.values()).filter(kind -> kind != Kind.NORMAL).map(kind -> new Entry(FOE + kind.id(), null, kind, kind.minGrade())).toList()),
            new Chapter("boss", List.of("medusa", "chloris", "jack", "dawn_priest", "king_of_dead").stream().map(id -> new Entry(FOE + id, null, null, -1)).toList()));
    public static final List<Chapter> ABILITIES = List.of(
            chapter("low", "max_health,attack,hunter,swift,tough,heavy,persistent,light,venom,blazing,slam,infectious"),
            chapter("mid", "giant,berserk,vampiric,frost,cursed,wrecker,thorns,explosive,last_stand,leaper,guardian,mending_aura,terror,barrier,trident_revenge,gluttony,soul_siphon,fellowship"),
            chapter("high", "splitting,twin,summoner,commander,invisible,stealth,blink,flying,digger,arrow_proof,magic_proof,magnet_pull,absorption,stacking,cruelty,adapt,domain,copy,doom,seal"),
            chapter("myth", "zeus,hades,poseidon,midas,chronos,nyx,aphrodite,aion,apollo,titan"),
            chapter("weapon", "trident_volley,throw_damage,range,quick_aim,lightning,pierce,precise_shot,rapid_volley,war_horse"),
            chapter("active", "raise_dead,sacrifice,soul_harvest,offering,killing_instinct,blood_scent,heal,overheal,sharing,last_prayer,banner,escort,avenge_order,dice_roll,fishing,treasure,"
                    + "heal_range,fast_heal,mass_heal,purify,fast_raise,hard_bone,sharp_claw,command_range,battle_cry,iron_formation"),
            chapter("evolved", "dead_lord,blood_feast,revival_light,all_out_attack,ghost_cavalry,storm_eye,mass_charm"));
    private static final Map<String, Entry> ALL = new LinkedHashMap<>();

    static {
        for (List<Chapter> part : List.of(FOES, ABILITIES)) for (Chapter chapter : part) for (Entry entry : chapter.entries()) ALL.put(entry.id(), entry);
    }

    private Dex() {
    }

    private static Chapter chapter(String id, String abilities) {
        return new Chapter(id, Arrays.stream(abilities.split(",")).map(one -> new Entry(one, java.util.Objects.requireNonNull(Abilities.byId(one), one), null, 0)).toList());
    }

    public static Map<String, Entry> all() {
        return java.util.Collections.unmodifiableMap(ALL);
    }

    public static int size() {
        return ALL.size();
    }

    /** 이 몹이 도감의 어느 좀비인지. 도감에 없으면 null */
    @Nullable
    public static String foe(LivingEntity mob) {
        ZombieData data = ZombieData.ready(mob);
        if (data != null) return FOE + (data.kind() == Kind.NORMAL ? "grade_" + data.grade() : data.kind().id());
        if (!BossParty.counts(mob)) return null;
        return FOE + (mob instanceof Medusa ? "medusa" : mob instanceof Chloris ? "chloris" : mob instanceof Jack ? "jack" : mob instanceof DeadLord ? "king_of_dead" : "dawn_priest");
    }
}
