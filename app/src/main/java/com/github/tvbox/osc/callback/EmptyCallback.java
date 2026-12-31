package com.github.tvbox.osc.callback;

import android.content.Context;
import android.view.View;
import android.widget.TextView;

import com.github.tvbox.osc.R;
import com.kingja.loadsir.core.LoadService;
import com.kingja.loadsir.callback.Callback;

/**
 * @author pj567
 * @date :2020/12/24
 * @description:
 */
public class EmptyCallback extends Callback {
    public static void show(LoadService<?> service, String title, String hint, Runnable retry) {
        service.setCallBack(EmptyCallback.class, (context, view) -> {
            if (title != null) ((TextView) view.findViewById(R.id.emptyTitle)).setText(title);
            if (hint != null) ((TextView) view.findViewById(R.id.emptyHint)).setText(hint);
            TextView action = view.findViewById(R.id.emptyRetry);
            action.setOnClickListener(v -> retry.run());
        });
        service.showCallback(EmptyCallback.class);
    }

    @Override
    public void onAttach(Context context, View view) {
        super.onAttach(context, view);
        // LoadSir installs a click listener on the full-screen root. Only the action should take D-pad focus.
        view.setFocusable(false);
        view.setClickable(false);
        View action = view.findViewById(R.id.emptyRetry);
        action.post(() -> {
            if (action.isShown() && view.getRootView().findFocus() == null) action.requestFocus();
        });
    }

    @Override
    protected int onCreateView() {
        return R.layout.loadsir_empty_layout;
    }
}