package com.github.tvbox.osc.ui.dialog;

import android.content.Context;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.github.tvbox.osc.R;

public class ConfirmClearDialog extends BaseDialog {
    public ConfirmClearDialog(@NonNull Context context, String question, Runnable onConfirm) {
        super(context);
        setContentView(R.layout.dialog_confirm);
        setCanceledOnTouchOutside(true);
        TextView message = findViewById(R.id.confirmation);
        message.setText(question);
        TextView cancel = findViewById(R.id.btnCancel);
        setOnShowListener(dialog -> cancel.requestFocusFromTouch());
        cancel.setOnClickListener(v -> dismiss());
        findViewById(R.id.btnConfirm).setOnClickListener(v -> {
            dismiss();
            onConfirm.run();
        });
    }
}
