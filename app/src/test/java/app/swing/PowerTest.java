package app.swing;

import static org.junit.Assert.*;
import android.graphics.*;
import android.view.MotionEvent;
import android.view.View;
import androidx.test.core.app.ApplicationProvider;
import java.io.FileOutputStream;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34)
public class PowerTest {
    static int ms(int s) { return View.MeasureSpec.makeMeasureSpec(s, View.MeasureSpec.EXACTLY); }
    Bitmap bmp = Bitmap.createBitmap(960, 540, Bitmap.Config.ARGB_8888);
    Canvas cv = new Canvas(bmp);
    void shot(GameView v, String name) throws Exception {
        v.draw(cv);
        try (FileOutputStream f = new FileOutputStream(name)) { bmp.compress(Bitmap.CompressFormat.JPEG, 90, f); }
    }
    GameView play(int level) {
        GameView v = new GameView(ApplicationProvider.getApplicationContext());
        v.measure(ms(960), ms(540)); v.layout(0, 0, 960, 540);
        v.startLevel(level); v.draw(cv); return v;
    }
    void ev(GameView v, int a, float x) { v.onTouchEvent(MotionEvent.obtain(0, 0, a, x, 300, 0)); }

    @Test public void everyLevelHasPlaneStars() {
        for (int l = 1; l <= 60; l++) { World w = World.make(l); int n = 0; for (World.Star s : w.stars) if (s.plane) n++; assertTrue("level " + l, n >= 2); }
    }

    @Test public void planeStarGivesGlideWithoutFalling() throws Exception {
        World w = World.make(5); w.reset();
        World.Star s = null; for (World.Star q : w.stars) if (q.plane) { s = q; break; }
        int seq0 = w.planeSeq, np = 0; for (World.Star q : w.stars) if (q.plane) np++;
        w.rope = null; w.px = s.x; w.py = s.y; w.vx = 100; w.vy = 400;
        w.step(World.DT);
        assertTrue("dbg planeT=" + w.planeT + " dead=" + w.dead + " got=" + s.got + " px=" + w.px + " py=" + w.py + " sx=" + s.x + " sy=" + s.y + " pickR=" + w.pickR, w.planeT > 2f); assertEquals("seq0=" + seq0 + " nplane=" + np, seq0 + 1, w.planeSeq);
        for (int i = 0; i < 240; i++) w.step(World.DT);
        float y0 = w.py;
        for (int i = 0; i < 240; i++) w.step(World.DT);
        assertTrue("no fall: " + (w.py - y0), Math.abs(w.py - y0) < 25f);
        assertTrue(w.vx >= 250f);
        assertFalse(w.press());
        for (int i = 0; i < 400; i++) w.step(World.DT);
        assertEquals(0f, w.planeT, 0f);
    }

    @Test public void planeOverLavaDoesNotDie() {
        World w = World.make(5); w.reset(); w.hazards.clear(); w.flyers.clear();
        w.rope = null; w.px = 100; w.py = World.FLOOR - 40; w.vx = 200; w.vy = 300; w.planeT = World.PLANE_T;
        for (int i = 0; i < 480; i++) w.step(World.DT);
        assertFalse(w.dead);
    }

    @Test public void pullBackThenReleaseGivesForwardBoost() {
        World a = World.make(5); a.reset(); a.vx = 300; a.vy = 0; World b = World.make(5); b.reset(); b.vx = 300; b.vy = 0;
        a.pull = 1f; a.release(); b.release();
        assertEquals(1, a.boostSeq); assertEquals(0, b.boostSeq);
        assertTrue(a.vx > b.vx + 250f); assertNull(a.rope); assertEquals(0f, a.pull, 0f);
        World c = World.make(5); c.reset(); c.vx = 300; c.pull = 0.1f; c.release(); assertEquals(0, c.boostSeq);
    }

    @Test public void dragOnScreenCharges() throws Exception {
        GameView v = play(5);
        v.w.reset(); ev(v, MotionEvent.ACTION_DOWN, 600);
        assertNotNull(v.w.rope);
        ev(v, MotionEvent.ACTION_MOVE, 600 - 80);
        assertTrue(v.w.pull > 0.4f);
        for (int i = 0; i < 20; i++) v.update(1f / 30);
        ev(v, MotionEvent.ACTION_MOVE, 600 - 200); assertEquals(1f, v.w.pull, 0f);
        shot(v, "/tmp/pull.jpg");
        float before = v.w.vx; ev(v, MotionEvent.ACTION_UP, 400);
        assertEquals(1, v.w.boostSeq); assertNull(v.w.rope);
    }

    @Test public void noDragIsBaseline() {
        GameView v = play(5); v.w.reset(); ev(v, MotionEvent.ACTION_DOWN, 600);
        for (int i = 0; i < 20; i++) v.update(1f / 30);
        ev(v, MotionEvent.ACTION_UP, 600); assertEquals(0, v.w.boostSeq);
    }

    @Test public void planeProof() throws Exception {
        GameView v = play(5); v.w.reset(); World.Star s = null; for (World.Star q : v.w.stars) if (q.plane) { s = q; break; }
        v.w.started = true; v.w.rope = null; v.w.px = s.x - 25; v.w.py = s.y; v.w.vx = 200; v.w.vy = 0;
        shot(v, "/tmp/plane0.jpg");
        for (int i = 0; i < 12; i++) v.update(1f / 30);
        assertTrue(v.w.planeT > 0); shot(v, "/tmp/plane1.jpg");
    }
}
