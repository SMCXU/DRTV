package com.github.tvbox.osc.ui.dialog;

import android.content.Context;
import android.view.View;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.github.tvbox.osc.R;

public class DescDialog extends BaseDialog {
    public DescDialog(@NonNull Context context) {
        super(context);
        setContentView(R.layout.dialog_desc);
        findViewById(R.id.descriptionClose).setOnClickListener(v -> dismiss());
        setOnShowListener(dialog -> {
            ScrollView scroll = findViewById(R.id.descriptionScroll);
            scroll.post(() -> {
                if (!isShowing()) return;
                boolean overflow = scroll.canScrollVertically(1);
                if (!overflow) {
                    android.view.ViewGroup.LayoutParams params = scroll.getLayoutParams();
                    params.height = android.view.ViewGroup.LayoutParams.WRAP_CONTENT;
                    scroll.setLayoutParams(params);
                }
                scroll.setFocusable(overflow);
                findViewById(R.id.descriptionHint).setVisibility(overflow ? View.VISIBLE : View.INVISIBLE);
                if (overflow) scroll.requestFocus();
                else findViewById(R.id.descriptionClose).requestFocus();
            });
        });
    }

    public void setDescribe(String describe) {
        ((TextView) findViewById(R.id.describe)).setText(describe);
    }

    public void setPlaybackAddress(String address, Runnable onCopy) {
        ((TextView) findViewById(R.id.descriptionTitle)).setText("播放地址");
        setDescribe(address);
        View copy = findViewById(R.id.descriptionCopy);
        copy.setVisibility(View.VISIBLE);
        copy.setOnClickListener(v -> {
            dismiss();
            onCopy.run();
        });
    }
}
