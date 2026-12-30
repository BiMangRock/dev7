package levelzombies;

import net.minecraft.util.RandomSource;

import java.util.Collections;
import java.util.List;

/** Collections.shuffle은 게임의 난수를 받지 않는다. */
public final class Shuffle {
    private Shuffle() {
    }

    public static void of(List<?> list, RandomSource random) {
        for (int i = list.size(); i > 1; i--) Collections.swap(list, i - 1, random.nextInt(i));
    }
}
