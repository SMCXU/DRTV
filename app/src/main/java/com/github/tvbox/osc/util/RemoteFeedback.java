package com.github.tvbox.osc.util;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.SoundPool;
import android.os.Build;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;

import com.github.tvbox.osc.BuildConfig;
import com.github.tvbox.osc.R;
import com.orhanobut.hawk.Hawk;

/** One small, process-wide pool. No audio focus request or volume changes. */
public final class RemoteFeedback {
    private static final String TAG = "RemoteFeedback";
    private static final long REPEAT_INTERVAL_MS = 110;
    private static SoundPool pool;
    private static int move, confirm, back;
    private static boolean enabled;
    private static long lastMove;

    private RemoteFeedback() {}

    @SuppressWarnings("deprecation")
    public static void init(Context context) {
        enabled = Hawk.get(HawkConfig.REMOTE_FEEDBACK, true);
        try {
            if (Build.VERSION.SDK_INT >= 21) {
                AudioAttributes attributes = new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build();
                pool = new SoundPool.Builder().setMaxStreams(2).setAudioAttributes(attributes).build();
            } else {
                pool = new SoundPool(2, AudioManager.STREAM_SYSTEM, 0);
            }
            move = pool.load(context, R.raw.ui_move, 1);
            confirm = pool.load(context, R.raw.ui_confirm, 1);
            back = pool.load(context, R.raw.ui_back, 1);
        } catch (RuntimeException e) {
            if (pool != null) pool.release();
            pool = null;
            Log.w(TAG, "UI sound effects unavailable", e);
        }
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static void setEnabled(boolean value) {
        enabled = value;
        Hawk.put(HawkConfig.REMOTE_FEEDBACK, value);
        if (value) play(confirm, 0.46f);
    }

    private static boolean isConfirm(int key) {
        return key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER
                || key == KeyEvent.KEYCODE_NUMPAD_ENTER || key == KeyEvent.KEYCODE_BUTTON_A;
    }

    public interface Dispatch {
        boolean send(KeyEvent event);
    }

    public static boolean dispatch(Context context, View focus, KeyEvent event, Dispatch target) {
        if (!enabled || pool == null) return target.send(event);
        int key = event.getKeyCode();
        // View.performClick normally plays the system click on release.
        if (event.getAction() == KeyEvent.ACTION_UP && isConfirm(key)
                && focus != null && focus.isSoundEffectsEnabled()) {
            focus.setSoundEffectsEnabled(false);
            try {
                return target.send(event);
            } finally {
                focus.setSoundEffectsEnabled(true);
            }
        }
        boolean handled = target.send(event);
        if (event.getAction() != KeyEvent.ACTION_DOWN || event.isCanceled()) return handled;
        if (key >= KeyEvent.KEYCODE_DPAD_UP && key <= KeyEvent.KEYCODE_DPAD_RIGHT) {
            // Unhandled arrows go to ViewRoot's focus navigation and its own sound.
            if (!handled && Settings.System.getInt(context.getContentResolver(),
                    Settings.System.SOUND_EFFECTS_ENABLED, 0) != 0) return handled;
            long now = SystemClock.uptimeMillis();
            if (event.getRepeatCount() == 0 || now - lastMove >= REPEAT_INTERVAL_MS) {
                lastMove = now;
                play(move, 0.32f);
            }
        } else if (event.getRepeatCount() == 0) {
            if (isConfirm(key) || key == KeyEvent.KEYCODE_MENU) play(confirm, 0.46f);
            else if (key == KeyEvent.KEYCODE_BACK || key == KeyEvent.KEYCODE_BUTTON_B) play(back, 0.42f);
        }
        return handled;
    }

    private static void play(int sample, float volume) {
        if (pool == null || sample == 0) return;
        int stream = pool.play(sample, volume, volume, 1, 0, 1f);
        if (BuildConfig.DEBUG) Log.d(TAG, "sample=" + sample + " stream=" + stream);
    }
}
