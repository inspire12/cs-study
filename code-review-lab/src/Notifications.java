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

        List<Sent> getRecentHistory() {
            return history.stream().skip(Math.max(0, history.size() - 100)).toList();
        }
    }

    public long run(boolean fixed) {
        var service = new NotificationService(n -> {});
        var revised = new RevisedService();
        for (int i = 1; i <= 2000; i++) {
            var n = new Notification(i, new byte[10_000]);
            if (fixed) revised.process(n, service.sender);
            else service.process(n);
        }
        var ids = fixed ? revised.recent().stream().map(Receipt::id).toList()
                        : service.getRecentHistory().stream().map(s -> s.notification.id).toList();
        int stored = fixed ? revised.history.size() : service.history.size();
        long bytes = service.history.stream().mapToLong(s -> s.notification.body.length).sum();
        System.out.printf("조회=%d 저장=%d 이력이 참조하는 본문=%d bytes%n", ids.size(), stored, bytes);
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
