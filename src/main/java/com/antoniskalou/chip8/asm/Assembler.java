package com.antoniskalou.chip8.asm;

import com.antoniskalou.chip8.asm.codegen.CodeGenerator;
import com.antoniskalou.chip8.asm.parser.Parser;
import com.antoniskalou.chip8.asm.preprocessor.Preprocessor;
import com.antoniskalou.chip8.asm.resolver.Resolver;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * Assembler for a CHIP-8 specific assembly language.
 */
public final class Assembler {
    private Assembler() {
    }

    /**
     * Assemble the source code at the given path.
     *
     * @param sourcePath the path of the assembly source code.
     * @return the assembled bytes.
     * @throws IOException if the file does not exist, it can not be read,
     *                     or if the path is a directory.
     * @see #assemble(Path, List)
     */
    public static byte[] assemble(Path sourcePath) throws IOException {
        return assemble(sourcePath, List.of());
    }

    /**
     * Assemble the source code at the given path, with a reference to directories
     * that contain other source files that can be loaded.
     *
     * @param sourcePath         the path of the assembly source code.
     * @param includeDirectories the directories to include for source code lookup.
     * @return the assembled bytes.
     * @throws IOException if the file does not exist, it can not be read,
     *                     or if the path is a directory.
     */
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
