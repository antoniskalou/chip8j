package com.antoniskalou.chip8.asm;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AssemblerTest {
    @Test
    void allOpcodes() {
        for (var test : Opcodes.CASES) {
            var bytes = Assembler.assemble(test.assembly());
            // todo: consider moving into helper
            var opcode = ((bytes[0] & 0xFF) << 8) | (bytes[1] & 0xFF);
            assertEquals(test.opcode(), opcode);
        }
    }
}