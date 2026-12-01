package com.example.rythemia;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.example.rythemia.data.AppDatabase;
import com.example.rythemia.data.Background;
import com.example.rythemia.data.ExerciseEntity;
import com.example.rythemia.data.Session;
import com.example.rythemia.data.TabConverters;
import com.example.rythemia.databinding.FragmentExerciseIntroBinding;
import com.example.rythemia.practice.Lessons;
import com.example.rythemia.practice.Progress;
import com.example.rythemia.practice.TabMeasure;
import com.example.rythemia.practice.Tempo;

import java.util.List;

public class ExerciseIntroFragment extends Fragment {

    private String exerciseId = Lessons.SIXTEENTH;
    private FragmentExerciseIntroBinding binding;
    private Session session;
    private int bpm;

    /** Asks for the mic, then starts the run either way; the live screen handles a denied mic. */
    private final ActivityResultLauncher<String> askForMic = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> startRun());

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            String id = getArguments().getString("exercise_id");
            if (id != null) {
                exerciseId = id;
            }
        }
    }

    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater, ViewGroup container,
            Bundle savedInstanceState
    ) {
        binding = FragmentExerciseIntroBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        session = new Session(requireContext());
        long userId = session.userId();

        // Tempo starts where this user left it, and is saved as it changes
        bpm = session.lastBpm(userId);
        binding.bpmValue.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        binding.slowerButton.setOnClickListener(v -> changeTempo(-Tempo.STEP));
        binding.fasterButton.setOnClickListener(v -> changeTempo(Tempo.STEP));
        showTempo();

        AppDatabase db = AppDatabase.get(requireContext());
        Background.run(() -> {
            ExerciseEntity exercise = db.exercises().getExercise(exerciseId);
            Progress progress = new Progress(db.attempts().forUser(userId));
            return new ExerciseDetailsData(exercise, progress);
        }, (data, error) -> {
            if (binding != null && data != null) {
                if (data.exercise != null) {
                    showExercise(data.exercise);
                }
                showBest(data.progress);
            }
        });

        NavController nav = NavHostFragment.findNavController(this);
        binding.appBar.backLabel.setText(R.string.track_beginner);
        binding.appBar.back.setOnClickListener(v -> nav.popBackStack());
        binding.appBar.avatar.setOnClickListener(v -> nav.navigate(R.id.action_exercise_to_profile));
        binding.homeButton.setOnClickListener(v -> nav.popBackStack(R.id.dashboardFragment, false));
        
        binding.playButton.setOnClickListener(v -> {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO)
                    == PackageManager.PERMISSION_GRANTED) {
                startRun();
            } else {
                askForMic.launch(Manifest.permission.RECORD_AUDIO);
            }
        });
    }

    private void startRun() {
        Bundle args = new Bundle();
        args.putString("exercise_id", exerciseId);
        args.putInt("bpm", bpm);
        NavHostFragment.findNavController(this).navigate(R.id.action_exercise_to_live, args);
    }

    private static final class ExerciseDetailsData {
        final ExerciseEntity exercise;
        final Progress progress;

        ExerciseDetailsData(ExerciseEntity exercise, Progress progress) {
            this.exercise = exercise;
            this.progress = progress;
        }
    }

    private void showExercise(ExerciseEntity exercise) {
        binding.exerciseTitle.setText(exercise.title);
        binding.exerciseTechnique.setText(exercise.tags);
        binding.exerciseDescription.setText(exercise.description);
        binding.exerciseMeta.setVisibility(View.GONE);
        List<TabMeasure> measures = TabConverters.toTabMeasures(exercise.tabsJson);
        binding.tabStaffView.setTabs(measures);
    }

    private void changeTempo(int delta) {
        bpm = Tempo.clamp(bpm + delta);
        session.setLastBpm(session.userId(), bpm);
        showTempo();
    }

    private void showTempo() {
        binding.bpmValue.setText(String.valueOf(bpm));
        binding.tempoMarking.setText(Tempo.marking(bpm));
        setStepEnabled(binding.slowerButton, bpm > Tempo.MIN);
        setStepEnabled(binding.fasterButton, bpm < Tempo.MAX);
    }

    private static void setStepEnabled(ImageView button, boolean enabled) {
        button.setEnabled(enabled);
        button.setAlpha(enabled ? 1f : 0.4f);
    }

    private void showBest(Progress progress) {
        Progress.Tier best = progress.best(exerciseId);
        binding.bestStar.setVisibility(best.icon != 0 ? View.VISIBLE : View.GONE);
        if (best.icon != 0) {
            binding.bestStar.setImageResource(best.icon);
        }
        binding.bestTier.setText(best.label);
        int topSpeed = progress.topSpeed(exerciseId);
        binding.topSpeed.setText(getString(R.string.top_speed_label, topSpeed > 0
                ? getString(R.string.bpm_format, topSpeed) : getString(R.string.no_value)));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
