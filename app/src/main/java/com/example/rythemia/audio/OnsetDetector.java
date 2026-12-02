package com.example.rythemia.audio;

import androidx.annotation.NonNull;

import java.util.Arrays;

/**
 * Finds pick strokes in the mic audio. Looks for sudden jumps in the frequencies so a new stroke
 * still shows up while the string is ringing.
 */
public final class OnsetDetector {

    public static final int HOP_SIZE = 256;
    public static final int WINDOW_SIZE = 1024;

    // Values to tune
    // Ignore strokes too close to the last one
    private static final float MIN_GAP_MS = 40f;
    // How far back the threshold looks
    private static final float HISTORY_MS = 150f;
    // A stroke has to beat the recent median times this, plus the offset
    private static final float THRESHOLD_MULTIPLIER = 1.5f;
    private static final float THRESHOLD_OFFSET = 0.05f;
    // Higher lets quieter sounds count more
    private static final float COMPRESSION = 1000f;
    // Quietest sound that can count as a stroke (about -46 dB)
    private static final float MIN_LEVEL = 0.005f;

    private static final int BANDS = WINDOW_SIZE / 2 + 1;
    // Scales the FFT output
    private static final float SCALE = 4f / WINDOW_SIZE;

    private final Fft fft = new Fft(WINDOW_SIZE);
    // Last WINDOW_SIZE samples, oldest first
    private final float[] window = new float[WINDOW_SIZE];
    // Fades the edges of the window before the FFT
    private final float[] taper = new float[WINDOW_SIZE];
    private final float[] re = new float[WINDOW_SIZE];
    private final float[] im = new float[WINDOW_SIZE];
    private final float[] previousBands = new float[BANDS];
    // Recent flux values for the threshold
    private final float[] history;
    private final float[] sorted;
    private final int minGapHops;

    private long hops;
    private int historyCount;
    private int historyNext;
    // The previous call, counted as a stroke if it was a peak
    private float candidateFlux;
    private float candidateThreshold;
    private boolean candidateLoudEnough;
    private float fluxBefore;
    private long lastOnsetHop;
    private float lastStrength;

    public OnsetDetector(int sampleRate) {
        if (sampleRate <= 0) {
            throw new IllegalArgumentException("Sample rate must be positive: " + sampleRate);
        }
        float hopMs = HOP_SIZE * 1000f / sampleRate;
        history = new float[Math.max(1, Math.round(HISTORY_MS / hopMs))];
        sorted = new float[history.length];
        minGapHops = (int) Math.ceil(MIN_GAP_MS / hopMs);
        for (int i = 0; i < WINDOW_SIZE; i++) {
            taper[i] = 0.5f * (1f - (float) Math.cos(2 * Math.PI * i / WINDOW_SIZE));
        }
        reset();
    }

    // Clears everything for a new take
    public void reset() {
        Arrays.fill(window, 0f);
        Arrays.fill(previousBands, 0f);
        hops = 0;
        historyCount = 0;
        historyNext = 0;
        candidateFlux = 0f;
        candidateThreshold = Float.MAX_VALUE;
        candidateLoudEnough = false;
        fluxBefore = 0f;
        lastOnsetHop = -minGapHops;
        lastStrength = 0f;
    }

    public long process(@NonNull float[] block) {
        if (block.length != HOP_SIZE) {
            throw new IllegalArgumentException("Expected " + HOP_SIZE + " samples");
        }
        System.arraycopy(window, HOP_SIZE, window, 0, WINDOW_SIZE - HOP_SIZE);
        System.arraycopy(block, 0, window, WINDOW_SIZE - HOP_SIZE, HOP_SIZE);

        float squares = 0f;
        for (int i = 0; i < WINDOW_SIZE; i++) {
            squares += window[i] * window[i];
            re[i] = window[i] * taper[i];
            im[i] = 0f;
        }
        boolean loudEnough = Math.sqrt(squares / WINDOW_SIZE) >= MIN_LEVEL;
        fft.transform(re, im);

        // Flux is how much the bands went up on average, drops don't count
        float flux = 0f;
        for (int k = 0; k < BANDS; k++) {
            float magnitude = (float) Math.sqrt(re[k] * re[k] + im[k] * im[k]) * SCALE;
            float band = (float) Math.log1p(COMPRESSION * magnitude);
            float rise = band - previousBands[k];
            if (rise > 0f) {
                flux += rise;
            }
            previousBands[k] = band;
        }
        flux /= BANDS;

        // Previous call is a stroke if it peaked above the threshold, was loud enough
        // and isn't too close to the last one
        long found = -1;
        long candidateHop = hops - 1;
        if (candidateLoudEnough
                && candidateFlux > candidateThreshold
                && candidateFlux > fluxBefore
                && candidateFlux >= flux
                && candidateHop - lastOnsetHop >= minGapHops) {
            lastOnsetHop = candidateHop;
            lastStrength = candidateFlux;
            // Peak is around the middle of the window
            found = (candidateHop + 1) * HOP_SIZE - WINDOW_SIZE / 2;
        }

        // This call is the next candidate
        fluxBefore = candidateFlux;
        candidateFlux = flux;
        candidateLoudEnough = loudEnough;
        candidateThreshold = historyCount == history.length
                ? median() * THRESHOLD_MULTIPLIER + THRESHOLD_OFFSET
                : Float.MAX_VALUE;
        remember(flux);
        hops++;
        return found;
    }

    // How big the last stroke's jump was
    public float lastStrength() {
        return lastStrength;
    }

    private void remember(float flux) {
        history[historyNext] = flux;
        historyNext = (historyNext + 1) % history.length;
        if (historyCount < history.length) {
            historyCount++;
        }
    }

    private float median() {
        System.arraycopy(history, 0, sorted, 0, historyCount);
        Arrays.sort(sorted, 0, historyCount);
        return sorted[historyCount / 2];
    }
}
