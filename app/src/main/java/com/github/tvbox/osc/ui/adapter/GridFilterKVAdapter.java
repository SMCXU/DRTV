package com.github.tvbox.osc.ui.adapter;

import com.chad.library.adapter.base.BaseQuickAdapter;
import com.chad.library.adapter.base.BaseViewHolder;
import com.github.tvbox.osc.R;

import java.util.ArrayList;

public class GridFilterKVAdapter extends BaseQuickAdapter<String, BaseViewHolder> {
    private int checkedIndex = -1;

    public int getCheckedIndex() {
        return checkedIndex;
    }

    public void setCheckedIndex(int index) {
        int previous = checkedIndex;
        checkedIndex = index;
        if (previous >= 0) notifyItemChanged(previous);
        if (index >= 0) notifyItemChanged(index);
    }

    public GridFilterKVAdapter() {
        super(R.layout.item_grid_filter_value, new ArrayList<>());
    }

    @Override
    protected void convert(BaseViewHolder helper, String item) {
        boolean checked = helper.getLayoutPosition() == checkedIndex;
        helper.itemView.setSelected(checked);
        helper.setText(R.id.filterValue, item);
        helper.setTextColor(R.id.filterValue, helper.itemView.getResources().getColor(
                checked ? R.color.tv_accent : android.R.color.white));
    }
}