package com.example.rythemia;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.example.rythemia.data.AppDatabase;
import com.example.rythemia.data.Attempt;
import com.example.rythemia.data.Background;
import com.example.rythemia.data.ExerciseCategoryEntity;
import com.example.rythemia.data.ExerciseEntity;
import com.example.rythemia.data.Session;
import com.example.rythemia.data.TabConverters;
import com.example.rythemia.databinding.FragmentScoreReportBinding;
import com.example.rythemia.practice.Progress;
import com.example.rythemia.practice.RunResult;
import com.example.rythemia.practice.TabMeasure;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

/**
 * Reports a finished run and records it as an attempt. Dynamically pulls exercise details,
 * tempo, hits, misses, accuracy, and star tier from the database and the run result.
 */
public class ScoreReportFragment extends Fragment {

    private FragmentScoreReportBinding binding;
    private RunResult run;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        run = RunResult.fromBundle(requireArguments());
        // Saved state means this report was already shown (and the run recorded) before a
        // rotation or process restart
        if (savedInstanceState == null) {
            record(run);
        }
    }

    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater, ViewGroup container,
            Bundle savedInstanceState
    ) {
        binding = FragmentScoreReportBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.bpmCount.setText(String.valueOf(run.bpm));
        binding.hitsValue.setText(String.valueOf(run.hits));
        binding.hitsCount.setText(String.valueOf(run.hits));
        binding.missesCount.setText(String.valueOf(run.misses));

        int totalNotes = run.hits + run.misses;
        binding.hitsTotal.setText(getString(R.string.notes_correct_total_format, totalNotes));

        int accuracy = Progress.accuracy(run.hits, run.misses);
        binding.gradeValue.setText(accuracy + "%");
        binding.progressIndicator.setProgress(accuracy);

        Progress.Tier tier = Progress.Tier.of(run.hits, run.misses);
        if (tier.icon != 0) {
            binding.starIcon.setImageResource(tier.icon);
            binding.starIcon.setVisibility(View.VISIBLE);
        } else {
            binding.starIcon.setVisibility(View.GONE);
        }
        binding.starTitle.setText(tier.label);

        int earnedStars = tier.stars();
        binding.starDescription.setText(getResources().getQuantityString(R.plurals.lesson_stars_earned,
                earnedStars, earnedStars));

        AppDatabase db = AppDatabase.get(requireContext());
        Background.run(() -> {
            ExerciseEntity exercise = db.exercises().getExercise(run.lessonId);
            String categoryTitle = "";
            if (exercise != null) {
                List<ExerciseCategoryEntity> cats = db.exercises().getCategories();
                for (ExerciseCategoryEntity cat : cats) {
                    if (cat.id.equals(exercise.categoryId)) {
                        categoryTitle = cat.title;
                        break;
                    }
                }
            }
            return new ScoreData(exercise, categoryTitle);
        }, (data, error) -> {
            if (binding != null && data != null && data.exercise != null) {
                String headerText = data.categoryTitle + " - " + data.exercise.title;
                binding.exerciseTitleHeader.setText(headerText);
                binding.exerciseTag.setText(data.exercise.tags);
                List<TabMeasure> measures = TabConverters.toTabMeasures(data.exercise.tabsJson);
                binding.tabStaffView.setTabs(measures);
                if (!run.missedNotes.isEmpty()) {
                    binding.tabStaffView.setMissedNotes(run.missedNotes);
                }
            }
        });

        NavController nav = NavHostFragment.findNavController(this);
        binding.appBar.backLabel.setText(R.string.track_beginner);
        binding.appBar.back.setVisibility(View.GONE);
        binding.appBar.avatar.setOnClickListener(v -> nav.navigate(R.id.action_score_to_profile));
        binding.homeButton.setOnClickListener(v -> nav.popBackStack(R.id.dashboardFragment, false));
        binding.retryButton.setOnClickListener(v -> {
            Bundle args = new Bundle();
            args.putString("exercise_id", run.lessonId);
            args.putInt("bpm", run.bpm);
            nav.navigate(R.id.action_score_to_live, args);
        });
    }

    private static final class ScoreData {
        final ExerciseEntity exercise;
        final String categoryTitle;

        ScoreData(ExerciseEntity exercise, String categoryTitle) {
            this.exercise = exercise;
            this.categoryTitle = categoryTitle;
        }
    }

    private void record(RunResult run) {
        Context app = requireContext().getApplicationContext();
        long userId = new Session(app).userId();
        if (userId == Session.NO_USER) {
            return;
        }
        Attempt attempt = new Attempt();
        attempt.userId = userId;
        attempt.lessonId = run.lessonId;
        attempt.bpm = run.bpm;
        attempt.hits = run.hits;
        attempt.misses = run.misses;
        attempt.missedNotes = run.missedNotes;
        attempt.timestamp = System.currentTimeMillis();
        Background.run(() -> AppDatabase.get(app).attempts().insert(attempt), (id, error) -> {
            if (error != null && binding != null) {
                Snackbar.make(binding.getRoot(), R.string.error_save_run, Snackbar.LENGTH_LONG)
                        .show();
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
