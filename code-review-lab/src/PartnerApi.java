import java.util.concurrent.Semaphore;

class PartnerApi implements Lab.Scenario {
    public long run(boolean fixed) {
        var connections = new Semaphore(2);
        int refused = 0;
        for (int latency : new int[]{800, 900, 20, 10}) {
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
        System.out.printf("후속 요청 거절=%d 남은 연결=%d%n", refused, connections.availablePermits());
        return refused + Math.abs(2 - connections.availablePermits());
    }
}
