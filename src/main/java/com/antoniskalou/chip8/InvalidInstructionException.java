package com.antoniskalou.chip8;

/**
 * Indicates an invalid (or unknown) instruction was found.
 * <p>
 * This could be the result of an invalid opcode, bad instruction parameters,
 * invalid mnemonics, operands, statements, and so on.
 */
public final class InvalidInstructionException extends RuntimeException {
    public InvalidInstructionException(String message) {
        super(message);
    }

    public InvalidInstructionException(String message, Throwable cause) {
        super(message, cause);
    }
}
