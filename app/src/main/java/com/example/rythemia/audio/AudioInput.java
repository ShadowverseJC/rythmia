package com.example.rythemia.audio;

import android.Manifest;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresPermission;

/**
 * Listens to the mic on a background thread and reports each pick stroke to an
 * {@link OnsetListener} on the main thread. Call start() and stop() from the main thread.
 */
public final class AudioInput {

    /** The one sample rate every Android phone supports. */
    private static final int SAMPLE_RATE = 44100;

    private final Handler main = new Handler(Looper.getMainLooper());
    @Nullable private Thread thread;
    private volatile boolean running;

    /**
     * Starts listening; does nothing if already listening.
     *
     * @throws IllegalStateException if the mic can't be opened, e.g. another app is using it
     */
    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    public void start(@NonNull OnsetListener listener) {
        if (thread != null) {
            return;
        }
        int minBytes = AudioRecord.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT);
        // Room for several blocks, so a slow moment on the thread doesn't lose audio
        int bufferBytes = Math.max(minBytes, OnsetDetector.HOP_SIZE * 2) * 4;
        AudioRecord record = new AudioRecord(MediaRecorder.AudioSource.MIC, SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, bufferBytes);
        if (record.getState() != AudioRecord.STATE_INITIALIZED) {
            record.release();
            throw new IllegalStateException("Couldn't open the microphone");
        }
        record.startRecording();
        if (record.getRecordingState() != AudioRecord.RECORDSTATE_RECORDING) {
            record.release();
            throw new IllegalStateException("Couldn't start recording");
        }
        // Stroke times count samples from here: gaps between strokes are exact, but this
        // starting point can be off by a few tens of ms
        long startNanos = System.nanoTime();

        running = true;
        thread = new Thread(() -> listen(record, listener, startNanos), "AudioInput");
        thread.start();
    }

    /** Stops listening and frees the mic. Strokes not yet delivered are dropped. */
    public void stop() {
        if (thread == null) {
            return;
        }
        running = false;
        try {
            thread.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        thread = null;
        main.removeCallbacksAndMessages(null);
    }

    public boolean isListening() {
        return thread != null;
    }

    /** Runs on the background thread until stop(). */
    private void listen(AudioRecord record, OnsetListener listener, long startNanos) {
        try {
            Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO);
        } catch (RuntimeException e) {
            // Keep going at normal priority if the phone won't allow it
        }
        OnsetDetector detector = new OnsetDetector(SAMPLE_RATE);
        short[] samples = new short[OnsetDetector.HOP_SIZE];
        float[] block = new float[OnsetDetector.HOP_SIZE];
        try {
            while (running && readBlock(record, samples)) {
                for (int i = 0; i < block.length; i++) {
                    block[i] = samples[i] / 32768f;
                }
                long position = detector.process(block);
                if (position >= 0) {
                    long timeNanos = startNanos + position * 1_000_000_000L / SAMPLE_RATE;
                    float strength = detector.lastStrength();
                    main.post(() -> listener.onOnset(timeNanos, strength));
                }
            }
        } finally {
            record.stop();
            record.release();
        }
    }

    /** Fills samples from the mic; false if the mic stopped or failed. */
    private static boolean readBlock(AudioRecord record, short[] samples) {
        int filled = 0;
        while (filled < samples.length) {
            int read = record.read(samples, filled, samples.length - filled);
            if (read <= 0) {
                return false;
            }
            filled += read;
        }
        return true;
    }
}
