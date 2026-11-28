package com.example.rythemia.practice;

import androidx.annotation.NonNull;

public class TabNote {
    public int string;
    public int fret;
    @NonNull
    public Technique technique = Technique.NONE;

    public TabNote(int string, int fret, @NonNull Technique technique) {
        this.string = string;
        this.fret = fret;
        this.technique = technique;
    }

    public TabNote(int string, int fret) {
        this.string = string;
        this.fret = fret;
        this.technique = Technique.NONE;
    }
}
