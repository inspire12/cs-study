import java.util.*;

class Refunds implements Lab.Scenario {
    public long run(boolean fixed) {
        System.out.println("[조건] 5,000원 환불 요청이 지급 직후 응답을 잃었습니다. 같은 환불을 다시 요청합니다.");
        Set<String> providerReceipts = new HashSet<>();
        boolean committed = false;
        for (int attempt = 1; !committed; attempt++) {
            String key = fixed ? "refund-42" : "refund-42-" + attempt;
            boolean paid = providerReceipts.add(key);
            System.out.printf("[시도 %d] 키=%s 처리=%s%n", attempt, key, paid ? "지급" : "기존 지급 확인");
            if (attempt == 1) continue; // 지급 후 응답 유실, 로컬 기록 없음
            committed = true;
        }
        System.out.printf("[결과] 요청액=5000원 실제 지급=%d원%n", providerReceipts.size() * 5000);
        return Math.abs(providerReceipts.size() - 1);
    }
}
