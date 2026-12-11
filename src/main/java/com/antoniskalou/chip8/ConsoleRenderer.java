package com.antoniskalou.chip8;

import java.io.PrintStream;

public class ConsoleRenderer {
    private static final String CLEAR_SCREEN = "\033[H\033[2J";
    // move cursor to top left
    private static final String CONSOLE_HOME = "\033[H";

    public final boolean isClassicMode;
    private final PrintStream stream;

    private final StringBuilder sb =
            new StringBuilder(Screen.SIZE + Screen.HEIGHT);

    public ConsoleRenderer(PrintStream stream, boolean isClassicMode) {
        this.stream = stream;
        this.isClassicMode = isClassicMode;
    }

    public void clear() {
        stream.println(CLEAR_SCREEN);
        stream.flush();
    }

    public void render(Screen screen) {
        sb.setLength(0);

        var buffer = screen.buffer();
        char sprite = isClassicMode ? '#' : '█';
        for (int i = 0; i < buffer.length; i++) {
            sb.append(buffer[i] ? sprite : ' ');

            // move to next row if width reached
            if (i % Screen.WIDTH == Screen.WIDTH - 1) {
                sb.append('\n');
            }
        }

        stream.print(CONSOLE_HOME);
        stream.print(sb);
        stream.flush();
    }
}
