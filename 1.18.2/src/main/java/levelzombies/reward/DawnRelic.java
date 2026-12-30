package levelzombies.reward;

import levelzombies.relic.Relic;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** 여명의 유물과 숲의 무기. 신들의 모루에서 여신의 조각이나 에메랄드로 강화한다. 강화 수는 별 강화와 따로 저장한다. */
public abstract class DawnRelic extends Relic {
    private static final String KEY = "DawnUpgrade";

    /** 강화하면 달라지는 숫자 하나. unit은 언어 파일의 "levelzombies.upgrade.unit.이름" */
    public record Stat(String name, String unit, double value) {
        private Component amount() {
            return new TranslatableComponent("levelzombies.upgrade.unit." + unit, trim(value));
        }

        public Component now() {
            return new TranslatableComponent("levelzombies.upgrade." + name).append(" ").append(amount());
        }

        /** 지금 → 다음 */
        public Component to(Stat next) {
            return next.value == value ? now() : now().copy().append(" → ").append(next.amount());
        }

        /** 소수점 아래 첫째 자리까지만, 0이면 뺀다. */
        private static String trim(double value) {
            long tenths = Math.round(value * 10);
            return tenths % 10 == 0 ? Long.toString(tenths / 10) : Double.toString(tenths / 10.0);
        }
    }

    protected DawnRelic(Properties properties) {
        super(properties);
    }

    public static int level(ItemStack stack) {
        return stack.hasTag() ? Math.max(0, stack.getTag().getInt(KEY)) : 0;
    }

    public static void setLevel(ItemStack stack, int level) {
        stack.getOrCreateTag().putInt(KEY, Math.max(0, level));
    }

    /** 이 유물의 숫자들. 창과 설명에 이 차례로 보인다. */
    public abstract List<Stat> stats(ItemStack stack, int level);

    /** 여기까지만 강화한다. 여명의 유물은 끝이 없다. */
    public int most() {
        return Integer.MAX_VALUE;
    }

    /** level단계에서 한 번 더 올릴 때 드는 여신의 조각 */
    public long cost(int level) {
        return Powers.cost(level);
    }

    /** 손에 들었을 때의 모델 */
    public abstract String model(ItemStack stack);

    /** 둘 다 유물이고 같은 종류인가 */
    public static boolean isSame(ItemStack a, ItemStack b) {
        return a.getItem() instanceof DawnRelic && a.getItem() == b.getItem();
    }

    @Override
    public Component getName(ItemStack stack) {
        Component name = super.getName(stack);
        return level(stack) == 0 ? name : name.copy().append(" +" + level(stack));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        for (Stat stat : stats(stack, level(stack))) lines.add(stat.now().copy().withStyle(ChatFormatting.GOLD));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return false;
    }

    /** 강화나 경험치만 바뀌었으면 손을 다시 들지 않는다. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack from, ItemStack to, boolean slotChanged) {
        return slotChanged || from.getItem() != to.getItem();
    }
}
