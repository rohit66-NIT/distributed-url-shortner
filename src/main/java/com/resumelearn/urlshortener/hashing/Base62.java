package com.resumelearn.urlshortener.hashing;

/**
 * Base62 URL-safe alphabet: digits, lower, upper.
 */
public final class Base62 {

    private static final char[] ALPHABET =
            "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ".toCharArray();
    private static final int BASE = ALPHABET.length;

    private Base62() {
    }

    public static String encode(long value) {
        if (value == 0) {
            return String.valueOf(ALPHABET[0]);
        }
        long n = value;
        StringBuilder sb = new StringBuilder();
        while (n > 0) {
            sb.append(ALPHABET[(int) (n % BASE)]);
            n /= BASE;
        }
        return sb.reverse().toString();
    }
}
