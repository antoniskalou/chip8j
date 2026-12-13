package com.antoniskalou.chip8.asm;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DisassemblerTest {
    private static OpCase op(int opcode, String expected) {
        return new OpCase(opcode, expected);
    }

    @Test
    void allOpcodes() {
        var testCases = new OpCase[]{
                // control flow
                op(0x00E0, "cls"),
                op(0x00EE, "ret"),
                op(0x1FFF, "jp 0xfff"),
                op(0x2FFF, "call 0xfff"),
                // conditional skips
                op(0x31FF, "se v[1] 0xff"),
                op(0x41FF, "sne v[1] 0xff"),
                op(0x5120, "se v[1] v[2]"),
                op(0x9120, "sne v[1] v[2]"),
                // register operations
                op(0x61FF, "ld v[1] 0xff"),
                op(0x71FF, "add v[1] 0xff"),
                op(0x8120, "ld v[1] v[2]"),
                op(0x8121, "or v[1] v[2]"),
                op(0x8122, "and v[1] v[2]"),
                op(0x8123, "xor v[1] v[2]"),
                op(0x8124, "add v[1] v[2]"),
                op(0x8125, "sub v[1] v[2]"),
                op(0x81F6, "shr v[1]"),
                op(0x8127, "subn v[1] v[2]"),
                op(0x81FE, "shl v[1]"),
                // index register and jumps
                op(0xAFFF, "ld i 0xfff"),
                op(0xBFFF, "jp v[0] 0xfff"),
                op(0xF11E, "add i v[1]"),
                // random number and graphics
                op(0xC1FF, "rand v[1] 0xff"),
                op(0xD123, "draw v[1] v[2] 3"),
                // keyboard
                op(0xE19E, "skp v[1]"),
                op(0xE1A1, "sknp v[1]"),
                // timers and input
                op(0xF107, "ld v[1] delay"),
                op(0xF10A, "ld v[1] key"),
                op(0xF115, "ld delay v[1]"),
                op(0xF118, "ld sound v[1]"),
                // memory and fonts
                op(0xF129, "font v[1]"),
                op(0xF133, "bcd v[1]"),
                op(0xF155, "ld [i] v[1]"),
                op(0xF165, "ld v[1] [i]"),
        };

        for (var test : testCases) {
            var source = Disassembler.disassemble(test.toBytes());
            assertEquals(test.expected(), source, "opcode %04X".formatted(test.opcode()));
        }
    }

    private record OpCase(int opcode, String expected) {
        byte[] toBytes() {
            var upper = (byte) ((opcode >>> 8) & 0xFF);
            var lower = (byte) (opcode & 0xFF);
            return new byte[]{upper, lower};
        }
    }
}