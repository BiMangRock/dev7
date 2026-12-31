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
    },
    /** [영역 전개]의 돔 안. 표의 비율은 공격력이고 속도는 그 절반만 오른다. */
    DOMAIN {
        @Override
        public void addStats(Stats stats, int lv) {
            double power = Ability.at(lv, 0.2, 0.28, 0.35, 0.42, 0.5);
            stats.attackPercent += power;
            stats.speedPercent += power / 2;
        }
    };

    public abstract void addStats(Stats stats, int lv);
}
