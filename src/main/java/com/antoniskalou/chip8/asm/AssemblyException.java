package com.antoniskalou.chip8.asm;

import java.nio.file.Path;

/**
 * Exception thrown in the context of the assembler/disassembler. Contains
 * information about the source of the error in an assembly file.
 * <p>
 * It is intended to wrap other exceptions with contextual information.
 */
public final class AssemblyException extends RuntimeException {
    private final int lineNumber;
    private final String sourceLine;
    private final Path sourcePath;

    /**
     * Create a new {@link AssemblyException}.
     *
     * @param source the {@link SourceLine} reference.
     * @param cause  the cause of the thrown exception.
     */
    public AssemblyException(SourceLine source, Throwable cause) {
        this(source.path(), source.number(), source.original(), cause);
    }

    /**
     * Create a new {@link AssemblyException}
     *
     * @param sourcePath the path of the source file.
     * @param lineNumber the line number in the source file.
     * @param sourceLine the contents of the original line in the source file.
     * @param cause      the cause of the thrown exception.
     */
    public AssemblyException(
            Path sourcePath,
            int lineNumber,
            String sourceLine,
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

    /**
     * {@return the line number in the source file.}
     */
    public int lineNumber() {
        return lineNumber;
    }

    /**
     * {@return the contents of the original line in the source file.}
     */
    public String sourceLine() {
        return sourceLine;
    }

    /**
     * {@return the path of the source file.}
     */
    public Path sourcePath() {
        return sourcePath;
    }
}
