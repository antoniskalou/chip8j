package com.antoniskalou.chip8.asm;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

class AssemblerTest {
    @Test
    void assembleSimpleProgram() {
        var program = Assembler.assemble("""
                cls
                jp 0x1
                """);

        var expected = new byte[]{
                0x00,
                (byte) 0xE0,
                0x10,
                0x01
        };

        assertArrayEquals(expected, program);
    }
}