package com.antoniskalou.chip8.asm;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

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
                
                main:
                    cls ; clear screen
                    ld i sprite
                    jp start
                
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
}