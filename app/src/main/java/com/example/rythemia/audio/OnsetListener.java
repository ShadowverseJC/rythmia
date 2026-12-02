package com.example.rythemia.audio;

/** Gets called for each pick stroke the mic hears. */
public interface OnsetListener {

    // Called on the main thread. timeNanos is when it was played (System.nanoTime),
    // strength is how hard the attack was
    void onOnset(long timeNanos, float strength);
}
