package com.example.rythemia;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.example.rythemia.data.AppDatabase;
import com.example.rythemia.data.Background;
import com.example.rythemia.data.TabConverters;
import com.example.rythemia.databinding.FragmentLiveExerciseBinding;
import com.example.rythemia.practice.Lessons;
import com.example.rythemia.practice.RunResult;
import com.example.rythemia.practice.TabMeasure;

import java.util.List;

public class LiveExerciseFragment extends Fragment {

    private FragmentLiveExerciseBinding binding;
    private String exerciseId = Lessons.SIXTEENTH;
    private int bpm = 120;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable animationRunnable;
    private float elapsedTime = 0f;
    private float totalDuration = 6f;
    private boolean finished = false;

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
        long startTime = System.currentTimeMillis();
        animationRunnable = new Runnable() {
            @Override
            public void run() {
                if (finished || binding == null) return;
                long now = System.currentTimeMillis();
                elapsedTime = (now - startTime) / 1000f;
                binding.liveStaffView.setProgress(elapsedTime);

                if (elapsedTime >= totalDuration && !finished) {
                    finished = true;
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

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (animationRunnable != null) {
            handler.removeCallbacks(animationRunnable);
        }
        binding = null;
    }
}
