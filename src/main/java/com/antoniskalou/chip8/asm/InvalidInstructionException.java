package com.antoniskalou.chip8.asm;

public final class InvalidInstructionException extends RuntimeException {
    public InvalidInstructionException(String message) {
        super(message);
    }
}
