package com.github.catvod.crawler;







import java.util.Map;


// Direct-source build: no downloading or executing external plugin code.
public class JsLoader {
    public static void destroy() {  }
    public synchronized void clear() {  }
    public static void stopAll() {  }
    public synchronized Spider getSpider(String key, String api, String ext, String jar) { return new SpiderNull(); }
    public Object[] proxyInvoke(Map<String, String> params) { return null; }
}
