package com.antoniskalou.chip8.asm;

import java.nio.file.Path;

/**
 * A line in an assembly source file.
 *
 * @param path     the path of the original file.
 * @param number   the line number in the file.
 * @param original the original text of the line.
 * @param content  the parsed text of the line, stripped of leading/trailing whitespace.
 */
public record SourceLine(
        Path path,
        int number,
        String original,
        String content
) {
}
