package levelzombies.myth;

import net.minecraft.world.item.ItemStack;

import net.minecraft.util.RandomSource;

/** 스타포스. 정수로 별을 붙인다. 무기는 높은 별에서 부서질 수 있고, 생활 도구는 부서지지 않는다. */
public final class StarForce {
    public static final int MAX = 15;
    /** 별이 이만큼 있을 때부터 실패하면 별이 내려간다. */
    private static final int DROPS_FROM = 5;
    private static final int BREAKS_FROM = 10;
    /** 한 번 이만큼 붙이면 실패해도 이 아래로 내려가지 않는다. */
    public static final int FLOOR = 10;
    private static final int BREAK_CHANCE = 5;
    /** 연달아 이만큼 실패하면 다음은 반드시 성공한다. */
    public static final int FAILS = 2;
    /** 별이 0개일 때부터 하나를 더 붙일 확률 */
    private static final int[] CHANCE = {95, 90, 85, 80, 75, 70, 65, 60, 55, 50, 45, 41, 37, 34, 30};

    public enum Result {
        SUCCESS, KEPT, DROPPED, BROKEN,
        /** 부서질 것을 부적이 대신 타서 막았다. */
        SAVED
    }

    private StarForce() {
    }

    public static int stars(ItemStack stack) {
        return Math.max(0, Math.min(MAX, MythGear.data(stack).getInt("Stars")));
    }

    static void setStars(ItemStack stack, int stars) {
        MythGear.edit(stack).putInt("Stars", stars);
    }

    public static int fails(ItemStack stack) {
        return MythGear.data(stack).getInt("Fails");
    }

    /** 다음 별에 드는 정수 */
    public static int cost(ItemStack stack) {
        return stars(stack) + 1;
    }

    public static int success(ItemStack stack) {
        return fails(stack) >= FAILS ? 100 : CHANCE[Math.min(stars(stack), MAX - 1)];
    }

    public static int breaking(ItemStack stack) {
        return stack.getItem() instanceof MythWeapon && stars(stack) >= BREAKS_FROM && success(stack) < 100 ? BREAK_CHANCE : 0;
    }

    /** 별이 내려갈 확률. 별이 적거나 안전선에 있으면 실패해도 그대로다. */
    public static int dropping(ItemStack stack) {
        return stars(stack) < DROPS_FROM || stars(stack) == FLOOR ? 0 : 100 - success(stack) - breaking(stack);
    }

    /** 별을 하나 붙여 본다. BROKEN이면 부르는 쪽이 부서진 무기로 바꾼다. */
    static Result tryStar(ItemStack stack, RandomSource random) {
        return tryStar(stack, random.nextInt(100));
    }

    /** 부서졌을 때 부적으로 되돌린다. 별은 그대로 남는다. */
    static void save(ItemStack stack) {
        MythGear.edit(stack).putInt("Fails", fails(stack) + 1);
    }

    /** dice는 0에서 99 */
    public static Result tryStar(ItemStack stack, int dice) {
        int stars = stars(stack), success = success(stack);
        if (dice < success) {
            setStars(stack, stars + 1);
            MythGear.edit(stack).putInt("Fails", 0);
            return Result.SUCCESS;
        }
        if (dice < success + breaking(stack)) return Result.BROKEN;
        boolean drops = dropping(stack) > 0;
        MythGear.edit(stack).putInt("Fails", fails(stack) + 1);
        if (!drops) return Result.KEPT;
        setStars(stack, stars - 1);
        return Result.DROPPED;
    }
}
