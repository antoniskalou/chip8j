package com.antoniskalou.chip8.asm;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class AssembleDisassembleTest {
    @TempDir
    Path tempDir;

    @Test
    void roundTrip() throws IOException {
        for (var test : Opcodes.CASES) {
            var bytes = AssemblerUtil.assemble(tempDir, test.assembly());
            var generated = Disassembler.disassemble(bytes);
            assertEquals(test.assembly(), generated);
        }
    }
}
