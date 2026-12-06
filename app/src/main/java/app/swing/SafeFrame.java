package app.swing;

import android.content.Context;
import android.graphics.Insets;
import android.os.Build;
import android.view.View;
import android.view.WindowInsets;
import android.widget.FrameLayout;

/** Holds the game inside the safe area (system bars, camera cutout) and keeps a landscape shape.
 *  Android 16 apps are drawn edge to edge and may be resized or rotated on tablets/foldables, so the game
 *  never assumes the whole window is its canvas: it takes the largest landscape box that fits. */
public class SafeFrame extends FrameLayout {
    public static final float MIN_ASPECT = 1.6f;
    public int insL, insT, insR, insB;

    public SafeFrame(Context c) { super(c); setBackgroundColor(0xFF0B1020); }

    /** Largest w/h box inside (aw, ah) whose aspect is at least MIN_ASPECT. Returns {w, h}. */
    public static int[] fit(int aw, int ah) {
        if (aw <= 0 || ah <= 0) return new int[]{Math.max(0, aw), Math.max(0, ah)};
        if ((float) aw / ah >= MIN_ASPECT) return new int[]{aw, ah};
        return new int[]{aw, Math.round(aw / MIN_ASPECT)};
    }

    public void setSafeInsets(int l, int t, int r, int b) { insL = l; insT = t; insR = r; insB = b; requestLayout(); }

    @Override public WindowInsets onApplyWindowInsets(WindowInsets in) {
        if (Build.VERSION.SDK_INT >= 30) {
            Insets i = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            setSafeInsets(i.left, i.top, i.right, i.bottom);
        } else {
            setSafeInsets(in.getSystemWindowInsetLeft(), in.getSystemWindowInsetTop(), in.getSystemWindowInsetRight(), in.getSystemWindowInsetBottom());
        }
        return in;
    }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        int W = MeasureSpec.getSize(wSpec), H = MeasureSpec.getSize(hSpec);
        setMeasuredDimension(W, H);
        int aw = Math.max(0, W - insL - insR), ah = Math.max(0, H - insT - insB);
        int[] f = fit(aw, ah);
        for (int i = 0; i < getChildCount(); i++) getChildAt(i).measure(MeasureSpec.makeMeasureSpec(f[0], MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(f[1], MeasureSpec.EXACTLY));
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int W = r - l, H = b - t;
        int aw = Math.max(0, W - insL - insR), ah = Math.max(0, H - insT - insB);
        int[] f = fit(aw, ah);
        int x = insL + (aw - f[0]) / 2, y = insT + (ah - f[1]) / 2;
        for (int i = 0; i < getChildCount(); i++) getChildAt(i).layout(x, y, x + f[0], y + f[1]);
    }
}
