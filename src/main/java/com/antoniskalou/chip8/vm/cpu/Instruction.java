package com.antoniskalou.chip8.vm.cpu;

import static com.antoniskalou.chip8.Bytes.requireUnsigned;

/**
 * Represents a 16-bit CHIP-8 instruction.
 * <p>
 * The constructors and static factory methods of this class don't check that
 * the instruction is completely correct. It will only check the {@link Operation}
 * is considered valid (as in, a valid opcode was provided). It does not check
 * the operands actually match the operation.
 */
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

    /**
     * Create an {@link Instruction} from an {@link Operation}.
     * <p>
     * Does not check operands.
     *
     * @param op the operation to make an instruction from.
     * @return the new instruction.
     */
    public static Instruction of(Operation op) {
        return new Instruction(op.toOpcode());
    }

    /**
     * Create an {@link Instruction} from an {@link Operation} and an x parameter.
     *
     * @param op the operation to make an instruction from.
     * @param x  the unsigned 4-bit x parameter of the instruction.
     * @return the new instruction.
     * @throws IllegalArgumentException if the x parameter not a 4-bit unsigned integer.
     */
    public static Instruction x(Operation op, int x) {
        requireUnsigned(x, 4);
        return nnn(op, x << 8);
    }

    /**
     * Create an {@link Instruction} from an {@link Operation}, and an x, y parameter.
     *
     * @param op the operation to make an instruction from.
     * @param x  the unsigned 4-bit x parameter of the instruction.
     * @param y  the unsigned 4-bit y parameter of the instruction
     * @return the new instruction.
     * @throws IllegalArgumentException if the x or y parameters are not 4-bit unsigned integers.
     */
    public static Instruction xy(Operation op, int x, int y) {
        requireUnsigned(x, 4);
        requireUnsigned(y, 4);
        return nnn(op, (x << 8) | (y << 4));
    }

    /**
     * Create an {@link Instruction} from an {@link Operation}, with x, y, and n parameters.
     *
     * @param op the operation to make an instruction from.
     * @param x  the unsigned 4-bit x parameter of the instruction.
     * @param y  the unsigned 4-bit y parameter of the instruction.
     * @param n  the unsigned 4-bit n parameter of the instruction.
     * @return the new instruction.
     * @throws IllegalArgumentException if the x, y or n parameters are not
     *                                  4-bit unsigned integers.
     */
    public static Instruction xyn(Operation op, int x, int y, int n) {
        requireUnsigned(x, 4);
        requireUnsigned(y, 4);
        requireUnsigned(n, 4);
        return nnn(op, (x << 8) | (y << 4) | n);
    }

    /**
     * Create an {@link Instruction} from an {@link Operation}, with x and nn parameters.
     *
     * @param op the operation to make an instruction from.
     * @param x  the unsigned 4-bit x parameter of the instruction.
     * @param nn the unsigned 8-bit nn parameter of the instruction.
     * @return the new instruction.
     * @throws IllegalArgumentException if the x parameter is not an unsigned 4-bit integer,
     *                                  or if the nn parameter is not an unsigned 8-bit integer.
     */
    public static Instruction xnn(Operation op, int x, int nn) {
        requireUnsigned(x, 4);
        requireUnsigned(nn, 8);
        return nnn(op, (x << 8) | nn);
    }

    /**
     * Create an {@link Instruction} from an {@link Operation}, with a nnn parameter.
     *
     * @param op  the operation to make the instruction from.
     * @param nnn the unsigned 12-bit nnn parameter of the instruction.
     * @return the new instruction.
     * @throws IllegalArgumentException if the nnn parameter is not an unsigned 12-bit integer.
     */
    public static Instruction nnn(Operation op, int nnn) {
        requireUnsigned(nnn, 12);
        return new Instruction(op.toOpcode() | nnn);
    }

    /**
     * {@return the raw unsigned 16-bit integer opcode of this instruction}
     */
    public int opcode() {
        return opcode;
    }

    /**
     * {@return the {@link Operation} of this instruction}
     */
    public Operation op() {
        return Operation.ofOpcode(opcode);
    }

    /**
     * {@return the 4-bit unsigned integer x parameter of the instruction}
     */
    public int x() {
        return (opcode & 0x0F00) >>> 8;
    }

    /**
     * {@return the 4-bit unsigned integer y parameter of the instruction}
     */
    public int y() {
        return (opcode & 0x00F0) >>> 4;
    }

    /**
     * {@return the 4-bit unsigned integer n parameter of the instruction}
     */
    public int n() {
        return opcode & 0xF;
    }

    /**
     * {@return the 8-bit unsigned integer nn parameter of the instruction}
     */
    public int nn() {
        return opcode & 0xFF;
    }

    /**
     * {@return the 12-bit unsigned integer nnn parameter of the instruction}
     */
    public int nnn() {
        return opcode & 0xFFF;
    }

    /**
     * {@inheritDoc}
     */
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
