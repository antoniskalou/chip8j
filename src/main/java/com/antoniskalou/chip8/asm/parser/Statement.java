package com.antoniskalou.chip8.asm.parser;

import com.antoniskalou.chip8.asm.Operand;

import java.util.List;

public sealed interface Statement {
    int size();

    record Instruction(
            String mnemonic,
            List<Operand> operands
    ) implements Statement {
        @Override
        public int size() {
            return 2;
        }
    }

    record Bytes(List<Operand> values) implements Statement {
        @Override
        public int size() {
            return values.size();
        }
    }
}
