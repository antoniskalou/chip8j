package com.antoniskalou.chip8.vm;

import java.util.Arrays;

/**
 * Represents a 64x32 screen in CHIP-8.
 */
public final class Screen {
    /**
     * The width of the screen, always 64.
     */
    public static final int WIDTH = 64;
    /**
     * The height of the screen, always 32.
     */

    public static final int HEIGHT = 32;
    /**
     * The byte-size of the screen, always 64 * 32.
     */
    public static final int SIZE = WIDTH * HEIGHT;

    private final boolean[] buffer = new boolean[SIZE];

    /**
     * Clear all items from the screen, making it blank.
     */
    public void clear() {
        Arrays.fill(buffer, false);
    }

    /**
     * {@return the byte size of the screen}
     */
    public int size() {
        return buffer.length;
    }

    /**
     * Fetch a pixel from the screen at the given index.
     *
     * @param index the index (in bytes) of the pixel.
     * @return {@code true} if the pixel is being rendered, {@code false} otherwise.
     * @throws IndexOutOfBoundsException if the index is out of bounds.
     */
    public boolean pixelAt(int index) {
        if (index < 0 || index >= buffer.length) {
            throw new IndexOutOfBoundsException(index);
        }
        return buffer[index];
    }

    /**
     * Fetch a pixel from the screen at the given x and y coordinates.
     *
     * @param x the x coordinate.
     * @param y the y coordinate.
     * @return {@code true} if the pixel is being rendered, {@code false} otherwise.
     * @throws IndexOutOfBoundsException if the x and y coordinates are out of bounds.
     */
    public boolean pixelAt(int x, int y) {
        var index = x + WIDTH * y;
        return pixelAt(index);
    }

    /**
     * Draw a pixel to the screen.
     * <p>
     * If a rendered pixel is already being drawn, it will be flipped "off" and will
     * no longer be rendered. The final status is returned as a boolean.
     *
     * @param memory the memory used for rendering.
     * @param i      the value of the I register.
     * @param x      the value of the X register.
     * @param y      the value of the Y register.
     * @param rows   the number of rows to render (starting from I).
     * @return {@code true} if it will be rendered, {@code false} otherwise.
     */
    public boolean draw(Memory memory, int i, int x, int y, int rows) {
        boolean fFlag = false;

        x %= WIDTH;
        y %= HEIGHT;

        for (int yLine = 0; yLine < rows; yLine++) {
            int pixels = memory.readU8(i + yLine);

            for (int xLine = 0; xLine < 8; xLine++) {
                if ((pixels & (0b1000_0000 >> xLine)) == 0) {
                    continue;
                }

                int px = (x + xLine);
                int py = (y + yLine);

                if (px >= WIDTH || py >= HEIGHT) {
                    continue;
                }

                int idx = px + WIDTH * py;

                fFlag |= buffer[idx];
                buffer[idx] ^= true;
            }
        }

        return fFlag;
    }

    @Override
    public String toString() {
        var sb = new StringBuilder();
        sb.append("Screen(").append(buffer.length).append(" bytes)\n");

        for (int i = 0; i < buffer.length; i++) {
            if (i % WIDTH == 0) {
                final int row = (i / 64) + 1;
                sb.append(String.format("%02d: ", row));
            }

            sb.append(String.format("%d ", buffer[i] ? 1 : 0));

            if (i % WIDTH == WIDTH - 1) {
                sb.append("\n");
            }
        }

        return sb.toString();
    }
}
