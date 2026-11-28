package com.example.rythemia.data;

import androidx.room.Embedded;
import androidx.room.Relation;

import java.util.List;

public class ExerciseCategoryWithExercises {
    @Embedded
    public ExerciseCategoryEntity category;

    @Relation(
            parentColumn = "id",
            entityColumn = "categoryId"
    )
    public List<ExerciseEntity> exercises;
}
