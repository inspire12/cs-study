class Access implements Lab.Scenario {
    record Session(int userId) {}
    record Invoice(int ownerId) {}

    boolean canRead(Session session, Invoice invoice, boolean fixed) {
        if (session == null) return false;
        return !fixed || session.userId == invoice.ownerId;
    }

    public long run(boolean fixed) {
        var invoice = new Invoice(12);
        boolean owner = canRead(new Session(12), invoice, fixed);
        boolean other = canRead(new Session(34), invoice, fixed);
        boolean guest = canRead(null, invoice, fixed);
        System.out.printf("본인=%b 타인=%b 비로그인=%b%n", owner, other, guest);
        return (owner ? 0 : 1) + (other ? 1 : 0) + (guest ? 1 : 0);
    }
}
