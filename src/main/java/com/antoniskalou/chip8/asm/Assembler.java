package com.antoniskalou.chip8.asm;

import com.antoniskalou.chip8.asm.codegen.CodeGenerator;
import com.antoniskalou.chip8.asm.parser.Parser;
import com.antoniskalou.chip8.asm.resolver.Resolver;

public final class Assembler {
    private Assembler() {
    }

    public static byte[] assemble(String source) {
        var parsed = Parser.parse(source);
        var resolved = Resolver.resolve(parsed);
        return CodeGenerator.generate(resolved);
    }

}
