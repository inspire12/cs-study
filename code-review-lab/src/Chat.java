import java.util.*;

class Chat implements Lab.Scenario {
    public long run(boolean fixed) {
        System.out.println("[조건] 위치 갱신 1,000건을 전송합니다. 느린 연결은 10건마다 1건을 소비하며 대기 한도는 10건입니다.");
        var slow = new ArrayDeque<Integer>();
        int fastReceived = 0;
        int dropped = 0;
        for (int position = 1; position <= 1000; position++) {
            fastReceived++;
            if (fixed && slow.size() == 10) {
                slow.removeFirst();
                dropped++;
            }
            slow.addLast(position);
            if (position % 10 == 0) slow.removeFirst();
        }
        System.out.printf("[결과] 빠른 수신=%d 느린 큐=%d 폐기=%d%n", fastReceived, slow.size(), dropped);
        if (slow.getLast() != 1000 || dropped + slow.size() + 100 != 1000) throw new AssertionError();
        return Math.max(0, slow.size() - 10);
    }
}
