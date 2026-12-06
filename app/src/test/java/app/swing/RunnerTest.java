package app.swing;

import static org.junit.Assert.*;
import android.graphics.*;
import android.view.MotionEvent;
import android.view.View;
import androidx.test.core.app.ApplicationProvider;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34)
public class RunnerTest {
    static int ms(int s) { return View.MeasureSpec.makeMeasureSpec(s, View.MeasureSpec.EXACTLY); }
    GameView view() {
        GameView v = new GameView(ApplicationProvider.getApplicationContext());
        v.measure(ms(960), ms(540));
        v.layout(0, 0, 960, 540);
        return v;
    }

    @Test public void everyRunnerLevelIsSolvable() {
        for (int l = 1; l <= RunnerWorld.LEVELS; l++) {
            RunnerWorld w = RunnerWorld.make(l);
            assertTrue("runner level " + l + " solvability", w.runBot(120f));
            assertEquals("hits at level " + l, 0, w.hits);
            assertTrue("endX reached at level " + l, w.px >= w.endX);
        }
    }

    @Test public void jumpingAndDoubleJumpingPhysics() {
        RunnerWorld w = RunnerWorld.make(1);
        w.reset();
        assertTrue(w.onGround);
        w.jump();
        assertFalse(w.onGround);
        assertTrue(w.vy < 0);
        assertEquals(1, w.jumpsLeft);

        // Mid-air second jump
        w.jump();
        assertEquals(0, w.jumpsLeft);

        // Third jump attempt should do nothing
        float vyBefore = w.vy;
        w.jump();
        assertEquals(vyBefore, w.vy, 0.001f);
    }

    @Test public void shootingConsumesAmmoAndDestroysObstacles() {
        RunnerWorld w = RunnerWorld.make(1);
        w.reset();
        int initialAmmo = w.ammo;
        assertTrue(w.shoot());
        assertEquals(initialAmmo - 1, w.ammo);
        assertEquals(1, w.bullets.size());

        // Place obstacle right in front of bullet
        RunnerWorld.Obstacle o = new RunnerWorld.Obstacle();
        o.x = w.bullets.get(0).x + 20f;
        o.y = w.bullets.get(0).y;
        o.r = 20f;
        o.hp = 1;
        w.obstacles.add(o);

        w.step(0.1f);
        assertTrue(o.destroyed);
        assertEquals(1, w.kills);
    }

    @Test public void ammoBoxReplenishesAmmo() {
        RunnerWorld w = RunnerWorld.make(1);
        w.reset();
        w.ammo = 2;
        RunnerWorld.AmmoBox box = new RunnerWorld.AmmoBox();
        box.x = w.px + 10f;
        box.y = w.py;
        box.amount = 6;
        w.ammoBoxes.add(box);

        w.step(0.05f);
        assertTrue(box.got);
        assertEquals(8, w.ammo);
    }

    @Test public void gameViewIntegrationRunnerMode() {
        GameView v = view();
        v.startRunner(1);
        assertEquals(GameView.RUNNER, v.state);
        assertNotNull(v.rw);

        // Tap left half to jump
        v.onTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, 200, 300, 0));
        assertFalse(v.rw.onGround);

        // Tap right half to shoot
        int initialBullets = v.rw.bullets.size();
        v.onTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, 700, 300, 0));
        assertEquals(initialBullets + 1, v.rw.bullets.size());
    }
}
