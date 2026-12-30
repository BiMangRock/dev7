package levelzombies.lord;

import levelzombies.data.Kind;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 뭉쳐 있는 좀비들의 종류.
 *
 * @param most    일반 좀비를 뺀, 많이 섞인 순서의 종류. 최대 셋
 * @param normals 일반 좀비의 수
 * @param total   모두 합친 수
 */
public record Mix(List<Part> most, int normals, int total) {
    public record Part(Kind kind, int count) {
    }

    private static final int MAX_KINDS = 3;

    /** 글자 하나가 좀비 한 마리의 종류다. each는 한 글자를 몇 마리로 칠지 */
    static Mix read(String crew, int each) {
        int[] counts = new int[Kind.values().length];
        for (int i = 0; i < crew.length(); i++) counts[crew.charAt(i) - 'a'] += each;
        List<Part> parts = new ArrayList<>();
        for (Kind kind : Kind.values()) if (kind != Kind.NORMAL && counts[kind.ordinal()] > 0) parts.add(new Part(kind, counts[kind.ordinal()]));
        parts.sort(Comparator.comparingInt((Part part) -> -part.count).thenComparingInt(part -> crew.indexOf(letter(part.kind))));
        return new Mix(List.copyOf(parts.subList(0, Math.min(MAX_KINDS, parts.size()))), counts[Kind.NORMAL.ordinal()], crew.length() * each);
    }

    static char letter(Kind kind) {
        return (char) ('a' + kind.ordinal());
    }

    public int count(Kind kind) {
        if (kind == Kind.NORMAL) return normals;
        return most.stream().filter(part -> part.kind == kind).mapToInt(Part::count).sum();
    }
}
