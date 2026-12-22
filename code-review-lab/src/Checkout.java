import java.util.*;

class Checkout implements Lab.Scenario {
    public long run(boolean fixed) {
        int stock = 2;
        Set<String> payments = new HashSet<>();
        Set<String> completed = new HashSet<>();
        for (String order : List.of("A", "A", "B")) {
            if (fixed && completed.contains(order)) continue;
            if (stock == 0) continue;
            stock--;
            payments.add(order); // 결제사는 주문 번호로 중복 제거
            completed.add(order);
        }
        System.out.printf("남은 재고=%d 결제=%d 완료 주문=%d%n", stock, payments.size(), completed.size());
        return Math.abs(2 - completed.size()) + Math.abs(2 - payments.size()) + Math.abs(stock);
    }
}
