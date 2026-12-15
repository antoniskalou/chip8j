package com.antoniskalou.chip8.asm;

public final class AssemblyException extends RuntimeException {
    private final int lineNumber;
    private final String sourceLine;

    public AssemblyException(SourceLine source, Throwable cause) {
        this(source.number(), source.original(), cause);
    }

    public AssemblyException(int lineNumber, String sourceLine, Throwable cause) {
        super(
                "Line %d: %s\n\t%s".formatted(
                        lineNumber,
                        cause.getMessage(),
                        sourceLine
                ),
                cause
        );
        this.lineNumber = lineNumber;
        this.sourceLine = sourceLine;
    }

    public int lineNumber() {
        return lineNumber;
    }

    public String sourceLine() {
        return sourceLine;
    }
}
