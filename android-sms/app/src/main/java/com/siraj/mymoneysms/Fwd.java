package com.siraj.mymoneysms;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import org.json.JSONArray;
import org.json.JSONObject;

/** Sends SMS text to the private Inbox link. Failed sends are kept and retried. */
class Fwd {
    static SharedPreferences sp(Context c) { return c.getSharedPreferences("m", Context.MODE_PRIVATE); }

    static String link(Context c) { return sp(c).getString("link", ""); }

    static synchronized void queue(Context c, String from, String body) {
        try {
            JSONArray q = new JSONArray(sp(c).getString("q", "[]"));
            JSONObject o = new JSONObject();
            o.put("f", from); o.put("b", body);
            q.put(o);
            while (q.length() > 200) q.remove(0);
            sp(c).edit().putString("q", q.toString()).apply();
        } catch (Exception e) { }
    }

    static boolean post(Context c, String from, String body) {
        String link = link(c);
        if (link.isEmpty()) return false;
        HttpURLConnection h = null;
        try {
            String u = link.replace("{sms_number}", URLEncoder.encode(from == null ? "" : from, "UTF-8"));
            h = (HttpURLConnection) new URL(u).openConnection();
            h.setRequestMethod("POST");
            h.setConnectTimeout(15000); h.setReadTimeout(20000);
            h.setDoOutput(true);
            h.setRequestProperty("Content-Type", "text/plain; charset=utf-8");
            OutputStream os = h.getOutputStream();
            os.write(body.getBytes("UTF-8")); os.close();
            int code = h.getResponseCode();
            return code >= 200 && code < 300;
        } catch (Exception e) {
            return false;
        } finally { if (h != null) h.disconnect(); }
    }

    /** Send one message now; if it fails keep it for later. Then retry anything waiting. */
    static void send(Context c, String from, String body) {
        boolean ok = post(c, from, body);
        if (ok) sp(c).edit().putLong("last", System.currentTimeMillis()).putString("lastmsg", body).apply();
        else queue(c, from, body);
        if (ok) flush(c);
    }

    static synchronized void flush(Context c) {
        try {
            JSONArray q = new JSONArray(sp(c).getString("q", "[]"));
            if (q.length() == 0) return;
            JSONArray keep = new JSONArray();
            boolean down = false;
            for (int i = 0; i < q.length(); i++) {
                JSONObject o = q.getJSONObject(i);
                if (!down && post(c, o.optString("f"), o.optString("b"))) {
                    sp(c).edit().putLong("last", System.currentTimeMillis()).apply();
                } else { down = true; keep.put(o); }
            }
            sp(c).edit().putString("q", keep.toString()).apply();
        } catch (Exception e) { }
    }

    static int waiting(Context c) {
        try { return new JSONArray(sp(c).getString("q", "[]")).length(); } catch (Exception e) { return 0; }
    }
}
