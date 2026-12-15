package com.antoniskalou.chip8.asm;

public final class AssemblyException extends RuntimeException {
    private final SourceLine sourceLine;

    AssemblyException(SourceLine source, Throwable cause) {
        super(
                "Line %d: %s\n\t%s".formatted(
                        source.number(),
                        cause.getMessage(),
                        source.original()
                ),
                cause
        );
        sourceLine = source;
    }

    public int lineNumber() {
        return sourceLine.number();
    }

    public String sourceLine() {
        return sourceLine.original();
    }
}
