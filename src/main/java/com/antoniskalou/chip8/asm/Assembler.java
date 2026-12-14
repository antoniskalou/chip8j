package com.antoniskalou.chip8.asm;

import com.antoniskalou.chip8.cpu.Instruction;
import com.antoniskalou.chip8.cpu.Operation;

import java.io.ByteArrayOutputStream;
import java.util.Arrays;
import java.util.List;

import static com.antoniskalou.chip8.asm.Operand.immediate;
import static com.antoniskalou.chip8.asm.Operand.register;
import static com.antoniskalou.chip8.cpu.Operation.*;

public class Assembler {
    private Assembler() {
    }

    public static byte[] assemble(String source) {
        var bytes = new ByteArrayOutputStream();

        for (var line : parseLines(source)) {
            var parts = line.split("\\s+");
            if (line.isBlank() || parts.length == 0) {
                continue;
            }

            int opcode = parseInstruction(line).opcode();
            // preserve endianness
            bytes.write((opcode >>> 8) & 0xFF);
            bytes.write(opcode & 0xFF);
        }

        return bytes.toByteArray();
    }

    private static Instruction parseInstruction(String line) {
        var parts = line.toLowerCase().split("\\s+");

        if (parts.length == 0) {
            throw invalidFormat(line);
        }

        var mnemonic = parts[0];
        var operands = Arrays.stream(parts)
                .skip(1)
                .map(Operand::parse)
                .toList();

        return switch (mnemonic) {
            case "cls" -> Instruction.of(CLEAR);
            case "ret" -> Instruction.of(RETURN);
            case "jp" -> parseJp(operands);
            case "call" -> Instruction.nnn(CALL, immediate(operand(operands, 0)));
            case "se" -> parseSe(operands);
            case "sne" -> parseSne(operands);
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

            default -> throw unknownOpcode(line);
        };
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

    private static Instruction parseSe(List<Operand> operands) {
        var x = register(operand(operands, 0));
        var y = operand(operands, 1);

        if (y instanceof Operand.Register) {
            return Instruction.xy(SKIP_IF_VX_VY_EQ, x, register(y));
        }

        return Instruction.xnn(SKIP_IF_EQ, x, immediate(y));
    }

    private static Instruction parseSne(List<Operand> operands) {
        var x = register(operand(operands, 0));
        var y = operand(operands, 1);

        if (y instanceof Operand.Register) {
            return Instruction.xy(SKIP_IF_VX_VY_NE, x, register(y));
        }

        return Instruction.xnn(SKIP_IF_NE, x, immediate(y));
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
            throw invalidFormat("Missing operand, expected %d, got %d"
                    .formatted(index, operands.size()));
        }

        return operands.get(index);
    }

    // todo: use stream
    private static List<String> parseLines(String s) {
        return s.lines()
                .map(line -> line.replaceAll("//.*$", "").trim())
                .toList();
    }

    private static IllegalArgumentException invalidFormat(String s) {
        return new IllegalArgumentException("Invalid format: " + s);
    }

    private static IllegalArgumentException unknownOpcode(String line) {
        return new IllegalArgumentException("Unknown opcode: " + line);
    }
}
