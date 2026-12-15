package com.antoniskalou.chip8.asm;

import com.antoniskalou.chip8.Rom;
import com.antoniskalou.chip8.cpu.Instruction;
import com.antoniskalou.chip8.cpu.Operation;

import java.io.ByteArrayOutputStream;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.antoniskalou.chip8.asm.Operand.immediate;
import static com.antoniskalou.chip8.asm.Operand.register;
import static com.antoniskalou.chip8.cpu.Operation.*;

public class Assembler {
    private Assembler() {
    }

    public static byte[] assemble(String source) {
        var output = new ByteArrayOutputStream();

        var consts = collectConstants(parseLines(source));
        var labels = collectLabels(consts.lines());
        
        for (SourceLine line : labels.lines()) {
            try {
                String resolved = resolveConstants(line.content(), consts.references());
                resolved = resolveLabels(resolved, labels.references());

                int opcode = parseInstruction(resolved).opcode();
                writeOpcode(output, opcode);
            } catch (InvalidOperandException | InvalidInstructionException | IllegalArgumentException ex) {
                throw new AssemblyException(
                        line.number(),
                        line.original(),
                        ex
                );
            }
        }

        return output.toByteArray();
    }

    private static void writeOpcode(ByteArrayOutputStream output, int opcode) {
        // preserve endianness
        output.write((opcode >>> 8) & 0xFF);
        output.write(opcode & 0xFF);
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

    // find all references in the source
    private static ParsedLines collectLabels(List<SourceLine> lines) {
        var labels = new HashMap<String, Integer>();
        var instructions = new ArrayList<SourceLine>();

        int address = Rom.BASE_ADDRESS;
        for (SourceLine line : lines) {
            var content = line.content().strip();
            if (content.isBlank()) {
                continue;
            }

            // extract label if present
            if (content.contains(":")) {
                var parts = content.split(":", 2);
                var label = parts[0].strip().toLowerCase(Locale.ROOT);

                if (labels.putIfAbsent(label, address) != null) {
                    throw new AssemblyException(
                            line.number(),
                            line.original(),
                            new InvalidInstructionException("Duplicate label: " + label)
                    );
                }

                content = parts[1].strip();
            }

            if (content.isBlank()) {
                continue;
            }

            instructions.add(new SourceLine(
                    line.number(),
                    line.original(),
                    content
            ));

            address += 2;
        }

        return new ParsedLines(instructions, labels);
    }

    private static String resolveConstants(String line, Map<String, Integer> consts) {
        final var pattern = Pattern.compile("\\b[A-Za-z_][A-Za-z0-9_]*\\b");

        var matcher = pattern.matcher(line);
        var result = new StringBuilder();

        while (matcher.find()) {
            var replacement = consts.get(matcher.group());

            matcher.appendReplacement(
                    result,
                    replacement == null
                            ? Matcher.quoteReplacement(matcher.group())
                            : Matcher.quoteReplacement(replacement.toString())
            );
        }

        matcher.appendTail(result);
        return result.toString();
    }

    private static ParsedLines collectConstants(List<SourceLine> lines) {
        var consts = new HashMap<String, Integer>();
        var instructions = new ArrayList<SourceLine>();

        for (var line : lines) {
            var content = line.content.strip();

            if (!content.startsWith(".define")) {
                instructions.add(line);
                continue;
            }

            var parts = content.substring(".define".length())
                    .strip()
                    .split("\\s+", 2);

            if (parts.length != 2) {
                throw new AssemblyException(
                        line.number(),
                        line.original(),
                        new InvalidInstructionException("Invalid constant definition")
                );
            }

            var name = parts[0].toLowerCase(Locale.ROOT);
            int value;
            try {
                value = Integer.decode(parts[1]);
            } catch (NumberFormatException e) {
                throw new AssemblyException(
                        line.number(),
                        line.original(),
                        new InvalidInstructionException("Non-numeric constant value: " + parts[1])
                );
            }

            if (consts.putIfAbsent(name, value) != null) {
                throw new AssemblyException(
                        line.number(),
                        line.original(),
                        new InvalidInstructionException("Duplicate constant: " + name)
                );
            }
        }
        return new ParsedLines(instructions, consts);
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
            var content = original.replaceFirst(";.*$", "").strip();
            sources.add(new SourceLine(i + 1, original, content));
        }
        return sources;
    }

    private static InvalidInstructionException invalidFormat(String details) {
        return new InvalidInstructionException("Invalid instruction format: " + details);
    }

    private record ParsedLines(
            List<SourceLine> lines,
            Map<String, Integer> references
    ) {
    }

    private record SourceLine(
            int number,
            String original,
            String content
    ) {
    }
}
