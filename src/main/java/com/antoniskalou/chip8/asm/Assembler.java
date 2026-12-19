package com.antoniskalou.chip8.asm;

import com.antoniskalou.chip8.asm.codegen.CodeGenerator;
import com.antoniskalou.chip8.asm.parser.Parser;
import com.antoniskalou.chip8.asm.preprocessor.Preprocessor;
import com.antoniskalou.chip8.asm.resolver.Resolver;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class Assembler {
    private Assembler() {
    }

    public static byte[] assemble(String source, Path sourcePath) {
        var preprocessed = Preprocessor.process(source, sourcePath);
        var parsed = Parser.parse(preprocessed);
        var resolved = Resolver.resolve(parsed);
        return CodeGenerator.generate(resolved);
    }

    public static byte[] assemble(Path sourcePath) throws IOException {
        return assemble(Files.readString(sourcePath), sourcePath);
    }
}
