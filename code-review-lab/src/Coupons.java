import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

class Coupons implements Lab.Scenario {
    public long run(boolean fixed) throws Exception {
        System.out.println("[조건] 재고 1장을 두 요청이 모두 확인한 뒤 동시에 발급을 시도합니다. 발급 수와 잔여 재고를 확인합니다.");
        var stock = new AtomicInteger(1);
        var issued = new AtomicInteger();
        var gate = new CyclicBarrier(2);
        Callable<Void> claim = () -> {
            if (stock.get() > 0) {
                gate.await(5, TimeUnit.SECONDS); // 두 요청이 재고를 읽은 직후
                if (fixed) {
                    if (!stock.compareAndSet(1, 0)) return null;
                } else {
                    stock.decrementAndGet();
                }
                issued.incrementAndGet();
            }
            return null;
        };
        try (var pool = Executors.newFixedThreadPool(2)) {
            var a = pool.submit(claim);
            var b = pool.submit(claim);
            a.get();
            b.get();
        }
        System.out.printf("[결과] 발급=%d 잔여=%d%n", issued.get(), stock.get());
        return Math.abs(issued.get() - 1) + Math.abs(stock.get());
    }
}
