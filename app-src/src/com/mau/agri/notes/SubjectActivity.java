package com.mau.agri.notes;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SubjectActivity extends Activity {
    private final ExecutorService pool = Executors.newFixedThreadPool(2);
    private final Handler ui = new Handler(Looper.getMainLooper());
    private String base = "";

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        String raw = getIntent().getStringExtra("subject");
        JSONObject subject;
        try { subject = new JSONObject(raw); } catch (Exception e) { finish(); return; }
        String subjectTitle = subject.optString("title");
        base = getIntent().getStringExtra("base");
        if (base == null) base = "";
        if (base.isEmpty()) { try { base = new JSONObject(Store.cachedIndex(this)).optString("base"); } catch (Exception ignored) {} }

        LinearLayout root = Ui.col(this);
        root.setBackgroundColor(Ui.SURFACE);

        LinearLayout header = Ui.row(this);
        header.setBackgroundColor(Ui.PRIMARY);
        header.setPadding(Ui.dp(this, 12), Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 16));
        TextView back = Ui.text(this, "‹", 30, Color.WHITE, false);
        back.setGravity(Gravity.CENTER);
        back.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 8), Ui.dp(this, 6));
        back.setOnClickListener(v -> finish());
        header.addView(back);
        LinearLayout titles = Ui.col(this);
        titles.setPadding(Ui.dp(this, 6), 0, 0, 0);
        titles.addView(Ui.text(this, subjectTitle, 19, Color.WHITE, true));
        JSONArray files = subject.optJSONArray("files");
        int n = files == null ? 0 : files.length();
        TextView sub = Ui.text(this, n + " ملف", 12, Ui.PRIMARY_LIGHT, false);
        sub.setPadding(0, Ui.dp(this, 3), 0, 0);
        titles.addView(sub);
        header.addView(titles, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(header, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ScrollView sc = new ScrollView(this);
        LinearLayout list = Ui.col(this);
        list.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 20));
        sc.addView(list);
        root.addView(sc, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);

        if (files == null) return;
        for (int i = 0; i < files.length(); i++) {
            JSONObject f = files.optJSONObject(i);
            if (f == null) continue;
            list.addView(row(i + 1, f));
        }
    }

    private View row(int num, final JSONObject f) {
        final String name = f.optString("file");
        final String title = f.optString("title");
        final long size = f.optLong("size");

        LinearLayout card = Ui.row(this);
        card.setBackground(Ui.round(Ui.CARD, 16, this));
        card.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        card.setElevation(Ui.dp(this, 1));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.setMargins(0, 0, 0, Ui.dp(this, 10));
        card.setLayoutParams(clp);

        TextView badge = Ui.text(this, String.valueOf(num), 14, Ui.PRIMARY, true);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(Ui.round(0xFFE8F5E7, 14, this));
        card.addView(badge, new LinearLayout.LayoutParams(Ui.dp(this, 34), Ui.dp(this, 34)));

        LinearLayout mid = Ui.col(this);
        mid.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 8), 0);
        TextView t = Ui.text(this, title, 14, Ui.TEXT, true);
        TextView s = Ui.text(this, Ui.size(size), 11, Ui.TEXT_DIM, false);
        s.setPadding(0, Ui.dp(this, 3), 0, 0);
        final ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        pb.setMax(100);
        pb.setVisibility(View.GONE);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 4));
        plp.setMargins(0, Ui.dp(this, 8), 0, 0);
        mid.addView(t);
        mid.addView(s);
        mid.addView(pb, plp);
        card.addView(mid, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final TextView state = Ui.text(this, "", 12, Ui.PRIMARY, true);
        card.addView(state);

        final File file = Store.file(this, name);
        final Runnable setState = () -> {
            if (file.exists() && file.length() > 0) {
                state.setText("مفتوح ✓");
                state.setTextColor(Ui.TEXT_DIM);
            } else {
                state.setText("تحميل ⤓");
                state.setTextColor(Ui.PRIMARY);
            }
        };
        setState.run();

        card.setOnClickListener(v -> {
            if (file.exists() && file.length() > 0) { open(file, title); return; }
            if (base == null || base.isEmpty()) { Toast.makeText(this, "مفيش رابط للملف", Toast.LENGTH_SHORT).show(); return; }
            pb.setVisibility(View.VISIBLE);
            pb.setProgress(0);
            state.setText("…");
            state.setTextColor(Ui.TEXT_DIM);
            v.setEnabled(false);
            final String url = base + name;
            pool.execute(() -> {
                try {
                    Store.download(this, url, file, percent -> ui.post(() -> { if (percent >= 0) pb.setProgress(percent); }));
                    ui.post(() -> {
                        pb.setVisibility(View.GONE);
                        v.setEnabled(true);
                        setState.run();
                        open(file, title);
                    });
                } catch (final Exception e) {
                    ui.post(() -> {
                        pb.setVisibility(View.GONE);
                        v.setEnabled(true);
                        setState.run();
                        Toast.makeText(this, "فشل التحميل، جرّب تاني", Toast.LENGTH_LONG).show();
                    });
                }
            });
        });
        return card;
    }

    private void open(File file, String title) {
        Intent i = new Intent(this, PdfActivity.class);
        i.putExtra("path", file.getAbsolutePath());
        i.putExtra("title", title);
        startActivity(i);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        pool.shutdownNow();
    }
}
