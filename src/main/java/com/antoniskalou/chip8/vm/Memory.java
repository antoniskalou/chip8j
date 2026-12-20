package com.antoniskalou.chip8.vm;

import static com.antoniskalou.chip8.Bytes.requireUnsigned;

/**
 * Represents the memory of a CHIP-8 VM.
 * <p>
 * In CHIP-8, memory is 12-bit addressable, all methods accepting an {@code address} parameter
 * are expected to be unsigned 12-bit integers. Anything exceeding this will cause an error.
 */
public final class Memory {
    /**
     * The byte-size of the memory, maximum 12-bits in CHIP-8.
     */
    public static final int RAM_SIZE = 4096;

    private final byte[] ram = new byte[RAM_SIZE];

    /**
     * {@return the byte-size of the memory}
     */
    public int size() {
        return ram.length;
    }

    /**
     * Load a block of bytes into memory at the given address.
     *
     * @param src     the bytes to load into memory.
     * @param address the start address to write the bytes to.
     * @throws IllegalArgumentException if loading would exceed the maximum bounds
     *                                  of the memory.
     */
    public void load(byte[] src, int address) {
        requireRange(address, src.length);
        System.arraycopy(src, 0, ram, address, src.length);
    }

    /**
     * Read an 8-bit unsigned integer from the given memory address.
     *
     * @param address the address in memory to read from.
     * @return the 8-bit unsigned integer contained in the memory address.
     * @throws IllegalArgumentException if the memory address is out of bounds with
     *                                  the size of memory.
     */
    public int readU8(int address) {
        requireRange(address, 1);
        return Byte.toUnsignedInt(ram[address]);
    }

    /**
     * Read a 16-bit unsigned integer from the given memory address.
     *
     * @param address the address in memory to read from.
     * @return the 16-bit unsigned integer contained in the memory address.
     * @throws IllegalArgumentException if the memory address is out of bounds with
     *                                  the size of the memory.
     */
    public int readU16(int address) {
        requireRange(address, 2);
        int b1 = readU8(address);
        int b2 = readU8(address + 1);

        return (b1 << 8) | b2;
    }

    /**
     * Write an 8-bit unsigned integer at the given memory address.
     *
     * @param address the address in memory to write to.
     * @param value   the 8-bit unsigned integer to write.
     * @throws IllegalArgumentException if the value exceeds 8-bits in size,
     *                                  or is negative.
     */
    public void writeU8(int address, int value) {
        requireUnsigned(value, 8);
        requireRange(address, 1);

        ram[address] = (byte) value;
    }

    /**
     * Write a 16-bit unsigned integer at the given memory address.
     *
     * @param address the address in memory to write to.
     * @param value   the 16-bit unsigned integer to write.
     * @throws IllegalArgumentException if the value exceeds 16-bits in size,
     *                                  or is negative.
     */
    public void writeU16(int address, int value) {
        requireUnsigned(value, 16);
        requireRange(address, 2);

        ram[address] = (byte) (value >> 8);
        ram[address + 1] = (byte) value;
    }

    /**
     * {@inheritDoc}
     */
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

    private void requireRange(int address, int length) {
        if (address < 0 || length < 0 || address > ram.length - length) {
            throw new IllegalArgumentException(
                    "Memory access out of bounds: address=" + address + ", length=" + length
            );
        }
    }
}
