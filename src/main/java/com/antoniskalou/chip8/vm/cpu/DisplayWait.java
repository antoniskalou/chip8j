package com.antoniskalou.chip8.vm.cpu;

import org.jspecify.annotations.Nullable;

/**
 * Encapsulates the logic for the Chip8 drawing "quirk".
 */
final class DisplayWait {
    private boolean drawPermit;
    private @Nullable Instruction pendingDraw;

    /**
     * Called once per display refresh.
     */
    public void displayRefresh() {
        drawPermit = true;
    }

    /**
     * Attempts to acquire permission to draw.
     *
     * @return true if drawing may proceed immediately.
     */
    public boolean tryAcquire() {
        if (!drawPermit) {
            return false;
        }
        drawPermit = false;
        return true;
    }

    public void waitFor(Instruction inst) {
        pendingDraw = inst;
    }

    /**
     * Attempt to resume drawing, returning {@code null} if no draw is pending
     * or not permitted.
     */
    public @Nullable Instruction resume() {
        if (pendingDraw == null || !tryAcquire()) {
            return null;
        }

        var inst = pendingDraw;
        pendingDraw = null;
        return inst;
    }

    /**
     * Returns true if there is a pending draw.
     */
    public boolean isWaiting() {
        return pendingDraw != null;
    }
}
