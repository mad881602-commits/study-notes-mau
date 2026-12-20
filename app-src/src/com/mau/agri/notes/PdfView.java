package com.mau.agri.notes;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.pdf.PdfRenderer;
import android.os.ParcelFileDescriptor;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class PdfView extends View {
    private PdfRenderer renderer;
    private int pageCount;
    private float[] aspect;      // height/width per page
    private float zoom = 1f;
    private float scrollY = 0f;
    private final Map<Integer, Bitmap> cache = new HashMap<>();
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint bg = new Paint();
    private GestureDetector gestures;
    private ScaleGestureDetector scaler;
    private int currentPage = 0;
    private OnPageListener listener;

    public interface OnPageListener { void onPage(int page, int count); }

    public PdfView(Context c) { super(c); init(c); }
    public PdfView(Context c, AttributeSet a) { super(c, a); init(c); }

    private void init(Context c) {
        setBackgroundColor(0xFFEDEFEA);
        gestures = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onScroll(MotionEvent e1, MotionEvent e2, float dx, float dy) {
                scrollY += dy;
                clampScroll();
                invalidate();
                return true;
            }
            @Override public boolean onDoubleTap(MotionEvent e) {
                zoom = zoom > 1.5f ? 1f : 2f;
                rebuild();
                return true;
            }
        });
        scaler = new ScaleGestureDetector(c, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScale(ScaleGestureDetector d) {
                zoom = Math.max(1f, Math.min(4f, zoom * d.getScaleFactor()));
                rebuild();
                return true;
            }
        });
    }

    public void setOnPageListener(OnPageListener l) { listener = l; }

    public void open(File file) throws Exception {
        ParcelFileDescriptor fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
        renderer = new PdfRenderer(fd);
        pageCount = renderer.getPageCount();
        aspect = new float[pageCount];
        for (int i = 0; i < pageCount; i++) {
            PdfRenderer.Page p = renderer.openPage(i);
            aspect[i] = p.getHeight() / (float) Math.max(1, p.getWidth());
            p.close();
        }
        post(() -> { rebuild(); });
    }

    private float pageWidth() { return getWidth() * zoom; }

    private float pageHeight(int i) { return pageWidth() * aspect[i]; }

    private float totalHeight() {
        float h = 0;
        for (int i = 0; i < pageCount; i++) h += pageHeight(i) + dp(10);
        return h;
    }

    private int dp(float v) { return Ui.dp(getContext(), v); }

    private void clampScroll() {
        float max = Math.max(0, totalHeight() - getHeight());
        if (scrollY < 0) scrollY = 0;
        if (scrollY > max) scrollY = max;
    }

    private void rebuild() {
        for (Bitmap b : cache.values()) b.recycle();
        cache.clear();
        clampScroll();
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        rebuild();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (renderer == null || pageCount == 0) return;
        float y = -scrollY;
        float w = pageWidth();
        int firstVisible = -1;
        for (int i = 0; i < pageCount; i++) {
            float ph = pageHeight(i);
            if (y + ph >= 0 && y <= getHeight()) {
                if (firstVisible < 0) firstVisible = i;
                Bitmap b = bitmapFor(i, (int) w);
                if (b != null) {
                    RectF dst = new RectF(0, y, w, y + ph);
                    canvas.drawBitmap(b, new Rect(0, 0, b.getWidth(), b.getHeight()), dst, paint);
                }
            }
            y += ph + dp(10);
            if (y > getHeight()) break;
        }
        if (firstVisible >= 0 && firstVisible != currentPage) {
            currentPage = firstVisible;
            if (listener != null) listener.onPage(currentPage + 1, pageCount);
        }
    }

    private Bitmap bitmapFor(int index, int width) {
        Bitmap b = cache.get(index);
        if (b != null && !b.isRecycled()) return b;
        try {
            PdfRenderer.Page p = renderer.openPage(index);
            int w = Math.max(200, Math.min(width, 2000));
            int h = (int) (w * aspect[index]);
            Bitmap bm = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            bm.eraseColor(Color.WHITE);
            p.render(bm, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
            p.close();
            if (cache.size() > 4) {
                Integer oldest = cache.keySet().iterator().next();
                Bitmap old = cache.remove(oldest);
                if (old != null) old.recycle();
            }
            cache.put(index, bm);
            return bm;
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        scaler.onTouchEvent(e);
        if (!scaler.isInProgress()) gestures.onTouchEvent(e);
        return true;
    }

    public void close() {
        for (Bitmap b : cache.values()) b.recycle();
        cache.clear();
        if (renderer != null) { renderer.close(); renderer = null; }
    }
}
