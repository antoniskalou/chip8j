package com.antoniskalou.chip8.asm;

import com.antoniskalou.chip8.asm.codegen.CodeGenerator;
import com.antoniskalou.chip8.asm.parser.Parser;
import com.antoniskalou.chip8.asm.preprocessor.Preprocessor;
import com.antoniskalou.chip8.asm.resolver.Resolver;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public final class Assembler {
    private Assembler() {
    }

    public static byte[] assemble(Path sourcePath) throws IOException {
        return assemble(sourcePath, List.of());
    }

    public static byte[] assemble(Path sourcePath, List<Path> includeDirectories) throws IOException {
        // if no directories are specified, default to searching the current dir
        if (includeDirectories.isEmpty()) {
            includeDirectories = List.of(Path.of("."));
        }

        var preprocessed = Preprocessor.process(sourcePath, includeDirectories);
        var parsed = Parser.parse(preprocessed);
        var resolved = Resolver.resolve(parsed);
        return CodeGenerator.generate(resolved);
    }
}
