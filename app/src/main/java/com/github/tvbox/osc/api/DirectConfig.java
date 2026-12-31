package com.github.tvbox.osc.api;

import com.github.tvbox.osc.util.HawkConfig;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import okhttp3.HttpUrl;

/** Only data fields needed for direct playback may cross the subscription boundary. */
public final class DirectConfig {
    private DirectConfig() {}

    public static boolean allowed(String url) {
        return HawkConfig.BUILTIN_API.equals(url) || https(url);
    }

    private static boolean https(String url) {
        if (url == null || !url.startsWith("https://")) return false;
        HttpUrl parsed = HttpUrl.parse(url);
        return parsed != null && parsed.isHttps() && parsed.username().isEmpty()
                && parsed.password().isEmpty();
    }

    private static JsonObject fields(JsonObject src, String... keys) {
        JsonObject out = new JsonObject();
        for (String key : keys) if (src.has(key)) out.add(key, src.get(key));
        return out;
    }

    static boolean live(JsonObject line) {
        if (line.has("type") && line.get("type").getAsInt() != 0) return false;
        if (!line.has("url") || line.has("jar") || line.has("api")) return false;
        String url = line.get("url").getAsString();
        return "asset://satellite.json".equals(url) || https(url);
    }

    static JsonObject filter(JsonObject raw, boolean vod) {
        JsonObject out = new JsonObject();
        if (vod) {
            JsonArray sites = new JsonArray();
            for (JsonElement item : raw.getAsJsonArray("sites")) {
                JsonObject site = item.getAsJsonObject();
                if (!site.has("key") || !site.has("type") || !site.has("api")) continue;
                int type = site.get("type").getAsInt();
                if ((type != 0 && type != 1) || !https(site.get("api").getAsString())) continue;
                sites.add(fields(site, "key", "name", "type", "api", "categories",
                        "searchable", "quickSearch", "changeable", "filterable"));
            }
            if (sites.size() == 0) throw new IllegalArgumentException("没有 HTTPS 直连站点");
            out.add("sites", sites);
        }
        JsonArray lives = new JsonArray();
        if (raw.has("lives")) {
            for (JsonElement item : raw.getAsJsonArray("lives")) {
                JsonObject line = item.getAsJsonObject();
                if (live(line)) lives.add(fields(line, "name", "url", "type"));
            }
        }
        if (lives.size() > 0) out.add("lives", lives);
        else if (!vod) throw new IllegalArgumentException("没有可用直播配置");
        return out;
    }
}
