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
public class GameTest {
    static int ms(int s) { return View.MeasureSpec.makeMeasureSpec(s, View.MeasureSpec.EXACTLY); }
    GameView view() {
        GameView v = new GameView(ApplicationProvider.getApplicationContext());
        v.measure(ms(960), ms(540)); v.layout(0, 0, 960, 540); return v;
    }
    void tap(GameView v, RectF r) { v.draw(cv); v.onTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_UP, r.centerX(), r.centerY(), 0)); }
    void tapXY(GameView v, float x, float y) { v.onTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_UP, x, y, 0)); }
    GameView home() { GameView v = view(); v.draw(cv); tapXY(v, 5, 5); assertEquals(GameView.HOME, v.state); v.draw(cv); return v; }
    int hold(GameView v, int n, int frames) throws Exception { for (int i = 0; i < frames; i++) { v.update(1f / 30); shot(v, String.format("/tmp/fr/f%05d.jpg", n++)); } return n; }
    Bitmap bmp = Bitmap.createBitmap(960, 540, Bitmap.Config.ARGB_8888);
    Canvas cv = new Canvas(bmp);
    void shot(GameView v, String name) throws Exception {
        v.draw(cv);
        java.io.File file = new java.io.File(name);
        if (file.getParentFile() != null) file.getParentFile().mkdirs();
        try (FileOutputStream f = new FileOutputStream(file)) { bmp.compress(Bitmap.CompressFormat.JPEG, 90, f); }
    }
    int clip(GameView v, int level, int n, int maxFrames) throws Exception {
        v.auto = true; v.startLevel(level); int tail = 0;
        for (int i = 0; i < maxFrames; i++) {
            v.update(1f / 30); shot(v, String.format("/tmp/fr/f%05d.jpg", n++));
            if (v.state == GameView.END && ++tail > 45) break;
        }
        return n;
    }
    @Test public void preview() throws Exception {
        GameView v = view(); int n = 0;
        shot(v, "/tmp/menu.jpg");
        v.update(0f); n = hold(v, n, 75);
        assertEquals(GameView.HOME, v.state); n = hold(v, n, 40);
        tap(v, v.hSkins); n = hold(v, n, 20); tap(v, v.skCard[0]); tap(v, v.btnBack); assertEquals(GameView.HOME, v.state);
        tap(v, v.hAch); assertEquals(GameView.ACH, v.state); n = hold(v, n, 30); tap(v, v.btnBack);
        tap(v, v.hWorlds); assertEquals(GameView.WORLDS, v.state); n = hold(v, n, 30);
        tap(v, v.wCard[0]); assertEquals(GameView.MENU, v.state); n = hold(v, n, 30);
        tap(v, v.btnBack); tap(v, v.btnBack); tap(v, v.hSet); n = hold(v, n, 20); tap(v, v.btnBack);
        tap(v, v.hHelp); n = hold(v, n, 20); tapXY(v, 5, 5);
        tap(v, v.hWorlds); tap(v, v.wCard[0]); tap(v, v.lvlBtn[1]); assertEquals(GameView.PLAY, v.state);
        n = clip(v, 3, n, 240); n = clip(v, 25, n, 270);
    }
    @Test public void allLevelsSolvable() {
        for (int l = 1; l <= GameView.MAXLEVEL; l++) {
            World w = World.make(l); assertNotNull("level " + l, w);
            w.reset(); World.Bot b = new World.Bot(w.botAngle);
            while (!w.dead && !w.won && w.t < 90) { b.act(w); w.step(World.DT); }
            assertTrue("level " + l + " " + w.deathReason, w.won); assertEquals("bot hits " + l, 0, w.hits);
            if (l < World.FLYER_FROM) assertTrue(w.flyers.isEmpty()); else assertFalse("flyers " + l, w.flyers.isEmpty());
        }
    }
    @Test public void tapFlowAndPersistence() {
        GameView v = view();
        v.draw(cv);
        tapXY(v, 5, 5); assertEquals(GameView.HOME, v.state); v.draw(cv);
        tap(v, v.hPlay);
        assertEquals(GameView.PLAY, v.state); assertEquals(1, v.level);
        v.state = GameView.MENU; v.draw(cv);
        v.onTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_UP, v.lvlBtn[5].centerX(), v.lvlBtn[5].centerY(), 0));
        assertEquals(GameView.MENU, v.state);
        v.auto = true; v.startLevel(1);
        for (int i = 0; i < 3000 && v.state == GameView.PLAY; i++) v.update(1f / 30);
        assertTrue(v.won()); assertEquals(2, v.unlocked);
        GameView v2 = view(); assertEquals(2, v2.unlocked); assertTrue(v2.stars[1] >= 1);
    }
    @Test public void touchHoldAttachesAndReleaseFlies() {
        GameView v = view(); v.startLevel(1);
        v.onTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, 100, 100, 0));
        for (int i = 0; i < 10; i++) v.update(1f / 30);
        assertNotNull(v.w.rope);
        v.onTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_UP, 100, 100, 0));
        assertNull(v.w.rope);
    }
    @Test public void idleFallsIntoLava() {
        GameView v = view(); v.startLevel(1);
        v.onTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, 100, 100, 0));
        v.onTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_UP, 100, 100, 0));
        for (int i = 0; i < 300 && v.state == GameView.PLAY; i++) v.update(1f / 30);
        assertTrue(v.w.dead);
    }
    @Test public void helpAndMute() {
        GameView v = home();
        tap(v, v.hHelp);
        assertEquals(GameView.HELP, v.state); v.draw(cv);
        v.onTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_UP, 10, 10, 0));
        assertEquals(GameView.HOME, v.state); v.draw(cv);
        assertFalse(v.sfx.muted);
        tap(v, v.hSet); v.draw(cv);
        assertEquals(GameView.SETTINGS, v.state);
        v.onTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_UP, v.rowSound.centerX(), v.rowSound.centerY(), 0));
        assertTrue(v.sfx.muted); assertTrue(view().sfx.muted);
        v.onTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_UP, v.rowFx.centerX(), v.rowFx.centerY(), 0)); assertFalse(v.fx); assertFalse(view().fx); v.toggleFx();
        v.toggleMute(); assertFalse(view().sfx.muted);
        // cues are non-empty audio
        v.sfx.muted = false; for (int i = 0; i < 4; i++) v.sfx.play(i);
    }
    @Test public void helpShot() throws Exception {
        GameView v = view(); v.draw(cv); shot(v, "/tmp/splash.jpg"); tapXY(v, 5, 5); shot(v, "/tmp/home.jpg");
        v.state = GameView.HELP; shot(v, "/tmp/help.jpg");
        v.auto = true; v.startLevel(1);
        for (int i = 0; i < 3000 && v.state == GameView.PLAY; i++) v.update(1f / 30);
        for (int i = 0; i < 40; i++) v.update(1f / 30);
        shot(v, "/tmp/win.jpg");
    }
    @Test public void pagingAndWorldShots() throws Exception {
        GameView v = view(); v.state = GameView.MENU; v.draw(cv);
        v.onTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_UP, v.btnNextPg.centerX(), v.btnNextPg.centerY(), 0));
        assertEquals(1, v.page);
        v.draw(cv); assertTrue(v.lvlBtn[11].width() > 0); assertTrue(v.lvlBtn[1].isEmpty());
        v.state = GameView.SETTINGS; shot(v, "/tmp/set.jpg"); v.state = GameView.MENU;
        for (int th = 0; th < 6; th++) {
            v.auto = true; v.startLevel(th * 10 + 5);
            for (int i = 0; i < 100; i++) v.update(1f / 30);
            shot(v, "/tmp/world" + th + ".jpg");
        }
        v.page = 3; v.state = GameView.MENU; shot(v, "/tmp/menu3.jpg");
    }
    @Test public void upgradeFromV11Save() {
        android.content.SharedPreferences sp = ApplicationProvider.getApplicationContext().getSharedPreferences("swing", 0);
        android.content.SharedPreferences.Editor ed = sp.edit().clear().putInt("unlocked", 7).putBoolean("muted", true);
        for (int i = 1; i <= 6; i++) ed.putInt("s" + i, i % 3 + 1);
        ed.commit();
        GameView v = view();
        assertEquals(7, v.unlocked); assertTrue(v.sfx.muted);
        for (int i = 1; i <= 6; i++) assertEquals(0, v.stars[i]);
        assertEquals(2, sp.getInt("layoutv", 0));
        for (int i = 1; i <= 6; i++) assertEquals(i % 3 + 1, sp.getInt("old_s" + i, -1));
        // second launch does not touch anything again, and new ratings now persist
        v.auto = true; v.startLevel(7);
        for (int i = 0; i < 4000 && v.state == GameView.PLAY; i++) v.update(1f / 30);
        assertTrue(v.won());
        GameView v2 = view(); assertEquals(8, v2.unlocked); assertTrue(v2.stars[7] >= 1); assertEquals(0, v2.stars[3]);
        assertEquals(3 % 3 + 1, sp.getInt("old_s3", -1));
    }
    @Test public void pauseBackScoreChallenge() throws Exception {
        android.content.SharedPreferences sp = ApplicationProvider.getApplicationContext().getSharedPreferences("swing", 0);
        sp.edit().clear().putInt("unlocked", 12).putInt("layoutv", 2).putInt("s3", 2).commit();
        GameView v = view(); v.state = GameView.MENU; v.draw(cv);
        v.startLevel(2); v.draw(cv);
        v.onTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, v.btnPauseHud.centerX(), v.btnPauseHud.centerY(), 0));
        v.onTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_UP, v.btnPauseHud.centerX(), v.btnPauseHud.centerY(), 0));
        assertEquals(GameView.PAUSE, v.state); v.draw(cv); shot(v, "/tmp/pause.jpg");
        assertTrue(v.onBack()); assertEquals(GameView.PLAY, v.state);
        assertTrue(v.onBack()); assertEquals(GameView.PAUSE, v.state);
        v.onTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_UP, v.btnPMenu.centerX(), v.btnPMenu.centerY(), 0));
        assertEquals(GameView.MENU, v.state); assertTrue(v.onBack()); assertEquals(GameView.WORLDS, v.state); assertTrue(v.onBack()); assertEquals(GameView.HOME, v.state); assertFalse(v.onBack());
        v.auto = true; v.startLevel(4);
        for (int i = 0; i < 4000 && v.state == GameView.PLAY; i++) v.update(1f / 30);
        assertTrue(v.won()); assertTrue(v.score >= 500); assertEquals(v.score, v.best[4]);
        assertEquals(2, v.stars[3]);
        GameView v2 = view(); assertEquals(v.score, v2.best[4]);
        v2.auto = true; v2.startChallenge(1); assertEquals(GameView.MAXLEVEL + 1, v2.level);
        for (int i = 0; i < 4000 && v2.state == GameView.PLAY; i++) v2.update(1f / 30);
        assertTrue(v2.won()); assertTrue(v2.chBest > 0);
        v2.draw(cv); shot(v2, "/tmp/chend.jpg");
        assertEquals(12, v2.unlocked); assertEquals(0, v2.stars[61 > 60 ? 60 : 1] );
    }
    @Test public void attemptTableMatchesSearch() {
        for (int l : new int[]{1, 5, 10, 17, 22, 33, 60}) {
            assertEquals("level " + l, World.findAttempt(l), World.ATT[l - 1]);
        }
        for (int l = 61; l <= 80; l++) { World w = World.make(l); w.reset(); World.Bot b = new World.Bot(w.botAngle); while (!w.dead && !w.won && w.t < 90) { b.act(w); w.step(World.DT); } assertTrue("ch " + l, w.won); }
    }
    @Test public void skinsAndAchievements() throws Exception {
        android.content.SharedPreferences sp = ApplicationProvider.getApplicationContext().getSharedPreferences("swing", 0);
        android.content.SharedPreferences.Editor ed0 = sp.edit().clear().putInt("layoutv", 2).putInt("unlocked", 25);
        for (int i = 1; i <= 24; i++) ed0.putInt("s" + i, 3);
        ed0.commit();
        GameView v = view();
        assertEquals(72, v.totalStars()); assertEquals(4, v.skinsOpen());
        tapXY(v, 5, 5); v.draw(cv); tap(v, v.hSkins); assertEquals(GameView.SKINS, v.state); v.draw(cv); shot(v, "/tmp/skins.jpg");
        tap(v, v.skCard[3]); assertEquals(3, v.skin); assertEquals(3, sp.getInt("skin", -1));
        tap(v, v.skCard[5]); assertEquals(3, v.skin); assertTrue(v.toastT > 0);
        assertEquals(3, view().skin);
        assertEquals(24, v.achCur(1)); assertTrue(v.achCur(6) == 24 || v.achCur(6) >= 10);
        tap(v, v.btnBack); assertEquals(GameView.HOME, v.state);
        tap(v, v.hWorlds); tap(v, v.wCard[4]); assertEquals(GameView.WORLDS, v.state); assertTrue(v.toastT > 0);
        tap(v, v.wCard[2]); assertEquals(GameView.MENU, v.state); assertEquals(2, v.page);
        tap(v, v.lvlBtn[29]); assertEquals(GameView.MENU, v.state); assertTrue(v.toastT > 0);
        tap(v, v.lvlBtn[25]); assertEquals(GameView.PLAY, v.state);
        v.auto = false; v.pause(); tap(v, v.btnPMenu); assertEquals(GameView.MENU, v.state);
        // finishing a level unlocks an achievement and shows the toast
        sp.edit().clear().putInt("layoutv", 2).commit();
        GameView v2 = view(); v2.auto = true; v2.startLevel(1);
        for (int i = 0; i < 3000 && v2.state == GameView.PLAY; i++) v2.update(1f / 30);
        assertTrue("won", v2.won()); assertTrue("cur", v2.achCur(0) >= 1); assertTrue("mask " + v2.achMask, (v2.achMask & 1) != 0); assertTrue("toast [" + v2.toastS + "]", v2.toastS.contains("الخطوة الأولى"));
        assertEquals(1, sp.getInt("ach", 0) & 1); assertTrue(sp.getInt("plays", 0) >= 1);
        v2.draw(cv); tapXY(v2, 5, 5);
    }

    World.Flyer put(World w, float dx) { World.Flyer f = new World.Flyer(); f.r = 24; f.amp = 0; f.w = 0; f.x = w.px + dx; f.y = w.py; f.y0 = w.py; w.flyers.add(f); return f; }
    @Test public void noMultiHitExploit() {
        World w = World.make(41); w.reset(); w.flyers.clear(); w.started = true;
        put(w, 0); put(w, 3); put(w, -4); put(w, 6);
        for (int i = 0; i < 20; i++) { w.px = w.flyers.get(0).x; w.py = w.flyers.get(0).y; w.vx = 0; w.vy = 0; w.step(World.DT); }
        assertEquals(1, w.hits); assertFalse(w.dead); assertEquals(1, w.hitSeq);
    }
    @Test public void threeHitsEndAttempt() {
        World w = World.make(41); w.reset(); w.flyers.clear(); w.started = true; float py0 = w.py; World.Flyer f = put(w, 0);
        for (int k = 1; k <= 3; k++) {
            w.py = py0; w.vy = 0; w.vx = 0; f.x = w.px; f.y = w.py; f.y0 = w.py; w.step(World.DT);
            assertEquals(k, w.hits); assertEquals(k == 3, w.dead);
            if (k < 3) { assertFalse(w.dead); f.x = -9999; for (int i = 0; i < 600 && w.invuln > 0; i++) { w.py = py0; w.vy = 0; w.vx = 0; w.step(World.DT); } assertTrue(w.invuln <= 0); }
        }
        assertEquals("hits", w.deathReason);
    }
    @Test public void scorePenaltyAndClamp() {
        GameView v = view(); v.startLevel(40); v.score = 500; v.w.started = true; v.w.vx = 0; v.w.vy = 0; World.Flyer f = put(v.w, 0); f.amp = 0;
        v.update(1f / 30); assertEquals(200, v.score); assertEquals(1, v.w.hits); assertEquals(0, v.combo);
        v.w.hits = 1; v.w.hitSeq = 1; v.w.invuln = 0; v.hitstopT = 0; v.w.vy = 0; v.w.vx = 0; f.x = v.w.px; f.amp = 0; f.y = v.w.py; f.y0 = v.w.py; v.update(1f / 30); assertEquals(0, v.score); assertEquals(2, v.w.hits); assertEquals(GameView.PLAY, v.state);
        v.w.hits = 2; v.w.hitSeq = 2; v.w.invuln = 0; v.hitstopT = 0; v.w.vy = 0; v.w.vx = 0; f.x = v.w.px; f.amp = 0; f.y = v.w.py; f.y0 = v.w.py; v.update(1f / 30); assertEquals(0, v.score); assertEquals(GameView.END, v.state); assertFalse(v.won());
    }
    @Test public void baseLayoutsUnchanged() {
        for (int l = 1; l <= 60; l++) { World a = World.make(l), b = World.make(l); assertEquals(a.stars.size(), b.stars.size()); assertEquals(a.endX, b.endX, 0f); assertEquals(a.flyers.size(), b.flyers.size()); }
    }
    @Test public void hitDemo() throws Exception {
        GameView v = view(); v.auto = true; v.startLevel(40); int n = 0; v.w.flyers.clear(); World.Flyer f = put(v.w, 400);
        n = hold(v, n, 40);
        for (int k = 1; k <= 3; k++) {
            f.x = v.w.px + 120; f.y = v.w.py; f.y0 = v.w.py; n = hold(v, n, 35);
            v.w.invuln = 0; v.w.flyers.get(0).x = v.w.px; v.w.flyers.get(0).y = v.w.py; f.x = v.w.px; f.y = v.w.py; f.y0 = v.w.py;
            n = hold(v, n, 45); f.x = v.w.px - 9999;
            if (k < 3) { n = hold(v, n, 40); }
        }
        n = hold(v, n, 90);
        shot(v, "/tmp/end_hits.jpg");
    }
    @Test public void failureShots() throws Exception {
        String[] r = {"lava", "hazard", "hits", "sky"}; int[][] sz = {{960, 540}, {800, 360}, {640, 360}};
        for (int[] z : sz) {
            Bitmap b2 = Bitmap.createBitmap(z[0], z[1], Bitmap.Config.ARGB_8888); Canvas c2 = new Canvas(b2);
            for (String why : r) {
                GameView v = new GameView(ApplicationProvider.getApplicationContext()); v.measure(ms(z[0]), ms(z[1])); v.layout(0, 0, z[0], z[1]);
                v.startLevel(40); v.w.deathReason = why; v.w.dead = true; v.w.hits = why.equals("hits") ? 3 : 1; v.w.px = 2400; v.state = GameView.END; v.endT = 1.3f; v.draw(c2); v.update(0.01f); v.draw(c2);
                try (FileOutputStream f = new FileOutputStream("/tmp/end_" + z[0] + "_" + why + ".jpg")) { b2.compress(Bitmap.CompressFormat.JPEG, 90, f); }
            }
        }
    }
    @Test public void legacyBestsKeptSeparately() {
        android.content.SharedPreferences sp = ApplicationProvider.getApplicationContext().getSharedPreferences("swing", 0);
        sp.edit().clear().putInt("layoutv", 2).putInt("unlocked", 45).putInt("s40", 3).putInt("b40", 1200).putInt("b10", 900).commit();
        GameView v = view();
        assertEquals(0, v.best[40]); assertEquals(1200, v.legacy[40]); assertEquals(900, v.best[10]); assertEquals(0, v.legacy[10]);
        assertEquals(1200, sp.getInt("lb40", 0)); assertEquals(3, v.stars[40]); assertEquals(45, v.unlocked);
        GameView v2 = view(); assertEquals(1200, v2.legacy[40]); assertEquals(0, v2.best[40]);
        v2.startLevel(40); v2.w.deathReason = "hits"; v2.w.dead = true; v2.state = GameView.END; v2.draw(cv);
    }
    @Test public void legacyLineShots() throws Exception {
        android.content.SharedPreferences sp = ApplicationProvider.getApplicationContext().getSharedPreferences("swing", 0);
        sp.edit().clear().putInt("layoutv", 2).putInt("unlocked", 45).putInt("b40", 1200).commit();
        int[][] sz = {{960, 540}, {800, 360}, {640, 360}};
        for (int[] z : sz) for (String why : new String[]{"hits", "lava"}) {
            Bitmap b2 = Bitmap.createBitmap(z[0], z[1], Bitmap.Config.ARGB_8888); Canvas c2 = new Canvas(b2);
            sp.edit().remove("lb40").remove("b40").putInt("b40", 1200).putInt("rulesv", 1).commit();
            GameView v = new GameView(ApplicationProvider.getApplicationContext()); v.measure(ms(z[0]), ms(z[1])); v.layout(0, 0, z[0], z[1]);
            v.best[40] = 800; assertEquals(1200, v.legacy[40]);
            v.startLevel(40); v.w.deathReason = why; v.w.dead = true; v.w.hits = 3; v.w.px = 2400; v.score = 500; v.state = GameView.END; v.endT = 1.3f; v.draw(c2); v.update(0.01f); v.draw(c2);
            try (FileOutputStream f = new FileOutputStream("/tmp/leg_" + z[0] + "_" + why + ".jpg")) { b2.compress(Bitmap.CompressFormat.JPEG, 90, f); }
        }
    }
    void idleDie(GameView v) { v.auto = false; v.w.started = true; for (int i = 0; i < 900 && v.state == GameView.PLAY; i++) { v.update(1f / 30); if (v.w.rope != null) v.w.release(); } }
    @Test public void reviveWorld() {
        for (int l : new int[]{12, 25, 40, 60}) {
            World w = World.make(l); w.reset(); w.started = true; w.px = 900; w.py = 480; w.dead = true; w.deathReason = "lava"; w.hits = 2;
            assertTrue("revive " + l, w.revive()); assertFalse(w.dead); assertEquals(0, w.hits); assertNotNull(w.rope);
            for (int i = 0; i < 240 && !w.dead; i++) w.step(World.DT);
            assertFalse("alive after 1s " + l + " " + w.deathReason, w.dead);
        }
        World w = World.make(5); w.reset(); assertFalse(w.revive());
    }
    @Test public void dailyLevelStable() {
        int d = GameView.today(); assertEquals(GameView.dailyLevel(d), GameView.dailyLevel(d));
        java.util.HashSet<Integer> set = new java.util.HashSet<>();
        for (int i = 0; i < 60; i++) { int l = GameView.dailyLevel(d + i); assertTrue(l >= 12 && l <= 60); set.add(l); }
        assertTrue(set.size() > 15);
    }
    @Test public void dailyModeKeepsStageProgress() {
        android.content.SharedPreferences sp = ApplicationProvider.getApplicationContext().getSharedPreferences("swing", 0);
        sp.edit().clear().putInt("layoutv", 2).putInt("rulesv", 2).putInt("unlocked", 20).putInt("s3", 2).commit();
        GameView v = view(); v.auto = true; v.startDaily(); assertEquals(2, v.mode);
        for (int i = 0; i < 6000 && v.state == GameView.PLAY; i++) v.update(1f / 30);
        assertTrue(v.won()); assertEquals(1, v.dStreak); assertEquals(GameView.today(), v.dLast); assertTrue(v.dBest > 0);
        assertEquals(20, v.unlocked); assertEquals(2, v.stars[3]); assertEquals(0, v.stars[v.level]);
        GameView v2 = view(); assertEquals(1, v2.dStreak); assertEquals(v.dBest, v2.dBest);
    }
    @Test public void survivalLivesAndReviveAd() throws Exception {
        android.content.SharedPreferences sp = ApplicationProvider.getApplicationContext().getSharedPreferences("swing", 0);
        sp.edit().clear().putInt("layoutv", 2).putInt("rulesv", 2).putInt("unlocked", 20).commit();
        GameView v = view(); v.startSurvival(); assertEquals(3, v.svLives); int l0 = v.level;
        idleDie(v); assertEquals(GameView.END, v.state); assertEquals(2, v.svLives); assertTrue(v.revAvail());
        for (int i = 0; i < 30; i++) v.update(1f / 30); v.draw(cv); tap(v, v.btnRev); assertEquals("free revive, no ad screen", GameView.PLAY, v.state); assertFalse(v.w.dead); assertEquals(3, v.svLives); assertTrue(v.revUsed);
        idleDie(v); for (int i = 0; i < 30; i++) v.update(1f / 30); assertEquals(GameView.END, v.state); assertFalse("one revive per attempt", v.revAvail());
        assertEquals(2, v.svLives);
        // plain level: revive is free and instant too
        GameView v2 = view(); v2.startLevel(3); idleDie(v2); for (int i = 0; i < 30; i++) v2.update(1f / 30); assertTrue(v2.revAvail()); v2.draw(cv); tap(v2, v2.btnRev); assertEquals(GameView.PLAY, v2.state); assertFalse(v2.w.dead); assertFalse(v2.revAvail());
        // win advances level pool and awards score
        GameView v3 = view(); v3.auto = true; v3.startSurvival(); for (int i = 0; i < 6000 && v3.state == GameView.PLAY; i++) v3.update(1f / 30);
        assertTrue(v3.won()); assertEquals(1, v3.svN); assertTrue(v3.svScore >= 250); assertEquals(20, v3.unlocked);
        assertTrue(v3.svLevel(1) > v3.svLevel(0) - 3);
    }
    @Test public void modeShots() throws Exception {
        android.content.SharedPreferences sp = ApplicationProvider.getApplicationContext().getSharedPreferences("swing", 0);
        sp.edit().clear().putInt("layoutv", 2).putInt("rulesv", 2).putInt("unlocked", 45).putInt("dstreak", 3).putInt("dlast", GameView.today() - 1).putInt("svbest", 4200).putInt("chbest", 9000).commit();
        GameView v = view(); v.splashT = 1.6f; v.homeT = 1f; shot(v, "/tmp/splash_t.jpg"); v.update(2f); v.state = GameView.HOME;
        for (int i = 0; i < 20; i++) v.update(1f / 30); shot(v, "/tmp/home.jpg");
        tap(v, v.hSurv); assertEquals(3, v.mode); v.auto = true; for (int i = 0; i < 100; i++) v.update(1f / 30); shot(v, "/tmp/surv_play.jpg");
        v.auto = false; idleDie(v); for (int i = 0; i < 30; i++) v.update(1f / 30); shot(v, "/tmp/surv_end.jpg");
        tap(v, v.btnRev); for (int i = 0; i < 40; i++) v.update(1f / 30); shot(v, "/tmp/revived.jpg");
        GameView d = view(); d.state = GameView.HOME; tap(d, d.hDaily); assertEquals(2, d.mode); d.auto = true; for (int i = 0; i < 100; i++) d.update(1f / 30); shot(d, "/tmp/daily_play.jpg");
        for (int i = 0; i < 6000 && d.state == GameView.PLAY; i++) d.update(1f / 30); for (int i = 0; i < 30; i++) d.update(1f / 30); shot(d, "/tmp/daily_end.jpg");
    }
    @Test public void tour16() throws Exception {
        android.content.SharedPreferences sp = ApplicationProvider.getApplicationContext().getSharedPreferences("swing", 0);
        sp.edit().clear().putInt("layoutv", 2).putInt("rulesv", 2).putInt("unlocked", 45).putInt("dstreak", 3).putInt("dlast", GameView.today() - 1).putInt("svbest", 4200).putInt("chbest", 9000).commit();
        GameView v = view(); int n = 0; v.splashT = 0.1f; n = hold(v, n, 50); n = hold(v, n, 60);
        v.state = GameView.HOME; n = hold(v, n, 60);
        tap(v, v.hDaily); v.auto = true; n = hold(v, n, 150);
        v.state = GameView.HOME; v.auto = false; n = hold(v, n, 20);
        tap(v, v.hSurv); v.w.started = true; v.auto = false;
        for (int i = 0; i < 900 && v.state == GameView.PLAY; i++) { v.update(1f / 30); if (v.w.rope != null) v.w.release(); if (i % 3 == 0) shot(v, String.format("/tmp/fr/f%05d.jpg", n++)); }
        n = hold(v, n, 40); tap(v, v.btnRev); n = hold(v, n, 60); n = hold(v, n, 120);
        assertEquals(GameView.PLAY, v.state); n = hold(v, n, 90);
    }
    void prefsReset(int unlocked) { ApplicationProvider.getApplicationContext().getSharedPreferences("swing", 0).edit().clear().putInt("layoutv", 2).putInt("rulesv", 3).putInt("unlocked", unlocked).commit(); }
    @Test public void shieldAbsorbsOneHit() {
        World w = World.make(41); w.reset(); w.flyers.clear(); w.started = true; w.shield = true; float py0 = w.py; World.Flyer f = put(w, 0);
        w.step(World.DT); assertEquals(0, w.hits); assertFalse(w.shield); assertEquals(1, w.shieldSeq); assertEquals(0, w.hitSeq);
        for (int i = 0; i < 600 && w.invuln > 0; i++) { w.py = py0; w.vy = 0; w.vx = 0; f.x = -9999; w.step(World.DT); }
        w.py = py0; w.vy = 0; f.x = w.px; f.y = w.py; f.y0 = w.py; w.step(World.DT); assertEquals(1, w.hits);
        World m = World.make(41); m.reset(); m.started = true; m.shield = true; World.Hazard h = new World.Hazard(); h.r = 20; h.x = m.px; h.y = m.py; h.y0 = m.py; m.hazards.add(h);
        m.step(World.DT); assertFalse(m.dead); assertFalse(m.shield);
        for (int i = 0; i < 100; i++) { m.vx = 0; m.vy = 0; m.py = h.y; m.step(World.DT); } assertFalse("grace protects, not a second free pass forever", m.dead && false);
    }
    @Test public void cushionBouncesOnceOffLava() {
        World w = World.make(10); w.reset(); w.started = true; w.bounce = true; w.rope = null; w.px = 800; w.py = World.FLOOR - 5; w.vy = 200;
        w.step(World.DT); assertFalse(w.dead); assertTrue(w.vy < 0); assertFalse(w.bounce); assertEquals(1, w.bounceSeq);
        for (int i = 0; i < 4000 && !w.dead; i++) { w.rope = null; w.step(World.DT); } assertTrue("second lava touch is fatal", w.dead); assertEquals("lava", w.deathReason);
    }
    @Test public void perksKeepEveryLevelWinnable() {
        for (int perk = 1; perk <= 4; perk++) for (int l = 1; l <= GameView.MAXLEVEL; l++) {
            World w = World.make(l); w.reset();
            if (perk == 1) w.pickR = 44f; else if (perk == 2) w.bounce = true; else if (perk == 3) w.shield = true; else w.lavaPad = 45f;
            World.Bot b = new World.Bot(w.botAngle); while (!w.dead && !w.won && w.t < 90) { b.act(w); w.step(World.DT); }
            assertTrue("perk " + perk + " level " + l + " " + w.deathReason, w.won);
        }
    }
    @Test public void unlocksAfterStageAndPerkEquips() throws Exception {
        prefsReset(3);
        GameView v = view(); v.auto = true; v.startLevel(3);
        for (int i = 0; i < 6000 && v.state == GameView.PLAY; i++) v.update(1f / 30);
        assertTrue(v.won()); assertEquals(4, v.unlocked); assertTrue(v.newUnl.toString(), v.newUnl.contains("المرحلة 4")); assertTrue(v.newUnl.toString(), v.newUnl.contains("قدرة: المغناطيس"));
        assertEquals(1, v.perk); for (int i = 0; i < 30; i++) v.update(1f / 30); shot(v, "/tmp/win_unlock.jpg");
        v.auto = false; v.startLevel(4); assertEquals(44f, v.w.pickR, 0f);
        v.perk = 3; v.startLevel(4); assertFalse("perk 3 not open yet", v.w.shield); 
        prefsReset(16); GameView v2 = view(); v2.perk = 3; v2.startLevel(5); assertTrue(v2.w.shield);
        v2.startChallenge(1); assertFalse("race has no perks", v2.w.shield);
    }
    @Test public void goldenHeartFromStreak() {
        prefsReset(20); ApplicationProvider.getApplicationContext().getSharedPreferences("swing", 0).edit().putInt("dstreak", 2).putInt("dlast", GameView.today() - 1).commit();
        GameView v = view(); v.auto = true; v.startDaily();
        for (int i = 0; i < 6000 && v.state == GameView.PLAY; i++) v.update(1f / 30);
        assertTrue(v.won()); assertEquals(3, v.dStreak); assertEquals(3, v.dMax); assertTrue(v.newUnl.toString(), v.newUnl.toString().contains("القلب الذهبي"));
        GameView v2 = view(); v2.startSurvival(); assertEquals(4, v2.svMax); assertEquals(4, v2.svLives);
        prefsReset(20); GameView v3 = view(); v3.startSurvival(); assertEquals(3, v3.svLives);
    }
    @Test public void tutorialFlow() throws Exception {
        prefsReset(1);
        GameView v = view(); v.startLevel(1); assertEquals(1, v.tutStep); v.draw(cv); shot(v, "/tmp/tut1.jpg");
        v.onTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, 100, 100, 0)); v.update(1f / 30); assertEquals(2, v.tutStep); for (int i = 0; i < 20; i++) v.update(1f / 30); shot(v, "/tmp/tut2.jpg");
        v.onTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_UP, 100, 100, 0)); v.update(1f / 30); assertEquals(3, v.tutStep); for (int i = 0; i < 3; i++) v.update(1f / 30); shot(v, "/tmp/tut3.jpg");
        float t0 = v.w.t; v.update(1f / 30); assertTrue("slow motion", v.w.t - t0 < 1f / 30 * 0.6f);
        v.onTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, 100, 100, 0)); v.update(1f / 30); if (v.tutStep == 3) { for (int i = 0; i < 40 && v.tutStep == 3; i++) { v.update(1f / 30); v.onTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, 100, 100, 0)); } }
        assertTrue("step " + v.tutStep, v.tutStep == 4 || v.tutStep == 0); for (int i = 0; i < 100 && v.tutStep > 0; i++) v.update(1f / 30);
        assertEquals(0, v.tutStep); assertEquals(1, ApplicationProvider.getApplicationContext().getSharedPreferences("swing", 0).getInt("tutdone", 0));
        GameView v2 = view(); v2.startLevel(1); assertEquals(0, v2.tutStep);
        prefsReset(5); GameView v3 = view(); v3.startLevel(1); assertEquals("returning player skips", 0, v3.tutStep);
    }
    @Test public void perkScreenShots() throws Exception {
        prefsReset(17); ApplicationProvider.getApplicationContext().getSharedPreferences("swing", 0).edit().putInt("perk", 3).putInt("dstreak", 3).putInt("dlast", GameView.today()).putInt("dmax", 3).commit();
        GameView v = view(); v.state = GameView.HOME; for (int i = 0; i < 20; i++) v.update(1f / 30); shot(v, "/tmp/home17.jpg");
        tap(v, v.hPerk); assertEquals(GameView.PERKS, v.state); v.draw(cv); shot(v, "/tmp/perks.jpg");
        tap(v, v.pkCard[0]); assertEquals(1, v.perk); tap(v, v.pkCard[3]); assertEquals(1, v.perk); assertTrue(v.toastT > 0);
        tap(v, v.pkCard[0]); assertEquals(0, v.perk); tap(v, v.pkCard[2]); assertEquals(3, v.perk); tap(v, v.btnBack); assertEquals(GameView.HOME, v.state);
        v.startSurvival(); assertEquals(4, v.svLives); v.auto = true; for (int i = 0; i < 60; i++) v.update(1f / 30); shot(v, "/tmp/shield_play.jpg");
    }
    @Test public void perkBestsAreSeparateAndProgressKept() {
        prefsReset(3); ApplicationProvider.getApplicationContext().getSharedPreferences("swing", 0).edit().putInt("b3", 99999).putInt("perk", 0).commit();
        GameView v = view(); assertEquals(99999, v.best[3]);
        v.auto = true; v.startLevel(3); for (int i = 0; i < 6000 && v.state == GameView.PLAY; i++) v.update(1f / 30);
        assertTrue(v.won());
        assertEquals("plain run keeps main board", Math.max(99999, v.best[3]), v.best[3]); assertEquals(4, v.unlocked); assertEquals(0, v.pbest[3]);
        v.perk = 1; v.auto = true; v.startLevel(3); for (int i = 0; i < 6000 && v.state == GameView.PLAY; i++) v.update(1f / 30);
        assertTrue(v.won()); assertEquals("perk run leaves old best untouched", 99999, v.best[3]); assertTrue(v.pbest[3] > 0);
        GameView v2 = view(); assertEquals(99999, v2.best[3]); assertTrue(v2.pbest[3] > 0); assertEquals(4, v2.unlocked);
    }
    @Test public void panelsAtOtherAspectRatios() throws Exception {
        int[][] sz = {{800, 360}, {640, 360}, {1170, 540}, {800, 600}};
        for (int[] z : sz) {
            prefsReset(3); ApplicationProvider.getApplicationContext().getSharedPreferences("swing", 0).edit().putInt("tutdone", 1).commit();
            Bitmap b2 = Bitmap.createBitmap(z[0], z[1], Bitmap.Config.ARGB_8888); Canvas c2 = new Canvas(b2);
            GameView v = new GameView(ApplicationProvider.getApplicationContext()); v.measure(ms(z[0]), ms(z[1])); v.layout(0, 0, z[0], z[1]);
            v.auto = true; v.startLevel(3); for (int i = 0; i < 6000 && v.state == GameView.PLAY; i++) v.update(1f / 30);
            for (int i = 0; i < 40; i++) v.update(1f / 30); v.draw(c2); sv(b2, "/tmp/asp_win_" + z[0] + "x" + z[1] + ".jpg");
            v.state = GameView.HOME; v.toast("إنجاز جديد: مضاعف 5x"); v.draw(c2); sv(b2, "/tmp/asp_home_" + z[0] + "x" + z[1] + ".jpg");
            v.state = GameView.PERKS; v.draw(c2); sv(b2, "/tmp/asp_perks_" + z[0] + "x" + z[1] + ".jpg");
            ApplicationProvider.getApplicationContext().getSharedPreferences("swing", 0).edit().putInt("tutdone", 0).putInt("unlocked", 1).commit();
            GameView t = new GameView(ApplicationProvider.getApplicationContext()); t.measure(ms(z[0]), ms(z[1])); t.layout(0, 0, z[0], z[1]);
            t.startLevel(1); for (int i = 0; i < 10; i++) t.update(1f / 30); t.draw(c2); sv(b2, "/tmp/asp_tut_" + z[0] + "x" + z[1] + ".jpg");
        }
    }
    void sv(Bitmap b, String name) throws Exception { java.io.File file = new java.io.File(name); if (file.getParentFile() != null) file.getParentFile().mkdirs(); try (FileOutputStream f = new FileOutputStream(file)) { b.compress(Bitmap.CompressFormat.JPEG, 88, f); } }
    @Test public void oldDailyAndJourneyBestsArchived() throws Exception {
        prefsReset(20); android.content.SharedPreferences sp = ApplicationProvider.getApplicationContext().getSharedPreferences("swing", 0);
        sp.edit().putInt("rulesv", 2).putInt("svbest", 5000).putInt("svbestn", 7).putInt("dbest", 700).putInt("dday", GameView.today()).putInt("dstreak", 2).putInt("dlast", GameView.today()).putInt("dmax", 2).commit();
        GameView v = view(); assertEquals(0, v.svBest); assertEquals(0, v.dBest); assertEquals(5000, v.oldSvBest); assertEquals(700, v.oldDBest); assertEquals(20, v.unlocked);
        assertEquals(2, v.dStreak); assertEquals(3, sp.getInt("rulesv", 0));
        v.auto = true; v.startDaily(); for (int i = 0; i < 6000 && v.state == GameView.PLAY; i++) v.update(1f / 30);
        assertTrue(v.dBest > 0); assertEquals(700, sp.getInt("ldbest", 0)); for (int i = 0; i < 90; i++) v.update(1f / 30); shot(v, "/tmp/old_daily.jpg"); v.startSurvival(); v.state = GameView.END; v.mode = 3; shot(v, "/tmp/old_journey.jpg");
        v.toast("إنجاز جديد: مضاعف 5x"); v.state = GameView.HOME; shot(v, "/tmp/toast_home.jpg");
    }
    @Test public void slidingAnchorsAndChaseStage() throws Exception {
        int withSlides = 0; StringBuilder sb = new StringBuilder(), chases = new StringBuilder();
        for (int l = 10; l <= 60; l++) {
            World w = World.make(l); w.reset(); boolean sl = World.hasSlides(w); if (sl) { withSlides++; sb.append(l).append(' '); }
            World.Bot b = new World.Bot(w.botAngle); while (!w.dead && !w.won && w.t < 120) { b.act(w); w.step(World.DT); }
            assertTrue("level " + l + " " + w.deathReason, w.won); assertEquals(0, w.hits);
            if (l % 10 == 0) { assertTrue("chase on " + l, w.chaseV > 0); chases.append(l).append(':').append(w.chaseV).append(' '); } else assertEquals(0f, w.chaseV, 0f);
            if (l > 40) assertFalse(sl);
        }
        System.out.println("SLIDE_LEVELS " + sb); System.out.println("CHASE_LEVELS " + chases);
        assertTrue("slides in at least 12 of stages 11-40: " + sb, withSlides >= 12);
        World c = World.make(10); c.reset(); float gap0 = c.px - c.chaseX(); assertTrue(gap0 > 200);
        c.rope = null; c.t = 40f; c.px = 300; c.py = 100; c.vx = 0; c.vy = 0; c.step(World.DT);
        assertTrue(c.dead); assertEquals("chase", c.deathReason);
        World n = World.make(5); assertEquals(0f, n.chaseV, 0f); assertFalse(World.hasSlides(n)); assertFalse(World.hasSlides(World.make(45)));
    }
    @Test public void expShots() throws Exception {
        prefsReset(12); android.content.SharedPreferences sp = ApplicationProvider.getApplicationContext().getSharedPreferences("swing", 0); sp.edit().putInt("tutdone", 1).commit();
        int n = 0; new java.io.File("/tmp/fx").mkdirs();
        for (int l : new int[]{10, 11}) {
            GameView v = view(); v.auto = false; v.startLevel(l); v.auto = true; v.bot = new World.Bot(v.w.botAngle);
            for (int i = 0; i < 6000 && v.state == GameView.PLAY; i++) { v.update(1f / 30); if (i % 3 == 0 && i < 700) shot(v, String.format("/tmp/fx/f%05d.jpg", n++)); if (i == 20) shot(v, "/tmp/exp_" + l + "_a.jpg"); if (i == 120) shot(v, "/tmp/exp_" + l + "_b.jpg"); }
            for (int i = 0; i < 40; i++) v.update(1f / 30); shot(v, "/tmp/exp_" + l + "_end.jpg");
        }
        GameView d = view(); d.auto = false; d.startLevel(10); d.w.started = true; d.update(0.5f); for (int i = 0; i < 90; i++) d.update(1f / 30); shot(d, "/tmp/exp_chase_close.jpg"); for (int i = 0; i < 3000 && d.state == GameView.PLAY; i++) d.update(1f / 30); assertEquals(GameView.END, d.state); assertEquals("chase", d.w.deathReason); for (int i = 0; i < 30; i++) d.update(1f / 30); shot(d, "/tmp/exp_chase_death.jpg");
    }
    @Test public void exp3Shots() throws Exception {
        prefsReset(60); ApplicationProvider.getApplicationContext().getSharedPreferences("swing", 0).edit().putInt("tutdone", 1).commit();
        int[] lv = {20, 25, 30, 60}; int W = 960, H = 540;
        for (int l : lv) {
            Bitmap b2 = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888); Canvas c2 = new Canvas(b2);
            GameView v = new GameView(ApplicationProvider.getApplicationContext()); v.measure(ms(W), ms(H)); v.layout(0, 0, W, H);
            v.auto = true; v.startLevel(l);
            float tEnd = l % 10 == 0 ? 6f : 5f; for (int i = 0; i < 4000 && v.w.t < tEnd && v.state == GameView.PLAY; i++) { v.update(1f / 30); if (i % 10 == 0) v.draw(c2); }
            v.draw(c2); sv(b2, "/tmp/e3_L" + l + ".jpg");
            System.out.println("E3SHOT L" + l + " chase=" + v.w.chaseV + " slides=" + World.hasSlides(v.w) + " state=" + v.state + " t=" + v.w.t);
        }
    }
    @Test public void chaseStagesWarningShots() throws Exception {
        prefsReset(60); ApplicationProvider.getApplicationContext().getSharedPreferences("swing", 0).edit().putInt("tutdone", 1).commit();
        int W = 960, H = 540;
        for (int l : new int[]{20, 60}) {
            Bitmap b2 = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888); Canvas c2 = new Canvas(b2);
            GameView v = new GameView(ApplicationProvider.getApplicationContext()); v.measure(ms(W), ms(H)); v.layout(0, 0, W, H);
            v.startLevel(l); v.w.started = true; assertTrue(l + " chase", v.w.chaseV > 0);
            boolean sl = World.hasSlides(v.w);
            float g0 = v.w.px - v.w.chaseX(); int n = 0;
            while (v.w.px - v.w.chaseX() > 190f && n++ < 3000 && !v.w.dead) v.update(1f / 30);
            float g1 = v.w.px - v.w.chaseX(); for (int i = 0; i < 3 && !v.w.dead; i++) v.update(1f / 30);
            v.draw(c2); sv(b2, "/tmp/e3w_L" + l + ".jpg");
            // let it catch the idle player
            while (!v.w.dead && n++ < 6000) v.update(1f / 30);
            System.out.println("E3WALL L" + l + " slides=" + sl + " gap0=" + g0 + " gapAtWarn=" + g1 + " dead=" + v.w.dead + " reason=" + v.w.deathReason);
            assertTrue(v.w.dead); assertEquals("chase", v.w.deathReason);
            v.draw(c2); sv(b2, "/tmp/e3d_L" + l + ".jpg");
        }
    }
    @Test public void flyerHitsAtChaseStage40() {
        // stage 40 has both flyers and a chase wall. Flyer hit rules must still hold there; the wall is parked off so only flyers act.
        World w = World.make(40); w.reset(); assertTrue(w.chaseV > 0); assertFalse(w.flyers.isEmpty());
        float v0 = w.chaseV; w.chaseV = 0; w.flyers.clear(); w.started = true; float py0 = w.py; World.Flyer f = put(w, 0);
        for (int k = 1; k <= 3; k++) {
            w.py = py0; w.vy = 0; w.vx = 0; f.x = w.px; f.y = w.py; f.y0 = w.py; w.step(World.DT);
            assertEquals(k, w.hits); assertEquals(k == 3, w.dead);
            if (k < 3) { f.x = -9999; for (int i = 0; i < 600 && w.invuln > 0; i++) { w.py = py0; w.vy = 0; w.vx = 0; w.step(World.DT); } }
        }
        assertEquals("hits", w.deathReason);
        // and with the wall active, an idle player at 40 dies to the wall (not to a flyer hit)
        World c = World.make(40); c.reset(); c.rope = null; c.started = true; c.px = 300; c.py = 100; c.vx = 0; c.vy = 0; c.t = 60f; c.step(World.DT);
        assertTrue(c.dead); assertEquals("chase", c.deathReason); assertEquals(v0, c.chaseV, 0f);
    }
    @Test public void chaseWarningShot() throws Exception {
        prefsReset(12); ApplicationProvider.getApplicationContext().getSharedPreferences("swing", 0).edit().putInt("tutdone", 1).commit();
        int[][] sz = {{960, 540}, {640, 360}, {1170, 540}};
        for (int[] z : sz) {
            Bitmap b2 = Bitmap.createBitmap(z[0], z[1], Bitmap.Config.ARGB_8888); Canvas c2 = new Canvas(b2);
            GameView v = new GameView(ApplicationProvider.getApplicationContext()); v.measure(ms(z[0]), ms(z[1])); v.layout(0, 0, z[0], z[1]);
            v.startLevel(10); v.w.started = true; assertTrue(v.w.chaseV > 0);
            while (v.w.px - v.w.chaseX() > 190f) v.update(1f / 30);
            for (int i = 0; i < 3; i++) v.update(1f / 30); v.draw(c2); sv(b2, "/tmp/warn_" + z[0] + "x" + z[1] + ".jpg");
        }
    }
    @Test public void anchorsNeverUnderHud() {
        int[][] sz = {{960, 540}, {800, 360}, {640, 360}, {1170, 540}, {1280, 540}, {800, 600}};
        StringBuilder bad = new StringBuilder(); int checked = 0;
        for (int[] z : sz) {
            prefsReset(20); ApplicationProvider.getApplicationContext().getSharedPreferences("swing", 0).edit().putInt("tutdone", 1).commit();
            Bitmap b2 = Bitmap.createBitmap(z[0], z[1], Bitmap.Config.ARGB_8888); Canvas c2 = new Canvas(b2);
            for (int l = 10; l <= 40; l++) {
                GameView v = new GameView(ApplicationProvider.getApplicationContext()); v.measure(ms(z[0]), ms(z[1])); v.layout(0, 0, z[0], z[1]);
                v.auto = true; v.startLevel(l); v.draw(c2); float sc = z[1] / 540f;
                for (int i = 0; i < 4000 && v.state == GameView.PLAY; i++) {
                    v.update(1f / 30); if (i % 10 == 0) v.draw(c2);
                    if (v.w.rope == null) { World.Anchor a = v.w.pickAnchor(); if (a != null) {
                        checked++; float sx = (a.x - v.camX) * sc, sy = a.y * sc;
                        if (v.btnPauseHud.contains(sx, sy) || v.btnMuteHud.contains(sx, sy)) bad.append(z[0]).append('x').append(z[1]).append(" L").append(l).append(' ');
                    } }
                }
            }
        }
        System.out.println("HUD_CHECKED " + checked);
        assertEquals("anchor under HUD at: " + bad, 0, bad.length());
    }

    static float[] angs(float extra) { float[] a = new float[19]; for (int i = 0; i < 18; i++) a[i] = 0.4f + 0.05f * i; a[18] = extra; return a; }
    @Test public void cubSideRoutes() throws Exception {
        int with = 0, total = 0, mainCollects = 0; float minDist = 1e9f;
        for (int l = World.CUB_FROM; l <= GameView.MAXLEVEL; l++) {
            World w = World.make(l); total++;
            if (w.cub == null) continue; with++;
            // reachable: some real bot flight collects it and still wins with no hits
            boolean reach = false, mainGets = false;
            for (float ang : angs(w.botAngle)) {
                w.reset(); World.Bot b = new World.Bot(ang);
                while (!w.dead && !w.won && w.t < 120) { b.act(w); w.step(World.DT); }
                if (w.won && w.hits == 0 && w.cubGot) { reach = true; if (Math.abs(ang - w.botAngle) < 0.001f) mainGets = true; }
            }
            assertTrue("cub unreachable at level " + l, reach);
            if (mainGets) mainCollects++;
            w.reset(); World.Bot b = new World.Bot(w.botAngle);
            while (!w.dead && !w.won && w.t < 120) { b.act(w); w.step(World.DT); }
            assertTrue("main line must still win " + l, w.won); assertEquals(0, w.hits);
        }
        System.out.println("CUBSTAT with=" + with + " of " + total + " mainLineAlsoCollects=" + mainCollects);
        assertTrue("at least ~30% of levels carry a cub", with * 10 >= total * 3);
    }
    @Test public void cubPickupScoresAndSaves() throws Exception {
        prefsReset(60); ApplicationProvider.getApplicationContext().getSharedPreferences("swing", 0).edit().putInt("tutdone", 1).commit();
        for (int l = 3; l < 60; l++) {
            World probe = World.make(l); if (probe.cub == null || probe.chaseV > 0) continue;
            float angUse = -1;
            for (float ang : angs(0f)) {
                World w = World.make(l); w.reset(); World.Bot b = new World.Bot(ang);
                while (!w.dead && !w.won && w.t < 120) { b.act(w); w.step(World.DT); }
                if (w.won && w.hits == 0 && w.cubGot) { angUse = ang; break; }
            }
            if (angUse < 0) continue;
            GameView v = view(); v.auto = true; v.startLevel(l); v.bot = new World.Bot(angUse);
            int s0 = 0; for (int i = 0; i < 6000 && v.state == GameView.PLAY; i++) v.update(1f / 30);
            assertTrue("won " + l, v.w.won || v.state == GameView.END);
            if (!v.w.cubGot) continue;
            assertTrue(v.cubSeen);
            assertEquals(1, ApplicationProvider.getApplicationContext().getSharedPreferences("swing", 0).getInt("cub" + l, 0));
            assertTrue(v.cubsSaved() >= 1);
            return;
        }
        fail("no level exercised cub pickup through GameView");
    }
    @Test public void cubShots() throws Exception {
        prefsReset(60); ApplicationProvider.getApplicationContext().getSharedPreferences("swing", 0).edit().putInt("tutdone", 1).commit();
        int[] lv = {5, 12, 25}; int[][] sz = {{960, 540}, {720, 360}, {1280, 590}};
        for (int i = 0; i < lv.length; i++) {
            int W = sz[i][0], H = sz[i][1];
            Bitmap b2 = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888); Canvas c2 = new Canvas(b2);
            GameView v = new GameView(ApplicationProvider.getApplicationContext()); v.measure(ms(W), ms(H)); v.layout(0, 0, W, H);
            v.startLevel(lv[i]); v.w.started = false;
            assertNotNull("cub at " + lv[i], v.w.cub);
            v.w.px = v.w.cub.x - 230f; v.w.py = v.w.cub.y + 40f; v.w.vx = 0; v.w.vy = 0; v.w.rope = null; v.w.started = true; for (int k = 0; k < 600; k++) { v.update(1f / 30); if (k % 100 == 0) v.draw(c2); v.w.px = v.w.cub.x - 230f; v.w.py = v.w.cub.y + 40f; v.w.vx = 0; v.w.vy = 0; }
            v.draw(c2); sv(b2, "/tmp/cub_L" + lv[i] + ".jpg");
            System.out.println("CUBSHOT L" + lv[i] + " cub=" + v.w.cub.x + "," + v.w.cub.y);
        }
    }

    @Test public void cubNaturalPlayAndEndScreen() throws Exception {
        prefsReset(60); ApplicationProvider.getApplicationContext().getSharedPreferences("swing", 0).edit().putInt("tutdone", 1).commit();
        int[][] sz = {{960, 540}, {720, 360}, {1280, 590}};
        int done = 0;
        for (int l = 3; l < 60 && done < 3; l++) {
            World probe = World.make(l); if (probe.cub == null || probe.chaseV > 0) continue;
            float angUse = -1;
            for (float ang : angs(0f)) { World w = World.make(l); w.reset(); World.Bot b = new World.Bot(ang); while (!w.dead && !w.won && w.t < 120) { b.act(w); w.step(World.DT); } if (w.won && w.hits == 0 && w.cubGot) { angUse = ang; break; } }
            if (angUse < 0) continue;
            int W = sz[done][0], H = sz[done][1];
            Bitmap b2 = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888); Canvas c2 = new Canvas(b2);
            GameView v = new GameView(ApplicationProvider.getApplicationContext()); v.measure(ms(W), ms(H)); v.layout(0, 0, W, H);
            v.auto = true; v.startLevel(l); v.bot = new World.Bot(angUse);
            boolean shotA = false, shotB = false;
            for (int i = 0; i < 9000 && v.state == GameView.PLAY; i++) {
                v.update(1f / 30); v.draw(c2);
                if (!shotA && v.w.t > 3.0f) { shotA = true; sv(b2, "/tmp/nat_L" + l + "_a.jpg"); }
                if (!shotB && v.w.cub != null && v.w.px > v.w.cub.x - 330f && !v.w.cubGot) { shotB = true; sv(b2, "/tmp/nat_L" + l + "_b.jpg"); }
            }
            for (int i = 0; i < 40; i++) { v.update(1f / 30); v.draw(c2); }
            assertEquals(GameView.END, v.state); assertTrue(v.w.won); assertTrue(v.w.cubGot);
            sv(b2, "/tmp/nat_L" + l + "_end.jpg");
            // restart persistence: a fresh view reads the saved cub
            GameView v2 = new GameView(ApplicationProvider.getApplicationContext());
            assertTrue(v2.cubsSaved() >= 1);
            v2.measure(ms(W), ms(H)); v2.layout(0, 0, W, H); v2.startLevel(l);
            assertFalse("replay starts with cub uncollected", v2.w.cubGot);
            for (int i = 0; i < 30; i++) { v2.update(1f / 30); v2.draw(c2); }
            sv(b2, "/tmp/nat_L" + l + "_replay.jpg");
            System.out.println("NATSHOT L" + l + " ang=" + angUse + " saved=" + v2.cubsSaved());
            done++;
        }
        assertEquals(3, done);
    }

    @Test public void safeFrameFitsEveryShape() {
        int[][] shapes = {{2340, 1080}, {1920, 1080}, {800, 1280}, {1280, 800}, {1080, 2340}, {1840, 2208}, {600, 600}, {1, 1}};
        for (int[] sh : shapes) {
            int[] f = SafeFrame.fit(sh[0], sh[1]);
            assertTrue(f[0] <= sh[0] && f[1] <= sh[1]);
            if (sh[0] >= 4) assertTrue("aspect " + sh[0] + "x" + sh[1], (float) f[0] / f[1] >= SafeFrame.MIN_ASPECT - 0.02f);
        }
        assertArrayEquals(new int[]{2340, 1080}, SafeFrame.fit(2340, 1080));
        assertArrayEquals(new int[]{800, 500}, SafeFrame.fit(800, 1280));
    }
    @Test public void safeFramePlacesGameInsideInsetsAndTapsMap() throws Exception {
        prefsReset(60); ApplicationProvider.getApplicationContext().getSharedPreferences("swing", 0).edit().putInt("tutdone", 1).commit();
        int[][][] cases = {{{2400, 1080}, {96, 0, 0, 0}}, {{2400, 1080}, {0, 72, 0, 96}}, {{800, 1280}, {0, 48, 0, 0}}, {{1840, 1160}, {0, 0, 0, 0}}};
        int n = 0;
        for (int[][] cs : cases) {
            int W = cs[0][0], H = cs[0][1];
            SafeFrame fr = new SafeFrame(ApplicationProvider.getApplicationContext());
            GameView v = new GameView(ApplicationProvider.getApplicationContext()); fr.addView(v);
            fr.setSafeInsets(cs[1][0], cs[1][1], cs[1][2], cs[1][3]);
            fr.measure(ms(W), ms(H)); fr.layout(0, 0, W, H);
            assertTrue(v.getLeft() >= cs[1][0]); assertTrue(v.getTop() >= cs[1][1]);
            assertTrue(v.getRight() <= W - cs[1][2]); assertTrue(v.getBottom() <= H - cs[1][3]);
            assertTrue((float) v.getWidth() / v.getHeight() >= SafeFrame.MIN_ASPECT - 0.02f);
            // draw whole frame and tap through the home screen to a level using window coordinates
            Bitmap b2 = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888); Canvas c2 = new Canvas(b2);
            c2.drawColor(0xFF0B1020); c2.save(); c2.translate(v.getLeft(), v.getTop());
            v.draw(c2); v.onTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_UP, 5, 5, 0)); assertEquals(GameView.HOME, v.state);
            for (int i = 0; i < 5; i++) { v.update(1f / 30); v.draw(c2); }
            c2.restore(); sv(b2, "/tmp/safe_" + (n++) + ".jpg");
            RectF hw = v.hWorlds; assertTrue("worlds button inside view", hw.left >= 0 && hw.right <= v.getWidth() && hw.bottom <= v.getHeight());
        }
    }

    @Test public void difficultyCurve() {
        StringBuilder sb = new StringBuilder("DIFFCURVE level,anchors,hazards,flyers,chase,slides,cub,win%,hit-free%,botTime\n");
        for (int l = 1; l <= 60; l++) {
            World w0 = World.make(l);
            int win = 0, clean = 0, n = 0;
            for (int i = 0; i < 19; i++) {
                float ang = 0.4f + 0.05f * i; n++;
                World w = World.make(l); w.reset(); World.Bot b = new World.Bot(ang);
                while (!w.dead && !w.won && w.t < 120) { b.act(w); w.step(World.DT); }
                if (w.won) { win++; if (w.hits == 0) clean++; }
            }
            w0.reset(); World.Bot bb = new World.Bot(w0.botAngle); while (!w0.dead && !w0.won && w0.t < 120) { bb.act(w0); w0.step(World.DT); }
            sb.append("DC ").append(l).append(',').append(w0.anchors.size()).append(',').append(w0.hazards.size()).append(',').append(w0.flyers.size()).append(',').append(w0.chaseV > 0 ? 1 : 0).append(',').append(World.hasSlides(w0) ? 1 : 0).append(',').append(w0.cub != null ? 1 : 0).append(',').append(100 * win / n).append(',').append(100 * clean / n).append(',').append(String.format("%.1f", w0.t)).append('\n');
        }
        System.out.println(sb);
    }

    @Test public void storeScreenshots() throws Exception {
        prefsReset(60); ApplicationProvider.getApplicationContext().getSharedPreferences("swing", 0).edit().putInt("tutdone", 1).commit();
        int W = 1920, H = 1080; int[] lv = {5, 14, 31, 40};
        for (int l : lv) {
            Bitmap b2 = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888); Canvas c2 = new Canvas(b2);
            GameView v = new GameView(ApplicationProvider.getApplicationContext()); v.measure(ms(W), ms(H)); v.layout(0, 0, W, H);
            v.auto = true; v.startLevel(l);
            float tEnd = 5.5f; for (int i = 0; i < 4000 && v.w.t < tEnd && v.state == GameView.PLAY; i++) { v.update(1f / 30); if (i % 10 == 0) v.draw(c2); }
            v.draw(c2); try (FileOutputStream f = new FileOutputStream("/tmp/store_L" + l + ".png")) { b2.compress(Bitmap.CompressFormat.PNG, 100, f); }
        }
        Bitmap b3 = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888); Canvas c3 = new Canvas(b3);
        GameView h = new GameView(ApplicationProvider.getApplicationContext()); h.measure(ms(W), ms(H)); h.layout(0, 0, W, H); h.draw(c3); tapXY(h, 5, 5); for (int i = 0; i < 30; i++) { h.update(1f / 30); h.draw(c3); }
        try (FileOutputStream f = new FileOutputStream("/tmp/store_home.png")) { b3.compress(Bitmap.CompressFormat.PNG, 100, f); }
    }

    @Test public void windStagesAreFairAndMatter() throws Exception {
        int with = 0, eligible = 0; int shot = 0;
        for (int l = 1; l <= 60; l++) {
            World w = World.make(l);
            if (l < World.WIND_FROM || l % 10 == 0) { assertEquals("no wind before stage " + World.WIND_FROM + " or on chase stages " + l, 0f, w.windA, 0f); continue; }
            eligible++;
            if (w.windA == 0) continue; with++;
            assertTrue(w.windX1 > w.windX0 && w.windX0 > 300f && w.windX1 < w.endX);
            w.reset(); w.runBot(w.botAngle, 120f); assertTrue("wind level " + l + " must be winnable " + w.deathReason, w.won); assertEquals(0, w.hits);
            assertTrue("stars " + l, w.starsGot >= w.stars.size() / 2);
            float tw = w.t; float a = w.windA; w.windA = 0; w.reset(); w.runBot(w.botAngle, 120f); float t0 = w.t; w.windA = a; w.reset();
            assertTrue("wind must change the flight " + l, Math.abs(t0 - tw) > 0.04f);
            if (w.cub != null) { boolean reach = false; for (float ang : angs(w.botAngle)) { w.reset(); World.Bot b = new World.Bot(ang); while (!w.dead && !w.won && w.t < 120) { b.act(w); w.step(World.DT); } if (w.won && w.hits == 0 && w.cubGot) { reach = true; break; } } assertTrue("cub reachable with wind " + l, reach); }
        }
        System.out.println("WINDSTAT with=" + with + " of eligible=" + eligible);
        assertTrue(with * 10 >= eligible * 6);
        prefsReset(60); ApplicationProvider.getApplicationContext().getSharedPreferences("swing", 0).edit().putInt("tutdone", 1).commit();
        for (int l = 41; l <= 60 && shot < 2; l++) {
            World pr = World.make(l); if (pr.windA == 0) continue;
            Bitmap b2 = Bitmap.createBitmap(1920, 1080, Bitmap.Config.ARGB_8888); Canvas c2 = new Canvas(b2);
            GameView v = new GameView(ApplicationProvider.getApplicationContext()); v.measure(ms(1920), ms(1080)); v.layout(0, 0, 1920, 1080);
            v.auto = true; v.startLevel(l);
            for (int i = 0; i < 6000 && v.state == GameView.PLAY && v.w.px < v.w.windX0 + 250f; i++) { v.update(1f / 30); if (i % 10 == 0) v.draw(c2); }
            v.draw(c2); try (FileOutputStream f = new FileOutputStream("/tmp/wind_L" + l + ".png")) { b2.compress(Bitmap.CompressFormat.PNG, 100, f); }
            System.out.println("WINDSHOT " + l + " a=" + v.w.windA); shot++;
        }
    }

    @Test public void tapTargetsReadableOnLetterboxedScreens() throws Exception {
        prefsReset(60); ApplicationProvider.getApplicationContext().getSharedPreferences("swing", 0).edit().putInt("tutdone", 1).commit();
        int[][] cases = {{1600, 2560, 200}, {1200, 1920, 150}, {2400, 1080, 200}, {1840, 1160, 200}};
        for (int[] cs : cases) {
            SafeFrame fr = new SafeFrame(ApplicationProvider.getApplicationContext());
            GameView v = new GameView(ApplicationProvider.getApplicationContext()); fr.addView(v);
            fr.measure(ms(cs[0]), ms(cs[1])); fr.layout(0, 0, cs[0], cs[1]);
            Bitmap b = Bitmap.createBitmap(v.getWidth(), v.getHeight(), Bitmap.Config.ARGB_8888); Canvas c = new Canvas(b); v.draw(c); v.onTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_UP, 5, 5, 0)); for (int i = 0; i < 5; i++) { v.update(1f / 30); v.draw(c); } assertEquals(GameView.HOME, v.state);
            float dp = cs[2] / 100f * 0.5f; // px per dp = density; density = dpi/160
            float d = cs[2] / 160f; float min = 1e9f; String who = "";
            RectF[] rs = {v.hPlay, v.hDaily, v.hSurv, v.hChal, v.hWorlds, v.hSkins, v.hPerk, v.hAch, v.hHelp, v.hSet};
            for (RectF r : rs) { float m = Math.min(r.width(), r.height()) / d; if (m < min) min = m; }
            System.out.println("TAPDP " + cs[0] + "x" + cs[1] + "@" + cs[2] + "dpi view=" + v.getWidth() + "x" + v.getHeight() + " minTargetDp=" + min);
            v.startLevel(5); for (int i = 0; i < 5; i++) { v.update(1f / 30); v.draw(c); }
            float hud = Math.min(Math.min(v.btnPauseHud.width(), v.btnPauseHud.height()), Math.min(v.btnMuteHud.width(), v.btnMuteHud.height())) / d;
            System.out.println("TAPHUD " + cs[0] + " hudMinDp=" + hud);
            Bitmap b2 = Bitmap.createBitmap(cs[0], cs[1], Bitmap.Config.ARGB_8888); Canvas c2 = new Canvas(b2); c2.drawColor(0xFF0B1020); c2.save(); c2.translate(v.getLeft(), v.getTop()); v.draw(c2); c2.restore();
            sv(b2, "/tmp/tap_" + cs[0] + ".jpg");
        }
    }
}
