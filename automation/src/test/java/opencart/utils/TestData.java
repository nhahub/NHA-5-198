package opencart.utils;

import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

/** Test data helpers: every run uses unique e-mails, so tests never depend on each other. */
public final class TestData {
    private static final AtomicInteger COUNTER = new AtomicInteger();
    private static final Random RANDOM = new Random();
    private static final String CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private TestData() { }

    public static String uniqueEmail(String prefix) {
        return prefix + "." + System.currentTimeMillis() + COUNTER.incrementAndGet() + "@testmail.com";
    }

    public static String rand(int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) sb.append(CHARS.charAt(RANDOM.nextInt(CHARS.length())));
        return sb.toString();
    }

    public static String repeat(char c, int n) {
        return String.valueOf(c).repeat(n);
    }
}
