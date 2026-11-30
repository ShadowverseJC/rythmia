package com.example.rythemia;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Shows a validation message under a text field. */
final class FieldErrors {

    private FieldErrors() {
    }

    /** Shows {@code message} in the error line, or hides it when null. */
    static void show(@NonNull TextView error, @Nullable CharSequence message) {
        error.setText(message);
        error.setVisibility(message != null ? View.VISIBLE : View.GONE);
    }

    /** Hides the field's error as soon as the user edits it. */
    static void clearOnEdit(@NonNull EditText field, @NonNull TextView error) {
        field.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (error.getVisibility() == View.VISIBLE) {
                    show(error, null);
                }
            }
        });
    }
}
