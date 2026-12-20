package com.antoniskalou.chip8.asm;

import org.jspecify.annotations.NonNull;

public class Opcodes {
    static final Case[] CASES = new Case[]{
            // control flow
            op(0x00E0, "cls"),
            op(0x00EE, "ret"),
            op(0x1FFF, "jp 0xfff"),
            op(0x2FFF, "call 0xfff"),
            // conditional skips
            op(0x31FF, "se v1 0xff"),
            op(0x41FF, "sne v1 0xff"),
            op(0x5120, "se v1 v2"),
            op(0x9120, "sne v1 v2"),
            // register operations
            op(0x61FF, "ld v1 0xff"),
            op(0x71FF, "add v1 0xff"),
            op(0x8120, "ld v1 v2"),
            op(0x8121, "or v1 v2"),
            op(0x8122, "and v1 v2"),
            op(0x8123, "xor v1 v2"),
            op(0x8124, "add v1 v2"),
            op(0x8125, "sub v1 v2"),
            op(0x8106, "shr v1"),
            op(0x8127, "subn v1 v2"),
            op(0x810E, "shl v1"),
            // index register and jumps
            op(0xAFFF, "ld i 0xfff"),
            op(0xBFFF, "jp v0 0xfff"),
            op(0xF11E, "add i v1"),
            // random number and graphics
            op(0xC1FF, "rand v1 0xff"),
            op(0xD123, "draw v1 v2 3"),
            // keyboard
            op(0xE19E, "skp v1"),
            op(0xE1A1, "sknp v1"),
            // timers and input
            op(0xF107, "ld v1 delay"),
            op(0xF10A, "ld v1 key"),
            op(0xF115, "ld delay v1"),
            op(0xF118, "ld sound v1"),
            // memory and fonts
            op(0xF129, "font v1"),
            op(0xF133, "bcd v1"),
            op(0xF155, "ld [i] v1"),
            op(0xF165, "ld v1 [i]"),
    };

    private Opcodes() {
    }

    static Case op(int opcode, String assembly) {
        return new Case(opcode, assembly);
    }

    record Case(int opcode, String assembly) {
        byte[] toBytes() {
            var upper = (byte) ((opcode >>> 8) & 0xFF);
            var lower = (byte) (opcode & 0xFF);
            return new byte[]{upper, lower};
        }

        @Override
        @NonNull
        public String toString() {
            return "Case[opcode=0x%04X, assembly=%s]".formatted(opcode, assembly);
        }
    }
}
