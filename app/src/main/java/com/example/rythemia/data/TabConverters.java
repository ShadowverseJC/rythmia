package com.example.rythemia.data;

import androidx.room.TypeConverter;

import com.example.rythemia.practice.RhythmEvent;
import com.example.rythemia.practice.TabMeasure;
import com.example.rythemia.practice.TabNote;
import com.example.rythemia.practice.Technique;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class TabConverters {

    @TypeConverter
    public static String fromTabMeasures(List<TabMeasure> measures) {
        if (measures == null) return "[]";
        JSONArray measuresArray = new JSONArray();
        try {
            for (TabMeasure measure : measures) {
                JSONObject measureObj = new JSONObject();
                JSONArray eventsArray = new JSONArray();
                if (measure.events != null) {
                    for (RhythmEvent event : measure.events) {
                        JSONObject eventObj = new JSONObject();
                        eventObj.put("type", event.type.name());
                        JSONArray notesArray = new JSONArray();
                        if (event.notes != null) {
                            for (TabNote note : event.notes) {
                                JSONObject noteObj = new JSONObject();
                                noteObj.put("string", note.string);
                                noteObj.put("fret", note.fret);
                                noteObj.put("technique", note.technique.name());
                                notesArray.put(noteObj);
                            }
                        }
                        eventObj.put("notes", notesArray);
                        eventsArray.put(eventObj);
                    }
                }
                measureObj.put("events", eventsArray);
                measuresArray.put(measureObj);
            }
        } catch (JSONException e) {
            e.printStackTrace();
        }
        return measuresArray.toString();
    }

    @TypeConverter
    public static List<TabMeasure> toTabMeasures(String json) {
        List<TabMeasure> measures = new ArrayList<>();
        if (json == null || json.isEmpty()) return measures;
        try {
            JSONArray measuresArray = new JSONArray(json);
            for (int i = 0; i < measuresArray.length(); i++) {
                JSONObject measureObj = measuresArray.getJSONObject(i);
                JSONArray eventsArray = measureObj.optJSONArray("events");
                List<RhythmEvent> events = new ArrayList<>();
                if (eventsArray != null) {
                    for (int j = 0; j < eventsArray.length(); j++) {
                        JSONObject eventObj = eventsArray.getJSONObject(j);
                        RhythmEvent.Type type = RhythmEvent.Type.valueOf(eventObj.optString("type", "NOTE"));
                        JSONArray notesArray = eventObj.optJSONArray("notes");
                        List<TabNote> notes = new ArrayList<>();
                        if (notesArray != null) {
                            for (int k = 0; k < notesArray.length(); k++) {
                                JSONObject noteObj = notesArray.getJSONObject(k);
                                int string = noteObj.optInt("string", 5);
                                int fret = noteObj.optInt("fret", 0);
                                Technique tech = Technique.valueOf(noteObj.optString("technique", "NONE"));
                                notes.add(new TabNote(string, fret, tech));
                            }
                        }
                        events.add(new RhythmEvent(type, notes));
                    }
                }
                measures.add(new TabMeasure(events));
            }
        } catch (JSONException e) {
            e.printStackTrace();
        }
        return measures;
    }
}
