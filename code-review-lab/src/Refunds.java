import java.util.*;

class Refunds implements Lab.Scenario {
    public long run(boolean fixed) {
        Set<String> providerReceipts = new HashSet<>();
        boolean committed = false;
        for (int attempt = 1; !committed; attempt++) {
            String key = fixed ? "refund-42" : "refund-42-" + attempt;
            providerReceipts.add(key); // 결제사는 같은 키에 한 번만 지급
            if (attempt == 1) continue; // 지급 후 응답 유실, 로컬 기록 없음
            committed = true;
        }
        System.out.printf("요청액=5000원 실제 지급=%d원%n", providerReceipts.size() * 5000);
        return Math.abs(providerReceipts.size() - 1);
    }
}
