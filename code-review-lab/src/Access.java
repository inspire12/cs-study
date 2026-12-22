class Access implements Lab.Scenario {
    record Session(int userId) {}
    record Invoice(int ownerId) {}

    boolean canRead(Session session, Invoice invoice, boolean fixed) {
        if (session == null) return false;
        return !fixed || session.userId == invoice.ownerId;
    }

    public long run(boolean fixed) {
        System.out.println("[조건] 12번 사용자의 청구서를 본인, 34번 사용자, 비로그인 순으로 조회합니다. true는 접근 허용입니다.");
        var invoice = new Invoice(12);
        boolean owner = canRead(new Session(12), invoice, fixed);
        boolean other = canRead(new Session(34), invoice, fixed);
        boolean guest = canRead(null, invoice, fixed);
        System.out.printf("[결과] 본인=%b 타인=%b 비로그인=%b%n", owner, other, guest);
        return (owner ? 0 : 1) + (other ? 1 : 0) + (guest ? 1 : 0);
    }
}
