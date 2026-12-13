package com.antoniskalou.chip8.cpu;

public class InvalidOpcodeException extends Exception {
    public InvalidOpcodeException(int opcode) {
        super("Invalid opcode: 0x%04X".formatted(opcode));
    }
}
