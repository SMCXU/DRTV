package com.github.catvod.crawler;



import org.json.JSONObject;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import dalvik.system.DexClassLoader;

// Direct-source build: no downloading or executing external plugin code.
public class JarLoader {
    public boolean load(String cache) { return false; }
    public void setRecentJarKey(String key) {  }
    public void loadLiveJar(String jar) {  }
    public void clear() {  }
    public void parseJar(String key, String jar) {  }
    public DexClassLoader dex(String jar) { return null; }
    public Spider getSpider(String key, String api, String ext, String jar) { return new SpiderNull(); }
    public void searchDanmuUi(String name, String episode, boolean longClick) {  }
    public boolean hasDanmuSearchUi() { return false; }
    public JSONObject jsonExt(String key, LinkedHashMap<String, String> jxs, String url) { return null; }
    public JSONObject jsonExtMix(String flag, String key, String name, LinkedHashMap<String, HashMap<String, String>> jxs, String url) { return null; }
    public Object[] proxyInvoke(Map<String, String> params) { return null; }
}
