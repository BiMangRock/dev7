package levelzombies.ability;

/** 다른 좀비에게서 잠깐 받는 강화. 같은 종류는 겹치지 않고 가장 높은 하나만 적용된다. */
public enum Boost {
    /** [생명의 깃발] */
    BANNER {
        @Override
        public void addStats(Stats stats, int lv) {
            stats.healthPercent += Ability.at(lv, 0.1, 0.15, 0.2, 0.3, 0.4);
        }
    },
    /** [전투 함성] */
    CRY {
        @Override
        public void addStats(Stats stats, int lv) {
            stats.attackPercent += 0.1 * lv;
        }
    },
    /** [총공격 명령] */
    RUSH {
        @Override
        public void addStats(Stats stats, int lv) {
            stats.speedPercent += 0.3 + 0.05 * lv;
        }
    },
    /** [복수 명령] */
    FURY {
        @Override
        public void addStats(Stats stats, int lv) {
            stats.attackPercent += 0.1 * lv;
            stats.speedPercent += 0.05 * lv;
        }
    };

    public abstract void addStats(Stats stats, int lv);
}
