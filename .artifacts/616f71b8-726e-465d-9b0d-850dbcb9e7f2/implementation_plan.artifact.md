# Dynamic Database-Driven Exercises and Dashboard Implementation Plan

This plan outlines the design and implementation of database-driven exercise categories, exercises, tablature structures, and dynamic dashboard population from Room database entities, replacing the hard-coded lesson lists.

## User Review Required

> [!IMPORTANT]
> - Database schema version will be bumped from `1` to `2`. A migration or database recreation strategy will be used.
> - Existing hard-coded lessons (`Lessons.java`) will be converted into Room database entities and seeded upon database creation.

## Proposed Changes

### 1. Data Models & Enums (`com.example.rythemia.practice`)
#### [NEW] [Technique.java](file:///C:/Users/apaxm/AndroidStudioProjects/rythmia/app/src/main/java/com/example/rythemia/practice/Technique.java)
- Enum defining playing techniques: `NONE`, `BEND`, `VIBRATO`, `LEGATO`, `HAMMER_ON`, `PULL_OFF`, `SLIDE`.

#### [NEW] [TabNote.java](file:///C:/Users/apaxm/AndroidStudioProjects/rythmia/app/src/main/java/com/example/rythemia/practice/TabNote.java)
- Data model representing a single note: string number, fret number, and `Technique`.

#### [NEW] [RhythmEvent.java](file:///C:/Users/apaxm/AndroidStudioProjects/rythmia/app/src/main/java/com/example/rythemia/practice/RhythmEvent.java)
- Data model representing a rhythm event in a measure: event type (note, chord, pause), list of `TabNote`s.

#### [NEW] [TabMeasure.java](file:///C:/Users/apaxm/AndroidStudioProjects/rythmia/app/src/main/java/com/example/rythemia/practice/TabMeasure.java)
- Data model representing a single bar/measure of tablature containing multiple `RhythmEvent`s.

### 2. Room Entities & DAOs (`com.example.rythemia.data`)
#### [NEW] [ExerciseCategoryEntity.java](file:///C:/Users/apaxm/AndroidStudioProjects/rythmia/app/src/main/java/com/example/rythemia/data/ExerciseCategoryEntity.java)
- Table `exercise_categories`: category ID, title, order index.

#### [NEW] [ExerciseEntity.java](file:///C:/Users/apaxm/AndroidStudioProjects/rythmia/app/src/main/java/com/example/rythemia/data/ExerciseEntity.java)
- Table `exercises`: exercise ID, category ID, title, description, tags (comma-separated), time signature, tuning, order index.

#### [NEW] [ExerciseCategoryDao.java](file:///C:/Users/apaxm/AndroidStudioProjects/rythmia/app/src/main/java/com/example/rythemia/data/ExerciseCategoryDao.java)
- DAO for querying categories with their exercises.

#### [MODIFY] [AppDatabase.java](file:///C:/Users/apaxm/AndroidStudioProjects/rythmia/app/src/main/java/com/example/rythemia/data/AppDatabase.java)
- Update version to `2`, add new entities, and add a `RoomDatabase.Callback` to seed initial categories and exercises (converting Quarter, Eighth, Sixteenth notes).

### 3. Dashboard & UI Integration
#### [MODIFY] [DashboardFragment.java](file:///C:/Users/apaxm/AndroidStudioProjects/rythmia/app/src/main/java/com/example/rythemia/DashboardFragment.java)
- Load exercise categories and exercises asynchronously from the database instead of using static `Lessons.BEGINNER`.
- Populate tracks, lesson rows, star counts, and summaries dynamically.

## Verification Plan

### Automated Tests
- Build project successfully using Gradle (`gradle_build("app:assembleDebug")`).
- Verify database creation and seeding without migration errors.

### Manual Verification
- Launch app, log in, and verify that the dashboard correctly displays the Beginner track and its exercises (Quarter, Eighth, Sixteenth Notes) loaded dynamically from Room.
