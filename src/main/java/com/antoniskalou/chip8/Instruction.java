package com.antoniskalou.chip8;

public record Instruction(
        Operation operation,
        int x,
        int y,
        int operand
) {
}
