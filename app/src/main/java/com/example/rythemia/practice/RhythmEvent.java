package com.example.rythemia.practice;

import androidx.annotation.NonNull;

import java.util.Collections;
import java.util.List;

public class RhythmEvent {
    public enum Type {
        NOTE,
        CHORD,
        PAUSE
    }

    @NonNull
    public Type type = Type.NOTE;

    @NonNull
    public List<TabNote> notes = Collections.emptyList();

    public RhythmEvent(@NonNull Type type, @NonNull List<TabNote> notes) {
        this.type = type;
        this.notes = notes;
    }

    public RhythmEvent(int string, int fret) {
        this.type = Type.NOTE;
        this.notes = Collections.singletonList(new TabNote(string, fret));
    }

    public RhythmEvent(int string, int fret, @NonNull Technique technique) {
        this.type = Type.NOTE;
        this.notes = Collections.singletonList(new TabNote(string, fret, technique));
    }
}
