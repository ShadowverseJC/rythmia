package com.example.rythemia.audio;

import androidx.annotation.NonNull;

/**
 * Adopted fft algo to fit the project. Takes in the audio and tell you how much of each frequency is in that slice.
 */
public final class Fft {

    private final int size;
    /** Where each sample moves before the passes, so every pass works on neighboring pairs. */
    private final int[] reversed;
    private final float[] cos;
    private final float[] sin;

    public Fft(int size) {
        if (size < 2 || Integer.bitCount(size) != 1) {
            throw new IllegalArgumentException("FFT size must be a power of two: " + size);
        }
        this.size = size;

        int bits = Integer.numberOfTrailingZeros(size);
        reversed = new int[size];
        for (int i = 0; i < size; i++) {
            reversed[i] = Integer.reverse(i) >>> (32 - bits);
        }

        cos = new float[size / 2];
        sin = new float[size / 2];
        for (int i = 0; i < size / 2; i++) {
            double angle = -2 * Math.PI * i / size;
            cos[i] = (float) Math.cos(angle);
            sin[i] = (float) Math.sin(angle);
        }
    }

    public int size() {
        return size;
    }

    /**
     * Transforms in place. On entry {@code re} holds the samples and {@code im} is all zeros; on
     * return they hold the spectrum, where bin {@code k} is the frequency
     * {@code k * sampleRate / size}. Only bins up to {@code size / 2} are meaningful for audio.
     */
    public void transform(@NonNull float[] re, @NonNull float[] im) {
        if (re.length != size || im.length != size) {
            throw new IllegalArgumentException("Expected arrays of length " + size);
        }

        for (int i = 0; i < size; i++) {
            int j = reversed[i];
            if (j > i) {
                swap(re, i, j);
                swap(im, i, j);
            }
        }

        // Combine transforms of length 1 into length 2, 2 into 4, and so on up to the full size
        for (int half = 1; half < size; half *= 2) {
            int step = size / (half * 2);
            for (int start = 0; start < size; start += half * 2) {
                for (int k = 0; k < half; k++) {
                    int a = start + k;
                    int b = a + half;
                    float wr = cos[k * step];
                    float wi = sin[k * step];
                    float tr = wr * re[b] - wi * im[b];
                    float ti = wr * im[b] + wi * re[b];
                    re[b] = re[a] - tr;
                    im[b] = im[a] - ti;
                    re[a] += tr;
                    im[a] += ti;
                }
            }
        }
    }

    private static void swap(float[] values, int i, int j) {
        float temp = values[i];
        values[i] = values[j];
        values[j] = temp;
    }
}
