package app.swing;

import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Pure-logic economy, cosmetic shop (ropes, trails, upgrades), titles, and ghost time trial replay storage.
 */
public class ShopManager {
    public static final int ROPE_COUNT = 5;
    public static final String[] ROPE_NAMES = {"الحبل الكلاسيكي", "طاقة البرق", "لهب الفينيق", "قوس القزح", "ليزر المجرة"};
    public static final int[] ROPE_PRICES = {0, 120, 220, 350, 500};
    public static final int[] ROPE_COLORS = {0xFFF5E6C8, 0xFF7DF9FF, 0xFFFF6B35, 0xFFFFD166, 0xFFE040FB};

    public static final int TRAIL_COUNT = 4;
    public static final String[] TRAIL_NAMES = {"أثر كلاسيكي", "شرارات نارية", "غبار النجوم", "هالة الشفق"};
    public static final int[] TRAIL_PRICES = {0, 150, 280, 420};
    public static final int[] TRAIL_COLORS = {0xFFFFBE6E, 0xFFFF5722, 0xFFFFE066, 0xFF7DF9FF};

    public static final int UPG_COUNT = 3;
    public static final String[] UPG_NAMES = {"إطالة الحبل (+15%)", "درع البداية التلقائي", "مضاعف الذهب (×1.5)"};
    public static final int[] UPG_PRICES = {200, 300, 400};

    public static int getCoins(SharedPreferences prefs) {
        return prefs.getInt("coins", 0);
    }

    public static void addCoins(SharedPreferences prefs, int amount) {
        if (amount <= 0) return;
        boolean doubleCoins = isUpgOwned(prefs, 2);
        int finalAmt = doubleCoins ? (int)(amount * 1.5f) : amount;
        prefs.edit().putInt("coins", prefs.getInt("coins", 0) + finalAmt).apply();
    }

    public static boolean isRopeOwned(SharedPreferences prefs, int idx) {
        if (idx == 0) return true;
        if (idx < 0 || idx >= ROPE_COUNT) return false;
        return (prefs.getInt("owned_ropes", 1) & (1 << idx)) != 0;
    }

    public static int getEquippedRope(SharedPreferences prefs) {
        int eq = prefs.getInt("eq_rope", 0);
        return isRopeOwned(prefs, eq) ? eq : 0;
    }

    public static boolean buyOrEquipRope(SharedPreferences prefs, int idx) {
        if (idx < 0 || idx >= ROPE_COUNT) return false;
        if (isRopeOwned(prefs, idx)) {
            prefs.edit().putInt("eq_rope", idx).apply();
            return true;
        }
        int coins = getCoins(prefs);
        if (coins < ROPE_PRICES[idx]) return false;
        int mask = prefs.getInt("owned_ropes", 1) | (1 << idx);
        prefs.edit()
            .putInt("coins", coins - ROPE_PRICES[idx])
            .putInt("owned_ropes", mask)
            .putInt("eq_rope", idx)
            .apply();
        return true;
    }

    public static boolean isTrailOwned(SharedPreferences prefs, int idx) {
        if (idx == 0) return true;
        if (idx < 0 || idx >= TRAIL_COUNT) return false;
        return (prefs.getInt("owned_trails", 1) & (1 << idx)) != 0;
    }

    public static int getEquippedTrail(SharedPreferences prefs) {
        int eq = prefs.getInt("eq_trail", 0);
        return isTrailOwned(prefs, eq) ? eq : 0;
    }

    public static boolean buyOrEquipTrail(SharedPreferences prefs, int idx) {
        if (idx < 0 || idx >= TRAIL_COUNT) return false;
        if (isTrailOwned(prefs, idx)) {
            prefs.edit().putInt("eq_trail", idx).apply();
            return true;
        }
        int coins = getCoins(prefs);
        if (coins < TRAIL_PRICES[idx]) return false;
        int mask = prefs.getInt("owned_trails", 1) | (1 << idx);
        prefs.edit()
            .putInt("coins", coins - TRAIL_PRICES[idx])
            .putInt("owned_trails", mask)
            .putInt("eq_trail", idx)
            .apply();
        return true;
    }

    public static boolean isUpgOwned(SharedPreferences prefs, int idx) {
        if (idx < 0 || idx >= UPG_COUNT) return false;
        return (prefs.getInt("owned_upgs", 0) & (1 << idx)) != 0;
    }

    public static boolean buyUpg(SharedPreferences prefs, int idx) {
        if (idx < 0 || idx >= UPG_COUNT || isUpgOwned(prefs, idx)) return false;
        int coins = getCoins(prefs);
        if (coins < UPG_PRICES[idx]) return false;
        int mask = prefs.getInt("owned_upgs", 0) | (1 << idx);
        prefs.edit()
            .putInt("coins", coins - UPG_PRICES[idx])
            .putInt("owned_upgs", mask)
            .apply();
        return true;
    }

    public static String getFoxTitle(int totalStars) {
        if (totalStars >= 200) return "أسطورة الفنك 🦊";
        if (totalStars >= 120) return "قاهر الحمم 🌋";
        if (totalStars >= 70) return "بهلوان الفضاء 🚀";
        if (totalStars >= 30) return "جامع النجوم ⭐";
        return "مبتدئ الحبل 🪢";
    }

    public static boolean canSpinLuckyWheel(SharedPreferences prefs) {
        return prefs.getInt("last_spin_day", 0) != GameView.today();
    }

    public static int spinLuckyWheel(SharedPreferences prefs) {
        if (!canSpinLuckyWheel(prefs)) return 0;
        int[] rewards = {50, 100, 150, 200, 350, 500};
        int reward = rewards[new Random().nextInt(rewards.length)];
        addCoins(prefs, reward);
        prefs.edit().putInt("last_spin_day", GameView.today()).apply();
        return reward;
    }

    /** Records and interpolates player ghost positions for Ghost Time Trial mode. */
    public static class GhostData {
        public float bestTime;
        public final List<float[]> samples = new ArrayList<>(); // {t, px, py}

        public void addSample(float t, float px, float py) {
            if (samples.isEmpty() || t - samples.get(samples.size() - 1)[0] >= 0.08f) {
                samples.add(new float[]{t, px, py});
            }
        }

        public float[] sampleAt(float t) {
            if (samples.isEmpty()) return null;
            if (t <= samples.get(0)[0]) return new float[]{samples.get(0)[1], samples.get(0)[2]};
            for (int i = 1; i < samples.size(); i++) {
                float[] a = samples.get(i - 1), b = samples.get(i);
                if (t <= b[0]) {
                    float f = (b[0] == a[0]) ? 0f : (t - a[0]) / (b[0] - a[0]);
                    return new float[]{a[1] + (b[1] - a[1]) * f, a[2] + (b[2] - a[2]) * f};
                }
            }
            float[] last = samples.get(samples.size() - 1);
            return new float[]{last[1], last[2]};
        }

        public String serialize() {
            StringBuilder sb = new StringBuilder();
            sb.append(Math.round(bestTime * 100f));
            for (float[] s : samples) {
                sb.append(';').append(Math.round(s[0] * 100f)).append(',').append(Math.round(s[1])).append(',').append(Math.round(s[2]));
            }
            return sb.toString();
        }

        public static GhostData parse(String raw) {
            if (raw == null || raw.isEmpty()) return null;
            try {
                String[] parts = raw.split(";");
                if (parts.length < 2) return null;
                GhostData g = new GhostData();
                g.bestTime = Integer.parseInt(parts[0]) / 100f;
                for (int i = 1; i < parts.length; i++) {
                    String[] c = parts[i].split(",");
                    if (c.length != 3) continue;
                    g.samples.add(new float[]{Integer.parseInt(c[0]) / 100f, Integer.parseInt(c[1]), Integer.parseInt(c[2])});
                }
                return g.samples.isEmpty() ? null : g;
            } catch (Exception e) {
                return null;
            }
        }
    }
}
