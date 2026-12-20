package com.antoniskalou.chip8.asm;

import com.antoniskalou.chip8.Bytes;
import com.antoniskalou.chip8.InvalidInstructionException;
import com.antoniskalou.chip8.vm.cpu.Instruction;

import java.util.ArrayList;
import java.util.List;

/**
 * Disassembler for CHIP-8. Loads raw bytes and transforms them to a format
 * that can then be recompiled by the {@link Assembler}.
 */
public final class Disassembler {
    private Disassembler() {
    }

    /**
     * Disassemble raw bytes into source code.
     *
     * @param source the bytes to disassemble.
     * @return the source code.
     */
    public static String disassemble(byte[] source) {
        final var lines = new ArrayList<String>(source.length / 2);
        for (int i = 0; i < source.length; i += 2) {
            if (i + 1 >= source.length) {
                // end of file, odd number of bytes
                emitBytes(lines, source[i]);
                break;
            }

            int opcode = Bytes.pack(source[i], source[i + 1]);
            try {
                lines.add(instructionToString(new Instruction(opcode)));
            } catch (InvalidInstructionException _) {
                // probably some kind of data-block or unsupported opcode, make it a data block
                // and hope for the best; at least it will cleanly assemble.
                emitBytes(lines, source[i], source[i + 1]);
            }
        }
        return String.join("\n", lines);
    }

    private static void emitBytes(List<String> lines, byte... bytes) {
        for (var data : bytes) {
            lines.add(".bytes 0x%02x".formatted(data & 0xFF));
        }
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
