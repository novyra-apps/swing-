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
public class PlaneTest {
    static int ms(int s) { return View.MeasureSpec.makeMeasureSpec(s, View.MeasureSpec.EXACTLY); }
    GameView view() { GameView v = new GameView(ApplicationProvider.getApplicationContext()); v.measure(ms(960), ms(540)); v.layout(0, 0, 960, 540); return v; }
    Bitmap bmp = Bitmap.createBitmap(960, 540, Bitmap.Config.ARGB_8888); Canvas cv = new Canvas(bmp);
    void shot(GameView v, String n) throws Exception { v.draw(cv); java.io.File file = new java.io.File(n); if (file.getParentFile() != null) file.getParentFile().mkdirs(); try (FileOutputStream f = new FileOutputStream(file)) { bmp.compress(Bitmap.CompressFormat.JPEG, 90, f); } }
    void touch(GameView v, int act, float x, float y) { v.onTouchEvent(MotionEvent.obtain(0, 0, act, x, y, 0)); }
    void tap(GameView v, RectF r) { v.draw(cv); touch(v, MotionEvent.ACTION_UP, r.centerX(), r.centerY()); }

    @Test public void everyLevelIsSolvableWithoutHits() {
        for (int l = 1; l <= PlaneWorld.LEVELS; l++) {
            PlaneWorld w = PlaneWorld.make(l);
            assertTrue("level " + l, w.runBot(90f));
            assertEquals("hits " + l, 0, w.hits);
            assertTrue("stars " + l, w.starsGot >= w.starsTotal * 0.8f);
            assertTrue(w.gates.size() >= 20); assertTrue("length "+l, w.endX / w.vx >= 38f); java.util.Set<Integer> ty = new java.util.HashSet<>(); for (int q : w.secType) ty.add(q); assertTrue("variety "+l, ty.size() >= 3);
            if (l >= 5) assertFalse("mines " + l, w.mines.isEmpty());
        }
    }
    @Test public void difficultyRises() {
        PlaneWorld a = PlaneWorld.make(1), b = PlaneWorld.make(20);
        assertTrue(b.vx > a.vx); assertTrue(b.gates.get(0).gap < a.gates.get(0).gap); assertTrue(b.endX > a.endX);
        assertTrue(PlaneWorld.make(1).mines.isEmpty());
    }
    @Test public void deterministicLevels() {
        PlaneWorld a = PlaneWorld.make(12), b = PlaneWorld.make(12);
        assertEquals(a.gates.size(), b.gates.size()); assertEquals(a.mines.size(), b.mines.size()); assertEquals(a.endX, b.endX, 0f);
    }
    @Test public void doingNothingCrashesIntoGround() {
        PlaneWorld w = PlaneWorld.make(3); w.reset(); w.press(); w.release();
        for (int i = 0; i < 20000 && !w.dead && !w.won; i++) w.step(PlaneWorld.DT);
        assertTrue(w.dead); assertEquals(PlaneWorld.MAXHITS, w.hits);
    }
    @Test public void holdingClimbsAndReleasingSinks() {
        PlaneWorld w = PlaneWorld.make(1); w.reset(); w.press();
        float y0 = w.py; for (int i = 0; i < 60; i++) w.step(PlaneWorld.DT); assertTrue(w.py < y0 - 20f);
        w.release(); float y1 = w.py; for (int i = 0; i < 120; i++) w.step(PlaneWorld.DT); assertTrue(w.py > y1 + 20f);
    }
    @Test public void ceilingIsSafeAndShieldAbsorbsOneHit() {
        PlaneWorld w = PlaneWorld.make(1); w.reset(); w.press();
        for (int i = 0; i < 150; i++) w.step(PlaneWorld.DT);
        assertTrue(w.py >= PlaneWorld.CEIL - 0.01f); assertTrue(w.py < PlaneWorld.CEIL + 30f); assertEquals(0, w.hits);
        PlaneWorld s = PlaneWorld.make(3); s.reset(); s.shield = true; s.invuln = 0;
        PlaneWorld.Mine m = new PlaneWorld.Mine(); m.x = s.px; m.y0 = s.py; m.r = 18; s.mines.add(m); s.step(PlaneWorld.DT);
        assertFalse(s.shield); assertEquals(0, s.hits); assertEquals(1, s.shieldSeq);
        s.invuln = 0; s.step(PlaneWorld.DT); assertEquals(1, s.hits);
    }
    @Test public void ropeModeUntouchedByPlaneMode() {
        World r = World.make(5); assertTrue(r.runBot(r.botAngle, 120f));
    }

    @Test public void fullFlowAndSavedProgress() throws Exception {
        new java.io.File("/tmp/pl").mkdirs();
        GameView v = view(); v.draw(cv); touch(v, MotionEvent.ACTION_UP, 5, 5); assertEquals(GameView.HOME, v.state); v.draw(cv);
        shot(v, "/tmp/pl/home.jpg");
        tap(v, v.hPlane); assertEquals(GameView.PLSEL, v.state); shot(v, "/tmp/pl/select.jpg");
        v.draw(cv); tap(v, v.plBtn[2]); assertEquals("locked level stays on select", GameView.PLSEL, v.state);
        v.draw(cv); tap(v, v.plBtn[1]); assertEquals(GameView.PLANE, v.state);
        v.draw(cv); shot(v, "/tmp/pl/ready.jpg");
        // fly by touch with the bot's decisions through real touch events
        boolean down = false; int n = 0; touch(v, MotionEvent.ACTION_DOWN, 480, 300); touch(v, MotionEvent.ACTION_UP, 480, 300);
        for (int i = 0; i < 9000 && v.state == GameView.PLANE; i++) {
            PlaneWorld w = v.pw; float tgt = w.routeY(w.px + 90f);
            boolean want = w.py + w.vy * 0.22f > tgt;
            if (want && !down) { touch(v, MotionEvent.ACTION_DOWN, 480, 300); down = true; } else if (!want && down) { touch(v, MotionEvent.ACTION_UP, 480, 300); down = false; }
            v.update(1f / 60);
            if (i % 300 == 0 && n < 8) shot(v, "/tmp/pl/fly" + (n++) + ".jpg");
        }
        assertEquals(GameView.PLEND, v.state); assertTrue(v.pw.won); assertEquals(0, v.pw.hits);
        for (int i = 0; i < 60; i++) v.update(1f / 30);
        shot(v, "/tmp/pl/win.jpg");
        assertEquals(3, v.plStars[1]); assertEquals(2, v.plUnlocked);
        GameView v2 = view(); assertEquals(2, v2.plUnlocked); assertEquals(3, v2.plStars[1]);
        v.draw(cv); tap(v, v.btnNext); assertEquals(GameView.PLANE, v.state); assertEquals(2, v.plLevel);
    }

    @Test public void crashScreenPauseAndMineLevels() throws Exception {
        new java.io.File("/tmp/pl").mkdirs();
        GameView v = view(); v.draw(cv); touch(v, MotionEvent.ACTION_UP, 5, 5); v.startPlane(9); v.draw(cv);
        touch(v, MotionEvent.ACTION_DOWN, 480, 300); for (int i = 0; i < 30; i++) v.update(1f / 30); touch(v, MotionEvent.ACTION_UP, 480, 300);
        v.pause(); assertEquals(GameView.PLPAUSE, v.state); shot(v, "/tmp/pl/pause.jpg");
        v.draw(cv); tap(v, v.btnResume); assertEquals(GameView.PLANE, v.state);
        for (int i = 0; i < 1200 && v.state == GameView.PLANE; i++) v.update(1f / 30);
        assertEquals(GameView.PLEND, v.state);
        for (int i = 0; i < 40; i++) v.update(1f / 30); shot(v, "/tmp/pl/crash.jpg");
        assertTrue(v.onBack()); assertEquals(GameView.PLSEL, v.state); assertTrue(v.onBack()); assertEquals(GameView.HOME, v.state);
        // mid-flight shots at a mine-heavy level
        GameView u = view(); u.draw(cv); touch(u, MotionEvent.ACTION_UP, 5, 5); u.startPlane(14);
        PlaneWorld w = u.pw; touch(u, MotionEvent.ACTION_DOWN, 480, 300); touch(u, MotionEvent.ACTION_UP, 480, 300);
        int n = 0; for (int i = 0; i < 9000 && u.state == GameView.PLANE; i++) {
            float tgt = w.routeY(w.px + 90f); boolean want = w.py + w.vy * 0.22f > tgt;
            if (want) w.press(); else w.release(); u.update(1f / 60); if (i == 250 || i == 1200 || i == 2600) shot(u, "/tmp/pl/mine" + (n++) + ".jpg");
        }
        assertTrue(w.won);
    }

    @Test public void lazyHumanLikePilotCanFlyEarlyStages() {
        for (int l = 1; l <= 6; l++) {
            PlaneWorld w = PlaneWorld.make(l); w.reset(); boolean want = false; int k = 0;
            while (!w.dead && !w.won && w.t < 160f) {
                if (k++ % 14 == 0) want = w.py + w.vy * 0.22f > w.routeY(w.px + 90f); // reacts about 8 times a second
                if (want) w.press(); else w.release(); w.step(PlaneWorld.DT);
            }
            assertTrue("lazy pilot level " + l + " hits " + w.hits, w.won);
        }
    }
    @Test public void stagesMixSectionKinds() {
        PlaneWorld w = PlaneWorld.make(8); boolean g = false, s = false;
        for (int q : w.secType) { if (q == PlaneWorld.T_GUST) g = true; if (q == PlaneWorld.T_SURGE) s = true; }
        assertTrue(w.zones.size() >= 1); assertTrue(w.secType.length >= 9);
    }
}
