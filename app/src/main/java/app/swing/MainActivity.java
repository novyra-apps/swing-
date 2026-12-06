package app.swing;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;

public class MainActivity extends Activity {
    private GameView v;
    private SafeFrame frame;
    @Override protected void onPause() { super.onPause(); if (v != null) v.pause(); }
    @Override protected void onResume() { super.onResume(); if (v != null) v.onActivityResume(); hideBars(); }
    @Override public void onBackPressed() { if (v == null || !v.onBack()) super.onBackPressed(); }
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        AdsManager.getInstance().init(this);
        v = new GameView(this);
        frame = new SafeFrame(this);
        frame.addView(v);
        setContentView(frame);
        hideBars();
    }
    @Override public void onWindowFocusChanged(boolean focus) { super.onWindowFocusChanged(focus); if (focus) hideBars(); }
    private void hideBars() {
        Window w = getWindow();
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController c = w.getInsetsController();
            if (c != null) { c.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars()); c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE); }
        } else {
            frame.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        }
    }
}
