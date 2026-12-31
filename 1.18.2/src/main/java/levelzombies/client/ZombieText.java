package levelzombies.client;

import levelzombies.ability.Ability;
import levelzombies.ability.Tier;
import levelzombies.client.nemesis.Marks;
import levelzombies.net.NemesisSync;
import levelzombies.net.ZombieSync;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** 화면에 쓸 글. 이름은 모두 언어 파일에서 가져온다. */
final class ZombieText {
    private static final int SHOWN = 12;
    private static final String SEPARATOR = " · ";

    private ZombieText() {
    }

    /** ★★★ 일반 좀비 Lv.7 */
    static Component title(LivingEntity zombie, ZombieSync info) {
        MutableComponent text = new TextComponent("");
        if (info.grade() > 0) text.append(new TextComponent("★".repeat(info.grade()) + " ").withStyle(ChatFormatting.GOLD));
        text.append(name(zombie, info));
        // 아직 되살아날 수 있다는 표시
        if (info.canRevive()) text.append(new TextComponent(" ☠").withStyle(ChatFormatting.DARK_AQUA));
        if (info.raging()) text.append(new TextComponent(" ")).append(new TranslatableComponent("levelzombies.raging").withStyle(ChatFormatting.RED));
        return text;
    }

    /** 일반 좀비 Lv.7 */
    static Component name(LivingEntity zombie, ZombieSync info) {
        // 수배된 좀비는 별명으로 부른다.
        if (info.badge().isWanted() && !zombie.hasCustomName()) {
            NemesisSync mark = Marks.get(zombie);
            Component alias = mark == null || mark.owner() == null ? info.badge().alias().copy().withStyle(ChatFormatting.GOLD)
                    : new TranslatableComponent("levelzombies.nemesis.bar", info.badge().alias(), mark.name()).withStyle(Marks.isMine(mark) ? ChatFormatting.RED : ChatFormatting.GOLD);
            return new TextComponent("").append(alias).append(new TextComponent(" Lv." + info.level()).withStyle(ChatFormatting.YELLOW));
        }
        Component name = zombie.hasCustomName() ? zombie.getCustomName()
                : zombie.getType() == EntityType.ZOMBIE ? info.kind().displayName()
                : zombie.getType().getDescription();
        if (!info.swallowed().isEmpty() && !zombie.hasCustomName()) name = new TranslatableComponent("levelzombies.swallowed", info.swallowed(), name);
        return new TextComponent("").append(name).append(new TextComponent(" Lv." + info.level()).withStyle(ChatFormatting.YELLOW));
    }

    /** 신화, 상위 스킬, 그다음은 레벨이 높은 순서 */
    static List<Map.Entry<Ability, Integer>> sorted(ZombieSync info) {
        return info.abilities().entrySet().stream()
                .sorted(Comparator
                        .comparing((Map.Entry<Ability, Integer> entry) -> entry.getKey().tier != Tier.MYTHIC)
                        .thenComparing(entry -> entry.getKey().tier != Tier.EVOLVED)
                        .thenComparing(Map.Entry.<Ability, Integer>comparingByValue().reversed())
                        .thenComparing(entry -> -entry.getKey().tier.ordinal())
                        .thenComparing(entry -> entry.getKey().id))
                .toList();
    }

    /** 재빠른 3 · 가시 2  +4. 폭을 넘으면 능력 단위로 줄을 바꾼다. 웅크리고 볼 때만 쓴다. */
    static List<Component> abilities(ZombieSync info, Font font, int maxWidth) {
        List<Map.Entry<Ability, Integer>> sorted = sorted(info);
        List<MutableComponent> parts = new ArrayList<>();
        for (var entry : sorted.subList(0, Math.min(SHOWN, sorted.size()))) {
            Ability ability = entry.getKey();
            parts.add(new TextComponent(info.night().contains(ability) ? "☽" : "").append(ability.name()).append(" " + entry.getValue())
                    .withStyle(ability.tier == Tier.MYTHIC ? ChatFormatting.GOLD : ability.tier == Tier.EVOLVED ? ChatFormatting.RED : ChatFormatting.WHITE));
        }
        if (sorted.size() > SHOWN) {
            parts.add(new TextComponent("+" + (sorted.size() - SHOWN)).withStyle(ChatFormatting.GRAY));
        }

        List<Component> lines = new ArrayList<>();
        MutableComponent line = null;
        for (MutableComponent part : parts) {
            if (line != null && font.width(line) + font.width(SEPARATOR) + font.width(part) <= maxWidth) {
                line.append(SEPARATOR).append(part);
            } else {
                line = new TextComponent("").append(part);
                lines.add(line);
            }
        }
        return lines;
    }

    static String health(LivingEntity zombie, ZombieSync info) {
        return Math.round(Math.ceil(zombie.getHealth() * info.healthScale())) + " / "
                + Math.round(zombie.getMaxHealth() * info.healthScale());
    }
}
