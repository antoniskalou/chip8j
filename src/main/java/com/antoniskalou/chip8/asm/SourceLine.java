package com.antoniskalou.chip8.asm;

import java.nio.file.Path;

public record SourceLine(
        Path path,
        int number,
        String original,
        String content
) {
}
