package com.antoniskalou.chip8.asm;

public final class InvalidOperandException extends RuntimeException {
    public InvalidOperandException(String message) {
        super(message);
    }

    public InvalidOperandException(String message, Throwable cause) {
        super(message, cause);
    }
}
