package com.antoniskalou.chip8.vm.cpu;

import org.jspecify.annotations.Nullable;

/**
 * Encapsulates the logic for the Chip8 drawing "quirk". Forbids drawing unless
 * a display refresh is requested.
 */
final class DisplayWait {
    private boolean drawPermit;
    private @Nullable Instruction pendingDraw;

    /**
     * Called once per display refresh, allows the next draw call to proceed.
     */
    public void displayRefresh() {
        drawPermit = true;
    }

    /**
     * Attempts to acquire permission to draw. If a draw is permitted, the state
     * is reset and the next called must wait.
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

    /**
     * Add an instruction as waiting for the next draw. It will be fetched when
     * drawing can be resumed.
     *
     * @param inst the instruction waiting to draw.
     */
    public void waitFor(Instruction inst) {
        pendingDraw = inst;
    }

    /**
     * Attempt to resume drawing, returning {@code null} if no draw is pending
     * or not permitted.
     *
     * @return the instruction to resume with, otherwise {@code null}.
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
     * {@return true if there is a pending draw}
     */
    public boolean isWaiting() {
        return pendingDraw != null;
    }
}
