import java.util.*;

class Events implements Lab.Scenario {
    public long run(boolean fixed) {
        System.out.println("[조건] 이벤트 7 처리 후 오프셋 기록 전에 재시작합니다. 입력 순서는 7, 7, 8이며 건당 100점을 적립합니다.");
        Set<Long> processed = new HashSet<>();
        int balance = 0;
        // offset 7의 적립 직후, offset 커밋 전에 재시작
        for (long eventId : new long[]{7, 7, 8}) {
            boolean apply = !fixed || processed.add(eventId);
            if (apply) balance += 100;
            System.out.printf("[이벤트 %d] %s, 잔액=%d%n", eventId, apply ? "적립" : "중복 제외", balance);
        }
        System.out.printf("[결과] 서로 다른 이벤트=2 적립=%d%n", balance);
        return Math.abs(balance - 200);
    }
}
