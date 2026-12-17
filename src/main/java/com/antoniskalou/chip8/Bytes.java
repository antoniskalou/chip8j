package com.antoniskalou.chip8;

public final class Bytes {
    private Bytes() {
    }

    public static void requireUnsigned(int value, int bits) {
        if (!isUnsigned(value, bits)) {
            throw new IllegalArgumentException(
                    "Value must be between 0 and %d, got %d".formatted(max(bits), value)
            );
        }
    }

    public static boolean isUnsigned(int value, int bits) {
        return value >= 0 && value <= max(bits);
    }

    public static int max(int bits) {
        return (1 << bits) - 1;
    }
}
