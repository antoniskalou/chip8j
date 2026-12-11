package com.antoniskalou.chip8;

import org.jline.terminal.Attributes;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;
import org.jline.utils.AttributedStringBuilder;
import org.jline.utils.AttributedStyle;
import org.jline.utils.NonBlockingReader;

import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

public class Console implements AutoCloseable {
    private static final String CLEAR_SCREEN = "\033[H\033[2J";
    // move cursor to top left
    private static final String CONSOLE_HOME = "\033[H";

    public final boolean asciiOnly;

    private final Terminal terminal;
    private final Attributes originalAttributes;
    private final StringBuilder inputBuffer = new StringBuilder();
    private final AttributedStringBuilder outputBuffer;

    public Console(boolean asciiOnly) throws IOException {
        this.asciiOnly = asciiOnly;

        outputBuffer = new AttributedStringBuilder(Screen.SIZE + Screen.HEIGHT)
                .style(AttributedStyle.DEFAULT.foregroundRgb(0x00ff00))
                .style(AttributedStyle.DEFAULT.backgroundRgb(0x000000));

        terminal = TerminalBuilder.builder()
                .system(true)
                .build();
        originalAttributes = terminal.enterRawMode();

        boolean supported = terminal.setKittyKeyboardMode(
                EnumSet.of(
                        Terminal.KittyKeyboardMode.ReportEvents,
                        Terminal.KittyKeyboardMode.ReportAllKeys
                )
        );

        if (!supported) {
            terminal.setAttributes(originalAttributes);
            terminal.close();
            throw new IllegalStateException("Terminal does not support Kitty keyboard protocol.");
        }

    }

    public void clear() {
        terminal.writer().println(CLEAR_SCREEN);
        terminal.flush();
    }

    public void render(Screen screen) {
        outputBuffer.setLength(0);

        char sprite = asciiOnly ? '#' : '█';
        for (int i = 0; i < screen.size(); i++) {
            outputBuffer.append(screen.pixelAt(i) ? sprite : ' ');

            // move to next row if width reached
            if (i % Screen.WIDTH == Screen.WIDTH - 1) {
                outputBuffer.append('\n');
            }
        }

        terminal.writer().print(CONSOLE_HOME);
        if (asciiOnly) {
            terminal.writer().print(outputBuffer);
        } else {
            terminal.writer().print(outputBuffer.toAnsi());
        }
        terminal.writer().print("\nPress ESC to quit");
        terminal.flush();
    }

    public List<KeyEvent> readKeys() throws IOException {
        // drain all currently available input
        while (terminal.reader().ready()) {
            int ch = terminal.reader().read();

            if (ch == NonBlockingReader.EOF) {
                break;
            }

            inputBuffer.append((char) ch);
        }

        var events = new ArrayList<KeyEvent>();
        while (true) {
            int start = inputBuffer.indexOf("\033[");

            if (start < 0) {
                boolean trailingEsc = !inputBuffer.isEmpty() &&
                        inputBuffer.charAt(inputBuffer.length() - 1) == '\033';
                inputBuffer.setLength(0);

                if (trailingEsc) {
                    inputBuffer.append('\033');
                }

                break;
            }

            // discard anything before the next CSI sequence
            if (start > 0) {
                inputBuffer.delete(0, start);
            }

            // find the CSI sequence terminator
            int end = -1;
            for (int i = 2; i < inputBuffer.length(); i++) {
                char c = inputBuffer.charAt(i);

                if (c >= 0x40 && c <= 0x7E) {
                    end = i;
                    break;
                }
            }

            if (end < 0) {
                break; // incomplete sequence, need more input
            }

            char terminator = inputBuffer.charAt(end);
            var sequence = inputBuffer.substring(2, end);

            // consume entire CSI sequence
            inputBuffer.delete(0, end + 1);

            // we only care about Kitty keyboard events (CSI ... u)
            if (terminator != 'u') {
                continue;
            }

            var event = parseKittySequence(sequence);
            if (event != null) {
                events.add(event);
            }
        }

        return events;
    }

    private KeyEvent parseKittySequence(String sequence) {
        var fields = sequence.split(";", -1);

        try {
            // first field contains the unicode key code
            int keyCode = Integer.parseInt(
                    fields[0].split(":")[0]
            );

            // default to PRESS
            int eventType = 1;

            if (fields.length > 1) {
                var modifiers = fields[1].split(":");

                if (modifiers.length > 1) {
                    eventType = Integer.parseInt(modifiers[1]);
                }
            }

            var action = switch (eventType) {
                case 1 -> KeyEvent.Action.PRESS;
                case 2 -> KeyEvent.Action.REPEAT;
                case 3 -> KeyEvent.Action.RELEASE;
                default -> null;
            };

            return action == null ? null : new KeyEvent(keyCode, action);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Override
    public void close() throws IOException {
        terminal.resetKittyKeyboardMode();
        terminal.setAttributes(originalAttributes);
        terminal.writer().print(CLEAR_SCREEN);
        terminal.flush();
        terminal.close();
    }

    public record KeyEvent(int keyCode, Action action) {
        public boolean isPressed() {
            return action != Action.RELEASE;
        }

        public enum Action {
            PRESS, REPEAT, RELEASE
        }
    }
}
