package com.example.rythemia.practice;

import androidx.annotation.NonNull;

import java.util.List;

public class TabMeasure {
    @NonNull
    public List<RhythmEvent> events;

    public TabMeasure(@NonNull List<RhythmEvent> events) {
        this.events = events;
    }
}
