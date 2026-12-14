package com.antoniskalou.chip8.asm;

import com.antoniskalou.chip8.cpu.Instruction;
import com.antoniskalou.chip8.cpu.InvalidOpcodeException;

import java.util.ArrayList;

public final class Disassembler {
    private Disassembler() {
    }

    public static String disassemble(byte[] source) {
        if (source.length % 2 != 0) {
            throw new IllegalArgumentException(
                    "CHIP-8 program must contain an even number of bytes"
            );
        }

        final var lines = new ArrayList<String>(source.length / 2);
        for (int i = 0; i < source.length; i += 2) {
            int opcode = ((source[i] & 0xFF) << 8) | (source[i + 1] & 0xFF);
            try {
                lines.add(instructionToString(new Instruction(opcode)));
            } catch (InvalidOpcodeException e) {
                // invalid instruction, probably a data block, lets finish here...
                //
                // there is a version of this that actually steps through the
                // code with the CPU to detect "end of program".
                break;
            }
        }
        return String.join("\n", lines);
    }

    private static String instructionToString(Instruction inst) {
        return switch (inst.op()) {
            // control flow
            case CLEAR -> "cls";
            case RETURN -> "ret";
            case JUMP -> "jp 0x%03x".formatted(inst.nnn());
            case CALL -> "call 0x%03x".formatted(inst.nnn());
            // conditional skips
            case SKIP_IF_EQ -> "se v%d 0x%02x".formatted(inst.x(), inst.nn());
            case SKIP_IF_NE -> "sne v%d 0x%02x".formatted(inst.x(), inst.nn());
            case SKIP_IF_VX_VY_EQ -> "se v%d v%d".formatted(inst.x(), inst.y());
            case SKIP_IF_VX_VY_NE -> "sne v%d v%d".formatted(inst.x(), inst.y());
            // register operations
            case ADD -> "add v%d 0x%02x".formatted(inst.x(), inst.nn());
            case ADD_VX_TO_VY -> "add v%d v%d".formatted(inst.x(), inst.y());
            case SET -> "ld v%d 0x%02x".formatted(inst.x(), inst.nn());
            case SET_VX_TO_VY -> "ld v%d v%d".formatted(inst.x(), inst.y());
            case BINARY_AND -> "and v%d v%d".formatted(inst.x(), inst.y());
            case BINARY_OR -> "or v%d v%d".formatted(inst.x(), inst.y());
            case BINARY_XOR -> "xor v%d v%d".formatted(inst.x(), inst.y());
            case SHIFT_LEFT -> "shl v%d".formatted(inst.x());
            case SHIFT_RIGHT -> "shr v%d".formatted(inst.x());
            case SUBTRACT_VX_FROM_VY -> "subn v%d v%d".formatted(inst.x(), inst.y());
            case SUBTRACT_VY_FROM_VX -> "sub v%d v%d".formatted(inst.x(), inst.y());
            // index register and jumps
            case SET_INDEX -> "ld i 0x%03x".formatted(inst.nnn());
            case ADD_TO_INDEX -> "add i v%d".formatted(inst.x());
            case JUMP_V0 -> "jp v0 0x%03x".formatted(inst.nnn());
            // random number and graphics
            case RANDOM -> "rand v%d 0x%02x".formatted(inst.x(), inst.nn());
            case DRAW -> "draw v%d v%d %d".formatted(inst.x(), inst.y(), inst.n());
            // keyboard
            case SKIP_IF_PRESSED -> "skp v%d".formatted(inst.x());
            case SKIP_IF_NOT_PRESSED -> "sknp v%d".formatted(inst.x());
            // timers and input
            case READ_DELAY -> "ld v%d delay".formatted(inst.x());
            case WAIT_UNTIL_PRESSED -> "ld v%d key".formatted(inst.x());
            case SET_DELAY -> "ld delay v%d".formatted(inst.x());
            case SET_SOUND -> "ld sound v%d".formatted(inst.x());
            // memory and fonts
            case SET_FONT -> "font v%d".formatted(inst.x());
            case BCD -> "bcd v%d".formatted(inst.x());
            case STORE -> "ld [i] v%d".formatted(inst.x());
            case LOAD -> "ld v%d [i]".formatted(inst.x());
        };
    }
}
