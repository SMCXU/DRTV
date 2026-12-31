package com.github.tvbox.osc.util;

import com.github.tvbox.osc.bean.MovieSort.SortData;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Build a fresh display tree without modifying cached API rows. */
public final class SiteCategories {
    private SiteCategories() {}

    static List<SortData> group(String source, List<SortData> rows) {
        Map<String, SortData> byId = new LinkedHashMap<>();
        Map<String, String> ids = new LinkedHashMap<>();
        for (SortData row : rows) {
            SortData copy = new SortData(row.id, row.name);
            copy.flag = row.flag;
            copy.sort = row.sort;
            byId.put(row.id, copy);
            ids.put(row.name, row.id);
        }
        List<SortData> roots = new ArrayList<>();
        for (SortData row : rows) {
            String parent = row.parentId;
            if (parent == null || parent.isEmpty()) parent = infer(row.name, ids);
            SortData root = byId.get(parent);
            if (root == null || "0".equals(parent) || row.id.equals(parent)) {
                roots.add(byId.get(row.id));
            } else {
                root.children.put(row.id, row.name);
            }
        }
        // The other providers return empty or nearly empty parent pages.
        for (SortData root : roots) root.nativeParent = "builtin_jl".equals(source);
        return roots;
    }

    private static String infer(String name, Map<String,String> ids) {
        if (name.matches("电影|连续剧|电视剧|综艺|动漫|短剧|爽文短剧|体育赛事")) return null;
        if (name.endsWith("综艺") || name.equals("演唱会")) return ids.get("综艺");
        if (name.endsWith("动漫") || name.equals("漫剧")) return ids.get("动漫");
        if (name.matches("足球|篮球|斯诺克|网球")) return ids.get("体育赛事");
        if (name.matches("女频恋爱|反转爽剧|古装仙侠|年代穿越|脑洞悬疑|现代都市|.*短剧"))
            return ids.get(ids.containsKey("短剧") ? "短剧" : "爽文短剧");
        if (name.endsWith("剧")) return ids.get(ids.containsKey("连续剧") ? "连续剧" : "电视剧");
        if (name.endsWith("片") || name.endsWith("电影") || name.contains("伦理")) return ids.get("电影");
        return null;
    }
}
