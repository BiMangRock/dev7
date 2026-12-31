package levelzombies.nemesis;

import levelzombies.ability.Abilities;
import levelzombies.ability.Ability;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** 숙적이 이름의 주인에게 맞으면서 배운 것. 이기면 그 힘이 증표에 담긴다. */
public enum Lesson {
    /** 칼로 싸웠다. */
    THORNS("thorns"),
    /** 활로 싸웠다. */
    ARROW("arrow_proof"),
    /** 마법으로 싸웠다. */
    MAGIC("magic_proof");

    private final String ability;

    Lesson(String ability) {
        this.ability = ability;
    }

    public Ability ability() {
        return Abilities.byId(ability);
    }

    /** 증표를 새긴 무기가 하는 일 */
    public Component power() {
        return new TranslatableComponent("levelzombies.nemesis.power." + name().toLowerCase(Locale.ROOT));
    }

    public static int pack(List<Lesson> lessons) {
        int bits = 0;
        for (Lesson lesson : lessons) bits |= 1 << lesson.ordinal();
        return bits;
    }

    public static List<Lesson> unpack(int bits) {
        List<Lesson> lessons = new ArrayList<>();
        for (Lesson lesson : values()) if ((bits >> lesson.ordinal() & 1) != 0) lessons.add(lesson);
        return lessons;
    }
}
