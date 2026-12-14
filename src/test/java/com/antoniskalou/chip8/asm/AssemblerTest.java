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
                cls // clear screen
                // load stuff into memory
                ld v[0] 0xff
                ld v[0] 0x1
                ld [i] v[0]
                """;

        assertDoesNotThrow(() -> {
            Assembler.assemble(program);
        });
    }
}