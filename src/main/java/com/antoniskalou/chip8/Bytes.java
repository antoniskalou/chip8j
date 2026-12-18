package com.antoniskalou.chip8;

public final class Bytes {
    private Bytes() {
    }

    /**
     * Pack bytes together, preserving big-endianness.
     *
     * @param bytes The bytes to pack
     * @return The packed integer.
     * @throws IllegalArgumentException if the bytes being packed exceed 32-bits.
     */
    public static int pack(int... bytes) {
        if (bytes.length == 0 || bytes.length > 4) {
            throw new IllegalArgumentException(
                    "Can not pack %d bytes into a 32-bit integer".formatted(bytes.length)
            );
        }

        // start at the end for BE
        int packed = 0;
        for (int b : bytes) {
            packed = (packed << 8) | (b & 0xFF);
        }
        return packed;
    }

    /**
     * @see pack(int...)
     */
    public static int pack(byte... bytes) {
        int[] values = new int[bytes.length];
        for (int i = 0; i < bytes.length; i++) {
            values[i] = bytes[i] & 0xFF;
        }
        return pack(values);
    }

    /**
     * Same as isUnsigned, but throws an exception.
     *
     * @param value The value to check.
     * @param bits  The expected bit-size of the value.
     * @throws IllegalArgumentException if the value is not unsigned or has a value larger
     *                                  than its bit size.
     */
    public static void requireUnsigned(int value, int bits) {
        if (!isUnsigned(value, bits)) {
            throw new IllegalArgumentException(
                    "Value must be between 0 and %d, got %d".formatted(max(bits), value)
            );
        }
    }

    /**
     * Returns true if the value is unsigned and doesn't exceed the given bit size.
     *
     * @param value The value to check.
     * @param bits  The expected bit-size of the value.
     * @return true if the value is unsigned
     */
    public static boolean isUnsigned(int value, int bits) {
        return value >= 0 && value <= max(bits);
    }

    /**
     * Return the maximum value allowed for the given number of bits.
     * <p>
     * For example:
     * max(4) == 15
     * max(8) == 255
     *
     * @param bits The number of bits.
     * @return The maximum value.
     */
    public static int max(int bits) {
        return (1 << bits) - 1;
    }
}
