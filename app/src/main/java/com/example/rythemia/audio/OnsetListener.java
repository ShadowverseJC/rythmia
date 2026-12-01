package com.example.rythemia.audio;

/** Hears about each pick stroke the microphone picks up. */
public interface OnsetListener {

    /**
     * Called on the main thread for each stroke.
     *
     * timeNanos when the stroke was played, on the {@link System#nanoTime()} clock
     * strength  how sharp the attack was; larger is stronger, useful for tuning
     */
    void onOnset(long timeNanos, float strength);
}
