import java.io.*;
import java.util.zip.*;

class Download implements Lab.Scenario {
    public long run(boolean fixed) throws IOException {
        System.out.println("[조건] 8 MiB를 전송합니다. 한 번에 쓰는 크기와 전송 전후 체크섬을 확인합니다.");
        var source = new byte[8 * 1024 * 1024];
        new java.util.Random(42).nextBytes(source);
        var expected = new CRC32();
        expected.update(source);
        int peak = 0;
        try (var in = new ByteArrayInputStream(source);
             var out = new CheckedOutputStream(OutputStream.nullOutputStream(), new CRC32())) {
            if (fixed) {
                byte[] buffer = new byte[8192];
                for (int n; (n = in.read(buffer)) != -1;) {
                    out.write(buffer, 0, n);
                    peak = Math.max(peak, n);
                }
            } else {
                byte[] all = in.readAllBytes();
                out.write(all);
                peak = all.length;
            }
            if (expected.getValue() != out.getChecksum().getValue()) throw new AssertionError();
        }
        System.out.printf("[결과] 최대 쓰기 단위=%d bytes, 내용 검사 통과%n", peak);
        return Math.max(0, peak - 8192);
    }
}
