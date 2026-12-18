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
        public Instruction {
            if (mnemonic.isBlank()) {
                throw new IllegalArgumentException("Instruction with an empty mnemonic");
            }
        }

        @Override
        public int byteSize() {
            return 2;
        }
    }

    /**
     * Represents a .bytes directive.
     */
    record Bytes(List<Operand> values) implements Statement {
        public Bytes {
            if (values.isEmpty()) {
                throw new IllegalArgumentException("byte declaration requires at least one value");
            }
        }

        @Override
        public int byteSize() {
            return values.size();
        }
    }
}
