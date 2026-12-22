import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.stream.IntStream;

class Profiles implements Lab.Scenario {
    public long run(boolean fixed) throws Exception {
        System.out.println("[조건] 비어 있는 캐시에 같은 사용자 요청 8개가 동시에 도착합니다. 원본을 몇 번 읽는지 확인합니다.");
        var cache = new ConcurrentHashMap<Integer, String>();
        var reads = new AtomicInteger();
        var gate = new CyclicBarrier(8);
        Callable<String> lookup = () -> {
            String hit = cache.get(42);
            if (hit != null) return hit;
            gate.await(5, TimeUnit.SECONDS);
            if (fixed) return cache.computeIfAbsent(42, id -> load(reads));
            String user = load(reads);
            cache.put(42, user);
            return user;
        };
        try (var pool = Executors.newFixedThreadPool(8)) {
            var tasks = IntStream.range(0, 8).mapToObj(i -> pool.submit(lookup)).toList();
            for (var task : tasks) if (!"user42".equals(task.get())) throw new AssertionError();
        }
        System.out.printf("[결과] 동일 키 요청=8 원본 조회=%d%n", reads.get());
        return Math.abs(reads.get() - 1);
    }

    String load(AtomicInteger reads) {
        reads.incrementAndGet();
        return "user42";
    }
}
