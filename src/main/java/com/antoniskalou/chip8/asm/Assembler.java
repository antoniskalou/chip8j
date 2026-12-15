package com.antoniskalou.chip8.asm;

import com.antoniskalou.chip8.asm.codegen.CodeGenerator;

import java.io.ByteArrayOutputStream;

import static com.antoniskalou.chip8.asm.resolver.Resolver.*;

public final class Assembler {
    private Assembler() {
    }

    public static byte[] assemble(String source) {
        var output = new ByteArrayOutputStream();

        var consts = collectConstants(parseLines(source));
        var labels = collectLabels(consts.lines());

        for (SourceLine line : labels.lines()) {
            try {
                String resolved = resolveConstants(line.content(), consts.references());
                resolved = resolveLabels(resolved, labels.references());

                CodeGenerator.generate(output, resolved);
            } catch (InvalidOperandException | InvalidInstructionException | IllegalArgumentException ex) {
                // fixme: these exceptions only concern CodeGenerator
                throw new AssemblyException(line, ex);
            }
        }

        return output.toByteArray();
    }

}
