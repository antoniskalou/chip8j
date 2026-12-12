package com.antoniskalou.chip8.cpu;

final class Instruction {
    public Operation operation;
    public int x;
    public int y;
    public int n;

    @Override
    public String toString() {
        return "Instruction[" +
                "operation=" + operation + ", " +
                "x=" + x + ", " +
                "y=" + y + ", " +
                "n=" + n + ']';
    }

}
