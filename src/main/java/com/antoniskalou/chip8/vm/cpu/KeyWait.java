package com.antoniskalou.chip8.vm.cpu;

import java.util.function.IntConsumer;

/**
 * Manages a pending key wait operation.
 * <p>
 * A key wait follows a two-step lifecycle:
 * <ol>
 *     <li>Wait for a key press. When a key is pressed, its key code is captured
 *     and passed to the registered callback.</li>
 *     <li>Wait for the captured key to be released. Once that key is released,
 *     the wait operation completes and the instance returns to its idle state.</li>
 * </ol>
 * <p>
 * While waiting for a key release, additional key presses and release events
 * for other keys are ignored.
 * <p>
 * Starting a new wait operation replaces any existing one.
 */
final class KeyWait {
    private static final IntConsumer NOOP = (_) -> {
        // do nothing
    };

    private State state = State.IDLE;
    private int key = -1;
    private IntConsumer onKeyPressed = NOOP;

    /**
     * Starts a new key wait operation.
     * <p>
     * The supplied callback is invoked once when the next key press is
     * received. The wait operation remains active until that same key is
     * released.
     * <p>
     * Any previously pending wait operation is replaced.
     *
     * @param onKeyPressed callback invoked with the key code of the first
     *                     key pressed while waiting.
     */
    public void start(IntConsumer onKeyPressed) {
        this.onKeyPressed = onKeyPressed;
        state = State.WAITING_FOR_PRESS;
    }

    /**
     * Checks whether a key wait operation is currently active.
     * <p>
     * This returns {@code true} both while waiting for a key press and while
     * waiting for the captured key to be released.
     *
     * @return {@code true} if a key wait operation is active;
     * {@code false} otherwise.
     */
    public boolean isWaiting() {
        return state != State.IDLE;
    }

    /**
     * Process a key press or release event.
     * <p>
     * When waiting for a key press, the first pressed key is captured and
     * its key code is passed to the registered callback. The instance then
     * waits for that specific key to be released.
     * <p>
     * When waiting for a release, only a release event matching the captured
     * key completes the operation. All other events are ignored.
     * <p>
     * Events received while idle are ignored.
     *
     * @param key     key code identifying the key that generated the event.
     * @param pressed {@code true} if the key was pressed, {@code false} if
     *                the key was released.
     */
    public void onKeyEvent(int key, boolean pressed) {
        if (state == State.WAITING_FOR_PRESS && pressed) {
            this.key = key;
            state = State.WAITING_FOR_RELEASE;
            onKeyPressed.accept(key);
            return;
        }

        if (state == State.WAITING_FOR_RELEASE && this.key == key && !pressed) {
            state = State.IDLE;
            this.key = -1;
            onKeyPressed = NOOP;
        }
    }

    private enum State {
        IDLE,
        WAITING_FOR_PRESS,
        WAITING_FOR_RELEASE,
    }
}
