package levelzombies.client.mob;

/** 동작이 바뀌면 앞 자세에서 새 자세로 잠깐 섞어 끊기지 않게 이어 간다. 몹 하나가 하나씩 갖는다. */
final class Blend {
    private Object doing;
    private float changed;
    private float[] last;
    private float[] from;

    /** 동작을 다 덮은 뒤에 부른다. now는 틱, length는 섞는 시간(초) */
    void apply(BoneModel bones, Object doing, float now, float length) {
        if (last != null && last.length != bones.bones().size() * 9) last = from = null;
        if (!doing.equals(this.doing)) {
            this.doing = doing;
            changed = now;
            from = last == null ? null : last.clone();
        }
        float part = (now - changed) / 20 / length;
        if (from != null && part >= 0 && part < 1) bones.pullBack(from, 1 - part * part * (3 - 2 * part));
        last = bones.save(last);
    }
}
