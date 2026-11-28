package com.example.rythemia;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.rythemia.data.ExerciseCategoryWithExercises;
import com.example.rythemia.data.ExerciseEntity;
import com.example.rythemia.databinding.ItemExerciseCategoryBinding;
import com.example.rythemia.practice.Lessons;
import com.example.rythemia.practice.Progress;

import java.util.List;

public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.CategoryViewHolder> {

    private final List<ExerciseCategoryWithExercises> categories;
    private final Progress progress;
    private final ExerciseAdapter.OnExerciseClickListener listener;

    public CategoryAdapter(List<ExerciseCategoryWithExercises> categories, Progress progress,
                           ExerciseAdapter.OnExerciseClickListener listener) {
        this.categories = categories;
        this.progress = progress;
        this.listener = listener;
    }

    @NonNull
    @Override
    public CategoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemExerciseCategoryBinding binding = ItemExerciseCategoryBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new CategoryViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull CategoryViewHolder holder, int position) {
        ExerciseCategoryWithExercises item = categories.get(position);
        ItemExerciseCategoryBinding binding = holder.binding;

        String levelNum = String.valueOf(position + 1);
        binding.trackHeader.level.setText(levelNum);
        binding.trackHeader.name.setText(item.category.title);

        int catStars = 0;
        if (item.exercises != null) {
            for (ExerciseEntity ex : item.exercises) {
                catStars += progress.best(ex.id).stars();
            }
        }
        int maxStars = (item.exercises != null ? item.exercises.size() : Lessons.LESSONS_PER_TRACK) * Progress.STARS_PER_LESSON;
        int lessonCount = item.exercises != null ? item.exercises.size() : Lessons.LESSONS_PER_TRACK;
        binding.trackHeader.meta.setText(binding.getRoot().getContext().getString(
                R.string.track_meta, lessonCount, catStars, maxStars));

        if (item.exercises != null) {
            ExerciseAdapter adapter = new ExerciseAdapter(item.exercises, progress, listener);
            binding.exercisesRecycler.setLayoutManager(new LinearLayoutManager(binding.getRoot().getContext()));
            binding.exercisesRecycler.setAdapter(adapter);
        }
    }

    @Override
    public int getItemCount() {
        return categories != null ? categories.size() : 0;
    }

    static class CategoryViewHolder extends RecyclerView.ViewHolder {
        final ItemExerciseCategoryBinding binding;

        CategoryViewHolder(@NonNull ItemExerciseCategoryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
