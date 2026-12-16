package com.antoniskalou.chip8.asm;

import java.util.List;

public sealed interface Statement {
    /**
     * Returns the instruction size of the statement in bytes.
     */
    int byteSize();

    /**
     * Represents a plain instruction.
     */
    record Instruction(
            String mnemonic,
            List<Operand> operands
    ) implements Statement {
        @Override
        public int byteSize() {
            return 2;
        }
    }

    /**
     * Represents a .bytes directive.
     */
    record Bytes(List<Operand> values) implements Statement {
        @Override
        public int byteSize() {
            return values.size();
        }
    }
}
