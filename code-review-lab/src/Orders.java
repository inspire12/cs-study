import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

class Orders implements Lab.Scenario {
    public long run(boolean fixed) throws Exception {
        System.out.println("[조건] 워커 2개가 대기하는 동안 주문 100건을 제출합니다. 대기열 허용치는 10건입니다.");
        var gate = new CountDownLatch(1);
        var done = new AtomicInteger();
        int rejected = 0;
        BlockingQueue<Runnable> queue = fixed ? new ArrayBlockingQueue<>(10) : new LinkedBlockingQueue<>();
        try (var pool = new ThreadPoolExecutor(2, 2, 0, TimeUnit.SECONDS, queue)) {
            try {
                for (int i = 0; i < 100; i++) {
                    try {
                        pool.execute(() -> {
                            try { gate.await(); done.incrementAndGet(); }
                            catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                        });
                    } catch (RejectedExecutionException e) {
                        rejected++; // 호출자에게 재시도 필요 응답
                    }
                }
                System.out.printf("[결과] 대기=%d 거절=%d%n", queue.size(), rejected);
            } finally { gate.countDown(); }
        }
        if (done.get() + rejected != 100) throw new AssertionError();
        return Math.max(0, done.get() - 12);
    }
}
