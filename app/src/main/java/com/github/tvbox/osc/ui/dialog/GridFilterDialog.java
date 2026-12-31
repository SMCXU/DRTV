package com.github.tvbox.osc.ui.dialog;

import android.content.Context;
import android.content.DialogInterface;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.github.tvbox.osc.R;
import com.github.tvbox.osc.bean.MovieSort;
import com.github.tvbox.osc.ui.adapter.GridFilterKVAdapter;
import com.owen.tvrecyclerview.widget.TvRecyclerView;
import com.owen.tvrecyclerview.widget.V7LinearLayoutManager;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;

public class GridFilterDialog extends BaseDialog {
    public LinearLayout filterRoot;

    public GridFilterDialog(@NonNull @NotNull Context context) {
        super(context);
        setCanceledOnTouchOutside(false);
        setCancelable(true);
        setContentView(R.layout.dialog_grid_filter);
        filterRoot = findViewById(R.id.filterRoot);

        bindOutsideTouchDismiss();
    }

    public interface Callback {
        void change();
    }

    public void setOnDismiss(Callback callback) {
        setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(DialogInterface dialogInterface) {
                if (selectChange) {
                    callback.change();
                }
            }
        });
    }

    public void setData(MovieSort.SortData sortData) {
        setData(sortData, null);
    }

    public void setData(MovieSort.SortData sortData, Runnable onChange) {
        filterRoot.removeAllViews();
        for (MovieSort.SortFilter filter : sortData.filters) {
            if (filter.values.isEmpty()) continue;
            View line = LayoutInflater.from(getContext()).inflate(R.layout.item_grid_filter, filterRoot, false);
            ((TextView) line.findViewById(R.id.filterName)).setText(filter.name);
            TvRecyclerView gridView = line.findViewById(R.id.mFilterKv);
            gridView.setLayoutManager(new V7LinearLayoutManager(getContext(), 0, false));
            GridFilterKVAdapter adapter = new GridFilterKVAdapter();
            gridView.setAdapter(adapter);
            ArrayList<String> keys = new ArrayList<>(filter.values.values());
            adapter.setNewData(new ArrayList<>(filter.values.keySet()));
            adapter.setCheckedIndex(keys.indexOf(sortData.filterSelect.get(filter.key)));
            adapter.setOnItemClickListener((source, view, position) -> {
                selectChange = true;
                if (adapter.getCheckedIndex() == position) {
                    sortData.filterSelect.remove(filter.key);
                    adapter.setCheckedIndex(-1);
                } else {
                    sortData.filterSelect.put(filter.key, keys.get(position));
                    adapter.setCheckedIndex(position);
                }
                if (onChange != null) onChange.run();
            });
            filterRoot.addView(line);
        }
    }

    private boolean selectChange = false;

    public void show() {
        selectChange = false;
        super.show();
        WindowManager.LayoutParams layoutParams = getWindow().getAttributes();
        layoutParams.gravity = Gravity.BOTTOM;
        layoutParams.width = ViewGroup.LayoutParams.MATCH_PARENT;
        layoutParams.height = ViewGroup.LayoutParams.MATCH_PARENT;
        layoutParams.dimAmount = 0.46f;
        getWindow().getDecorView().setPadding(0, 0, 0, 0);
        getWindow().setAttributes(layoutParams);
        if (filterRoot.getChildCount() > 0) {
            TvRecyclerView first = filterRoot.getChildAt(0).findViewById(R.id.mFilterKv);
            GridFilterKVAdapter adapter = (GridFilterKVAdapter) first.getAdapter();
            focusRow(first, adapter.getCheckedIndex());
        }
    }

    private void bindOutsideTouchDismiss() {
        View rootView = findViewById(R.id.root);
        rootView.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (isTouchInsideFilter(event)) {
                    return false;
                }
                if (event.getAction() == MotionEvent.ACTION_UP) {
                    dismiss();
                    return true;
                }
                return event.getAction() == MotionEvent.ACTION_DOWN
                        || event.getAction() == MotionEvent.ACTION_MOVE
                        || event.getAction() == MotionEvent.ACTION_CANCEL;
            }
        });
    }

    private boolean isTouchInsideFilter(MotionEvent event) {
        View panel = findViewById(R.id.filterPanel);
        return event.getX() >= panel.getLeft() && event.getX() <= panel.getRight()
                && event.getY() >= panel.getTop() && event.getY() <= panel.getBottom();
    }
}
