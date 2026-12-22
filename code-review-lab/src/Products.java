import java.util.*;
import java.util.stream.IntStream;

class Products implements Lab.Scenario {
    public long run(boolean fixed) {
        System.out.println("[조건] 정렬된 ID 10만 개에서 99980부터 20개를 찾습니다. 순회 횟수에는 시작 위치 탐색 비용이 빠져 있습니다.");
        int[] ids = IntStream.range(0, 100_000).toArray();
        int target = 99_980;
        int start = fixed ? Arrays.binarySearch(ids, target) : 0;
        int scanned = 0;
        var page = new ArrayList<Integer>();
        for (int i = start; i < ids.length && page.size() < 20; i++) {
            scanned++;
            if (ids[i] >= target) page.add(ids[i]);
        }
        if (page.size() != 20 || page.getFirst() != target) throw new AssertionError();
        System.out.printf("[결과] 반환=%d 시작 위치 결정 후 순회=%d%n", page.size(), scanned);
        return scanned - 20;
    }
}
