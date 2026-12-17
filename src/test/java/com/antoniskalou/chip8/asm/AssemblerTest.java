package com.antoniskalou.chip8.asm;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AssemblerTest {
    private static void assertHexEquals(int expected, int actual, String message) {
        assertEquals(
                expected,
                actual,
                () -> "%s (expected=0x%04X, actual=0x%04X)"
                        .formatted(message, expected, actual)
        );
    }

    @Test
    void allOpcodes() {
        for (var test : Opcodes.CASES) {
            var bytes = Assembler.assemble(test.assembly());
            int opcode = ((bytes[0] & 0xFF) << 8) | (bytes[1] & 0xFF);
            assertHexEquals(test.opcode(), opcode, test.toString());
        }
    }

    @Test
    void simpleProgram() {
        String program = """
                .define N_ROWS 5
                .define POS_X 10
                .define POS_Y 10
                
                main:
                    cls ; clear screen
                    ld v0 POS_X
                    ld v1 POS_Y
                    ld i sprite
                
                    jp start
                
                ; demonstrate "jumping over" a data block
                sprite:
                    .bytes 0xF0 0x90 0x90 0x90 0xF0
                
                start:
                    draw v0 v1 N_ROWS
                    ; infinite loop
                    jp start
                """;

        assertDoesNotThrow(() -> {
            Assembler.assemble(program);
        });
    }

    @Test
    void inlineLabels() {
        var program = Assembler.assemble("loop: jp loop");
        // 0x200 is the starting address
        assertArrayEquals(new byte[]{0x12, 0x00}, program);
    }

    @Test
    void indentedLabels() {
        var program = Assembler.assemble("""
                loop:
                    jp loop""");
        assertArrayEquals(new byte[]{0x12, 0x00}, program);
    }

    @Test
    void bytesDirectiveWithMultipleValues() {
        var program = Assembler.assemble(".bytes 0x1f 0x2F 1");
        assertArrayEquals(new byte[]{0x1F, 0x2F, 1}, program);
    }

    @Test
    void bytesDirectiveWithSingleValue() {
        var program = Assembler.assemble(".bytes 0x1f");
        assertArrayEquals(new byte[]{0x1F}, program);
    }

    @Test
    void bytesDirectiveWithLabel() {
        var program = Assembler.assemble("""
                sprite:
                    .bytes 0x1f 0x2F
                    .bytes 1""");
        assertArrayEquals(new byte[]{0x1F, 0x2F, 1}, program);
    }

    @Test
    void bytesDirectiveWithMissingBytes() {
        var e = assertThrows(AssemblyException.class, () -> Assembler.assemble(".bytes"));
        assertEquals(1, e.lineNumber());
        assertEquals(".bytes", e.sourceLine());
        assertTrue(e.getMessage().contains(".bytes requires at least one value"));
    }

    @Disabled("Until we fix assembler validation")
    @Test
    void bytesDirectiveWithInvalidValueFormat() {
        var tests = new String[]{
                // too large
                "0x1000",
                "4096",
                // invalid format
                "-10",
                "0b1000",
                "0xLOL",
                "\"a string\"",
                "bareword",
        };

        for (var input : tests) {
            var e = assertThrows(
                    AssemblyException.class,
                    () -> Assembler.assemble(".bytes " + input),
                    input
            );
            assertEquals(1, e.lineNumber());
            assertEquals(input, e.sourceLine());
        }
    }

    @Test
    void constants() {
        var program = Assembler.assemble("""
                .define N 10
                .bytes N""");
        assertArrayEquals(new byte[]{10}, program);
    }

    @Test
    void nonNumericConstant() {
        var tests = new String[]{
                "label",
                ".bytes 0x00",
                "\"a string\"",
        };

        for (var input : tests) {
            assertThrows(
                    AssemblyException.class,
                    () -> Assembler.assemble(".define " + input),
                    input
            );
        }
    }
}