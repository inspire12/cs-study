import java.util.*;

public class Lab {
    interface Scenario {
        // Return the number of observed requirement violations or excess units.
        long run(boolean fixed) throws Exception;
    }

    static final List<Scenario> lessons = List.of(
        new Notifications(), new Coupons(), new Orders(), new Refunds(),
        new Products(), new Profiles(), new PartnerApi(), new Download(),
        new Events(), new Access(), new Chat(), new Checkout()
    );

    public static void main(String[] args) throws Exception {
        String id = args.length == 0 ? "01" : args[0];
        String mode = args.length < 2 ? "review" : args[1];
        if (!id.matches("all|0?[1-9]|1[0-2]") ||
            !mode.matches("review|fixed|compare|verify|check") || args.length > 2)
            throw new IllegalArgumentException("./lab [01..12|all] [review|fixed|compare|verify|check]");

        for (int i = 0; i < lessons.size(); i++) {
            if (!id.equals("all") && Integer.parseInt(id) != i + 1) continue;
            Scenario lesson = lessons.get(i);
            System.out.printf("%n%02d %s%n", i + 1, lesson.getClass().getSimpleName());
            for (boolean fixed : new boolean[]{false, true}) {
                if (fixed && mode.equals("check")) continue;
                if (mode.equals(fixed ? "review" : "fixed")) continue;
                System.out.println(fixed ? "[fixed] 참고 구현" : "[review] 리뷰 대상");
                long excess = lesson.run(fixed);
                if (mode.equals("check") && excess != 0)
                    throw new AssertionError("요구사항 미충족 " + lesson.getClass().getSimpleName());
                if (mode.equals("verify") && (fixed ? excess != 0 : excess <= 0))
                    throw new AssertionError("Unexpected result in " + lesson.getClass());
            }
        }
        if (mode.equals("verify") || mode.equals("check")) System.out.println("PASS");
    }
}
