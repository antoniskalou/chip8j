package com.antoniskalou.chip8.asm.resolver;

import com.antoniskalou.chip8.asm.SourceLine;
import com.antoniskalou.chip8.asm.Statement;

/**
 * Represents a line that was processed by the {@link Resolver}. Labels have
 * all been stripped, we only have a statement (i.e. instructions and directives)
 * that need to be emitted by the assembler.
 *
 * @param source    the {@link SourceLine} of the resolved line.
 * @param address   the ROM address of the statement.
 * @param statement the statement that this line represents.
 */
public record ResolvedLine(
        SourceLine source,
        int address,
        Statement statement
) {
}
