package levelzombies.net;

import levelzombies.ability.Ability;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;

import javax.annotation.Nullable;

/**
 * 화면 위에 잠깐 뜨는 글.
 *
 * @param kind PLATE는 판 위의 한 줄, LETTER는 숙적의 편지, FELLOW는 동료애로 얻은 능력
 * @param from 편지면 보낸 좀비의 이름
 * @param icon 동료애면 능력의 번호
 */
public record NemesisNote(Kind kind, Component text, Component from, String icon) {
    public enum Kind {PLATE, LETTER, FELLOW}

    public static NemesisNote plate(Component text) {
        return new NemesisNote(Kind.PLATE, text, new TextComponent(""), "");
    }

    public static NemesisNote letter(String to, Component from) {
        return new NemesisNote(Kind.LETTER, new TextComponent(to), from, "");
    }

    public static NemesisNote fellow(@Nullable Ability ability, int lv) {
        Component text = ability == null ? new TranslatableComponent("levelzombies.fellowship.nothing") : new TranslatableComponent("levelzombies.fellowship.gain", ability.name(), lv);
        return new NemesisNote(Kind.FELLOW, text, new TranslatableComponent("levelzombies.fellowship.health"), ability == null ? "" : ability.id);
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeEnum(kind);
        buffer.writeComponent(text);
        buffer.writeComponent(from);
        buffer.writeUtf(icon, 64);
    }

    public static NemesisNote read(FriendlyByteBuf buffer) {
        return new NemesisNote(buffer.readEnum(Kind.class), buffer.readComponent(), buffer.readComponent(), buffer.readUtf(64));
    }
}
