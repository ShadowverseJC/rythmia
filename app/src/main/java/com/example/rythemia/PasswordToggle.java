package com.example.rythemia;

import android.text.method.PasswordTransformationMethod;
import android.widget.EditText;
import android.widget.ImageView;

import androidx.annotation.NonNull;

/** Makes the eye button next to a password field show or hide the password. */
final class PasswordToggle {

    private PasswordToggle() {
    }

    static void attach(@NonNull EditText field, @NonNull ImageView eye) {
        eye.setOnClickListener(v -> {
            boolean hidden = field.getTransformationMethod() instanceof PasswordTransformationMethod;
            int start = field.getSelectionStart();
            int end = field.getSelectionEnd();
            field.setTransformationMethod(hidden ? null : PasswordTransformationMethod.getInstance());
            // Changing how the text is drawn moves the cursor to the start, so put it back
            if (start >= 0) {
                field.setSelection(start, end);
            }
            eye.setImageResource(hidden ? R.drawable.ic_eye_off : R.drawable.ic_eye);
            eye.setContentDescription(eye.getContext().getString(
                    hidden ? R.string.hide_password : R.string.show_password));
        });
    }
}
