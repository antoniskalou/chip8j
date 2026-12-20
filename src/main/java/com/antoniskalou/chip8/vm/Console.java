package com.antoniskalou.chip8.vm;

import org.jline.terminal.Attributes;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;
import org.jline.utils.NonBlockingReader;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/**
 * Terminal rendering and input handling.
 */
final class Console implements AutoCloseable {
    private static final String CLEAR_SCREEN = "\033[H\033[2J";
    // move cursor to top left
    private static final String CONSOLE_HOME = "\033[H";

    /**
     * {@code true} if the renderer will only use plain ASCII, {@code false} for
     * fancier rendering.
     */
    public final boolean asciiOnly;

    private final Terminal terminal;
    private final Attributes originalAttributes;
    private final StringBuilder inputBuffer = new StringBuilder();

    private final char[] outputBuffer = new char[Screen.SIZE + Screen.HEIGHT];

    /**
     * Creates a new {@link Console}.
     *
     * @param asciiOnly {@code true} if the render should only use plain ASCII.
     * @throws IOException           if a system terminal can not be accessed.
     * @throws IllegalStateException if the terminal does not support the
     *                               Kitty keyboard protocol.
     */
    public Console(boolean asciiOnly) throws IOException {
        this.asciiOnly = asciiOnly;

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

    /**
     * Clear everything on the screen and return the cursor to the top left.
     */
    public void clear() {
        terminal.writer().println(CLEAR_SCREEN);
        terminal.flush();
    }

    /**
     * Render the screen.
     * <p>
     * This is done using terminal-based rendering, so we overwrite what we had written
     * before on each call.
     *
     * @param screen the screen to render.
     */
    public void render(Screen screen) {
        final char sprite = asciiOnly ? '#' : '█';

        int pos = 0;
        for (int i = 0; i < screen.size(); i++) {
            outputBuffer[pos++] = screen.pixelAt(i) ? sprite : ' ';

            // move to next row if width reached
            if (i % Screen.WIDTH == Screen.WIDTH - 1) {
                outputBuffer[pos++] = '\n';
            }
        }

        terminal.writer().print(CONSOLE_HOME);
        terminal.writer().write(outputBuffer, 0, pos);
        terminal.writer().print("\nPress ESC to quit");
        terminal.flush();
    }

    /**
     * Return all input events since the last call.
     *
     * @return a list of key events.
     * @throws IOException if the terminal can not be read.
     */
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

    private @Nullable KeyEvent parseKittySequence(String sequence) {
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

    /**
     * Release the terminal and reset it back to how it was before it was acquired.
     *
     * @throws IOException if the terminal can not be closed.
     */
    @Override
    public void close() throws IOException {
        terminal.resetKittyKeyboardMode();
        terminal.setAttributes(originalAttributes);
        terminal.writer().print(CLEAR_SCREEN);
        terminal.flush();
        terminal.close();
    }

    /**
     * An event triggered during a user keyboard action.
     *
     * @param keyCode the code of the key, as defined by kitty.
     * @param action  the {@link Action} that was performed.
     */
    public record KeyEvent(int keyCode, Action action) {
        /**
         * {@return true if the key is considered pressed}
         */
        public boolean isPressed() {
            return action != Action.RELEASE;
        }

        /**
         * A user key action.
         */
        public enum Action {
            /**
             * A key was pressed
             */
            PRESS,
            /**
             * A key is being held down.
             */
            REPEAT,
            /**
             * A key was just released.
             */
            RELEASE
        }
    }
}
