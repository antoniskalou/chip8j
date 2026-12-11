package com.antoniskalou.chip8.cpu;

record Instruction(
        Operation operation,
        int x,
        int y,
        int n
) {
}
