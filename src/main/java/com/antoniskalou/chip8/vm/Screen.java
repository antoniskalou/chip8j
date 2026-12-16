package com.antoniskalou.chip8.vm;

import java.util.Arrays;

public final class Screen {
    public static final int WIDTH = 64;
    public static final int HEIGHT = 32;
    // screen always has 64x32, it can be upscaled by the renderer
    public static final int SIZE = WIDTH * HEIGHT;

    private final boolean[] buffer = new boolean[SIZE];

    public void clear() {
        Arrays.fill(buffer, false);
    }

    public int size() {
        return buffer.length;
    }

    public boolean pixelAt(int index) {
        assert (index >= 0 && index < buffer.length);
        return buffer[index];
    }

    public boolean pixelAt(int x, int y) {
        var index = x + WIDTH * y;
        return pixelAt(index);
    }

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
