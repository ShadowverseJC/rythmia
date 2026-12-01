package com.example.rythemia.practice;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import com.example.rythemia.data.AppDatabase;
import com.example.rythemia.data.ExerciseCategoryWithExercises;
import com.example.rythemia.data.User;

import java.util.List;

public final class DashboardData {

    @NonNull public final User user;
    @NonNull public final Progress progress;
    @NonNull public final List<ExerciseCategoryWithExercises> categoriesWithExercises;

    public DashboardData(@NonNull User user, @NonNull Progress progress,
                         @NonNull List<ExerciseCategoryWithExercises> categoriesWithExercises) {
        this.user = user;
        this.progress = progress;
        this.categoriesWithExercises = categoriesWithExercises;
    }

    @WorkerThread
    @Nullable
    public static DashboardData load(@NonNull AppDatabase db, long userId) {
        User user = db.users().findById(userId);
        if (user == null) {
            return null;
        }
        Progress progress = new Progress(db.attempts().forUser(userId));
        List<ExerciseCategoryWithExercises> categoriesWithExercises = db.exercises().getCategoriesWithExercises();
        return new DashboardData(user, progress, categoriesWithExercises);
    }
}
