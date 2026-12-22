import java.util.*;

class Chat implements Lab.Scenario {
    public long run(boolean fixed) {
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
        System.out.printf("빠른 수신=%d 느린 큐=%d 폐기=%d%n", fastReceived, slow.size(), dropped);
        if (slow.getLast() != 1000 || dropped + slow.size() + 100 != 1000) throw new AssertionError();
        return Math.max(0, slow.size() - 10);
    }
}
