package com.antoniskalou.chip8.asm;

import com.antoniskalou.chip8.Rom;
import com.antoniskalou.chip8.cpu.Instruction;
import com.antoniskalou.chip8.cpu.Operation;

import java.io.ByteArrayOutputStream;
import java.util.*;

import static com.antoniskalou.chip8.asm.Operand.immediate;
import static com.antoniskalou.chip8.asm.Operand.register;
import static com.antoniskalou.chip8.cpu.Operation.*;

public class Assembler {
    private Assembler() {
    }

    public static byte[] assemble(String source) {
        var bytes = new ByteArrayOutputStream();

        var parsed = collectLabels(source);
        for (SourceLine line : parsed.lines()) {
            try {
                var resolved = resolveLabels(line.content(), parsed.labels);
                int opcode = parseInstruction(resolved).opcode();
                // preserve endianness
                bytes.write((opcode >>> 8) & 0xFF);
                bytes.write(opcode & 0xFF);
            } catch (InvalidOperandException | InvalidInstructionException | IllegalArgumentException ex) {
                throw new AssemblyException(
                        line.number(),
                        line.original(),
                        ex
                );
            }
        }

        return bytes.toByteArray();
    }

    // replace labels with their addresses
    private static String resolveLabels(String line, Map<String, Integer> labels) {
        var parts = line.split("\\s+");

        for (int i = 0; i < parts.length; i++) {
            var part = parts[i];
            var address = labels.get(part.toLowerCase(Locale.ROOT));
            if (address != null) {
                parts[i] = part.replace(
                        part,
                        "0x" + Integer.toHexString(address)
                );
            }
        }

        return String.join(" ", parts);
    }

    // find all labels in the source
    private static ParsedSource collectLabels(String source) {
        var labels = new HashMap<String, Integer>();
        var lines = new ArrayList<SourceLine>();

        int address = Rom.BASE_ADDRESS;

        for (SourceLine line : parseLines(source)) {
            var content = line.content();
            if (content.isBlank()) {
                continue;
            }

            // extract label if present
            if (content.contains(":")) {
                var parts = content.split(":", 2);
                var label = parts[0].trim().toLowerCase(Locale.ROOT);
                if (labels.putIfAbsent(label, address) != null) {
                    throw new AssemblyException(
                            line.number(),
                            line.original(),
                            new InvalidInstructionException("Duplicate label: " + label)
                    );
                }
                content = parts[1].trim();
            }

            if (!content.isBlank()) {
                lines.add(new SourceLine(
                        line.number(),
                        line.original(),
                        content
                ));

                address += 2;
            }
        }

        return new ParsedSource(lines, labels);
    }

    private static Instruction parseInstruction(String line) {
        var parts = line.toLowerCase(Locale.ROOT).split("\\s+");

        var mnemonic = parts[0];
        var operands = Arrays.stream(parts)
                .skip(1)
                .map(Operand::parse)
                .toList();

        return switch (mnemonic) {
            case "cls" -> parseOperation(operands, CLEAR);
            case "ret" -> parseOperation(operands, RETURN);
            case "jp" -> parseJp(operands);
            case "call" -> Instruction.nnn(CALL, immediate(operand(operands, 0)));
            case "se" -> parseSkip(operands, SKIP_IF_VX_VY_EQ, SKIP_IF_EQ);
            case "sne" -> parseSkip(operands, SKIP_IF_VX_VY_NE, SKIP_IF_NE);
            case "ld" -> parseLd(operands);
            case "add" -> parseAdd(operands);
            case "sub" -> parseRegisterPair(operands, SUBTRACT_VY_FROM_VX);
            case "subn" -> parseRegisterPair(operands, SUBTRACT_VX_FROM_VY);
            case "or" -> parseRegisterPair(operands, BINARY_OR);
            case "and" -> parseRegisterPair(operands, BINARY_AND);
            case "xor" -> parseRegisterPair(operands, BINARY_XOR);

            case "shr" -> Instruction.x(SHIFT_RIGHT,
                    register(operand(operands, 0)));

            case "shl" -> Instruction.x(SHIFT_LEFT,
                    register(operand(operands, 0)));
            case "skp" -> Instruction.x(SKIP_IF_PRESSED,
                    register(operand(operands, 0)));

            case "sknp" -> Instruction.x(SKIP_IF_NOT_PRESSED,
                    register(operand(operands, 0)));

            case "rand" -> Instruction.xnn(RANDOM,
                    register(operand(operands, 0)),
                    immediate(operand(operands, 1)));

            case "font" -> Instruction.x(SET_FONT,
                    register(operand(operands, 0)));

            case "bcd" -> Instruction.x(BCD,
                    register(operand(operands, 0)));

            case "draw" -> Instruction.xyn(DRAW,
                    register(operand(operands, 0)),
                    register(operand(operands, 1)),
                    immediate(operand(operands, 2))
            );

            default -> throw new InvalidInstructionException("Unknown instruction: " + mnemonic);
        };
    }

    private static Instruction parseOperation(List<Operand> operands, Operation operation) {
        if (!operands.isEmpty()) {
            throw new InvalidInstructionException("Instruction does not accept any operands");
        }

        return Instruction.of(operation);
    }

    private static Instruction parseJp(List<Operand> operands) {
        if (operands.size() == 1) {
            return Instruction.nnn(
                    JUMP,
                    immediate(operand(operands, 0))
            );
        }

        if (operands.size() == 2) {
            var dest = operand(operands, 0);
            var src = operand(operands, 1);

            if (dest instanceof Operand.Register(int index) && index == 0) {
                return Instruction.nnn(
                        JUMP_V0,
                        immediate(src)
                );
            }
        }

        throw invalidFormat(operands.toString());
    }

    private static Instruction parseSkip(
            List<Operand> operands,
            Operation register,
            Operation immediate
    ) {
        var x = register(operand(operands, 0));
        var y = operand(operands, 1);

        if (y instanceof Operand.Register) {
            return Instruction.xy(register, x, register(y));
        }

        return Instruction.xnn(immediate, x, immediate(y));
    }

    private static Instruction parseAdd(List<Operand> operands) {
        var dest = operand(operands, 0);
        var src = operand(operands, 1);

        if (dest instanceof Operand.Index) {
            return Instruction.x(ADD_TO_INDEX, register(src));
        }

        var x = register(dest);
        if (src instanceof Operand.Register) {
            return Instruction.xy(ADD_VX_TO_VY, x, register(src));
        }

        return Instruction.xnn(ADD, x, immediate(src));
    }

    private static Instruction parseLd(List<Operand> operands) {
        var dest = operand(operands, 0);
        var src = operand(operands, 1);

        if (dest instanceof Operand.Index) {
            return Instruction.nnn(SET_INDEX, immediate(src));
        }

        if (dest instanceof Operand.IndirectIndex) {
            return Instruction.x(STORE, register(src));
        }

        if (src instanceof Operand.IndirectIndex) {
            return Instruction.x(LOAD, register(dest));
        }

        if (src instanceof Operand.Delay) {
            return Instruction.x(READ_DELAY, register(dest));
        }

        if (src instanceof Operand.Key) {
            return Instruction.x(WAIT_UNTIL_PRESSED, register(dest));
        }

        if (dest instanceof Operand.Delay) {
            return Instruction.x(SET_DELAY, register(src));
        }

        if (dest instanceof Operand.Sound) {
            return Instruction.x(SET_SOUND, register(src));
        }

        if (dest instanceof Operand.Register) {
            if (src instanceof Operand.Register) {
                return Instruction.xy(SET_VX_TO_VY, register(dest), register(src));
            }
            return Instruction.xnn(SET, register(dest), immediate(src));
        }

        throw invalidFormat(dest + " " + src);
    }

    private static Instruction parseRegisterPair(List<Operand> operands, Operation op) {
        return Instruction.xy(
                op,
                register(operand(operands, 0)),
                register(operand(operands, 1))
        );
    }

    private static Operand operand(List<Operand> operands, int index) {
        if (index >= operands.size()) {
            throw new InvalidInstructionException(
                    "Missing operand at position %d (got %d operands)"
                            .formatted(index, operands.size())
            );
        }

        return operands.get(index);
    }

    private static List<SourceLine> parseLines(String s) {
        var lines = s.lines().toList();

        var sources = new ArrayList<SourceLine>(lines.size());
        for (int i = 0; i < lines.size(); i++) {
            var original = lines.get(i);
            var content = original.replaceFirst(";.*$", "").trim();
            sources.add(new SourceLine(i + 1, original, content));
        }
        return sources;
    }

    private static InvalidInstructionException invalidFormat(String details) {
        return new InvalidInstructionException("Invalid instruction format: " + details);
    }

    private record ParsedSource(
            List<SourceLine> lines,
            Map<String, Integer> labels
    ) {
    }

    private record SourceLine(
            int number,
            String original,
            String content
    ) {
    }
}
