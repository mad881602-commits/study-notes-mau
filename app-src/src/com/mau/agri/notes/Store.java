package com.mau.agri.notes;

import android.content.Context;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

final class Store {
    static final String INDEX_URL = "https://raw.githubusercontent.com/mad881602-commits/study-notes-mau/main/files.json";
    private static final String PREF = "agri";
    private static final String KEY_INDEX = "index_json";

    static File dir(Context c) {
        File d = new File(c.getFilesDir(), "pdfs");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    static File file(Context c, String name) {
        return new File(dir(c), name);
    }

    static String cachedIndex(Context c) {
        return c.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY_INDEX, null);
    }

    static void saveIndex(Context c, String json) {
        c.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString(KEY_INDEX, json).apply();
    }

    static String fetchIndex() throws Exception {
        HttpURLConnection con = (HttpURLConnection) new URL(INDEX_URL).openConnection();
        con.setConnectTimeout(15000);
        con.setReadTimeout(20000);
        con.setRequestProperty("Cache-Control", "no-cache");
        try {
            if (con.getResponseCode() != 200) throw new Exception("HTTP " + con.getResponseCode());
            InputStream in = con.getInputStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close();
            String s = new String(out.toByteArray(), "UTF-8");
            new JSONObject(s);
            return s;
        } finally {
            con.disconnect();
        }
    }

    static void download(Context c, String url, File out, Progress p) throws Exception {
        File tmp = new File(out.getPath() + ".part");
        HttpURLConnection con = (HttpURLConnection) new URL(url).openConnection();
        con.setConnectTimeout(20000);
        con.setReadTimeout(30000);
        con.connect();
        try {
            int code = con.getResponseCode();
            if (code != 200) throw new Exception("HTTP " + code);
            long total = con.getContentLength();
            InputStream in = con.getInputStream();
            FileOutputStream fos = new FileOutputStream(tmp);
            byte[] buf = new byte[16384];
            long done = 0;
            int n;
            while ((n = in.read(buf)) > 0) {
                fos.write(buf, 0, n);
                done += n;
                if (p != null) p.onProgress(total > 0 ? (int) (done * 100 / total) : -1);
            }
            fos.flush();
            fos.close();
            in.close();
            if (out.exists()) out.delete();
            if (!tmp.renameTo(out)) throw new Exception("rename failed");
        } finally {
            con.disconnect();
        }
    }

    interface Progress {
        void onProgress(int percent);
    }
}
