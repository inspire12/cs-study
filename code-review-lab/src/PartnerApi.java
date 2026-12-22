import java.util.concurrent.Semaphore;

class PartnerApi implements Lab.Scenario {
    public long run(boolean fixed) {
        System.out.println("[조건] 연결 2개로 지연 800, 900, 20, 10ms의 호출을 순서대로 모의 실행합니다. 제한 시간은 500ms입니다.");
        var connections = new Semaphore(2);
        int refused = 0;
        for (int latency : new int[]{800, 900, 20, 10}) {
            System.out.printf("[호출 전] 예상 지연=%dms 사용 가능한 연결=%d%n", latency, connections.availablePermits());
            if (!connections.tryAcquire()) {
                refused++;
                continue;
            }
            try {
                if (latency > 500) continue; // 가상 타임아웃
                if (!fixed) connections.release();
            } finally {
                if (fixed) connections.release();
            }
        }
        System.out.printf("[결과] 후속 요청 거절=%d 남은 연결=%d%n", refused, connections.availablePermits());
        return refused + Math.abs(2 - connections.availablePermits());
    }
}
