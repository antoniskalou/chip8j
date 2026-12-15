package com.antoniskalou.chip8.asm;

public record SourceLine(
        int number,
        String original,
        String content
) {
}
