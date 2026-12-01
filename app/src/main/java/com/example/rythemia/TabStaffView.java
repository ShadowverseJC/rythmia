package com.example.rythemia;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.ColorRes;
import androidx.annotation.FontRes;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.example.rythemia.practice.TabMeasure;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * One bar of rhythm notes on the open low E. By default it is drawn as two stacked tab
 * systems (beats 1–2 and 3–4); with {@code staffLayout="singleRow"} all four beats share one
 * staff, scaled down uniformly when the view is narrower than the staff's natural width.
 * Measurements mirror the "Tab Staff" component in the Figma file.
 */
public class TabStaffView extends View {

    private static final int MODE_INTRO = 0;
    private static final int LAYOUT_SINGLE_ROW = 1;
    private static final String[] STRING_NAMES = {"e", "B", "G", "D", "A"};
    private static final String[] COUNTS = {"", "e", "&", "a"};

    // Vertical metrics in dp
    private static final float PICK_ROW = 20f;
    private static final float STRING_ROW = 12f;
    private static final float NOTE_ROW = 28f;
    private static final float BEAM_ROW = 22f;
    private static final float COUNT_ROW = 14f;
    private static final float SYSTEM_GAP = 18f;
    private static final float NAMES_WIDTH = 20f; // 12dp column + 8dp gap

    // Horizontal metrics in dp
    private static final float BEAT_INSET = 8f; // staff edge to the nearest beat
    private static final float BEAT_GAP = 14f;
    private static final float SINGLE_ROW_WIDTH =
            NAMES_WIDTH + 2 * (BEAT_INSET * 2 + (122f * 2) + BEAT_GAP);

    private final float density;
    private final boolean intro;
    private final boolean singleRow;
    private final Set<Integer> missed = new HashSet<>();
    private List<TabMeasure> measures;

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Typeface monoMedium;
    private final Typeface monoBold;
    private final Drawable pickDown;
    private final Drawable pickUp;
    private final RectF rect = new RectF();

    public TabStaffView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;

        TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.TabStaffView);
        intro = a.getInt(R.styleable.TabStaffView_staffMode, MODE_INTRO) == MODE_INTRO;
        singleRow = a.getInt(R.styleable.TabStaffView_staffLayout, 0) == LAYOUT_SINGLE_ROW;
        String missedAttr = a.getString(R.styleable.TabStaffView_missedNotes);
        a.recycle();
        if (missedAttr != null) {
            for (String index : missedAttr.split(",")) {
                missed.add(Integer.parseInt(index.trim()));
            }
        }

        monoMedium = font(context, R.font.geist_mono_medium);
        monoBold = font(context, R.font.geist_mono_bold);
        pickDown = ContextCompat.getDrawable(context, R.drawable.ic_pick_down);
        pickUp = ContextCompat.getDrawable(context, R.drawable.ic_pick_up);
        stroke.setStyle(Paint.Style.STROKE);
        text.setTextAlign(Paint.Align.CENTER);
    }

    public void setTabs(List<TabMeasure> measures) {
        this.measures = measures;
        requestLayout();
        invalidate();
    }

    public void setMissedNotes(String missedNotes) {
        missed.clear();
        if (missedNotes != null && !missedNotes.isEmpty()) {
            for (String index : missedNotes.split(",")) {
                try {
                    missed.add(Integer.parseInt(index.trim()));
                } catch (NumberFormatException ignored) {}
            }
        }
        invalidate();
    }

    private static Typeface font(Context context, @FontRes int id) {
        Typeface typeface = ResourcesCompat.getFont(context, id);
        return typeface != null ? typeface : Typeface.MONOSPACE;
    }

    private float dp(float value) {
        return value * density;
    }

    private float systemHeight() {
        return dp((intro ? PICK_ROW : 0) + STRING_ROW * 5 + NOTE_ROW + 2 + BEAM_ROW + 6 + COUNT_ROW);
    }

    /** Height of the drawn staff at full size. */
    private float staffHeight() {
        return singleRow ? systemHeight() : systemHeight() * 2 + dp(SYSTEM_GAP);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        if (intro) {
            int width = MeasureSpec.getSize(widthMeasureSpec);
            int height = (int) Math.ceil(getPaddingTop() + getPaddingBottom() + staffHeight());
            setMeasuredDimension(width, resolveSize(height, heightMeasureSpec));
        } else {
            int barCount = (measures != null && !measures.isEmpty()) ? measures.size() : 1;
            float naturalWidth = dp(SINGLE_ROW_WIDTH) * barCount;
            int width = Math.max(MeasureSpec.getSize(widthMeasureSpec), (int) Math.ceil(naturalWidth + getPaddingLeft() + getPaddingRight()));
            int height = (int) Math.ceil(getPaddingTop() + getPaddingBottom() + systemHeight());
            setMeasuredDimension(width, resolveSize(height, heightMeasureSpec));
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float contentW = getWidth() - getPaddingLeft() - getPaddingRight();
        float contentH = getHeight() - getPaddingTop() - getPaddingBottom();
        if (contentW <= 0 || contentH <= 0) return;

        canvas.save();
        canvas.translate(getPaddingLeft(), getPaddingTop());
        if (intro) {
            float width = contentW;
            if (singleRow) {
                float half = (width - dp(NAMES_WIDTH)) / 2f;
                drawSystem(canvas, 0, 0, dp(NAMES_WIDTH) + half, 0, true, false, 2);
                drawSystem(canvas, dp(NAMES_WIDTH) + half, 0, half, 2, false, true, 2);
            } else {
                drawSystem(canvas, 0, 0, width, 0, true, false, 2);
                drawSystem(canvas, 0, systemHeight() + dp(SYSTEM_GAP), width, 2, true, true, 2);
            }
        } else {
            if (singleRow && measures != null && !measures.isEmpty()) {
                float barW = dp(SINGLE_ROW_WIDTH);
                for (int m = 0; m < measures.size(); m++) {
                    drawBar(canvas, m * barW, 0, barW, measures.get(m), m, m == 0);
                }
            } else {
                List<TabMeasure> defaultMeasures = measures;
                if (defaultMeasures == null || defaultMeasures.isEmpty()) {
                    defaultMeasures = new ArrayList<>();
                }
                float barW = contentW;
                drawBar(canvas, 0, 0, barW, defaultMeasures.isEmpty() ? null : defaultMeasures.get(0), 0, true);
            }
        }
        canvas.restore();
    }

    private void drawSystem(Canvas canvas, float left, float y0, float width, int firstBeat,
                            boolean opening, boolean last, int beatsPerSystem) {
        float staffX = opening ? left + dp(NAMES_WIDTH) : left;
        float staffW = left + width - staffX;

        int notesPerBeat = 4;
        if (measures != null && !measures.isEmpty()) {
            TabMeasure firstMeasure = measures.get(0);
            int firstBarEvents = firstMeasure != null && firstMeasure.events != null ? firstMeasure.events.size() : 16;
            if (firstBarEvents == 4) notesPerBeat = 1;
            else if (firstBarEvents == 8) notesPerBeat = 2;
            else if (firstBarEvents == 16) notesPerBeat = 4;
        }

        float beatW = (staffW - dp(BEAT_INSET) * 2 - dp(BEAT_GAP) * (beatsPerSystem - 1)) / beatsPerSystem;
        float cellW = beatW / notesPerBeat;

        float stringsTop = y0 + dp(intro ? PICK_ROW : 0);
        float noteTop = stringsTop + dp(STRING_ROW * 5);
        float noteCenter = noteTop + dp(NOTE_ROW / 2);
        float beamsTop = noteTop + dp(NOTE_ROW + 2);
        float countsCenter = beamsTop + dp(BEAM_ROW + 6 + COUNT_ROW / 2);

        // String names and lines
        text.setTextSize(dp(11));
        for (int s = 0; s < STRING_NAMES.length; s++) {
            float cy = stringsTop + dp(STRING_ROW * s + STRING_ROW / 2);
            if (opening) {
                drawText(canvas, STRING_NAMES[s], left + dp(6), cy, monoMedium, R.color.text_subtle);
            }
            fill.setColor(color(R.color.staff_line));
            canvas.drawRect(staffX, cy - dp(0.5f), staffX + staffW, cy + dp(0.5f), fill);
        }
        if (opening) {
            drawText(canvas, "E", left + dp(6), noteCenter, monoBold, R.color.text_primary);
        }
        fill.setColor(color(R.color.staff_line_strong));
        canvas.drawRect(staffX, noteCenter - dp(0.75f), staffX + staffW, noteCenter + dp(0.75f), fill);

        // Bar lines
        float barTop = stringsTop + dp(STRING_ROW / 2 - 0.5f);
        float barBottom = barTop + dp(69.25f);
        fill.setColor(color(R.color.staff_bar));
        if (opening) {
            canvas.drawRect(staffX, barTop, staffX + dp(1.5f), barBottom, fill);
        }
        if (last) {
            canvas.drawRect(staffX + staffW - dp(1.5f), barTop, staffX + staffW, barBottom, fill);
        }

        for (int b = 0; b < beatsPerSystem; b++) {
            int beat = firstBeat + b;
            float beatX = staffX + dp(BEAT_INSET) + b * (beatW + dp(BEAT_GAP));

            for (int c = 0; c < notesPerBeat; c++) {
                int noteIndex = beat * notesPerBeat + c;
                boolean isMissed = !intro && missed.contains(noteIndex);
                float cx = beatX + cellW * (c + 0.5f);

                if (intro) {
                    Drawable pick = c % 2 == 0 ? pickDown : pickUp;
                    int half = (int) dp(7);
                    int cy = (int) (y0 + dp(PICK_ROW / 2));
                    pick.setBounds((int) cx - half, cy - half, (int) cx + half, cy + half);
                    pick.draw(canvas);
                }

                drawNoteChip(canvas, cx, noteCenter, isMissed);

                fill.setColor(color(R.color.staff_stem));
                float stemTop = noteCenter + dp(14);
                float stemBottom = beamsTop + dp(BEAM_ROW);
                if (notesPerBeat == 1) {
                    stemTop = noteCenter + dp(14);
                    stemBottom = noteCenter + dp(24);
                } else if (notesPerBeat == 2) {
                    stemTop = noteCenter + dp(14);
                    stemBottom = beamsTop + dp(20);
                } else if (notesPerBeat == 4) {
                    stemTop = noteCenter + dp(14);
                    stemBottom = beamsTop + dp(22);
                }
                canvas.drawRect(cx - dp(1), stemTop, cx + dp(1), stemBottom, fill);

                text.setTextSize(dp(11));
                String count;
                if (notesPerBeat == 1) {
                    count = String.valueOf(beat + 1);
                } else if (notesPerBeat == 2) {
                    count = c == 0 ? String.valueOf(beat + 1) : "&";
                } else {
                    count = c == 0 ? String.valueOf(beat + 1) : COUNTS[c];
                }
                boolean strong = c == 0 || isMissed;
                int countColor = isMissed ? R.color.feedback_miss_text
                        : c == 0 ? R.color.text_primary : R.color.text_subtle;
                drawText(canvas, count, cx, countsCenter, strong ? monoBold : monoMedium, countColor);
            }

            // Beams joining stems for this beat
            float beamStart = beatX + cellW * 0.5f - dp(1);
            float beamEnd = beatX + cellW * (notesPerBeat - 0.5f) + dp(1);
            fill.setColor(color(R.color.staff_stem));
            if (notesPerBeat == 4) {
                canvas.drawRect(beamStart, beamsTop + dp(18), beamEnd, beamsTop + dp(22), fill);
                canvas.drawRect(beamStart, beamsTop + dp(11), beamEnd, beamsTop + dp(15), fill);
            } else if (notesPerBeat == 2) {
                canvas.drawRect(beamStart, beamsTop + dp(16), beamEnd, beamsTop + dp(20), fill);
            }
        }
    }

    private void drawBar(Canvas canvas, float left, float y0, float width, TabMeasure measure, int measureIndex,
                         boolean opening) {
        float staffX = opening ? left + dp(NAMES_WIDTH) : left;
        float staffW = left + width - staffX;

        int notesPerBeat = 4;
        if (measure != null && measure.events != null) {
            int barEvents = measure.events.size();
            if (barEvents == 4) notesPerBeat = 1;
            else if (barEvents == 8) notesPerBeat = 2;
            else if (barEvents == 16) notesPerBeat = 4;
        }

        float beatW = (staffW - dp(BEAT_INSET) * 2 - dp(BEAT_GAP) * 3) / 4f;

        float stringsTop = y0 + dp(intro ? PICK_ROW : 0);
        float noteTop = stringsTop + dp(STRING_ROW * 5);
        float noteCenter = noteTop + dp(NOTE_ROW / 2);
        float beamsTop = noteTop + dp(NOTE_ROW + 2);
        float countsCenter = beamsTop + dp(BEAM_ROW + 6 + COUNT_ROW / 2);

        // String names and lines
        text.setTextSize(dp(11));
        for (int s = 0; s < STRING_NAMES.length; s++) {
            float cy = stringsTop + dp(STRING_ROW * s + STRING_ROW / 2);
            if (opening) {
                drawText(canvas, STRING_NAMES[s], left + dp(6), cy, monoMedium, R.color.text_subtle);
            }
            fill.setColor(color(R.color.staff_line));
            canvas.drawRect(staffX, cy - dp(0.5f), staffX + staffW, cy + dp(0.5f), fill);
        }
        if (opening) {
            drawText(canvas, "E", left + dp(6), noteCenter, monoBold, R.color.text_primary);
        }
        fill.setColor(color(R.color.staff_line_strong));
        canvas.drawRect(staffX, noteCenter - dp(0.75f), staffX + staffW, noteCenter + dp(0.75f), fill);

        // Bar lines
        float barTop = stringsTop + dp(STRING_ROW / 2 - 0.5f);
        float barBottom = barTop + dp(69.25f);
        fill.setColor(color(R.color.staff_bar));
        if (opening) {
            canvas.drawRect(staffX, barTop, staffX + dp(1.5f), barBottom, fill);
        }
        canvas.drawRect(staffX + staffW - dp(1.5f), barTop, staffX + staffW, barBottom, fill);

        // 4 beats per bar
        for (int b = 0; b < 4; b++) {
            float beatX = staffX + dp(BEAT_INSET) + b * (beatW + dp(BEAT_GAP));
            float cellW = beatW / notesPerBeat;

            for (int c = 0; c < notesPerBeat; c++) {
                int noteInBar = b * notesPerBeat + c;
                int globalNoteIndex = measureIndex * (notesPerBeat * 4) + noteInBar;
                boolean isMissed = !intro && missed.contains(globalNoteIndex);
                float cx = beatX + cellW * (c + 0.5f);

                if (intro) {
                    Drawable pick = c % 2 == 0 ? pickDown : pickUp;
                    int half = (int) dp(7);
                    int cy = (int) (y0 + dp(PICK_ROW / 2));
                    pick.setBounds((int) cx - half, cy - half, (int) cx + half, cy + half);
                    pick.draw(canvas);
                }

                drawNoteChip(canvas, cx, noteCenter, isMissed);

                fill.setColor(color(R.color.staff_stem));
                float stemTop = noteCenter + dp(14);
                float stemBottom = beamsTop + dp(BEAM_ROW);
                if (notesPerBeat == 1) {
                    stemTop = noteCenter + dp(14);
                    stemBottom = noteCenter + dp(24);
                } else if (notesPerBeat == 2) {
                    stemTop = noteCenter + dp(14);
                    stemBottom = beamsTop + dp(20);
                } else if (notesPerBeat == 4) {
                    stemTop = noteCenter + dp(14);
                    stemBottom = beamsTop + dp(22);
                }
                canvas.drawRect(cx - dp(1), stemTop, cx + dp(1), stemBottom, fill);

                text.setTextSize(dp(11));
                String count;
                if (notesPerBeat == 1) {
                    count = String.valueOf(b + 1);
                } else if (notesPerBeat == 2) {
                    count = c == 0 ? String.valueOf(b + 1) : "&";
                } else {
                    count = c == 0 ? String.valueOf(b + 1) : COUNTS[c];
                }
                boolean strong = c == 0 || isMissed;
                int countColor = isMissed ? R.color.feedback_miss_text
                        : c == 0 ? R.color.text_primary : R.color.text_subtle;
                drawText(canvas, count, cx, countsCenter, strong ? monoBold : monoMedium, countColor);
            }

            // Beams joining stems for this beat
            float beamStart = beatX + cellW * 0.5f - dp(1);
            float beamEnd = beatX + cellW * (notesPerBeat - 0.5f) + dp(1);
            fill.setColor(color(R.color.staff_stem));
            if (notesPerBeat == 4) {
                canvas.drawRect(beamStart, beamsTop + dp(18), beamEnd, beamsTop + dp(22), fill);
                canvas.drawRect(beamStart, beamsTop + dp(11), beamEnd, beamsTop + dp(15), fill);
            } else if (notesPerBeat == 2) {
                canvas.drawRect(beamStart, beamsTop + dp(16), beamEnd, beamsTop + dp(20), fill);
            }
        }
    }

    private void drawNoteChip(Canvas canvas, float cx, float cy, boolean isMissed) {
        float half = dp(12);
        rect.set(cx - half, cy - half, cx + half, cy + half);
        int textColor;
        if (intro) {
            fill.setColor(color(R.color.tag_bg));
            canvas.drawRoundRect(rect, dp(7), dp(7), fill);
            textColor = R.color.tag_text;
        } else if (isMissed) {
            fill.setColor(color(R.color.bg_sunken));
            canvas.drawRoundRect(rect, dp(7), dp(7), fill);
            stroke.setStrokeWidth(dp(2));
            stroke.setColor(color(R.color.feedback_miss));
            rect.inset(dp(1), dp(1));
            canvas.drawRoundRect(rect, dp(6), dp(6), stroke);
            textColor = R.color.feedback_miss_text;
        } else {
            fill.setColor(color(R.color.feedback_hit));
            canvas.drawRoundRect(rect, dp(7), dp(7), fill);
            textColor = R.color.feedback_on_hit;
        }
        text.setTextSize(dp(13));
        drawText(canvas, "0", cx, cy, monoBold, textColor);
    }

    private void drawText(Canvas canvas, String value, float cx, float cy, Typeface typeface,
                          @ColorRes int colorRes) {
        text.setTextSize(dp(11));
        text.setTypeface(typeface);
        text.setColor(color(colorRes));
        Paint.FontMetrics metrics = text.getFontMetrics();
        canvas.drawText(value, cx, cy - (metrics.ascent + metrics.descent) / 2f, text);
    }

    private int color(@ColorRes int id) {
        return ContextCompat.getColor(getContext(), id);
    }
}
