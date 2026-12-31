package com.github.tvbox.osc.kids;

import com.github.tvbox.osc.util.ContentGuard;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import com.github.tvbox.osc.bean.VodInfo;
import com.google.gson.Gson;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Only immutable, explicitly approved episodes enter the child catalogue. */
public final class KidsStore {
    final SharedPreferences prefs;
    private final Gson gson = new Gson();
    static final long MIN = 60000L;
    private long today;
    private final SimpleDateFormat date = new SimpleDateFormat("yyyyMMdd", Locale.US);
    static final class Film {
        String name, source, id, line, cover;
        ArrayList<VodInfo.VodSeries> episodes = new ArrayList<>();
        String key() { return "title:" + source.length() + ":" + source + id; }
    }

    public KidsStore(Context context) {
        prefs = context.getSharedPreferences("kids_v1", Context.MODE_PRIVATE);
    }

    public static boolean active(Context c) {
        return c.getSharedPreferences("kids_v1", Context.MODE_PRIVATE).getBoolean("active", false);
    }

    Film find(String key) {
        if (key == null || !key.startsWith("title:")) return null;
        Film f = gson.fromJson(prefs.getString(key, "null"), Film.class);
        return f == null || ContentGuard.restricted(f.source,f.id,0,null,f.name) ? null : f;
    }

    List<Film> films() {
        List<Film> result = new ArrayList<>();
        for (String key : prefs.getAll().keySet()) {
            Film film = find(key);
            if (film != null) result.add(film);
        }
        Collections.sort(result, (a,b) -> Long.compare(prefs.getLong("recent"+b.key(),0),prefs.getLong("recent"+a.key(),0)));
        return result;
    }

    void remove(String key) {
        prefs.edit().remove(key).remove("recent"+key).remove("like"+key)
            .remove("pos"+key).remove("ep"+key).apply();
    }

    void save(Film film) {
        String key = film.key();
        prefs.edit().putString(key,gson.toJson(film)).putLong("pos"+key,0)
            .putInt("ep"+key,0).putLong("recent"+key,System.currentTimeMillis()).apply();
    }

    boolean configured() { return prefs.contains("pin"); }

    private String hash(String pin, byte[] salt) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(pin.toCharArray(),salt,100000,160);
        try {
            return Base64.encodeToString(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1")
                    .generateSecret(spec).getEncoded(), Base64.NO_WRAP);
        } finally { spec.clearPassword(); }
    }

    // Called on a worker thread. The recovery number is shown once only.
    String setup(String pin) throws Exception {
        SecureRandom rng = new SecureRandom();
        byte[] salt = new byte[16];
        rng.nextBytes(salt);
        String recovery = String.format(Locale.US,"%08d",rng.nextInt(100000000));
        if (!prefs.edit().putString("salt",Base64.encodeToString(salt,Base64.NO_WRAP))
                .putString("pin",hash(pin,salt)).putString("recovery",hash(recovery,salt))
                .remove("fail").remove("until").commit()) throw new java.io.IOException();
        return recovery;
    }

    boolean verify(String number, boolean recovery) throws Exception {
        if (locked() > 0) return false;
        String candidate = hash(number, Base64.decode(prefs.getString("salt",""),Base64.DEFAULT));
        boolean ok = MessageDigest.isEqual(candidate.getBytes("UTF-8"),
                prefs.getString(recovery?"recovery":"pin","").getBytes("UTF-8"));
        int fails = ok ? 0 : prefs.getInt("fail",0)+1;
        prefs.edit().putInt("fail",fails).putLong("until",fails>=5?System.currentTimeMillis()+60000:0).commit();
        return ok;
    }

    long locked() { return Math.max(0,prefs.getLong("until",0)-System.currentTimeMillis()); }

    int limit(String key) {
        int fallback = key.equals("daily")?60:key.equals("session")?20:key.equals("break")?10:
                key.equals("end")?24:0;
        return prefs.getInt(key,fallback);
    }

    long used() { return prefs.getLong("day"+today,0); }
    long rest() {
        if (limit("break")==0 || limit("session")==0 || prefs.getLong("streak",0)<limit("session")*MIN) return 0;
        return Math.max(0,limit("break")*MIN - (System.currentTimeMillis()-prefs.getLong("last",0)));
    }

    // Playback deltas come from elapsedRealtime; wall time only defines dates and quiet hours.
    void update(long delta) {
        long now = System.currentTimeMillis();
        long day = Long.parseLong(date.format(new Date(now)));
        long previous = prefs.getLong("date",0);
        today = Math.max(day,previous);
        long last = prefs.getLong("last",0);
        boolean reset = day>previous || (limit("break")>0 && now-last>=limit("break")*MIN);
        if (delta>0 || reset && prefs.getLong("streak",0)>0 || day>previous) {
            SharedPreferences.Editor e = prefs.edit().putLong("date",today);
            if (delta>0) e.putLong("last",now).putLong("day"+today,used()+delta);
            e.putLong("streak",(reset?0:prefs.getLong("streak",0))+delta).apply();
        }
    }

    String blocked() {
        update(0);
        if (System.currentTimeMillis()+2000 < prefs.getLong("last",0)
                || Long.parseLong(date.format(new Date())) < today) return "请家长检查电视时间";
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour<limit("start") || hour>=limit("end")) return "现在是休息时间";
        if (remaining()<=0) return "今天的观影时间用完啦";
        if (rest()>0) return "多肉，休息一下吧";
        return null;
    }

    long remaining() { return Math.max(0,limit("daily")*MIN+prefs.getLong("extra"+today,0)-used()); }
    void extend() {
        prefs.edit().putLong("extra"+today,prefs.getLong("extra"+today,0)+10*MIN).putLong("streak",0).apply();
    }
}
