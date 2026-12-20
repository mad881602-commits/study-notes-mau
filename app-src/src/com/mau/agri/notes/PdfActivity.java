package com.mau.agri.notes;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.File;

public class PdfActivity extends Activity {
    private PdfView view;
    private TextView counter;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        String path = getIntent().getStringExtra("path");
        String title = getIntent().getStringExtra("title");

        LinearLayout root = Ui.col(this);
        root.setBackgroundColor(Ui.SURFACE);

        LinearLayout header = Ui.row(this);
        header.setBackgroundColor(Ui.PRIMARY);
        header.setPadding(Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 14));
        TextView close = Ui.text(this, "✕", 18, Color.WHITE, true);
        close.setGravity(Gravity.CENTER);
        close.setOnClickListener(v -> finish());
        header.addView(close, new LinearLayout.LayoutParams(Ui.dp(this, 32), Ui.dp(this, 32)));
        TextView t = Ui.text(this, title == null ? "" : title, 15, Color.WHITE, true);
        t.setPadding(Ui.dp(this, 10), 0, 0, 0);
        header.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        counter = Ui.text(this, "", 12, Ui.PRIMARY_LIGHT, false);
        header.addView(counter);
        root.addView(header, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        view = new PdfView(this);
        view.setOnPageListener((page, count) -> counter.setText(page + " / " + count));
        root.addView(view, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);

        try {
            view.open(new File(path));
        } catch (Exception e) {
            TextView err = Ui.text(this, "مش قادر أفتح الملف", 15, Ui.TEXT, true);
            err.setGravity(Gravity.CENTER);
            root.addView(err, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (view != null) view.close();
    }
}
