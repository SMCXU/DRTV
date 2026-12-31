package com.github.tvbox.osc.ui.dialog;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.github.tvbox.osc.R;
import com.github.tvbox.osc.util.RemoteFeedback;

import xyz.doikki.videoplayer.util.CutoutUtil;

public class BaseDialog extends Dialog {
    private final RemoteFeedback.Dispatch keyDispatcher = super::dispatchKeyEvent;

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        return RemoteFeedback.dispatch(getContext(), getCurrentFocus(), event, keyDispatcher);
    }

    public BaseDialog(@NonNull Context context) {
        super(context, R.style.CustomDialogStyle);
        if (context instanceof Activity) setOwnerActivity((Activity) context);
    }

    public BaseDialog(Context context, int customDialogStyle) {
        super(context, customDialogStyle);
        if (context instanceof Activity) setOwnerActivity((Activity) context);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        CutoutUtil.adaptCutoutAboveAndroidP(this, true);//设置刘海
        super.onCreate(savedInstanceState);
    }

    @Override
    public void show() {
        if (isContextInvalid()) {
            return;
        }
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
        super.show();
        hideSysBar();
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
    }

    // Wait for the adapter's layout pass before transferring focus to a row.
    protected void focusRow(RecyclerView list, int requested) {
        RecyclerView.Adapter<?> adapter = list.getAdapter();
        if (adapter == null || adapter.getItemCount() == 0) return;
        int index = Math.max(0, Math.min(requested, adapter.getItemCount() - 1));
        list.scrollToPosition(index);
        list.postOnAnimation(new Runnable() {
            int attempts;

            @Override public void run() {
                if (!isShowing() || !list.isShown() || adapter != list.getAdapter()) return;
                RecyclerView.ViewHolder holder = list.findViewHolderForAdapterPosition(index);
                if (holder != null && holder.itemView.requestFocus()) return;
                if (++attempts < 5) list.postOnAnimation(this);
            }
        });
    }

    private boolean isContextInvalid() {
        Activity activity = getOwnerActivity();
        if (activity == null) return false;
        return activity.isFinishing()
                || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1 && activity.isDestroyed());
    }

    private void hideSysBar() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            int uiOptions = getWindow().getDecorView().getSystemUiVisibility();
            uiOptions |= View.SYSTEM_UI_FLAG_LAYOUT_STABLE;
            uiOptions |= View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
            uiOptions |= View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN;
            uiOptions |= View.SYSTEM_UI_FLAG_HIDE_NAVIGATION;
            uiOptions |= View.SYSTEM_UI_FLAG_FULLSCREEN;
            uiOptions |= View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;
            getWindow().getDecorView().setSystemUiVisibility(uiOptions);
        }
    }
}
