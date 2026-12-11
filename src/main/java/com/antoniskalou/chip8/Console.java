package com.antoniskalou.chip8;

import org.jline.terminal.Attributes;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;

import java.io.IOException;

public class Console implements AutoCloseable {
    private static final String CLEAR_SCREEN = "\033[H\033[2J";
    // move cursor to top left
    private static final String CONSOLE_HOME = "\033[H";

    public final boolean isClassicMode;
    private final Terminal terminal;
    private final Attributes originalAttributes;

    private final StringBuilder sb =
            new StringBuilder(Screen.SIZE + Screen.HEIGHT);

    public Console(boolean isClassicMode) throws IOException {
        this.isClassicMode = isClassicMode;
        this.terminal = TerminalBuilder.builder()
                .system(true)
                .build();
        this.originalAttributes = terminal.enterRawMode();
    }

    public void clear() {
        terminal.writer().println(CLEAR_SCREEN);
        terminal.flush();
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

        terminal.writer().print(CONSOLE_HOME);
        terminal.writer().print(sb);
        terminal.flush();
    }

    public int readKey() throws IOException {
        if (terminal.reader().ready()) {
            return terminal.reader().read();
        }

        return -1;
    }

    @Override
    public void close() throws IOException {
        terminal.setAttributes(originalAttributes);
        terminal.writer().print(CLEAR_SCREEN);
        terminal.flush();
        terminal.close();
    }
}
