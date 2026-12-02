package com.example.rythemia;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.example.rythemia.practice.RhythmEvent;
import com.example.rythemia.practice.TabMeasure;
import com.example.rythemia.practice.TabNote;

import java.util.ArrayList;
import java.util.List;

/**
 * A live exercise view with static horizontal string lines (e, B, G, D, A, E from top to bottom),
 * tuning notation placed to the left with clean padding, vertical bar lines with symmetrical start/end padding, bar numbers,
 * a fixed center playhead line, centered note numbers without background fill,
 * upstroke/downstroke pick icons above, and rhythm stems translated downward by 2px below the lowest tab string.
 */
public class LiveStaffView extends View {

    private static final String[] STRING_NAMES = {"e", "B", "G", "D", "A", "E"};
    private static final float STRING_ROW = 16f;
    private static final float LEFT_MARGIN = 36f;

    /** A stroke counts for a note within this share of the gap between notes... */
    private static final float HIT_WINDOW_SHARE = 0.4f;
    /** ...but never more than this many seconds away. */
    private static final float MAX_HIT_WINDOW = 0.08f;
    /** Extra wait before marking a note missed, since strokes reach the app a little late. */
    private static final float MISS_DELAY = 0.1f;

    private final float density;
    private List<TabMeasure> measures = new ArrayList<>();
    private List<NotePosition> notePositions = new ArrayList<>();
    private float currentProgressSeconds = 0f;
    private float totalDurationSeconds = 4f;
    private float currentBpm = 120f;

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint playheadPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Typeface monoBold;
    private final Drawable pickDown;
    private final Drawable pickUp;

    public static class NotePosition {
        public final int measureIndex;
        public final int eventIndex;
        public final int string;
        public final int fret;
        public final float timeSeconds;
        public final boolean isDownstroke;
        /** How far from timeSeconds a stroke can land and still count for this note. */
        public final float windowSeconds;
        public Boolean hit; // null = unpassed, true = hit, false = miss

        public NotePosition(int measureIndex, int eventIndex, int string, int fret, float timeSeconds,
                            boolean isDownstroke, float windowSeconds) {
            this.measureIndex = measureIndex;
            this.eventIndex = eventIndex;
            this.string = string;
            this.fret = fret;
            this.timeSeconds = timeSeconds;
            this.isDownstroke = isDownstroke;
            this.windowSeconds = windowSeconds;
            this.hit = null;
        }
    }

    public LiveStaffView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
        monoBold = font(context, R.font.geist_mono_bold);
        text.setTextAlign(Paint.Align.CENTER);

        playheadPaint.setColor(ContextCompat.getColor(context, R.color.accent_primary));
        playheadPaint.setStrokeWidth(dp(3f));

        barLinePaint.setColor(ContextCompat.getColor(context, R.color.staff_bar));
        barLinePaint.setStrokeWidth(dp(1.5f));

        pickDown = ContextCompat.getDrawable(context, R.drawable.ic_pick_down);
        pickUp = ContextCompat.getDrawable(context, R.drawable.ic_pick_up);
    }

    private static Typeface font(Context context, int id) {
        Typeface tf = ResourcesCompat.getFont(context, id);
        return tf != null ? tf : Typeface.MONOSPACE;
    }

    private float dp(float val) {
        return val * density;
    }

    public void setExerciseData(List<TabMeasure> measures, float bpm) {
        this.measures = measures != null ? measures : new ArrayList<>();
        this.currentBpm = bpm;
        this.notePositions = buildNotePositions(this.measures, bpm);
        if (!this.measures.isEmpty()) {
            float beatDuration = 60f / bpm;
            float measureDuration = 4f * beatDuration;
            this.totalDurationSeconds = 1.5f + this.measures.size() * measureDuration + 2f;
        }
        invalidate();
    }

    public void setProgress(float progressSeconds) {
        this.currentProgressSeconds = progressSeconds;
        for (NotePosition np : notePositions) {
            // Missed once its hit window has passed, with extra time for late strokes
            if (np.hit == null && progressSeconds > np.timeSeconds + np.windowSeconds + MISS_DELAY) {
                np.hit = false;
            }
        }
        invalidate();
    }

    /**
     * Marks the note nearest a stroke as hit, if the stroke is inside that note's hit window.
     *
     * @return how far off the stroke was in seconds (negative is early), or NaN if no note matched
     */
    public float markHit(float strokeSeconds) {
        NotePosition nearest = null;
        float nearestOffset = 0f;
        for (NotePosition np : notePositions) {
            if (Boolean.TRUE.equals(np.hit)) continue;
            float offset = strokeSeconds - np.timeSeconds;
            if (Math.abs(offset) <= np.windowSeconds
                    && (nearest == null || Math.abs(offset) < Math.abs(nearestOffset))) {
                nearest = np;
                nearestOffset = offset;
            }
        }
        if (nearest == null) return Float.NaN;
        nearest.hit = true;
        invalidate();
        return nearestOffset;
    }

    public List<NotePosition> getNotePositions() {
        return notePositions;
    }

    public float getTotalDurationSeconds() {
        return totalDurationSeconds;
    }

    private List<NotePosition> buildNotePositions(List<TabMeasure> measures, float bpm) {
        List<NotePosition> positions = new ArrayList<>();
        if (measures == null || measures.isEmpty()) return positions;

        float beatDuration = 60f / bpm;
        float measureDuration = 4f * beatDuration;
        float startTime = 1.5f;

        for (int m = 0; m < measures.size(); m++) {
            TabMeasure measure = measures.get(m);
            float measureStartTime = startTime + m * measureDuration;
            if (measure.events != null && !measure.events.isEmpty()) {
                int n = measure.events.size();
                float timePerEvent = measureDuration / n;
                float padding = timePerEvent / 2f;
                float window = Math.min(HIT_WINDOW_SHARE * timePerEvent, MAX_HIT_WINDOW);
                int notesPerBeat = n / 4;
                if (notesPerBeat < 1) notesPerBeat = 1;

                for (int e = 0; e < n; e++) {
                    RhythmEvent event = measure.events.get(e);
                    float eventTime = measureStartTime + padding + e * timePerEvent;
                    int sub = e % notesPerBeat;
                    boolean isDownstroke = sub % 2 == 0;

                    if (event.notes != null && !event.notes.isEmpty()) {
                        TabNote note = event.notes.get(0);
                        positions.add(new NotePosition(m, e, note.string, note.fret, eventTime,
                                isDownstroke, window));
                    }
                }
            }
        }
        return positions;
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        float width = getWidth();
        float height = getHeight();
        if (width <= 0 || height <= 0) return;

        float centerX = width / 2f;
        float leftMargin = dp(LEFT_MARGIN);
        float stringsTop = (height - dp(STRING_ROW * 5)) / 2f;

        // Draw string lines (6 strings: e at top, E at bottom)
        for (int s = 0; s < STRING_NAMES.length; s++) {
            float cy = stringsTop + dp(STRING_ROW * s);
            fill.setColor(ContextCompat.getColor(getContext(), R.color.staff_line));
            canvas.drawRect(leftMargin, cy - dp(0.5f), width, cy + dp(0.5f), fill);
            
            // Tuning notation placed to the left with clean padding
            drawText(canvas, STRING_NAMES[s], leftMargin - dp(18), cy, monoBold, R.color.text_primary, dp(12));
        }

        // Draw bar lines and bar numbers with BPM-dependent positioning
        float beatDuration = 60f / currentBpm;
        float measureDuration = 4f * beatDuration;
        float startTime = 1.5f;
        float pixelsPerSecond = dp(160f);

        for (int m = 0; m < measures.size(); m++) {
            float barX = centerX + (startTime + m * measureDuration - currentProgressSeconds) * pixelsPerSecond;
            if (barX >= leftMargin - dp(50) && barX <= width + dp(50)) {
                canvas.drawLine(barX, stringsTop, barX, stringsTop + dp(STRING_ROW * 5), barLinePaint);
                drawText(canvas, String.valueOf(m + 1), barX + dp(8), stringsTop - dp(10), monoBold, R.color.text_subtle, dp(11));
            }
        }
        float endBarX = centerX + (startTime + measures.size() * measureDuration - currentProgressSeconds) * pixelsPerSecond;
        if (endBarX >= leftMargin - dp(50) && endBarX <= width + dp(50)) {
            canvas.drawLine(endBarX, stringsTop, endBarX, stringsTop + dp(STRING_ROW * 5), barLinePaint);
        }

        // Draw fixed center playhead line
        canvas.drawLine(centerX, 0, centerX, height, playheadPaint);

        // Determine notesPerBeat for stems and beams
        int notesPerBeat = 4;
        if (measures != null && !measures.isEmpty()) {
            TabMeasure firstMeasure = measures.get(0);
            int firstBarEvents = firstMeasure != null && firstMeasure.events != null ? firstMeasure.events.size() : 16;
            if (firstBarEvents == 4) notesPerBeat = 1;
            else if (firstBarEvents == 8) notesPerBeat = 2;
            else if (firstBarEvents == 16) notesPerBeat = 4;
        }

        // Draw scrolling notes, centered note numbers, pick icons above, and stems/beams below
        for (int i = 0; i < notePositions.size(); i++) {
            NotePosition np = notePositions.get(i);
            float noteX = centerX + (np.timeSeconds - currentProgressSeconds) * pixelsPerSecond;
            if (noteX > leftMargin - dp(50) && noteX < width + dp(50)) {
                int stringIndex = (np.string >= 1 && np.string <= 6) ? np.string - 1 : 5;
                float stringY = stringsTop + dp(STRING_ROW * stringIndex);
                
                // 1. Draw centered fret number
                drawText(canvas, String.valueOf(np.fret), noteX, stringY, monoBold, R.color.text_primary, dp(14));

                // 2. Draw centered upstroke / downstroke pick icon above top string
                if (pickDown != null && pickUp != null) {
                    Drawable pick = np.isDownstroke ? pickDown : pickUp;
                    int half = (int) dp(7);
                    float pickY = stringsTop - dp(16);
                    pick.setBounds((int) noteX - half, (int) pickY - half, (int) noteX + half, (int) pickY + half);
                    pick.draw(canvas);
                }

                // 3. Draw vertical stem and horizontal beams translated downward by 2px (dp(2))
                float lowestStringY = stringsTop + dp(STRING_ROW * 5);
                float stemTop = lowestStringY + dp(10);   // shifted downward by 2dp (2px)
                float stemBottom = stemTop + dp(24);
                fill.setColor(ContextCompat.getColor(getContext(), R.color.staff_stem));
                canvas.drawRect(noteX - dp(1), stemTop, noteX + dp(1), stemBottom, fill);

                if (notesPerBeat > 1) {
                    int groupSize = notesPerBeat;
                    int groupStartIndex = (i / groupSize) * groupSize;
                    int groupEndIndex = Math.min(groupStartIndex + groupSize - 1, notePositions.size() - 1);

                    if (i == groupStartIndex && groupEndIndex > groupStartIndex) {
                        NotePosition endNp = notePositions.get(groupEndIndex);
                        float endX = centerX + (endNp.timeSeconds - currentProgressSeconds) * pixelsPerSecond;
                        
                        // First beam (bottom)
                        canvas.drawRect(noteX, stemBottom - dp(4), endX, stemBottom, fill);
                        if (notesPerBeat == 4) {
                            // Second beam (top, moved above the first beam closer to the tab staff)
                            canvas.drawRect(noteX, stemBottom - dp(11), endX, stemBottom - dp(8), fill);
                        }
                    }
                }

                // If passed playhead, draw check or X underneath stems
                if (np.hit != null) {
                    float feedbackY = stemBottom + dp(22);
                    drawText(canvas, np.hit ? "✓" : "✕", noteX, feedbackY, monoBold,
                            np.hit ? R.color.feedback_hit : R.color.feedback_miss, dp(14));
                }
            }
        }
    }

    private void drawText(Canvas canvas, String value, float cx, float cy, Typeface typeface,
                          @ColorRes int colorRes, float textSizePx) {
        text.setTypeface(typeface);
        text.setTextSize(textSizePx);
        text.setColor(ContextCompat.getColor(getContext(), colorRes));
        Paint.FontMetrics metrics = text.getFontMetrics();
        canvas.drawText(value, cx, cy - (metrics.ascent + metrics.descent) / 2f, text);
    }
}
