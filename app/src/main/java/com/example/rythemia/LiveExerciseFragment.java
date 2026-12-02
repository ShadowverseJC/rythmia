package com.example.rythemia;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.example.rythemia.audio.AudioInput;
import com.example.rythemia.data.AppDatabase;
import com.example.rythemia.data.Background;
import com.example.rythemia.data.TabConverters;
import com.example.rythemia.databinding.FragmentLiveExerciseBinding;
import com.example.rythemia.practice.Lessons;
import com.example.rythemia.practice.RunResult;
import com.example.rythemia.practice.TabMeasure;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;
import java.util.Locale;

public class LiveExerciseFragment extends Fragment {

    private static final String TAG = "LiveExercise";
    /** Subtracted from every stroke's time; set it on a phone if strokes read consistently late. */
    private static final float AUDIO_OFFSET_SECONDS = 0f;

    private FragmentLiveExerciseBinding binding;
    private String exerciseId = Lessons.SIXTEENTH;
    private int bpm = 120;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable animationRunnable;
    private float elapsedTime = 0f;
    private float totalDuration = 6f;
    private boolean finished = false;

    private final AudioInput audio = new AudioInput();
    private long startNanos;
    /** For the end-of-run log line: how early or late hits were on average. */
    private float offsetTotal;
    private int offsetCount;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            String id = getArguments().getString("exercise_id");
            if (id != null) exerciseId = id;
            bpm = getArguments().getInt("bpm", 120);
        }
    }

    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater, ViewGroup container,
            Bundle savedInstanceState
    ) {
        binding = FragmentLiveExerciseBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.bpmValue.setText(String.valueOf(bpm));

        NavController nav = NavHostFragment.findNavController(this);
        binding.appBar.backLabel.setText(R.string.track_beginner);
        binding.appBar.back.setVisibility(View.GONE);

        AppDatabase db = AppDatabase.get(requireContext());
        Background.run(() -> db.exercises().getExercise(exerciseId), (exercise, error) -> {
            if (binding != null && exercise != null) {
                binding.exerciseTitle.setText(exercise.title);
                List<TabMeasure> measures = TabConverters.toTabMeasures(exercise.tabsJson);
                binding.liveStaffView.setExerciseData(measures, bpm);
                totalDuration = binding.liveStaffView.getTotalDurationSeconds();
                startExerciseLoop(nav);
            }
        });
    }

    private void startExerciseLoop(NavController nav) {
        if (finished) return; // Coming back from the score screen: don't start the mic again
        startListening();
        startNanos = System.nanoTime();
        animationRunnable = new Runnable() {
            @Override
            public void run() {
                if (finished || binding == null) return;
                elapsedTime = (System.nanoTime() - startNanos) / 1e9f;
                binding.liveStaffView.setProgress(elapsedTime);

                if (elapsedTime >= totalDuration && !finished) {
                    finished = true;
                    audio.stop();
                    if (offsetCount > 0) {
                        Log.d(TAG, String.format(Locale.US, "average offset %+.0f ms over %d hits",
                                offsetTotal / offsetCount * 1000, offsetCount));
                    }
                    int hits = 0;
                    int misses = 0;
                    StringBuilder missedIndices = new StringBuilder();
                    List<LiveStaffView.NotePosition> notes = binding.liveStaffView.getNotePositions();
                    for (int i = 0; i < notes.size(); i++) {
                        LiveStaffView.NotePosition np = notes.get(i);
                        if (np.hit != null && np.hit) {
                            hits++;
                        } else {
                            misses++;
                            if (missedIndices.length() > 0) missedIndices.append(",");
                            missedIndices.append(i);
                        }
                    }
                    if (hits == 0 && misses == 0) {
                        hits = 0;
                        misses = notes.size();
                    }
                    RunResult runResult = new RunResult(exerciseId, bpm, hits, misses, missedIndices.toString());
                    nav.navigate(R.id.action_live_to_score, runResult.toBundle());
                } else {
                    handler.postDelayed(this, 16); // ~60fps
                }
            }
        };
        handler.post(animationRunnable);
    }

    private void startListening() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            showMicOff(R.string.mic_permission_denied);
            return;
        }
        try {
            audio.start(this::onStroke);
        } catch (IllegalStateException e) {
            showMicOff(R.string.mic_unavailable);
        }
    }

    private void onStroke(long timeNanos, float strength) {
        if (binding == null || finished) return;
        float seconds = (timeNanos - startNanos) / 1e9f - AUDIO_OFFSET_SECONDS;
        float offset = binding.liveStaffView.markHit(seconds);
        if (!Float.isNaN(offset)) {
            offsetTotal += offset;
            offsetCount++;
        }
        Log.d(TAG, String.format(Locale.US, "stroke at %.3f s, strength %.2f, %s", seconds, strength,
                Float.isNaN(offset) ? "no note" : String.format(Locale.US, "%+.0f ms", offset * 1000)));
    }

    private void showMicOff(@StringRes int message) {
        Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
    }

    @Override
    public void onStop() {
        super.onStop();
        audio.stop(); // Never listen in the background
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (animationRunnable != null) {
            handler.removeCallbacks(animationRunnable);
        }
        binding = null;
    }
}
