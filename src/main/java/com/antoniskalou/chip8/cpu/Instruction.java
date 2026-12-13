package com.antoniskalou.chip8.cpu;

public final class Instruction {
    public Operation operation;
    public int x;
    public int y;
    public int n;

    public Instruction() {
        this(Operation.CLEAR, 0, 0, 0);
    }

    public Instruction(Operation op) {
        this(op, 0, 0, 0);
    }

    public Instruction(Operation op, int nnn) {
        if (nnn > 0xFFF) {
            throw new IllegalArgumentException(
                    "NNN operand exceeds maximum allowed value: %04X".formatted(nnn)
            );
        }

        // fixme: is 0 for y correct here?
        this(op, 0, 0, nnn);
    }

    public Instruction(Operation op, int x, int y, int n) {
        this.operation = op;
        this.x = x;
        this.y = y;
        this.n = n;
    }

    public static Instruction decode(int opcode) throws InvalidOpcodeException {
        var inst = new Instruction();
        inst.decodeInto(opcode);
        return inst;
    }

    @Override
    public String toString() {
        return "Instruction[" +
                "operation=" + operation + ", " +
                "x=" + x + ", " +
                "y=" + y + ", " +
                "n=" + n + ']';
    }

    void decodeInto(int opcode) throws InvalidOpcodeException {
        operation = Operation.ofOpcode(opcode);
        x = (opcode >>> 8) & 0xF;
        y = (opcode >>> 4) & 0xF;
        int z = opcode & 0xF;
        n = switch (operation) {
            case JUMP, CALL, SET_INDEX, JUMP_V0 -> opcode & 0x0FFF;
            case DRAW -> z;
            default -> ((y & 0xFF) << 4) | (z & 0xF);
        };
    }
}
