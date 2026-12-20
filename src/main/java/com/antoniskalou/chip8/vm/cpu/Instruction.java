package com.antoniskalou.chip8.vm.cpu;

import static com.antoniskalou.chip8.Bytes.requireUnsigned;

public final class Instruction {
    private int opcode;

    /**
     * Create a new CHIP-8 Instruction.
     *
     * @param opcode The 16-bit opcode of the instruction.
     * @throws com.antoniskalou.chip8.InvalidInstructionException if the opcode is invalid.
     */
    public Instruction(int opcode) {
        requireUnsigned(opcode, 16);
        this.opcode = opcode;
        decodeInto(opcode);
    }

    /**
     * Copy-constructor for an {@link Instruction}.
     *
     * @param instruction the instruction to copy.
     */
    public Instruction(Instruction instruction) {
        this(instruction.opcode);
    }

    public static Instruction of(Operation op) {
        return new Instruction(op.toOpcode());
    }

    public static Instruction x(Operation op, int x) {
        requireUnsigned(x, 4);
        return nnn(op, x << 8);
    }

    public static Instruction xy(Operation op, int x, int y) {
        requireUnsigned(x, 4);
        requireUnsigned(y, 4);
        return nnn(op, (x << 8) | (y << 4));
    }

    public static Instruction xyn(Operation op, int x, int y, int n) {
        requireUnsigned(x, 4);
        requireUnsigned(y, 4);
        requireUnsigned(n, 4);
        return nnn(op, (x << 8) | (y << 4) | n);
    }

    public static Instruction xnn(Operation op, int x, int nn) {
        requireUnsigned(x, 4);
        requireUnsigned(nn, 8);
        return nnn(op, (x << 8) | nn);
    }

    public static Instruction nnn(Operation op, int nnn) {
        requireUnsigned(nnn, 12);
        return new Instruction(op.toOpcode() | nnn);
    }

    public int opcode() {
        return opcode;
    }

    public Operation op() {
        return Operation.ofOpcode(opcode);
    }

    public int x() {
        return (opcode & 0x0F00) >>> 8;
    }

    public int y() {
        return (opcode & 0x00F0) >>> 4;
    }

    public int n() {
        return opcode & 0xF;
    }

    public int nn() {
        return opcode & 0xFF;
    }

    public int nnn() {
        return opcode & 0xFFF;
    }

    @Override
    public String toString() {
        return "Instruction[op=%s, x=%d, y=%d, n=%d, nn=0x%02X, nnn=0x%03X]"
                .formatted(op(), x(), y(), n(), nn(), nnn());
    }

    /**
     * Mutably update the instruction with a new opcode.
     * <p>
     * Intended to be used internally by the CPU, not as an external API.
     *
     * @throws com.antoniskalou.chip8.InvalidInstructionException if the opcode is invalid.
     */
    void decodeInto(int opcode) {
        // verify that the opcode actually exists, throw early
        Operation.ofOpcode(opcode);
        this.opcode = opcode;
    }
}
