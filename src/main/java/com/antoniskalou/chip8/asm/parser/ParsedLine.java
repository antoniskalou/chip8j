package com.antoniskalou.chip8.asm.parser;

import com.antoniskalou.chip8.asm.SourceLine;
import com.antoniskalou.chip8.asm.Statement;
import org.jspecify.annotations.Nullable;

/**
 * Represents a line that was parsed from the source code with the {@link Parser}.
 * <p>
 * It is not legal for a {@code ParsedLine} to have no label or statement, however a line
 * with both a label and a statement is expected.
 *
 * @param source    the {@link SourceLine} of the parsed line.
 * @param label     an optional assembly label (a reference to a source line).
 * @param statement an optional {@link Statement}.
 */
public record ParsedLine(
        SourceLine source,
        @Nullable String label,
        @Nullable Statement statement
) {
    /**
     * Creates a {@link ParsedLine}.
     *
     * @throws IllegalArgumentException if there is neither a statement or a label.
     */
    public ParsedLine {
        if (label == null && statement == null) {
            throw new IllegalArgumentException("Missing label or statement");
        }
    }
}
