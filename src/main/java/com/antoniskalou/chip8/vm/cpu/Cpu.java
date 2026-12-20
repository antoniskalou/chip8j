package com.antoniskalou.chip8.vm.cpu;

import com.antoniskalou.chip8.vm.Memory;
import com.antoniskalou.chip8.vm.Screen;

import java.util.random.RandomGenerator;

import static com.antoniskalou.chip8.vm.cpu.Operation.DRAW;

/**
 * Represents the CPU of a CHIP-8 VM.
 */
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
    // why do this? optimization! we profiled and concluded that creating a new
    // immutable Instruction on each tick() was creating a lot of garbage.
    private final Instruction currentInstruction = Instruction.of(Operation.CLEAR);
    private int i = 0;
    private int pc = 0x200;
    private int sp = 0xFA0;
    private int dt = 0;
    private int st = 0;

    /**
     * Creates a new {@link Cpu}.
     *
     * @param memory the memory for the CPU to use.
     * @param screen the screen for the CPU to render to.
     */
    public Cpu(Memory memory, Screen screen) {
        this.memory = memory;
        this.screen = screen;
    }

    /**
     * {@return the current state of the CPU}.
     *
     * @see Cpu.State
     */
    public State state() {
        return new State(
                new Instruction(currentInstruction),
                v.clone(),
                i,
                pc,
                sp,
                dt,
                st
        );
    }

    /**
     * Change the state of a key press event.
     *
     * @param key     the key to change the state of.
     * @param pressed {@code true} if the key is pressed, {@code false} if released.
     * @throws IndexOutOfBoundsException if the given key is larger than the number of
     *                                   available keys.
     */
    public void pressKey(int key, boolean pressed) {
        if (key < 0 || key >= NUM_KEYS) {
            throw new IndexOutOfBoundsException(key);
        }

        keys[key] = pressed;
        keyWait.onKeyEvent(key, pressed);
    }

    /**
     * Signal to the CPU that the display is ready to be redrawn.
     */
    public void displayRefresh() {
        displayWait.displayRefresh();
    }

    /**
     * {@return {@code true} if there is currently sound playing, {@code false} otherwise}
     */
    public boolean isSoundPlaying() {
        return st > 2;
    }

    /**
     * Tick the CPU, will execute the fetch/decode/execute cycle exactly once.
     *
     * @throws com.antoniskalou.chip8.InvalidInstructionException if an invalid instruction is
     *                                                            encountered during execution.
     */
    public void tick() {
        // suspend execution if we're waiting for press
        if (keyWait.isWaiting()) {
            return;
        }

        // execute any pending display events
        if (displayWait.isWaiting()) {
            Instruction inst = displayWait.resume();
            if (inst != null) {
                execute(inst);
            }
            return;
        }

        currentInstruction.decodeInto(fetch());

        // pause execution if DRAW is requested and display can't be acquired
        if (currentInstruction.op() == DRAW && !displayWait.tryAcquire()) {
            displayWait.waitFor(currentInstruction);
            return;
        }

        execute(currentInstruction);
    }

    /**
     * Tick the timers of the CHIP-8 VM.
     * <p>
     * In particular, these are the sound (st) and delay (dt) timers. These are generally
     * ticked at a different rate than the CPU itself.
     */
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

    private void execute(Instruction inst) {
        final int x = inst.x();
        final int y = inst.y();

        switch (inst.op()) {
            case CLEAR -> screen.clear();
            case SET -> v[x] = inst.nn();
            case SET_INDEX -> i = inst.nnn();
            case SET_DELAY -> dt = v[x];
            case SET_SOUND -> st = v[x];
            case SET_VX_TO_VY -> v[x] = v[y];
            case SET_FONT -> i = v[x] * 5;
            case READ_DELAY -> v[x] = dt;
            case ADD -> v[x] = (v[x] + inst.nn()) & 0xFF;
            case ADD_TO_INDEX -> {
                i += v[x];
                if (i > 0x1000) {
                    v[0xF] = 1;
                }
            }
            case ADD_VX_TO_VY -> {
                int sum = v[x] + v[y];
                v[x] = sum & 0xFF;
                v[0xF] = sum > 0xFF ? 1 : 0;
            }
            case SUBTRACT_VY_FROM_VX -> {
                int diff = v[x] - v[y];
                v[x] = diff & 0xFF;
                v[0xF] = diff < 0 ? 0 : 1;
            }
            case SUBTRACT_VX_FROM_VY -> {
                int diff = v[y] - v[x];
                v[x] = diff & 0xFF;
                v[0xF] = diff < 0 ? 0 : 1;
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
                if (v[x] == inst.nn()) {
                    skip();
                }
            }
            case SKIP_IF_NE -> {
                if (v[x] != inst.nn()) {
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
            case JUMP -> pc = inst.nnn();
            case JUMP_V0 -> pc = inst.nnn() + (v[0] & 0xFF);
            case CALL -> {
                sp += 2;
                memory.writeU16(sp, pc);
                pc = inst.nnn();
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
            case RANDOM -> v[x] = random.nextInt(256) & inst.nn();
            case DRAW -> {
                int dx = v[x];
                int dy = v[y];
                boolean f = screen.draw(memory, i, dx, dy, inst.n());
                v[0xF] = f ? 1 : 0;
            }
            case WAIT_UNTIL_PRESSED -> keyWait.start(key -> v[x] = key);
            default -> throw new IllegalStateException("unsupported operation: " + inst.op());
        }
    }

    /**
     * A snapshot of the CPU state.
     *
     * @param lastInstruction the last instruction that was successfully executed.
     * @param v               all V registers.
     * @param i               the index register (I).
     * @param pc              the program counter (PC).
     * @param sp              the stack pointer (SP).
     * @param dt              the delay timer (DT).
     * @param st              the sound timer (ST).
     */
    public record State(
            Instruction lastInstruction,
            int[] v,
            int i,
            int pc,
            int sp,
            int dt,
            int st
    ) {
    }
}
