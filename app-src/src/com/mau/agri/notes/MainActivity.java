package com.mau.agri.notes;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private LinearLayout content;
    private String sectionId = "lectures";
    private JSONObject index;
    private TextView tabLec, tabSec;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout root = Ui.col(this);
        root.setBackgroundColor(Ui.SURFACE);

        LinearLayout header = Ui.col(this);
        header.setBackgroundColor(Ui.PRIMARY);
        header.setPadding(Ui.dp(this, 20), Ui.dp(this, 26), Ui.dp(this, 20), Ui.dp(this, 18));
        TextView title = Ui.text(this, "محاضرات الزراعة", 24, Color.WHITE, true);
        TextView sub = Ui.text(this, "كلية الزراعة – جامعة مطروح", 13, Ui.PRIMARY_LIGHT, false);
        sub.setPadding(0, Ui.dp(this, 6), 0, 0);
        header.addView(title);
        header.addView(sub);
        root.addView(header, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout tabWrap = Ui.row(this);
        tabWrap.setBackground(Ui.round(0xFFE3EFE1, 26, this));
        tabWrap.setPadding(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4));
        LinearLayout.LayoutParams twp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        twp.setMargins(Ui.dp(this, 20), Ui.dp(this, 16), Ui.dp(this, 20), 0);
        tabLec = tab("المحاضرات", "lectures");
        tabSec = tab("السكاشن", "sections");
        tabWrap.addView(tabLec, new LinearLayout.LayoutParams(0, Ui.dp(this, 40), 1f));
        tabWrap.addView(tabSec, new LinearLayout.LayoutParams(0, Ui.dp(this, 40), 1f));
        root.addView(tabWrap, twp);

        ScrollView sc = new ScrollView(this);
        sc.setFillViewport(true);
        content = Ui.col(this);
        content.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 24));
        sc.addView(content, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(sc, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);

        String cached = Store.cachedIndex(this);
        if (cached != null) {
            try { index = new JSONObject(cached); render(); } catch (Exception ignored) { showLoading(); }
        } else {
            showLoading();
        }
        refresh();
    }

    private TextView tab(String label, final String id) {
        TextView t = Ui.text(this, label, 14, Ui.TEXT_DIM, true);
        t.setGravity(Gravity.CENTER);
        t.setOnClickListener(v -> {
            if (!sectionId.equals(id)) { sectionId = id; render(); }
        });
        return t;
    }

    private void showLoading() {
        content.removeAllViews();
        LinearLayout wrap = Ui.col(this);
        wrap.setGravity(Gravity.CENTER);
        wrap.setPadding(0, Ui.dp(this, 60), 0, 0);
        ProgressBar pb = new ProgressBar(this);
        wrap.addView(pb, new LinearLayout.LayoutParams(Ui.dp(this, 42), Ui.dp(this, 42)));
        TextView t = Ui.text(this, "جارٍ تحميل قائمة المواد…", 14, Ui.TEXT_DIM, false);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, Ui.dp(this, 16), 0, 0);
        wrap.addView(t);
        content.addView(wrap);
    }

    private void refresh() {
        final String cached = Store.cachedIndex(this);
        new Thread(() -> {
            try {
                final String fresh = Store.fetchIndex();
                Store.saveIndex(this, fresh);
                runOnUiThread(() -> {
                    try { index = new JSONObject(fresh); render(); } catch (Exception e) { fallback(cached); }
                });
            } catch (final Exception e) {
                runOnUiThread(() -> fallback(cached));
            }
        }).start();
    }

    private void fallback(String cached) {
        if (index != null) return;
        if (cached != null) {
            try { index = new JSONObject(cached); render(); return; } catch (Exception ignored) {}
        }
        content.removeAllViews();
        LinearLayout wrap = Ui.col(this);
        wrap.setGravity(Gravity.CENTER);
        wrap.setPadding(0, Ui.dp(this, 50), 0, 0);
        TextView t = Ui.text(this, "مفيش إنترنت", 15, Ui.TEXT, true);
        t.setGravity(Gravity.CENTER);
        TextView d = Ui.text(this, "اتصل بالنت وافتح التطبيق تاني عشان قائمة المواد تتحمل.", 13, Ui.TEXT_DIM, false);
        d.setGravity(Gravity.CENTER);
        d.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 16));
        TextView btn = Ui.text(this, "إعادة المحاولة", 14, Color.WHITE, true);
        btn.setGravity(Gravity.CENTER);
        btn.setBackground(Ui.round(Ui.PRIMARY, 24, this));
        btn.setPadding(Ui.dp(this, 22), Ui.dp(this, 10), Ui.dp(this, 22), Ui.dp(this, 10));
        btn.setOnClickListener(v -> { showLoading(); refresh(); });
        wrap.addView(t); wrap.addView(d); wrap.addView(btn);
        content.addView(wrap);
    }

    private void render() {
        if (index == null) return;
        boolean lec = sectionId.equals("lectures");
        tabLec.setBackground(lec ? Ui.round(Color.WHITE, 22, this) : null);
        tabLec.setTextColor(lec ? Ui.PRIMARY : Ui.TEXT_DIM);
        tabSec.setBackground(!lec ? Ui.round(Color.WHITE, 22, this) : null);
        tabSec.setTextColor(!lec ? Ui.PRIMARY : Ui.TEXT_DIM);

        content.removeAllViews();
        JSONObject sec = null;
        JSONArray secs = index.optJSONArray("sections");
        if (secs != null) for (int i = 0; i < secs.length(); i++) {
            JSONObject s = secs.optJSONObject(i);
            if (s != null && sectionId.equals(s.optString("id"))) sec = s;
        }
        if (sec == null) return;
        JSONArray subjects = sec.optJSONArray("subjects");
        if (subjects == null) return;

        LinearLayout rows = Ui.col(this);
        rows.setPadding(0, Ui.dp(this, 10), 0, 0);
        LinearLayout currentRow = null;
        for (int i = 0; i < subjects.length(); i++) {
            JSONObject s = subjects.optJSONObject(i);
            if (s == null) continue;
            JSONArray files = s.optJSONArray("files");
            int count = files == null ? 0 : files.length();
            View card = card(s.optString("emoji"), s.optString("title"), count + " ملف", s);
            if (i % 2 == 0) {
                currentRow = Ui.row(this);
                currentRow.setBaselineAligned(false);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rlp.setMargins(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
                rows.addView(currentRow, rlp);
            }
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
            clp.setMargins(Ui.dp(this, 6), 0, Ui.dp(this, 6), 0);
            currentRow.addView(card, clp);
        }
        content.addView(rows);
    }

    private View card(String emoji, String name, String count, JSONObject subject) {
        LinearLayout c = Ui.col(this);
        c.setBackground(Ui.round(Ui.CARD, 20, this));
        c.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14));
        c.setElevation(Ui.dp(this, 2));
        c.setClickable(true);

        TextView ic = Ui.text(this, emoji == null || emoji.isEmpty() ? "📘" : emoji, 24, Ui.PRIMARY, false);
        ic.setGravity(Gravity.CENTER);
        ic.setBackground(Ui.round(0xFFE8F5E7, 18, this));
        c.addView(ic, new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44)));

        TextView t = Ui.text(this, name, 15, Ui.TEXT, true);
        t.setPadding(0, Ui.dp(this, 12), 0, 0);
        TextView s = Ui.text(this, count, 12, Ui.TEXT_DIM, false);
        s.setPadding(0, Ui.dp(this, 3), 0, 0);
        c.addView(t);
        c.addView(s);

        c.setOnClickListener(v -> {
            Intent i = new Intent(this, SubjectActivity.class);
            i.putExtra("subject", subject.toString());
            i.putExtra("section", sectionId);
            i.putExtra("base", index.optString("base"));
            startActivity(i);
        });
        return c;
    }
}
