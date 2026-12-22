import java.util.*;

class Events implements Lab.Scenario {
    public long run(boolean fixed) {
        Set<Long> processed = new HashSet<>();
        int balance = 0;
        // offset 7의 적립 직후, offset 커밋 전에 재시작
        for (long eventId : new long[]{7, 7, 8}) {
            if (fixed && !processed.add(eventId)) continue;
            balance += 100;
        }
        System.out.printf("서로 다른 이벤트=2 적립=%d%n", balance);
        return Math.abs(balance - 200);
    }
}
