package com.example.rythemia.audio;

import androidx.annotation.NonNull;

import java.util.Arrays;

/**
 * Finds pick strokes in microphone audio by watching for sudden jumps in frequency content
 * ("flux"). A ringing string changes little, so a new stroke stands out even while it rings.
 */
public final class OnsetDetector {

    public static final int HOP_SIZE = 256;
    public static final int WINDOW_SIZE = 1024;

    // Tuning values: starting guesses, to adjust on a real phone
    /** Ignore strokes closer than this to the last one. */
    private static final float MIN_GAP_MS = 40f;
    /** How far back the threshold looks. */
    private static final float HISTORY_MS = 150f;
    /** A stroke must beat the recent median flux times this, plus the offset. */
    private static final float THRESHOLD_MULTIPLIER = 1.5f;
    private static final float THRESHOLD_OFFSET = 0.05f;
    /** Higher makes quiet sounds count for more. */
    private static final float COMPRESSION = 1000f;
    /** Quietest level that can count as a stroke (about -46 dB). */
    private static final float MIN_LEVEL = 0.005f;

    /** Frequency bands up to half the sample rate. */
    private static final int BANDS = WINDOW_SIZE / 2 + 1;
    /** Scales the FFT output so a tone of amplitude A reads as A. */
    private static final float SCALE = 4f / WINDOW_SIZE;

    private final Fft fft = new Fft(WINDOW_SIZE);
    /** The last WINDOW_SIZE samples, oldest first. */
    private final float[] window = new float[WINDOW_SIZE];
    /** Fades the window's edges before the FFT. */
    private final float[] taper = new float[WINDOW_SIZE];
    private final float[] re = new float[WINDOW_SIZE];
    private final float[] im = new float[WINDOW_SIZE];
    /** Band strengths from the previous window. */
    private final float[] previousBands = new float[BANDS];
    /** Recent flux values, for the threshold. */
    private final float[] history;
    private final float[] sorted;
    private final int minGapHops;

    /** Calls to process() since the last reset. */
    private long hops;
    private int historyCount;
    private int historyNext;
    /** The previous call, reported as a stroke if it was a peak. */
    private float candidateFlux;
    private float candidateThreshold;
    private boolean candidateLoudEnough;
    /** Flux of the call before the candidate. */
    private float fluxBefore;
    private long lastOnsetHop;
    private float lastStrength;

    /** @param sampleRate samples per second */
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

    /** Clears everything for a new take. */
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

        // Flux: the average rise in strength across bands (drops are ignored)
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

        // The previous call is a stroke if it peaked above the threshold, was loud enough,
        // and isn't too close to the last stroke
        long found = -1;
        long candidateHop = hops - 1;
        if (candidateLoudEnough
                && candidateFlux > candidateThreshold
                && candidateFlux > fluxBefore
                && candidateFlux >= flux
                && candidateHop - lastOnsetHop >= minGapHops) {
            lastOnsetHop = candidateHop;
            lastStrength = candidateFlux;
            // Peaks line up with the window's middle; calibration removes any fixed offset later
            found = (candidateHop + 1) * HOP_SIZE - WINDOW_SIZE / 2;
        }

        // This call becomes the next candidate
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

    /** Flux of the last stroke: how big the jump was. */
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
