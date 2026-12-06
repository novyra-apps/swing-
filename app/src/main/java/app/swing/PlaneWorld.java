package app.swing;

import java.util.*;

/**
 * Airplane mode: the fox flies a plane left to right. Hold to climb, release to sink.
 * Rock gates and floating mines block the way; three hits end the flight.
 * Pure Java, separate from the rope World so the rope mode is untouched.
 */
public class PlaneWorld {
    public static final float FLOOR = 505f, CEIL = 24f, R = 20f, DT = 1f / 120f;
    public static final int MAXHITS = 3, LEVELS = 20;
    public static final float START_X = 120f, START_Y = 270f;

    public static class Gate { public float x, w, cy, gap; }
    public static class Mine { public float x, y0, amp, w, ph, r; public float y; }
    public static class Zone { public float x0, x1, ay, mul = 1f; }
    public static class Pick { public float x, y; public boolean got, shield, magnet; }

    public int level;
    public float vx, endX;
    public List<Gate> gates = new ArrayList<>();
    public List<Mine> mines = new ArrayList<>();
    public List<Pick> picks = new ArrayList<>();
    public List<Zone> zones = new ArrayList<>();
    public float[] rx, ry; // route polyline used by the solvability bot

    public float t, px, py, vy, invuln, boostT, boostCd, magnetT;
    public boolean held, started, dead, won, shield;
    public int hits, hitSeq, shieldSeq, bounceSeq, boostSeq, starsGot, starsTotal;
    public String deathReason = "";

    void updateMines() { for (Mine m : mines) m.y = m.y0 + (m.amp == 0 ? 0 : m.amp * (float) Math.sin(m.w * t + m.ph)); }

    public void reset() {
        t = 0; px = START_X; py = START_Y; vy = 0; invuln = 0; boostT = 0; boostCd = 0; magnetT = 0;
        held = started = dead = won = shield = false;
        hits = hitSeq = shieldSeq = bounceSeq = boostSeq = starsGot = 0; deathReason = "";
        for (Pick k : picks) k.got = false;
        updateMines();
    }

    public void press() { if (!dead && !won) { held = true; started = true; } }
    public void release() { held = false; }
    public boolean turbo() {
        if (dead || won || boostCd > 0) return false;
        boostT = 0.65f; boostCd = 3.0f; boostSeq++; invuln = Math.max(invuln, 0.65f);
        return true;
    }

    void hit(String why) {
        if (invuln > 0) return;
        if (shield) { shield = false; shieldSeq++; invuln = 1.0f; return; }
        hits++; hitSeq++; invuln = 1.4f;
        if (hits >= MAXHITS) { dead = true; deathReason = why; }
    }

    public void step(float dt) {
        if (dead || won) return;
        t += dt; updateMines();
        if (boostT > 0) boostT = Math.max(0f, boostT - dt);
        if (boostCd > 0) boostCd = Math.max(0f, boostCd - dt);
        if (magnetT > 0) magnetT = Math.max(0f, magnetT - dt);
        float target = held ? -235f : 190f;
        vy += (target - vy) * Math.min(1f, 5f * dt);
        float mul = boostT > 0 ? 1.65f : 1f;
        for (Zone z : zones) if (px >= z.x0 && px <= z.x1) { vy += z.ay * dt; mul *= z.mul; }
        py += vy * dt; px += vx * mul * dt;
        if (invuln > 0) invuln = Math.max(0f, invuln - dt);
        if (py < CEIL) { py = CEIL; if (vy < 0) vy = 0; }
        if (py + R > FLOOR) {
            py = FLOOR - R - 4f; vy = -250f; bounceSeq++;
            hit("ground"); if (dead) return;
        }
        for (Gate g : gates) {
            if (px + R - 4f > g.x && px - R + 4f < g.x + g.w && (py - R + 3f < g.cy - g.gap / 2 || py + R - 3f > g.cy + g.gap / 2)) { hit("rock"); if (dead) return; }
        }
        for (Mine m : mines) {
            float dx = m.x - px, dy = m.y - py, lim = R * 0.75f + m.r * 0.85f;
            if (dx * dx + dy * dy < lim * lim) { hit("mine"); if (dead) return; }
        }
        float pickRad = R + (magnetT > 0 ? 95f : 16f);
        for (Pick k : picks) if (!k.got) {
            float dx = k.x - px, dy = k.y - py;
            if (dx * dx + dy * dy < pickRad * pickRad) {
                k.got = true;
                if (k.shield) shield = true;
                else if (k.magnet) magnetT = 6.0f;
                else starsGot++;
            }
        }
        if (px >= endX) won = true;
    }

    public float routeY(float x) {
        if (x <= rx[0]) return ry[0];
        for (int i = 1; i < rx.length; i++) if (x <= rx[i]) {
            float f = (x - rx[i - 1]) / (rx[i] - rx[i - 1]);
            f = 0.5f - 0.5f * (float) Math.cos(f * Math.PI);
            return ry[i - 1] + (ry[i] - ry[i - 1]) * f;
        }
        return ry[ry.length - 1];
    }

    /** Baseline pilot used only to prove a level can be flown with no hits. */
    public static class Bot {
        public void act(PlaneWorld w) {
            float tgt = w.routeY(w.px + 90f);
            if (w.py + w.vy * 0.22f > tgt) w.press(); else w.release();
        }
    }

    public boolean runBot(float maxT) {
        reset(); Bot b = new Bot();
        while (!dead && !won && t < maxT) { b.act(this); step(DT); }
        return won;
    }

    public static float speedFor(int level) { return 250f + 6f * (level - 1); }

    public static final int T_GATES = 0, T_SLALOM = 1, T_TUNNEL = 2, T_MINES = 3, T_GUST = 4, T_SURGE = 5;
    static final int[] MINLV = {1, 1, 1, 2, 4, 6};
    public int[] secType = new int[0];
    public float[] secX = new float[0];

    public static int findAttempt(int level) { for (int a = 0; ; a++) if (tryMake(level, a) != null) return a; }

    public static PlaneWorld make(int level) {
        level = Math.max(1, Math.min(LEVELS, level));
        for (int a = 0; ; a++) { PlaneWorld w = tryMake(level, a); if (w != null) return w; }
    }

    static float clamp(float v, float a, float b) { return Math.max(a, Math.min(b, v)); }

    static void addGate(PlaneWorld w, List<Float> xs, List<Float> ys, float x, float y, float gap) {
        Gate g = new Gate(); g.x = x - 32f; g.w = 64f; g.cy = y; g.gap = gap; w.gates.add(g);
        xs.add(x); ys.add(y);
    }

    static void addMine(PlaneWorld w, float x, float y, float amp, Random r) {
        if (y - amp < 60f || y + amp > FLOOR - 70f) return;
        Mine m = new Mine(); m.x = x; m.y0 = y; m.amp = amp; m.w = 1.2f + r.nextFloat() * 1.3f; m.ph = r.nextFloat() * 6.28f; m.r = 17f + r.nextFloat() * 5f;
        w.mines.add(m);
    }

    static PlaneWorld tryMake(int level, int attempt) {
        Random r = new Random(level * 9176L + attempt * 7331L + 13);
        PlaneWorld w = new PlaneWorld();
        w.level = level; w.vx = speedFor(level);
        boolean simple = attempt >= 120;
        float d = (level - 1) / 19f;
        int nSec = 5 + level / 2;
        boolean[] used = new boolean[6];
        List<Float> xs = new ArrayList<>(), ys = new ArrayList<>();
        xs.add(START_X); ys.add(START_Y);
        float x = 640f, y = START_Y;
        w.secType = new int[nSec]; w.secX = new float[nSec];
        int prev = -1;
        for (int s = 0; s < nSec; s++) {
            float dd = Math.min(1f, d + 0.25f * s / nSec);
            float gapB = 240f - 100f * dd, stepMax = 45f + 85f * dd;
            int type;
            if (simple || s == 0) type = T_GATES;
            else if (level >= 2 && s == 2) type = T_MINES;
            else {
                type = prev;
                for (int k = 0; k < 14 && (type == prev || MINLV[type] > level || (used[type] && k < 10)); k++) type = r.nextInt(6);
                if (type == prev || MINLV[type] > level) type = T_GATES;
            }
            used[type] = true; prev = type; w.secType[s] = type; w.secX[s] = x;
            float py0 = y;
            if (type == T_GATES) {
                int n = 4 + r.nextInt(3); float spacing = Math.max(250f, 335f - 70f * dd), px0 = x - spacing;
                for (int i = 0; i < n; i++) {
                    float ny = clamp(y + (r.nextFloat() - 0.5f) * 2f * stepMax, 125f, 395f);
                    if (level >= 3 && i > 0 && r.nextFloat() < 0.3f + 0.3f * dd) {
                        boolean moving = level >= 5 && r.nextFloat() < 0.45f; float amp = moving ? 22f + r.nextFloat() * 22f : 0f;
                        float mid = (y + ny) / 2f, off = 82f + amp + r.nextFloat() * 40f, sg = r.nextBoolean() ? 1f : -1f;
                        float my = mid + sg * off; if (my < 60f + amp || my > FLOOR - 70f - amp) { sg = -sg; my = mid + sg * off; }
                        addMine(w, (px0 + x) / 2f, my, amp, r);
                    }
                    y = ny; addGate(w, xs, ys, x, y, gapB + (level < 4 && s < 3 ? 30f : 0f)); px0 = x;
                    x += spacing + r.nextFloat() * 50f;
                }
            } else if (type == T_SLALOM) {
                int n = 4 + r.nextInt(3); float spacing = Math.max(270f, 320f - 40f * dd), swing = 150f + 60f * dd;
                float sg = r.nextBoolean() ? 1f : -1f;
                for (int i = 0; i < n; i++) { y = clamp(270f + sg * swing / 2f, 130f, 390f); sg = -sg; addGate(w, xs, ys, x, y, gapB + 20f); x += spacing; }
            } else if (type == T_TUNNEL) {
                int n = 8 + r.nextInt(4); float amp = 40f + 40f * dd, ph = r.nextBoolean() ? 1f : -1f, c = y;
                for (int i = 0; i < n; i++) { y = clamp(c + ph * amp * (float) Math.sin(0.8f * i), 140f, 385f); addGate(w, xs, ys, x, y, gapB + 10f); x += 185f; }
            } else if (type == T_MINES) {
                int n = 7 + r.nextInt(3) + (int) (3 * dd); float ph = r.nextFloat() * 6.28f, c = y, corr = 100f - 20f * dd;
                for (int i = 0; i < n; i++) {
                    y = clamp(c + 85f * (float) Math.sin(0.9f * i + ph) - 85f * (float) Math.sin(ph), 150f, 380f);
                    xs.add(x); ys.add(y);
                    for (int sgn = -1; sgn <= 1; sgn += 2) {
                        boolean moving = level >= 5 && r.nextFloat() < 0.4f; float amp = moving ? 16f + r.nextFloat() * 14f : 0f;
                        addMine(w, x, y + sgn * (corr + amp), amp, r);
                    }
                    x += 170f;
                }
            } else if (type == T_GUST) {
                Zone z = new Zone(); z.x0 = x - 200f; z.ay = (r.nextBoolean() ? 1f : -1f) * (380f + 120f * dd);
                for (int i = 0; i < 4; i++) { y = clamp(y + (r.nextFloat() - 0.5f) * 2f * stepMax * 0.8f, 130f, 390f); addGate(w, xs, ys, x, y, gapB + 15f); x += 300f; }
                z.x1 = x - 100f; w.zones.add(z);
            } else {
                Zone z = new Zone(); z.x0 = x - 250f; z.mul = 1.35f + 0.15f * dd;
                for (int i = 0; i < 4; i++) { y = clamp(y + (r.nextFloat() - 0.5f) * 2f * stepMax * 0.8f, 130f, 390f); addGate(w, xs, ys, x, y, gapB + 20f); x += 420f; }
                z.x1 = x - 150f; w.zones.add(z);
            }
            x += 120f;
        }
        xs.add(x + 200f); ys.add(y);
        w.endX = x + 260f;
        w.rx = new float[xs.size()]; w.ry = new float[xs.size()];
        for (int i = 0; i < xs.size(); i++) { w.rx[i] = xs.get(i); w.ry[i] = ys.get(i); }
        // stars along the route, a shield now and then
        int k = 0;
        for (float sx = 480f; sx < w.endX - 200f; sx += 150f, k++) {
            Pick s = new Pick(); s.x = sx; s.y = w.routeY(sx);
            s.shield = level >= 3 && k % 9 == 8;
            s.magnet = !s.shield && level >= 2 && k % 11 == 5;
            boolean free = true;
            for (Mine m : w.mines) if (Math.hypot(m.x - s.x, m.y0 - s.y) < m.r + m.amp + 38f) free = false;
            if (free) { w.picks.add(s); if (!s.shield && !s.magnet) w.starsTotal++; }
        }
        if (!w.runBot(160f) || w.hits != 0 || w.starsGot < w.starsTotal * 0.8f) return null;
        w.reset();
        return w;
    }
}
