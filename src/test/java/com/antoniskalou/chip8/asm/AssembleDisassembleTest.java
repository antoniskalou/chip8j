package com.antoniskalou.chip8.asm;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class AssembleDisassembleTest {
    @Test
    void roundTrip() {
        for (var test : Opcodes.CASES) {
            var generated = Disassembler.disassemble(Assembler.assemble(test.assembly()));
            assertEquals(test.assembly(), generated);
        }
    }
}
