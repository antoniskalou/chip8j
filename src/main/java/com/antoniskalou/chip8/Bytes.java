package com.antoniskalou.chip8;

public final class Bytes {
    private Bytes() {
    }

    public static void requireUnsigned(int value, int bits) {
        final int max = (1 << bits) - 1;

        if (value < 0 || value > max) {
            throw new IllegalArgumentException(
                    "Value must be between 0 and %d, got %d".formatted(max, value)
            );
        }
    }

}
