package com.antoniskalou.chip8.cpu;

import com.antoniskalou.chip8.Memory;
import com.antoniskalou.chip8.Screen;

import java.util.random.RandomGenerator;

import static com.antoniskalou.chip8.cpu.Operation.*;

public final class Cpu {
    private static final int NUM_REGS = 16;
    private static final int NUM_KEYS = 16;

    private final int[] v = new int[NUM_REGS];
    private final boolean[] keys = new boolean[NUM_KEYS];
    private final Memory memory;
    private final Screen screen;
    private final KeyWait keyWait = new KeyWait();
    private final DisplayWait displayWait = new DisplayWait();

    private final RandomGenerator random = RandomGenerator.getDefault();

    private int i = 0;
    private int pc = 0x200;
    private int sp = 0xFA0;
    private int dt = 0;
    private int st = 0;

    // why do this? optimization! we profiled and concluded that creating a new
    // immutable Instruction on each tick() was creating a lot of garbage.
    private Instruction currentInstruction = new Instruction();

    public Cpu(Memory memory, Screen screen) {
        this.memory = memory;
        this.screen = screen;
    }

    private static IllegalArgumentException invalidOpcode(int opcode) {
        return new IllegalArgumentException(
                "Invalid opcode: 0x%04X".formatted(opcode)
        );
    }

    public void pressKey(int key, boolean pressed) {
        assert (key >= 0 && key < NUM_KEYS);

        keys[key] = pressed;
        keyWait.onKeyEvent(key, pressed);
    }

    public void displayRefresh() {
        displayWait.displayRefresh();
    }

    public boolean isSoundPlaying() {
        return st > 2;
    }

    public void tick() {
        // suspend execution if we're waiting for press
        if (keyWait.isWaiting()) {
            return;
        }

        // execute any pending display events
        if (displayWait.isWaiting()) {
            displayWait.resume().ifPresent(this::execute);
            return;
        }

        decode(fetch());

        // pause execution if DRAW is requested and display can't be acquired
        if (currentInstruction.operation == DRAW && !displayWait.tryAcquire()) {
            displayWait.waitFor(currentInstruction);
            return;
        }

        execute(currentInstruction);
    }

    public void tickTimers() {
        if (dt > 0) dt -= 1;
        if (st > 0) st -= 1;
    }

    private int fetch() {
        final int opcode = memory.readU16(pc);
        pc += 2;
        return opcode;
    }

    private void skip() {
        pc += 2;
    }

    private void decode(int opcode) {
        int[] n = ByteUtil.u16ToNibbles(opcode);

        final int x = n[1];
        final int y = n[2];
        final int z = n[3];

        Operation operation = switch (n[0]) {
            case 0x0 -> switch (opcode) {
                case 0x00E0 -> CLEAR;
                case 0x00EE -> RETURN;
                default -> throw invalidOpcode(opcode);
            };

            case 0x1 -> JUMP;
            case 0x2 -> CALL;
            case 0x3 -> SKIP_IF_EQ;
            case 0x4 -> SKIP_IF_NE;

            case 0x5 -> {
                if (z != 0) throw invalidOpcode(opcode);
                yield SKIP_IF_VX_VY_EQ;
            }

            case 0x6 -> SET;
            case 0x7 -> ADD;

            case 0x8 -> switch (z) {
                case 0x0 -> SET_VX_TO_VY;
                case 0x1 -> BINARY_OR;
                case 0x2 -> BINARY_AND;
                case 0x3 -> BINARY_XOR;
                case 0x4 -> ADD_VX_TO_VY;
                case 0x5 -> SUBTRACT_VY_FROM_VX;
                case 0x6 -> SHIFT_RIGHT;
                case 0x7 -> SUBTRACT_VX_FROM_VY;
                case 0xE -> SHIFT_LEFT;
                default -> throw invalidOpcode(opcode);
            };

            case 0x9 -> {
                if (z != 0) throw invalidOpcode(opcode);
                yield SKIP_IF_VX_VY_NE;
            }

            case 0xA -> SET_INDEX;
            case 0xB -> JUMP_V0;
            case 0xC -> RANDOM;
            case 0xD -> DRAW;

            case 0xE -> switch (opcode & 0xFF) {
                case 0xA1 -> SKIP_IF_NOT_PRESSED;
                case 0x9E -> SKIP_IF_PRESSED;
                default -> throw invalidOpcode(opcode);
            };

            case 0xF -> switch (opcode & 0xFF) {
                case 0x07 -> READ_DELAY;
                case 0x0A -> WAIT_UNTIL_PRESSED;
                case 0x15 -> SET_DELAY;
                case 0x18 -> SET_SOUND;
                case 0x1E -> ADD_TO_INDEX;
                case 0x29 -> SET_FONT;
                case 0x33 -> BCD;
                case 0x55 -> STORE;
                case 0x65 -> LOAD;
                default -> throw invalidOpcode(opcode);
            };

            default -> throw invalidOpcode(opcode);
        };

        int operand = switch (n[0]) {
            case 0x1, 0x2, 0xA, 0xB -> opcode & 0x0FFF;
            case 0xD -> z;
            default -> ByteUtil.u8FromNibbles(y, z);
        };

        currentInstruction.operation = operation;
        currentInstruction.x = x;
        currentInstruction.y = y;
        currentInstruction.n = operand;
    }

    private void execute(Instruction inst) {
        final int x = inst.x;
        final int y = inst.y;
        final int n = inst.n;

        switch (inst.operation) {
            case CLEAR -> screen.clear();
            case SET -> v[x] = n;
            case SET_INDEX -> i = n;
            case SET_DELAY -> dt = v[x];
            case SET_SOUND -> st = v[x];
            case SET_VX_TO_VY -> v[x] = v[y];
            case SET_FONT -> i = v[x] * 5;
            case READ_DELAY -> v[x] = dt;
            case ADD -> v[x] = ByteUtil.u8OverflowingAdd(v[x], n).value();
            case ADD_TO_INDEX -> {
                i += v[x];
                if (i > 0x1000) {
                    v[0xF] = 1;
                }
            }
            case ADD_VX_TO_VY -> {
                var result = ByteUtil.u8OverflowingAdd(v[x], v[y]);
                v[x] = result.value();
                v[0xF] = result.overflowed() ? 1 : 0;
            }
            case SUBTRACT_VY_FROM_VX -> {
                var result = ByteUtil.u8OverflowingSub(v[x], v[y]);
                v[x] = result.value();
                v[0xF] = result.overflowed() ? 0 : 1;
            }
            case SUBTRACT_VX_FROM_VY -> {
                var result = ByteUtil.u8OverflowingSub(v[y], v[x]);
                v[x] = result.value();
                v[0xF] = result.overflowed() ? 0 : 1;
            }
            case SHIFT_RIGHT -> {
                int value = v[y];
                v[x] = value >>> 1;
                v[0xF] = value & 1;
            }
            case SHIFT_LEFT -> {
                int value = v[y];
                v[x] = (value << 1) & 0xFF;
                v[0xF] = value >>> 7;
            }
            case BINARY_OR -> {
                v[x] |= v[y];
                v[0xF] = 0;
            }
            case BINARY_AND -> {
                v[x] &= v[y];
                v[0xF] = 0;
            }
            case BINARY_XOR -> {
                v[x] ^= v[y];
                v[0xF] = 0;
            }
            case BCD -> {
                int ones = v[x] % 10;
                int tens = (v[x] / 10) % 10;
                int hundreds = (v[x] / 100) % 10;
                memory.writeU8(i, hundreds);
                memory.writeU8(i + 1, tens);
                memory.writeU8(i + 2, ones);
            }
            case SKIP_IF_EQ -> {
                if (v[x] == n) {
                    skip();
                }
            }
            case SKIP_IF_NE -> {
                if (v[x] != n) {
                    skip();
                }
            }
            case SKIP_IF_VX_VY_EQ -> {
                if (v[x] == v[y]) {
                    skip();
                }
            }
            case SKIP_IF_VX_VY_NE -> {
                if (v[x] != v[y]) {
                    skip();
                }
            }
            case SKIP_IF_PRESSED -> {
                int key = v[x];
                if (keys[key]) {
                    skip();
                }
            }
            case SKIP_IF_NOT_PRESSED -> {
                int key = v[x];
                if (!keys[key]) {
                    skip();
                }
            }
            case JUMP -> pc = n;
            case JUMP_V0 -> pc = n + (v[0] & 0xFF);
            case CALL -> {
                sp += 2;
                memory.writeU16(sp, pc);
                pc = n;
            }
            case RETURN -> {
                int addr = memory.readU16(sp);
                sp -= 2;
                pc = addr;
            }
            case LOAD -> {
                assert x < 0x10;
                for (int j = 0; j <= x; j++) {
                    v[j] = memory.readU8(i + j);
                }
                i += x + 1;
            }
            case STORE -> {
                for (int j = 0; j <= x; j++) {
                    memory.writeU8(i + j, v[j]);
                }
                i += x + 1;
            }
            case RANDOM -> v[x] = random.nextInt(256) & n;
            case DRAW -> {
                int dx = v[x];
                int dy = v[y];
                boolean f = screen.draw(memory, i, dx, dy, n);
                v[0xF] = f ? 1 : 0;
            }
            case WAIT_UNTIL_PRESSED -> keyWait.start(key -> v[x] = key);
            default -> throw new IllegalStateException("unsupported operation: " + inst.operation);
        }
    }
}
