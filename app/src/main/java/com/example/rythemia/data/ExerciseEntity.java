package com.example.rythemia.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "exercises",
        foreignKeys = @ForeignKey(entity = ExerciseCategoryEntity.class, parentColumns = "id",
                childColumns = "categoryId", onDelete = ForeignKey.CASCADE),
        indices = @Index("categoryId"))
public class ExerciseEntity {
    @PrimaryKey
    @NonNull
    public String id = "";

    @NonNull
    public String categoryId = "";

    @NonNull
    public String title = "";

    @NonNull
    public String description = "";

    @NonNull
    public String tags = "";

    @NonNull
    public String timeSignature = "4/4";

    @NonNull
    public String tuning = "EADGBE";

    @NonNull
    public String tabsJson = "[]";

    public int orderIndex;
}
