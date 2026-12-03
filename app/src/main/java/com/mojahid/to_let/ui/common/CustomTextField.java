package com.mojahid.to_let.ui.common;

import android.content.Context;
import android.content.res.TypedArray;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.text.method.PasswordTransformationMethod;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.mojahid.to_let.R;

import java.util.Locale;

/**
 * The app's own labelled field: label, input, helper or error line and an optional counter.
 * Multi-line mode grows with its text; dropdown mode lets the user pick from a list, like the website's selects.
 */
public class CustomTextField extends LinearLayout {

    private TextView tvLabel;
    private LinearLayout inputContainer;
    private ImageView ivLeadingIcon;
    private EditText editText;
    private ImageButton btnTogglePassword;
    private LinearLayout footer;
    private TextView tvHelper;
    private TextView tvCounter;
    private TextView tvError;

    private boolean isPasswordField = false;
    private boolean isPasswordVisible = false;
    private boolean hasError = false;
    private CharSequence helperText;
    private int maxLength = 0;
    private boolean showCounter = false;
    private View.OnFocusChangeListener inputFocusListener;

    public CustomTextField(@NonNull Context context) {
        super(context);
        init(context, null);
    }

    public CustomTextField(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context, attrs);
    }

    public CustomTextField(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context, attrs);
    }

    private void init(@NonNull Context context, @Nullable AttributeSet attrs) {
        setOrientation(VERTICAL);
        LayoutInflater.from(context).inflate(R.layout.view_custom_text_field, this, true);

        tvLabel = findViewById(R.id.tv_field_label);
        inputContainer = findViewById(R.id.ll_input_container);
        ivLeadingIcon = findViewById(R.id.iv_leading_icon);
        editText = findViewById(R.id.et_field_input);
        btnTogglePassword = findViewById(R.id.btn_toggle_password);
        footer = findViewById(R.id.ll_field_footer);
        tvHelper = findViewById(R.id.tv_field_helper);
        tvCounter = findViewById(R.id.tv_field_counter);
        tvError = findViewById(R.id.tv_field_error);

        int minLines = 1;
        if (attrs != null) {
            TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.CustomTextField);
            try {
                String label = a.getString(R.styleable.CustomTextField_fieldLabel);
                String hint = a.getString(R.styleable.CustomTextField_fieldHint);
                int iconRes = a.getResourceId(R.styleable.CustomTextField_fieldIcon, 0);
                isPasswordField = a.getBoolean(R.styleable.CustomTextField_isPassword, false);
                int inputType = a.getInt(R.styleable.CustomTextField_fieldInputType, InputType.TYPE_CLASS_TEXT);
                maxLength = a.getInt(R.styleable.CustomTextField_fieldMaxLength, 0);
                helperText = a.getText(R.styleable.CustomTextField_fieldHelper);
                minLines = a.getInt(R.styleable.CustomTextField_fieldMinLines, 1);
                showCounter = a.getBoolean(R.styleable.CustomTextField_fieldCounter, false);

                if (label != null) {
                    tvLabel.setText(label);
                }
                if (hint != null) {
                    editText.setHint(hint);
                }
                if (iconRes != 0) {
                    setLeadingIcon(iconRes);
                }
                if (maxLength > 0) {
                    editText.setFilters(new InputFilter[]{new InputFilter.LengthFilter(maxLength)});
                }

                if (isPasswordField) {
                    setupPasswordMode();
                } else {
                    editText.setInputType(inputType);
                }
            } finally {
                a.recycle();
            }
        }
        if (minLines > 1) {
            setMultiline(minLines);
        }
        setHelperText(helperText);

        editText.setOnFocusChangeListener((v, hasFocus) -> {
            updateVisualState();
            if (inputFocusListener != null) {
                inputFocusListener.onFocusChange(v, hasFocus);
            }
        });
        editText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (hasError) {
                    clearError();
                }
                updateCounter();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        updateCounter();
        updateVisualState();
    }

    private void setupPasswordMode() {
        btnTogglePassword.setVisibility(View.VISIBLE);
        editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        editText.setTransformationMethod(PasswordTransformationMethod.getInstance());
        btnTogglePassword.setImageResource(R.drawable.ic_eye_open);
        btnTogglePassword.setContentDescription(getContext().getString(R.string.show_password));

        btnTogglePassword.setOnClickListener(v -> {
            isPasswordVisible = !isPasswordVisible;
            int selection = editText.getSelectionEnd();
            if (isPasswordVisible) {
                editText.setTransformationMethod(null);
                btnTogglePassword.setImageResource(R.drawable.ic_eye_closed);
                btnTogglePassword.setContentDescription(getContext().getString(R.string.hide_password));
            } else {
                editText.setTransformationMethod(PasswordTransformationMethod.getInstance());
                btnTogglePassword.setImageResource(R.drawable.ic_eye_open);
                btnTogglePassword.setContentDescription(getContext().getString(R.string.show_password));
            }
            updateVisualState();
            if (selection >= 0) {
                editText.setSelection(selection);
            }
        });
    }

    /** Multi-line area (messages, notes): grows with its text instead of a single 48dp line. */
    public void setMultiline(int minLines) {
        editText.setSingleLine(false);
        editText.setMinLines(minLines);
        editText.setGravity(Gravity.TOP | Gravity.START);
        editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        editText.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        inputContainer.getLayoutParams().height = LinearLayout.LayoutParams.WRAP_CONTENT;
        inputContainer.setGravity(Gravity.TOP);
        inputContainer.setMinimumHeight(UiKit.dp(getContext(), 48));
        int pad = UiKit.dp(getContext(), 12);
        inputContainer.setPadding(inputContainer.getPaddingLeft(), pad, inputContainer.getPaddingRight(), pad);
    }

    /** Dropdown mode: the field is picked from the list (which opens on tap), never typed. */
    public void setDropdownItems(@NonNull String[] items) {
        AutoCompleteTextView dropdown = (AutoCompleteTextView) editText;
        dropdown.setInputType(InputType.TYPE_NULL);
        dropdown.setAdapter(new ArrayAdapter<>(getContext(), android.R.layout.simple_dropdown_item_1line, items));
        dropdown.setOnClickListener(v -> dropdown.showDropDown());
    }

    public void setOnDropdownItemClick(@NonNull AdapterView.OnItemClickListener listener) {
        ((AutoCompleteTextView) editText).setOnItemClickListener(listener);
    }

    /** Second focus listener; the field's own focus styling keeps working. */
    public void setOnInputFocusChangeListener(@Nullable View.OnFocusChangeListener listener) {
        inputFocusListener = listener;
    }

    public void setLeadingIcon(@DrawableRes int resId) {
        ivLeadingIcon.setImageResource(resId);
        ivLeadingIcon.setVisibility(View.VISIBLE);
        updateVisualState();
    }

    public void setLabel(@NonNull String label) {
        tvLabel.setText(label);
    }

    public void setHint(@NonNull String hint) {
        editText.setHint(hint);
    }

    public void setHelperText(@Nullable CharSequence text) {
        helperText = text;
        tvHelper.setText(text == null ? "" : text);
        updateFooter();
    }

    public void setInputType(int inputType) {
        if (!isPasswordField) {
            editText.setInputType(inputType);
        }
    }

    public void setImeOptions(int imeOptions) {
        editText.setImeOptions(imeOptions);
    }

    public void setOnEditorActionListener(@Nullable TextView.OnEditorActionListener listener) {
        editText.setOnEditorActionListener(listener);
    }

    @NonNull
    public String getText() {
        Editable editable = editText.getText();
        return editable != null ? editable.toString() : "";
    }

    @NonNull
    public String getTrimmedText() {
        return getText().trim();
    }

    /** Programmatic text: a dropdown does not pop open when it is set. */
    public void setText(@Nullable String text) {
        String value = text != null ? text : "";
        if (editText instanceof AutoCompleteTextView) {
            ((AutoCompleteTextView) editText).setText(value, false);
        } else {
            editText.setText(value);
        }
    }

    public void setErrorMessage(@Nullable String error) {
        if (error == null || error.trim().isEmpty()) {
            clearError();
            return;
        }
        hasError = true;
        tvError.setText(error);
        tvError.setVisibility(View.VISIBLE);
        updateFooter();
        updateVisualState();
    }

    public void clearError() {
        hasError = false;
        tvError.setText("");
        tvError.setVisibility(View.GONE);
        updateFooter();
        updateVisualState();
    }

    /** Helper line shows unless an error replaces it; the counter stays while typing. */
    private void updateFooter() {
        boolean showHelper = !hasError && helperText != null && helperText.length() > 0;
        tvHelper.setVisibility(showHelper ? View.VISIBLE : View.GONE);
        tvCounter.setVisibility(showCounter ? View.VISIBLE : View.GONE);
        footer.setVisibility(showHelper || showCounter ? View.VISIBLE : View.GONE);
    }

    private void updateCounter() {
        if (showCounter) {
            tvCounter.setText(String.format(Locale.US, "%d/%d", editText.length(), maxLength));
        }
    }

    private void updateVisualState() {
        int iconTint;
        if (hasError) {
            inputContainer.setBackgroundResource(R.drawable.bg_input_error);
            iconTint = ContextCompat.getColor(getContext(), R.color.status_error_stroke);
        } else if (editText.hasFocus()) {
            inputContainer.setBackgroundResource(R.drawable.bg_input_focused);
            iconTint = ContextCompat.getColor(getContext(), R.color.brand_primary);
        } else {
            inputContainer.setBackgroundResource(R.drawable.bg_input_normal);
            iconTint = ContextCompat.getColor(getContext(), R.color.text_secondary);
        }
        if (ivLeadingIcon.getVisibility() == View.VISIBLE) {
            ivLeadingIcon.setColorFilter(iconTint);
        }
        if (btnTogglePassword.getVisibility() == View.VISIBLE) {
            int toggleTint = isPasswordVisible
                    ? ContextCompat.getColor(getContext(), R.color.brand_primary)
                    : iconTint;
            btnTogglePassword.setColorFilter(toggleTint);
        }
    }

    public EditText getEditText() {
        return editText;
    }
}
