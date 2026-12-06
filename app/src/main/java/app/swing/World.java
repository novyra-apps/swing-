package app.swing;

import java.util.*;

/** Pure-Java rope-swing physics. World units: view is 540 high, y grows downward. */
public class World {
    public static final float MINROPE = 120f, REEL = 40f, PUMP = 170f;
    public static final float G = 1500f, FLOOR = 505f, R = 17f, REACH = 330f, DT = 1f / 240f;

    public static class Anchor { public float x, y0, amp, w, ph; public float y; public float x0, ampX, wX, phX; public int kind; public float grabT; public boolean broken; }
    public static class Star { public float x, y; public boolean got, plane; }
    public static class Cub { public float x, y; public boolean got; }
    public static class Portal { public float x1, y1, x2, y2, r = 28f, cooldown; public boolean flipGravity; }
    public static class BossOrb { public float x, y, vx, vy, r = 14f; public boolean active = true; }
    public static class BossBolt { public float x, y, vx, vy; public boolean active = true; }
    public static final float CUB_R = 34f;
    public Cub cub; public boolean cubGot;
    public float windX0, windX1, windA; // wind zone: while flying inside [windX0, windX1] the hero is pushed sideways by windA px/s^2
    public static final int WIND_FROM = 41;
    public static class Flyer { public float x, y, r, y0, amp, w, ph; public boolean nearChecked; }
    public static final float INVULN = 1.4f;
    public static final int MAXHITS = 3;
    public static final int LIMITED_PULLS_INIT = 8;
    public static class Hazard { public float x, y, r, y0, amp, w, ph; public boolean nearChecked; }

    public int level;
    public float botAngle = 0.75f;
    public float endX;
    public List<Anchor> anchors = new ArrayList<>();
    public List<Star> stars = new ArrayList<>();
    public List<Hazard> hazards = new ArrayList<>();
    public List<Flyer> flyers = new ArrayList<>();
    public List<Portal> portals = new ArrayList<>();
    public List<BossOrb> bossOrbs = new ArrayList<>();
    public List<BossBolt> bossBolts = new ArrayList<>();
    public float chaseV, chaseX0; public float lavaPad; public boolean bounce; public int bounceSeq; public float pumpK = 1f, reach = REACH, grav = G, pickR = 14f; public boolean shield; public int shieldSeq; public float grace; public int hits; public float invuln, lastHitX, lastHitY; public int hitSeq;

    public float t, px, py, vx, vy;
    public static final float PLANE_T = 2.5f, PLANE_V = 260f, PULL_MIN = 0.25f;
    public boolean planesOn = true, held; public float planeT, pull; public int planeSeq, boostSeq, nearMissSeq;
    public Anchor rope; public float ropeLen;
    public boolean dead, won, started;
    public int starsGot;
    public String deathReason = "";
    public boolean invertedGravity; private boolean invertedApplied;
    public boolean chronoRush; public float chronoTimer = 20f;
    public boolean fogMode;
    public boolean limitedPull; public int pullsLeft = LIMITED_PULLS_INIT;
    public boolean freefallMode; public float freefallGoalY = 3200f, freefallVy = 380f;
    public boolean portalMode;
    public boolean rubberMode;
    public boolean magnetMode;
    public boolean hyperMode;
    public boolean bungeeMode;
    public boolean balloonMode;
    public boolean heistMode; public float heistTimer = 15f;
    public static class RubberPad {
        public float x1, x2;
        public RubberPad(float x1, float x2) { this.x1 = x1; this.x2 = x2; }
    }
    public List<RubberPad> rubberPads = new ArrayList<>();

    public boolean isRubberPad(float x) {
        for (RubberPad pad : rubberPads) {
            if (x >= pad.x1 && x <= pad.x2) return true;
        }
        if (rubberMode) {
            float period = 380f;
            float off = (x % period + period) % period;
            return off >= 80f && off <= 240f;
        }
        return false;
    }
    public boolean spireMode; public float spireLavaY = 620f, spireLavaV = 75f, spireBestY = 400f, spireNextAnchorY = 260f;
    public boolean bossActive, bossDefeated, bossCombatOn; public float bossHp = 12f, bossMaxHp = 12f, bossX, bossY, bossFireT, bossHitFlash;
    private float bossBeamDmgAcc;
    private Random spireRnd = new Random(77);

    void updateAnchors() {
        for (Anchor a : anchors) { a.y = a.y0 + (a.amp == 0 ? 0 : a.amp * (float) Math.sin(a.w * t + a.ph)); if (a.ampX != 0) a.x = a.x0 + a.ampX * (float) Math.sin(a.wX * t + a.phX); else if (a.x0 != 0) a.x = a.x0; }
        for (Hazard h : hazards) h.y = h.y0 + (h.amp == 0 ? 0 : h.amp * (float) Math.sin(h.w * t + h.ph));
        for (Flyer f : flyers) f.y = f.y0 + f.amp * (float) Math.sin(f.w * t + f.ph);
    }

    public void reset() {
        t = 0; dead = won = false; started = freefallMode; starsGot = 0; cubGot = false; rope = null; planeT = 0; pull = 0; deathReason = ""; hits = 0; invuln = 0; hitSeq = 0; grace = 0; nearMissSeq = 0;
        grav = (freefallMode ? 0f : (invertedGravity ? -G : G));
        chronoTimer = 22f;
        pullsLeft = LIMITED_PULLS_INIT;
        bossDefeated = false; bossHp = bossMaxHp; bossOrbs.clear(); bossBolts.clear(); bossFireT = 1.8f; bossHitFlash = 0f; bossBeamDmgAcc = 0f;
        for (Star s : stars) s.got = false;
        for (Anchor a : anchors) { a.grabT = 0f; a.broken = false; }
        for (Hazard h : hazards) h.nearChecked = false;
        for (Flyer f : flyers) f.nearChecked = false;
        for (Portal p : portals) p.cooldown = 0f;
        updateAnchors();
        if (freefallMode) {
            px = 270f; py = 120f; vx = 0; vy = freefallVy;
            rope = null; started = true;
        } else if (spireMode) {
            Anchor a = anchors.get(0);
            ropeLen = 150f; rope = a;
            px = a.x - 100f; py = a.y + (float) Math.sqrt(ropeLen * ropeLen - 100f * 100f);
            vx = 0; vy = 0;
            spireLavaY = 640f; spireLavaV = 75f; spireBestY = py;
        } else if (invertedGravity) {
            if (!invertedApplied) {
                for (Anchor ac : anchors) { ac.y0 = Math.max(300f, FLOOR - (ac.y0 - 40f)); ac.y = ac.y0; }
                for (Hazard hz : hazards) { hz.y0 = Math.max(120f, FLOOR - hz.y0); hz.y = hz.y0; }
                for (Star st : stars) { st.y = Math.max(100f, FLOOR - st.y); }
                invertedApplied = true;
            }
            Anchor a = anchors.get(0);
            ropeLen = 170f; rope = a;
            px = a.x - 120f; py = a.y - (float) Math.sqrt(ropeLen * ropeLen - 120f * 120f);
            vx = 0; vy = 0;
        } else {
            Anchor a = anchors.get(0);
            ropeLen = 170f; rope = a;
            px = a.x - 120f; py = a.y + (float) Math.sqrt(ropeLen * ropeLen - 120f * 120f);
            vx = 0; vy = 0;
        }
        bossX = px + 360f; bossY = 220f;
    }

    public Anchor pickAnchor() {
        Anchor best = pickWithin(REACH);
        if (best == null && reach > REACH) best = pickWithin(reach); // long rope only helps when nothing is in normal reach
        return best;
    }

    private Anchor pickWithin(float lim) {
        Anchor best = null; float bestScore = -1e9f;
        for (Anchor a : anchors) {
            if (a.broken) continue;
            float dx = a.x - px;
            if (spireMode) {
                float dyUp = py - a.y;
                float d = (float) Math.sqrt(dx * dx + dyUp * dyUp);
                if (dyUp < 20f || d > lim) continue;
                float score = -Math.abs(d - 210f) + dyUp * 0.25f;
                if (score > bestScore) { bestScore = score; best = a; }
                continue;
            }
            float dy = invertedGravity ? (py - a.y) : (a.y - py);
            float d = (float) Math.sqrt(dx * dx + (a.y - py) * (a.y - py));
            if (dy > -60f || d > lim || dx < -40f) continue;
            float score = -Math.abs(d - 240f) + dx * 0.15f;
            if (score > bestScore) { bestScore = score; best = a; }
        }
        return best;
    }

    public boolean press() {
        if (dead || won) return false;
        if (limitedPull && pullsLeft <= 0) return false;
        started = true; held = true;
        if (planeT > 0) return false;
        if (rope != null) return true;
        Anchor best = pickAnchor();
        if (best == null) return false;
        if (limitedPull) pullsLeft--;
        rope = best;
        float dx = best.x - px, dy = best.y - py;
        ropeLen = (float) Math.sqrt(dx * dx + dy * dy);
        return true;
    }

    /** Releasing after dragging backward while hanging gives a quick forward slingshot. */
    public void release() {
        if (rope != null && pull >= PULL_MIN && planeT <= 0) {
            vx += 300f * pull; vy -= 90f * pull; boostSeq++;
            float sp = (float) Math.sqrt(vx * vx + vy * vy);
            if (sp > 1000f) { vx *= 1000f / sp; vy *= 1000f / sp; }
            if (bossActive && bossCombatOn && !bossDefeated) {
                BossBolt bolt = new BossBolt();
                bolt.x = px; bolt.y = py;
                float dx = bossX - px, dy = bossY - py, d = Math.max(1f, (float) Math.hypot(dx, dy));
                bolt.vx = dx / d * 850f; bolt.vy = dy / d * 850f;
                bossBolts.add(bolt);
            }
        }
        pull = 0; rope = null; held = false;
    }

    /** Second chance (rewarded): re-attach to a nearby anchor with a clear spot, restore hits, short grace. Returns false if impossible. */
    public boolean revive() {
        if (!dead || won || spireMode) return false;
        Anchor pick = null; float bd = 1e9f;
        for (Anchor a : anchors) {
            if (a.broken) continue;
            float dyOff = (float) Math.sqrt(ropeLen0 * ropeLen0 - 100f * 100f);
            float nx = a.x - 100f, ny = invertedGravity ? (a.y - dyOff) : (a.y + dyOff);
            if (a.x < px - 260f || a.x > px + 500f || a.x > endX - 150f) continue;
            if (invertedGravity ? (ny - R < 60f || ny + R > FLOOR - 20f) : (ny + R > FLOOR - 70f)) continue;
            boolean clear = true;
            for (Hazard h : hazards) if (Math.abs(h.x - nx) < 160f && Math.abs(h.y - ny) < 160f) clear = false;
            float d = Math.abs(a.x - px); if (clear && d < bd) { bd = d; pick = a; }
        }
        if (pick == null) return false;
        updateAnchors();
        float dyOff = (float) Math.sqrt(ropeLen0 * ropeLen0 - 100f * 100f);
        rope = pick; ropeLen = ropeLen0; px = pick.x - 100f; py = invertedGravity ? (pick.y - dyOff) : (pick.y + dyOff);
        if (chaseV > 0) chaseX0 = (pick.x - 100f) - 300f - chaseV * t;
        vx = 110f; vy = 0f; dead = false; deathReason = ""; hits = 0; invuln = INVULN; grace = 1.6f; started = true;
        return true;
    }
    static final float ropeLen0 = 170f;

    public void step(float dt) {
        if (dead || won) return;
        t += dt;
        if (chaseV > 0 && px <= chaseX() + R) { dead = true; deathReason = "chase"; return; }
        if (freefallMode) {
            started = true;
            vy = freefallVy;
            px += vx * dt;
            px = Math.max(70f, Math.min(470f, px));
            py += vy * dt;
            for (Hazard h : hazards) if (h.amp != 0) h.x = h.y0 > 0 ? Math.max(85f, Math.min(455f, h.x + h.amp * (float) Math.cos(h.w * t + h.ph) * dt)) : h.x;
            for (Star s : stars) if (!s.got) {
                float dx = s.x - px, dy = s.y - py;
                if (dx * dx + dy * dy < (R + Math.max(24f, pickR)) * (R + Math.max(24f, pickR))) { s.got = true; starsGot++; }
            }
            if (grace <= 0 && invuln <= 0) {
                for (Hazard h : hazards) {
                    float dx = h.x - px, dy = h.y - py;
                    if (dx * dx + dy * dy < (R + h.r - 2f) * (R + h.r - 2f)) {
                        if (shield) { shield = false; shieldSeq++; invuln = INVULN; break; }
                        hits++; hitSeq++; invuln = INVULN; lastHitX = h.x; lastHitY = h.y;
                        if (hits >= MAXHITS) { dead = true; deathReason = "hazard"; return; }
                        break;
                    }
                }
            }
            if (grace > 0) grace = Math.max(0f, grace - dt);
            if (invuln > 0) invuln = Math.max(0f, invuln - dt);
            if (py >= freefallGoalY) won = true;
            return;
        }
        if (chronoRush) {
            chronoTimer -= dt;
            if (chronoTimer <= 0) { dead = true; deathReason = "time"; return; }
        }
        if (heistMode) {
            heistTimer -= dt;
            if (heistTimer <= 0) { dead = true; deathReason = "time"; return; }
        }
        if (balloonMode) {
            float buoyant = (held || pull > 0) ? 850f : -480f;
            vy += buoyant * dt;
        }
        updateAnchors();
        if (planeT > 0) {
            planeT -= dt; rope = null; pull = 0; grace = Math.max(grace, 0.3f); invuln = Math.max(invuln, 0.3f);
            vx += (Math.max(vx, PLANE_V) - vx) * Math.min(1f, 3f * dt);
            float lift = (py > FLOOR - 120f ? 300f : 0f) - (py < 90f ? 300f : 0f);
            vy += (-vy * 5f - lift) * dt;
            if (bossActive && bossCombatOn && !bossDefeated) {
                bossBeamDmgAcc += 3.0f * dt;
                if (bossBeamDmgAcc >= 0.5f) { bossHp = Math.max(0f, bossHp - bossBeamDmgAcc); bossBeamDmgAcc = 0f; bossHitFlash = 0.15f; if (bossHp <= 0) { bossDefeated = true; bossOrbs.clear(); } }
            }
            if (planeT <= 0) {
                planeT = 0; grace = Math.max(grace, 0.6f);
                if (held) { Anchor g = pickAnchor(); if (g == null) g = pickWithin(reach * 1.5f); if (g != null) { rope = g; float gx = g.x - px, gy = g.y - py; ropeLen = (float) Math.sqrt(gx * gx + gy * gy); } }
            }
        } else vy += grav * dt;
        if (rope != null) {
            ropeLen = Math.max(MINROPE, ropeLen - REEL * dt);
            float sp = (float) Math.sqrt(vx * vx + vy * vy);
            if (spireMode) {
                if (sp > 1f) { vx += vx / sp * PUMP * 1.15f * dt; vy += (vy / sp * PUMP * 1.15f - 280f) * dt; }
            } else if (sp > 1f && vx > 0) { vx += vx / sp * PUMP * pumpK * dt; vy += vy / sp * PUMP * pumpK * dt; }
            if (rope.kind == 1) {
                rope.grabT += dt;
                if (rope.grabT >= 0.95f) { rope.broken = true; rope = null; pull = 0; }
            } else if (rope.kind == 2) {
                rope.grabT += dt;
                if (rope.grabT >= 0.20f) {
                    vx = Math.max(vx + 220f, 440f);
                    vy = invertedGravity ? Math.max(vy + 180f, 320f) : Math.min(vy - 180f, -340f);
                    boostSeq++; rope = null; pull = 0;
                }
            }
        }
        if (windA != 0 && rope == null && px > windX0 && px < windX1) vx += windA * dt;
        if (hyperMode) {
            float sp = (float) Math.hypot(vx, vy);
            if (sp > 550f) invuln = Math.max(invuln, 0.4f);
        }
        px += vx * (hyperMode ? 1.35f : 1f) * dt; py += vy * (hyperMode ? 1.35f : 1f) * dt;
        if (spireMode) {
            if (px < 70f) { px = 70f; vx = Math.abs(vx) * 0.7f; }
            if (px > 470f) { px = 470f; vx = -Math.abs(vx) * 0.7f; }
            spireBestY = Math.min(spireBestY, py);
            spireLavaV = 48f + Math.min(65f, Math.max(0f, (400f - spireBestY) * 0.008f));
            spireLavaY = Math.min(spireLavaY - spireLavaV * dt, spireBestY + 520f);
            ensureSpireAhead();
        }
        if (rope != null) {
            float dx = px - rope.x, dy = py - rope.y;
            float d = (float) Math.sqrt(dx * dx + dy * dy);
            float maxRope = bungeeMode ? ropeLen * 1.45f : ropeLen;
            if (d > maxRope) {
                float nx = dx / d, ny = dy / d;
                px = rope.x + nx * maxRope; py = rope.y + ny * maxRope;
                float vn = vx * nx + vy * ny;
                if (vn > 0) { vx -= vn * nx * (bungeeMode ? 1.8f : 1f); vy -= vn * ny * (bungeeMode ? 1.8f : 1f); }
            }
        }
        for (Portal p : portals) {
            if (p.cooldown > 0) p.cooldown = Math.max(0f, p.cooldown - dt);
            float dx = px - p.x1, dy = py - p.y1;
            if (p.cooldown <= 0 && dx * dx + dy * dy < (R + p.r) * (R + p.r)) {
                px = p.x2; py = p.y2; rope = null; pull = 0; p.cooldown = 1.2f; grace = Math.max(grace, 0.35f);
                if (p.flipGravity) { grav = -grav; invertedGravity = grav < 0; }
                break;
            }
        }
        if (magnetMode) {
            for (Star s : stars) if (!s.got) {
                float dx = px - s.x, dy = py - s.y;
                float d = (float) Math.sqrt(dx * dx + dy * dy);
                if (d < 240f && d > 1f) { s.x += (dx / d) * 320f * dt; s.y += (dy / d) * 320f * dt; }
            }
            for (Hazard h : hazards) {
                float dx = px - h.x, dy = py - h.y;
                float d = (float) Math.sqrt(dx * dx + dy * dy);
                if (d < 170f && d > 35f) { h.x += (dx / d) * 70f * dt; h.y += (dy / d) * 70f * dt; }
            }
        }
        for (Star s : stars) if (!s.got) {
            float dx = s.x - px, dy = s.y - py;
            float effPickR = magnetMode ? 130f : pickR;
            if (dx * dx + dy * dy < (R + effPickR) * (R + effPickR)) {
                s.got = true; starsGot++;
                if (chronoRush) chronoTimer = Math.min(30f, chronoTimer + 3.5f);
                if (heistMode) heistTimer = Math.min(30f, heistTimer + 2.5f);
                if (limitedPull) pullsLeft = Math.min(18, pullsLeft + 1);
                if (spireMode) spireLavaY = Math.min(spireLavaY, spireLavaY + 45f);
                if (s.plane && planesOn) { planeT = PLANE_T; planeSeq++; rope = null; pull = 0; }
                if (bossActive && bossCombatOn && !bossDefeated) {
                    BossBolt bolt = new BossBolt();
                    bolt.x = px; bolt.y = py;
                    float bdx = bossX - px, bdy = bossY - py, bd = Math.max(1f, (float) Math.hypot(bdx, bdy));
                    bolt.vx = bdx / bd * 820f; bolt.vy = bdy / bd * 820f;
                    bossBolts.add(bolt);
                }
            }
        }
        if (cub != null && !cubGot) { float dx = cub.x - px, dy = cub.y - py; if (dx * dx + dy * dy < (R + CUB_R) * (R + CUB_R)) cubGot = true; }
        for (Hazard h : hazards) {
            float dx = h.x - px, dy = h.y - py;
            float d2 = dx * dx + dy * dy;
            float hitR = R + h.r - 4f;
            if (grace <= 0 && d2 < hitR * hitR) {
                if (shield) { shield = false; shieldSeq++; grace = 1.0f; invuln = INVULN; }
                else if (spireMode) {
                    hits++; hitSeq++; invuln = INVULN; lastHitX = h.x; lastHitY = h.y;
                    if (hits >= MAXHITS) { dead = true; deathReason = "hazard"; return; }
                } else { dead = true; deathReason = "hazard"; return; }
            } else if (!h.nearChecked && grace <= 0 && px > h.x && d2 < (hitR + 24f) * (hitR + 24f)) {
                h.nearChecked = true; nearMissSeq++;
            }
        }
        if (grace > 0) grace = Math.max(0f, grace - dt);
        if (invuln > 0) invuln = Math.max(0f, invuln - dt);
        else for (Flyer f : flyers) {
            float dx = f.x - px, dy = f.y - py;
            float d2 = dx * dx + dy * dy;
            float hitR = R + f.r - 5f;
            if (d2 < hitR * hitR) {
                if (shield) { shield = false; shieldSeq++; invuln = INVULN; break; }
                hits++; hitSeq++; invuln = INVULN; lastHitX = f.x; lastHitY = f.y;
                if (hits >= MAXHITS) { dead = true; deathReason = "hits"; return; }
                break;
            } else if (!f.nearChecked && px > f.x && d2 < (hitR + 24f) * (hitR + 24f)) {
                f.nearChecked = true; nearMissSeq++;
            }
        }
        if (bossActive && bossCombatOn && !bossDefeated) {
            bossX = Math.min(endX - 80f, Math.max(px + 320f, bossX));
            bossY = 200f + 100f * (float) Math.sin(t * 2.1f);
            if (bossHitFlash > 0) bossHitFlash = Math.max(0f, bossHitFlash - dt);
            bossFireT -= dt;
            if (bossFireT <= 0 && px < endX - 420f) {
                bossFireT = Math.max(1.4f, 2.7f - level * 0.012f);
                BossOrb orb = new BossOrb();
                orb.x = bossX - 30f; orb.y = bossY;
                float dx = (px + 100f) - orb.x, dy = py - orb.y, d = Math.max(1f, (float) Math.hypot(dx, dy));
                orb.vx = dx / d * 240f; orb.vy = dy / d * 240f;
                bossOrbs.add(orb);
            }
            for (Iterator<BossOrb> it = bossOrbs.iterator(); it.hasNext();) {
                BossOrb o = it.next();
                o.x += o.vx * dt; o.y += o.vy * dt;
                if (o.x < px - 300f || o.y < -60f || o.y > FLOOR + 60f) { it.remove(); continue; }
                float dx = o.x - px, dy = o.y - py;
                if (grace <= 0 && invuln <= 0 && dx * dx + dy * dy < (R + o.r - 3f) * (R + o.r - 3f)) {
                    it.remove();
                    if (shield) { shield = false; shieldSeq++; invuln = INVULN; }
                    else {
                        hits++; hitSeq++; invuln = INVULN; lastHitX = o.x; lastHitY = o.y;
                        if (hits >= MAXHITS) { dead = true; deathReason = "hits"; return; }
                    }
                }
            }
            for (Iterator<BossBolt> it = bossBolts.iterator(); it.hasNext();) {
                BossBolt b = it.next();
                float dx = bossX - b.x, dy = bossY - b.y, d = (float) Math.hypot(dx, dy);
                if (d < 42f) {
                    it.remove();
                    bossHp = Math.max(0f, bossHp - 2.5f);
                    bossHitFlash = 0.25f;
                    if (bossHp <= 0) { bossDefeated = true; bossOrbs.clear(); break; }
                    continue;
                }
                b.x += dx / d * 900f * dt; b.y += dy / d * 900f * dt;
            }
        }
        if (spireMode) {
            if (py + R > spireLavaY) {
                if (bounce || rubberMode) { bounce = false; bounceSeq++; py = spireLavaY - R - 4f; vy = -1050f; rope = null; invuln = Math.max(invuln, 0.8f); grace = 0.8f; }
                else { dead = true; deathReason = "lava"; return; }
            }
            return;
        }
        if (invertedGravity) {
            if (py - R < 35f) {
                if (rubberMode) { bounceSeq++; py = 35f + R + 2f; vy = 1050f; rope = null; invuln = Math.max(invuln, 0.8f); }
                else { dead = true; deathReason = "lava"; return; }
            }
            if (py + R > FLOOR + 60f) { dead = true; deathReason = "sky"; return; }
        } else {
            if (planeT <= 0 && py + R > FLOOR + lavaPad) {
                if (bounce) { bounce = false; bounceSeq++; py = FLOOR - R - 2f; vy = -820f; rope = null; invuln = Math.max(invuln, 0.8f); grace = 0.8f; }
                else if (isRubberPad(px)) { bounceSeq++; py = FLOOR - R - 2f; vy = -1080f; rope = null; invuln = Math.max(invuln, 0.8f); grace = 0.8f; }
                else { dead = true; deathReason = "lava"; return; }
            }
            if (py - R < -80f) { dead = true; deathReason = "sky"; return; }
        }
        if (px >= endX) won = true;
    }

    public float chaseX() { return chaseX0 + chaseV * t; }

    public static class Bot {
        float relAngle;
        public Bot(float relAngle) { this.relAngle = relAngle; }
        public void act(World w) {
            w.planesOn = false; // the bot is the baseline solvability check: levels never need the plane bonus
            if (w.rope == null) {
                if (w.vy > 0 || w.py > 300) w.press();
            } else {
                float dx = w.px - w.rope.x;
                float ang = (float) Math.atan2(dx, w.py - w.rope.y);
                Anchor next = null;
                for (Anchor a : w.anchors) if (a.x > w.rope.x + 60) { next = a; break; }
                boolean forward = w.vx > 0;
                if (forward && ang > relAngle && w.py < w.rope.y + w.ropeLen * 0.95f) w.release();
                else if (next == null && ang > 0.2f) w.release();
            }
        }
    }

    public boolean runBot(float relAngle, float maxTime) {
        reset();
        Bot b = new Bot(relAngle);
        while (!dead && !won && t < maxTime) { b.act(this); step(DT); }
        return won;
    }

    /** Attempt numbers that produced a bot-verified level, precomputed so a phone does not search at runtime. */
    static final int[] ATT = {1,0,0,0,3,0,3,1,0,2,0,0,5,0,1,2,6,10,13,28,24,3,9,20,0,0,26,24,45,31,36,41,2,196,83,10,135,18,70,177,88,14,93,45,211,237,124,115,846,122,333,355,634,398,973,360,193,56,184,597,248,601,324,244,265,213,460,522,916,841,276,77,184,648,86,309,515,398,568,364,108,53,254,1556,258,189,575,17,86,452,1239,572,531,564,333,111,170,241,207,48,1199,1354,1425,368,1094,148,456,457,730,1121,409,157,350,207,747,430,1790,673,75,381};

    public static int findAttempt(int level) {
        for (int attempt = 0; ; attempt++) if (tryMake(level, attempt) != null) return attempt;
    }

    public static World make(int level) {
        if (level >= 1 && level <= ATT.length) {
            World w = tryMake(level, ATT[level - 1]);
            if (w != null) return w;
        }
        for (int attempt = 0; ; attempt++) {
            World w = tryMake(level, attempt);
            if (w != null) return w;
        }
    }

    public static World makeFreefall(int level) {
        World w = new World();
        w.freefallMode = true;
        w.level = level;
        w.freefallGoalY = 3000f + level * 220f;
        w.freefallVy = 360f + Math.min(level, 20) * 10f;
        w.endX = 3500f;
        Random rnd = new Random(level * 1337L + 99);
        int nh = 14 + Math.min(level, 14);
        float span = w.freefallGoalY - 500f;
        for (int i = 0; i < nh; i++) {
            Hazard h = new Hazard();
            h.r = 22f + rnd.nextFloat() * 12f;
            h.x = 90f + rnd.nextFloat() * 360f;
            h.y0 = 350f + i * (span / nh) + rnd.nextFloat() * 70f;
            h.y = h.y0;
            if (level >= 3 && i % 3 == 1) { h.amp = 55f + rnd.nextFloat() * 45f; h.w = 1.6f + rnd.nextFloat(); h.ph = rnd.nextFloat() * 6.28f; }
            w.hazards.add(h);
        }
        int ns = 10 + Math.min(level, 10);
        for (int i = 0; i < ns; i++) {
            Star s = new Star();
            s.x = 100f + rnd.nextFloat() * 340f;
            s.y = 300f + i * (span / ns) + rnd.nextFloat() * 50f;
            w.stars.add(s);
        }
        w.reset();
        return w;
    }

    /** Endless Vertical Spire: swing upward infinitely while rising lava chases from below. */
    public static World makeSpire(int seed) {
        World w = new World();
        w.spireMode = true;
        w.level = 1;
        w.endX = 1e9f;
        w.spireRnd = new Random(seed * 9973L + 29);
        Anchor start = new Anchor();
        start.x = 320f; start.x0 = 320f; start.y0 = 260f; start.y = 260f;
        w.anchors.add(start);
        w.spireNextAnchorY = 120f;
        w.ensureSpireAhead();
        w.reset();
        return w;
    }

    public void ensureSpireAhead() {
        if (!spireMode) return;
        float targetTop = spireBestY - 1200f;
        while (spireNextAnchorY > targetTop) {
            Anchor a = new Anchor();
            a.x = 120f + spireRnd.nextFloat() * 300f;
            a.x0 = a.x;
            a.y0 = spireNextAnchorY;
            a.y = a.y0;
            if (spireNextAnchorY < -800f && spireRnd.nextFloat() < 0.28f) {
                a.ampX = 30f + spireRnd.nextFloat() * 35f; a.wX = 1.2f + spireRnd.nextFloat(); a.phX = spireRnd.nextFloat() * 6.28f;
            }
            anchors.add(a);
            if (spireRnd.nextFloat() < 0.72f) {
                Star s = new Star();
                s.x = Math.max(95f, Math.min(445f, a.x + (spireRnd.nextFloat() - 0.5f) * 140f));
                s.y = a.y0 + 55f;
                stars.add(s);
            }
            if (spireNextAnchorY < -300f && spireRnd.nextFloat() < 0.42f) {
                Hazard h = new Hazard();
                h.r = 16f + spireRnd.nextFloat() * 7f;
                h.x = a.x < 270f ? (320f + spireRnd.nextFloat() * 110f) : (100f + spireRnd.nextFloat() * 110f);
                h.y0 = a.y0 - 40f; h.y = h.y0;
                hazards.add(h);
            }
            spireNextAnchorY -= 110f + spireRnd.nextFloat() * 40f;
        }
    }

    /** Portal & Gravity Shift Mode: combines standard rope swinging with paired teleport portals, spring anchors, and fragile anchors. */
    public static World makePortal(int level) {
        World w = make(Math.max(4, Math.min(60, 6 + level * 3)));
        w.portalMode = true;
        w.level = level;
        Random pr = new Random(level * 8191L + 37);
        int nAnchors = w.anchors.size();
        for (int i = 2; i < nAnchors - 2; i++) {
            float roll = pr.nextFloat();
            if (roll < 0.22f) w.anchors.get(i).kind = 2; // spring booster anchor
            else if (roll < 0.40f && i % 2 == 1) w.anchors.get(i).kind = 1; // fragile anchor (0.95s)
        }
        int numPortals = Math.min(3, 1 + level / 3);
        float span = w.endX - 900f;
        for (int i = 0; i < numPortals && span > 400f; i++) {
            Portal pt = new Portal();
            pt.x1 = 480f + (i + 0.35f) * (span / numPortals);
            pt.y1 = 170f + pr.nextFloat() * 170f;
            pt.x2 = pt.x1 + 260f + pr.nextFloat() * 140f;
            pt.y2 = 170f + pr.nextFloat() * 120f;
            pt.flipGravity = false;
            w.portals.add(pt);
        }
        w.reset();
        return w;
    }

    public static final int FLYER_FROM = 31;

    /** Experimental: some anchors also slide sideways. Kept only if the bot still wins without hits; amplitude shrinks until it does. */
    static void addSlides(World w, int level, float used) {
        int n = w.anchors.size();
        for (int seed = 0; seed < 4; seed++) {
            Random sr = new Random(level * 271828L + seed * 977L + 3);
            float[] pick = new float[n], amp = new float[n], ww = new float[n], ph = new float[n];
            for (int i = 0; i < n; i++) { pick[i] = sr.nextFloat(); amp[i] = 38f + sr.nextFloat() * 32f; ww[i] = 0.9f + sr.nextFloat() * 0.9f; ph[i] = sr.nextFloat() * 6.28f; }
            for (float sc : new float[]{1f, 0.75f, 0.5f}) {
                int cnt = 0;
                for (int i = 0; i < n; i++) {
                    Anchor a = w.anchors.get(i);
                    if (i >= 2 && i < n - 1 && pick[i] < 0.45f) { a.ampX = amp[i] * sc; a.wX = ww[i]; a.phX = ph[i]; cnt++; } else { a.ampX = 0; }
                }
                if (cnt == 0) continue;
                w.reset();
                if (w.runBot(used, 120f) && w.hits == 0) return;
            }
        }
        for (Anchor a : w.anchors) { a.ampX = 0; a.x = a.x0; }
    }

    public static boolean hasSlides(World w) { for (Anchor a : w.anchors) if (a.ampX != 0) return true; return false; }

    /** Experimental chase: a lava wall advances from behind. Speed is chosen so the bot keeps a safe gap. */
    static void addChase(World w, float used) {
        // Calibrate the wall speed on the baseline run: plane stars are a player bonus, not part of the pace.
        boolean[] pl = new boolean[w.stars.size()];
        for (int i = 0; i < pl.length; i++) { pl[i] = w.stars.get(i).plane; w.stars.get(i).plane = false; }
        addChase0(w, used);
        for (int i = 0; i < pl.length; i++) w.stars.get(i).plane = pl[i];
        w.reset();
    }
    static void addChase0(World w, float used) {
        w.reset(); w.chaseV = 0;
        if (!w.runBot(used, 120f)) return;
        float tw = w.t, start = 100f, avg = (w.endX - start) / tw;
        for (float k : new float[]{0.6f, 0.5f, 0.4f}) {
            w.chaseV = avg * k; w.chaseX0 = start - 330f; w.reset();
            Bot b = new Bot(used); float minGap = 1e9f;
            while (!w.dead && !w.won && w.t < 120f) { b.act(w); w.step(DT); minGap = Math.min(minGap, w.px - w.chaseX()); }
            if (w.won && w.hits == 0 && minGap > 220f) return;
        }
        w.chaseV = 0;
    }


    /** Side-route cub: a caged cub hangs on a flight the bot can really complete (another release angle) that leaves the main line. Pure addition: physics and base layouts are untouched. */
    public static final int CUB_FROM = 3;
    static List<float[]> samplePath(World w, float ang) {
        List<float[]> out = new ArrayList<>(); w.reset(); Bot b = new Bot(ang); int k = 0;
        while (!w.dead && !w.won && w.t < 120f) { b.act(w); w.step(DT); if (k++ % 6 == 0) out.add(new float[]{w.px, w.py}); }
        return (w.won && w.hits == 0) ? out : null;
    }
    static void addCub(World w, float used) {
        w.cub = null;
        List<float[]> main = samplePath(w, used);
        if (main == null) return;
        float bestD = 0; float[] best = null;
        for (float minMD : new float[]{65f, 35f, 15f, 0f}) {
            for (int ai = 0; ai < 18; ai++) {
                float ang = 0.4f + 0.05f * ai;
                if (Math.abs(ang - used) < 0.03f) continue;
                List<float[]> alt = samplePath(w, ang);
                if (alt == null) continue;
                for (int i = (int) (alt.size() * 0.1f); i < (int) (alt.size() * 0.9f); i++) {
                    float[] q = alt.get(i);
                    if (q[0] < 300f || q[0] > w.endX - 250f || q[1] < 50f || q[1] > FLOOR - 80f) continue;
                    float md = 1e9f; for (float[] m : main) md = Math.min(md, (float) Math.hypot(m[0] - q[0], m[1] - q[1]));
                    boolean ok = md >= minMD;
                    for (Hazard h : w.hazards) if (Math.hypot(h.x - q[0], h.y0 - q[1]) < h.r + 35f) ok = false;
                    for (Flyer f : w.flyers) if (Math.hypot(f.x - q[0], f.y0 - q[1]) < f.r + 35f) ok = false;
                    for (Star s : w.stars) if (Math.hypot(s.x - q[0], s.y - q[1]) < 40f) ok = false;
                    if (ok && md > bestD) {
                        w.reset(); Cub temp = new Cub(); temp.x = q[0]; temp.y = q[1]; w.cub = temp;
                        boolean reachable = false;
                        for (float angTest : new float[]{used, ang}) {
                            w.reset(); w.cub = temp; Bot b = new Bot(angTest);
                            while (!w.dead && !w.won && w.t < 120f) { b.act(w); w.step(DT); }
                            if (w.won && w.hits == 0 && w.cubGot) { reachable = true; break; }
                        }
                        if (reachable) { bestD = md; best = q; }
                    }
                }
            }
            if (best != null) break;
        }
        if (best != null) { Cub c = new Cub(); c.x = best[0]; c.y = best[1]; w.cub = c; }
        else { w.cub = null; }
        w.reset();
    }


    /** Late-stage variety: a wind zone over part of the course. Kept only if the bot still wins with no hits, at least half the stars, and the zone really changes the flight. */
    static void addWind(World w, int level, float used) {
        Random wr = new Random(level * 4099L + 17);
        float span = w.endX - 600f;
        for (int tries = 0; tries < 6; tries++) {
            float x0 = 400f + wr.nextFloat() * span * 0.5f, len = 500f + wr.nextFloat() * 500f;
            for (float a : new float[]{300f, 200f, 120f}) {
                for (int sign = 0; sign < 2; sign++) {
                    float sg = ((tries + sign) % 2 == 0) ? 1f : -1f;
                    w.windX0 = x0; w.windX1 = Math.min(w.endX - 200f, x0 + len); w.windA = a * sg;
                    w.reset(); w.runBot(used, 120f);
                    if (w.won && w.hits == 0 && w.starsGot >= w.stars.size() / 2) {
                        // the zone must matter: the same bot without wind must fly a different line
                        float endT = w.t; float wa = w.windA; w.windA = 0; w.reset(); w.runBot(used, 120f); float t0 = w.t; w.windA = wa;
                        if (Math.abs(t0 - endT) > 0.04f) { w.reset(); return; }
                    }
                }
            }
        }
        w.windA = 0; w.windX0 = w.windX1 = 0; w.reset();
    }

    static World tryMake(int level, int attempt) {
        Random rnd = new Random(level * 7919L + attempt * 104729L + 5);
        World w = new World();
        w.planesOn = false; // level generation and pace calibration use the baseline run
        w.level = level;
        float d = level <= 60 ? Math.min(1f, (level - 1) / 59f) : Math.min(1f, (level - 1) / 79f);
        int count = 8 + Math.min(level, 22);
        float x = 220f;
        float minGap = 215f + 20f * d, maxGap = 255f + 105f * d;
        if (attempt > 30) { maxGap -= 4f * (attempt - 30); if (maxGap < minGap + 10f) maxGap = minGap + 10f; }
        for (int i = 0; i < count; i++) {
            Anchor a = new Anchor();
            a.x = x; a.x0 = x;
            a.y0 = 70f + rnd.nextFloat() * (90f + 90f * d);
            if (level >= 8 && i > 1 && rnd.nextFloat() < 0.2f + 0.4f * d) {
                a.amp = 18f + 30f * d * rnd.nextFloat(); a.w = 1.1f + rnd.nextFloat() * 1.2f; a.ph = rnd.nextFloat() * 6.28f;
            }
            w.anchors.add(a);
            x += minGap + rnd.nextFloat() * (maxGap - minGap);
        }
        w.endX = x + 120f;
        w.reset();
        List<float[]> path = new ArrayList<>();
        boolean ok = false;
        float[] angles = {0.75f, 0.9f, 0.6f, 1.05f};
        float used = 0.75f;
        for (float ang : angles) {
            path.clear(); w.reset(); Bot b = new Bot(ang); int k = 0;
            while (!w.dead && !w.won && w.t < 120f) { b.act(w); w.step(DT); if (k++ % 30 == 0) path.add(new float[]{w.px, w.py}); }
            if (w.won) { ok = true; used = ang; break; }
        }
        if (!ok) return null;
        int ns = 8 + Math.min(level / 3, 6);
        for (int i = 0; i < ns; i++) {
            float[] p = path.get((int) ((i + 0.5f) / ns * (path.size() - 1)));
            Star s = new Star(); s.x = p[0] + (rnd.nextFloat() - .5f) * 40f; s.y = Math.min(p[1] + (rnd.nextFloat() - .5f) * 40f, FLOOR - 60f);
            s.plane = i % 4 == 3; w.stars.add(s);
        }
        int nh = level < 4 ? 0 : Math.min(2 + (level - 4) / 5, 12);
        for (int i = 0; i < nh; i++) {
            float[] p = path.get(Math.min(path.size() - 2, 4 + (int) (rnd.nextFloat() * (path.size() - 8))));
            float ang = rnd.nextFloat() * 6.28f, off = 60f + rnd.nextFloat() * 50f;
            Hazard h = new Hazard(); h.r = 17f + rnd.nextFloat() * 8f;
            h.x = p[0] + (float) Math.cos(ang) * off; h.y = Math.max(40f, Math.min(FLOOR - 90f, p[1] + (float) Math.sin(ang) * off));
            h.y0 = h.y;
            if (level >= 21 && rnd.nextFloat() < 0.25f + 0.35f * d) { h.amp = 18f + 14f * rnd.nextFloat(); h.w = 1.2f + rnd.nextFloat() * 1.3f; h.ph = rnd.nextFloat() * 6.28f; }
            w.hazards.add(h);
        }
        w.botAngle = used;
        if (!w.runBot(used, 120f)) return null;
        if (level >= FLYER_FROM) {
            // aerial obstacles: separate RNG so the base layout and its star ratings never change; placed only where the bot's own flight never touches them
            List<float[]> tp = new ArrayList<>();
            w.reset(); Bot b2 = new Bot(used); int k2 = 0;
            while (!w.dead && !w.won && w.t < 120f) { b2.act(w); w.step(DT); if (k2++ % 6 == 0) tp.add(new float[]{w.t, w.px, w.py}); }
            Random fr = new Random(level * 31337L + 11);
            int nf = Math.min(2 + (level - FLYER_FROM) / 6, 8);
            for (int i = 0; i < nf; i++) {
                for (int tries = 0; tries < 40; tries++) {
                    float[] q = tp.get(3 + fr.nextInt(Math.max(1, tp.size() - 6)));
                    Flyer f = new Flyer(); f.r = 20f + fr.nextFloat() * 6f;
                    float ang = fr.nextFloat() * 6.28f, off = 62f + fr.nextFloat() * 48f;
                    f.x = q[1] + (float) Math.cos(ang) * off * 1.3f; f.y0 = Math.max(50f, Math.min(FLOOR - 110f, q[2] + (float) Math.sin(ang) * off));
                    f.amp = 20f + fr.nextFloat() * 28f; f.w = 1.3f + fr.nextFloat() * 1.4f; f.ph = fr.nextFloat() * 6.28f;
                    boolean clear = true;
                    for (float[] sm : tp) {
                        float fy = f.y0 + f.amp * (float) Math.sin(f.w * sm[0] + f.ph);
                        float dx = f.x - sm[1], dy = fy - sm[2], lim = R + f.r + 26f;
                        if (dx * dx + dy * dy < lim * lim) { clear = false; break; }
                    }
                    for (Flyer o : w.flyers) if (Math.abs(o.x - f.x) < 90f) clear = false;
                    for (Hazard h : w.hazards) if (Math.abs(h.x - f.x) < 60f && Math.abs(h.y0 - f.y0) < 90f) clear = false;
                    if (clear) { w.flyers.add(f); break; }
                }
            }
            w.reset();
            if (!w.runBot(used, 120f) || w.hits != 0) w.flyers.clear();
        }
        if (w.starsGot < ns / 2) return null;
        if (level >= 11 && level <= 40) addSlides(w, level, used);
        if (level >= 10 && level % 10 == 0) {
            addChase(w, used);
            w.bossActive = true;
            w.bossHp = 12f + level * 0.5f;
            w.bossMaxHp = w.bossHp;
        }
        if (level >= WIND_FROM && level % 10 != 0) addWind(w, level, used);
        if (level >= CUB_FROM) addCub(w, used);
        w.planesOn = true;
        w.reset();
        return w;
    }
}
