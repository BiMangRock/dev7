package levelzombies.grove;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;

import java.util.Locale;

/** 꽃가루 주머니에 든 가루 */
public enum Dust {
    SLEEP(Spell.SLEEP), SNEEZE(Spell.SNEEZE), SPARK(Spell.SPARK);

    final Spell spell;

    Dust(Spell spell) {
        this.spell = spell;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component title() {
        return new TranslatableComponent("levelzombies.dust." + id());
    }

    public Component about() {
        return new TranslatableComponent("levelzombies.dust." + id() + ".about");
    }
}
