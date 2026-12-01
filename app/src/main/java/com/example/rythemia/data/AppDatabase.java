package com.example.rythemia.data;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.TypeConverters;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.example.rythemia.practice.RhythmEvent;
import com.example.rythemia.practice.TabMeasure;

import java.util.ArrayList;
import java.util.List;

/**
 * The app's on-device database. Room refuses queries on the main thread, so all calls go
 * through {@link Background}. A schema change needs a version bump and a migration; the
 * exported schemas in app/schemas show what each version looked like.
 */
@Database(entities = {User.class, Attempt.class, ExerciseCategoryEntity.class, ExerciseEntity.class}, version = 2)
@TypeConverters({TabConverters.class})
public abstract class AppDatabase extends RoomDatabase {

    private static final String NAME = "rhythmia.db";
    private static volatile AppDatabase instance;

    public abstract UserDao users();

    public abstract AttemptDao attempts();

    public abstract ExerciseDao exercises();

    public static AppDatabase get(@NonNull Context context) {
        AppDatabase db = instance;
        if (db == null) {
            synchronized (AppDatabase.class) {
                db = instance;
                if (db == null) {
                    db = Room.databaseBuilder(context.getApplicationContext(),
                            AppDatabase.class, NAME)
                            .addCallback(sCallback)
                            .fallbackToDestructiveMigration()
                            .build();
                    instance = db;
                }
            }
        }
        return db;
    }

    private static String createSampleTabs(int notesPerMeasure) {
        List<TabMeasure> measures = new ArrayList<>();
        for (int bar = 0; bar < 8; bar++) {
            List<RhythmEvent> events = new ArrayList<>();
            for (int i = 0; i < notesPerMeasure; i++) {
                events.add(new RhythmEvent(6, 0));
            }
            measures.add(new TabMeasure(events));
        }
        return TabConverters.fromTabMeasures(measures);
    }

    private static final Callback sCallback = new Callback() {
        @Override
        public void onCreate(@NonNull SupportSQLiteDatabase db) {
            super.onCreate(db);
        }

        @Override
        public void onOpen(@NonNull SupportSQLiteDatabase db) {
            super.onOpen(db);
            Background.run(() -> {
                if (instance != null) {
                    ExerciseDao dao = instance.exercises();
                    List<ExerciseCategoryEntity> cats = dao.getCategories();
                    if (cats == null || cats.isEmpty()) {
                        // Categories
                        ExerciseCategoryEntity beginner = new ExerciseCategoryEntity();
                        beginner.id = "beginner";
                        beginner.title = "Beginner Rhythm";
                        beginner.orderIndex = 0;
                        dao.insertCategory(beginner);

                        ExerciseCategoryEntity intermediate = new ExerciseCategoryEntity();
                        intermediate.id = "intermediate";
                        intermediate.title = "Intermediate Rhythm";
                        intermediate.orderIndex = 1;
                        dao.insertCategory(intermediate);

                        ExerciseCategoryEntity advanced = new ExerciseCategoryEntity();
                        advanced.id = "advanced";
                        advanced.title = "Advanced Rhythm";
                        advanced.orderIndex = 2;
                        dao.insertCategory(advanced);

                        // Exercises (8 bars each)
                        ExerciseEntity q = new ExerciseEntity();
                        q.id = "beginner_quarter";
                        q.categoryId = "beginner";
                        q.title = "Quarter Notes";
                        q.description = "One steady note on every beat";
                        q.tags = "Downstrokes, Steady Rhythm";
                        q.timeSignature = "4/4";
                        q.tuning = "EADGBE";
                        q.tabsJson = createSampleTabs(4);
                        q.orderIndex = 0;
                        dao.insertExercise(q);

                        ExerciseEntity e = new ExerciseEntity();
                        e.id = "beginner_eighth";
                        e.categoryId = "beginner";
                        e.title = "Eighth Notes";
                        e.description = "Even pairs of 2 notes per beat";
                        e.tags = "Alternate Picking, Steady Rhythm";
                        e.timeSignature = "4/4";
                        e.tuning = "EADGBE";
                        e.tabsJson = createSampleTabs(8);
                        e.orderIndex = 1;
                        dao.insertExercise(e);

                        ExerciseEntity s = new ExerciseEntity();
                        s.id = "beginner_sixteenth";
                        s.categoryId = "beginner";
                        s.title = "Sixteenth Notes";
                        s.description = "Continuous bars of 4 notes per beat";
                        s.tags = "Alternate Picking, Speed";
                        s.timeSignature = "4/4";
                        s.tuning = "EADGBE";
                        s.tabsJson = createSampleTabs(16);
                        s.orderIndex = 2;
                        dao.insertExercise(s);
                    }
                }
                return null;
            }, (result, error) -> {
                if (error != null) {
                    Log.e("AppDatabase", "Failed to seed database on open", error);
                }
            });
        }
    };
}
