package com.antoniskalou.chip8;

public final class ByteUtil {
    private ByteUtil() {
    }

    public static int u8FromNibbles(int high, int low) {
        return ((high & 0xF) << 4) | (low & 0xF);
    }

    public static int u16FromNibbles(int n1, int n2, int n3, int n4) {
        return ((n1 & 0xF) << 12)
                | ((n2 & 0xF) << 8)
                | ((n3 & 0xF) << 4)
                | (n4 & 0xF);
    }

    public static int[] u8ToNibbles(int value) {
        return new int[]{
                (value >>> 4) & 0xF,
                value & 0xF
        };
    }

    public static int[] u16ToNibbles(int value) {
        return new int[]{
                (value >>> 12) & 0xF,
                (value >>> 8) & 0xF,
                (value >>> 4) & 0xF,
                value & 0xF,
        };
    }

    public static OverflowResult u8OverflowingAdd(int x, int y) {
        int sum = x + y;
        boolean overflowed = sum > 0xFF;
        return new OverflowResult(sum & 0xFF, overflowed);
    }

    public static OverflowResult u8OverflowingSub(int x, int y) {
        int diff = x - y;
        boolean overflowed = diff < 0;
        return new OverflowResult(diff & 0xFF, overflowed);
    }

    public record OverflowResult(int value, boolean overflowed) {
    }
}
