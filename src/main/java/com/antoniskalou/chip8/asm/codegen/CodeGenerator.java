package com.antoniskalou.chip8.asm.codegen;

import com.antoniskalou.chip8.InvalidInstructionException;
import com.antoniskalou.chip8.asm.AssemblyException;
import com.antoniskalou.chip8.asm.Operand;
import com.antoniskalou.chip8.asm.Statement;
import com.antoniskalou.chip8.asm.resolver.ResolvedProgram;
import com.antoniskalou.chip8.vm.cpu.Instruction;
import com.antoniskalou.chip8.vm.cpu.Operation;

import java.io.ByteArrayOutputStream;
import java.util.List;

import static com.antoniskalou.chip8.asm.Operand.*;
import static com.antoniskalou.chip8.vm.cpu.Operation.*;

/**
 * The final step in the assembly process, emit the bytes that will be used as
 * the ROM for the CHIP-8 program, provided by the {@link com.antoniskalou.chip8.asm.resolver.Resolver}.
 */
public final class CodeGenerator {
    private CodeGenerator() {
    }

    /**
     * Generate the bytes for the given {@link ResolvedProgram}.
     *
     * @param program the resolved program to generate bytes for.
     * @return the finished program.
     * @throws AssemblyException if an invalid instruction was used.
     */
    public static byte[] generate(ResolvedProgram program) {
        var output = new ByteArrayOutputStream();

        for (var line : program.lines()) {
            try {
                switch (line.statement()) {
                    case Statement.Instruction statement -> {
                        var opcode = encodeInstruction(statement).opcode();
                        writeOpcode(output, opcode);
                    }
                    case Statement.Bytes bytes -> {
                        for (var value : bytes.values()) {
                            output.write(immediate8(value));
                        }
                    }
                }
            } catch (InvalidInstructionException | IllegalArgumentException e) {
                throw new AssemblyException(line.source(), e);
            }
        }

        return output.toByteArray();
    }

    private static void writeOpcode(ByteArrayOutputStream output, int opcode) {
        // preserve endianness
        output.write((opcode >>> 8) & 0xFF);
        output.write(opcode & 0xFF);
    }

    private static Instruction encodeInstruction(Statement.Instruction statement) {
        var operands = statement.operands();
        return switch (statement.mnemonic()) {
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
                    immediate8(operand(operands, 2))
            );

            default -> throw new InvalidInstructionException("Unknown instruction: " + statement.mnemonic());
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

        switch (src) {
            case IndirectIndex _ -> {
                return Instruction.x(LOAD, register(dest));
            }
            case Delay _ -> {
                return Instruction.x(READ_DELAY, register(dest));
            }
            case Key _ -> {
                return Instruction.x(WAIT_UNTIL_PRESSED, register(dest));
            }
            default -> {
            }
        }

        switch (dest) {
            case Delay _ -> {
                return Instruction.x(SET_DELAY, register(src));
            }
            case Sound _ -> {
                return Instruction.x(SET_SOUND, register(src));
            }
            case Register _ -> {
                if (src instanceof Register) {
                    return Instruction.xy(SET_VX_TO_VY, register(dest), register(src));
                }
                return Instruction.xnn(SET, register(dest), immediate(src));
            }
            default -> {
            }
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

    private static InvalidInstructionException invalidFormat(String details) {
        return new InvalidInstructionException("Invalid instruction format: " + details);
    }
}
