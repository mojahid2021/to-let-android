package com.mojahid.to_let.ui.common;

import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.AttributeSet;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.mojahid.to_let.R;

public class OtpCodeView extends LinearLayout {

    public interface OnOtpChangedListener {
        void onOtpChanged(@NonNull String code, boolean isComplete);
    }

    private EditText[] boxes;
    private TextView tvError;
    private boolean hasError = false;
    private boolean isUpdatingProgrammatically = false;
    @Nullable
    private OnOtpChangedListener listener;

    public OtpCodeView(@NonNull Context context) {
        super(context);
        init(context);
    }

    public OtpCodeView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public OtpCodeView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(@NonNull Context context) {
        setOrientation(VERTICAL);
        LayoutInflater.from(context).inflate(R.layout.view_otp_code, this, true);

        boxes = new EditText[]{
                findViewById(R.id.et_otp_1),
                findViewById(R.id.et_otp_2),
                findViewById(R.id.et_otp_3),
                findViewById(R.id.et_otp_4),
                findViewById(R.id.et_otp_5),
                findViewById(R.id.et_otp_6)
        };
        tvError = findViewById(R.id.tv_otp_error);

        for (int i = 0; i < boxes.length; i++) {
            final int index = i;
            EditText box = boxes[i];

            box.setOnFocusChangeListener((v, hasFocus) -> updateBoxBackgrounds());

            box.setOnKeyListener((v, keyCode, event) -> {
                if (event.getAction() == KeyEvent.ACTION_DOWN && keyCode == KeyEvent.KEYCODE_DEL) {
                    if (box.getText().length() == 0 && index > 0) {
                        boxes[index - 1].setText("");
                        boxes[index - 1].requestFocus();
                        return true;
                    }
                }
                return false;
            });

            box.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                }

                @Override
                public void afterTextChanged(Editable s) {
                    if (isUpdatingProgrammatically) return;

                    if (hasError) {
                        clearError();
                    }

                    String text = s.toString().replaceAll("\\D", "");
                    if (text.length() > 1) {
                        // Support pasting full or partial OTP code into any box
                        distributePastedDigits(index, text);
                        return;
                    }

                    if (!text.equals(s.toString())) {
                        isUpdatingProgrammatically = true;
                        s.replace(0, s.length(), text);
                        isUpdatingProgrammatically = false;
                    }

                    if (text.length() == 1 && index < boxes.length - 1) {
                        boxes[index + 1].requestFocus();
                    }

                    notifyListener();
                }
            });
        }
    }

    private void distributePastedDigits(int startIndex, @NonNull String digits) {
        isUpdatingProgrammatically = true;
        int targetIndex = digits.length() == boxes.length ? 0 : startIndex;
        int cursor = 0;
        for (int i = targetIndex; i < boxes.length && cursor < digits.length(); i++) {
            boxes[i].setText(String.valueOf(digits.charAt(cursor)));
            boxes[i].setSelection(1);
            cursor++;
        }
        int nextFocus = Math.min(targetIndex + cursor, boxes.length - 1);
        boxes[nextFocus].requestFocus();
        isUpdatingProgrammatically = false;
        notifyListener();
    }

    private void notifyListener() {
        if (listener != null) {
            String code = getCode();
            listener.onOtpChanged(code, code.length() == boxes.length);
        }
    }

    @NonNull
    public String getCode() {
        StringBuilder sb = new StringBuilder();
        for (EditText box : boxes) {
            Editable e = box.getText();
            if (e != null) {
                sb.append(e.toString().trim());
            }
        }
        return sb.toString();
    }

    public void clear() {
        isUpdatingProgrammatically = true;
        for (EditText box : boxes) {
            box.setText("");
        }
        isUpdatingProgrammatically = false;
        boxes[0].requestFocus();
        notifyListener();
    }

    public void setErrorMessage(@Nullable String error) {
        if (error == null || error.trim().isEmpty()) {
            clearError();
            return;
        }
        hasError = true;
        tvError.setText(error);
        tvError.setVisibility(View.VISIBLE);
        updateBoxBackgrounds();
    }

    public void clearError() {
        hasError = false;
        tvError.setText("");
        tvError.setVisibility(View.GONE);
        updateBoxBackgrounds();
    }

    private void updateBoxBackgrounds() {
        for (EditText box : boxes) {
            boolean hasDigit = box.getText() != null && box.getText().length() > 0;
            if (hasError) {
                box.setBackgroundResource(R.drawable.bg_otp_box_error);
            } else if (box.hasFocus() || hasDigit) {
                box.setBackgroundResource(R.drawable.bg_otp_box_focused);
            } else {
                box.setBackgroundResource(R.drawable.bg_otp_box_normal);
            }
        }
    }

    public void setOnOtpChangedListener(@Nullable OnOtpChangedListener listener) {
        this.listener = listener;
    }
}
