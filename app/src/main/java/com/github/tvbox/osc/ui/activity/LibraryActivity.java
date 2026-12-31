package com.github.tvbox.osc.ui.activity;

import android.view.KeyEvent;
import android.view.View;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.github.tvbox.osc.R;
import com.github.tvbox.osc.base.BaseActivity;
import com.github.tvbox.osc.ui.dialog.ConfirmClearDialog;
import com.owen.tvrecyclerview.widget.TvRecyclerView;

/** Shared navigation and management controls for history and favourites. */
abstract class LibraryActivity extends BaseActivity {
    protected TvRecyclerView mGridView;
    protected boolean delMode;
    private TextView edit, clear, hint, count;
    private int lastPosition;
    private RecyclerView.Adapter<?> items;

    protected abstract void setEditing(boolean editing);

    private final RecyclerView.AdapterDataObserver observer = new RecyclerView.AdapterDataObserver() {
        @Override public void onChanged() { updateHeader(); }
        @Override public void onItemRangeRemoved(int start, int size) {
            lastPosition = start;
            updateHeader();
            focusCard();
        }
    };

    protected void rememberCard(int position) {
        if (position >= 0) lastPosition = position;
    }

    protected void bindLibrary(String question, Runnable clearAll) {
        edit = findViewById(R.id.tvDelete);
        clear = findViewById(R.id.tvClear);
        hint = findViewById(R.id.tvDelTip);
        count = findViewById(R.id.libraryCount);
        items = mGridView.getAdapter();
        items.registerAdapterDataObserver(observer);
        edit.setOnClickListener(v -> {
            toggleEditing();
            focusCard();
        });
        clear.setOnClickListener(v -> new ConfirmClearDialog(mContext, question, clearAll).show());
        findViewById(R.id.libraryBack).setOnClickListener(v -> finish());
        mGridView.setOnInBorderKeyEventListener((direction, focused) -> {
            if (direction != View.FOCUS_UP) return false;
            rememberCard(mGridView.getChildAdapterPosition(focused));
            edit.setFocusable(true);
            clear.setFocusable(true);
            return edit.requestFocus();
        });
        View.OnKeyListener down = (v, key, event) -> {
            if (key != KeyEvent.KEYCODE_DPAD_DOWN) return false;
            if (event.getAction() == KeyEvent.ACTION_DOWN) focusCard();
            return true;
        };
        edit.setOnKeyListener(down);
        clear.setOnKeyListener(down);
    }

    private void focusCard() {
        if (items.getItemCount() == 0) return;
        int target = Math.min(lastPosition, items.getItemCount() - 1);
        mGridView.post(() -> {
            RecyclerView.ViewHolder holder = mGridView.findViewHolderForAdapterPosition(target);
            if (holder != null) holder.itemView.requestFocus();
            else mGridView.requestFocus();
        });
    }

    private void updateHeader() {
        int size = items.getItemCount();
        if (size == 0 && delMode) {
            delMode = false;
            setEditing(false);
        }
        count.setText(size + " 部");
        edit.setText(delMode ? "完成" : "管理");
        edit.setSelected(delMode);
        hint.setText(delMode ? "确认删除所选影片　·　返回退出管理" : "长按确认搜索同名影片");
        for (View v : new View[]{edit, clear, hint, mGridView}) v.setVisibility(size == 0 ? View.GONE : View.VISIBLE);
        findViewById(R.id.libraryEmpty).setVisibility(size == 0 ? View.VISIBLE : View.GONE);
        if (size == 0) {
            lastPosition = 0;
            findViewById(R.id.libraryBack).requestFocusFromTouch();
        }
    }

    private void toggleEditing() {
        delMode = !delMode;
        setEditing(delMode);
        items.notifyDataSetChanged();
    }

    @Override public void onBackPressed() {
        if (delMode) {
            toggleEditing();
            focusCard();
        } else super.onBackPressed();
    }

    @Override protected void onDestroy() {
        if (items != null) items.unregisterAdapterDataObserver(observer);
        super.onDestroy();
    }
}
