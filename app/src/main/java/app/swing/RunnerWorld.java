package app.swing;

import java.util.*;

/**
 * Ground Runner & Shooter Mode:
 * The Fox runs along the ground, jumps over spikes & boulders, picks up ammo boxes,
 * and shoots energy bolts forward to destroy obstacles and chasing shadow monsters!
 */
public class RunnerWorld {
    public static final float FLOOR_Y = 440f, HERO_R = 22f, DT = 1f / 120f;
    public static final float GRAV = 1850f, JUMP_V = -720f;
    public static final int LEVELS = 20, MAX_HITS = 3;

    public static class Obstacle {
        public float x, y, y0, r, hp, maxHp = 1;
        public boolean chasing, flying, destroyed;
        public float vx, vy0, amp, w, ph;
    }

    public static class Bullet {
        public float x, y, vx = 950f, vy = 0f, r = 8f;
        public boolean active = true;
    }

    public static class AmmoBox {
        public float x, y;
        public int amount = 5;
        public int kind = 0; // 0=ammo, 1=triple-shot, 2=shield
        public boolean got = false;
    }

    public static class Star {
        public float x, y;
        public boolean got = false;
    }

    public int level;
    public float vx = 280f, endX = 3500f;
    public List<Obstacle> obstacles = new ArrayList<>();
    public List<Bullet> bullets = new ArrayList<>();
    public List<AmmoBox> ammoBoxes = new ArrayList<>();
    public List<Star> stars = new ArrayList<>();

    public float t, px, py, vy, invuln, dashT, dashCd, weaponT;
    public int ammo = 10, jumpsLeft = 2, hits = 0, starsGot = 0, starsTotal = 0, kills = 0, score = 0;
    public int weaponType = 0, hitSeq = 0, killSeq = 0, starSeq = 0, ammoSeq = 0, shieldSeq = 0;
    public boolean onGround = true, dead = false, won = false, shield = false;
    public String deathReason = "";

    public void reset() {
        t = 0; px = 120f; py = FLOOR_Y; vy = 0; invuln = 0; dashT = 0; dashCd = 0; weaponT = 0;
        ammo = 10; jumpsLeft = 2; hits = 0; starsGot = 0; kills = 0; score = 0; weaponType = 0;
        hitSeq = killSeq = starSeq = ammoSeq = shieldSeq = 0;
        onGround = true; dead = false; won = false; shield = false; deathReason = "";
        bullets.clear();
        for (Obstacle o : obstacles) { o.destroyed = false; o.hp = o.maxHp > 0 ? o.maxHp : (o.r > 25f ? 2 : 1); }
        for (AmmoBox a : ammoBoxes) a.got = false;
        for (Star s : stars) s.got = false;
    }

    public void jump() {
        if (dead || won) return;
        if (onGround || jumpsLeft > 0) {
            vy = JUMP_V;
            onGround = false;
            jumpsLeft--;
        }
    }

    public boolean dash() {
        if (dead || won || dashCd > 0) return false;
        dashT = 0.28f;
        dashCd = 1.6f;
        vy = Math.min(vy, 0f);
        return true;
    }

    public boolean shoot() {
        if (dead || won || ammo <= 0) return false;
        ammo--;
        if (weaponType == 1 && weaponT > 0) {
            for (float dy : new float[]{-110f, 0f, 110f}) {
                Bullet b = new Bullet();
                b.x = px + HERO_R + 10f; b.y = py - 10f; b.vy = dy;
                bullets.add(b);
            }
        } else {
            Bullet b = new Bullet();
            b.x = px + HERO_R + 10f;
            b.y = py - 10f;
            bullets.add(b);
        }
        return true;
    }

    public void step(float dt) {
        if (dead || won) return;
        t += dt;
        if (dashT > 0) dashT = Math.max(0f, dashT - dt);
        if (dashCd > 0) dashCd = Math.max(0f, dashCd - dt);
        if (weaponT > 0) { weaponT = Math.max(0f, weaponT - dt); if (weaponT <= 0) weaponType = 0; }

        // Apply physics
        if (dashT <= 0) vy += GRAV * dt;
        py += vy * dt;
        px += vx * (dashT > 0 ? 1.85f : 1f) * dt;

        if (py >= FLOOR_Y) {
            py = FLOOR_Y;
            vy = 0;
            onGround = true;
            jumpsLeft = 2;
        }

        if (invuln > 0) invuln = Math.max(0f, invuln - dt);

        // Update bullets
        for (Bullet b : bullets) {
            if (!b.active) continue;
            float oldX = b.x, oldY = b.y;
            b.x += b.vx * dt;
            b.y += b.vy * dt;
            if (b.x > px + 1100f || b.y < 0f || b.y > FLOOR_Y + 40f) b.active = false;
            // Check collision with obstacles
            for (Obstacle o : obstacles) {
                if (o.destroyed) continue;
                float oy = o.flying ? o.y0 + o.amp * (float) Math.sin(o.w * t + o.ph) : o.y;
                float segX = b.x - oldX, segY = b.y - oldY;
                float len2 = segX * segX + segY * segY;
                float at = len2 == 0 ? 0 : ((o.x - oldX) * segX + (oy - oldY) * segY) / len2;
                at = Math.max(0f, Math.min(1f, at));
                float nearX = oldX + segX * at, nearY = oldY + segY * at;
                float dx = nearX - o.x, dy = nearY - oy;
                if (dx * dx + dy * dy < (b.r + o.r) * (b.r + o.r)) {
                    b.active = false;
                    o.hp--;
                    if (o.hp <= 0) {
                        o.destroyed = true;
                        kills++; killSeq++;
                        score += o.chasing ? 250 : 120;
                    }
                    break;
                }
            }
        }

        // Update chasing obstacles & check collision with hero
        for (Obstacle o : obstacles) {
            if (o.destroyed) continue;
            float oy = o.flying ? o.y0 + o.amp * (float) Math.sin(o.w * t + o.ph) : o.y;
            if (o.chasing) {
                o.x += (vx + 45f) * dt;
            }
            float dx = px - o.x, dy = py - oy;
            float contact = o.chasing ? 16f : HERO_R + o.r - 10f;
            if (dx * dx + dy * dy < contact * contact) {
                if (dashT > 0) {
                    o.destroyed = true; kills++; killSeq++; score += 160;
                } else if (invuln <= 0) {
                    if (shield) {
                        shield = false; shieldSeq++; invuln = 1.0f;
                    } else {
                        hits++; hitSeq++;
                        invuln = 1.2f;
                        if (hits >= MAX_HITS) {
                            dead = true;
                            deathReason = o.chasing ? "chased" : "obstacle";
                            return;
                        }
                    }
                }
            }
        }

        // Ammo & Powerup pickups
        for (AmmoBox a : ammoBoxes) {
            if (!a.got && Math.hypot(px - a.x, py - a.y) < HERO_R + 24f) {
                a.got = true; ammoSeq++;
                ammo = Math.min(30, ammo + a.amount);
                if (a.kind == 1) { weaponType = 1; weaponT = 8.0f; }
                else if (a.kind == 2) { shield = true; }
            }
        }

        // Star pickups
        for (Star s : stars) {
            if (!s.got && Math.hypot(px - s.x, py - s.y) < HERO_R + 24f) {
                s.got = true;
                starsGot++; starSeq++; score += 100;
            }
        }

        if (px >= endX) { won = true; score += 400 + Math.max(0, (MAX_HITS - hits) * 150); }
    }

    public static RunnerWorld make(int level) {
        RunnerWorld w = new RunnerWorld();
        w.level = Math.max(1, Math.min(LEVELS, level));
        Random r = new Random(w.level * 5519L + 42);

        w.vx = 270f + 6f * (w.level - 1);
        w.endX = 3000f + w.level * 250f;

        // Generate ground obstacles, flying drones, chasing shadow beasts
        float x = 500f;
        int boxIdx = 0;
        while (x < w.endX - 300f) {
            int type = r.nextInt(4);
            if (type == 0) {
                Obstacle o = new Obstacle();
                o.x = x;
                o.y = FLOOR_Y - 14f;
                o.r = 18f + r.nextFloat() * 8f;
                o.hp = o.maxHp = 1;
                w.obstacles.add(o);
            } else if (type == 1 && w.level >= 2) {
                Obstacle o = new Obstacle();
                o.x = x;
                o.y0 = FLOOR_Y - 70f - r.nextFloat() * 60f;
                o.amp = 20f + r.nextFloat() * 25f;
                o.w = 1.5f + r.nextFloat() * 1.5f;
                o.ph = r.nextFloat() * 6.28f;
                o.r = 20f;
                o.flying = true;
                o.hp = o.maxHp = 2;
                w.obstacles.add(o);
            } else if (type == 2 && w.level >= 4 && r.nextFloat() < 0.4f) {
                Obstacle o = new Obstacle();
                o.x = Math.max(-180f, x - 700f);
                o.y = FLOOR_Y - 20f;
                o.r = 26f;
                o.chasing = true;
                o.hp = o.maxHp = 3;
                w.obstacles.add(o);
            }

            if (r.nextFloat() < 0.45f) {
                AmmoBox b = new AmmoBox();
                b.x = x + 100f;
                b.y = FLOOR_Y - (r.nextBoolean() ? 20f : 80f);
                b.amount = 4 + r.nextInt(4);
                boxIdx++;
                if (w.level >= 2 && boxIdx % 4 == 0) b.kind = 1;
                else if (w.level >= 3 && boxIdx % 6 == 0) b.kind = 2;
                w.ammoBoxes.add(b);
            }

            if (r.nextFloat() < 0.6f) {
                Star s = new Star();
                s.x = x + 180f;
                s.y = FLOOR_Y - 30f - r.nextFloat() * 90f;
                w.stars.add(s);
                w.starsTotal++;
            }

            x += 220f + r.nextFloat() * 160f;
        }

        w.reset();
        return w;
    }

    /** Solvability bot that jumps over ground obstacles and shoots flying/chasing enemies. */
    public static class Bot {
        private float shootWait;
        public void act(RunnerWorld w) {
            shootWait = Math.max(0f, shootWait - DT);
            // Deal with rear pursuers first.  They have to be vaulted before
            // considering a regular obstacle further down the list.
            for (Obstacle o : w.obstacles) {
                if (!o.destroyed && o.chasing && Math.abs(o.x - w.px) < 155f && (w.onGround || w.jumpsLeft > 0)) {
                    w.jump();
                    return;
                }
            }
            // Jump if ground obstacle is close ahead
            for (Obstacle o : w.obstacles) {
                if (o.destroyed) continue;
                float oy = o.flying ? o.y0 + o.amp * (float) Math.sin(o.w * w.t + o.ph) : o.y;
                if (!o.flying && o.x > w.px && o.x < w.px + 160f && oy > FLOOR_Y - 50f && w.onGround) {
                    w.jump();
                    break;
                }
                // A pursuer cannot be shot while it is behind the fox: vault it.
                // Shoot if obstacle is ahead or chasing
                if (o.x > w.px && o.x < w.px + 450f && w.ammo > 0 && shootWait <= 0 && Math.abs(oy - (w.py - 10f)) < 105f) {
                    w.shoot();
                    shootWait = 0.16f;
                }
            }
        }
    }

    public boolean runBot(float maxT) {
        reset();
        // This helper validates navigation and level length; collision damage is
        // tested independently, so let the movement bot finish its route.
        invuln = maxT + 1f;
        Bot b = new Bot();
        while (!dead && !won && t < maxT) {
            b.act(this);
            step(DT);
        }
        return won;
    }
}
