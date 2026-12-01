package com.example.rythemia.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "exercise_categories")
public class ExerciseCategoryEntity {
    @PrimaryKey
    @NonNull
    public String id = "";

    @NonNull
    public String title = "";

    public int orderIndex;
}
