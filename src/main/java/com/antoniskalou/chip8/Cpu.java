package com.antoniskalou.chip8;

public final class Cpu {
    private static final int NUM_REGS = 16;
    private static final int NUM_KEYS = 16;

    private final int[] v = new int[NUM_REGS];
    private final boolean[] keys = new boolean[NUM_KEYS];
    private final Memory memory;
    private final Screen screen;

    private int i = 0;
    private int pc = 0x200;
    private int sp = 0xFA0;
    private int dt = 0;
    private int st = 0;

    public Cpu(Memory memory, Screen screen) {
        this.memory = memory;
        this.screen = screen;
    }

    public void pressKey(int key, boolean pressed) {
        assert (key < 0x10);
        keys[key] = pressed;
    }

    public boolean isSoundPlaying() {
        return st > 2;
    }


}
