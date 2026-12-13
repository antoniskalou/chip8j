package com.antoniskalou.chip8.cpu;

public final class Instruction {
    private int opcode;

    Instruction(int opcode) {
        if (opcode < 0 || opcode > 0xFFFF) {
            throw new IllegalArgumentException("Opcode must be 16-bit: %04X".formatted(opcode));
        }

        this.opcode = opcode;
    }

    public static Instruction of(int opcode) throws InvalidOpcodeException {
        // verify that the opcode is actually correct, saves throwing an exception later on
        Operation.ofOpcode(opcode);
        return new Instruction(opcode);
    }

    public static Instruction of(Operation op) {
        return new Instruction(op.toOpcode());
    }

    public static Instruction xyn(Operation op, int x, int y, int n) {
        if (x < 0 || x > 0xF ||
                y < 0 || y > 0xF ||
                n < 0 || n > 0xF) {
            throw new IllegalArgumentException(
                    "X, Y, N operands exceed maximum allowed value (0xF): %01X, %01X, %01X"
                            .formatted(x, y, n)
            );
        }

        int nnn = (x << 8) | (y << 4) | n;
        return nnn(op, nnn);
    }

    public static Instruction nnn(Operation op, int nnn) {
        if (nnn < 0 || nnn > 0xFFF) {
            throw new IllegalArgumentException(
                    "NNN operand exceeds maximum allowed value (0xFFF): %04X".formatted(nnn)
            );
        }

        return new Instruction(op.toOpcode() | nnn);
    }

    public int opcode() {
        return opcode;
    }

    public Operation op() {
        try {
            return Operation.ofOpcode(opcode);
        } catch (InvalidOpcodeException e) {
            // should be impossible, we checked it above
            throw new IllegalStateException(e);
        }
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

    void decodeInto(int opcode) throws InvalidOpcodeException {
        Operation.ofOpcode(opcode);
        this.opcode = opcode;
    }
}
