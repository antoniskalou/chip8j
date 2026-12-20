package com.antoniskalou.chip8.vm.cpu;

import com.antoniskalou.chip8.InvalidInstructionException;

/**
 * Represents a 16-bit CHIP-8 operation.
 */
public enum Operation {
    /**
     * {@code cls}
     */
    CLEAR,
    /**
     * {@code ret}
     */
    RETURN,
    /**
     * {@code ld vx N}
     */
    SET,
    /**
     * {@code ld i N}
     */
    SET_INDEX,
    /**
     * {@code ld delay N}
     */
    SET_DELAY,
    /**
     * {@code ld sound N}
     */
    SET_SOUND,
    /**
     * {@code ld vx vy}
     */
    SET_VX_TO_VY,
    /**
     * {@code font N}
     */
    SET_FONT,
    /**
     * {@code ld vx delay}
     */
    READ_DELAY,
    /**
     * {@code rand vx N}
     */
    RANDOM,
    /**
     * {@code add vx N}
     */
    ADD,
    /**
     * {@code add i N}
     */
    ADD_TO_INDEX,
    /**
     * {@code add vx vy}
     */
    ADD_VX_TO_VY,
    /**
     * {@code sub vx vy}
     */
    SUBTRACT_VY_FROM_VX,
    /**
     * {@code subn vx vy}
     */
    SUBTRACT_VX_FROM_VY,
    /**
     * {@code shr vx}
     */
    SHIFT_RIGHT,
    /**
     * {@code shl vx}
     */
    SHIFT_LEFT,
    /**
     * {@code or vx vy}
     */
    BINARY_OR,
    /**
     * {@code and vx vy}
     */
    BINARY_AND,
    /**
     * {@code xor vx vy}
     */
    BINARY_XOR,
    /**
     * {@code bcd vx}
     */
    BCD,
    /**
     * {@code jp N}
     */
    JUMP,
    /**
     * {@code jp v0 N}
     */
    JUMP_V0,
    /**
     * {@code call N}
     */
    CALL,
    /**
     * {@code se vx N}
     */
    SKIP_IF_EQ,
    /**
     * {@code sne vx N}
     */
    SKIP_IF_NE,
    /**
     * {@code se vx vy}
     */
    SKIP_IF_VX_VY_EQ,
    /**
     * {@code sne vx vy}
     */
    SKIP_IF_VX_VY_NE,
    /**
     * {@code skp vx}
     */
    SKIP_IF_PRESSED,
    /**
     * {@code sknp vx}
     */
    SKIP_IF_NOT_PRESSED,
    /**
     * {@code draw vx vy N}
     */
    DRAW,
    /**
     * {@code ld vx [i]}
     */
    LOAD,
    /**
     * {@code ld [i] vx}
     */
    STORE,
    /**
     * {@code ld vx key}
     */
    WAIT_UNTIL_PRESSED,
    ;

    /**
     * Create a new Operation from an opcode.
     *
     * @param opcode the 16-bit CHIP-8 opcode.
     * @return a valid CHIP-8 operation.
     * @throws InvalidInstructionException if the opcode is invalid.
     */
    public static Operation ofOpcode(int opcode) {
        final int type = opcode >>> 12;
        final int z = opcode & 0xF;

        return switch (type) {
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
    }

    private static InvalidInstructionException invalidOpcode(int opcode) {
        return new InvalidInstructionException("Invalid opcode: 0x%04X".formatted(opcode));
    }

    /**
     * Returns the operation as a 16-bit opcode.
     * <p>
     * The non-used fields are 0 values, so for example, 0x1000 represents a JUMP.
     * The last 12-bits being the accepted "operand" of the operation.
     *
     * @return the 16-bit opcode.
     */
    public int toOpcode() {
        return switch (this) {
            case CLEAR -> 0x00E0;
            case RETURN -> 0x00EE;
            case JUMP -> 0x1000;
            case CALL -> 0x2000;
            case SKIP_IF_EQ -> 0x3000;
            case SKIP_IF_NE -> 0x4000;
            case SKIP_IF_VX_VY_EQ -> 0x5000;
            case SET -> 0x6000;
            case ADD -> 0x7000;
            case SET_VX_TO_VY -> 0x8000;
            case BINARY_OR -> 0x8001;
            case BINARY_AND -> 0x8002;
            case BINARY_XOR -> 0x8003;
            case ADD_VX_TO_VY -> 0x8004;
            case SUBTRACT_VY_FROM_VX -> 0x8005;
            case SHIFT_RIGHT -> 0x8006;
            case SUBTRACT_VX_FROM_VY -> 0x8007;
            case SHIFT_LEFT -> 0x800E;
            case SKIP_IF_VX_VY_NE -> 0x9000;
            case SET_INDEX -> 0xA000;
            case JUMP_V0 -> 0xB000;
            case RANDOM -> 0xC000;
            case DRAW -> 0xD000;
            case SKIP_IF_NOT_PRESSED -> 0xE0A1;
            case SKIP_IF_PRESSED -> 0xE09E;
            case READ_DELAY -> 0xF007;
            case WAIT_UNTIL_PRESSED -> 0xF00A;
            case SET_DELAY -> 0xF015;
            case SET_SOUND -> 0xF018;
            case ADD_TO_INDEX -> 0xF01E;
            case SET_FONT -> 0xF029;
            case BCD -> 0xF033;
            case STORE -> 0xF055;
            case LOAD -> 0xF065;
        };
    }
}
