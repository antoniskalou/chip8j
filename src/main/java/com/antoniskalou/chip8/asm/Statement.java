package com.antoniskalou.chip8.asm;

import java.util.List;

/**
 * Represents a statement in an assembly program. This is anything that can be
 * emitted by the assembler into the final assembled program.
 */
public sealed interface Statement {
    /**
     * {@return the instruction size of the statement in bytes.}
     */
    int byteSize();

    /**
     * Represents a plain instruction.
     *
     * @param mnemonic the assembly mnemonic of the instruction, e.g. @code{draw}.
     * @param operands the list of operands that apply to the instruction.
     */
    record Instruction(
            String mnemonic,
            List<Operand> operands
    ) implements Statement {
        /**
         * Creates an instruction.
         *
         * @throws IllegalArgumentException if the mnemonic is blank.
         */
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
     *
     * @param values the immediate values used by the bytes list.
     */
    record Bytes(List<Operand> values) implements Statement {
        /**
         * Creates a .bytes directive.
         *
         * @throws IllegalArgumentException if the values list is empty.
         */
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
