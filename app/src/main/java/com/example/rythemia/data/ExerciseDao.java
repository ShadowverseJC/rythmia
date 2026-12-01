package com.example.rythemia.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Transaction;

import java.util.List;

@Dao
public interface ExerciseDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertCategory(ExerciseCategoryEntity category);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertExercise(ExerciseEntity exercise);

    @Query("SELECT * FROM exercise_categories ORDER BY orderIndex ASC")
    List<ExerciseCategoryEntity> getCategories();

    @Transaction
    @Query("SELECT * FROM exercise_categories ORDER BY orderIndex ASC")
    List<ExerciseCategoryWithExercises> getCategoriesWithExercises();

    @Query("SELECT * FROM exercises WHERE categoryId = :categoryId ORDER BY orderIndex ASC")
    List<ExerciseEntity> getExercisesForCategory(String categoryId);

    @Query("SELECT * FROM exercises WHERE id = :exerciseId")
    ExerciseEntity getExercise(String exerciseId);
}
