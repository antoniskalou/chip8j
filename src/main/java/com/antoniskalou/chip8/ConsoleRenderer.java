package com.antoniskalou.chip8;

import java.io.PrintStream;

public class ConsoleRenderer {
    public final boolean isClassicMode;
    private final PrintStream stream;

    public ConsoleRenderer(PrintStream stream, boolean isClassicMode) {
        this.stream = stream;
        this.isClassicMode = isClassicMode;
    }

    public void clear() {
        stream.println("\033[H\033[2J");
        stream.flush();
    }

    public void render(Screen screen) {
        var buffer = screen.buffer();
        var sb = new StringBuilder();
        for (int i = 0; i < buffer.length; i++) {
            char sprite = isClassicMode ? '#' : '█';
            sb.append(buffer[i] ? sprite : ' ');

            // move to next row if width reached
            if (i % Screen.WIDTH == Screen.WIDTH - 1) {
                sb.append('\n');
            }
        }
        renderConsole(sb.toString());
    }

    private void renderConsole(String string) {
        stream.print("\033[H"); // move cursor to top-left
        stream.println(string);
        stream.flush();
    }
}
