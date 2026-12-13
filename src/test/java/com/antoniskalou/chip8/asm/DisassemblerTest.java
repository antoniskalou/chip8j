package com.antoniskalou.chip8.asm;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DisassemblerTest {
    @Test
    void allOpcodes() {
        for (var test : Opcodes.CASES) {
            var source = Disassembler.disassemble(test.toBytes());
            assertEquals(test.assembly(), source, "opcode %04X".formatted(test.opcode()));
        }
    }
}