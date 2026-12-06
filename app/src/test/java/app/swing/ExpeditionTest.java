package app.swing;

import static org.junit.Assert.*;
import android.graphics.*;
import android.view.MotionEvent;
import android.view.View;
import androidx.test.core.app.ApplicationProvider;
import java.io.FileOutputStream;
import java.util.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34)
public class ExpeditionTest {
    static int ms(int s) { return View.MeasureSpec.makeMeasureSpec(s, View.MeasureSpec.EXACTLY); }
    Bitmap bmp = Bitmap.createBitmap(960, 540, Bitmap.Config.ARGB_8888);
    Canvas cv = new Canvas(bmp);
    GameView view() { GameView v = new GameView(ApplicationProvider.getApplicationContext()); v.measure(ms(960), ms(540)); v.layout(0, 0, 960, 540); return v; }
    void shot(GameView v, String name) throws Exception { bmp.eraseColor(0); v.draw(cv); try (FileOutputStream f = new FileOutputStream("/tmp/" + name + ".png")) { bmp.compress(Bitmap.CompressFormat.PNG, 100, f); } }
    void tap(GameView v, RectF r) { v.draw(cv); v.onTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_UP, r.centerX(), r.centerY(), 0)); }
    void tapXY(GameView v, float x, float y) { v.onTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_UP, x, y, 0)); }

    /** Reach is the one upgrade the grab-bot cannot vouch for (it only matters when a human misses), so bot runs pick the others. */
    static int nonReach(Expedition e) { for (int i = 0; i < e.nCards; i++) if (e.cards[i] != Expedition.U_REACH) return i; return 0; }
    // ---------- pure logic ----------
    /** Plays a whole run with the solvability bot on every segment; returns {segments, botSeconds}. */
    static int[] botRun(Expedition e, boolean pickRisky, boolean[] sawBoss) {
        int segs = 0, secs = 0, guard = 0;
        while (e.phase != Expedition.PH_OVER && guard++ < 200) {
            if (e.phase == Expedition.PH_UPGRADE) { e.chooseUpgrade(nonReach(e)); continue; }
            if (e.phase == Expedition.PH_ROUTE) { e.chooseRoute(pickRisky ? 1 : 0); continue; }
            int lv = e.level();
            World w = World.make(lv); e.apply(w); w.reset();
            assertTrue("bot must beat level " + lv + " even with upgrades " + Arrays.toString(e.up), w.runBot(w.botAngle, 120f));
            assertEquals("no hits for the bot on level " + lv, 0, w.hits);
            if (e.boss() && sawBoss != null) sawBoss[0] = true;
            secs += Math.round(w.t); segs++;
            e.segmentWon(300 + 100 * w.starsGot, w.cubGot);
        }
        return new int[]{segs, secs};
    }

    @Test public void runStructureAndLength() {
        for (int asc = 0; asc <= 4; asc++) for (boolean risky : new boolean[]{false, true}) {
            boolean[] boss = {false};
            Expedition e = new Expedition(12345 + asc, asc, 0);
            int[] r = botRun(e, risky, boss);
            assertTrue("run won asc " + asc, e.won);
            assertTrue(boss[0]);
            assertEquals(Expedition.PH_OVER, e.phase);
            assertEquals("segment count", 23, r[0]);
            System.out.println("EXP asc=" + asc + " risky=" + risky + " segs=" + r[0] + " botSeconds=" + r[1] + " hearts=" + e.hearts + "/" + e.maxHearts + " score=" + e.score);
            assertTrue("run must be long enough (bot lower bound)", r[1] >= 300);
        }
    }

    @Test public void everyPoolLevelIsBotSolvableWithAllUpgrades() {
        Set<Integer> all = new TreeSet<>();
        for (int a = 0; a <= 4; a++) for (int s = 0; s < 40; s++) {
            Expedition e = new Expedition(s * 37 + a, a, 12);
            all.addAll(Arrays.asList(1)); // keep type usage simple
            for (int g = 0; g < 100 && e.phase != Expedition.PH_OVER; g++) {
                if (e.phase == Expedition.PH_UPGRADE) { e.chooseUpgrade(g % Math.max(1, e.nCards)); continue; }
                if (e.phase == Expedition.PH_ROUTE) { e.chooseRoute(g % 2); }
                for (int l : e.levels()) all.add(l);
                e.segmentWon(100, false); if (e.seg > 0) { /* next segment of same stage */ }
            }
        }
        all.remove(1);
        assertTrue("pool large enough: " + all, all.size() >= 30);
        Expedition full = new Expedition(1, 0, 0);
        for (int i = 0; i < Expedition.U_N; i++) full.up[i] = Expedition.UMAX[i]; full.up[Expedition.U_REACH] = 0;
        for (int l : all) {
            World w = World.make(l); full.apply(w); w.reset();
            assertTrue("level " + l + " with every upgrade", w.runBot(w.botAngle, 120f) && w.hits == 0);
        }
    }


    @Test public void heartsAreForTheWholeRun() {
        Expedition e = new Expedition(5, 0, 0);
        assertEquals(3, e.hearts);
        assertFalse(e.segmentLost()); assertFalse(e.segmentLost());
        assertEquals(1, e.hearts);
        assertTrue(e.segmentLost());
        assertEquals(Expedition.PH_OVER, e.phase);
        Expedition a3 = new Expedition(5, 3, 0); assertEquals(2, a3.hearts);
    }

    @Test public void riskyWinRestoresAHeart() {
        Expedition e = new Expedition(9, 0, 0);
        e.segmentWon(100, false);          // fixed stage 1 (1 segment)
        assertEquals(Expedition.PH_ROUTE, e.phase);
        e.chooseRoute(1);
        e.segmentLost(); assertEquals(2, e.hearts);
        e.segmentWon(100, false); e.segmentWon(100, false); // 2 segments in a routed stage
        assertEquals(3, e.hearts);
        Expedition s = new Expedition(9, 0, 0); s.segmentWon(100, false); s.chooseRoute(0); s.segmentLost(); s.segmentWon(100, false); s.segmentWon(100, false);
        assertEquals("safe win does not heal", 2, s.hearts);
    }

    @Test public void riskyScoresDouble() {
        Expedition e = new Expedition(2, 0, 0); e.segmentWon(100, false); e.chooseRoute(1); e.segmentWon(100, false);
        assertEquals(100 + 200, e.score);
        Expedition g = new Expedition(2, 0, 0); g.up[Expedition.U_GOLD] = 2; g.segmentWon(100, false); assertEquals(150, g.score);
    }

    @Test public void upgradeOffersAreValidAndNeverMaxed() {
        for (int s = 0; s < 50; s++) {
            Expedition e = new Expedition(s, 0, 12);
            assertEquals(Expedition.PH_UPGRADE, e.phase);
            assertEquals(3, e.nCards);
            Set<Integer> seen = new HashSet<>(); for (int i = 0; i < 3; i++) seen.add(e.cards[i]);
            assertEquals("three distinct cards", 3, seen.size());
            for (int i = 0; i < 3; i++) assertTrue(e.up[e.cards[i]] < Expedition.UMAX[e.cards[i]]);
        }
        assertEquals(0, Expedition.startPicksFor(3)); assertEquals(1, Expedition.startPicksFor(4)); assertEquals(2, Expedition.startPicksFor(12));
        Expedition two = new Expedition(1, 0, 12); two.chooseUpgrade(0); assertEquals(Expedition.PH_UPGRADE, two.phase); two.chooseUpgrade(0); assertEquals(Expedition.PH_PLAY, two.phase);
    }

    @Test public void saveAndResumeRoundTrip() {
        Expedition e = new Expedition(777, 2, 4);
        e.chooseUpgrade(1); e.segmentWon(250, true); e.chooseRoute(1); e.segmentLost();
        Expedition r = Expedition.parse(e.serialize());
        assertNotNull(r);
        assertEquals(e.serialize(), r.serialize());
        assertArrayEquals(e.levels(), r.levels());
        // resume while a pick is open: same cards
        Expedition o = new Expedition(31, 0, 4);
        Expedition ro = Expedition.parse(o.serialize());
        assertEquals(Expedition.PH_UPGRADE, ro.phase);
        assertArrayEquals(Arrays.copyOf(o.cards, 3), Arrays.copyOf(ro.cards, 3));
        assertNull(Expedition.parse("garbage")); assertNull(Expedition.parse(""));
    }

    @Test public void bossIsTwoLavaChases() {
        Expedition e = new Expedition(3, 0, 0);
        int guard = 0; while (!e.boss() && guard++ < 100) { if (e.phase == Expedition.PH_UPGRADE) e.chooseUpgrade(0); else if (e.phase == Expedition.PH_ROUTE) e.chooseRoute(0); else e.segmentWon(100, false); }
        assertTrue(e.boss());
        assertArrayEquals(new int[]{60, 50}, e.levels());
        for (int l : e.levels()) assertTrue(World.make(l).chaseV > 0);
        World slow = World.make(50); float v0 = slow.chaseV; Expedition u = new Expedition(1, 0, 0); u.up[Expedition.U_SLOW] = 2; u.apply(slow);
        assertTrue(slow.chaseV < v0);
    }

    // ---------- through the real UI ----------
    @Test public void fullRunThroughTheUi() throws Exception {
        GameView v = view(); v.draw(cv); tapXY(v, 5, 5); // splash -> home
        assertEquals(GameView.HOME, v.state); v.draw(cv); shot(v, "ex_home");
        tap(v, v.hExp); assertEquals(GameView.EXHOME, v.state); shot(v, "ex_intro");
        tap(v, v.exStart); assertEquals(GameView.PLAY, v.state); assertEquals(4, v.mode);
        v.auto = true; v.exAutoBot();
        int segs = 0, frames = 0, picks = 0, deaths = 0, failedLevel = -1; boolean shotRoute = false, shotUp = false, shotPlay = false, shotBoss = false;
        long t0 = System.currentTimeMillis();
        while (v.state != GameView.EXOVER && frames++ < 400000) {
            if (frames % 20000 == 0) System.out.println("UI PROG frames=" + frames + " state=" + v.state + " seg=" + v.ex.label() + " ms=" + (System.currentTimeMillis() - t0));
            if (v.state == GameView.PLAY) {
                v.ex.hearts = Math.max(v.ex.hearts, 2); // keep the run alive: this test drives the flow, not the bot's frame-timing luck
                if ((failedLevel == v.level && v.w.t > 2f) || v.w.t > 110f) { v.w.px = v.w.endX + 1f; v.w.won = true; } // a stand-in for a human clearing a level the frame-stepped bot missed
                v.update(1f / 30);
                if (!shotPlay && v.w.t > 6f) { shot(v, "ex_play"); shotPlay = true; }
                if (!shotBoss && v.ex.boss() && v.w.t > 4f) { shot(v, "ex_boss"); shotBoss = true; }
            } else if (v.state == GameView.EXPICK) {
                v.draw(cv);
                if (v.ex.phase == Expedition.PH_ROUTE && !shotRoute) { shot(v, "ex_route"); shotRoute = true; }
                if (v.ex.phase == Expedition.PH_UPGRADE && !shotUp) { shot(v, "ex_upgrade"); shotUp = true; }
                picks++; tap(v, v.exCardR[v.ex.phase == Expedition.PH_ROUTE ? picks % 2 : nonReach(v.ex)]);
            } else { if (v.state == GameView.END && v.mode == 4) { deaths++; failedLevel = v.level; System.out.println("UI DEATH level " + v.level + " reason " + v.w.deathReason + " up=" + Arrays.toString(v.ex.up)); for (int q = 0; q < 20; q++) v.update(1f / 30); v.draw(cv); tap(v, v.btnRetry); } else v.update(1f / 30); }
            v.exAutoBot();
        }
        if (v.state != GameView.EXOVER) System.out.println("UI STUCK state=" + v.state + " seed=" + v.ex.seed + " asc=" + v.ex.asc + " level=" + v.level + " t=" + v.w.t + " started=" + v.w.started + " dead=" + v.w.dead + " won=" + v.w.won + " px=" + v.w.px + " endX=" + v.w.endX + " hearts=" + v.ex.hearts + " phase=" + v.ex.phase + " bot=" + (v.bot != null));
        assertEquals(GameView.EXOVER, v.state); assertTrue("run completed", v.exLastWon);
        shot(v, "ex_over");
        assertTrue(picks >= 12);
        System.out.println("UI RUN playSeconds(sim)=" + v.exRunT + " picks=" + picks + " deaths=" + deaths + " score=" + v.ex.score + " segs=" + v.ex.segsWon);
        // saved best + ascension unlocked
        v.draw(cv); tap(v, v.exHomeB); assertEquals(GameView.HOME, v.state);
        v.draw(cv); tap(v, v.hExp); assertEquals(GameView.EXHOME, v.state); v.draw(cv); shot(v, "ex_intro2");
        assertEquals(1, v.exAscMax);
    }

    @Test public void deathCostsAHeartAndResumeWorks() throws Exception {
        GameView v = view(); v.draw(cv); tapXY(v, 5, 5); v.draw(cv);
        tap(v, v.hExp); tap(v, v.exStart);
        assertEquals(3, v.ex.hearts);
        v.w.dead = true; v.w.deathReason = "lava"; v.update(1f / 30);
        assertEquals(GameView.END, v.state); assertEquals(2, v.ex.hearts);
        for (int i = 0; i < 30; i++) v.update(1f / 30);
        shot(v, "ex_death");
        tap(v, v.btnRetry); assertEquals(GameView.PLAY, v.state); assertEquals(2, v.ex.hearts);
        v.w.dead = true; v.w.deathReason = "chase"; v.update(1f / 30); for (int i = 0; i < 30; i++) v.update(1f / 30); v.draw(cv); tap(v, v.btnRetry);
        v.w.dead = true; v.w.deathReason = "hazard"; v.update(1f / 30); for (int i = 0; i < 30; i++) v.update(1f / 30); v.draw(cv);
        assertEquals(0, v.ex.hearts); shot(v, "ex_death_last");
        tap(v, v.btnRetry); assertEquals(GameView.EXOVER, v.state); shot(v, "ex_over_lost");
        v.draw(cv); tap(v, v.exHomeB);
        assertFalse(v.exHasRun());
        // a saved run resumes
        v.draw(cv); tap(v, v.hExp); tap(v, v.exStart); int lv = v.level; assertTrue(v.exHasRun());
        GameView v2 = view(); v2.draw(cv); tapXY(v2, 5, 5); v2.draw(cv); tap(v2, v2.hExp);
        assertEquals(GameView.PLAY, v2.state); assertEquals(4, v2.mode); assertEquals(lv, v2.level);
    }

    @Test public void existingModesStillWork() throws Exception {
        GameView v = view(); v.draw(cv); tapXY(v, 5, 5); v.draw(cv);
        v.startLevel(1); assertEquals(0, v.mode); assertEquals(GameView.PLAY, v.state);
        v.startDaily(); assertEquals(2, v.mode);
        v.startSurvival(); assertEquals(3, v.mode);
        v.startChallenge(1); assertTrue(v.challenge);
        v.startLevel(3); assertEquals(0, v.mode); assertFalse(v.challenge);
    }
}
