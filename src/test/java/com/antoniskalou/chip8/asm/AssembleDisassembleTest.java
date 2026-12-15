package com.antoniskalou.chip8.asm;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class AssembleDisassembleTest {
    // NOTE: round-trip won't always work, if there are data blocks inside of the ROM
    // then it will be inserted as-is into the generated source file. The assembler
    // doesn't accept plain hex, so it will reject it.
    @Test
    void roundTrip() {
        for (var test : Opcodes.CASES) {
            var generated = Disassembler.disassemble(Assembler.assemble(test.assembly()));
            assertEquals(test.assembly(), generated);
        }
    }
}
