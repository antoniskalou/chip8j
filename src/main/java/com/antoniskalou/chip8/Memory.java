package com.antoniskalou.chip8;

public final class Memory {
    public static final int RAM_SIZE = 4096;

    private final byte[] ram = new byte[RAM_SIZE];

    public int size() {
        return ram.length;
    }

    public void load(byte[] src, int pos) {
        requireRange(pos, src.length);
        System.arraycopy(src, 0, ram, pos, src.length);
    }

    public int readU8(int pos) {
        requireRange(pos, 1);
        return Byte.toUnsignedInt(ram[pos]);
    }

    public int readU16(int pos) {
        requireRange(pos, 2);
        int b1 = readU8(pos);
        int b2 = readU8(pos + 1);

        return (b1 << 8) | b2;
    }

    public void writeU8(int pos, int value) {
        requireUnsigned(value, 8);
        requireRange(pos, 1);

        ram[pos] = (byte) value;
    }

    public void writeU16(int pos, byte value) {
        requireUnsigned(value, 16);
        requireRange(pos, 2);

        ram[pos] = (byte) (value >> 8);
        ram[pos + 1] = (byte) value;
    }

    @Override
    public String toString() {
        var sb = new StringBuilder();
        sb.append("Memory(").append(ram.length).append(" bytes)\n");

        for (int i = 0; i < ram.length; i++) {
            if (i % 16 == 0) {
                sb.append(String.format("%04X: ", i));
            }

            sb.append(String.format("%02X ", Byte.toUnsignedInt(ram[i])));

            if (i % 16 == 15) {
                sb.append('\n');
            }
        }

        return sb.toString();
    }

    private void requireUnsigned(int value, int bits) {
        final int max = (1 << bits) - 1;

        if (value < 0 || value > max) {
            throw new IllegalArgumentException(
                    "Value must be between 0 and " + max
            );
        }
    }

    private void requireRange(int pos, int length) {
        if (pos < 0 || length < 0 || pos > ram.length - length) {
            throw new IllegalArgumentException(
                    "Memory access out of bounds: pos=" + pos + ", length=" + length
            );
        }
    }
}
