package com.example.rythemia;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.rythemia.data.ExerciseEntity;
import com.example.rythemia.databinding.ViewLessonDetailsBinding;
import com.example.rythemia.databinding.ViewLessonRowBinding;
import com.example.rythemia.practice.Progress;

import java.util.List;
import java.util.Objects;

public class ExerciseAdapter extends RecyclerView.Adapter<ExerciseAdapter.ExerciseViewHolder> {

    public interface OnExerciseClickListener {
        void onExerciseClick(String exerciseId);
    }

    private final List<ExerciseEntity> exercises;
    private final Progress progress;
    private final OnExerciseClickListener listener;

    public ExerciseAdapter(List<ExerciseEntity> exercises, Progress progress, OnExerciseClickListener listener) {
        this.exercises = exercises;
        this.progress = progress;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ExerciseViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ViewLessonRowBinding binding = ViewLessonRowBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ExerciseViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ExerciseViewHolder holder, int position) {
        ExerciseEntity exercise = exercises.get(position);
        ViewLessonRowBinding binding = holder.binding;

        binding.name.setText(exercise.title);
        Progress.Tier best = progress.best(exercise.id);
        binding.tierStar.setVisibility(best.icon != 0 ? View.VISIBLE : View.GONE);
        if (best.icon != 0) {
            binding.tierStar.setImageResource(best.icon);
        }
        binding.tierLabel.setText(best.label);

        ViewLessonDetailsBinding details = binding.details;
        if (details != null) {
            details.technique.setText(exercise.tags);
            details.summary.setText(exercise.description);

            details.playButton.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onExerciseClick(exercise.id);
                }
            });

            binding.header.setOnClickListener(v -> {
                boolean expanded = details.getRoot().getVisibility() == View.VISIBLE;
                setExpanded(binding, !expanded);
            });
        } else {
            binding.header.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onExerciseClick(exercise.id);
                }
            });
        }
    }

    private static void setExpanded(ViewLessonRowBinding binding, boolean expanded) {
        Objects.requireNonNull(binding.details).getRoot()
                .setVisibility(expanded ? View.VISIBLE : View.GONE);
        Objects.requireNonNull(binding.chevron).animate().rotation(expanded ? 180f : 0f)
                .setDuration(150);
        binding.getRoot().setBackgroundResource(
                expanded ? R.drawable.bg_raised_row_active : R.drawable.bg_raised_row);
    }

    @Override
    public int getItemCount() {
        return exercises != null ? exercises.size() : 0;
    }

    static class ExerciseViewHolder extends RecyclerView.ViewHolder {
        final ViewLessonRowBinding binding;

        ExerciseViewHolder(@NonNull ViewLessonRowBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
