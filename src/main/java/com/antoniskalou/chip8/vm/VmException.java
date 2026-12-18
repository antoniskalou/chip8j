package com.antoniskalou.chip8.vm;

import com.antoniskalou.chip8.vm.cpu.Cpu;
import joptsimple.internal.Strings;

public final class VmException extends RuntimeException {
    private final Cpu.State state;

    public VmException(Cpu.State state, Throwable cause) {
        super(formatMessage(state, cause.getMessage()), cause);
        this.state = state;
    }

    private static String formatMessage(Cpu.State state, String cause) {
        var registers = new String[state.v().length];
        for (int i = 0; i < state.v().length; i++) {
            registers[i] = "    V%-2d : %s".formatted(
                    i,
                    formatValue(state.v()[i], 2)
            );
        }

        return """
                %s
                
                last instruction:
                    %s
                
                CPU State:
                    I  : %s
                    PC : %s
                    SP : %s
                    DT : %s
                    ST : %s
                
                Registers:
                %s""".formatted(
                cause,
                state.lastInstruction(),
                formatValue(state.i(), 3),
                formatValue(state.pc(), 3),
                formatValue(state.sp(), 2),
                formatValue(state.dt(), 2),
                formatValue(state.st(), 2),
                Strings.join(registers, Strings.LINE_SEPARATOR)
        );
    }

    private static String formatValue(int value, int hexWidth) {
        return String.format("0x%0" + hexWidth + "X (%d)", value, value);
    }

    public Cpu.State state() {
        return state;
    }
}
