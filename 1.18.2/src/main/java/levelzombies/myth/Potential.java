package levelzombies.myth;

import levelzombies.ability.Seals;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.function.Predicate;

/** 잠재능력. 큐브로 옵션 세 줄을 다시 뽑고, 가끔 단계가 오른다. */
public final class Potential {
    public static final int LINES = 3;
    private static final String LIST = "Lines";
    private static final String TIER = "Tier";
    /** 둘째와 셋째 줄이 첫 줄만큼 좋은 단계로 나올 확률 */
    private static final double SAME_TIER = 0.3;

    /** 옵션 줄의 단계 */
    public enum Tier {
        RARE(0x5FB8FF, 0.12),
        EPIC(0xB98AF0, 0.06),
        UNIQUE(0xFFD866, 0.03),
        LEGEND(0x9BF58A, 0);

        public final int color;
        private final double rise;

        Tier(int color, double rise) {
            this.color = color;
            this.rise = rise;
        }

        public Component title() {
            return new TranslatableComponent("levelzombies.tier." + name().toLowerCase(Locale.ROOT));
        }
    }

    /** 옵션의 종류. 값은 레어, 에픽, 유니크, 레전드리 차례이고 0이면 그 단계에서는 안 나온다. */
    public enum Option {
        ATTACK(Potential::isWeapon, 3, 6, 9, 12),
        BOSS(Potential::isWeapon, 5, 10, 15, 20),
        DRAIN(Potential::isWeapon, 1, 2, 4, 6),
        SKILL(Potential::isWeapon, 5, 10, 15, 20),
        GAUGE(Potential::isWeapon, 8, 15, 25, 40),
        HEALTH(Potential::isWeapon, 1, 2, 3, 4),
        SPEED(Potential::isWeapon, 3, 5, 7, 10),
        COOLDOWN(item -> true, 4, 8, 12, 16),
        RANGE(item -> item instanceof MythTool && !(item instanceof PanSickle), 0, 1, 1, 2),
        FREE(item -> item instanceof MythTool, 3, 5, 7, 10),
        STUDY(item -> item instanceof MythTool, 10, 20, 30, 50),
        HARVEST(item -> item instanceof DemeterStaff, 10, 20, 35, 50),
        FLOCK(item -> item instanceof PanSickle, 0, 0, 1, 2),
        RARE_ANIMAL(item -> item instanceof PanSickle, 5, 10, 15, 25),
        LASTING(item -> item instanceof PersephoneStaff || item instanceof DionysusCup, 10, 20, 30, 50);

        private final Predicate<Item> fits;
        private final int[] values;

        Option(Predicate<Item> fits, int... values) {
            this.fits = fits;
            this.values = values;
        }

        private boolean fits(Item item, Tier tier) {
            return fits.test(item) && values[tier.ordinal()] > 0;
        }
    }

    /** 옵션 한 줄 */
    public record Line(Option option, Tier tier) {
        public int value() {
            return option.values[tier.ordinal()];
        }

        public Component text() {
            return new TranslatableComponent("levelzombies.option." + option.name().toLowerCase(Locale.ROOT), value());
        }
    }

    private Potential() {
    }

    private static boolean isWeapon(Item item) {
        return item instanceof MythWeapon;
    }

    /** 아직 큐브를 안 썼으면 null */
    @Nullable
    public static Tier tier(ItemStack stack) {
        int tier = MythGear.data(stack).getInt(TIER);
        return tier <= 0 ? null : Tier.values()[Math.min(tier, Tier.values().length) - 1];
    }

    public static List<Line> lines(ItemStack stack) {
        List<Line> lines = new ArrayList<>();
        for (Tag tag : MythGear.data(stack).getList(LIST, Tag.TAG_COMPOUND)) {
            CompoundTag line = (CompoundTag) tag;
            // 없어진 옵션은 건너뛴다.
            Arrays.stream(Option.values()).filter(option -> option.name().equals(line.getString("Option"))).findFirst()
                    .ifPresent(option -> lines.add(new Line(option, Tier.values()[Math.max(0, Math.min(Tier.values().length - 1, line.getInt(TIER)))])));
        }
        return lines;
    }

    /** 같은 옵션 줄을 모두 더한 값 */
    public static int sum(ItemStack stack, Option option) {
        if (!MythGear.data(stack).contains(LIST)) return 0;
        int sum = 0;
        for (Line line : lines(stack)) if (line.option == option) sum += line.value();
        return sum;
    }

    /** 1에 percent를 더한 배율 */
    static float more(ItemStack stack, Option option) {
        return 1 + sum(stack, option) / 100F;
    }

    /** 세 줄을 새로 뽑는다. 단계는 내려가지 않는다. */
    public static void roll(ItemStack stack, Random random) {
        Tier now = tier(stack);
        Tier next = now == null ? Tier.RARE : random.nextDouble() < now.rise ? Tier.values()[now.ordinal() + 1] : now;
        ListTag list = new ListTag();
        for (int i = 0; i < LINES; i++) {
            boolean lower = i > 0 && next != Tier.RARE && random.nextDouble() >= SAME_TIER;
            Tier tier = lower ? Tier.values()[next.ordinal() - 1] : next;
            List<Option> fitting = Arrays.stream(Option.values()).filter(option -> option.fits(stack.getItem(), tier)).toList();
            CompoundTag line = new CompoundTag();
            line.putString("Option", fitting.get(random.nextInt(fitting.size())).name());
            line.putInt(TIER, tier.ordinal());
            list.add(line);
        }
        MythGear.edit(stack).put(LIST, list);
        MythGear.edit(stack).putInt(TIER, next.ordinal() + 1);
    }
}
