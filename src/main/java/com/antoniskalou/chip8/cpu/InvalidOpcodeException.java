package com.antoniskalou.chip8.cpu;

public final class InvalidOpcodeException extends RuntimeException {
    public InvalidOpcodeException(int opcode) {
        super("Invalid opcode: 0x%04X".formatted(opcode));
    }
}
