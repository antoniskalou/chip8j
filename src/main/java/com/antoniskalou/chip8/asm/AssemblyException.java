package com.antoniskalou.chip8.asm;

import java.nio.file.Path;

/**
 * Exception thrown in the context of the assembler/disassembler. Contains
 * information about the source of the error in an assembly file.
 */
public final class AssemblyException extends RuntimeException {
    private final int lineNumber;
    private final String sourceLine;
    private final Path sourcePath;

    public AssemblyException(SourceLine source, Throwable cause) {
        this(source.number(), source.original(), source.path(), cause);
    }

    public AssemblyException(
            int lineNumber,
            String sourceLine,
            Path sourcePath,
            Throwable cause
    ) {
        super(
                "%s [line %d]: %s\n\t%s".formatted(
                        sourcePath,
                        lineNumber,
                        cause.getMessage(),
                        sourceLine
                ),
                cause
        );
        this.lineNumber = lineNumber;
        this.sourceLine = sourceLine;
        this.sourcePath = sourcePath;
    }

    public int lineNumber() {
        return lineNumber;
    }

    public String sourceLine() {
        return sourceLine;
    }

    public Path sourcePath() {
        return sourcePath;
    }
}
