import java.time.Instant;
import java.util.*;
import java.util.function.Consumer;

class Notifications implements Lab.Scenario {
    record Notification(long id, byte[] body) {}
    record Sent(Notification notification, Instant sentAt) {}

    static class NotificationService {
        final Consumer<Notification> sender;
        final Deque<Sent> history = new ArrayDeque<>();

        NotificationService(Consumer<Notification> sender) { this.sender = sender; }

        void process(Notification notification) {
            sender.accept(notification);
            history.addLast(new Sent(notification, Instant.now()));
        }

        long bodyBytes() {
            return history.stream().mapToLong(s -> s.notification.body.length).sum();
        }

        List<Sent> getRecentHistory() {
            return history.stream().skip(Math.max(0, history.size() - 100)).toList();
        }
    }

    public long run(boolean fixed) {
        System.out.println("[조건] 본문이 각각 10,000 bytes인 알림을 2,000건 발송합니다. 조회 대상은 최근 100건입니다.");
        var service = new NotificationService(n -> {});
        var revised = new RevisedService();
        for (int i = 1; i <= 2000; i++) {
            var n = new Notification(i, new byte[10_000]);
            if (fixed) revised.process(n, service.sender);
            else service.process(n);
            if (i == 1 || i == 100 || i == 101 || i == 2000) {
                var recent = fixed ? revised.recent().stream().map(Receipt::id).toList()
                                   : service.getRecentHistory().stream().map(s -> s.notification.id).toList();
                int count = fixed ? revised.history.size() : service.history.size();
                long first = fixed ? revised.history.getFirst().id : service.history.getFirst().notification.id;
                System.out.printf("[%,d건 발송 후] 저장=%,d건(첫 ID=%d), 조회=%d건(ID %d~%d), 본문=%,d bytes%n",
                        i, count, first, recent.size(), recent.getFirst(), recent.getLast(), service.bodyBytes());
            }
        }
        var ids = fixed ? revised.recent().stream().map(Receipt::id).toList()
                        : service.getRecentHistory().stream().map(s -> s.notification.id).toList();
        int stored = fixed ? revised.history.size() : service.history.size();
        long bytes = service.bodyBytes(); // 이 실험에서 Receipt는 본문을 보관하지 않는다.
        System.out.println("[해석] 본문 크기는 이력에서 참조하는 배열 길이의 합입니다. JVM 전체 힙 사용량은 별도로 측정해야 합니다.");
        if (stored > ids.size())
            System.out.printf("[관찰] 조회 결과에서 제외된 %,d건도 history에 남아 있습니다.%n", stored - ids.size());
        if (!ids.equals(java.util.stream.LongStream.rangeClosed(1901, 2000).boxed().toList()))
            throw new AssertionError("최근 100건 순서 오류");
        return bytes + Math.abs(stored - 100);
    }

    record Receipt(long id, Instant sentAt) {}

    static class RevisedService {
        final Deque<Receipt> history = new ArrayDeque<>();

        void process(Notification n, Consumer<Notification> sender) {
            sender.accept(n);
            synchronized (history) {
                history.addLast(new Receipt(n.id, Instant.now()));
                if (history.size() > 100) history.removeFirst();
            }
        }

        List<Receipt> recent() {
            synchronized (history) { return List.copyOf(history); }
        }
    }
}
