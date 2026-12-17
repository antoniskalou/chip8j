package com.antoniskalou.chip8.asm.resolver;

import com.antoniskalou.chip8.InvalidInstructionException;
import com.antoniskalou.chip8.asm.AssemblyException;
import com.antoniskalou.chip8.asm.Operand;
import com.antoniskalou.chip8.asm.Statement;
import com.antoniskalou.chip8.asm.parser.ParsedLine;
import com.antoniskalou.chip8.asm.parser.ParsedProgram;
import com.antoniskalou.chip8.vm.Rom;

import java.util.*;

public final class Resolver {
    private Resolver() {
    }

    public static ResolvedProgram resolve(ParsedProgram program) {
        var addresses = new ArrayList<Integer>();
        var symbols = resolveSymbols(program, addresses);

        // resolve statements
        var resolvedLines = new ArrayList<ResolvedLine>();
        for (int i = 0; i < program.lines().size(); i++) {
            var line = program.lines().get(i);

            // labels don't generate output
            if (line.statement() == null) {
                continue;
            }

            try {
                var statement = resolveStatement(
                        line.statement(),
                        symbols
                );

                resolvedLines.add(new ResolvedLine(
                        line.source(),
                        addresses.get(i),
                        statement
                ));
            } catch (InvalidInstructionException e) {
                throw new AssemblyException(line.source(), e);
            }
        }

        return new ResolvedProgram(resolvedLines, symbols);
    }

    // calculate addresses and collect labels
    private static SymbolTable resolveSymbols(ParsedProgram program, List<Integer> addresses) {
        var labels = new HashMap<String, Integer>();

        int address = Rom.BASE_ADDRESS;
        for (var line : program.lines()) {
            addresses.add(address);

            if (line.label() != null) {
                var label = line.label();

                if (program.constants().containsKey(label)) {
                    throw error(line, "Label conflicts with constant: " + label);
                }

                if (labels.putIfAbsent(label, address) != null) {
                    throw error(line, "Duplicate label: " + label);
                }
            }

            if (line.statement() != null) {
                address += line.statement().byteSize();
            }
        }

        return new SymbolTable(
                program.constants(),
                labels
        );
    }

    // replace references with their addresses
    private static String resolveLabels(String line, Map<String, Integer> labels) {
        var parts = line.split("\\s+");

        for (int i = 0; i < parts.length; i++) {
            var address = labels.get(parts[i].toLowerCase(Locale.ROOT));
            if (address != null) {
                parts[i] = "0x" + Integer.toHexString(address);
            }
        }

        return String.join(" ", parts);
    }

    private static Statement resolveStatement(Statement statement, SymbolTable symbols) {
        return switch (statement) {
            case Statement.Instruction instruction -> new Statement.Instruction(
                    instruction.mnemonic(),
                    resolveOperands(instruction.operands(), symbols)
            );
            case Statement.Bytes bytes -> {
                var values = resolveOperands(bytes.values(), symbols);
                for (var value : values) {
                    if (!(value instanceof Operand.Immediate(_))) {
                        throw new InvalidInstructionException(
                                ".bytes requires numeric values"
                        );
                    }
                }
                yield new Statement.Bytes(values);
            }
        };
    }

    private static List<Operand> resolveOperands(List<Operand> operands, SymbolTable symbols) {
        return operands.stream()
                .map(operand -> {
                    if (operand instanceof Operand.SymbolReference(String name)) {
                        return new Operand.Immediate(symbols.lookup(name));
                    }

                    return operand;
                })
                .toList();
    }

    private static AssemblyException error(ParsedLine line, String message) {
        return new AssemblyException(
                line.source(),
                new InvalidInstructionException(message)
        );
    }
}
