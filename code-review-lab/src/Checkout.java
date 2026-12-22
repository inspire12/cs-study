import java.util.*;

class Checkout implements Lab.Scenario {
    public long run(boolean fixed) {
        System.out.println("[조건] 재고 2개에 주문 A, A 재시도, B가 들어옵니다. 결제사는 주문 번호당 한 번만 결제합니다.");
        int stock = 2;
        Set<String> payments = new HashSet<>();
        Set<String> completed = new HashSet<>();
        for (String order : List.of("A", "A", "B")) {
            System.out.printf("[주문 %s 진입] 재고=%d 이전 완료=%b%n", order, stock, completed.contains(order));
            if (fixed && completed.contains(order)) continue;
            if (stock == 0) continue;
            stock--;
            payments.add(order); // 결제사는 주문 번호로 중복 제거
            completed.add(order);
        }
        System.out.printf("[결과] 남은 재고=%d 결제=%d 완료 주문=%d%n", stock, payments.size(), completed.size());
        return Math.abs(2 - completed.size()) + Math.abs(2 - payments.size()) + Math.abs(stock);
    }
}
