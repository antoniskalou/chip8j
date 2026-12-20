package com.antoniskalou.chip8;

/**
 * Utility methods for working with bytes and unsigned integers.
 */
public final class Bytes {
    private Bytes() {
    }

    /**
     * Pack bytes into an integer, preserving bit-endian byte order.
     *
     * <p>For example, {@code pack(0x12, 0x34)} produces {@code 0x1234}.
     *
     * @param bytes the bytes to pack.
     * @return the packed integer.
     * @throws IllegalArgumentException if no bytes or more than four bytes are supplied.
     */
    public static int pack(int... bytes) {
        if (bytes.length == 0 || bytes.length > 4) {
            throw new IllegalArgumentException(
                    "Can not pack %d bytes into a 32-bit integer".formatted(bytes.length)
            );
        }

        int packed = 0;
        for (int b : bytes) {
            packed = (packed << 8) | (b & 0xFF);
        }
        return packed;
    }

    /**
     * Packs bytes into an integer, preserving big-endian byte order.
     *
     * <p>Each byte is interpreted as an unsigned 8-bit value.
     *
     * @param bytes the bytes to pack.
     * @return the packed integer.
     * @throws IllegalArgumentException if more than four bytes are supplied.
     * @see #pack(int...)
     */
    public static int pack(byte... bytes) {
        int[] values = new int[bytes.length];
        for (int i = 0; i < bytes.length; i++) {
            values[i] = bytes[i] & 0xFF;
        }
        return pack(values);
    }

    /**
     * Checks that a value fits within the given number of unsigned bits.
     *
     * @param value the value to check.
     * @param bits  the number of bits available.
     * @throws IllegalArgumentException if the value is negative or exceeds
     *                                  the maximum unsigned value for the given
     *                                  number of bits.
     * @see #isUnsigned(int, int)
     */
    public static void requireUnsigned(int value, int bits) {
        if (!isUnsigned(value, bits)) {
            throw new IllegalArgumentException(
                    "Value must be between 0 and %d, got %d".formatted(max(bits), value)
            );
        }
    }

    /**
     * Checks whether a value fits within the given number of unsigned bits.
     *
     * @param value the value to check.
     * @param bits  the number of bits available.
     * @return {@code true} if the value is between {@code 0} and {@code max(bits)},
     * inclusive; {@code false} otherwise.
     */
    public static boolean isUnsigned(int value, int bits) {
        return value >= 0 && value <= max(bits);
    }

    /**
     * Returns the maximum unsigned value representable within the given number
     * of bits.
     *
     * <p>For example:
     * <pre>{@code
     * max(4) == 15
     * max(8) == 255
     * }</pre>
     *
     * @param bits the number of bits.
     * @return the maximum unsigned value.
     */
    public static int max(int bits) {
        return (1 << bits) - 1;
    }
}
