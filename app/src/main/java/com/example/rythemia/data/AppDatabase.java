package com.example.rythemia.data;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

/**
 * The app's on-device database. Room refuses queries on the main thread, so all calls go
 * through {@link Background}.
 */
@Database(entities = {User.class, Attempt.class}, version = 1)
public abstract class AppDatabase extends RoomDatabase {

    private static final String NAME = "rhythmia.db";
    private static AppDatabase instance;

    public abstract UserDao users();

    public abstract AttemptDao attempts();

    public static synchronized AppDatabase get(@NonNull Context context) {
        if (instance == null) {
            instance = Room.databaseBuilder(context.getApplicationContext(),
                    AppDatabase.class, NAME).build();
        }
        return instance;
    }
}
