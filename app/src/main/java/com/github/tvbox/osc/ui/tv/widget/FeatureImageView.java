package com.github.tvbox.osc.ui.tv.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import androidx.appcompat.widget.AppCompatImageView;

/** Wide artwork fills the banner. For poster-only feeds keep an uncropped copy over the backdrop. */
public class FeatureImageView extends AppCompatImageView {
    public FeatureImageView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override protected void onDraw(Canvas canvas) {
        Drawable art = getDrawable();
        if (art == null || art.getIntrinsicHeight() <= 0 || art.getIntrinsicWidth() <= 0
                || art.getIntrinsicWidth() >= art.getIntrinsicHeight()) {
            super.onDraw(canvas);
            return;
        }
        float width = art.getIntrinsicWidth(), height = art.getIntrinsicHeight();
        int save = canvas.save();
        canvas.translate(0, (getHeight() - getWidth() * height / width) * .30f);
        canvas.scale(getWidth() / width, getWidth() / width);
        art.draw(canvas);
        canvas.restoreToCount(save);
        canvas.drawColor(0x7408101B);
        save = canvas.save();
        float scale = getHeight() / height;
        canvas.translate(getWidth() * .69f - width * scale / 2, 0);
        canvas.scale(scale, scale);
        art.draw(canvas);
        canvas.restoreToCount(save);
    }
}
