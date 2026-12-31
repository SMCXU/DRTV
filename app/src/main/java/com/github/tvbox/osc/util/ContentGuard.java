package com.github.tvbox.osc.util;

import android.app.Activity;
import android.app.Application;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.WindowManager;

import com.github.tvbox.osc.bean.Movie;
import com.github.tvbox.osc.bean.MovieSort;
import com.github.tvbox.osc.bean.VodInfo;
import com.github.tvbox.osc.player.MusicPlaybackService;
import com.orhanobut.hawk.Hawk;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class ContentGuard implements Application.ActivityLifecycleCallbacks {
    private static volatile boolean open;
    private static SharedPreferences blocked;
    private static final ConcurrentHashMap<String, Set<String>> categories = new ConcurrentHashMap<>();
    private int started;

    public static void install(Application app) {
        Hawk.delete(HawkConfig.SHOW_ETHICS_CATEGORY);
        blocked = app.getSharedPreferences("restricted_ids", 0);
        app.registerActivityLifecycleCallbacks(new ContentGuard());
    }

    public static boolean unlocked() { return open; }
    public static void unlock() { open = true; }
    public static void lock() { open = false; }

    public static void index(String source, List<MovieSort.SortData> list) {
        if (source == null || list == null || list.isEmpty()) return;
        Set<String> ids = new HashSet<>();
        for (MovieSort.SortData item : list) {
            if (RestrictedLabels.matches(source, item.name)) ids.add(item.id);
        }
        ids.remove(null);
        ids.remove("");
        ids.remove("0");
        boolean changed;
        do {
            changed = false;
            for (MovieSort.SortData item : list) {
                if (ids.contains(item.parentId) && item.id != null && !item.id.isEmpty()
                        && !"0".equals(item.id)) changed |= ids.add(item.id);
            }
        } while (changed);
        categories.put(source, ids);
    }

    public static boolean category(String source, String id) {
        Set<String> ids = source == null ? null : categories.get(source);
        return ids == null ? RestrictedLabels.knownCategory(source, id) : ids.contains(id);
    }

    public static void markRestricted(String source, String id) {
        if (source == null || source.isEmpty() || id == null || id.isEmpty() || "0".equals(id)) return;
        String key = source.length() + ":" + source + id;
        if (!blocked.contains(key)) blocked.edit().putBoolean(key, true).apply();
    }

    // Collections may contain only the source and ID. Remember positive matches across restarts.
    public static boolean restricted(String source, String id, int tid, String type, String name) {
        boolean match = RestrictedLabels.matches(source, type) || RestrictedLabels.matches(source, name)
                || (tid > 0 && category(source, String.valueOf(tid)));
        if (source == null || source.isEmpty() || id == null || id.isEmpty() || "0".equals(id)) return match;
        String key = source.length() + ":" + source + id;
        if (blocked.contains(key)) return true;
        if (match) markRestricted(source, id);
        return match;
    }

    public static boolean hidden(VodInfo info) {
        return info != null && restricted(info.sourceKey, info.id, info.tid, info.type, info.name) && !open;
    }

    public static boolean restricted(String source, Movie.Video video) {
        String key = video.sourceKey == null || video.sourceKey.isEmpty() ? source : video.sourceKey;
        if (RestrictedLabels.matches(key, video.genre) || RestrictedLabels.matches(key, video.tag)) {
            markRestricted(key, video.id);
            return true;
        }
        return restricted(key, video.id, video.tid, video.type, video.name);
    }

    public static ArrayList<Movie.Video> visible(String source, List<Movie.Video> list) {
        ArrayList<Movie.Video> result = new ArrayList<>();
        for (Movie.Video v : list) {
            if (v != null && (!restricted(source, v) || open)) result.add(v);
        }
        return result;
    }

    @Override public void onActivityStarted(Activity a) { started++; }
    @Override public void onActivityStopped(Activity a) {
        if (--started == 0 && open && !a.isChangingConfigurations()) {
            lock();
            a.stopService(new Intent(a, MusicPlaybackService.class));
            a.finishAffinity();
        }
    }
    @Override public void onActivityResumed(Activity a) {
        if (open) a.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
    }
    @Override public void onActivityPaused(Activity a) {}
    @Override public void onActivityCreated(Activity a, Bundle b) {}
    @Override public void onActivityDestroyed(Activity a) {}
    @Override public void onActivitySaveInstanceState(Activity a, Bundle b) {}
}
