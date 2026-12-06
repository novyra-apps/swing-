package app.swing;

import java.util.*;

/**
 * "الرحلة الكبرى": a run-based mode on top of the rope physics. Pure Java (no Android), so the whole run logic is unit-tested.
 * A run is 5 regions. Hearts last for the whole run. Between stages the player picks a route (safe or risky) and, after a region,
 * one upgrade. The last region ends with a two-part final lava chase challenge. Every segment is an existing World level that the solvability bot
 * has already beaten without a hit, so a run never needs a level that cannot be finished. Upgrades only ever help.
 */
public class Expedition {
    public static final int REGIONS = 5, BOSS_REGION = 4;
    public static final int PH_PLAY = 0, PH_ROUTE = 1, PH_UPGRADE = 2, PH_OVER = 3;
    public static final int U_REACH = 0, U_MAGNET = 1, U_SHIELD = 2, U_BOUNCE = 3, U_PAD = 4, U_HEART = 5, U_SLOW = 6, U_GOLD = 7, U_N = 8;
    public static final int[] UMAX = {1, 2, 1, 1, 2, 3, 2, 3};
    public static final String[] UN = {"حبل أطول", "مغناطيس النجوم", "درع كل مقطع", "ارتداد من الحمم", "طفو فوق الحمم", "قلب إضافي", "حمم أبطأ", "ذهب النجوم"};
    public static final String[] UD = {"يمسك نقاط تعلق أبعد", "يلتقط النجوم من مسافة أبعد", "يمتص أول ضربة في كل مقطع", "ترتد مرة واحدة عن الحمم في كل مقطع", "تطفو قليلاً قبل أن تحترق", "قلب جديد كامل للرحلة", "تبطئ مطاردة الحمم", "نقاط أكثر بنسبة 25٪ لكل مستوى"};
    public static final String[] RN = {"كهف الحمم", "جروف الرياح", "الجسور المتحركة", "طريق المطاردة", "عرين الحمم"};
    public static final int MAX_ASC = 4;

    // level pools per region (World levels with known features, all bot-verified): fixed first stage, safe route, risky route
    static final int[][] FIX = {{13, 17, 19}, {41, 42, 43}, {31, 33, 36}, {20, 30}, {53, 57, 59}};
    static final int[][] SAFE = {{15, 18, 21, 23}, {44, 46, 52, 47}, {34, 37, 38, 32}, {30, 20, 40}, {53, 57, 59}};
    static final int[][] RISK = {{24, 25, 29, 26}, {49, 51, 54, 58}, {39, 36, 56, 55}, {40, 60, 50}, {58, 54, 59}};
    static final int[] BOSS = {60, 50};
    static final String[] FEAT = {"","","","","ألغام 2","ألغام 2","ألغام 2","ألغام 2","ألغام 2","ألغام 3","ألغام 3 · مطاردة","ألغام 3 · تعلق متحرك","ألغام 3 · تعلق متحرك","ألغام 3 · تعلق متحرك","ألغام 4 · تعلق متحرك","ألغام 4 · تعلق متحرك","ألغام 4 · تعلق متحرك","ألغام 4 · تعلق متحرك","ألغام 4 · تعلق متحرك","ألغام 5 · تعلق متحرك","ألغام 5 · تعلق متحرك · مطاردة","ألغام 5 · تعلق متحرك","ألغام 5","ألغام 5 · تعلق متحرك","ألغام 6 · تعلق متحرك","ألغام 6 · تعلق متحرك","ألغام 6 · تعلق متحرك","ألغام 6 · تعلق متحرك","ألغام 6 · تعلق متحرك","ألغام 7 · تعلق متحرك","ألغام 7 · مطاردة","ألغام 7 · عواصف 2","ألغام 7 · عواصف 2","ألغام 7 · تعلق متحرك · عواصف 2","ألغام 8 · تعلق متحرك · عواصف 2","ألغام 8 · عواصف 2","ألغام 8 · عواصف 2","ألغام 8 · عواصف 3","ألغام 8 · تعلق متحرك · عواصف 3","ألغام 9 · تعلق متحرك · عواصف 3","ألغام 9 · عواصف 3 · مطاردة","ألغام 9 · عواصف 3 · رياح","ألغام 9 · عواصف 3 · رياح","ألغام 9 · عواصف 4 · رياح","ألغام 10 · عواصف 4 · رياح","ألغام 10 · عواصف 4 · رياح","ألغام 10 · عواصف 4 · رياح","ألغام 10 · عواصف 4 · رياح","ألغام 10 · عواصف 4","ألغام 11 · عواصف 5 · رياح","ألغام 11 · عواصف 5 · مطاردة","ألغام 11 · عواصف 5 · رياح","ألغام 11 · عواصف 5 · رياح","ألغام 11 · عواصف 5 · رياح","ألغام 12 · عواصف 5 · رياح","ألغام 12 · عواصف 6 · رياح","ألغام 12 · عواصف 6 · رياح","ألغام 12 · عواصف 6","ألغام 12 · عواصف 6 · رياح","ألغام 12 · عواصف 6","ألغام 12 · عواصف 6 · مطاردة"};
    static final int[] BOTT = {0,8,7,12,8,12,12,13,11,10,16,12,12,28,16,16,15,25,19,20,21,25,23,20,34,21,21,20,19,33,27,22,16,21,15,21,34,17,21,18,24,16,25,25,15,17,16,14,16,20,16,18,16,17,20,13,14,18,40,18,22};
    public static String feat(int level) { return level >= 1 && level < FEAT.length ? FEAT[level] : ""; }
    public static int botSeconds(int level) { return level >= 1 && level < BOTT.length ? BOTT[level] : 20; }

    public int seed, asc, hearts, maxHearts, region, stage, seg, route, phase, pickN, startPicks, score, cubs, segsWon, rscore;
    public int[] up = new int[U_N];
    public boolean won;
    public int[] cards = new int[3]; public int nCards;

    public Expedition(int seed, int asc, int lifetimeCubs) {
        this.seed = seed; this.asc = Math.max(0, Math.min(MAX_ASC, asc));
        hearts = maxHearts = this.asc >= 3 ? 2 : 3;
        startPicks = lifetimeCubs >= 12 ? 2 : lifetimeCubs >= 4 ? 1 : 0;
        if (startPicks > 0) { startPicks--; openUpgrade(); } else phase = PH_PLAY;
    }
    private Expedition() {}

    public static int startPicksFor(int lifetimeCubs) { return lifetimeCubs >= 12 ? 2 : lifetimeCubs >= 4 ? 1 : 0; }

    public boolean boss() { return region == BOSS_REGION && stage == 1; }
    public int stagesIn(int r) { return 3 - (r == BOSS_REGION ? 1 : 0) - 0; } // 3 stages (4 first regions), 2 in the boss region
    public int segsInStage() { return boss() ? 2 : (stage == 0 ? 1 : 2); }
    public boolean routeStage() { return stage >= 1 && region < BOSS_REGION; }
    public int stageNo() { int n = 0; for (int r = 0; r < region; r++) n += stagesIn(r); return n + stage + 1; }
    public int totalStages() { int n = 0; for (int r = 0; r < REGIONS; r++) n += stagesIn(r); return n; }

    private Random rr(int salt) { return new Random(seed * 1000003L + region * 7919L + stage * 104729L + route * 31L + salt * 15485863L + 11); }

    /** The levels (segments) of the current stage. */
    public int[] levels() {
        int n = segsInStage();
        int[] out = new int[n];
        if (boss()) { out[0] = BOSS[0]; out[1] = BOSS[1]; return out; }
        int[] pool;
        if (stage == 0) pool = asc >= 2 ? RISK[region] : asc >= 1 ? SAFE[region] : FIX[region];
        else pool = route == 1 ? RISK[region] : SAFE[region];
        List<Integer> l = new ArrayList<>(); for (int v : pool) l.add(v);
        Collections.shuffle(l, rr(1));
        for (int i = 0; i < n; i++) out[i] = l.get(i % l.size());
        if (n == 2 && out[0] == out[1] && l.size() > 1) out[1] = l.get(1);
        return out;
    }
    public int level() { return levels()[Math.min(seg, segsInStage() - 1)]; }

    public int mult100() { return (route == 1 && stage >= 1 ? 200 : 100) * (100 + 25 * up[U_GOLD]) / 100; }

    /** Applies the collected upgrades to a freshly reset segment world. */
    public void apply(World w) {
        w.reach = World.REACH + 55f * up[U_REACH];
        w.pickR = 14f + 16f * up[U_MAGNET];
        if (up[U_SHIELD] > 0) w.shield = true;
        if (up[U_BOUNCE] > 0) w.bounce = true;
        w.lavaPad = 28f * up[U_PAD];
        if (w.chaseV > 0 && up[U_SLOW] > 0) w.chaseV *= (float) Math.pow(0.88, up[U_SLOW]);
    }

    private void openUpgrade() {
        phase = PH_UPGRADE; pickN++;
        List<Integer> el = new ArrayList<>();
        for (int i = 0; i < U_N; i++) if (up[i] < UMAX[i] && !(i == U_SLOW && region < 2)) el.add(i);
        Collections.shuffle(el, new Random(seed * 131L + pickN * 7919L + 5));
        nCards = Math.min(3, el.size());
        for (int i = 0; i < nCards; i++) cards[i] = el.get(i);
        if (nCards == 0) { phase = PH_PLAY; }
    }
    private void openRoute() { phase = PH_ROUTE; }

    public void chooseUpgrade(int slot) {
        if (phase != PH_UPGRADE || slot < 0 || slot >= nCards) return;
        int u = cards[slot];
        up[u]++;
        if (u == U_HEART) { maxHearts++; hearts++; }
        if (startPicks > 0) { startPicks--; openUpgrade(); return; }
        route = 0; seg = 0; phase = PH_PLAY;
    }
    public void chooseRoute(int r) { if (phase != PH_ROUTE) return; route = r == 1 ? 1 : 0; seg = 0; phase = PH_PLAY; }

    /** A segment was won with the given in-game score. Returns true if a new play phase continues straight away (same stage, next segment). */
    public boolean segmentWon(int gameScore, boolean cubGot) {
        int add = gameScore * mult100() / 100; score += add; rscore = add; segsWon++;
        if (cubGot) { cubs++; }
        if (seg + 1 < segsInStage()) { seg++; return true; }
        // stage done
        if (route == 1 && stage >= 1 && asc < 4 && hearts < maxHearts) hearts++;
        seg = 0; stage++;
        if (stage >= stagesIn(region)) {
            if (region == BOSS_REGION) { won = true; phase = PH_OVER; return false; }
            region++; stage = 0; route = 0; openUpgrade(); return false;
        }
        route = 0;
        if (routeStage()) openRoute(); else phase = PH_PLAY;
        return false;
    }

    /** The current segment was lost. Costs a heart; the same segment restarts. Returns true if the run is over. */
    public boolean segmentLost() {
        hearts--;
        if (hearts <= 0) { phase = PH_OVER; return true; }
        return false;
    }

    /** Overall progress of this run: segments cleared (for best-run records). */
    public int progress() { return region * 100 + stage * 10 + seg; }

    public String label() { return (boss() ? "التحدي الأخير  " : "") + RN[region] + "  " + (stage + 1) + "/" + stagesIn(region) + (segsInStage() > 1 ? "  جزء " + (seg + 1) + "/" + segsInStage() : ""); }

    public String shortLabel() { return RN[region] + " " + (stage + 1) + "/" + stagesIn(region) + (segsInStage() > 1 ? "·" + (seg + 1) : ""); }

    public String serialize() {
        StringBuilder sb = new StringBuilder();
        int[] v = {seed, asc, hearts, maxHearts, region, stage, seg, route, phase, pickN, startPicks, score, cubs, segsWon, won ? 1 : 0};
        for (int x : v) sb.append(x).append(',');
        for (int x : up) sb.append(x).append(',');
        return sb.toString();
    }
    public static Expedition parse(String s) {
        try {
            if (s == null || s.isEmpty()) return null;
            String[] a = s.split(",");
            if (a.length < 15 + U_N) return null;
            Expedition e = new Expedition();
            int[] v = new int[15 + U_N]; for (int i = 0; i < v.length; i++) v[i] = Integer.parseInt(a[i].trim());
            e.seed = v[0]; e.asc = v[1]; e.hearts = v[2]; e.maxHearts = v[3]; e.region = v[4]; e.stage = v[5]; e.seg = v[6]; e.route = v[7]; e.phase = v[8]; e.pickN = v[9]; e.startPicks = v[10]; e.score = v[11]; e.cubs = v[12]; e.segsWon = v[13]; e.won = v[14] == 1;
            for (int i = 0; i < U_N; i++) e.up[i] = v[15 + i];
            if (e.region < 0 || e.region >= REGIONS || e.hearts < 0 || e.phase < 0 || e.phase > PH_OVER) return null;
            if (e.phase == PH_UPGRADE) { int pn = e.pickN; e.pickN = pn - 1; e.openUpgrade(); }
            return e;
        } catch (Exception ex) { return null; }
    }
}
