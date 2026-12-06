package app.swing;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.view.Choreographer;
import android.view.MotionEvent;
import android.view.View;
import java.util.*;

public class GameView extends View {
    public static final int MENU = 0, PLAY = 1, END = 2, HELP = 3, SETTINGS = 4, PAUSE = 5, HOME = 6, WORLDS = 7, SKINS = 8, ACH = 9, SPLASH = 10, PERKS = 12, PLANE = 13, PLSEL = 14, PLEND = 15, PLPAUSE = 16, EXHOME = 17, EXPICK = 18, EXOVER = 19, MODES = 20, RUNNER = 21, RNSEL = 22, RNEND = 23, RNPAUSE = 24, QUESTS = 25, SHOP = 26;
    public static final int MAXLEVEL = 80, HITPEN = 300;
    public static final int M_NORMAL = 0, M_DAILY = 2, M_SURV = 3, M_EXP = 4, M_INV = 5, M_CHRONO = 6, M_FOG = 7, M_LIMIT = 8, M_FREEFALL = 9, M_GHOST = 10, M_SPIRE = 11, M_PORTAL = 12, M_BOSSRUSH = 13, M_BOUNCE = 14, M_MAGNET = 15, M_HYPER = 16, M_BUNGEE = 17, M_BALLOON = 18, M_HEIST = 19;
    public int state = SPLASH;
    public World w;
    public RunnerWorld rw;
    public int level = 1, unlocked = 1, rnLevel = 1, rnUnlocked = 1;
    public RectF btnJump = new RectF(), btnShoot = new RectF(), btnDash = new RectF(), btnTurbo = new RectF();
    public RectF[] rnBtn = new RectF[RunnerWorld.LEVELS + 1];
    public boolean auto = false;
    public World.Bot bot;
    public int stars[] = new int[MAXLEVEL + 2];
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF tmp = new RectF();
    private final SharedPreferences prefs;
    float camX = 0f, shake = 0f, endT = 0f, dynZoom = 1f, hitstopT = 0f, ropeAttachT = 0f;
    private long last;
    private boolean running;
    private final List<float[]> parts = new ArrayList<>();
    private final List<float[]> envParts = new ArrayList<>();
    private final List<float[]> trail = new ArrayList<>();
    private final Random rnd = new Random(3);
    public final Sfx sfx = new Sfx();
    public boolean fx = true, assist = true, haptic = true;
    public int page = 0;
    public float splashT, homeT, toastT; public String toastS = "";
    public int skin, plays, falls, maxCombo, achMask, coins;
    public int mode, svLives, svN, svScore, svBest, svBestN, svSeed, dStreak, dBest, dDay, dLast; public boolean revUsed;
    public RectF hDaily = new RectF(), hSurv = new RectF(), btnRev = new RectF();
    public static boolean expStart; public int oldSvBest, oldSvBestN, oldDBest; public boolean perkRun; public final int[] pbest = new int[200]; public int perk, svMax = 3, dMax, tutStep; public float tutT; public final List<String> newUnl = new ArrayList<>();
    public RectF hPerk = new RectF(), hQuests = new RectF(), hShop = new RectF();
    public RectF[] pkCard = {new RectF(), new RectF(), new RectF(), new RectF()};
    public RectF[] qClaimBtn = new RectF[QuestManager.QUEST_COUNT];
    public RectF btnDailyLogin = new RectF();
    public RectF[] shopRopeBtn = new RectF[ShopManager.ROPE_COUNT];
    public RectF[] shopTrailBtn = new RectF[ShopManager.TRAIL_COUNT];
    public ShopManager.GhostData ghostBest, ghostRec;
    public int spireBestM, bossRushIdx, bossRushHearts = 3, bossRushScore;
    private float lastBossFlashT;
    private final PorterDuffXfermode fogXfer = new PorterDuffXfermode(PorterDuff.Mode.SRC);
    private LinearGradient cachedSkyShader, cachedFlrShader;
    private int cachedSkyTh = -1, cachedFlrTh = -1;
    private float cachedSkyH = -1, cachedFlrH = -1;
    private final float[] skySX = new float[60], skySY = new float[60], skySR = new float[60];
    private final float[] clX = new float[7], clY = new float[7], clS = new float[7];
    private int rnStarSeen, rnKillSeen, rnAmmoSeen, rnHitSeen, rnShieldSeen;
    private int nearMissSeen, boostSeen, ropeIdSeen = -1;
    static final String[] PKN = {"", "المغناطيس", "الوسادة", "الدرع", "الريشة"};
    static final String[] PKD = {"", "يلتقط النجوم من مسافة أبعد", "ترتدّ مرة واحدة عند لمس الحمم بدل السقوط", "يمتص أول ضربة أو لغم في كل محاولة", "تطفو فوق الحمم قليلاً قبل أن تحترق"};
    static final int[] PKNEED = {0, 4, 9, 16, 26};
    boolean perkOpenAt(int i, int unl) { return i >= 1 && i <= 4 && unl >= PKNEED[i]; }
    public boolean perkOpen(int i) { return perkOpenAt(i, unlocked); }
    void applyPerk() {
        perkRun = w != null && !challenge && perkOpen(perk) && perk > 0; if (w == null || challenge || !perkOpen(perk)) return;
        if (perk == 1) w.pickR = 44f; else if (perk == 2) w.bounce = true; else if (perk == 3) w.shield = true; else if (perk == 4) w.lavaPad = 45f;
    }
    String nextGoal() {
        for (int i = 1; i <= 4; i++) if (!perkOpen(i)) return "القادم: " + PKN[i] + " عند إكمال المرحلة " + (PKNEED[i] - 1) + " (باقي " + (PKNEED[i] - unlocked) + ")";
        for (int i = 1; i < 6; i++) if (SKNEED[i] > totalStars()) return "القادم: " + SKN[i] + " عند " + SKNEED[i] + " نجمة (باقي " + (SKNEED[i] - totalStars()) + ")";
        return "";
    }
    private World hw; final int[] legacy = new int[MAXLEVEL + 2]; static final int FIRST_PENALTY = World.FLYER_FROM;
    private android.graphics.Typeface tfB, tfXB; private boolean heroSad; private int hitSeen; private float hitFlash; private final List<float[]> pops = new ArrayList<>();
    private int cBody = 0xFFFF9F43, cScarf = 0xFFE63946, cBelly = 0xFFFFF3E0, cEar = 0xFF7A3E12, cTrail = 0xFFFFBE6E;
    public RectF hPlay = new RectF(), hWorlds = new RectF(), hChal = new RectF(), hSkins = new RectF(), hAch = new RectF(), hHelp = new RectF(), hSet = new RectF(), hModes = new RectF(), hSpin = new RectF();
    public RectF[] wCard = new RectF[8], skCard = new RectF[6];
    public RectF[] modeCard = new RectF[17];
    static final String[] SKN = {"الثعلب الأحمر", "ثعلب الجليد", "ثعلب الغابة", "الثعلب الذهبي", "ثعلب المجرة", "ثعلب الظل"};
    static final int[] SKNEED = {0, 15, 35, 60, 100, 140};
    static final int[][] SKC = {{0xFFFF9F43, 0xFFE63946, 0xFFFFF3E0, 0xFF7A3E12, 0xFFFFBE6E}, {0xFF8ECAE6, 0xFF023E8A, 0xFFF1FAFF, 0xFF3A6EA5, 0xFF9BE7FF}, {0xFF8AC926, 0xFF6A4C93, 0xFFF4FFE0, 0xFF3F6B10, 0xFFC5F26B}, {0xFFFFD166, 0xFFEF476F, 0xFFFFF8DC, 0xFFA87400, 0xFFFFE08A}, {0xFFB388FF, 0xFF00E5FF, 0xFFF3E8FF, 0xFF5E35B1, 0xFFD1B3FF}, {0xFF3A3A4A, 0xFFFF3D71, 0xFF9A9AB0, 0xFF15151F, 0xFF8A8AA5}};
    static final String[] ACHN = {"الخطوة الأولى", "متسلق", "نصف الطريق", "بطل السماء", "جامع النجوم", "نجم ساطع", "كامل الدرجات", "مضاعف ×5", "بطل التحدي", "مصمم الأزياء"};
    static final String[] ACHD = {"أكمل المرحلة 1", "أكمل 10 مراحل", "أكمل 30 مرحلة", "أكمل المرحلة 60", "اجمع 50 نجمة تقييم", "اجمع 100 نجمة تقييم", "احصل على 3 نجوم في 10 مراحل", "صل بالمضاعف إلى ×5", "اجمع 10000 نقطة في التحدي", "افتح 3 أزياء"};
    static final int[] ACHT = {1, 10, 30, 1, 50, 100, 10, 5, 10000, 3};
    public boolean cubSeen; public int cubsSaved() { int n = 0; for (int i = 1; i <= MAXLEVEL; i++) if (prefs.getInt("cub" + i, 0) > 0) n++; return n; }
    public int score, combo, bestScore, chIdx, chScore, chBest; public boolean challenge, newBest, chDone;
    public int[] best = new int[MAXLEVEL + 2];
    private float lastPick = -9f, bannerT = 0f;
    public RectF btnChallenge = new RectF(), btnPauseHud = new RectF(), btnResume = new RectF(), btnPRestart = new RectF(), btnPMenu = new RectF();
    public RectF btnSettings = new RectF(), btnPrev = new RectF(), btnNextPg = new RectF(), rowFx = new RectF(), rowAssist = new RectF(), rowHaptic = new RectF(), rowSound = new RectF();
    static final String[] WORLD = {"غروب الحمم", "ليل البحر", "قمم الجليد", "الغابة السامة", "رمال الذهب", "عرين التنين", "بركان الفضاء", "أبعاد النجوم"};
    static final int[][] SKY = {{0xFF1B1745, 0xFF5B2A86, 0xFFE8567A, 0xFFFFA45B}, {0xFF040B2A, 0xFF0B2A5C, 0xFF1565A0, 0xFF3BB0C9}, {0xFF1D3557, 0xFF457B9D, 0xFFA8DADC, 0xFFF1FAEE}, {0xFF0B1E14, 0xFF1B4332, 0xFF2D6A4F, 0xFF95D5B2}, {0xFF3D1C02, 0xFF9C4A1A, 0xFFE59A3A, 0xFFFFE08A}, {0xFF05030F, 0xFF1A0B3D, 0xFF3F1D7A, 0xFF8E44AD}, {0xFF2D0C13, 0xFF6B1D2F, 0xFFB33951, 0xFFFF6B6B}, {0xFF02010A, 0xFF0F0826, 0xFF241657, 0xFF6A0DAD}};
    static final int[][] MTN = {{0xFF4A2362, 0xFF2E1650, 0xFF1A0B33}, {0xFF0D3B66, 0xFF082B4E, 0xFF041A33}, {0xFF6C8EAD, 0xFF4B6D8A, 0xFF2F4A63}, {0xFF1F5130, 0xFF143A22, 0xFF0A2314}, {0xFFB0642A, 0xFF8A4A1D, 0xFF5E3013}, {0xFF301560, 0xFF1D0C42, 0xFF0F0626}, {0xFF5E1914, 0xFF3D0F0A, 0xFF260805}, {0xFF160A38, 0xFF0D0424, 0xFF060214}};
    static final int[][] FLR = {{0xFFFF7A1A, 0xFF8B1A00, 0xFFFFC857, 0xFFFF8A1A}, {0xFF1E88E5, 0xFF0A2A66, 0xFF7FD6FF, 0xFF3FA9F5}, {0xFF9AD1F5, 0xFF3A6EA5, 0xFFFFFFFF, 0xFFCDEBFF}, {0xFF76D13A, 0xFF1F4D0F, 0xFFD4FF7A, 0xFF9BE04A}, {0xFFE0A030, 0xFF8A5A10, 0xFFFFE08A, 0xFFF2C14E}, {0xFFB05CFF, 0xFF2A0A5C, 0xFFF4C6FF, 0xFFD38BFF}, {0xFFFF4500, 0xFF8B0000, 0xFFFF8C00, 0xFFFF4500}, {0xFF8A2BE2, 0xFF4B0082, 0xFFDA70D6, 0xFFBA55D3}};
    static final int[] SUN = {0xFFFFE6B0, 0xFFE8F4FF, 0xFFFFFFFF, 0xFFE8FFC8, 0xFFFFF3C4, 0xFFFFC8F0, 0xFFFFD700, 0xFFEE82EE};
    static final String[] FLRNAME = {"الحمم", "الماء", "الجليد", "السم", "الرمل", "التنين", "الفضاء", "المجرة"};
    private int theme() { if (state == PLANE || state == PLEND || state == PLPAUSE) return ((plLevel - 1) / 4) % 8; if (state == PLSEL) return 1; boolean pl = w != null && (state == PLAY || state == END || state == PAUSE); return (pl ? (level - 1) / 10 : page) % 8; }
    public RectF btnHelp = new RectF(), btnMute = new RectF(), btnMuteHud = new RectF(), btnBack = new RectF();
    public RectF btnPlay = new RectF(), btnNext = new RectF(), btnRetry = new RectF(), btnMenu = new RectF();
    public RectF[] lvlBtn = new RectF[MAXLEVEL + 1];

    public GameView(Context c) {
        super(c);
        prefs = c.getSharedPreferences("swing", 0);
        try { tfB = android.graphics.Typeface.createFromAsset(c.getAssets(), "fonts/Tajawal-Bold.ttf"); tfXB = android.graphics.Typeface.createFromAsset(c.getAssets(), "fonts/Tajawal-ExtraBold.ttf"); } catch (Throwable e) { tfB = tfXB = android.graphics.Typeface.DEFAULT_BOLD; }
        if (prefs.getInt("layoutv", 1) < 2) {
            // v1.2.0 regenerated the levels (60-level ramp). Keep unlocked progress, move old ratings aside (not shown), do not delete them.
            SharedPreferences.Editor ed = prefs.edit();
            for (int i = 1; i <= 30; i++) if (prefs.contains("s" + i)) { ed.putInt("old_s" + i, prefs.getInt("s" + i, 0)); ed.remove("s" + i); }
            ed.putInt("layoutv", 2).apply();
        }
        unlocked = Math.max(1, prefs.getInt("unlocked", expStart ? 10 : 1)); sfx.muted = prefs.getBoolean("muted", false); fx = prefs.getBoolean("fx", true); assist = prefs.getBoolean("assist", true); haptic = prefs.getBoolean("haptic", true); page = Math.min(MAXLEVEL / 10 - 1, (unlocked - 1) / 10);
        if (prefs.getInt("rulesv", 1) < 2) {
            android.content.SharedPreferences.Editor ed = prefs.edit();
            for (int i = FIRST_PENALTY; i <= MAXLEVEL; i++) { int o = prefs.getInt("b" + i, 0); if (o > 0) ed.putInt("lb" + i, o).remove("b" + i); }
            ed.putInt("rulesv", 2).apply();
        }
        if (prefs.getInt("rulesv", 1) < 3) {
            android.content.SharedPreferences.Editor ed = prefs.edit();
            int ob = prefs.getInt("svbest", 0), on = prefs.getInt("svbestn", 0), od = prefs.getInt("dbest", 0);
            if (ob > 0) ed.putInt("lsvbest", ob).putInt("lsvbestn", on).remove("svbest").remove("svbestn");
            if (od > 0) ed.putInt("ldbest", od).remove("dbest");
            ed.putInt("rulesv", 3).apply();
        }
        perk = prefs.getInt("perk", 0); dMax = Math.max(prefs.getInt("dmax", 0), prefs.getInt("dstreak", 0));
        oldSvBest = prefs.getInt("lsvbest", 0); oldSvBestN = prefs.getInt("lsvbestn", 0); oldDBest = prefs.getInt("ldbest", 0); svBest = prefs.getInt("svbest", 0); svBestN = prefs.getInt("svbestn", 0); dStreak = prefs.getInt("dstreak", 0); dBest = prefs.getInt("dbest", 0); dDay = prefs.getInt("dday", 0); dLast = prefs.getInt("dlast", 0);
        for (int i = 1; i <= MAXLEVEL; i++) { best[i] = prefs.getInt("b" + i, 0); legacy[i] = prefs.getInt("lb" + i, 0); pbest[i] = prefs.getInt("pb" + i, 0); }
        chBest = prefs.getInt("chbest", 0); skin = prefs.getInt("skin", 0); plays = prefs.getInt("plays", 0); falls = prefs.getInt("falls", 0); maxCombo = prefs.getInt("maxcombo", 0); achMask = prefs.getInt("ach", 0);
        coins = prefs.getInt("coins", 0); spireBestM = prefs.getInt("spire_best", 0);
        for (int i = 0; i < 8; i++) { wCard[i] = new RectF(); }
        for (int i = 0; i < 6; i++) { skCard[i] = new RectF(); }
        for (int i = 0; i < modeCard.length; i++) { modeCard[i] = new RectF(); }
        for (int i = 0; i < qClaimBtn.length; i++) { qClaimBtn[i] = new RectF(); }
        for (int i = 0; i < shopRopeBtn.length; i++) { shopRopeBtn[i] = new RectF(); }
        for (int i = 0; i < shopTrailBtn.length; i++) { shopTrailBtn[i] = new RectF(); }
        Random sr = new Random(7);
        for (int i = 0; i < skySX.length; i++) { skySX[i] = sr.nextFloat(); skySY[i] = sr.nextFloat() * 0.45f; skySR[i] = 1.4f + sr.nextFloat() * 1.8f; }
        Random cr = new Random(11);
        for (int i = 0; i < clX.length; i++) { clX[i] = cr.nextFloat(); clY[i] = 0.1f + cr.nextFloat() * 0.35f; clS[i] = 50f + cr.nextFloat() * 60f; }
        for (int i = 1; i <= MAXLEVEL; i++) stars[i] = prefs.getInt("s" + i, 0);
        for (int i = 1; i <= MAXLEVEL; i++) lvlBtn[i] = new RectF();
        rnUnlocked = Math.max(1, prefs.getInt("rn_unl", 1));
        for (int i = 1; i <= RunnerWorld.LEVELS; i++) rnBtn[i] = new RectF();
        if (skin < 0 || skin > 5 || SKNEED[skin] > totalStars()) skin = 0;
        plInit();
    }

    public void startLevel(int l) { challenge = false; mode = 0; begin(Math.max(1, Math.min(MAXLEVEL, l))); }

    /** Starts the ground-running campaign. It is intentionally separate from rope stages. */
    public void startRunner(int l) {
        rnLevel = Math.max(1, Math.min(RunnerWorld.LEVELS, l));
        rw = RunnerWorld.make(rnLevel);
        state = RUNNER;
        camX = 0; endT = 0; shake = 0; parts.clear(); trail.clear();
        rnStarSeen = rnKillSeen = rnAmmoSeen = rnHitSeen = rnShieldSeen = 0;
        setSkin(skin);
        toast("اليسار للقفز، واليمين للإطلاق — والزر السريع للاندفاع ⚡");
    }

    private void updateRunner(float dt) {
        if (rw == null || rw.dead || rw.won) return;
        float rem = dt;
        while (rem > 0) { float s = Math.min(RunnerWorld.DT, rem); rw.step(s); rem -= s; }
        if (rw.starSeq > rnStarSeen) {
            int d = rw.starSeq - rnStarSeen; rnStarSeen = rw.starSeq;
            sfx.play(Sfx.STAR); QuestManager.addProgress(prefs, QuestManager.Q_STARS, d);
            for (int i = 0; i < 8; i++) spark(rw.px, rw.py - 12, 0xFFFFE066);
        }
        if (rw.killSeq > rnKillSeen) {
            int d = rw.killSeq - rnKillSeen; rnKillSeen = rw.killSeq;
            sfx.play(Sfx.BOSS_HIT); shake = Math.max(shake, 5f);
            QuestManager.addProgress(prefs, QuestManager.Q_RUNNER_KILLS, d);
            for (int i = 0; i < 14; i++) spark(rw.px + 60, rw.py - 12, 0xFFFF8A65);
        }
        if (rw.ammoSeq > rnAmmoSeen) {
            rnAmmoSeen = rw.ammoSeq; sfx.play(Sfx.COIN);
            for (int i = 0; i < 10; i++) spark(rw.px, rw.py - 12, 0xFF7DF9FF);
        }
        if (rw.shieldSeq > rnShieldSeen) {
            rnShieldSeen = rw.shieldSeq; sfx.play(Sfx.GRAB);
            for (int i = 0; i < 14; i++) spark(rw.px, rw.py, 0xFF7DF9FF);
        }
        if (rw.hitSeq > rnHitSeen) {
            rnHitSeen = rw.hitSeq; sfx.play(Sfx.CRASH); shake = Math.max(shake, 11f);
            if (haptic) performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
            for (int i = 0; i < 16; i++) spark(rw.px, rw.py, 0xFFFF4D6D);
        }
        if (fx && rw.dashT > 0) trail.add(new float[]{rw.px, rw.py - 10, 1f});
        camX += ((rw.px - 210f) - camX) * Math.min(1f, dt * 7f);
        camX = Math.max(0f, camX);
        if (rw.dead || rw.won) {
            if (rw.won) {
                if (rnLevel < RunnerWorld.LEVELS && rnLevel + 1 > rnUnlocked) {
                    rnUnlocked = rnLevel + 1;
                    prefs.edit().putInt("rn_unl", rnUnlocked).apply();
                }
                QuestManager.addProgress(prefs, QuestManager.Q_LEVELS, 1);
                int earned = 15 + rw.starsGot * 3 + rw.kills * 2;
                ShopManager.addCoins(prefs, earned); coins = ShopManager.getCoins(prefs);
            }
            state = RNEND; endT = 0.001f;
            sfx.play(rw.won ? Sfx.WIN : Sfx.CRASH);
            triggerInterstitial();
        }
    }

    public void startSpecialMode(int m, int lvl) {
        challenge = false; mode = m;
        if (m == M_BOSSRUSH) { bossRushIdx = 0; bossRushHearts = 3; bossRushScore = 0; begin(10); return; }
        if (m == M_SPIRE) { begin(1); return; }
        if (m == M_PORTAL) { begin(lvl); return; }
        if (m == M_GHOST) { begin(lvl); return; }
        if (m == M_BOUNCE || m == M_MAGNET || m == M_HYPER || m == M_BUNGEE || m == M_BALLOON || m == M_HEIST) { begin(lvl); return; }
        begin(Math.max(1, Math.min(MAXLEVEL, lvl)));
    }

    public void startChallenge(int n) {
        challenge = true; mode = 0; chIdx = Math.max(1, Math.min(60, n)); if (chIdx == 1) chScore = 0; chDone = false;
        begin(MAXLEVEL + chIdx);
    }

    public static int today() { long now = System.currentTimeMillis(); return (int) ((now + java.util.TimeZone.getDefault().getOffset(now)) / 86400000L); }
    public static int dailyLevel(int day) { long h = (day * 2654435761L) ^ 0x5DEECE66DL; h = (h ^ (h >>> 13)) & 0x7fffffffL; int l = 12 + (int) (h % 49); return (l % 10 == 0) ? l - 1 : l; }
    public void startDaily() { challenge = false; mode = 2; begin(dailyLevel(today())); }
    int svLevel(int n) { long h = ((svSeed + 1) * 1103515245L + n * 12345L) & 0x7fffffffL; int l = 4 + n * 3 + (int) (h % 3); return l > MAXLEVEL ? 45 + (int) (h % 16) : l; }
    public void startSurvival() { challenge = false; mode = 3; svMax = dMax >= 3 ? 4 : 3; svLives = svMax; svN = 0; svScore = 0; svSeed = new Random().nextInt(100000); begin(svLevel(0)); }
    public void nextSurvival() { begin(svLevel(svN)); }
    boolean revAvail() { return state == END && w != null && w.dead && !w.won && !revUsed && !challenge && (mode == 0 || mode == 2 || (mode == 3 && svLives > 0)); }
    void triggerInterstitial() {
        if (getContext() instanceof android.app.Activity) {
            AdsManager.getInstance().showInterstitialWithFrequency((android.app.Activity) getContext(), 4);
        }
    }

    private void applyReviveResult() {
        if (w != null && w.revive()) {
            revUsed = true;
            if (mode == 3) svLives++;
            state = PLAY; endT = 0; hitSeen = w.hitSeq; hitFlash = 0; pops.clear(); trail.clear(); bannerT = 0;
            toast("فرصة إضافية! أكمل من هنا");
        } else {
            state = END;
            toast("تعذّر إعطاء فرصة هنا، حاول من جديد");
        }
    }

    void doRevive() {
        if (getContext() instanceof android.app.Activity) {
            boolean isTestAd = AdsManager.REWARDED_AD_UNIT_ID.contains("3940256099942544");
            AdsManager.getInstance().showRewarded((android.app.Activity) getContext(), this::applyReviveResult, () -> {
                if (isTestAd) applyReviveResult();
                else toast("تعذّر تحميل الإعلان، حاول لاحقاً");
            });
        } else {
            applyReviveResult();
        }
    }
    private void modeWin() {
        SharedPreferences.Editor ed = prefs.edit();
        if (mode == 2) {
            int day = today();
            if (dLast != day) { dStreak = dLast == day - 1 ? dStreak + 1 : 1; dLast = day; }
            if (dDay != day) { dDay = day; dBest = 0; }
            if (score > dBest) { dBest = score; newBest = true; }
            dMax = Math.max(dMax, dStreak); ed.putInt("dmax", dMax).putInt("dstreak", dStreak).putInt("dlast", dLast).putInt("dday", dDay).putInt("dbest", dBest);
        } else if (mode == 3) {
            svN++; svScore += score + 250;
            if (svN % 3 == 0 && svLives < svMax) { svLives++; toast("قلب إضافي!"); }
            if (svScore > svBest) { svBest = svScore; svBestN = svN; newBest = true; ed.putInt("svbest", svBest).putInt("svbestn", svBestN); }
        } else if (mode == M_GHOST) {
            if (ghostRec != null) {
                ghostRec.bestTime = w.t;
                if (ghostBest == null || w.t < ghostBest.bestTime) {
                    ghostBest = ghostRec; newBest = true;
                    ed.putString("ghost_" + level, ghostBest.serialize());
                }
            }
        } else if (mode == M_BOSSRUSH) {
            bossRushIdx++;
            bossRushScore += score + 500;
            if (bossRushScore > prefs.getInt("br_best", 0)) { newBest = true; ed.putInt("br_best", bossRushScore); }
        }
        ed.apply();
    }
    private void begin(int lv) {
        revUsed = false;
        level = lv;
        ghostRec = null; ghostBest = null;
        if (mode == M_FREEFALL) {
            w = World.makeFreefall(level);
        } else if (mode == M_SPIRE) {
            w = World.makeSpire(new Random().nextInt(100000));
        } else if (mode == M_PORTAL) {
            w = World.makePortal(level);
        } else {
            w = World.make(level);
            if (mode == M_INV) w.invertedGravity = true;
            if (mode == M_CHRONO) w.chronoRush = true;
            if (mode == M_FOG) w.fogMode = true;
            if (mode == M_BOUNCE) w.rubberMode = true;
            if (mode == M_MAGNET) w.magnetMode = true;
            if (mode == M_HYPER) w.hyperMode = true;
            if (mode == M_BUNGEE) w.bungeeMode = true;
            if (mode == M_BALLOON) w.balloonMode = true;
            if (mode == M_HEIST) w.heistMode = true;
            if (mode == M_LIMIT) { w.limitedPull = true; toast("🎯 وضع السحب المحدود: لديك " + World.LIMITED_PULLS_INIT + " سحبات (النجوم +1)"); }
            if (mode == M_BOSSRUSH) { w.bossActive = true; w.bossMaxHp = 16f + bossRushIdx * 4f; w.bossHp = w.bossMaxHp; }
            w.reset();
        }
        w.bossCombatOn = !auto;
        if (mode == M_GHOST) {
            ghostRec = new ShopManager.GhostData();
            ghostBest = ShopManager.GhostData.parse(prefs.getString("ghost_" + level, ""));
        }
        state = PLAY; camX = 0; dynZoom = 1f; hitstopT = 0f; ropeAttachT = 0f; parts.clear(); envParts.clear(); trail.clear(); endT = 0;
        plays++; saveCounters(); setSkin(skin); hitSeen = 0; hitFlash = 0; pops.clear();
        nearMissSeen = w.nearMissSeq; boostSeen = w.boostSeq; ropeIdSeen = -1; lastBossFlashT = 0f;
        score = 0; combo = 0; lastPick = -9f; bannerT = 2.2f; newBest = false; cubSeen = false;
        if (auto) bot = new World.Bot(w.botAngle);
        if (mode == 4) { perkRun = false; if (ex != null) ex.apply(w); } else applyPerk();
        if (mode == M_FREEFALL) toast("🚀 السقوط الحر: اضغط يميناً ويساراً للانزلاق والتفادي!");
        else if (mode == M_SPIRE) toast("🌋 التسلق اللانهائي: تأرجح للأعلى واهرب من الحمم!");
        else if (mode == M_PORTAL) toast("🌀 البوابات الفضائية: استخدم البوابات والمنصات القاذفة!");
        else if (mode == M_GHOST) toast(ghostBest != null ? "👻 سباق الشبح: اهزم زمنك القياسي!" : "👻 سباق الشبح: سجّل أول زمن قياسي!");
        else if (mode == M_BOSSRUSH) toast("👑 تحدي الزعماء: موجة " + (bossRushIdx + 1) + " / 8");
        else if (mode == M_BOUNCE) toast("🦘 ارتداد المطاط: منصات ارتدادية، لا تخسر عند ملامستها!");
        else if (mode == M_MAGNET) toast("🧲 المغناطيس العملاق: جذب النجوم والعقبات عن بعد!");
        else if (mode == M_HYPER) toast("🔥 السرعة النارية: سرعة 150% وتحول إلى كرة نارية!");
        else if (mode == M_BUNGEE) toast("🎢 الحبل المطاطي: حبل مرن يتمطط ويطلقك كالقذيفة!");
        else if (mode == M_BALLOON) toast("🎈 البالون السحري: طفو تلقائي للأعلى والضغط للهبوط!");
        else if (mode == M_HEIST) toast("⏳ مطاردة الكنز: 15 ثانية فقط! النجوم تمنحك +2.5ث!");
        else if (!auto && w.windA != 0 && mode == 0 && !challenge && prefs.getInt("windseen", 0) == 0) { prefs.edit().putInt("windseen", 1).apply(); toast("جديد: رياح تدفعك أثناء الطيران"); }
        else if (!auto && w.cub != null && mode == 0 && !challenge && level >= World.CUB_FROM && prefs.getInt("cub" + level, 0) == 0 && w.chaseV == 0) toast("جرو محبوس بمسار جانبي، أنقذه لمكافأة +500");
        else if (!auto && w.chaseV > 0) toast("مطاردة! الحمم تلاحقك من الخلف، لا تتوقف"); else if (!auto && level == 11 && World.hasSlides(w)) toast("جديد: نقاط تعلّق تتحرك يميناً ويساراً");
        tutStep = (!auto && mode == 0 && !challenge && level == 1 && unlocked <= 1 && prefs.getInt("tutdone", 0) == 0) ? 1 : 0; tutT = 0;
    }

    public void pause() {
        if (state == PLANE && pw != null) { pw.release(); state = PLPAUSE; return; }
        if (state == RUNNER && rw != null) { state = RNPAUSE; return; }
        if (state == PLAY && !auto && w != null) { w.release(); state = PAUSE; }
    }

    public void onActivityResume() { last = 0; }

    /** returns true when the back press was handled in-game */
    public boolean onBack() {
        if (state == PLANE) { pause(); return true; }
        if (state == PLPAUSE) { state = PLANE; return true; }
        if (state == PLSEL) { state = HOME; return true; }
        if (state == PLEND) { state = PLSEL; return true; }
        if (state == RUNNER) { pause(); return true; }
        if (state == RNPAUSE) { state = RUNNER; return true; }
        if (state == RNSEL) { state = MODES; return true; }
        if (state == RNEND) { state = RNSEL; return true; }
        if (state == PLAY) { pause(); return true; }
        if (state == PAUSE) { state = PLAY; return true; }
        if (state == PERKS || state == MODES || state == QUESTS || state == SHOP) { state = HOME; return true; }
        if (state == EXHOME || state == EXOVER) { state = HOME; return true; }
        if (state == EXPICK) { exSave(); state = HOME; return true; }
        if (state == END) { state = (challenge || mode != 0) ? HOME : MENU; return true; }
        if (state == MENU) { state = WORLDS; return true; }
        if (state == WORLDS || state == HELP || state == SETTINGS || state == SKINS || state == ACH || state == SPLASH) { state = HOME; return true; }
        return false;
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow(); running = true; last = 0;
        Choreographer.getInstance().postFrameCallback(cb);
    }
    @Override protected void onDetachedFromWindow() { running = false; super.onDetachedFromWindow(); }
    private final Choreographer.FrameCallback cb = new Choreographer.FrameCallback() {
        @Override public void doFrame(long ns) {
            if (!running) return;
            if (last != 0) update(Math.min(0.05f, (ns - last) / 1e9f));
            last = ns; invalidate();
            Choreographer.getInstance().postFrameCallback(this);
        }
    };

    public void update(float dt) {
        homeT += dt; if (toastT > 0) toastT -= dt;
        if (state == RUNNER) updateRunner(dt);
        if (state == RNEND) endT += dt;
        if (state == PLANE && pw != null) updatePlane(dt);
        if (state == PLEND) endT += dt;
        if (state == SPLASH) { splashT += dt; if (splashT > 1.0f) state = HOME; }
        if (state == PLAY && w != null && tutStep > 0) {
            tutT += dt;
            if (tutStep == 1 && w.rope != null && w.started) { tutStep = 2; tutT = 0; }
            else if (tutStep == 2 && w.rope == null && w.started) { tutStep = 3; tutT = 0; }
            else if (tutStep == 3 && w.rope != null) { tutStep = 4; tutT = 0; }
            else if (tutStep == 4 && tutT > 2.5f) { tutStep = 0; prefs.edit().putInt("tutdone", 1).apply(); }
            if (tutStep == 3) dt *= 0.45f;
        }
        if (mode == 4 && (state == PLAY || state == END || state == EXPICK) && ex != null) exRunT += dt;
        if (hitstopT > 0) { hitstopT = Math.max(0f, hitstopT - dt); if (shake > 0) shake = Math.max(0, shake - dt * 40); return; }
        if (ropeAttachT > 0) ropeAttachT = Math.max(0f, ropeAttachT - dt);
        if (state == PLAY && w != null) {
            int starsBefore = w.starsGot;
            boolean bossWasDefeated = w.bossDefeated;
            if (auto && bot != null && !w.dead && !w.won) { w.started = true; bot.act(w); }
            if (w.started && !w.dead && !w.won) {
                float rem = dt;
                while (rem > 0) { float s = Math.min(World.DT, rem); if (auto && bot != null && !w.dead && !w.won) bot.act(w); w.step(s); rem -= s; }
            }
            if (mode == M_GHOST && ghostRec != null && w.started && !w.dead && !w.won) {
                ghostRec.addSample(w.t, w.px, w.py);
            }
            if (w.rope != null && w.anchors.indexOf(w.rope) != ropeIdSeen) {
                ropeIdSeen = w.anchors.indexOf(w.rope);
                ropeAttachT = 0.14f;
            } else if (w.rope == null) { ropeIdSeen = -1; }
            if (w.boostSeq > boostSeen) {
                boostSeen = w.boostSeq;
                sfx.play(Sfx.BOOST);
                QuestManager.addProgress(prefs, QuestManager.Q_TRICKS, 1);
                for (int i = 0; i < 16; i++) spark(w.px, w.py, 0xFF7DF9FF);
            }
            if (w.nearMissSeq > nearMissSeen) {
                int nm = w.nearMissSeq - nearMissSeen; nearMissSeen = w.nearMissSeq;
                score += 150 * nm;
                QuestManager.addProgress(prefs, QuestManager.Q_TRICKS, nm);
                pops.add(new float[]{w.px, w.py - 34, 1.1f, 150 * nm, 1f});
                sfx.play(Sfx.COIN);
            }
            if (w.bossHitFlash > lastBossFlashT && w.bossHitFlash > 0.1f) {
                sfx.play(Sfx.BOSS_HIT);
                shake = Math.max(shake, 6f);
                for (int i = 0; i < 12; i++) spark(w.bossX, w.bossY, 0xFFFF8A65);
            }
            lastBossFlashT = w.bossHitFlash;
            if (w.bossDefeated && !bossWasDefeated) {
                score += 1000; hitstopT = 0.055f; shake = 14f; sfx.play(Sfx.WIN);
                ShopManager.addCoins(prefs, 60); coins = ShopManager.getCoins(prefs);
                toast("🔥 هزمت زعيم الحمم! +1000 و +60 عملة");
                for (int i = 0; i < 45; i++) spark(w.bossX, w.bossY, 0xFFFFD700);
            }
            if (w.cubGot && !cubSeen) {
                cubSeen = true; score += 500; sfx.play(Sfx.CUB);
                ShopManager.addCoins(prefs, 25); coins = ShopManager.getCoins(prefs);
                for (int i = 0; i < 26; i++) spark(w.cub.x, w.cub.y, 0xFFFFB86B);
                toast("أنقذت الجرو! +500 و +25 عملة");
            }
            if (w.starsGot > starsBefore) {
                int got = w.starsGot - starsBefore;
                combo = (w.t - lastPick < 2.0f) ? Math.min(5, combo + 1) : 1;
                lastPick = w.t; score += 100 * combo * got;
                if (combo > maxCombo) { maxCombo = combo; saveCounters(); }
                QuestManager.addProgress(prefs, QuestManager.Q_STARS, got);
                sfx.play(Sfx.STAR);
                for (int i = 0; i < 14; i++) spark(w.px, w.py, 0xFFFFE066);
            }
            if (w.hitSeq > hitSeen) {
                int n = w.hitSeq - hitSeen; hitSeen = w.hitSeq;
                int before = score; score = Math.max(0, score - HITPEN * n); combo = 0; hitFlash = 0.7f; shake = Math.max(shake, 10f); hitstopT = 0.04f;
                pops.add(new float[]{w.px, w.py - 30, 1.2f, before - score, 0f});
                for (int i = 0; i < 18; i++) spark(w.px, w.py, 0xFF9C8CFF);
                sfx.play(Sfx.CRASH); if (haptic) performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
            }
            if (w.started && fx) {
                trail.add(new float[]{w.px, w.py, 1f});
                if (envParts.size() < 28 && rnd.nextFloat() < 0.35f) {
                    float viewW = getWidth() > 0 && getHeight() > 0 ? (getWidth() / (getHeight() / 560f)) : 960f;
                    envParts.add(new float[]{camX + rnd.nextFloat() * viewW, -10f + rnd.nextFloat() * 540f, -20f + rnd.nextFloat() * 40f, 30f + rnd.nextFloat() * 60f, 2f + rnd.nextFloat() * 2f});
                }
            }
            if (w.dead && endT == 0) {
                if (challenge) { chScore += score; if (chScore > chBest) { chBest = chScore; newBest = true; prefs.edit().putInt("chbest", chBest).apply(); } }
                if (mode == 4) exAfterDeath();
                if (mode == 3) { svLives--; if (svLives <= 0) { svScore += score; if (svScore > svBest) { svBest = svScore; svBestN = svN; newBest = true; prefs.edit().putInt("svbest", svBest).putInt("svbestn", svBestN).apply(); } } }
                if (mode == M_SPIRE) {
                    int meters = Math.max(0, (int) ((400f - w.spireBestY) / 10f));
                    score += meters * 10;
                    if (meters > spireBestM) { spireBestM = meters; newBest = true; prefs.edit().putInt("spire_best", spireBestM).apply(); }
                    ShopManager.addCoins(prefs, Math.min(80, meters / 4)); coins = ShopManager.getCoins(prefs);
                }
                if (mode == M_BOSSRUSH) { bossRushHearts--; }
                falls++; saveCounters(); checkAch(); triggerInterstitial();
                shake = 14; for (int i = 0; i < 30; i++) spark(w.px, w.py, 0xFFFF7043); state = END; endT = 0.001f; sfx.play(Sfx.CRASH); if (haptic) performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
            }
            if (w.won) {
                int preUnl = unlocked, preStars = totalStars(), preDMax = dMax; newUnl.clear();
                for (int i = 0; i < 40; i++) spark(w.px, w.py, 0xFF7DF9FF);
                if (w.cubGot && mode == 0 && !challenge) prefs.edit().putInt("cub" + level, 1).apply();
                int s = 1 + (w.starsGot * 2 >= w.stars.size() ? 1 : 0) + (w.starsGot == w.stars.size() ? 1 : 0);
                score += 500 + Math.max(0, (int) ((50f - w.t) * 10f));
                QuestManager.addProgress(prefs, QuestManager.Q_LEVELS, 1);
                int earnedCoins = 10 + s * 5 + w.starsGot * 2;
                ShopManager.addCoins(prefs, earnedCoins); coins = ShopManager.getCoins(prefs);
                if (mode == 4) { }
                else if (mode != 0) { modeWin(); }
                else if (!challenge) {
                    if (s > stars[level]) { stars[level] = s; prefs.edit().putInt("s" + level, s).apply(); }
                    if (perkRun) { if (score > pbest[level]) { pbest[level] = score; newBest = true; prefs.edit().putInt("pb" + level, score).apply(); } } else if (score > best[level]) { best[level] = score; newBest = true; prefs.edit().putInt("b" + level, score).apply(); }
                    if (level < MAXLEVEL && level + 1 > unlocked) { unlocked = level + 1; prefs.edit().putInt("unlocked", unlocked).apply(); }
                } else {
                    chScore += score; chDone = chIdx >= 60;
                    if (chScore > chBest) { chBest = chScore; newBest = true; prefs.edit().putInt("chbest", chBest).apply(); }
                }
                if (mode == 0 && !challenge && level < MAXLEVEL && level + 1 > preUnl) {
                    newUnl.add("المرحلة " + (level + 1)); if (level % 10 == 0) newUnl.add("عالم جديد: " + WORLD[level / 10]);
                }
                for (int i = 1; i <= 4; i++) if (perkOpen(i) && !perkOpenAt(i, preUnl)) { newUnl.add("قدرة: " + PKN[i]); perk = i; prefs.edit().putInt("perk", perk).apply(); }
                for (int i = 1; i < 6; i++) if (SKNEED[i] <= totalStars() && SKNEED[i] > preStars) newUnl.add("زي: " + SKN[i]);
                if (mode == 2 && dMax >= 3 && preDMax < 3) newUnl.add("القلب الذهبي: الرحلة تبدأ بـ 4 قلوب");
                state = END; sfx.play(Sfx.WIN); checkAch(); triggerInterstitial(); if (mode == 4) exAfterWin();
            }
            if (bannerT > 0) bannerT -= dt;
            if (hitFlash > 0) hitFlash -= dt;
            for (Iterator<float[]> it = pops.iterator(); it.hasNext();) { float[] q = it.next(); q[1] -= 40 * dt; q[2] -= dt; if (q[2] <= 0) it.remove(); }
            float sp = (float) Math.hypot(w.vx, w.vy);
            float targetZoom = w.freefallMode || w.spireMode ? 1f : Math.max(0.86f, 1.0f - Math.max(0f, sp - 380f) / 3200f);
            dynZoom += (targetZoom - dynZoom) * Math.min(1f, dt * 3.5f);
            float target = w.px - 220 + Math.max(0f, Math.min(140f, w.vx * 0.14f));
            camX += (target - camX) * Math.min(1f, dt * 6f);
        }
        if (state == END) endT += dt;
        if (shake > 0) shake = Math.max(0, shake - dt * 40);
        for (Iterator<float[]> it = parts.iterator(); it.hasNext();) {
            float[] q = it.next(); q[0] += q[2] * dt; q[1] += q[3] * dt; q[3] += 600 * dt; q[4] -= dt * 1.4f;
            if (q[4] <= 0) it.remove();
        }
        for (Iterator<float[]> it = envParts.iterator(); it.hasNext();) {
            float[] q = it.next(); q[0] += q[2] * dt; q[1] += q[3] * dt; q[4] -= dt * 0.7f;
            if (q[4] <= 0) it.remove();
        }
        for (Iterator<float[]> it = trail.iterator(); it.hasNext();) { float[] q = it.next(); q[2] -= dt * 2.2f; if (q[2] <= 0) it.remove(); }
    }

    private void spark(float x, float y, int color) {
        double a = rnd.nextDouble() * Math.PI * 2; float s = 80 + rnd.nextFloat() * 260;
        parts.add(new float[]{x, y, (float) Math.cos(a) * s, (float) Math.sin(a) * s - 100, 0.5f + rnd.nextFloat() * 0.6f, color});
    }

    public void toggleFx() { fx = !fx; prefs.edit().putBoolean("fx", fx).apply(); }
    public void toggleAssist() { assist = !assist; prefs.edit().putBoolean("assist", assist).apply(); }
    public void toggleHaptic() { haptic = !haptic; prefs.edit().putBoolean("haptic", haptic).apply(); }

    public void toggleMute() { sfx.muted = !sfx.muted; prefs.edit().putBoolean("muted", sfx.muted).apply(); }

    public int totalStars() { int t = 0; for (int i = 1; i <= MAXLEVEL; i++) t += stars[i]; return t; }
    public int doneLevels() { int t = 0; for (int i = 1; i <= MAXLEVEL; i++) if (stars[i] > 0) t++; return t; }
    public int skinsOpen() { int n = 0; for (int i = 0; i < 6; i++) if (SKNEED[i] <= totalStars()) n++; return n; }
    public int achCur(int i) {
        switch (i) {
            case 0: return stars[1] > 0 ? 1 : 0;
            case 1: case 2: return doneLevels();
            case 3: return stars[60] > 0 ? 1 : 0;
            case 4: case 5: return totalStars();
            case 6: { int n = 0; for (int k = 1; k <= MAXLEVEL; k++) if (stars[k] >= 3) n++; return n; }
            case 7: return maxCombo;
            case 8: return chBest;
            default: return skinsOpen();
        }
    }
    public int achDone() { int n = 0; for (int i = 0; i < 10; i++) if (achCur(i) >= ACHT[i]) n++; return n; }
    public void toast(String t) { toastS = t; toastT = 2.6f; }
    private void checkAch() {
        String names = "";
        for (int i = 0; i < 10; i++) if ((achMask & (1 << i)) == 0 && achCur(i) >= ACHT[i]) {
            achMask |= 1 << i; prefs.edit().putInt("ach", achMask).apply(); names += (names.isEmpty() ? "" : "، ") + ACHN[i];
        }
        if (!names.isEmpty()) toast("إنجاز جديد: " + names);
    }
    private void setSkin(int k) { int[] q = SKC[k]; cBody = q[0]; cScarf = q[1]; cBelly = q[2]; cEar = q[3]; cTrail = q[4]; }
    private void saveCounters() { prefs.edit().putInt("plays", plays).putInt("falls", falls).putInt("maxcombo", maxCombo).apply(); }

    public boolean won() { return w != null && w.won; }

    private float downX;
    @Override public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX(), y = e.getY();
        int a = e.getActionMasked();
        if (state == RUNNER && rw != null) {
            if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_POINTER_DOWN) {
                int idx = e.getActionIndex();
                float px0 = e.getX(idx), py0 = e.getY(idx);
                if (a == MotionEvent.ACTION_DOWN) {
                    if (btnPauseHud.contains(px0, py0)) { state = RNPAUSE; return true; }
                    if (btnMuteHud.contains(px0, py0)) { toggleMute(); return true; }
                }
                if (btnDash.contains(px0, py0)) {
                    if (rw.dash()) { sfx.play(Sfx.DASH); for (int i = 0; i < 10; i++) spark(rw.px, rw.py, 0xFF7DF9FF); }
                } else if (px0 < getWidth() / 2f || btnJump.contains(px0, py0)) {
                    rw.jump();
                    sfx.play(Sfx.JUMP);
                } else {
                    if (rw.shoot()) sfx.play(Sfx.SHOOT);
                }
            }
            return true;
        }
        if (state == RNPAUSE) {
            if (a == MotionEvent.ACTION_UP) {
                if (btnResume.contains(x, y)) state = RUNNER;
                else if (btnPRestart.contains(x, y)) startRunner(rnLevel);
                else if (btnPMenu.contains(x, y)) state = RNSEL;
            }
            return true;
        }
        if (state == RNSEL) {
            if (a == MotionEvent.ACTION_UP) {
                if (btnBack.contains(x, y)) { state = MODES; return true; }
                for (int i = 1; i <= RunnerWorld.LEVELS; i++) if (rnBtn[i].contains(x, y)) {
                    if (i <= rnUnlocked) startRunner(i); else toast("أكمل مرحلة الركض " + (i - 1) + " أولاً");
                }
            }
            return true;
        }
        if (state == RNEND) {
            if (a == MotionEvent.ACTION_UP) {
                if (btnResume.contains(x, y)) {
                    if (rw != null && rw.won) startRunner(rnLevel + 1); else startRunner(rnLevel);
                } else if (btnPMenu.contains(x, y)) {
                    state = RNSEL;
                }
            }
            return true;
        }
        if (state == PLANE) return plTouch(e, x, y);
        if (state == PLAY && w != null && w.freefallMode) {
            if (a == MotionEvent.ACTION_DOWN) {
                if (btnMuteHud.contains(x, y)) { toggleMute(); return true; }
                if (btnPauseHud.contains(x, y)) { pause(); return true; }
            }
            w.started = true;
            if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_MOVE) {
                if (x < getWidth() / 2f) w.vx = -380f; else w.vx = 380f;
            } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                w.vx = 0f;
            }
            return true;
        }
        if (state == PLAY && !auto) {
            if (a == MotionEvent.ACTION_DOWN) {
                if (btnMuteHud.contains(x, y)) { toggleMute(); return true; }
                if (btnPauseHud.contains(x, y)) { pause(); return true; }
                downX = x; w.pull = 0;
                if (w.limitedPull && w.pullsLeft <= 0) {
                    sfx.play(Sfx.CRASH);
                    if (haptic) performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
                    toast("انتهت محاولات الحبل!");
                    for (int i = 0; i < 15; i++) spark(w.px, w.py, 0xFFFF0000);
                }
                if (w.press() && w.rope != null) {
                    sfx.play(Sfx.GRAB);
                    if (haptic) performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK);
                }
                w.started = true; }
            else if (a == MotionEvent.ACTION_MOVE) { if (w.rope != null) w.pull = Math.max(0f, Math.min(1f, (downX - x) / (Math.max(1, getWidth()) * 0.16f))); }
            else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) w.release();
            return true;
        }
        if (a != MotionEvent.ACTION_UP) return true;
        if (state == PAUSE) {
            if (btnResume.contains(x, y)) state = PLAY;
            else if (btnPRestart.contains(x, y)) { if (mode == 4) exAbandon(); else if (challenge) startChallenge(1); else if (mode == 2) startDaily(); else if (mode == 3) startSurvival(); else if (mode == M_BOSSRUSH) startSpecialMode(M_BOSSRUSH, 10); else if (mode >= 5) begin(level); else startLevel(level); }
            else if (btnPMenu.contains(x, y)) state = (challenge || mode != 0) ? HOME : MENU;
            return true;
        }
        if (state == PLPAUSE || state == PLSEL || state == PLEND) { plTap(x, y); return true; }
        if (state == SPLASH) { state = HOME; return true; }
        if (state == HELP) { state = HOME; return true; }
        if (state == HOME) {
            if (hPlane.contains(x, y)) state = PLSEL;
            else if (hPlay.contains(x, y)) startLevel(Math.min(unlocked, MAXLEVEL));
            else if (hWorlds.contains(x, y)) state = WORLDS;
            else if (hPerk.contains(x, y)) state = PERKS;
            else if (hModes.contains(x, y)) { state = MODES; return true; }
            else if (hQuests.contains(x, y)) { state = QUESTS; return true; }
            else if (hShop.contains(x, y)) { coins = ShopManager.getCoins(prefs); state = SHOP; return true; }
            else if (hExp.contains(x, y)) exOpen();
            else if (hDaily.contains(x, y)) startDaily();
            else if (hSurv.contains(x, y)) { if (unlocked >= 5) startSurvival(); else toast("الرحلة تفتح بعد إكمال المرحلة 5"); }
            else if (hChal.contains(x, y)) { if (unlocked >= 10) startChallenge(1); else toast("السباق يفتح بعد إكمال المرحلة 10"); }
            else if (hSkins.contains(x, y)) state = SKINS;
            else if (hAch.contains(x, y)) state = ACH;
            else if (hSpin.contains(x, y)) {
                if (ShopManager.canSpinLuckyWheel(prefs)) {
                    int rew = ShopManager.spinLuckyWheel(prefs);
                    coins = ShopManager.getCoins(prefs);
                    sfx.play(Sfx.STAR);
                    toast("🎡 عجلة الحظ: ربحت " + rew + " عملة ذهبية!");
                } else {
                    toast("🎡 عجلة الحظ متاحة مرة كل يوم، عد غداً!");
                }
                return true;
            }
            else if (hHelp.contains(x, y)) state = HELP;
            else if (hSet.contains(x, y)) state = SETTINGS;
            return true;
        }
        if (state == QUESTS) {
            if (btnBack.contains(x, y)) { state = HOME; return true; }
            if (btnDailyLogin.contains(x, y)) {
                int[] res = QuestManager.claimDailyLogin(prefs);
                if (res[1] > 0) {
                    coins = ShopManager.getCoins(prefs); sfx.play(Sfx.COIN);
                    toast("مكافأة اليوم " + res[0] + ": +" + res[1] + " عملة!");
                } else toast("استلمت مكافأة اليوم بالفعل");
                return true;
            }
            for (int i = 0; i < QuestManager.QUEST_COUNT; i++) if (qClaimBtn[i].contains(x, y)) {
                int rwCoins = QuestManager.claimQuest(prefs, i);
                if (rwCoins > 0) {
                    coins = ShopManager.getCoins(prefs); sfx.play(Sfx.WIN);
                    toast("أتممت المهمة! +" + rwCoins + " عملة");
                }
                return true;
            }
            return true;
        }
        if (state == SHOP) {
            if (btnBack.contains(x, y)) { state = HOME; return true; }
            for (int i = 0; i < ShopManager.ROPE_COUNT; i++) if (shopRopeBtn[i].contains(x, y)) {
                if (ShopManager.buyOrEquipRope(prefs, i)) {
                    coins = ShopManager.getCoins(prefs); sfx.play(Sfx.COIN);
                    toast("تم اختيار: " + ShopManager.ROPE_NAMES[i]);
                } else toast("تحتاج " + ShopManager.ROPE_PRICES[i] + " عملة!");
                return true;
            }
            for (int i = 0; i < ShopManager.TRAIL_COUNT; i++) if (shopTrailBtn[i].contains(x, y)) {
                if (ShopManager.buyOrEquipTrail(prefs, i)) {
                    coins = ShopManager.getCoins(prefs); sfx.play(Sfx.COIN);
                    toast("تم اختيار: " + ShopManager.TRAIL_NAMES[i]);
                } else toast("تحتاج " + ShopManager.TRAIL_PRICES[i] + " عملة!");
                return true;
            }
            return true;
        }
        if (state == MODES) {
            if (btnBack.contains(x, y)) { state = HOME; return true; }
            for (int i = 0; i < modeCard.length; i++) if (modeCard[i].contains(x, y)) {
                if (i == 0) state = PLSEL;
                else if (i == 1) startSpecialMode(M_INV, 1);
                else if (i == 2) startSpecialMode(M_CHRONO, 5);
                else if (i == 3) startSpecialMode(M_FOG, 10);
                else if (i == 4) startSpecialMode(M_LIMIT, 15);
                else if (i == 5) startSpecialMode(M_FREEFALL, 1);
                else if (i == 6) state = RNSEL;
                else if (i == 7) startSpecialMode(M_GHOST, Math.min(unlocked, 10));
                else if (i == 8) startSpecialMode(M_SPIRE, 1);
                else if (i == 9) startSpecialMode(M_PORTAL, 1);
                else if (i == 10) startSpecialMode(M_BOSSRUSH, 10);
                else if (i == 11) startSpecialMode(M_BOUNCE, 1);
                else if (i == 12) startSpecialMode(M_MAGNET, 1);
                else if (i == 13) startSpecialMode(M_HYPER, 1);
                else if (i == 14) startSpecialMode(M_BUNGEE, 1);
                else if (i == 15) startSpecialMode(M_BALLOON, 1);
                else if (i == 16) startSpecialMode(M_HEIST, 1);
            }
            return true;
        }
        if (state == WORLDS) {
            if (btnBack.contains(x, y)) { state = HOME; return true; }
            for (int i = 0; i < 8; i++) if (wCard[i].contains(x, y)) { if (i * 10 + 1 <= unlocked) { page = i; state = MENU; } else toast("يفتح هذا العالم عند المرحلة " + (i * 10 + 1)); }
            return true;
        }
        if (state == SKINS) {
            if (btnBack.contains(x, y)) { state = HOME; return true; }
            for (int i = 0; i < 6; i++) if (skCard[i].contains(x, y)) {
                if (SKNEED[i] <= totalStars()) { skin = i; prefs.edit().putInt("skin", skin).apply(); toast("تم اختيار: " + SKN[i]); }
                else toast("تحتاج " + (SKNEED[i] - totalStars()) + " نجمة تقييم إضافية");
            }
            return true;
        }
        if (state == ACH) { if (btnBack.contains(x, y)) state = HOME; return true; }
        if (state == EXHOME) {
            if (btnBack.contains(x, y)) state = HOME;
            else if (exAscM.contains(x, y)) exSel = Math.max(0, exSel - 1);
            else if (exAscP.contains(x, y)) { if (exSel < exAscMax) exSel++; else toast("تفتح بعد الفوز بالرحلة على أعلى صعوبة مفتوحة"); }
            else if (exStart.contains(x, y)) exBegin();
            return true;
        }
        if (state == EXPICK) { exPickTap(x, y); return true; }
        if (state == EXOVER) { if (exNew.contains(x, y)) { exLoad(); exSel = Math.min(exSel, exAscMax); state = EXHOME; } else if (exHomeB.contains(x, y)) state = HOME; return true; }
        if (state == PERKS) {
            if (btnBack.contains(x, y)) { state = HOME; return true; }
            for (int i = 0; i < 4; i++) if (pkCard[i].contains(x, y)) {
                int k = i + 1;
                if (!perkOpen(k)) toast("تفتح عند إكمال المرحلة " + (PKNEED[k] - 1));
                else { perk = perk == k ? 0 : k; prefs.edit().putInt("perk", perk).apply(); toast(perk == 0 ? "بلا قدرة" : "فُعّلت: " + PKN[perk]); }
            }
            return true;
        }
        if (state == SETTINGS) {
            if (rowSound.contains(x, y)) toggleMute();
            else if (rowFx.contains(x, y)) toggleFx();
            else if (rowAssist.contains(x, y)) toggleAssist();
            else if (rowHaptic.contains(x, y)) toggleHaptic();
            else if (btnBack.contains(x, y)) state = HOME;
            return true;
        }
        if (state == MENU) {
            if (btnBack.contains(x, y)) { state = WORLDS; return true; }
            if (btnPrev.contains(x, y)) { page = Math.max(0, page - 1); return true; }
            if (btnNextPg.contains(x, y)) { page = Math.min(MAXLEVEL / 10 - 1, page + 1); return true; }
            for (int i = 1; i <= MAXLEVEL; i++) if (lvlBtn[i].contains(x, y) && (i - 1) / 10 == page) { if (i <= unlocked) startLevel(i); else toast("أكمل المرحلة " + (i - 1) + " أولاً"); }
        } else if (state == END) {
            if (btnRev.contains(x, y) && revAvail()) doRevive();
            else if (mode == 4) { if (btnRetry.contains(x, y)) exRetry(); else if (btnMenu.contains(x, y)) exAbandon(); }
            else if (challenge) {
                if (w.won && !chDone && btnNext.contains(x, y)) startChallenge(chIdx + 1);
                else if (btnRetry.contains(x, y)) startChallenge(1);
                else if (btnMenu.contains(x, y)) state = HOME;
            } else if (mode == 2) {
                if (btnRetry.contains(x, y)) startDaily(); else if (btnMenu.contains(x, y)) state = HOME;
            } else if (mode == 3) {
                if (w.won && btnNext.contains(x, y)) nextSurvival();
                else if (btnRetry.contains(x, y)) { if (w.won || svLives > 0) { if (w.won) nextSurvival(); else begin(level); } else startSurvival(); }
                else if (btnMenu.contains(x, y)) state = HOME;
            } else if (mode == M_BOSSRUSH) {
                if (w.won && bossRushIdx < 8 && btnNext.contains(x, y)) begin(Math.min(80, (bossRushIdx + 1) * 10));
                else if (btnRetry.contains(x, y)) { if (!w.won && bossRushHearts > 0) begin(level); else startSpecialMode(M_BOSSRUSH, 10); }
                else if (btnMenu.contains(x, y)) state = HOME;
            } else if (mode == M_SPIRE) {
                if (btnRetry.contains(x, y)) startSpecialMode(M_SPIRE, 1);
                else if (btnMenu.contains(x, y)) state = HOME;
            } else {
                if (w.won && level < MAXLEVEL && btnNext.contains(x, y)) { if (mode >= 5) begin(level + 1); else startLevel(level + 1); }
                else if (btnRetry.contains(x, y)) { if (mode >= 5) begin(level); else startLevel(level); }
                else if (btnMenu.contains(x, y)) state = (mode >= 5 ? HOME : MENU);
            }
        }
        return true;
    }

    // ================= Airplane mode (separate from the rope mode) =================
    public PlaneWorld pw; public int plLevel = 1, plUnlocked = 1; public final int[] plStars = new int[PlaneWorld.LEVELS + 2];
    public RectF hPlane = new RectF(); public RectF[] plBtn = new RectF[PlaneWorld.LEVELS + 1];
    private int plHitSeen, plShieldSeen, plStarSeen, plBoostSeen; private float plCam, plHitFlash, plBanner; private boolean plNew;

    void plInit() {
        plUnlocked = Math.max(1, prefs.getInt("pl_unl", 1));
        for (int i = 1; i <= PlaneWorld.LEVELS; i++) { plStars[i] = prefs.getInt("pl_s" + i, 0); plBtn[i] = new RectF(); }
    }
    public int plTotalStars() { int t = 0; for (int i = 1; i <= PlaneWorld.LEVELS; i++) t += plStars[i]; return t; }

    public void startPlane(int l) {
        plLevel = Math.max(1, Math.min(PlaneWorld.LEVELS, l));
        pw = PlaneWorld.make(plLevel); pw.reset();
        state = PLANE; parts.clear(); trail.clear(); endT = 0; plCam = 0; camX = 0; plHitSeen = 0; plShieldSeen = 0; plStarSeen = 0; plBoostSeen = 0; plHitFlash = 0; plBanner = 2.4f; plNew = false;
        setSkin(skin);
    }

    private void updatePlane(float dt) {
        if (pw.started && !pw.dead && !pw.won) {
            float rem = dt;
            while (rem > 0) { float s = Math.min(PlaneWorld.DT, rem); pw.step(s); rem -= s; }
            if (fx) trail.add(new float[]{pw.px - 30f, pw.py + 2f, 1f});
        }
        if (pw.starsGot > plStarSeen) {
            int d = pw.starsGot - plStarSeen; plStarSeen = pw.starsGot;
            QuestManager.addProgress(prefs, QuestManager.Q_PLANE_STARS, d);
            QuestManager.addProgress(prefs, QuestManager.Q_STARS, d);
            sfx.play(Sfx.STAR); for (int i = 0; i < 6; i++) spark(pw.px + 20, pw.py, 0xFFFFE066);
        }
        if (pw.boostSeq > plBoostSeen) { plBoostSeen = pw.boostSeq; sfx.play(Sfx.DASH); for (int i = 0; i < 16; i++) spark(pw.px - 20, pw.py, 0xFF7DF9FF); }
        if (pw.shieldSeq > plShieldSeen) { plShieldSeen = pw.shieldSeq; plHitFlash = 0.35f; sfx.play(Sfx.GRAB); for (int i = 0; i < 14; i++) spark(pw.px, pw.py, 0xFF7DF9FF); }
        if (pw.hitSeq > plHitSeen) {
            plHitSeen = pw.hitSeq; plHitFlash = 0.7f; shake = Math.max(shake, 10f);
            for (int i = 0; i < 20; i++) spark(pw.px, pw.py, pw.deathReason.equals("mine") ? 0xFFFF7043 : 0xFFFFC857);
            sfx.play(Sfx.CRASH); if (haptic) performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
        }
        if (plBanner > 0) plBanner -= dt;
        if (plHitFlash > 0) plHitFlash -= dt;
        float target = pw.px - 200f; plCam += (target - plCam) * Math.min(1f, dt * 8f); camX = plCam;
        if (pw.dead && endT == 0) { shake = 14; for (int i = 0; i < 30; i++) spark(pw.px, pw.py, 0xFFFF7043); state = PLEND; endT = 0.001f; sfx.play(Sfx.CRASH); triggerInterstitial(); }
        else if (pw.won && endT == 0) {
            int s = plRating();
            if (s > plStars[plLevel]) { plStars[plLevel] = s; prefs.edit().putInt("pl_s" + plLevel, s).apply(); plNew = true; }
            if (plLevel < PlaneWorld.LEVELS && plLevel + 1 > plUnlocked) { plUnlocked = plLevel + 1; prefs.edit().putInt("pl_unl", plUnlocked).apply(); }
            QuestManager.addProgress(prefs, QuestManager.Q_LEVELS, 1);
            ShopManager.addCoins(prefs, 12 + s * 6 + pw.starsGot); coins = ShopManager.getCoins(prefs);
            for (int i = 0; i < 40; i++) spark(pw.px, pw.py, 0xFF7DF9FF);
            state = PLEND; endT = 0.001f; sfx.play(Sfx.WIN); triggerInterstitial();
        }
    }
    int plRating() { return 1 + (pw.starsGot * 2 >= pw.starsTotal ? 1 : 0) + (pw.hits == 0 ? 1 : 0); }

    private boolean plTouch(MotionEvent e, float x, float y) {
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_POINTER_DOWN) {
            int idx = e.getActionIndex();
            float px0 = e.getX(idx), py0 = e.getY(idx);
            if (a == MotionEvent.ACTION_DOWN) {
                if (btnPauseHud.contains(px0, py0)) { pause(); return true; }
                if (btnMuteHud.contains(px0, py0)) { toggleMute(); return true; }
                if (btnTurbo.contains(px0, py0)) { pw.turbo(); return true; }
            } else if (btnTurbo.contains(px0, py0)) {
                pw.turbo(); return true;
            }
            pw.press();
        } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) pw.release();
        return true;
    }

    private boolean plTap(float x, float y) {
        if (state == PLPAUSE) {
            if (btnResume.contains(x, y)) state = PLANE;
            else if (btnPRestart.contains(x, y)) startPlane(plLevel);
            else if (btnPMenu.contains(x, y)) state = PLSEL;
            return true;
        }
        if (state == PLSEL) {
            if (btnBack.contains(x, y)) { state = HOME; return true; }
            for (int i = 1; i <= PlaneWorld.LEVELS; i++) if (plBtn[i].contains(x, y)) { if (i <= plUnlocked) startPlane(i); else toast("أكمل مرحلة الطيران " + (i - 1) + " أولاً"); }
            return true;
        }
        if (state == PLEND) {
            if (pw.won && plLevel < PlaneWorld.LEVELS && btnNext.contains(x, y)) startPlane(plLevel + 1);
            else if (btnRetry.contains(x, y)) startPlane(plLevel);
            else if (btnMenu.contains(x, y)) state = PLSEL;
            return true;
        }
        return false;
    }

    private void drawPlaneFox(Canvas c, float x, float y, float vy, float t, boolean flash) {
        float ang = (float) Math.toDegrees(Math.atan2(vy, 260f)) * 0.55f;
        c.save(); c.translate(x, y); c.rotate(ang); c.scale(1.35f, 1.35f);
        p.setStyle(Paint.Style.FILL);
        // tail fin
        p.setColor(cScarf); path.reset(); path.moveTo(-26, -2); path.lineTo(-38, -18); path.lineTo(-30, -18); path.lineTo(-16, -4); path.close(); c.drawPath(path, p);
        // wings (far then near)
        p.setColor(lerp(cBody, 0xFF000000, 0.3f)); tmp.set(-18, 2, 8, 9); c.drawRoundRect(tmp, 4, 4, p);
        // fuselage
        p.setColor(cScarf); tmp.set(-30, -6, 24, 10); c.drawRoundRect(tmp, 8, 8, p);
        p.setColor(0xFFFFFFFF); tmp.set(-14, -2, 14, 3); c.drawRoundRect(tmp, 3, 3, p);
        p.setColor(cBelly); path.reset(); path.moveTo(20, -5); path.quadTo(30, 1, 20, 9); path.lineTo(16, 9); path.lineTo(16, -5); path.close(); c.drawPath(path, p);
        // fox head in the cockpit
        p.setColor(cEar); path.reset(); path.moveTo(-4, -12); path.lineTo(-1, -23); path.lineTo(5, -13); path.close(); c.drawPath(path, p);
        path.reset(); path.moveTo(5, -13); path.lineTo(11, -23); path.lineTo(13, -11); path.close(); c.drawPath(path, p);
        p.setColor(cBody); c.drawCircle(6, -8, 10, p);
        p.setColor(cBelly); tmp.set(6, -7, 18, 0); c.drawOval(tmp, p);
        p.setColor(0xFF1E1A24); c.drawCircle(16.5f, -5, 2.2f, p); c.drawCircle(10, -10, 2f, p); p.setColor(0xFFFFFFFF); c.drawCircle(10.6f, -10.7f, 0.8f, p);
        // glass canopy
        p.setColor(0x557DF9FF); tmp.set(-6, -20, 20, 0); c.drawArc(tmp, 180, 180, true, p);
        // near wing
        p.setColor(cBody); path.reset(); path.moveTo(-16, 3); path.lineTo(-24, 20); path.lineTo(-10, 20); path.lineTo(6, 4); path.close(); c.drawPath(path, p);
        // scarf
        float sf = (float) Math.sin(t * 14) * 3; p.setColor(cScarf); path.reset(); path.moveTo(-3, -4); path.quadTo(-18, -8 + sf, -34, -4 + sf * 2); path.lineTo(-33, 1 + sf * 2); path.quadTo(-16, 0 + sf, -2, 2); path.close(); c.drawPath(path, p);
        // propeller
        p.setColor(0xFF444455); c.drawCircle(26, 2, 3, p);
        p.setColor(0x88FFFFFF); tmp.set(24, -15 + (float) Math.sin(t * 50) * 1.5f, 29, 19); c.drawOval(tmp, p);
        if (flash) { p.setColor(0x66FF4D6D); c.drawCircle(0, 0, 36, p); }
        c.restore();
    }

    private void drawMine(Canvas c, PlaneWorld.Mine m, float t) {
        p.setStyle(Paint.Style.FILL);
        c.save(); c.translate(m.x, m.y); c.rotate(t * 25 + m.ph * 20);
        p.setColor(0xFF8A8AA8);
        for (int i = 0; i < 8; i++) { c.save(); c.rotate(i * 45); path.reset(); path.moveTo(m.r - 3, -4); path.lineTo(m.r + 9, 0); path.lineTo(m.r - 3, 4); path.close(); c.drawPath(path, p); c.restore(); }
        p.setColor(0xFF5A5A78); c.drawCircle(0, 0, m.r, p); p.setColor(0xFF2B2B3A); c.drawCircle(0, 0, m.r - 3, p);
        p.setColor(0xFF55556E); c.drawCircle(-m.r * 0.3f, -m.r * 0.3f, m.r * 0.4f, p);
        c.restore();
        float pulse = 0.5f + 0.5f * (float) Math.sin(t * 7 + m.ph * 3);
        p.setColor(0x55FF2A44); c.drawCircle(m.x, m.y, m.r + 12 + 5 * pulse, p);
        p.setColor(pulse > 0.4f ? 0xFFFF2A44 : 0xFF8A1A2A); c.drawCircle(m.x, m.y, 5.5f, p);
    }

    private void drawGate(Canvas c, PlaneWorld.Gate g, int th, float camL, float camR) {
        if (g.x + g.w < camL - 20 || g.x > camR + 20) return;
        float top = g.cy - g.gap / 2, bot = g.cy + g.gap / 2;
        p.setStyle(Paint.Style.FILL);
        p.setColor(MTN[th][1]); c.drawRect(g.x, -60, g.x + g.w, top, p); c.drawRect(g.x, bot, g.x + g.w, PlaneWorld.FLOOR + 30, p);
        p.setColor(MTN[th][2] | 0xFF000000); c.drawRect(g.x + g.w * 0.62f, -60, g.x + g.w, top, p); c.drawRect(g.x + g.w * 0.62f, bot, g.x + g.w, PlaneWorld.FLOOR + 30, p);
        p.setColor(0xFFFFFFFF & (SUN[th] | 0xFF000000)); c.drawRect(g.x - 6, top - 12, g.x + g.w + 6, top, p); c.drawRect(g.x - 6, bot, g.x + g.w + 6, bot + 12, p);
        p.setColor(0xFFFF4D6D); for (int i = 0; i < 4; i++) { float sx = g.x - 6 + i * ((g.w + 12) / 4f); c.drawRect(sx, top - 12, sx + (g.w + 12) / 8f, top, p); c.drawRect(sx, bot, sx + (g.w + 12) / 8f, bot + 12, p); }
    }

    private Shader getFlrShader(int th) {
        if (cachedFlrShader == null || cachedFlrTh != th) {
            cachedFlrShader = new LinearGradient(0, World.FLOOR - 10, 0, 570, FLR[th][0], FLR[th][1], Shader.TileMode.CLAMP);
            cachedFlrTh = th;
        }
        return cachedFlrShader;
    }

    private Shader getSkyShader(int th, float H) {
        if (cachedSkyShader == null || cachedSkyTh != th || Math.abs(cachedSkyH - H) > 1f) {
            cachedSkyShader = new LinearGradient(0, 0, 0, H, SKY[th], new float[]{0, 0.4f, 0.75f, 1f}, Shader.TileMode.CLAMP);
            cachedSkyTh = th; cachedSkyH = H;
        }
        return cachedSkyShader;
    }

    private Shader getModeSkyShader(float H) {
        int[] colors = null;
        if (state == PLANE || state == PLSEL || state == PLEND || state == PLPAUSE) {
            colors = new int[]{0xFF004080, 0xFF0066CC, 0xFF3399FF, 0xFF99CCFF}; // Sunny Sky Airplane
        } else if (state == RUNNER || state == RNSEL || state == RNEND) {
            colors = new int[]{0xFF330033, 0xFF660066, 0xFFFF00FF, 0xFFFFFF00}; // Cyberpunk Neon Arcade
        } else if (mode == 4) {
            colors = new int[]{0xFF10002B, 0xFF240046, 0xFF3C096C, 0xFF7B2CBF}; // Galaxy Nebula
        } else if (mode == 2) {
            colors = new int[]{0xFF006699, 0xFF0099CC, 0xFFFF9900, 0xFFFFCC00}; // Sunrise Morning
        } else if (mode == 3) {
            colors = new int[]{0xFF4D0000, 0xFF800000, 0xFFCC0000, 0xFFFF3333}; // Blood Moon Survival
        } else if (challenge) {
            colors = new int[]{0xFF003300, 0xFF006600, 0xFF00B300, 0xFF66FF33}; // Emerald Forest Challenge
        } else if (mode == M_MAGNET) {
            colors = new int[]{0xFF003311, 0xFF006622, 0xFF00B33C, 0xFF00FF66}; // Electric Lime Magnet
        } else if (mode == M_HYPER) {
            colors = new int[]{0xFF4D1A00, 0xFF993300, 0xFFFF6600, 0xFFFFB84D}; // Blazing Solar Flare
        } else if (mode == M_BUNGEE) {
            colors = new int[]{0xFF001A33, 0xFF004080, 0xFF0080FF, 0xFF66B3FF}; // Electric Cyan Ocean
        } else if (mode == M_BALLOON) {
            colors = new int[]{0xFF4D0033, 0xFF990066, 0xFFFF1493, 0xFFFF66B2}; // Cotton Candy Pink
        } else if (mode == M_HEIST) {
            colors = new int[]{0xFF1A3300, 0xFF4D6600, 0xFFB3CC00, 0xFFFFD700}; // Antique Gold Vault
        } else if (mode == M_BOUNCE) {
            colors = new int[]{0xFF330033, 0xFF730073, 0xFFBF00BF, 0xFFFF00FF}; // Neon Magenta Trampoline
        } else if (mode == M_INV) {
            colors = new int[]{0xFF3D1F00, 0xFF7A3D00, 0xFFB85C00, 0xFFFF8533}; // Industrial Copper
        } else if (mode == M_CHRONO) {
            colors = new int[]{0xFF002B36, 0xFF005E73, 0xFF0099B8, 0xFF00E5FF}; // Matrix Aqua Time
        } else if (mode == M_FOG) {
            colors = new int[]{0xFF111119, 0xFF222233, 0xFF3D3D5C, 0xFF7A7A99}; // Metallic Slate Mist
        } else if (mode == M_LIMIT) {
            colors = new int[]{0xFF33000D, 0xFF73001F, 0xFFB3002D, 0xFFFF1A53}; // Crimson Ruby Steel
        } else if (mode == M_FREEFALL) {
            colors = new int[]{0xFF002233, 0xFF004466, 0xFF0088CC, 0xFF33BBFF}; // Arctic Ice Glacier
        } else if (mode == M_GHOST) {
            colors = new int[]{0xFF1A0033, 0xFF3D0066, 0xFF7A00CC, 0xFFB366FF}; // Spectral Lavender
        } else if (mode == M_SPIRE) {
            colors = new int[]{0xFF401000, 0xFF802000, 0xFFCC3300, 0xFFFF4D00}; // Molten Magma Volcano
        } else if (mode == M_PORTAL) {
            colors = new int[]{0xFF1F0040, 0xFF47008F, 0xFF7A00FF, 0xFFB880FF}; // Quantum Violet Plasma
        } else if (mode == M_BOSSRUSH) {
            colors = new int[]{0xFF260000, 0xFF590000, 0xFFB30000, 0xFFFF1A1A}; // Hellfire Blood Doom
        }

        if (colors != null) {
            return new LinearGradient(0, 0, 0, H, colors, new float[]{0, 0.35f, 0.7f, 1f}, Shader.TileMode.CLAMP);
        }
        return getSkyShader(theme(), H);
    }

    private void drawModeFloor(Canvas c, float viewW, int th) {
        if (mode == M_MAGNET) {
            p.setStyle(Paint.Style.FILL); p.setColor(0xFF001105);
            c.drawRect(camX - 20, World.FLOOR + 6, camX + viewW + 20, 650, p);
            p.setColor(0xFF00FF66); p.setStrokeWidth(2f); p.setStyle(Paint.Style.STROKE);
            for (float x = (float) Math.floor(camX / 40) * 40 - 40; x < camX + viewW + 40; x += 40) {
                c.drawLine(x, World.FLOOR + 6, x, 650, p);
            }
            c.drawLine(camX - 20, World.FLOOR + 6, camX + viewW + 20, World.FLOOR + 6, p);
            p.setStyle(Paint.Style.FILL);
        } else if (mode == M_HYPER) {
            p.setStyle(Paint.Style.FILL);
            p.setShader(new LinearGradient(0, World.FLOOR, 0, 650, new int[]{0xFFFF3300, 0xFFFF9900, 0xFF330000}, new float[]{0f, 0.4f, 1f}, Shader.TileMode.CLAMP));
            c.drawRect(camX - 20, World.FLOOR + 6, camX + viewW + 20, 650, p); p.setShader(null);
            p.setColor(0xFFFFD700);
            for (float x = (float) Math.floor(camX / 50) * 50 - 50; x < camX + viewW + 50; x += 50) {
                float h = 12 + 8 * (float) Math.sin(w.t * 8 + x * 0.2f);
                path.reset(); path.moveTo(x, World.FLOOR + 6); path.lineTo(x + 25, World.FLOOR - h); path.lineTo(x + 50, World.FLOOR + 6); path.close();
                c.drawPath(path, p);
            }
        } else if (mode == M_BUNGEE) {
            p.setStyle(Paint.Style.FILL); p.setColor(0xFF001A33);
            c.drawRect(camX - 20, World.FLOOR + 6, camX + viewW + 20, 650, p);
            p.setColor(0xFF00E5FF); p.setStrokeWidth(2.5f); p.setStyle(Paint.Style.STROKE);
            for (float x = (float) Math.floor(camX / 60) * 60 - 60; x < camX + viewW + 60; x += 60) {
                c.drawRect(x, World.FLOOR + 6, x + 50, 650, p);
            }
            p.setStyle(Paint.Style.FILL);
        } else if (mode == M_BALLOON) {
            p.setStyle(Paint.Style.FILL); p.setColor(0xFF4A0033);
            c.drawRect(camX - 20, World.FLOOR + 20, camX + viewW + 20, 650, p);
            p.setColor(0xFFFF66B2);
            for (float x = (float) Math.floor(camX / 50) * 50 - 50; x < camX + viewW + 50; x += 50) {
                c.drawCircle(x + 25, World.FLOOR + 10, 24 + 4 * (float) Math.sin(w.t * 3 + x), p);
            }
        } else if (mode == M_HEIST) {
            p.setStyle(Paint.Style.FILL); p.setColor(0xFF2B2200);
            c.drawRect(camX - 20, World.FLOOR + 6, camX + viewW + 20, 650, p);
            p.setColor(0xFFFFD700); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2f);
            for (float x = (float) Math.floor(camX / 40) * 40 - 40; x < camX + viewW + 40; x += 40) {
                c.drawRect(x, World.FLOOR + 6, x + 40, World.FLOOR + 36, p);
            }
            p.setStyle(Paint.Style.FILL);
        } else if (mode == M_BOUNCE) {
            p.setStyle(Paint.Style.FILL); p.setColor(0xFF2B002B);
            c.drawRect(camX - 20, World.FLOOR + 6, camX + viewW + 20, 650, p);
            p.setColor(0xFFFF00FF);
            for (float x = (float) Math.floor(camX / 60) * 60 - 60; x < camX + viewW + 60; x += 60) {
                c.drawRect(x + 5, World.FLOOR + 2, x + 55, World.FLOOR + 14, p);
            }
        } else if (mode == M_INV) {
            p.setStyle(Paint.Style.FILL); p.setColor(0xFF3D1F00);
            c.drawRect(camX - 20, World.FLOOR + 6, camX + viewW + 20, 650, p);
            p.setColor(0xFFFF8533); p.setStrokeWidth(3f); p.setStyle(Paint.Style.STROKE);
            for (float x = (float) Math.floor(camX / 50) * 50 - 50; x < camX + viewW + 50; x += 50) {
                c.drawLine(x, World.FLOOR + 6, x + 25, 650, p);
            }
            p.setStyle(Paint.Style.FILL);
        } else if (mode == M_CHRONO) {
            p.setStyle(Paint.Style.FILL); p.setColor(0xFF002B36);
            c.drawRect(camX - 20, World.FLOOR + 6, camX + viewW + 20, 650, p);
            p.setColor(0xFF00E5FF); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2f);
            for (float x = (float) Math.floor(camX / 60) * 60 - 60; x < camX + viewW + 60; x += 60) {
                c.drawCircle(x + 30, World.FLOOR + 16, 14f, p);
            }
            p.setStyle(Paint.Style.FILL);
        } else if (mode == M_FOG) {
            p.setStyle(Paint.Style.FILL); p.setColor(0xFF111119);
            c.drawRect(camX - 20, World.FLOOR + 6, camX + viewW + 20, 650, p);
            p.setColor(0xFF7A7A99);
            for (float x = (float) Math.floor(camX / 50) * 50 - 50; x < camX + viewW + 50; x += 50) {
                c.drawRect(x, World.FLOOR + 6, x + 40, World.FLOOR + 16, p);
            }
        } else if (mode == M_LIMIT) {
            p.setStyle(Paint.Style.FILL); p.setColor(0xFF33000D);
            c.drawRect(camX - 20, World.FLOOR + 6, camX + viewW + 20, 650, p);
            p.setColor(0xFFFF1A53); p.setStrokeWidth(2.5f); p.setStyle(Paint.Style.STROKE);
            for (float x = (float) Math.floor(camX / 50) * 50 - 50; x < camX + viewW + 50; x += 50) {
                c.drawCircle(x + 25, World.FLOOR + 16, 12f, p);
            }
            p.setStyle(Paint.Style.FILL);
        } else if (mode == M_FREEFALL) {
            p.setStyle(Paint.Style.FILL); p.setColor(0xFF002233);
            c.drawRect(camX - 20, World.FLOOR + 6, camX + viewW + 20, 650, p);
            p.setColor(0xFF33BBFF);
            for (float x = (float) Math.floor(camX / 40) * 40 - 40; x < camX + viewW + 40; x += 40) {
                float h = 14 + 6 * (float) Math.sin(x);
                path.reset(); path.moveTo(x, World.FLOOR + 6); path.lineTo(x + 20, World.FLOOR - h); path.lineTo(x + 40, World.FLOOR + 6); path.close();
                c.drawPath(path, p);
            }
        } else if (mode == M_GHOST) {
            p.setStyle(Paint.Style.FILL); p.setColor(0xFF1A0033);
            c.drawRect(camX - 20, World.FLOOR + 6, camX + viewW + 20, 650, p);
            p.setColor(0xFFB366FF); p.setStrokeWidth(2f); p.setStyle(Paint.Style.STROKE);
            for (float x = (float) Math.floor(camX / 60) * 60 - 60; x < camX + viewW + 60; x += 60) {
                c.drawOval(x, World.FLOOR + 2, x + 50, World.FLOOR + 20, p);
            }
            p.setStyle(Paint.Style.FILL);
        } else if (mode == M_PORTAL) {
            p.setStyle(Paint.Style.FILL); p.setColor(0xFF1F0040);
            c.drawRect(camX - 20, World.FLOOR + 6, camX + viewW + 20, 650, p);
            p.setColor(0xFFB880FF); p.setStrokeWidth(2.5f); p.setStyle(Paint.Style.STROKE);
            for (float x = (float) Math.floor(camX / 60) * 60 - 60; x < camX + viewW + 60; x += 60) {
                c.drawCircle(x + 30, World.FLOOR + 12, 16f, p);
            }
            p.setStyle(Paint.Style.FILL);
        } else if (mode == M_SPIRE || mode == M_BOSSRUSH) {
            p.setStyle(Paint.Style.FILL);
            p.setShader(new LinearGradient(0, World.FLOOR, 0, 650, 0xFFFF1A1A, 0xFF330000, Shader.TileMode.CLAMP));
            c.drawRect(camX - 20, World.FLOOR + 6, camX + viewW + 20, 650, p); p.setShader(null);
            p.setColor(0xFFFFE066);
            for (float x = (float) Math.floor(camX / 50) * 50 - 50; x < camX + viewW + 50; x += 50) {
                float h = 10 + 6 * (float) Math.sin(w.t * 6 + x);
                c.drawCircle(x + 25, World.FLOOR + 6, h, p);
            }
        } else if (mode == 4) {
            p.setStyle(Paint.Style.FILL); p.setColor(0xFF241445);
            c.drawRect(camX - 20, World.FLOOR + 6, camX + viewW + 20, 650, p);
            p.setColor(0xFF7B2CBF);
            for (float x = (float) Math.floor(camX / 50) * 50 - 50; x < camX + viewW + 50; x += 50) {
                c.drawCircle(x + 25, World.FLOOR + 10, 14f, p);
            }
        } else if (mode == 2) {
            p.setStyle(Paint.Style.FILL); p.setColor(0xFF006699);
            c.drawRect(camX - 20, World.FLOOR + 6, camX + viewW + 20, 650, p);
            p.setColor(0xFFFFCC00);
            for (float x = (float) Math.floor(camX / 50) * 50 - 50; x < camX + viewW + 50; x += 50) {
                c.drawRect(x, World.FLOOR + 6, x + 45, World.FLOOR + 22, p);
            }
        } else if (mode == 3) {
            p.setStyle(Paint.Style.FILL); p.setColor(0xFF4D0000);
            c.drawRect(camX - 20, World.FLOOR + 6, camX + viewW + 20, 650, p);
            p.setColor(0xFFFF3333);
            for (float x = (float) Math.floor(camX / 50) * 50 - 50; x < camX + viewW + 50; x += 50) {
                c.drawCircle(x + 25, World.FLOOR + 8, 18f, p);
            }
        } else if (challenge) {
            p.setStyle(Paint.Style.FILL); p.setColor(0xFF003300);
            c.drawRect(camX - 20, World.FLOOR + 6, camX + viewW + 20, 650, p);
            p.setColor(0xFF66FF33);
            for (float x = (float) Math.floor(camX / 50) * 50 - 50; x < camX + viewW + 50; x += 50) {
                c.drawRect(x, World.FLOOR + 6, x + 40, World.FLOOR + 20, p);
            }
        } else {
            p.setShader(getFlrShader(th));
            c.drawRect(camX - 20, World.FLOOR + 6, camX + viewW + 20, 650, p); p.setShader(null);
            p.setColor(FLR[th][2]);
            for (float x = (float) Math.floor(camX / 60) * 60 - 60; x < camX + viewW + 60; x += 60) {
                float h = 6 + 4 * (float) Math.sin(w.t * 3 + x * 0.1f);
                c.drawCircle(x + 30, World.FLOOR + 6, 22 + h, p);
            }
            p.setColor(FLR[th][3]);
            for (float x = (float) Math.floor(camX / 60) * 60 - 60; x < camX + viewW + 60; x += 60) {
                float h = 6 + 4 * (float) Math.sin(w.t * 3 + x * 0.1f + 2);
                c.drawCircle(x + 5, World.FLOOR + 10, 16 + h, p);
            }
        }
    }

    private void drawPlaneScene(Canvas c, float W, float H) {
        float u = H / 560f, scale = u; int th = theme();
        c.save();
        if (shake > 0) c.translate((rnd.nextFloat() - 0.5f) * shake, (rnd.nextFloat() - 0.5f) * shake);
        c.scale(scale, scale); c.translate(-camX, 0);
        float viewW = W / scale, camL = camX, camR = camX + viewW;
        p.setStyle(Paint.Style.FILL);
        p.setShader(getFlrShader(th));
        c.drawRect(camL - 20, PlaneWorld.FLOOR + 6, camR + 20, 600, p); p.setShader(null);
        p.setColor(FLR[th][2]);
        for (float x = (float) Math.floor(camL / 60) * 60 - 60; x < camR + 60; x += 60) c.drawCircle(x + 30, PlaneWorld.FLOOR + 6, 22 + 3 * (float) Math.sin(pw.t * 3 + x * 0.1f), p);
        for (PlaneWorld.Zone z : pw.zones) if (z.x1 > camL && z.x0 < camR) {
            float a0 = Math.max(z.x0, camL - 10), a1 = Math.min(z.x1, camR + 10);
            boolean surge = z.mul > 1f;
            p.setColor(surge ? 0x22FF9800 : 0x2290CAF9); c.drawRect(a0, 0, a1, PlaneWorld.FLOOR + 6, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(4); p.setColor(surge ? 0x77FFB74D : 0x77BBDEFB);
            for (float zx = (float) Math.floor(a0 / 90) * 90; zx < a1; zx += 90) {
                if (zx < a0) continue;
                for (int row = 0; row < 5; row++) {
                    float zy = 70 + row * 95 + ((pw.t * (surge ? 260 : 120) * (z.ay >= 0 ? 1 : -1) + zx * 0.7f) % 95 + 95) % 95;
                    if (surge) c.drawLine(zx, zy, zx + 46, zy, p);
                    else { float dir = z.ay >= 0 ? 1 : -1; c.drawLine(zx - 12, zy - 10 * dir, zx, zy, p); c.drawLine(zx + 12, zy - 10 * dir, zx, zy, p); }
                }
            }
            p.setStyle(Paint.Style.FILL);
        }
        for (PlaneWorld.Gate g : pw.gates) drawGate(c, g, th, camL, camR);
        float ex = pw.endX; p.setColor(0xFF7DF9FF); c.drawRect(ex - 5, 0, ex + 5, PlaneWorld.FLOOR + 6, p);
        p.setColor(0x337DF9FF); c.drawRect(ex - 40, 0, ex + 5, PlaneWorld.FLOOR + 6, p);
        for (PlaneWorld.Mine m : pw.mines) if (m.x > camL - 60 && m.x < camR + 60) drawMine(c, m, pw.t);
        for (PlaneWorld.Pick k : pw.picks) if (!k.got && k.x > camL - 40 && k.x < camR + 40) {
            if (k.shield) {
                float pu = 1f + 0.08f * (float) Math.sin(pw.t * 5);
                p.setColor(0x447DF9FF); c.drawCircle(k.x, k.y, 20 * pu, p); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3); p.setColor(0xFF7DF9FF); c.drawCircle(k.x, k.y, 20 * pu, p); p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFFFFFFF); c.drawCircle(k.x - 6, k.y - 7, 3, p);
            } else if (k.magnet) {
                float pu = 1f + 0.08f * (float) Math.sin(pw.t * 6);
                p.setColor(0x44E040FB); c.drawCircle(k.x, k.y, 19 * pu, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3); p.setColor(0xFFE040FB); c.drawCircle(k.x, k.y, 14 * pu, p);
                p.setStyle(Paint.Style.FILL);
                text(c, "🧲", k.x, k.y + 6, 16, 0xFFFFFFFF, Paint.Align.CENTER);
            } else { p.setColor(0x33FFE066); c.drawCircle(k.x, k.y, 20, p); drawStar(c, k.x, k.y, 14 + 2 * (float) Math.sin(pw.t * 6 + k.x), 0xFFFFE066); }
        }
        for (float[] q : trail) { p.setStyle(Paint.Style.FILL); p.setColor(((int) (110 * Math.max(0f, q[2])) << 24) | (pw.boostT > 0 ? 0x7DF9FF : 0xFFFFFF)); c.drawCircle(q[0] - (1f - q[2]) * 40f, q[1], 3 + 8 * (1f - q[2]), p); }
        if (!pw.dead) {
            boolean blink = pw.invuln > 0 && ((int) (pw.t * 14)) % 2 == 0;
            if (!blink) drawPlaneFox(c, pw.px, pw.py, pw.vy, pw.t, pw.invuln > 1.0f);
            if (pw.shield) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3); p.setColor(0xAA7DF9FF); c.drawCircle(pw.px, pw.py, 44, p); p.setStyle(Paint.Style.FILL); p.setColor(0x227DF9FF); c.drawCircle(pw.px, pw.py, 44, p); }
            if (pw.magnetT > 0) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2); p.setColor(0x99E040FB); c.drawCircle(pw.px, pw.py, 54 + 4 * (float) Math.sin(pw.t * 9), p); p.setStyle(Paint.Style.FILL); }
        }
        for (float[] q : parts) { p.setStyle(Paint.Style.FILL); p.setColor(((int) q[5] & 0x00FFFFFF) | ((int) (255 * Math.min(1f, q[4] * 2)) << 24)); c.drawCircle(q[0], q[1], 4, p); }
        c.restore();
        // HUD
        p.setStyle(Paint.Style.FILL); p.setColor(0x66000000); c.drawRoundRect(14 * u, 12 * u, 285 * u, 62 * u, 24 * u, 24 * u, p);
        text(c, "طيران " + plLevel, 30 * u, 46 * u, 22 * u, 0xFFFFFFFF, Paint.Align.LEFT);
        drawStar(c, 192 * u, 38 * u, 11 * u, 0xFFFFE066);
        text(c, pw.starsGot + "/" + pw.starsTotal, 210 * u, 46 * u, 21 * u, 0xFFFFE066, Paint.Align.LEFT);
        float prog = Math.min(1f, Math.max(0f, (pw.px - PlaneWorld.START_X) / (pw.endX - PlaneWorld.START_X)));
        p.setColor(0x55000000); c.drawRoundRect(W - 280 * u, 24 * u, W - 20 * u, 42 * u, 9 * u, 9 * u, p);
        p.setColor(0xFF7DF9FF); c.drawRoundRect(W - 280 * u, 24 * u, W - 280 * u + 260 * u * prog, 42 * u, 9 * u, 9 * u, p);
        for (int i = 0; i < PlaneWorld.MAXHITS; i++) heart(c, W / 2 - 44 * u + i * 44 * u, 30 * u, 15 * u, i < PlaneWorld.MAXHITS - pw.hits ? 0xFFFF4D6D : 0x55FFFFFF);
        if (pw.shield) text(c, "درع", W / 2, 66 * u, 17 * u, 0xFF7DF9FF, Paint.Align.CENTER);
        btnTurbo.set(W - 150 * u, H - 96 * u, W - 20 * u, H - 22 * u);
        if (state == PLANE && pw.started) {
            button(c, btnTurbo, pw.boostCd <= 0 ? "⚡ تيربو" : String.format(Locale.US, "%.1f", pw.boostCd), pw.boostCd <= 0 ? 0xFF00B4D8 : 0x883A3A4A, 20 * u);
        }
        btnPauseHud.set(W - 130 * u, 52 * u, W - 80 * u, 102 * u);
        p.setStyle(Paint.Style.FILL); p.setColor(0x66000000); c.drawRoundRect(btnPauseHud, 14 * u, 14 * u, p);
        p.setColor(0xFFFFFFFF); c.drawRoundRect(btnPauseHud.centerX() - 10 * u, btnPauseHud.centerY() - 11 * u, btnPauseHud.centerX() - 3 * u, btnPauseHud.centerY() + 11 * u, 2 * u, 2 * u, p); c.drawRoundRect(btnPauseHud.centerX() + 3 * u, btnPauseHud.centerY() - 11 * u, btnPauseHud.centerX() + 10 * u, btnPauseHud.centerY() + 11 * u, 2 * u, 2 * u, p);
        btnMuteHud.set(W - 70 * u, 52 * u, W - 20 * u, 102 * u);
        p.setColor(0x66000000); c.drawRoundRect(btnMuteHud, 14 * u, 14 * u, p);
        text(c, sfx.muted ? "🔇" : "🔊", btnMuteHud.centerX(), btnMuteHud.centerY() + 9 * u, 26 * u, 0xFFFFFFFF, Paint.Align.CENTER);
        if (plBanner > 0 && pw.started) { float al = Math.min(1f, plBanner / 0.6f); int a255 = (int) (255 * al); text(c, "طيران " + plLevel, W / 2, H * 0.40f, 40 * u, (a255 << 24) | 0xFFFFFF, Paint.Align.CENTER); }
        if (!pw.started && state == PLANE) {
            text(c, "اضغط مع الاستمرار لتصعد الطائرة", W / 2, H * 0.19f, 32 * u, 0xFFFFFFFF, Paint.Align.CENTER);
            text(c, "اترك لتهبط. تجنّب الصخور والألغام واجمع النجوم", W / 2, H * 0.19f + 42 * u, 24 * u, 0xFFFFE9B0, Paint.Align.CENTER);
        }
        if (plHitFlash > 0) { float a = Math.min(1f, plHitFlash / 0.7f); p.setStyle(Paint.Style.FILL); p.setShader(new RadialGradient(W / 2, H / 2, W * 0.62f, 0x00FF2A44, ((int) (150 * a) << 24) | 0xFF2A44, Shader.TileMode.CLAMP)); c.drawRect(0, 0, W, H, p); p.setShader(null); }
        if (state == PLEND && endT > 0.5f) drawPlEnd(c, W, H);
        if (state == PLPAUSE) drawPlPause(c, W, H);
        drawToast(c, W, H);
    }

    private void drawPlPause(Canvas c, float W, float H) {
        float u = H / 560f;
        p.setStyle(Paint.Style.FILL); p.setColor(0xAA000000); c.drawRect(0, 0, W, H, p);
        RectF pn = new RectF(W / 2 - 200 * u, H * 0.14f, W / 2 + 200 * u, H * 0.86f);
        p.setColor(0xF02A1B5E); c.drawRoundRect(pn, 34 * u, 34 * u, p);
        text(c, "إيقاف مؤقت", W / 2, pn.top + 64 * u, 38 * u, 0xFF7DF9FF, Paint.Align.CENTER);
        btnResume.set(W / 2 - 150 * u, pn.top + 96 * u, W / 2 + 150 * u, pn.top + 160 * u); button(c, btnResume, "متابعة", 0xFFE8567A, 28 * u);
        btnPRestart.set(W / 2 - 150 * u, pn.top + 178 * u, W / 2 + 150 * u, pn.top + 238 * u); button(c, btnPRestart, "إعادة المرحلة", 0xFF5B6CFF, 24 * u);
        btnPMenu.set(W / 2 - 150 * u, pn.top + 256 * u, W / 2 + 150 * u, pn.top + 316 * u); button(c, btnPMenu, "مراحل الطيران", 0xFF3D2C8D, 24 * u);
    }

    private void drawPlEnd(Canvas c, float W, float H) {
        float u = H / 560f; boolean win = pw.won;
        p.setStyle(Paint.Style.FILL); p.setColor(win ? 0x99000000 : 0xB30A0518); c.drawRect(0, 0, W, H, p);
        RectF panel = new RectF(W / 2 - 250 * u, H * 0.07f, W / 2 + 250 * u, H * 0.95f);
        p.setColor(0xF02A1B5E); c.drawRoundRect(panel, 34 * u, 34 * u, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3 * u); p.setColor(win ? 0x887DF9FF : 0x88FF8A65); c.drawRoundRect(panel, 34 * u, 34 * u, p); p.setStyle(Paint.Style.FILL);
        float y = panel.top + 62 * u;
        text(c, win ? "هبطت بسلام!" : pw.deathReason.equals("mine") ? "انفجرت الطائرة!" : "تحطمت الطائرة!", W / 2, y, 44 * u, win ? 0xFF7DF9FF : 0xFFFF8A65, Paint.Align.CENTER);
        y += 22 * u;
        float prog = Math.min(1f, Math.max(0f, (pw.px - PlaneWorld.START_X) / (pw.endX - PlaneWorld.START_X)));
        if (win) {
            int s = plRating();
            for (int i = 0; i < 3; i++) drawStar(c, W / 2 + (i - 1) * 56 * u, y + 40 * u, 20 * u, i < s ? 0xFFFFE066 : 0x55FFFFFF);
            y += 78 * u;
            text(c, "نجمة للوصول، ونجمة لنصف النجوم، ونجمة بلا اصطدام", W / 2, y, 15 * u, 0xFFFFE9B0, Paint.Align.CENTER); y += 26 * u;
            if (plNew) { text(c, "تقييم جديد!", W / 2, y, 18 * u, 0xFF7DF9FF, Paint.Align.CENTER); y += 26 * u; }
            if (plLevel < PlaneWorld.LEVELS && plLevel + 1 == plUnlocked && plNew) { text(c, "فُتحت مرحلة الطيران " + plUnlocked, W / 2, y, 17 * u, 0xFFFFE9B0, Paint.Align.CENTER); y += 26 * u; }
        } else {
            p.setColor(0x55000000); c.drawRoundRect(W / 2 - 170 * u, y + 10 * u, W / 2 + 170 * u, y + 24 * u, 7 * u, 7 * u, p);
            p.setColor(0xFFFF8A65); c.drawRoundRect(W / 2 - 170 * u, y + 10 * u, W / 2 - 170 * u + 340 * u * prog, y + 24 * u, 7 * u, 7 * u, p);
            text(c, "وصلت إلى " + (int) (prog * 100) + "% من الرحلة", W / 2, y + 52 * u, 19 * u, 0xFFFFFFFF, Paint.Align.CENTER);
            String tip = pw.deathReason.equals("mine") ? "الألغام تتحرك أحياناً. اقرأ مسارها واعبر من الفراغ بينها."
                : pw.deathReason.equals("ground") ? "لا تترك الشاشة طويلاً قرب الأرض. اضغط بخفة لتبقى مرتفعاً."
                : "اضغط واترك بإيقاع قصير لتتحكم بالارتفاع وتمر من وسط فتحة الصخور.";
            y = wrap(c, tip, W / 2, y + 92 * u, 440 * u, 17 * u, 0xFFFFE9B0, 22 * u);
        }
        text(c, "النجوم: " + pw.starsGot + " من " + pw.starsTotal + "     الاصطدامات: " + pw.hits + " من " + PlaneWorld.MAXHITS, W / 2, y + 14 * u, 19 * u, 0xFFFFFFFF, Paint.Align.CENTER);
        float by = y + 46 * u;
        boolean canNext = win && plLevel < PlaneWorld.LEVELS;
        if (canNext) {
            btnRetry.set(W / 2 - 220 * u, by, W / 2 - 15 * u, by + 54 * u); button(c, btnRetry, "إعادة", 0xFF5B6CFF, 22 * u);
            btnNext.set(W / 2 + 15 * u, by, W / 2 + 220 * u, by + 54 * u); button(c, btnNext, "التالية", 0xFFE8567A, 24 * u);
        } else {
            btnNext.setEmpty();
            btnRetry.set(W / 2 - 150 * u, by, W / 2 + 150 * u, by + 54 * u); button(c, btnRetry, win ? "إعادة" : "حاول مرة أخرى", 0xFFE8567A, 24 * u);
        }
        btnRev.setEmpty();
        btnMenu.set(W / 2 - 100 * u, by + 66 * u, W / 2 + 100 * u, by + 112 * u); button(c, btnMenu, "مراحل الطيران", 0xFF3D2C8D, 20 * u);
    }

    private void drawPlSel(Canvas c, float W, float H) {
        float u = H / 560f;
        p.setStyle(Paint.Style.FILL); p.setColor(0x66000000); c.drawRect(0, 0, W, 72 * u, p);
        text(c, "وضع الطائرة", W / 2, 48 * u, 34 * u, 0xFFFFFFFF, Paint.Align.CENTER);
        btnBack.set(W - 130 * u, 14 * u, W - 16 * u, 58 * u); button(c, btnBack, "رجوع", 0xFFE8567A, 20 * u);
        p.setStyle(Paint.Style.FILL); p.setColor(0x55000000); c.drawRoundRect(16 * u, 16 * u, 170 * u, 56 * u, 20 * u, 20 * u, p);
        drawStar(c, 40 * u, 36 * u, 12 * u, 0xFFFFE066); text(c, plTotalStars() + " / " + PlaneWorld.LEVELS * 3, 62 * u, 44 * u, 19 * u, 0xFFFFFFFF, Paint.Align.LEFT);
        text(c, "اضغط للصعود، اترك للهبوط. اعبر الصخور وتجنّب الألغام", W / 2, 100 * u, 19 * u, 0xFFFFE9B0, Paint.Align.CENTER);
        int cols = 5; float gap = 14 * u, bw = Math.min(120 * u, (W * 0.92f - gap * (cols - 1)) / cols), bh = 92 * u;
        float x0 = W / 2 - (cols * bw + (cols - 1) * gap) / 2, y0 = 124 * u;
        for (int i = 1; i <= PlaneWorld.LEVELS; i++) {
            int col = (i - 1) % cols, row = (i - 1) / cols; RectF r = plBtn[i];
            r.set(x0 + col * (bw + gap), y0 + row * (bh + gap), x0 + col * (bw + gap) + bw, y0 + row * (bh + gap) + bh);
            boolean open = i <= plUnlocked;
            p.setStyle(Paint.Style.FILL); p.setColor(open ? (i == plUnlocked ? 0xFFE8567A : 0xFF3D2C8D) : 0xFF2A2A3A); c.drawRoundRect(r, 20 * u, 20 * u, p);
            text(c, open ? String.valueOf(i) : "🔒", r.centerX(), r.top + 44 * u, 30 * u, open ? 0xFFFFFFFF : 0x88FFFFFF, Paint.Align.CENTER);
            for (int s = 0; s < 3; s++) drawStar(c, r.centerX() + (s - 1) * 26 * u, r.bottom - 22 * u, 9 * u, s < plStars[i] ? 0xFFFFE066 : 0x44FFFFFF);
        }
    }

    // ================= Great Expedition (الرحلة الكبرى): run-based mode =================
    public Expedition ex; public int exAscMax, exSel, exLifeCubs, exWins, exBestProg = -1, exBestScore; public float exRunT, exPickT; public boolean exLastWon; public String exUnlockNote = "";
    public RectF hExp = new RectF(), exStart = new RectF(), exAscM = new RectF(), exAscP = new RectF(), exNew = new RectF(), exHomeB = new RectF(), exQuit = new RectF(); public RectF[] exCardR = {new RectF(), new RectF(), new RectF()};
    void exLoad() {
        exAscMax = Math.min(Expedition.MAX_ASC, prefs.getInt("exasc", 0)); exLifeCubs = prefs.getInt("excubs", 0); exWins = prefs.getInt("exwins", 0); exBestProg = prefs.getInt("exbestp", -1); exBestScore = prefs.getInt("exbests", 0);
    }
    public boolean exHasRun() { Expedition e = Expedition.parse(prefs.getString("exrun", "")); return e != null && e.phase != Expedition.PH_OVER; }
    public void exOpen() {
        exLoad();
        Expedition e = Expedition.parse(prefs.getString("exrun", ""));
        if (e != null && e.phase != Expedition.PH_OVER) { ex = e; exRunT = prefs.getFloat("exrunt", 0f); exResume(); return; }
        exSel = Math.min(exSel, exAscMax); state = EXHOME;
    }
    void exResume() { if (ex.phase == Expedition.PH_PLAY) exStartSeg(); else { state = EXPICK; exPickT = 0; } }
    public void exBegin() { ex = new Expedition(new Random().nextInt(1000000), exSel, exLifeCubs); exRunT = 0; exLastWon = false; exUnlockNote = ""; exSave(); if (ex.phase == Expedition.PH_PLAY) exStartSeg(); else { state = EXPICK; exPickT = 0; } }
    /** Test helper: keep the bot attached to the current expedition segment. */
    public void exAutoBot() { if (auto && w != null && state == PLAY && (bot == null || botFor != w)) { bot = new World.Bot(w.botAngle); botFor = w; } }
    private World botFor;
    void exSave() { if (ex != null) prefs.edit().putString("exrun", ex.phase == Expedition.PH_OVER ? "" : ex.serialize()).putFloat("exrunt", exRunT).apply(); }
    void exStartSeg() { challenge = false; mode = 4; exSave(); begin(ex.level()); toast(ex.label()); bannerT = 2.6f; }
    void exAfterWin() {
        if (ex == null) return;
        boolean gotCub = w.cubGot;
        boolean cont = ex.segmentWon(score, gotCub);
        if (gotCub) { exLifeCubs++; prefs.edit().putInt("excubs", exLifeCubs).apply(); }
        if (ex.phase == Expedition.PH_OVER) { exFinish(true); return; }
        if (cont || ex.phase == Expedition.PH_PLAY) { exStartSeg(); return; }
        exSave(); exPickT = 0; state = EXPICK;
    }
    void exAfterDeath() { if (ex != null) { ex.segmentLost(); exSave(); } }
    void exRetry() { if (ex == null) { state = HOME; return; } if (ex.phase == Expedition.PH_OVER) exFinish(false); else exStartSeg(); }
    public void exAbandon() { if (ex == null) { state = HOME; return; } exFinish(false); }
    void exFinish(boolean won) {
        exLastWon = won; exUnlockNote = "";
        SharedPreferences.Editor ed = prefs.edit();
        int prog = ex.progress() + (won ? 1000 : 0); if (prog > exBestProg) { exBestProg = prog; ed.putInt("exbestp", prog); }
        if (ex.score > exBestScore) { exBestScore = ex.score; ed.putInt("exbests", exBestScore); }
        if (won) { exWins++; ed.putInt("exwins", exWins); if (ex.asc >= exAscMax && exAscMax < Expedition.MAX_ASC) { exAscMax++; ed.putInt("exasc", exAscMax); exUnlockNote = "فُتحت الصعوبة " + exAscMax; } }
        int before = Expedition.startPicksFor(exLifeCubs - ex.cubs), now = Expedition.startPicksFor(exLifeCubs);
        if (now > before) exUnlockNote += (exUnlockNote.isEmpty() ? "" : "  •  ") + "تطوير مجاني في بداية كل رحلة";
        ed.remove("exrun").remove("exrunt").apply();
        ex.phase = Expedition.PH_OVER; state = EXOVER; exPickT = 0;
    }
    void exPickTap(float x, float y) {
        if (ex == null) { state = HOME; return; }
        if (btnBack.contains(x, y)) { exSave(); state = HOME; return; }
        for (int i = 0; i < 3; i++) if (exCardR[i].contains(x, y)) {
            if (ex.phase == Expedition.PH_ROUTE && i < 2) { ex.chooseRoute(i); exStartSeg(); return; }
            if (ex.phase == Expedition.PH_UPGRADE && i < ex.nCards) { ex.chooseUpgrade(i); exSave(); if (ex.phase == Expedition.PH_PLAY) exStartSeg(); else exPickT = 0; return; }
        }
    }
    private String exAscName(int a) { return a == 0 ? "عادية" : a == 1 ? "١  مراحل أصعب" : a == 2 ? "٢  مراحل وعرة من البداية" : a == 3 ? "٣  قلبان فقط" : "٤  بلا قلوب مجانية"; }
    private String exTime(float t) { int s = (int) t; return (s / 60) + ":" + (s % 60 < 10 ? "0" : "") + (s % 60); }

    private void exPanel(Canvas c, RectF r, float u, int c1, int c2) {
        p.setStyle(Paint.Style.FILL); p.setColor(0x55000000); c.drawRoundRect(r.left, r.top + 5 * u, r.right, r.bottom + 5 * u, 24 * u, 24 * u, p);
        p.setShader(new LinearGradient(r.left, r.top, r.right, r.bottom, c1, c2, Shader.TileMode.CLAMP)); c.drawRoundRect(r, 24 * u, 24 * u, p); p.setShader(null);
        p.setColor(0x0DFFFFFF); c.drawRoundRect(r.left + 4 * u, r.top + 4 * u, r.right - 4 * u, r.top + r.height() * 0.3f, 20 * u, 20 * u, p);
    }
    private void exHearts(Canvas c, float x, float y, float u, int have, int max, float r) {
        for (int i = 0; i < max; i++) heart(c, x + i * (r * 2.6f), y, r, i < have ? 0xFFFF4D6D : 0x44FFFFFF);
    }
    private void exProgressStrip(Canvas c, float W, float y, float u) {
        float x0 = W * 0.5f - 300 * u; float cw = 112 * u, g = 8 * u;
        for (int r = 0; r < Expedition.REGIONS; r++) {
            float l = x0 + r * (cw + g); boolean done = ex.region > r || ex.won, cur = ex.region == r;
            p.setStyle(Paint.Style.FILL); p.setColor(done ? 0xFF1E9E6A : cur ? 0xFFE8567A : 0x55000000); c.drawRoundRect(l, y, l + cw, y + 26 * u, 13 * u, 13 * u, p);
            text(c, r == Expedition.BOSS_REGION ? "الأخيرة" : String.valueOf(r + 1), l + cw / 2, y + 19 * u, 15 * u, 0xFFFFFFFF, Paint.Align.CENTER);
        }
    }
    void exUpgradeChips(Canvas c, float W, float y, float u) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Expedition.U_N; i++) if (ex.up[i] > 0 && i != Expedition.U_HEART) sb.append(sb.length() == 0 ? "" : "  ·  ").append(Expedition.UN[i]).append(ex.up[i] > 1 ? " ×" + ex.up[i] : "");
        if (sb.length() == 0) sb.append("لا تطويرات بعد");
        p.setTextSize(15 * (y > 0 ? u : u)); wrap(c, sb.toString(), W / 2, y, W * 0.86f, 15 * u, 0xFFB9A9F5, 20 * u);
    }

    private void drawExHome(Canvas c, float W, float H) {
        float u = H / 560f;
        p.setStyle(Paint.Style.FILL); p.setColor(0x66000000); c.drawRect(0, 0, W, 72 * u, p);
        text(c, "الرحلة الكبرى", W / 2, 50 * u, 36 * u, 0xFFFFFFFF, Paint.Align.CENTER);
        btnBack.set(W - 130 * u, 14 * u, W - 16 * u, 58 * u); button(c, btnBack, "رجوع", 0xFFE8567A, 20 * u);
        RectF pn = new RectF(W * 0.08f, 90 * u, W * 0.92f, H - 20 * u); exPanel(c, pn, u, 0xF02A1B5E, 0xF01A1040);
        float y = pn.top + 36 * u;
        text(c, "مغامرة واحدة بقلوب محدودة، من غير نهاية سهلة", W / 2, y, 21 * u, 0xFFFFE9B0, Paint.Align.CENTER); y += 34 * u;
        String[] lines = {"٥ مناطق، وكل منطقة مختلفة: حمم، رياح، تعلق متحرك، مطاردة، ثم تحدٍّ أخير: مطاردة حمم مزدوجة", "قلوبك تدوم للرحلة كلها: خسارتها تعني خسارة الرحلة", "قبل كل مرحلة تختار طريقاً آمناً، أو وعراً بنقاط ×٢ وقلب يرجع إذا فزت", "بعد كل منطقة تختار تطويراً واحداً من ثلاثة", "حوالي ٨ إلى ١٢ دقيقة للرحلة (تقدير)"};
        for (String s : lines) { text(c, s, W / 2, y, 16.5f * u, 0xFFFFFFFF, Paint.Align.CENTER); y += 26 * u; }
        y += 6 * u;
        float cx = W / 2;
        text(c, "الصعوبة", cx, y + 6 * u, 17 * u, 0xFFB9A9F5, Paint.Align.CENTER);
        exAscM.set(cx - 250 * u, y + 14 * u, cx - 190 * u, y + 62 * u); button(c, exAscM, "−", exSel > 0 ? 0xFF5B6CFF : 0xFF3A3A4A, 28 * u);
        exAscP.set(cx + 190 * u, y + 14 * u, cx + 250 * u, y + 62 * u); button(c, exAscP, "+", exSel < exAscMax ? 0xFF5B6CFF : 0xFF3A3A4A, 28 * u);
        text(c, exAscName(exSel), cx, y + 46 * u, 22 * u, 0xFFFFE066, Paint.Align.CENTER);
        y += 82 * u;
        exStart.set(cx - 170 * u, y, cx + 170 * u, y + 62 * u); button(c, exStart, "ابدأ الرحلة", 0xFFE8567A, 28 * u);
        y += 88 * u;
        String rec = (exBestProg >= 0 ? "أفضل تقدم: " + exProgName(exBestProg) + "   •   " : "") + "أفضل نقاط: " + exBestScore + "   •   انتصارات: " + exWins;
        text(c, rec, cx, y, 16 * u, 0xFFFFFFFF, Paint.Align.CENTER);
        int sp = Expedition.startPicksFor(exLifeCubs);
        text(c, "الجراء المنقذة: " + exLifeCubs + (sp > 0 ? "   •   تبدأ بـ " + sp + " تطوير مجاني" : "   •   تطوير مجاني عند ٤ جراء"), cx, y + 24 * u, 15 * u, 0xFFFFB86B, Paint.Align.CENTER);
    }
    private String exProgName(int prog) { if (prog >= 1000) return "فزت بالرحلة"; int r = (prog / 100); return "المنطقة " + (r + 1) + " (" + Expedition.RN[Math.min(4, r)] + ")"; }

    private void drawExPick(Canvas c, float W, float H) {
        float u = H / 560f;
        p.setStyle(Paint.Style.FILL); p.setColor(0x66000000); c.drawRect(0, 0, W, 72 * u, p);
        boolean route = ex.phase == Expedition.PH_ROUTE;
        text(c, route ? "اختر طريقك" : "اختر تطويراً", W / 2, 50 * u, 36 * u, 0xFFFFFFFF, Paint.Align.CENTER);
        btnBack.set(W - 130 * u, 14 * u, W - 16 * u, 58 * u); button(c, btnBack, "حفظ", 0xFF3D2C8D, 20 * u);
        exHearts(c, 40 * u, 38 * u, u, ex.hearts, ex.maxHearts, 12 * u);
        exProgressStrip(c, W, 84 * u, u);
        text(c, "النقاط " + ex.score + (ex.rscore > 0 ? "   (+" + ex.rscore + " آخر مقطع)" : "") + "     الوقت " + exTime(exRunT), W / 2, 142 * u, 17 * u, 0xFFFFE9B0, Paint.Align.CENTER);
        float cw = Math.min(250 * u, W * 0.29f), g = 16 * u, ch = 250 * u, top = 162 * u;
        int n = route ? 2 : ex.nCards; float x0 = W / 2 - (n * cw + (n - 1) * g) / 2;
        float pulse = 0.5f + 0.5f * (float) Math.sin(exPickT * 3f); exPickT += 0.016f;
        for (int i = 0; i < n; i++) {
            RectF r = exCardR[i]; r.set(x0 + i * (cw + g), top, x0 + i * (cw + g) + cw, top + ch);
            if (route) {
                boolean risky = i == 1; int[] lv; int sv = ex.route; ex.route = i; lv = ex.levels(); ex.route = sv;
                exPanel(c, r, u, risky ? 0xFFB5322E : 0xFF1E8A6A, risky ? 0xFF5E1020 : 0xFF0F4D5A);
                text(c, risky ? "طريق وعر" : "طريق آمن", r.centerX(), r.top + 44 * u, 28 * u, 0xFFFFFFFF, Paint.Align.CENTER);
                text(c, risky ? "نقاط ×٢  +  قلب يرجع إذا فزت" : "نقاط عادية", r.centerX(), r.top + 76 * u, 16 * u, 0xFFFFE9B0, Paint.Align.CENTER);
                float yy = r.top + 108 * u;
                for (int k = 0; k < lv.length; k++) { yy = wrap(c, "جزء " + (k + 1) + ": " + (Expedition.feat(lv[k]).isEmpty() ? "مرحلة " + lv[k] : Expedition.feat(lv[k])), r.centerX(), yy, cw - 24 * u, 14.5f * u, 0xFFFFFFFF, 19 * u); }
                text(c, "حوالي " + exStageSec(lv) + " ثانية على الأقل", r.centerX(), r.bottom - 22 * u, 14 * u, 0xFFFFE9B0, Paint.Align.CENTER);
            } else {
                int u0 = ex.cards[i]; exPanel(c, r, u, 0xFF5B3FBF, 0xFF2A1B5E);
                text(c, Expedition.UN[u0], r.centerX(), r.top + 56 * u, 26 * u, 0xFFFFFFFF, Paint.Align.CENTER);
                wrap(c, Expedition.UD[u0], r.centerX(), r.top + 100 * u, cw - 28 * u, 17 * u, 0xFFFFE9B0, 23 * u);
                int have = ex.up[u0], mx = Expedition.UMAX[u0];
                for (int k = 0; k < mx; k++) { p.setStyle(Paint.Style.FILL); p.setColor(k < have ? 0xFFFFE066 : (k == have ? (0x66000000 | ((int) (150 + 100 * pulse) << 16) | ((int) (150 + 100 * pulse) << 8)) : 0x44FFFFFF)); c.drawCircle(r.centerX() + (k - (mx - 1) / 2f) * 26 * u, r.bottom - 38 * u, 8 * u, p); }
                text(c, have == 0 ? "جديد" : "مستوى " + (have + 1), r.centerX(), r.bottom - 14 * u, 14 * u, 0xFFFFFFFF, Paint.Align.CENTER);
            }
        }
        exUpgradeChips(c, W, top + ch + 34 * u, u);
        text(c, ex.label(), W / 2, H - 14 * u, 15 * u, 0xAAFFFFFF, Paint.Align.CENTER);
    }
    private int exStageSec(int[] lv) { int s = 0; for (int l : lv) s += Expedition.botSeconds(l); return s; }

    private void drawExOver(Canvas c, float W, float H) {
        float u = H / 560f;
        p.setStyle(Paint.Style.FILL); p.setColor(0x99000000); c.drawRect(0, 0, W, H, p);
        RectF pn = new RectF(W / 2 - 280 * u, 40 * u, W / 2 + 280 * u, H - 24 * u); exPanel(c, pn, u, 0xF02A1B5E, 0xF01A1040);
        float y = pn.top + 66 * u; float cx = W / 2;
        text(c, exLastWon ? "أكملت التحدي الأخير!" : "انتهت الرحلة", cx, y, 42 * u, exLastWon ? 0xFF7DF9FF : 0xFFFF8A65, Paint.Align.CENTER); y += 46 * u;
        if (ex != null) {
            text(c, "المنطقة " + (ex.region + 1) + ": " + Expedition.RN[Math.min(4, ex.region)] + (exLastWon ? "  (أكملتها)" : ""), cx, y, 21 * u, 0xFFFFE9B0, Paint.Align.CENTER); y += 34 * u;
            text(c, "النقاط: " + ex.score + (ex.score >= exBestScore && ex.score > 0 ? "   (أفضل نتيجة!)" : ""), cx, y, 22 * u, 0xFFFFFFFF, Paint.Align.CENTER); y += 30 * u;
            text(c, "مقاطع أنجزتها: " + ex.segsWon + "     جراء أنقذتها: " + ex.cubs + "     الوقت: " + exTime(exRunT), cx, y, 17 * u, 0xFFFFFFFF, Paint.Align.CENTER); y += 30 * u;
            StringBuilder sb = new StringBuilder(); for (int i = 0; i < Expedition.U_N; i++) if (ex.up[i] > 0 && i != Expedition.U_HEART) sb.append(sb.length() == 0 ? "" : "  ·  ").append(Expedition.UN[i]).append(ex.up[i] > 1 ? " ×" + ex.up[i] : "");
            if (sb.length() > 0) y = wrap(c, "تطويراتك: " + sb, cx, y, 500 * u, 15 * u, 0xFFB9A9F5, 20 * u);
            if (!exUnlockNote.isEmpty()) y = wrap(c, "جديد!  " + exUnlockNote, cx, y + 4 * u, 500 * u, 18 * u, 0xFFFFE066, 24 * u);
        }
        exNew.set(cx - 170 * u, pn.bottom - 150 * u, cx + 170 * u, pn.bottom - 88 * u); button(c, exNew, "رحلة جديدة", 0xFFE8567A, 26 * u);
        exHomeB.set(cx - 170 * u, pn.bottom - 76 * u, cx + 170 * u, pn.bottom - 24 * u); button(c, exHomeB, "الرئيسية", 0xFF3D2C8D, 22 * u);
    }

    private void drawExDeath(Canvas c, float W, float H) {
        float u = H / 560f;
        p.setStyle(Paint.Style.FILL); p.setColor(0xB30A0518); c.drawRect(0, 0, W, H, p);
        RectF pn = new RectF(W / 2 - 240 * u, H * 0.12f, W / 2 + 240 * u, H * 0.9f); exPanel(c, pn, u, 0xF02A1B5E, 0xF01A1040);
        String why = w.deathReason == null ? "" : w.deathReason;
        String title = why.equals("hits") ? "ثلاث ضربات!" : why.equals("hazard") ? "انفجر اللغم!" : why.equals("chase") ? "لحقتك الحمم!" : why.equals("sky") ? "طرت عالياً!" : "سقطت في الحمم!";
        float cx = W / 2, y = pn.top + 62 * u;
        text(c, title, cx, y, 40 * u, 0xFFFF8A65, Paint.Align.CENTER); y += 40 * u;
        boolean over = ex == null || ex.phase == Expedition.PH_OVER;
        text(c, over ? "خسرت آخر قلب" : "خسرت قلباً", cx, y, 22 * u, 0xFFFFE9B0, Paint.Align.CENTER); y += 40 * u;
        if (ex != null) exHearts(c, cx - (ex.maxHearts - 1) * 15.6f * u, y, u, Math.max(0, ex.hearts), ex.maxHearts, 15 * u);
        y += 46 * u;
        if (ex != null) text(c, ex.label(), cx, y, 17 * u, 0xFFFFFFFF, Paint.Align.CENTER);
        btnRetry.set(cx - 170 * u, pn.bottom - 140 * u, cx + 170 * u, pn.bottom - 78 * u); button(c, btnRetry, over ? "ملخص الرحلة" : "حاول مجدداً", 0xFFE8567A, 26 * u);
        btnMenu.set(cx - 170 * u, pn.bottom - 66 * u, cx + 170 * u, pn.bottom - 16 * u); button(c, btnMenu, "إنهاء الرحلة", 0xFF3D2C8D, 20 * u);
    }

    private int lerp(int a, int b, float t) {
        return Color.rgb((int) (Color.red(a) + (Color.red(b) - Color.red(a)) * t), (int) (Color.green(a) + (Color.green(b) - Color.green(a)) * t), (int) (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t));
    }

    private void drawSky(Canvas c, float W, float H) {
        int th = theme();
        p.setShader(getModeSkyShader(H));
        p.setStyle(Paint.Style.FILL); c.drawRect(0, 0, W, H, p); p.setShader(null);
        float cx = camX;
        p.setColor((SUN[th] & 0x00FFFFFF) | 0x55000000); c.drawCircle(W * 0.72f, H * 0.62f, H * 0.28f, p);
        p.setColor(SUN[th]); c.drawCircle(W * 0.72f, H * 0.62f, H * 0.17f, p);
        if (th == 5) { p.setColor(0x33FFFFFF); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3); tmp.set(W * 0.72f - H * 0.3f, H * 0.62f - H * 0.06f, W * 0.72f + H * 0.3f, H * 0.62f + H * 0.06f); c.drawOval(tmp, p); p.setStyle(Paint.Style.FILL); }
        p.setColor(0xCCFFFFFF);
        if (th != 2 && th != 4) for (int i = 0; i < skySX.length; i++) { float sx = ((skySX[i] * W * 2 - cx * 0.05f) % W + W) % W; c.drawCircle(sx, skySY[i] * H, skySR[i], p); }
        if (fx) { p.setColor(th == 2 ? 0x88FFFFFF : 0x22FFFFFF); for (int i = 0; i < clX.length; i++) { float bx = ((clX[i] * W * 2 - cx * 0.18f) % (W + 200) + W + 200) % (W + 200) - 100, by = H * clY[i], sz = clS[i]; tmp.set(bx - sz, by - sz * 0.25f, bx + sz, by + sz * 0.25f); c.drawOval(tmp, p); tmp.set(bx - sz * 0.5f, by - sz * 0.45f, bx + sz * 0.6f, by + sz * 0.1f); c.drawOval(tmp, p); } }
        float[] sp = {0.12f, 0.25f, 0.45f}, base = {0.70f, 0.78f, 0.86f}, amp = {0.18f, 0.16f, 0.12f};
        for (int l = 0; l < 3; l++) {
            path.reset(); path.moveTo(0, H);
            for (float x = 0; x <= W + 20; x += 20) {
                float wx = x + cx * sp[l];
                float y = H * base[l] - amp[l] * H * (0.5f + 0.5f * (float) Math.sin(wx * 0.004f + l * 2) * (float) Math.cos(wx * 0.0013f + l));
                path.lineTo(x, y);
            }
            path.lineTo(W + 20, H); path.close(); p.setColor(MTN[th][l]); c.drawPath(path, p);
        }
    }

    private void drawRunnerSelect(Canvas c, float W, float H) {
        float u = H / 560f;
        header(c, W, H, u, "الركض وإطلاق النار");
        btnBack.set(W - 130 * u, 14 * u, W - 16 * u, 58 * u); button(c, btnBack, "رجوع", 0xFFE8567A, 20 * u);
        text(c, "اقفز فوق الصخور، التقط صناديق الذخيرة، وأطلق النار على المطاردين", W / 2, H * .17f, 17 * u, 0xFFFFE9B0, Paint.Align.CENTER);
        float cell = 82 * u, gap = 14 * u, x0 = W / 2 - (5 * cell + 4 * gap) / 2, y0 = H * .27f;
        for (int i = 1; i <= RunnerWorld.LEVELS; i++) {
            int k = i - 1, col = k % 5, row = k / 5; RectF r = rnBtn[i];
            r.set(x0 + col * (cell + gap), y0 + row * (cell + gap), x0 + col * (cell + gap) + cell, y0 + row * (cell + gap) + cell);
            boolean open = i <= rnUnlocked;
            p.setColor(open ? (i == rnUnlocked ? 0xFFE8567A : 0xFF3D2C8D) : 0x88202030); c.drawRoundRect(r, 18 * u, 18 * u, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2 * u); p.setColor(0x66FFFFFF); c.drawRoundRect(r, 18 * u, 18 * u, p); p.setStyle(Paint.Style.FILL);
            text(c, open ? String.valueOf(i) : "🔒", r.centerX(), r.centerY() + 5 * u, open ? 29 * u : 23 * u, 0xFFFFFFFF, Paint.Align.CENTER);
        }
        text(c, "المفتوح: " + rnUnlocked + " من " + RunnerWorld.LEVELS, W / 2, H * .91f, 18 * u, 0xFFFFFFFF, Paint.Align.CENTER);
    }

    private void drawRunner(Canvas c, float W, float H) {
        if (rw == null) return;
        float scale = H / 560f, viewW = W / scale;
        c.save();
        if (shake > 0) c.translate((rnd.nextFloat() - 0.5f) * shake, (rnd.nextFloat() - 0.5f) * shake);
        c.scale(scale, scale); c.translate(-camX, 0);
        // solid ground and finish gate
        p.setColor(0xFF5B3218); c.drawRect(camX - 20, RunnerWorld.FLOOR_Y + 20, camX + viewW + 20, 580, p);
        p.setColor(0xFFB87333); c.drawRect(camX - 20, RunnerWorld.FLOOR_Y + 15, camX + viewW + 20, RunnerWorld.FLOOR_Y + 28, p);
        for (float x = (float)Math.floor(camX / 60f) * 60f; x < camX + viewW + 60; x += 60) { p.setColor(0x884A2710); c.drawCircle(x, RunnerWorld.FLOOR_Y + 40, 8, p); }
        p.setColor(0xFF7DF9FF); c.drawRect(rw.endX - 4, 130, rw.endX + 4, RunnerWorld.FLOOR_Y + 18, p);
        for (int j = 0; j < 2; j++) for (int i = 0; i < 6; i++) { p.setColor(((i + j) & 1) == 0 ? Color.WHITE : 0xFF242033); c.drawRect(rw.endX + 4 + j * 18, 140 + i * 18, rw.endX + 22 + j * 18, 158 + i * 18, p); }
        for (RunnerWorld.Star s : rw.stars) if (!s.got) drawStar(c, s.x, s.y, 13, 0xFFFFE066);
        for (RunnerWorld.AmmoBox a : rw.ammoBoxes) if (!a.got) {
            p.setColor(a.kind == 1 ? 0xFF8E44AD : a.kind == 2 ? 0xFF00B4D8 : 0xFF2F80ED);
            c.drawRoundRect(a.x - 16, a.y - 15, a.x + 16, a.y + 15, 5, 5, p);
            text(c, a.kind == 1 ? "🔥" : a.kind == 2 ? "🛡" : "⚡", a.x, a.y + 7, 17, Color.WHITE, Paint.Align.CENTER);
        }
        for (RunnerWorld.Obstacle o : rw.obstacles) if (!o.destroyed) {
            float oy = o.flying ? o.y0 + o.amp * (float)Math.sin(o.w * rw.t + o.ph) : o.y;
            if (o.chasing) { p.setColor(0xFF311B52); c.drawCircle(o.x, oy, o.r + 5, p); p.setColor(0xFFFF477E); c.drawCircle(o.x - 7, oy - 4, 3, p); c.drawCircle(o.x + 7, oy - 4, 3, p); }
            else if (o.flying) { p.setColor(0xFF607D8B); c.drawCircle(o.x, oy, o.r, p); p.setColor(0xFFB0BEC5); c.drawRect(o.x - o.r - 11, oy - 3, o.x + o.r + 11, oy + 3, p); }
            else { p.setColor(0xFFD84315); path.reset(); path.moveTo(o.x - o.r, oy + o.r); path.lineTo(o.x, oy - o.r); path.lineTo(o.x + o.r, oy + o.r); path.close(); c.drawPath(path, p); }
        }
        for (RunnerWorld.Bullet b : rw.bullets) if (b.active) { p.setColor(rw.weaponType == 1 ? 0xFF7DF9FF : 0xFFFFF176); c.drawCircle(b.x, b.y, b.r, p); }
        for (float[] q : trail) { p.setColor(((int) (130 * q[2]) << 24) | 0x7DF9FF); c.drawCircle(q[0], q[1], 12 * q[2], p); }
        if (hw == null) hw = World.make(1); hw.rope = null; hw.t = rw.t; hw.vx = rw.vx; hw.vy = rw.vy;
        boolean blink = rw.invuln > 0 && ((int) (rw.t * 14)) % 2 == 0;
        if (!blink) { c.save(); c.translate(rw.px, rw.py); c.scale(rw.dashT > 0 ? 1.4f : 1.25f, rw.dashT > 0 ? 1.05f : 1.25f); drawHero(c, 0, 0, hw); c.restore(); }
        if (rw.shield) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3); p.setColor(0xCC7DF9FF); c.drawCircle(rw.px, rw.py - 6, 36, p); p.setStyle(Paint.Style.FILL); }
        for (float[] q : parts) { p.setColor((int) q[5]); p.setAlpha((int) (255 * Math.min(1, q[4]))); c.drawCircle(q[0], q[1], 4 * Math.min(1, q[4]) + 1, p); p.setAlpha(255); }
        c.restore();
        float u = H / 560f;
        p.setColor(0xAA1A1030); c.drawRoundRect(14*u, 14*u, 290*u, 74*u, 16*u, 16*u, p);
        text(c, "الركض " + rnLevel + " / " + RunnerWorld.LEVELS + "   •   " + rw.score, 28*u, 37*u, 17*u, Color.WHITE, Paint.Align.LEFT);
        text(c, "⚡ " + rw.ammo + "   ★ " + rw.starsGot + "/" + rw.starsTotal + "   ♥ " + (RunnerWorld.MAX_HITS - rw.hits) + (rw.weaponType == 1 ? "   🔥×3" : ""), 28*u, 61*u, 15*u, 0xFFFFE066, Paint.Align.LEFT);
        btnPauseHud.set(W - 58*u, 16*u, W - 16*u, 58*u); button(c, btnPauseHud, "Ⅱ", 0xAA3D2C8D, 22*u);
        btnMuteHud.set(W - 106*u, 16*u, W - 64*u, 58*u); button(c, btnMuteHud, sfx.muted ? "🔇" : "🔊", 0xAA3D2C8D, 15*u);
        btnJump.set(18*u, H - 96*u, W * .35f, H - 18*u);
        btnDash.set(W * .38f, H - 96*u, W * .62f, H - 18*u);
        btnShoot.set(W * .65f, H - 96*u, W - 18*u, H - 18*u);
        button(c, btnJump, "قفز", 0xCC3D2C8D, 25*u);
        button(c, btnDash, rw.dashCd <= 0 ? "اندفاع ⚡" : String.format(Locale.US, "%.1f", rw.dashCd), rw.dashCd <= 0 ? 0xCC00B4D8 : 0x883A3A4A, 22*u);
        button(c, btnShoot, "إطلاق 🔥", 0xCCE8563A, 25*u);
    }

    private void drawRunnerEnd(Canvas c, float W, float H) {
        float u = H / 560f; boolean win = rw != null && rw.won;
        p.setColor(0xAA000000); c.drawRect(0, 0, W, H, p);
        RectF pn = new RectF(W/2-220*u, H*.20f, W/2+220*u, H*.80f); p.setColor(0xF02A1B5E); c.drawRoundRect(pn, 30*u, 30*u, p);
        text(c, win ? "أحسنت!" : "انتهت المحاولة", W/2, pn.top+64*u, 39*u, win ? 0xFF7DF9FF : 0xFFFF8A65, Paint.Align.CENTER);
        String detail = win ? "أنهيت مرحلة الركض " + rnLevel : (rw != null && "chased".equals(rw.deathReason) ? "الوحش لحق بك" : "اصطدمت بالعقبات");
        text(c, detail, W/2, pn.top+110*u, 19*u, 0xFFFFE9B0, Paint.Align.CENTER);
        if (rw != null) text(c, "نجوم: " + rw.starsGot + "/" + rw.starsTotal + "     أعداء هُزموا: " + rw.kills, W/2, pn.top+150*u, 18*u, Color.WHITE, Paint.Align.CENTER);
        btnResume.set(W/2-150*u, pn.bottom-144*u, W/2+150*u, pn.bottom-84*u); button(c, btnResume, win && rnLevel < RunnerWorld.LEVELS ? "المرحلة التالية" : "إعادة المرحلة", 0xFFE8567A, 24*u);
        btnPMenu.set(W/2-150*u, pn.bottom-70*u, W/2+150*u, pn.bottom-18*u); button(c, btnPMenu, "مراحل الركض", 0xFF3D2C8D, 20*u);
    }

    private void drawRunnerPause(Canvas c, float W, float H) {
        float u = H / 560f; p.setColor(0xAA000000); c.drawRect(0, 0, W, H, p);
        RectF pn = new RectF(W/2-190*u, H*.20f, W/2+190*u, H*.80f); p.setColor(0xF02A1B5E); c.drawRoundRect(pn, 30*u, 30*u, p);
        text(c, "إيقاف مؤقت", W/2, pn.top+60*u, 34*u, 0xFF7DF9FF, Paint.Align.CENTER);
        btnResume.set(W/2-135*u, pn.top+94*u, W/2+135*u, pn.top+150*u); button(c, btnResume, "متابعة", 0xFFE8567A, 24*u);
        btnPRestart.set(W/2-135*u, pn.top+168*u, W/2+135*u, pn.top+224*u); button(c, btnPRestart, "إعادة", 0xFF5B6CFF, 22*u);
        btnPMenu.set(W/2-135*u, pn.top+242*u, W/2+135*u, pn.top+298*u); button(c, btnPMenu, "المراحل", 0xFF3D2C8D, 21*u);
    }

    @Override protected void onDraw(Canvas c) {
        float W = getWidth(), H = getHeight();
        float scale = H / 560f;
        drawSky(c, W, H);
        if (state == SPLASH) { drawSplash(c, W, H); return; }
        if (state == HELP) { drawHelp(c, W, H); drawToast(c, W, H); return; }
        if (state == SETTINGS) { drawHome(c, W, H); drawSettings(c, W, H); return; }
        if (state == HOME) { drawHome(c, W, H); drawToast(c, W, H); return; }
        if (state == WORLDS) { drawWorlds(c, W, H); drawToast(c, W, H); return; }
        if (state == MODES) { drawModes(c, W, H); drawToast(c, W, H); return; }
        if (state == SKINS) { drawSkins(c, W, H); drawToast(c, W, H); return; }
        if (state == ACH) { drawAch(c, W, H); drawToast(c, W, H); return; }
        if (state == PERKS) { drawPerks(c, W, H); drawToast(c, W, H); return; }
        if (state == QUESTS) { drawQuests(c, W, H); drawToast(c, W, H); return; }
        if (state == SHOP) { drawShop(c, W, H); drawToast(c, W, H); return; }
        if (state == RNSEL) { drawRunnerSelect(c, W, H); drawToast(c, W, H); return; }
        if (state == RUNNER || state == RNEND || state == RNPAUSE) {
            drawRunner(c, W, H);
            if (state == RNEND && endT > .2f) drawRunnerEnd(c, W, H);
            if (state == RNPAUSE) drawRunnerPause(c, W, H);
            drawToast(c, W, H); return;
        }
        if (state == PLSEL) { drawPlSel(c, W, H); drawToast(c, W, H); return; }
        if (state == EXHOME) { drawExHome(c, W, H); drawToast(c, W, H); return; }
        if (state == EXPICK) { drawExPick(c, W, H); drawToast(c, W, H); return; }
        if (state == EXOVER) { drawExOver(c, W, H); drawToast(c, W, H); return; }
        if (state == PLANE || state == PLEND || state == PLPAUSE) { drawPlaneScene(c, W, H); return; }
        if (state == MENU || w == null) { drawMenu(c, W, H); drawToast(c, W, H); return; }
        if (w != null && w.freefallMode && (state == PLAY || state == PAUSE || state == END)) {
            float camY = Math.max(0f, w.py - 260f);
            float viewW = W / scale;
            float offX = Math.max(0f, (viewW - 540f) * 0.5f);
            c.save();
            if (shake > 0) c.translate((rnd.nextFloat() - 0.5f) * shake, (rnd.nextFloat() - 0.5f) * shake);
            c.scale(scale, scale);
            c.translate(offX, -camY);
            p.setStyle(Paint.Style.FILL); p.setColor(0xFF1E102E);
            c.drawRect(-offX - 40, camY - 100, 60, camY + 700, p);
            c.drawRect(480, camY - 100, viewW + 40, camY + 700, p);
            p.setColor(0xFF2A1B3B);
            for (int i = 0; i < 20; i++) {
                float wy = (float) (Math.floor(camY / 100) * 100) + i * 100;
                c.drawRect(-offX - 40, wy, 75 + 15 * (float) Math.sin(wy), wy + 80, p);
                c.drawRect(465 - 15 * (float) Math.cos(wy), wy, viewW + 40, wy + 80, p);
            }
            p.setColor(0xFF7DF9FF); c.drawRect(60, w.freefallGoalY, 480, w.freefallGoalY + 12, p);
            for (World.Star s : w.stars) if (!s.got) drawStar(c, s.x, s.y, 15f, 0xFFFFE066);
            for (World.Hazard h : w.hazards) {
                p.setColor(0x33FF3B3B); c.drawCircle(h.x, h.y, h.r + 8, p);
                p.setColor(0xFFFF4D4D); c.drawCircle(h.x, h.y, h.r, p);
            }
            if (!w.dead) drawHero(c, w.px, w.py, w);
            for (float[] q : parts) { p.setColor((int) q[5]); p.setAlpha((int) (255 * Math.min(1, q[4]))); c.drawCircle(q[0], q[1], 4 * Math.min(1, q[4]) + 1, p); p.setAlpha(255); }
            c.restore();
            drawHud(c, W, H);
            if (state == END && endT > 0.5f) drawEnd(c, W, H);
            if (state == PAUSE) drawPause(c, W, H);
            drawToast(c, W, H);
            return;
        }
        if (w != null && w.spireMode && (state == PLAY || state == PAUSE || state == END)) {
            float camY = w.py - 280f;
            float viewW = W / scale;
            float offX = Math.max(0f, (viewW - 540f) * 0.5f);
            c.save();
            if (shake > 0) c.translate((rnd.nextFloat() - 0.5f) * shake, (rnd.nextFloat() - 0.5f) * shake);
            c.scale(scale, scale);
            c.translate(offX, -camY);
            p.setStyle(Paint.Style.FILL); p.setColor(0xFF1B1233);
            c.drawRect(-offX - 40, camY - 100, 62, camY + 700, p);
            c.drawRect(478, camY - 100, viewW + 40, camY + 700, p);
            for (World.Hazard h : w.hazards) { p.setColor(0x33FF3B3B); c.drawCircle(h.x, h.y, h.r + 8, p); p.setColor(0xFFFF4D4D); c.drawCircle(h.x, h.y, h.r, p); }
            for (World.Star s : w.stars) if (!s.got) drawStar(c, s.x, s.y, 13f, 0xFFFFE066);
            World.Anchor tgt = (assist && w.rope == null && !w.dead && !w.won) ? w.pickAnchor() : null;
            for (World.Anchor a : w.anchors) {
                boolean active = a == w.rope;
                p.setColor(active ? 0x667DF9FF : 0x337DF9FF); c.drawCircle(a.x, a.y, active ? 26 : 20, p);
                p.setColor(0xFF7DF9FF); c.drawCircle(a.x, a.y, 9, p);
                if (a == tgt) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3); p.setColor(0xFFFFFFFF); c.drawCircle(a.x, a.y, 30 + 3 * (float) Math.sin(w.t * 8), p); p.setStyle(Paint.Style.FILL); }
            }
            if (w.rope != null && !w.dead) drawStyledRope(c, w.rope.x, w.rope.y, w.px, w.py - 4);
            for (float[] q : trail) { p.setColor((((int) (110 * q[2])) << 24) | (cTrail & 0xFFFFFF)); c.drawCircle(q[0], q[1], 9 * q[2], p); }
            if (!w.dead) drawHero(c, w.px, w.py, w);
            p.setStyle(Paint.Style.FILL); p.setColor(0xEEFF5A1F);
            c.drawRect(50, w.spireLavaY, 490, w.spireLavaY + 600, p);
            p.setColor(0xFFFFC857);
            for (float lx = 60; lx < 490; lx += 40) c.drawCircle(lx + 20, w.spireLavaY, 20 + 4 * (float) Math.sin(w.t * 5 + lx), p);
            for (float[] q : parts) { p.setColor((int) q[5]); p.setAlpha((int) (255 * Math.min(1, q[4]))); c.drawCircle(q[0], q[1], 4 * Math.min(1, q[4]) + 1, p); p.setAlpha(255); }
            c.restore();
            drawHud(c, W, H);
            if (state == END && endT > 0.5f) drawEnd(c, W, H);
            if (state == PAUSE) drawPause(c, W, H);
            drawToast(c, W, H);
            return;
        }
        c.save();
        if (shake > 0) c.translate((rnd.nextFloat() - 0.5f) * shake, (rnd.nextFloat() - 0.5f) * shake);
        float z = auto ? 1f : dynZoom;
        c.scale(scale * z, scale * z); c.translate(-camX, (560f / z - 560f) * 0.5f);
        drawWorld(c, W / (scale * z));
        c.restore();
        if (state == PLAY && w.chaseV > 0 && !w.dead) {
            float gap = w.px - w.chaseX(), al = Math.max(0f, Math.min(1f, 1f - gap / 420f));
            if (al > 0f) {
                float pulse = 0.75f + 0.25f * (float) Math.sin(w.t * 10f);
                p.setStyle(Paint.Style.FILL); p.setShader(new LinearGradient(0, 0, W * 0.28f, 0, ((int) (200 * al * pulse) << 24) | 0xFF3A12, 0x00FF3A12, Shader.TileMode.CLAMP));
                c.drawRect(0, 0, W * 0.28f, H, p); p.setShader(null);
                text(c, "الحمم قريبة!", W * 0.14f, H * 0.5f, 22 * (H / 560f), ((int) (255 * al) << 24) | 0xFFFFFF, Paint.Align.CENTER);
            }
        }
        drawHud(c, W, H);
        if (w != null && w.fogMode && state == PLAY) {
            float zf = auto ? 1f : dynZoom;
            float hx = (w.px - camX) * scale * zf;
            float hy = (w.py + (560f / zf - 560f) * 0.5f) * scale * zf;
            int sc = c.saveLayer(0, 0, W, H, null);
            c.drawColor(0xFE05020B);
            p.setShader(new RadialGradient(hx, hy, 155f * scale, 0x00000000, 0xFE05020B, Shader.TileMode.CLAMP));
            p.setXfermode(fogXfer);
            c.drawCircle(hx, hy, 155f * scale, p);
            p.setXfermode(null); p.setShader(null);
            c.restoreToCount(sc);
        }
        if (w != null && w.chronoRush && w.chronoTimer < 5.0f && state == PLAY) {
            float pulse = 0.25f + 0.25f * (float) Math.sin(w.t * 12f);
            p.setStyle(Paint.Style.FILL); p.setColor((int) (255 * pulse) << 24 | 0xFF0000);
            c.drawRect(0, 0, W, H, p);
        }
        if (state == END && endT > 0.5f) { if (mode == 4) drawExDeath(c, W, H); else drawEnd(c, W, H); }
        if (state == PAUSE) drawPause(c, W, H);
        drawToast(c, W, H);
    }

    private void drawStyledRope(Canvas c, float ax, float ay, float px, float py) {
        int ropeIdx = ShopManager.getEquippedRope(prefs);
        int col = ShopManager.ROPE_COLORS[ropeIdx];
        if (ropeIdx == 3) {
            int[] cols = {0xFFFF595E, 0xFFFFCA3A, 0xFF8AC926, 0xFF1982C4, 0xFF6A4C93};
            col = cols[((int) (w.t * 8)) % cols.length];
        }
        if (ropeAttachT > 0) {
            float pr = 1f - ropeAttachT / 0.14f;
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3f); p.setColor(((int) (180 * (1f - pr)) << 24) | (col & 0xFFFFFF));
            c.drawCircle(ax, ay, 14 + pr * 28, p);
        }
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(ropeIdx == 4 ? 5.5f : 4f);
        p.setColor(col);
        if (ropeIdx == 1) {
            path.reset(); path.moveTo(ax, ay);
            for (int i = 1; i < 6; i++) {
                float f = i / 6f;
                float jx = (float) Math.sin(w.t * 45 + i * 2.1) * 5f;
                path.lineTo(ax + (px - ax) * f + jx, ay + (py - ay) * f);
            }
            path.lineTo(px, py); c.drawPath(path, p);
        } else {
            if (ropeIdx >= 2) { p.setColor(0x55FFFFFF & col | 0x44000000); p.setStrokeWidth(9f); c.drawLine(ax, ay, px, py, p); p.setStrokeWidth(4f); p.setColor(col); }
            c.drawLine(ax, ay, px, py, p);
        }
        p.setStyle(Paint.Style.FILL);
    }

    private void drawBoss(Canvas c) {
        if (!w.bossActive || !w.bossCombatOn || w.bossDefeated) return;
        float bx = w.bossX, by = w.bossY;
        float flap = (float) Math.sin(w.t * 9f) * 18f;
        p.setStyle(Paint.Style.FILL);
        p.setColor(w.bossHitFlash > 0 ? 0xFFFFFFFF : 0x55FF3B3B);
        c.drawCircle(bx, by, 54f, p);
        // Wings
        p.setColor(w.bossHitFlash > 0 ? 0xFFFFE066 : 0xFF6A1B4D);
        path.reset(); path.moveTo(bx, by - 10); path.lineTo(bx + 36, by - 46 + flap); path.lineTo(bx + 46, by - 4); path.close(); c.drawPath(path, p);
        path.reset(); path.moveTo(bx, by + 10); path.lineTo(bx + 34, by + 44 - flap); path.lineTo(bx + 44, by + 4); path.close(); c.drawPath(path, p);
        // Core body
        p.setColor(w.bossHitFlash > 0 ? 0xFFFFFFFF : 0xFFC0392B);
        c.drawCircle(bx, by, 30f, p);
        p.setColor(0xFFFFD166);
        path.reset(); path.moveTo(bx - 10, by - 26); path.lineTo(bx - 22, by - 44); path.lineTo(bx + 4, by - 26); path.close(); c.drawPath(path, p);
        path.reset(); path.moveTo(bx - 10, by + 26); path.lineTo(bx - 22, by + 44); path.lineTo(bx + 4, by + 26); path.close(); c.drawPath(path, p);
        // Glowing eyes
        p.setColor(0xFFFFE066); c.drawCircle(bx - 12, by - 9, 5f, p); c.drawCircle(bx - 12, by + 9, 5f, p);
        p.setColor(0xFF1A0510); c.drawCircle(bx - 13, by - 9, 2.2f, p); c.drawCircle(bx - 13, by + 9, 2.2f, p);
        // Boss projectiles & player bolts
        for (World.BossOrb o : w.bossOrbs) {
            p.setColor(0x44FF5722); c.drawCircle(o.x, o.y, o.r + 8, p);
            p.setColor(0xFFFF3D00); c.drawCircle(o.x, o.y, o.r, p);
            p.setColor(0xFFFFE066); c.drawCircle(o.x, o.y, o.r * 0.45f, p);
        }
        for (World.BossBolt b : w.bossBolts) {
            p.setColor(0x557DF9FF); c.drawCircle(b.x, b.y, 14f, p);
            p.setColor(0xFFFFFFFF); c.drawCircle(b.x, b.y, 6f, p);
        }
    }

    private void drawWorld(Canvas c, float viewW) {
        p.setStyle(Paint.Style.FILL);
        int th = theme();
        if (fx) {
            int ec = th == 2 ? 0xAAFFFFFF : th == 1 ? 0x667DF9FF : th == 3 ? 0x88B5FF7A : 0x77FF9F43;
            p.setColor(ec);
            for (float[] q : envParts) c.drawCircle(q[0], q[1], q[4], p);
        }
        if (fx && !w.dead && w.rope == null && (Math.hypot(w.vx, w.vy) > 650f)) {
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(4f);
            p.setColor(0x667DF9FF);
            float speedFactor = Math.min(1f, (float)Math.hypot(w.vx, w.vy) / 1500f);
            for (int i = 0; i < 6; i++) {
                float yy = 60f + i * 70f + (float)Math.sin(w.t * 20f + i) * 15f;
                c.drawLine(camX + 20f, yy, camX + 80f * speedFactor + i * 10f, yy, p);
                c.drawLine(camX + viewW - 80f * speedFactor - i * 10f, yy, camX + viewW - 20f, yy, p);
            }
            p.setStyle(Paint.Style.FILL);
        }
        if (w.invertedGravity) {
            p.setShader(new LinearGradient(0, 0, 0, 45, 0xFFFF5A1F, 0x00FF5A1F, Shader.TileMode.CLAMP));
            c.drawRect(camX - 20, 0, camX + viewW + 20, 45, p); p.setShader(null);
            p.setColor(0xFFFF7A1A);
            for (float x = (float) Math.floor(camX / 60) * 60 - 60; x < camX + viewW + 60; x += 60) {
                float h = 6 + 4 * (float) Math.sin(w.t * 4 + x * 0.1f);
                c.drawCircle(x + 30, 0, 22 + h, p);
            }
        }
        drawModeFloor(c, viewW, th);
        // Rubber Trampoline Pads over floor sections
        for (float rx = (float) Math.floor(camX / 20) * 20 - 40; rx < camX + viewW + 40; rx += 20) {
            if (w.isRubberPad(rx)) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFD500F9);
                c.drawRect(rx, World.FLOOR - 4, rx + 20.5f, World.FLOOR + 14, p);
                p.setColor(0xFF00E5FF);
                c.drawRect(rx, World.FLOOR - 8, rx + 20.5f, World.FLOOR - 3, p);
                float wave = 3 * (float) Math.sin(w.t * 7 + rx * 0.1f);
                p.setColor(0xFFFFD600);
                c.drawCircle(rx + 10, World.FLOOR - 5.5f + wave, 3.5f, p);
            }
        }
        float ex = w.endX;
        p.setColor(0xFF7DF9FF); c.drawRect(ex - 4, 150, ex + 4, World.FLOOR + 6, p);
        for (int i = 0; i < 6; i++) for (int j = 0; j < 2; j++) { p.setColor(((i + j) & 1) == 0 ? 0xFFFFFFFF : 0xFF111111); c.drawRect(ex + 4 + j * 20, 150 + i * 20, ex + 24 + j * 20, 170 + i * 20, p); }
        for (World.Portal pt : w.portals) {
            float pu = 1f + 0.1f * (float) Math.sin(w.t * 6f);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(4);
            p.setColor(0xFF00E5FF); c.drawOval(pt.x1 - pt.r * 0.65f * pu, pt.y1 - pt.r * pu, pt.x1 + pt.r * 0.65f * pu, pt.y1 + pt.r * pu, p);
            p.setColor(0xFFFF9100); c.drawOval(pt.x2 - pt.r * 0.65f * pu, pt.y2 - pt.r * pu, pt.x2 + pt.r * 0.65f * pu, pt.y2 + pt.r * pu, p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x4400E5FF); c.drawCircle(pt.x1, pt.y1, pt.r * 0.7f, p);
            p.setColor(0x44FF9100); c.drawCircle(pt.x2, pt.y2, pt.r * 0.7f, p);
        }
        for (World.Hazard h : w.hazards) {
            if (h.x < camX - 60 || h.x > camX + viewW + 60) continue;
            p.setColor(0x33FF3B3B); c.drawCircle(h.x, h.y, h.r + 10, p);
            p.setColor(0xFF3A0D0D); c.drawCircle(h.x, h.y, h.r, p);
            p.setColor(0xFFFF4D4D);
            path.reset();
            for (int i = 0; i < 12; i++) { double a = i * Math.PI / 6 + w.t * 2; float rr = (i % 2 == 0) ? h.r + 9 : h.r - 2; float qx = h.x + (float) Math.cos(a) * rr, qy = h.y + (float) Math.sin(a) * rr; if (i == 0) path.moveTo(qx, qy); else path.lineTo(qx, qy); }
            path.close(); c.drawPath(path, p);
            p.setColor(0xFF3A0D0D); c.drawCircle(h.x, h.y, h.r - 5, p);
            p.setColor(0xFFFFE9E9); c.drawCircle(h.x - 5, h.y - 3, 3, p); c.drawCircle(h.x + 5, h.y - 3, 3, p);
        }
        for (World.Flyer f : w.flyers) {
            if (f.x < camX - 80 || f.x > camX + viewW + 80) continue;
            drawStorm(c, f);
        }
        if (w.windA != 0 && w.windX1 > camX && w.windX0 < camX + viewW) {
            float x0 = Math.max(w.windX0, camX - 20), x1 = Math.min(w.windX1, camX + viewW + 20); float dir = w.windA > 0 ? 1f : -1f;
            p.setShader(new LinearGradient(0, 40, 0, World.FLOOR - 30, 0x0AB9E6FF, 0x1AB9E6FF, Shader.TileMode.CLAMP)); c.drawRect(x0, 40, x1, World.FLOOR - 30, p); p.setShader(null);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3); p.setColor(0x66DFF4FF);
            for (int i = 0; i < 9; i++) {
                float yy = 80 + i * 44f + 8 * (float) Math.sin(w.t + i); float ph = ((w.t * 160f * dir + i * 97f) % 220f + 220f) % 220f;
                float xs = (dir > 0 ? w.windX0 + ph : w.windX1 - ph);
                for (float xx = xs; xx < w.windX1 && xx > w.windX0; xx += (dir > 0 ? 220f : -220f)) { if (xx < camX - 80 || xx > camX + viewW + 80) continue; c.drawLine(xx, yy, xx + 46 * dir, yy, p); c.drawLine(xx + 46 * dir, yy, xx + 38 * dir, yy - 6, p); c.drawLine(xx + 46 * dir, yy, xx + 38 * dir, yy + 6, p); }
            }
            p.setStyle(Paint.Style.FILL);
        }
        if (w.cub != null && !w.cubGot && w.cub.x > camX - 60 && w.cub.x < camX + viewW + 60) drawCub(c, w.cub.x, w.cub.y);
        for (World.Star s : w.stars) {
            if (s.got || s.x < camX - 40 || s.x > camX + viewW + 40) continue;
            float pulse = 1f + 0.12f * (float) Math.sin(w.t * 6 + s.x);
            p.setColor(0x44FFE066); c.drawCircle(s.x, s.y, 20 * pulse, p);
            if (s.plane) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3f); p.setColor(0xCC7DF9FF); c.drawOval(s.x - 24 * pulse, s.y - 9 * pulse, s.x + 24 * pulse, s.y + 9 * pulse, p); p.setStyle(Paint.Style.FILL); drawStar(c, s.x, s.y, 17 * pulse, 0xFFFFA726); }
            else drawStar(c, s.x, s.y, 13 * pulse, 0xFFFFE066);
        }
        World.Anchor tgt = (assist && w.rope == null && !w.dead && !w.won) ? w.pickAnchor() : null;
        for (World.Anchor a : w.anchors) {
            if (a.broken || a.x < camX - 60 || a.x > camX + viewW + 60) continue;
            boolean active = a == w.rope;
            int ac = a.kind == 2 ? 0xFF3DDC84 : a.kind == 1 ? 0xFFFFB300 : 0xFF7DF9FF;
            p.setColor(active ? ((0x66 << 24) | (ac & 0xFFFFFF)) : ((0x33 << 24) | (ac & 0xFFFFFF))); c.drawCircle(a.x, a.y, active ? 26 : 20, p);
            p.setColor(ac); c.drawCircle(a.x, a.y, 9, p);
            p.setColor(0xFFFFFFFF); c.drawCircle(a.x - 2, a.y - 2, 3.5f, p);
            if (a.kind == 1 && a.grabT > 0) {
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3); p.setColor(0xFFFF4D4D);
                c.drawArc(a.x - 18, a.y - 18, a.x + 18, a.y + 18, -90, 360 * (1f - a.grabT / 0.95f), false, p);
                p.setStyle(Paint.Style.FILL);
            }
            if (a == tgt) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3); p.setColor(0xFFFFFFFF); c.drawCircle(a.x, a.y, 30 + 3 * (float) Math.sin(w.t * 8 + 1), p); p.setStyle(Paint.Style.FILL); }
            if (a.ampX != 0) { p.setColor(0x66FFD27D); p.setStrokeWidth(3); c.drawLine(a.x0 - a.ampX, a.y, a.x0 + a.ampX, a.y, p); c.drawCircle(a.x0 - a.ampX, a.y, 4, p); c.drawCircle(a.x0 + a.ampX, a.y, 4, p); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3); p.setColor(0xFFFFD27D); c.drawCircle(a.x, a.y, 15, p); p.setStyle(Paint.Style.FILL); }
            if (a.amp > 0) { p.setColor(0x557DF9FF); p.setStrokeWidth(2); c.drawLine(a.x, a.y0 - a.amp, a.x, a.y0 + a.amp, p); }
        }
        if (w.chaseV > 0) {
            float cx = w.chaseX();
            p.setShader(new LinearGradient(cx - 260, 0, cx, 0, 0x00FF4A1A, 0xDDFF5A1F, Shader.TileMode.CLAMP));
            c.drawRect(cx - 260, -80, cx, 620, p); p.setShader(null);
            p.setColor(0xFFFFB347);
            for (int i = 0; i < 14; i++) c.drawCircle(cx + 4 * (float) Math.sin(w.t * 6 + i), i * 44f - 40f + 6 * (float) Math.sin(w.t * 5 + i * 2), 16 + 5 * (float) Math.sin(w.t * 7 + i), p);
        }
        int trailIdx = ShopManager.getEquippedTrail(prefs);
        int tCol = trailIdx == 0 ? cTrail : ShopManager.TRAIL_COLORS[trailIdx];
        for (float[] q : trail) {
            if (trailIdx == 2) drawStar(c, q[0], q[1], 8 * q[2], (((int) (180 * q[2])) << 24) | (tCol & 0xFFFFFF));
            else { p.setColor((((int) (120 * q[2])) << 24) | (tCol & 0xFFFFFF)); c.drawCircle(q[0], q[1], (trailIdx == 3 ? 13 : 9) * q[2], p); }
        }
        if (mode == M_GHOST && ghostBest != null && !w.dead) {
            float[] gp = ghostBest.sampleAt(w.t);
            if (gp != null) {
                p.setStyle(Paint.Style.FILL); p.setColor(0x557DF9FF); c.drawCircle(gp[0], gp[1], 18f, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.5f); p.setColor(0xAA7DF9FF); c.drawCircle(gp[0], gp[1], 22f, p);
                p.setStyle(Paint.Style.FILL); text(c, "👻", gp[0], gp[1] + 6, 18, 0xAAFFFFFF, Paint.Align.CENTER);
            }
        }
        if (w.rope != null && !w.dead) {
            drawStyledRope(c, w.rope.x, w.rope.y, w.px, w.py - 4);
        }
        if (w.rope != null && w.pull >= World.PULL_MIN && !w.dead) {
            float pvx = w.vx + 300f * w.pull, pvy = w.vy - 90f * w.pull;
            p.setColor(0x99FFD700);
            for (int i = 1; i <= 6; i++) {
                float dtP = i * 0.07f;
                c.drawCircle(w.px + pvx * dtP, w.py + pvy * dtP + 0.5f * w.grav * dtP * dtP, 5f - i * 0.5f, p);
            }
        }
        if (fx && !w.dead && w.rope == null && w.vx > 450f) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3); p.setColor(0x55FFFFFF); for (int i = 0; i < 4; i++) { float yy = w.py - 30 + i * 20; c.drawLine(w.px - 60 - i * 8, yy, w.px - 120 - i * 14, yy, p); } p.setStyle(Paint.Style.FILL); }
        if (w.shield && !w.dead) { p.setStyle(Paint.Style.FILL); p.setColor(0x337DF9FF); c.drawCircle(w.px, w.py, 34, p); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3f); p.setColor(0xCC7DF9FF); c.drawCircle(w.px, w.py, 34, p); p.setStyle(Paint.Style.FILL); }
        if (w.planeT > 0 && !w.dead) {
            p.setStyle(Paint.Style.FILL); p.setColor(0xFFE8567A);
            path.reset(); path.moveTo(w.px - 46, w.py + 20); path.lineTo(w.px + 44, w.py + 14); path.lineTo(w.px + 58, w.py + 22); path.lineTo(w.px + 40, w.py + 30); path.lineTo(w.px - 40, w.py + 30); path.close(); c.drawPath(path, p);
            p.setColor(0xFFF5E6C8); path.reset(); path.moveTo(w.px - 12, w.py + 20); path.lineTo(w.px + 16, w.py + 20); path.lineTo(w.px - 8, w.py + 52); path.lineTo(w.px - 24, w.py + 52); path.close(); c.drawPath(path, p);
            path.reset(); path.moveTo(w.px - 46, w.py + 20); path.lineTo(w.px - 58, w.py - 2); path.lineTo(w.px - 30, w.py + 20); path.close(); c.drawPath(path, p);
            p.setColor(0xCCFFFFFF); c.drawRect(w.px + 56, w.py + 8 + 16 * (float) Math.sin(w.t * 60), w.px + 59, w.py + 34, p);
        }
        if (w.rope != null && w.pull > 0.05f && !w.dead) {
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(7f); p.setColor(w.pull >= World.PULL_MIN ? 0xFFFFD700 : 0xAA7DF9FF);
            c.drawArc(w.px - 36, w.py - 36, w.px + 36, w.py + 36, -90, 360 * w.pull, false, p);
            p.setStyle(Paint.Style.FILL);
        }
        drawBoss(c);
        if (!w.dead && !(w.invuln > 0 && ((int) (w.t * 16)) % 2 == 0 && w.invuln < World.INVULN - 0.15f)) drawHero(c, w.px, w.py, w);
        else if (!w.dead && w.invuln >= World.INVULN - 0.15f) { p.setStyle(Paint.Style.FILL); p.setColor(0x66FF4040); c.drawCircle(w.px, w.py, 34, p); drawHero(c, w.px, w.py, w); }
        for (float[] q : pops) {
            boolean pos = q.length > 4 && q[4] > 0.5f;
            text(c, (pos ? "+" : "-") + (int) q[3], q[0], q[1], 24f, ((int) (255 * Math.min(1f, q[2] / 0.5f)) << 24) | (pos ? 0x7DF9FF : 0xFF6B6B), Paint.Align.CENTER);
        }
        for (float[] q : parts) { p.setColor((int) q[5]); p.setAlpha((int) (255 * Math.min(1, q[4]))); c.drawCircle(q[0], q[1], 4 * Math.min(1, q[4]) + 1, p); p.setAlpha(255); }
    }

    private void drawCub(Canvas c, float x, float y) {
        float bob = 3f * (float) Math.sin(w.t * 3);
        y += bob;
        p.setStyle(Paint.Style.FILL); p.setColor(0x33FFB86B); c.drawCircle(x, y, 40 + 3 * (float) Math.sin(w.t * 5), p);
        p.setColor(0xFFE98B3A); c.drawCircle(x, y + 3, 15, p);
        path.reset(); path.moveTo(x - 14, y - 6); path.lineTo(x - 11, y - 24); path.lineTo(x - 3, y - 12); path.close(); c.drawPath(path, p);
        path.reset(); path.moveTo(x + 14, y - 6); path.lineTo(x + 11, y - 24); path.lineTo(x + 3, y - 12); path.close(); c.drawPath(path, p);
        p.setColor(0xFFFFF1DC); c.drawCircle(x, y + 8, 8, p);
        p.setColor(0xFF1A1030); c.drawCircle(x - 5, y, 2.5f, p); c.drawCircle(x + 5, y, 2.5f, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3); p.setColor(0xFFF5E6C8);
        c.drawRoundRect(x - 24, y - 28, x + 24, y + 22, 10, 10, p);
        for (int i = -1; i <= 1; i++) c.drawLine(x + i * 12, y - 28, x + i * 12, y + 22, p);
        p.setStyle(Paint.Style.FILL);
    }

    private void drawStar(Canvas c, float x, float y, float r, int color) {
        path.reset();
        for (int i = 0; i < 10; i++) { double a = -Math.PI / 2 + i * Math.PI / 5; float rr = i % 2 == 0 ? r : r * 0.45f; float qx = x + (float) Math.cos(a) * rr, qy = y + (float) Math.sin(a) * rr; if (i == 0) path.moveTo(qx, qy); else path.lineTo(qx, qy); }
        path.close(); p.setColor(color); p.setStyle(Paint.Style.FILL); c.drawPath(path, p);
    }

    private void drawStorm(Canvas c, World.Flyer f) {
        float x = f.x, y = f.y, r = f.r; float pu = 1f + 0.06f * (float) Math.sin(w.t * 5 + f.ph);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x229C8CFF); c.drawCircle(x, y, (r + 14) * pu, p);
        p.setColor(0xFF3B3470); tmp.set(x - r * 1.35f, y - r * 0.55f, x + r * 1.35f, y + r * 0.85f); c.drawOval(tmp, p);
        p.setColor(0xFF4F4690); c.drawCircle(x - r * 0.6f, y - r * 0.3f, r * 0.7f, p); c.drawCircle(x + r * 0.45f, y - r * 0.45f, r * 0.85f, p); c.drawCircle(x + r * 0.1f, y - r * 0.15f, r * 0.8f, p);
        p.setColor(0xFF6A5FC0); c.drawCircle(x + r * 0.35f, y - r * 0.7f, r * 0.38f, p);
        p.setColor(0xFFFFFFFF); c.drawCircle(x - r * 0.28f, y - r * 0.15f, 4f, p); c.drawCircle(x + r * 0.42f, y - r * 0.15f, 4f, p);
        p.setColor(0xFF1A1030); c.drawCircle(x - r * 0.22f, y - r * 0.12f, 2f, p); c.drawCircle(x + r * 0.48f, y - r * 0.12f, 2f, p);
        p.setStrokeWidth(2.5f); p.setStyle(Paint.Style.STROKE); p.setColor(0xFF1A1030); c.drawLine(x - r * 0.5f, y - r * 0.4f, x - r * 0.1f, y - r * 0.28f, p); c.drawLine(x + r * 0.7f, y - r * 0.4f, x + r * 0.3f, y - r * 0.28f, p); p.setStyle(Paint.Style.FILL);
        if (((int) (w.t * 6 + f.ph)) % 3 != 0) { p.setColor(0xFFFFE066); path.reset(); float bx = x + r * 0.05f, by = y + r * 0.35f; path.moveTo(bx, by); path.lineTo(bx - 6, by + 10); path.lineTo(bx - 1, by + 10); path.lineTo(bx - 7, by + 22); path.lineTo(bx + 7, by + 7); path.lineTo(bx + 1, by + 7); path.lineTo(bx + 5, by); path.close(); c.drawPath(path, p); }
    }

    private void drawHero(Canvas c, float x, float y, World w) {
        float ang = (float) Math.toDegrees(Math.atan2(w.vy, Math.max(60f, Math.abs(w.vx)))) * 0.6f;
        boolean att = w.rope != null;
        if (att) ang = (float) Math.toDegrees(Math.atan2(w.rope.x - x, y - w.rope.y)) * 0.8f;
        float sp = (float) Math.sqrt(w.vx * w.vx + w.vy * w.vy), t = w.t;
        boolean hurt = w.invuln > World.INVULN - 0.6f && !heroSad;
        c.save(); c.translate(x, y); c.rotate(heroSad ? 12 : ang);
        if (!att) { float sx = 1f + Math.min(0.22f, sp / 3000f); c.scale(sx, 1f / sx); }
        float fl = Math.min(1f, sp / 700f), wag = (float) Math.sin(t * (att ? 6 : 12));
        p.setStyle(Paint.Style.FILL);
        // tail: bushy, with a cream tip
        float tw = (float) Math.sin(t * 9) * (4 + 6 * fl);
        path.reset(); path.moveTo(-8, 2); path.quadTo(-26, -6 + tw, -44 - fl * 8, 4 + tw * 1.3f); path.quadTo(-38, 22 + tw * 0.5f, -22, 18); path.quadTo(-12, 16, -6, 12); path.close();
        p.setColor(cBody); c.drawPath(path, p);
        p.setColor(cEar); path.reset(); path.moveTo(-14, 8); path.quadTo(-28, 6 + tw * 0.6f, -38 - fl * 8, 8 + tw); path.quadTo(-26, 14, -12, 13); path.close(); c.drawPath(path, p);
        p.setColor(cBelly); path.reset(); path.moveTo(-34 - fl * 8, 3 + tw * 1.2f); path.quadTo(-48 - fl * 8, 5 + tw * 1.3f, -43 - fl * 8, 14 + tw); path.quadTo(-36, 16 + tw * 0.6f, -34 - fl * 8, 3 + tw * 1.2f); path.close(); c.drawPath(path, p);
        // scarf ribbons flutter
        p.setColor(cScarf); float sf = (float) Math.sin(t * 13) * 3;
        path.reset(); path.moveTo(2, -1); path.quadTo(-14, -2 + sf, -26 - fl * 8, -6 + sf * 2); path.lineTo(-24 - fl * 8, 3 + sf * 2); path.quadTo(-12, 4 + sf, 3, 5); path.close(); c.drawPath(path, p);
        // hind legs
        p.setColor(cEar); c.drawRoundRect(-12, 8, -3, 17, 4, 4, p); c.drawRoundRect(-5, 9, 4, 18, 4, 4, p);
        if (!att) { c.drawRoundRect(-17, 9, -9, 14, 3, 3, p); }
        // body
        p.setColor(cBody); tmp.set(-16, -10, 14, 14); c.drawOval(tmp, p);
        p.setColor(cBelly); tmp.set(-6, 2, 14, 15); c.drawOval(tmp, p);
        // front legs: reach to the rope when attached
        p.setColor(cBody); p.setStrokeWidth(5); p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        if (att) { c.drawLine(5, -4, 3, -22 - wag, p); c.drawLine(10, -2, 9, -21 + wag, p); p.setStyle(Paint.Style.FILL); p.setColor(cEar); c.drawCircle(3, -23 - wag, 3.2f, p); c.drawCircle(9, -22 + wag, 3.2f, p); }
        else { c.drawLine(8, 6, 17 + fl * 4, 12 + wag, p); p.setStyle(Paint.Style.FILL); p.setColor(cEar); c.drawCircle(18 + fl * 4, 13 + wag, 3f, p); }
        p.setStyle(Paint.Style.FILL); p.setStrokeCap(Paint.Cap.BUTT);
        // far ear
        p.setColor(cEar); path.reset(); path.moveTo(-3, -13); path.lineTo(-8 - fl * 5, -34); path.lineTo(6, -17); path.close(); c.drawPath(path, p);
        // head
        p.setColor(cBody); c.drawCircle(8, -6, 12.5f, p);
        p.setColor(cBelly); path.reset(); path.moveTo(2, 2); path.lineTo(-2, 6); path.lineTo(7, 5); path.lineTo(12, 7); path.lineTo(15, 3); path.lineTo(10, -1); path.close(); c.drawPath(path, p);
        p.setColor(cBelly); tmp.set(9, -5, 24, 5); c.drawOval(tmp, p);
        p.setColor(0xFF1E1A24); c.drawCircle(22.5f, -2.5f, 2.6f, p);
        // near ear
        float flap = (float) Math.sin(t * 11) * 1.5f * (0.4f + fl);
        p.setColor(cBody); path.reset(); path.moveTo(2, -14); path.lineTo(-2 - fl * 7 + flap, -39); path.lineTo(16, -17); path.close(); c.drawPath(path, p);
        p.setColor(0xFFF4A0A0); path.reset(); path.moveTo(4, -16); path.lineTo(0 - fl * 6 + flap, -33); path.lineTo(12, -18); path.close(); c.drawPath(path, p);
        // scarf knot
        p.setColor(cScarf); c.drawRoundRect(-1, 1, 13, 9, 4, 4, p);
        // eye
        if (heroSad || w.dead) {
            p.setColor(0xFF1E1A24); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.4f); c.drawLine(10, -9, 17, -2, p); c.drawLine(17, -9, 10, -2, p); p.setStyle(Paint.Style.FILL);
        } else if (hurt) {
            p.setColor(0xFF1E1A24); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.6f); c.drawLine(10, -9, 15, -6, p); c.drawLine(15, -6, 10, -3, p); p.setStyle(Paint.Style.FILL);
        } else if ((t % 3.2f) < 0.12f) { p.setColor(0xFF1E1A24); p.setStrokeWidth(2.5f); p.setStyle(Paint.Style.STROKE); c.drawLine(10, -6, 17, -6, p); p.setStyle(Paint.Style.FILL); }
        else { p.setColor(0xFFFFFFFF); tmp.set(10, -11, 18.5f, -1); c.drawOval(tmp, p); p.setColor(0xFF1E1A24); c.drawCircle(15.5f, -6 + (att ? -0.5f : 0.8f), 3.2f, p); p.setColor(0xFFFFFFFF); c.drawCircle(16.6f, -7.4f, 1.1f, p); }
        c.restore();
    }

    private void text(Canvas c, String s, float x, float y, float size, int color, Paint.Align al) {
        p.setStyle(Paint.Style.FILL); p.setTextSize(size); p.setColor(color); p.setTextAlign(al); p.setTypeface(size >= 30f ? tfXB : tfB); c.drawText(s, x, y, p);
    }

    /** Draws wrapped, centred text inside maxW; returns the y after the last line. */
    private float wrap(Canvas c, String s, float cx, float y, float maxW, float size, int color, float lead) {
        p.setTextSize(size); p.setTypeface(tfB);
        String[] words = s.split(" "); StringBuilder line = new StringBuilder(); float yy = y;
        for (String wd : words) {
            String t = line.length() == 0 ? wd : line + " " + wd;
            if (p.measureText(t) > maxW && line.length() > 0) { text(c, line.toString(), cx, yy, size, color, Paint.Align.CENTER); yy += lead; line = new StringBuilder(wd); }
            else { line = new StringBuilder(t); }
        }
        text(c, line.toString(), cx, yy, size, color, Paint.Align.CENTER);
        return yy + lead;
    }

    private void button(Canvas c, RectF r, String s, int color, float size) {
        p.setStyle(Paint.Style.FILL); p.setColor(0x55000000); c.drawRoundRect(r.left, r.top + 5, r.right, r.bottom + 5, 26, 26, p);
        p.setColor(color); c.drawRoundRect(r, 26, 26, p);
        text(c, s, r.centerX(), r.centerY() + size * 0.35f, size, 0xFFFFFFFF, Paint.Align.CENTER);
    }

    private void drawHud(Canvas c, float W, float H) {
        float u = H / 560f;
        p.setStyle(Paint.Style.FILL); p.setColor(0x66000000); c.drawRoundRect(14 * u, 12 * u, 310 * u, 62 * u, 24 * u, 24 * u, p);
        String modeTitle = mode == 4 && ex != null ? ex.shortLabel() : challenge ? "سباق " + chIdx : mode == 2 ? "التحدي اليومي" : mode == 3 ? "الرحلة " + (svN + 1) : mode == 5 ? "الجاذبية المعكوسة" : mode == 6 ? "سباق الزمن" : mode == 7 ? "الرؤية المحدودة" : mode == 8 ? "السحب المحدود" : mode == 9 ? "السقوط الحر" : mode == M_GHOST ? "سباق الشبح 👻" : mode == M_SPIRE ? "التسلق اللانهائي" : mode == M_PORTAL ? "البوابات الفضائية" : mode == M_BOSSRUSH ? "تحدي الزعماء " + (bossRushIdx + 1) + "/8" : mode == M_BOUNCE ? "ارتداد المطاط 🦘" : mode == M_MAGNET ? "المغناطيس 🧲" : mode == M_HYPER ? "السرعة النارية 🔥" : mode == M_BUNGEE ? "الحبل المطاطي 🎢" : mode == M_BALLOON ? "البالون السحري 🎈" : mode == M_HEIST ? "مطاردة الكنز ⏳ (" + (int) Math.max(0, w.heistTimer) + "ث)" : "المرحلة " + level;
        if (w.freefallMode) {
            int depth = (int) Math.min(100, w.py * 100f / Math.max(1f, w.freefallGoalY));
            text(c, "🚀 السقوط " + depth + "%", 28 * u, 46 * u, 19 * u, 0xFF7DF9FF, Paint.Align.LEFT);
        } else if (w.spireMode) {
            int meters = (int) Math.max(0, (400f - w.spireBestY) / 10f);
            text(c, "🌋 ارتفاع: " + meters + "م", 28 * u, 46 * u, 19 * u, 0xFFFFE066, Paint.Align.LEFT);
        } else {
            text(c, modeTitle, 28 * u, 45 * u, (mode >= 2 ? 16.5f : 22) * u, 0xFFFFFFFF, Paint.Align.LEFT);
        }
        drawStar(c, 228 * u, 38 * u, 11 * u, 0xFFFFE066);
        text(c, w.starsGot + "/" + w.stars.size(), 244 * u, 45 * u, 19 * u, 0xFFFFE066, Paint.Align.LEFT);
        float prog = w.freefallMode ? Math.min(1f, Math.max(0f, w.py / Math.max(1f, w.freefallGoalY))) : w.spireMode ? Math.min(1f, Math.max(0f, (400f - w.spireBestY) / 3000f)) : Math.min(1f, Math.max(0f, (w.px - 100) / (w.endX - 100)));
        p.setColor(0x55000000); c.drawRoundRect(W - 280 * u, 24 * u, W - 20 * u, 42 * u, 9 * u, 9 * u, p);
        p.setColor(0xFF7DF9FF); c.drawRoundRect(W - 280 * u, 24 * u, W - 280 * u + 260 * u * prog, 42 * u, 9 * u, 9 * u, p);
        p.setStyle(Paint.Style.FILL); p.setColor(0x66000000); c.drawRoundRect(14 * u, 68 * u, 250 * u, 104 * u, 18 * u, 18 * u, p);
        text(c, "النقاط " + (challenge ? chScore + (state == END ? 0 : score) : score), 28 * u, 94 * u, 20 * u, 0xFFFFFFFF, Paint.Align.LEFT);
        if (w.chronoRush) { p.setStyle(Paint.Style.FILL); p.setColor(0xEE400010); c.drawRoundRect(14 * u, 110 * u, 220 * u, 146 * u, 14 * u, 14 * u, p); text(c, "⏱️ الوقت: " + String.format(Locale.US, "%.1f", Math.max(0f, w.chronoTimer)) + "ث", 117 * u, 134 * u, 15 * u, w.chronoTimer < 5.0f ? 0xFFFF3333 : 0xFF7DF9FF, Paint.Align.CENTER); }
        if (w.limitedPull) { p.setStyle(Paint.Style.FILL); p.setColor(0xEE201000); c.drawRoundRect(14 * u, 110 * u, 220 * u, 146 * u, 14 * u, 14 * u, p); text(c, "🎯 سحبات متبقية: " + w.pullsLeft, 117 * u, 134 * u, 15 * u, w.pullsLeft > 2 ? 0xFFFFD700 : 0xFFFF3333, Paint.Align.CENTER); }
        if (w.bossActive && !w.bossDefeated) {
            float bx = W / 2, by = (w.flyers.isEmpty() && mode != M_BOSSRUSH) ? 20 * u : 62 * u;
            p.setStyle(Paint.Style.FILL); p.setColor(0xEE2A1B5E); c.drawRoundRect(bx - 140 * u, by, bx + 140 * u, by + 26 * u, 12 * u, 12 * u, p);
            p.setColor(0xFFE8567A); c.drawRoundRect(bx - 136 * u, by + 4 * u, bx - 136 * u + 272 * u * Math.max(0f, w.bossHp / w.bossMaxHp), by + 22 * u, 8 * u, 8 * u, p);
            text(c, "👑 زعيم الحمم (" + (int) Math.ceil(w.bossHp) + "/" + (int) w.bossMaxHp + ")", bx, by + 18 * u, 13 * u, 0xFFFFFFFF, Paint.Align.CENTER);
        }
        if (w.freefallMode || w.spireMode) { for (int i = 0; i < World.MAXHITS; i++) heart(c, W / 2 - 44 * u + i * 44 * u, 30 * u, 13 * u, i < (World.MAXHITS - w.hits) ? 0xFFFF4D6D : 0x55FFFFFF); }
        if (mode == M_BOSSRUSH) { for (int i = 0; i < 3; i++) heart(c, W / 2 - 44 * u + i * 44 * u, 30 * u, 13 * u, i < bossRushHearts ? 0xFFFF4D6D : 0x44FFFFFF); }
        if (mode == 4 && ex != null) { p.setStyle(Paint.Style.FILL); p.setColor(0x66000000); c.drawRoundRect(14 * u, 110 * u, 28 * u + ex.maxHearts * 28 * u, 140 * u, 15 * u, 15 * u, p); for (int i = 0; i < ex.maxHearts; i++) heart(c, 34 * u + i * 28 * u, 125 * u, 9 * u, i < ex.hearts ? 0xFFFF4D6D : 0x44FFFFFF); }
        if (mode == 3) for (int i = 0; i < svMax; i++) heart(c, 326 * u + i * 32 * u, 38 * u, 11 * u, i < svLives ? 0xFFFF4D6D : 0x44FFFFFF);
        if (combo > 1 && w.t - lastPick < 2.0f) text(c, "×" + combo, 232 * u, 94 * u, 22 * u, 0xFFFFA45B, Paint.Align.RIGHT);
        if (w.cub != null && mode == 0 && !challenge) { p.setStyle(Paint.Style.FILL); p.setColor(0x66000000); c.drawRoundRect(170 * u, 110 * u, 250 * u, 136 * u, 13 * u, 13 * u, p); text(c, "جرو " + (w.cubGot ? "●" : "○"), 210 * u, 129 * u, 14 * u, w.cubGot ? 0xFFFFB86B : 0xFFFFFFFF, Paint.Align.CENTER); }
        if (perk > 0 && perkOpen(perk) && !challenge && mode != 4) { p.setStyle(Paint.Style.FILL); p.setColor(0x66000000); c.drawRoundRect(14 * u, 110 * u, 160 * u, 136 * u, 13 * u, 13 * u, p); text(c, PKN[perk] + (perk == 3 ? (w.shield ? " ●" : " ○") : perk == 2 ? (w.bounce ? " ●" : " ○") : ""), 87 * u, 129 * u, 14 * u, 0xFF7DF9FF, Paint.Align.CENTER); }
        if (tutStep > 0 && state == PLAY) {
            String tt = tutStep == 1 ? "اضغط مع الاستمرار على الشاشة لتمسك الحبل" : tutStep == 2 ? "رائع! الآن أفلت إصبعك لتطير للأمام" : tutStep == 3 ? "اضغط مجدداً لتمسك نقطة التعليق التالية" : "ممتاز! اجمع النجوم وصل إلى العلم";
            p.setTextSize(21 * u); float tw = p.measureText(tt) + 60 * u; float ty = H * 0.80f;
            p.setStyle(Paint.Style.FILL); p.setColor(0xDD1A1040); c.drawRoundRect(W / 2 - tw / 2, ty - 30 * u, W / 2 + tw / 2, ty + 22 * u, 26 * u, 26 * u, p);
            text(c, tt, W / 2, ty + 5 * u, 21 * u, 0xFFFFE9B0, Paint.Align.CENTER);
            if (tutStep <= 3) { float pr = 0.5f + 0.5f * (float) Math.sin(tutT * 6); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(4 * u); p.setColor(0xCC7DF9FF); c.drawCircle(W / 2, ty - 62 * u, (18 + 8 * pr) * u, p); p.setStyle(Paint.Style.FILL); p.setColor(0xFF7DF9FF); c.drawCircle(W / 2, ty - 62 * u, (tutStep == 2 ? 3 : 9) * u, p); }
        }
        btnPauseHud.set(W - 130 * u, 52 * u, W - 80 * u, 102 * u);
        p.setStyle(Paint.Style.FILL); p.setColor(0x66000000); c.drawRoundRect(btnPauseHud, 14 * u, 14 * u, p);
        p.setColor(0xFFFFFFFF); c.drawRoundRect(btnPauseHud.centerX() - 10 * u, btnPauseHud.centerY() - 11 * u, btnPauseHud.centerX() - 3 * u, btnPauseHud.centerY() + 11 * u, 2 * u, 2 * u, p); c.drawRoundRect(btnPauseHud.centerX() + 3 * u, btnPauseHud.centerY() - 11 * u, btnPauseHud.centerX() + 10 * u, btnPauseHud.centerY() + 11 * u, 2 * u, 2 * u, p);
        float dang = w.spireMode ? Math.max(0f, Math.min(1f, 1f - (w.spireLavaY - w.py) / 220f)) : Math.max(0f, Math.min(1f, (w.py - (World.FLOOR - 110f)) / 90f));
        if (dang > 0 && state == PLAY && !w.freefallMode) { p.setShader(new LinearGradient(0, H * 0.6f, 0, H, 0x00FF2A1A, (int) (110 * dang) << 24 | 0xFF2A1A, Shader.TileMode.CLAMP)); c.drawRect(0, H * 0.6f, W, H, p); p.setShader(null); }
        if (bannerT > 0 && state == PLAY) {
            float al = Math.min(1f, bannerT / 0.6f);
            String ttl = mode == 4 && ex != null ? ex.label() : challenge ? "التحدي: المرحلة " + chIdx : modeTitle;
            p.setAlpha(255); int a255 = (int) (255 * al);
            text(c, WORLD[theme()], W / 2, H * 0.40f, 40 * u, (a255 << 24) | 0xFFFFFF, Paint.Align.CENTER);
            text(c, ttl, W / 2, H * 0.40f + 36 * u, 26 * u, (a255 << 24) | 0xFFE9B0, Paint.Align.CENTER);
        }
        if (!w.flyers.isEmpty()) {
            for (int i = 0; i < World.MAXHITS; i++) heart(c, W / 2 - 44 * u + i * 44 * u, 30 * u, 15 * u, i < World.MAXHITS - w.hits ? 0xFFFF4D6D : 0x55FFFFFF);
        }
        if (hitFlash > 0) { float a = Math.min(1f, hitFlash / 0.7f); p.setStyle(Paint.Style.FILL); p.setShader(new RadialGradient(W / 2, H / 2, W * 0.62f, 0x00FF2A44, ((int) (150 * a) << 24) | 0xFF2A44, Shader.TileMode.CLAMP)); c.drawRect(0, 0, W, H, p); p.setShader(null); }
        btnMuteHud.set(W - 70 * u, 52 * u, W - 20 * u, 102 * u);
        p.setStyle(Paint.Style.FILL); p.setColor(0x66000000); c.drawRoundRect(btnMuteHud, 14 * u, 14 * u, p);
        text(c, sfx.muted ? "🔇" : "🔊", btnMuteHud.centerX(), btnMuteHud.centerY() + 9 * u, 26 * u, 0xFFFFFFFF, Paint.Align.CENTER);
        if (!w.started && state == PLAY && level <= 3 && !challenge && mode == 0) {
            text(c, "اضغط مع الاستمرار للتعلق بالحبل", W / 2, H * 0.19f, 34 * u, 0xFFFFFFFF, Paint.Align.CENTER);
            text(c, "ثم اترك لتطير", W / 2, H * 0.19f + 44 * u, 28 * u, 0xFFFFE9B0, Paint.Align.CENTER);
        }
    }

    private void header(Canvas c, float W, float H, float u, String title) {
        p.setStyle(Paint.Style.FILL); p.setColor(0x66000000); c.drawRect(0, 0, W, 72 * u, p);
        text(c, title, W / 2, 48 * u, 34 * u, 0xFFFFFFFF, Paint.Align.CENTER);
        btnBack.set(W - 130 * u, 14 * u, W - 16 * u, 58 * u); button(c, btnBack, "رجوع", 0xFFE8567A, 20 * u);
        p.setStyle(Paint.Style.FILL); p.setColor(0x55000000); c.drawRoundRect(16 * u, 16 * u, 150 * u, 56 * u, 20 * u, 20 * u, p);
        drawStar(c, 40 * u, 36 * u, 12 * u, 0xFFFFE066); text(c, totalStars() + " / " + MAXLEVEL * 3, 62 * u, 44 * u, 19 * u, 0xFFFFFFFF, Paint.Align.LEFT);
    }

    private void wordmark(Canvas c, float cx, float y, float size, int alpha) {
        float al = alpha / 255f; p.setLetterSpacing(0.10f);
        p.setTypeface(tfXB); p.setTextSize(size); p.setTextAlign(Paint.Align.CENTER);
        // shadow + dark outline
        p.setStyle(Paint.Style.FILL); p.setColor(((int) (120 * al) << 24) | 0x0A0420); c.drawText("FENNEC", cx + size * 0.04f, y + size * 0.07f, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeJoin(Paint.Join.ROUND); p.setStrokeWidth(size * 0.13f); p.setColor((alpha << 24) | 0x2A1B5E); c.drawText("FENNEC", cx, y, p);
        // gradient fill (cream to orange)
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, y - size * 0.72f, 0, y + size * 0.05f, new int[]{(alpha << 24) | 0xFFFFFF, (alpha << 24) | 0xFFE9B0, (alpha << 24) | 0xFFA45B}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        c.drawText("FENNEC", cx, y, p); p.setShader(null);
        // highlight line
        p.setColor(((int) (70 * al) << 24) | 0xFFFFFF); c.save(); c.clipRect(cx - size * 3.2f, y - size * 0.72f, cx + size * 3.2f, y - size * 0.40f); p.setColor(((int) (60 * al) << 24) | 0xFFFFFF); c.drawText("FENNEC", cx, y, p); c.restore();
        // ribbon with SKIES
        float rw = size * 2.5f, rh = size * 0.46f, ry = y + size * 0.2f;
        p.setLetterSpacing(0.45f); p.setTextSize(size * 0.36f);
        p.setColor((alpha << 24) | 0x2A1B5E); c.drawRoundRect(cx - rw / 2 - size * 0.05f, ry - size * 0.03f, cx + rw / 2 + size * 0.05f, ry + rh + size * 0.03f, rh / 2, rh / 2, p);
        p.setShader(new LinearGradient(cx - rw / 2, ry, cx + rw / 2, ry, 0xFFE8567A, 0xFFFF8A5B, Shader.TileMode.CLAMP)); p.setAlpha(alpha);
        c.drawRoundRect(cx - rw / 2, ry, cx + rw / 2, ry + rh, rh / 2, rh / 2, p); p.setShader(null);
        p.setColor((alpha << 24) | 0xFFFFFF); p.setTextAlign(Paint.Align.CENTER); c.drawText("SKIES", cx + size * 0.08f, ry + rh * 0.74f, p);
        drawStar(c, cx - rw / 2 + rh * 0.55f, ry + rh / 2, rh * 0.32f, (alpha << 24) | 0xFFE066); drawStar(c, cx + rw / 2 - rh * 0.55f, ry + rh / 2, rh * 0.32f, (alpha << 24) | 0xFFE066);
        p.setLetterSpacing(0f);
    }

    private void modeCard(Canvas c, RectF r, float u, int c1, int c2, int icon, String title, String sub, boolean locked) {
        p.setStyle(Paint.Style.FILL); p.setColor(0x55000000); c.drawRoundRect(r.left, r.top + 5 * u, r.right, r.bottom + 5 * u, 20 * u, 20 * u, p);
        p.setShader(new LinearGradient(r.left, r.top, r.right, r.bottom, locked ? 0xFF555566 : c1, locked ? 0xFF35354A : c2, Shader.TileMode.CLAMP)); c.drawRoundRect(r, 20 * u, 20 * u, p); p.setShader(null);
        p.setColor(0x22FFFFFF); c.drawRoundRect(r.left + 4 * u, r.top + 4 * u, r.right - 4 * u, r.top + r.height() * 0.40f, 16 * u, 16 * u, p);
        float ix = r.centerX(), iy = r.top + 28 * u;
        p.setColor(0x33000000); c.drawCircle(ix, iy, 18 * u, p);
        if (icon == 0) { p.setColor(0xFFFFFFFF); c.drawRoundRect(ix - 10 * u, iy - 9 * u, ix + 10 * u, iy + 10 * u, 4 * u, 4 * u, p); p.setColor(0xFFE8567A); c.drawRect(ix - 10 * u, iy - 9 * u, ix + 10 * u, iy - 3 * u, p); drawStar(c, ix, iy + 3 * u, 5 * u, 0xFFFFB300); }
        else if (icon == 1) heart(c, ix, iy, 10 * u, 0xFFFF4D6D);
        else { p.setColor(0xFFFFE066); path.reset(); path.moveTo(ix - 10 * u, iy - 9 * u); path.lineTo(ix + 10 * u, iy - 9 * u); path.lineTo(ix + 6 * u, iy + 3 * u); path.lineTo(ix - 6 * u, iy + 3 * u); path.close(); c.drawPath(path, p); c.drawRect(ix - 2 * u, iy + 3 * u, ix + 2 * u, iy + 8 * u, p); c.drawRect(ix - 7 * u, iy + 8 * u, ix + 7 * u, iy + 11 * u, p); }
        if (locked) { p.setColor(0xFFFFFFFF); c.drawRoundRect(ix - 7 * u, iy - 2 * u, ix + 7 * u, iy + 9 * u, 3 * u, 3 * u, p); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.5f * u); c.drawArc(ix - 5 * u, iy - 10 * u, ix + 5 * u, iy + 2 * u, 180, 180, false, p); p.setStyle(Paint.Style.FILL); }
        text(c, title, r.centerX(), r.top + 60 * u, 17.5f * u, 0xFFFFFFFF, Paint.Align.CENTER);
        text(c, sub, r.centerX(), r.top + 79 * u, 12f * u, 0xFFFFF0C8, Paint.Align.CENTER);
    }

    private void heart(Canvas c, float cx, float cy, float r, int color) {
        p.setStyle(Paint.Style.FILL); p.setColor(0x55000000); c.drawCircle(cx, cy, r + 5, p);
        path.reset(); path.moveTo(cx, cy + r * 0.85f);
        path.cubicTo(cx - r * 1.5f, cy - r * 0.1f, cx - r * 0.8f, cy - r * 1.1f, cx, cy - r * 0.35f);
        path.cubicTo(cx + r * 0.8f, cy - r * 1.1f, cx + r * 1.5f, cy - r * 0.1f, cx, cy + r * 0.85f);
        p.setColor(color); c.drawPath(path, p);
    }

    private void drawToast(Canvas c, float W, float H) {
        if (toastT <= 0) return;
        float u = H / 560f; float al = Math.min(1f, toastT / 0.5f);
        p.setTextSize(21 * u); float tw = p.measureText(toastS) + 50 * u;
        p.setStyle(Paint.Style.FILL); p.setColor(((int) (220 * al) << 24) | 0x1A1040); float ty = state == PLAY ? H * 0.86f : H * 0.055f; c.drawRoundRect(W / 2 - tw / 2, ty - 24 * u, W / 2 + tw / 2, ty + 18 * u, 22 * u, 22 * u, p);
        text(c, toastS, W / 2, ty + 6 * u, 21 * u, ((int) (255 * al) << 24) | 0xFFFFFF, Paint.Align.CENTER);
    }

    private void drawSplash(Canvas c, float W, float H) {
        float u = H / 560f; float a = Math.min(1f, splashT / 0.8f);
        // Rich cinematic radial gradient background
        p.setShader(new RadialGradient(W / 2, H * 0.45f, W * 0.75f, 0x667DF9FF, 0xFF0D0826, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, H, p); p.setShader(null);

        // Elegant glowing central container card
        p.setStyle(Paint.Style.FILL); p.setColor(0x221A1040);
        c.drawRoundRect(W / 2 - 270 * u, H * 0.12f, W / 2 + 270 * u, H * 0.44f, 28 * u, 28 * u, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.5f * u); p.setColor(0x557DF9FF);
        c.drawRoundRect(W / 2 - 270 * u, H * 0.12f, W / 2 + 270 * u, H * 0.44f, 28 * u, 28 * u, p); p.setStyle(Paint.Style.FILL);

        // Branding wordmark logo (FENNEC SKIES) - No Arabic game title
        wordmark(c, W / 2, H * 0.22f, 90 * u * (0.95f + 0.05f * (float) Math.sin(splashT * 3)), (int) (255 * a));
        text(c, "مغامرة الثعلب بين النجوم", W / 2, H * 0.35f, 20 * u, ((int) (255 * a) << 24) | 0xFFFFE9B0, Paint.Align.CENTER);

        // Swinging hero character preview in center
        if (hw == null) hw = World.make(1);
        setSkin(skin); hw.rope = null; hw.t = homeT; hw.vx = 300; hw.vy = -60 + 80 * (float) Math.sin(homeT * 3);
        c.save(); c.translate(W / 2, H * 0.63f + 14 * (float) Math.sin(homeT * 3) * u); c.scale(2.3f * u, 2.3f * u); drawHero(c, 0, 0, hw); c.restore();

        // Sleek modern progress bar at the bottom
        float bw = 360 * u;
        p.setStyle(Paint.Style.FILL); p.setColor(0x55000000);
        c.drawRoundRect(W / 2 - bw / 2, H * 0.86f, W / 2 + bw / 2, H * 0.86f + 14 * u, 7 * u, 7 * u, p);
        p.setShader(new LinearGradient(W / 2 - bw / 2, 0, W / 2 + bw / 2, 0, 0xFFFFE066, 0xFFE8567A, Shader.TileMode.CLAMP));
        c.drawRoundRect(W / 2 - bw / 2, H * 0.86f, W / 2 - bw / 2 + bw * Math.min(1f, splashT / 2.2f), H * 0.86f + 14 * u, 7 * u, 7 * u, p);
        p.setShader(null);
    }

    private void drawHome(Canvas c, float W, float H) {
        float u = H / 560f;
        // Background subtle gradient
        p.setShader(new RadialGradient(W / 2, H * 0.3f, W * 0.7f, 0x4424174F, 0xFF0D0826, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, H, p); p.setShader(null);

        // Top Status Bar Chip (stars & levels count)
        float topBarW = 270 * u;
        p.setStyle(Paint.Style.FILL); p.setColor(0x66000000);
        c.drawRoundRect(14 * u, 12 * u, 14 * u + topBarW, 12 * u + 36 * u, 10 * u, 10 * u, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.5f * u); p.setColor(0x44FFE066);
        c.drawRoundRect(14 * u, 12 * u, 14 * u + topBarW, 12 * u + 36 * u, 10 * u, 10 * u, p); p.setStyle(Paint.Style.FILL);
        drawStar(c, 14 * u + 18 * u, 30 * u, 9 * u, 0xFFFFE066);
        text(c, "النجوم: " + totalStars() + " / " + (MAXLEVEL * 3) + "   المراحل: " + doneLevels() + " / " + MAXLEVEL, 14 * u + topBarW / 2 + 8 * u, 35 * u, 13.5f * u, 0xFFFFFFFF, Paint.Align.CENTER);
        text(c, ShopManager.getFoxTitle(totalStars()), 14 * u + topBarW / 2 + 8 * u, 54 * u, 12 * u, 0xFFFFE9B0, Paint.Align.CENTER);

        hSpin.set(14 * u, 54 * u + 8 * u, 14 * u + topBarW, 54 * u + 8 * u + 32 * u);
        boolean canSpin = ShopManager.canSpinLuckyWheel(prefs);
        button(c, hSpin, canSpin ? "عجلة الحظ 🎡 (متاح!)" : "عجلة الحظ 🎡 (تمت)", canSpin ? 0xFFFFD700 : 0xFF555566, 13 * u);

        // Title and Subtitle (Wordmark Logo only, no Arabic game name)
        float cx = W * 0.60f;
        wordmark(c, cx, H * 0.08f, 50 * u, 255);
        text(c, "تأرجح بالحبل، اجمع النجوم، وتجنّب الخطر", cx, H * 0.08f + 66 * u, 14.5f * u, 0xFFFFE9B0, Paint.Align.CENTER);

        // Swinging fox on a rope preview on the left side
        if (hw == null) hw = World.make(1);
        setSkin(skin);
        float cl = cx - 210 * u; float ax = cl / 2, ay = -8 * u, L = Math.min(H * 0.52f, (cl / 2 - 56 * u) / 0.48f); 
        float th = 0.5f * (float) Math.sin(homeT * 1.7f), thd = 0.5f * 1.7f * (float) Math.cos(homeT * 1.7f);
        float fx = ax + L * (float) Math.sin(th), fy = ay + L * (float) Math.cos(th);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(5 * u); p.setColor(0xFFE9D8A6); c.drawLine(ax, ay, fx, fy, p);
        p.setStyle(Paint.Style.FILL); p.setColor(0x55FFFFFF); c.drawCircle(ax, 0, 26 * u, p); p.setColor(0xFF7DF9FF); c.drawCircle(ax, 0, 11 * u, p);
        hw.rope = null; hw.t = homeT; hw.vx = thd * (float) Math.cos(th) * 260f; hw.vy = -thd * (float) Math.sin(th) * 260f;
        c.save(); c.translate(fx, fy); c.scale(2.0f * u, 2.0f * u); drawHero(c, 0, 0, hw); c.restore();

        // Primary Game Mode Action Buttons
        float bw = 400 * u;
        float playY = H * 0.22f;
        hPlay.set(cx - bw / 2, playY, cx + bw / 2, playY + 54 * u);
        button(c, hPlay, unlocked > 1 ? "تابع  (" + Math.min(unlocked, MAXLEVEL) + ")" : "ابدأ اللعب", 0xFFE8567A, 25 * u);

        hPlane.set(cx - bw / 2, playY + 62 * u, cx + bw / 2, playY + 62 * u + 40 * u);
        button(c, hPlane, "وضع الطائرة  ✈", 0xFF1E9E6A, 19 * u);

        hExp.set(cx - bw / 2, playY + 108 * u, cx + bw / 2, playY + 108 * u + 40 * u);
        button(c, hExp, exHasRun() ? "تابع الرحلة الكبرى" : "الرحلة الكبرى  ★  جديد", 0xFF8E44AD, 19 * u);

        // Special Game Modes Grid (Daily, Survival, Race)
        float cw = 126 * u, cg = 10 * u, cy = playY + 154 * u, ch = 90 * u;
        hDaily.set(cx - cw * 1.5f - cg, cy, cx - cw * 0.5f - cg, cy + ch);
        hSurv.set(cx - cw * 0.5f, cy, cx + cw * 0.5f, cy + ch);
        hChal.set(cx + cw * 0.5f + cg, cy, cx + cw * 1.5f + cg, cy + ch);
        boolean dDone = dLast == today();
        modeCard(c, hDaily, u, 0xFF2E86AB, 0xFF1B4F72, 0, "التحدي اليومي", dDone ? "سلسلة " + dStreak + " يوم ✓" : "مرحلة جديدة", false);
        modeCard(c, hSurv, u, 0xFFE8567A, 0xFF8E2250, 1, "الرحلة", unlocked < 5 ? "تفتح عند 5" : svBest > 0 ? "أفضل: " + svBest : "3 قلوب", unlocked < 5);
        modeCard(c, hChal, u, 0xFFD98E04, 0xFF8A4F00, 2, "السباق", unlocked < 10 ? "يفتح عند 10" : chBest > 0 ? "أفضل: " + chBest : "60 مرحلة", unlocked < 10);

        // Feature Navigation Buttons
        float sw = 74 * u, sg = 5 * u, sy = cy + ch + 8 * u, sh = 38 * u; float rx = cx - (5 * sw + 4 * sg) / 2;
        hWorlds.set(rx, sy, rx + sw, sy + sh); button(c, hWorlds, "العوالم", 0xFF5B6CFF, 14 * u);
        hSkins.set(rx + (sw + sg), sy, rx + (sw + sg) + sw, sy + sh); button(c, hSkins, "الأزياء", 0xFF8E44AD, 14 * u);
        hPerk.set(rx + 2 * (sw + sg), sy, rx + 2 * (sw + sg) + sw, sy + sh); button(c, hPerk, "القدرات", 0xFF1E9E6A, 14 * u);
        hModes.set(rx + 3 * (sw + sg), sy, rx + 3 * (sw + sg) + sw, sy + sh); button(c, hModes, "أنماط أخرى", 0xFFFF6B6B, 13 * u);
        hAch.set(rx + 4 * (sw + sg), sy, rx + 4 * (sw + sg) + sw, sy + sh); button(c, hAch, "إنجازات", 0xFFD98E04, 13 * u);

        // Bottom Navigation & Utilities Toolbar
        float qy = H - 56 * u;
        float qbw = Math.min(136 * u, Math.max(95 * u, (cx - bw / 2 - 28 * u) * 0.48f));
        hQuests.set(14 * u, qy, 14 * u + qbw, qy + 38 * u);
        int unc = QuestManager.unclaimedCount(prefs);
        boolean dl = QuestManager.canClaimDailyLogin(prefs);
        button(c, hQuests, (unc > 0 || dl) ? "المهام ★" : "المهام", (unc > 0 || dl) ? 0xFFE8567A : 0xFF2E86AB, 15 * u);

        hShop.set(22 * u + qbw, qy, 22 * u + qbw * 2f, qy + 38 * u);
        button(c, hShop, "المتجر 🪙" + coins, 0xFFD98E04, 14.5f * u);

        hHelp.set(W - 270 * u, qy, W - 146 * u, qy + 38 * u); button(c, hHelp, "كيف تلعب؟", 0xFF3D2C8D, 15 * u);
        hSet.set(W - 138 * u, qy, W - 16 * u, qy + 38 * u); button(c, hSet, "الإعدادات", 0xFF3D2C8D, 15 * u);
    }

    private void drawQuests(Canvas c, float W, float H) {
        float u = H / 560f;
        header(c, W, H, u, "المهام اليومية والمكافآت");
        p.setStyle(Paint.Style.FILL); p.setColor(0x66000000); c.drawRoundRect(160 * u, 16 * u, 300 * u, 56 * u, 20 * u, 20 * u, p);
        text(c, "🪙 " + ShopManager.getCoins(prefs), 230 * u, 43 * u, 19 * u, 0xFFFFE066, Paint.Align.CENTER);
        // 7-Day Daily Login Banner
        RectF db = new RectF(W * 0.06f, 84 * u, W * 0.94f, 158 * u);
        exPanel(c, db, u, 0xEE3A2A8F, 0xEE1F154F);
        int streak = QuestManager.getLoginStreak(prefs);
        boolean canLogin = QuestManager.canClaimDailyLogin(prefs);
        text(c, "مكافأة الدخول اليومي (سلسلة " + streak + " / 7)", db.right - 20 * u, db.top + 30 * u, 19 * u, 0xFFFFE9B0, Paint.Align.RIGHT);
        for (int d = 0; d < 7; d++) {
            float dx = db.right - 56 * u - d * 54 * u;
            boolean got = d < streak;
            p.setColor(got ? 0xFF3DDC84 : (canLogin && d == streak ? 0xFFFFD700 : 0x44FFFFFF));
            c.drawRoundRect(dx - 22 * u, db.top + 40 * u, dx + 22 * u, db.bottom - 8 * u, 8 * u, 8 * u, p);
            text(c, String.valueOf(QuestManager.LOGIN_REWARDS[d]), dx, db.bottom - 14 * u, 12.5f * u, got ? 0xFF0A1020 : 0xFFFFFFFF, Paint.Align.CENTER);
        }
        btnDailyLogin.set(db.left + 16 * u, db.top + 14 * u, db.left + 175 * u, db.bottom - 14 * u);
        button(c, btnDailyLogin, canLogin ? "استلم مكافأة اليوم!" : "تم الاستلام ✓", canLogin ? 0xFFE8567A : 0xFF3A3A4A, 16 * u);
        // 5 Quests
        float qy = 172 * u, qh = 64 * u, qgap = 10 * u;
        for (int i = 0; i < QuestManager.QUEST_COUNT; i++) {
            RectF r = new RectF(W * 0.06f, qy + i * (qh + qgap), W * 0.94f, qy + i * (qh + qgap) + qh);
            boolean done = QuestManager.isQuestCompleted(prefs, i);
            boolean claimed = QuestManager.isQuestClaimed(prefs, i);
            int prog = QuestManager.getProgress(prefs, i), tgt = QuestManager.QUEST_TARGETS[i];
            p.setStyle(Paint.Style.FILL); p.setColor(claimed ? 0xAA1B3B2B : done ? 0xEE2E6B4A : 0xCC24174F); c.drawRoundRect(r, 16 * u, 16 * u, p);
            text(c, QuestManager.QUEST_TITLES[i], r.right - 18 * u, r.top + 24 * u, 18 * u, 0xFFFFFFFF, Paint.Align.RIGHT);
            text(c, QuestManager.QUEST_DESC[i] + " (" + prog + "/" + tgt + ")", r.right - 18 * u, r.top + 48 * u, 14 * u, 0xFFFFE9B0, Paint.Align.RIGHT);
            qClaimBtn[i].set(r.left + 16 * u, r.top + 10 * u, r.left + 175 * u, r.bottom - 10 * u);
            button(c, qClaimBtn[i], claimed ? "مستلمة ✓" : done ? "استلم +" + QuestManager.QUEST_REWARDS[i] + " 🪙" : "+" + QuestManager.QUEST_REWARDS[i] + " 🪙", claimed ? 0xFF3A3A4A : done ? 0xFF1E9E6A : 0xFF3D2C8D, 15 * u);
        }
    }

    private void drawShop(Canvas c, float W, float H) {
        float u = H / 560f;
        header(c, W, H, u, "متجر الفنك");
        p.setStyle(Paint.Style.FILL); p.setColor(0x66000000); c.drawRoundRect(160 * u, 16 * u, 300 * u, 56 * u, 20 * u, 20 * u, p);
        text(c, "🪙 " + ShopManager.getCoins(prefs), 230 * u, 43 * u, 19 * u, 0xFFFFE066, Paint.Align.CENTER);
        text(c, "أنماط الحبل السحري", W / 2, 102 * u, 21 * u, 0xFFFFE9B0, Paint.Align.CENTER);
        int eqR = ShopManager.getEquippedRope(prefs), eqT = ShopManager.getEquippedTrail(prefs);
        float gap = 12 * u, rw = Math.min(165 * u, (W * 0.92f - (ShopManager.ROPE_COUNT - 1) * gap) / ShopManager.ROPE_COUNT);
        float rx0 = W / 2 - (ShopManager.ROPE_COUNT * rw + (ShopManager.ROPE_COUNT - 1) * gap) / 2;
        for (int i = 0; i < ShopManager.ROPE_COUNT; i++) {
            RectF r = shopRopeBtn[i]; r.set(rx0 + i * (rw + gap), 116 * u, rx0 + i * (rw + gap) + rw, 274 * u);
            boolean owned = ShopManager.isRopeOwned(prefs, i), on = eqR == i;
            p.setStyle(Paint.Style.FILL); p.setColor(on ? 0xEE3A2A8F : 0xCC24174F); c.drawRoundRect(r, 18 * u, 18 * u, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3 * u); p.setColor(on ? 0xFF7DF9FF : 0x44FFFFFF); c.drawRoundRect(r, 18 * u, 18 * u, p); p.setStyle(Paint.Style.FILL);
            p.setStrokeWidth(6 * u); p.setStyle(Paint.Style.STROKE); p.setColor(ShopManager.ROPE_COLORS[i]);
            c.drawLine(r.left + 26 * u, r.top + 60 * u, r.right - 26 * u, r.top + 32 * u, p); p.setStyle(Paint.Style.FILL);
            text(c, ShopManager.ROPE_NAMES[i], r.centerX(), r.top + 104 * u, 15 * u, 0xFFFFFFFF, Paint.Align.CENTER);
            text(c, on ? "✓ مفعّل" : owned ? "اضغط للتفعيل" : "🪙 " + ShopManager.ROPE_PRICES[i], r.centerX(), r.bottom - 18 * u, 15 * u, on ? 0xFF7DF9FF : owned ? 0xFFFFE9B0 : 0xFFFFE066, Paint.Align.CENTER);
        }
        text(c, "تأثيرات أثر الطيران", W / 2, 314 * u, 21 * u, 0xFFFFE9B0, Paint.Align.CENTER);
        float tw = Math.min(200 * u, (W * 0.90f - (ShopManager.TRAIL_COUNT - 1) * gap) / ShopManager.TRAIL_COUNT);
        float tx0 = W / 2 - (ShopManager.TRAIL_COUNT * tw + (ShopManager.TRAIL_COUNT - 1) * gap) / 2;
        for (int i = 0; i < ShopManager.TRAIL_COUNT; i++) {
            RectF r = shopTrailBtn[i]; r.set(tx0 + i * (tw + gap), 328 * u, tx0 + i * (tw + gap) + tw, 496 * u);
            boolean owned = ShopManager.isTrailOwned(prefs, i), on = eqT == i;
            p.setStyle(Paint.Style.FILL); p.setColor(on ? 0xEE3A2A8F : 0xCC24174F); c.drawRoundRect(r, 18 * u, 18 * u, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3 * u); p.setColor(on ? 0xFF7DF9FF : 0x44FFFFFF); c.drawRoundRect(r, 18 * u, 18 * u, p); p.setStyle(Paint.Style.FILL);
            p.setColor(ShopManager.TRAIL_COLORS[i]); c.drawCircle(r.centerX(), r.top + 52 * u, 16 * u, p);
            c.drawCircle(r.centerX() - 22 * u, r.top + 56 * u, 10 * u, p);
            c.drawCircle(r.centerX() - 40 * u, r.top + 60 * u, 6 * u, p);
            text(c, ShopManager.TRAIL_NAMES[i], r.centerX(), r.top + 106 * u, 16 * u, 0xFFFFFFFF, Paint.Align.CENTER);
            text(c, on ? "✓ مفعّل" : owned ? "اضغط للتفعيل" : "🪙 " + ShopManager.TRAIL_PRICES[i], r.centerX(), r.bottom - 18 * u, 15 * u, on ? 0xFF7DF9FF : owned ? 0xFFFFE9B0 : 0xFFFFE066, Paint.Align.CENTER);
        }
    }

    private void drawWorlds(Canvas c, float W, float H) {
        float u = H / 560f;
        header(c, W, H, u, "العوالم");
        float gap = 16 * u, cw = Math.min(200 * u, (W * 0.96f - 3 * gap) / 4), ch = 160 * u;
        float x0 = W / 2 - (4 * cw + 3 * gap) / 2, y0 = H * 0.18f;
        for (int i = 0; i < 8; i++) {
            RectF r = wCard[i]; int col = i % 4, row = i / 4;
            r.set(x0 + col * (cw + gap), y0 + row * (ch + gap), x0 + col * (cw + gap) + cw, y0 + row * (ch + gap) + ch);
            boolean open = i * 10 + 1 <= unlocked;
            p.setStyle(Paint.Style.FILL);
            p.setShader(new LinearGradient(r.left, r.top, r.left, r.bottom, SKY[i][open ? 1 : 0] , open ? SKY[i][3] : 0xFF202030, Shader.TileMode.CLAMP)); c.drawRoundRect(r, 24 * u, 24 * u, p); p.setShader(null);
            p.setColor(open ? FLR[i][0] : 0xFF444455); c.drawRoundRect(r.left, r.bottom - 26 * u, r.right, r.bottom, 0, 0, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3 * u); p.setColor(i == page && open ? 0xFFFFE066 : 0x66FFFFFF); c.drawRoundRect(r, 24 * u, 24 * u, p); p.setStyle(Paint.Style.FILL);
            text(c, "العالم " + (i + 1), r.centerX(), r.top + 34 * u, 18 * u, 0xFFFFE9B0, Paint.Align.CENTER);
            text(c, WORLD[i], r.centerX(), r.top + 70 * u, 26 * u, 0xFFFFFFFF, Paint.Align.CENTER);
            int st = 0, dn = 0; for (int k = 1; k <= 10; k++) { st += stars[i * 10 + k]; if (stars[i * 10 + k] > 0) dn++; }
            if (open) {
                p.setColor(0x55000000); c.drawRoundRect(r.left + 24 * u, r.top + 96 * u, r.right - 24 * u, r.top + 108 * u, 6 * u, 6 * u, p);
                p.setColor(0xFFFFE066); c.drawRoundRect(r.left + 24 * u, r.top + 96 * u, r.left + 24 * u + (r.width() - 48 * u) * dn / 10f, r.top + 108 * u, 6 * u, 6 * u, p);
                text(c, "★ " + st + " / 30  " + dn + "/10", r.centerX(), r.top + 130 * u, 16 * u, 0xFFFFFFFF, Paint.Align.CENTER);
            } else text(c, "🔒 " + (i * 10 + 1), r.centerX(), r.top + 118 * u, 18 * u, 0xFFFFFFFF, Paint.Align.CENTER);
            text(c, open ? FLRNAME[i] : "مغلق", r.centerX(), r.bottom - 7 * u, 16 * u, 0xFF1A1030, Paint.Align.CENTER);
        }
    }

    private void drawModes(Canvas c, float W, float H) {
        float u = H / 560f;
        header(c, W, H, u, "أنماط اللعب الخاصة");
        btnBack.set(W - 130 * u, 14 * u, W - 16 * u, 58 * u); button(c, btnBack, "رجوع", 0xFFE8567A, 20 * u);
        float gap = 6 * u, cw = (W * 0.92f - 2 * gap) / 3f, ch = 68 * u, x0 = W * 0.04f, y0 = 82 * u;
        String[] titles = {
            "وضع الطائرة ✈",
            "الجاذبية المعكوسة",
            "سباق الزمن ⏱",
            "الرؤية المحدودة",
            "السحب المحدود 🎯",
            "السقوط الحر 🚀",
            "الركض والإطلاق 💥",
            "سباق الشبح 👻",
            "التسلق اللانهائي 🌋",
            "البوابات الفضائية 🌀",
            "تحدي الزعماء 👑",
            "ارتداد المطاط 🦘",
            "المغناطيس العملاق 🧲",
            "السرعة النارية 🔥",
            "الحبل المطاطي 🎢",
            "البالون السحري 🎈",
            "مطاردة الكنز ⏳",
            "النمط اللانهائي ♾️"
        };
        String[] descs = {
            "طيران وتفادي الصخور والألغام",
            "تعلّق بالسقف بجاذبية مقلوبة",
            "اجمع النجوم لتكسب وقتاً إضافياً",
            "ضباب دامس لا يضيء إلا حولك",
            World.LIMITED_PULLS_INIT + " سحبات حبل فقط والنجوم +1",
            "سقوط عمودي سريع وتفادي الألغام",
            "اقفز، اندفع، وأطلق النار على الوحوش",
            "نافس شبح أسرع محاولة مسجلة",
            "تأرجح للأعلى هرباً من الحمم",
            "بوابات انتقال ومنصات قاذفة",
            "واجه زعماء الحمم بـ 3 قلوب",
            "منصات ارتدادية، لا تخسر عند ملامستها",
            "جذب النجوم عن بعد وحذر من العوالم",
            "سرعة 150% وهالة نارية تدمّر الألغام",
            "حبل مرن يتمطط ويطلقك كالقذيفة",
            "طفو للهواء وضغط الشاشة للهبوط",
            "15 ثانية فقط! كل نجمة تمنحك +2.5ث",
            "تأرجح بلا حدود واجمع أكبر عدد من النجوم"
        };
        int[] colors = {
            0xFF1E9E6A, 0xFF5B6CFF, 0xFFE8567A, 0xFF2E86AB, 0xFFD98E04, 0xFF8E44AD, 0xFFFF5722, 0xFF00ACC1, 0xFFE65100, 0xFF7B1FA2, 0xFFC62828, 0xFFD500F9,
            0xFF00E676, 0xFFFF3D00, 0xFF3D5AFF, 0xFFFF4081, 0xFFFFD600, 0xFF00E5FF
        };
        for (int i = 0; i < modeCard.length; i++) {
            RectF r = modeCard[i]; int col = i % 3, row = i / 3;
            r.set(x0 + col * (cw + gap), y0 + row * (ch + gap), x0 + col * (cw + gap) + cw, y0 + row * (ch + gap) + ch);
            p.setStyle(Paint.Style.FILL);
            p.setShader(new LinearGradient(r.left, r.top, r.right, r.bottom, colors[i], colors[i] & 0xFF888888, Shader.TileMode.CLAMP));
            c.drawRoundRect(r, 14 * u, 14 * u, p); p.setShader(null);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2f * u); p.setColor(0x66FFFFFF); c.drawRoundRect(r, 14 * u, 14 * u, p); p.setStyle(Paint.Style.FILL);
            text(c, titles[i], r.right - 10 * u, r.top + 26 * u, 15 * u, 0xFFFFE9B0, Paint.Align.RIGHT);
            text(c, descs[i], r.right - 10 * u, r.top + 48 * u, 11f * u, 0xFFFFFFFF, Paint.Align.RIGHT);
        }
    }

    private void drawMenu(Canvas c, float W, float H) {
        float u = H / 560f;
        header(c, W, H, u, "العالم " + (page + 1) + ": " + WORLD[page]);
        float hy = H * 0.27f;
        btnNextPg.set(W / 2 - 330 * u, hy - 34 * u, W / 2 - 270 * u, hy + 20 * u); btnPrev.set(W / 2 + 270 * u, hy - 34 * u, W / 2 + 330 * u, hy + 20 * u);
        if (page > 0) button(c, btnPrev, "▶", 0xFF3D2C8D, 26 * u); else btnPrev.setEmpty();
        if (page < MAXLEVEL / 10 - 1) button(c, btnNextPg, "◀", 0xFF3D2C8D, 26 * u); else btnNextPg.setEmpty();
        int st = 0; for (int k = 1; k <= 10; k++) st += stars[page * 10 + k];
        text(c, "نجوم هذا العالم: " + st + " / 30", W / 2, hy, 24 * u, 0xFFFFE9B0, Paint.Align.CENTER);
        float cell = 88 * u, gap = 16 * u; int cols = 5;
        float x0 = W / 2 - (cols * cell + (cols - 1) * gap) / 2, y0 = H * 0.36f;
        for (int i = 1; i <= MAXLEVEL; i++) lvlBtn[i].setEmpty();
        for (int k = 0; k < 10; k++) {
            int i = page * 10 + k + 1; int col = k % cols, row = k / cols;
            RectF r = lvlBtn[i]; r.set(x0 + col * (cell + gap), y0 + row * (cell + gap), x0 + col * (cell + gap) + cell, y0 + row * (cell + gap) + cell);
            boolean open = i <= unlocked;
            p.setStyle(Paint.Style.FILL); p.setColor(0x55000000); c.drawRoundRect(r.left, r.top + 5, r.right, r.bottom + 5, 20 * u, 20 * u, p);
            p.setColor(open ? (i == unlocked && stars[i] == 0 ? 0xFFE8567A : 0xFF3D2C8D) : 0x88202030); c.drawRoundRect(r, 20 * u, 20 * u, p);
            text(c, open ? String.valueOf(i) : "🔒", r.centerX(), r.centerY() + 2 * u, open ? 32 * u : 26 * u, 0xFFFFFFFF, Paint.Align.CENTER);
            for (int s2 = 0; s2 < 3; s2++) if (open) drawStar(c, r.centerX() - 20 * u + s2 * 20 * u, r.bottom - 14 * u, 8 * u, s2 < stars[i] ? 0xFFFFE066 : 0x44FFFFFF);
        }
        text(c, best[Math.min(unlocked, MAXLEVEL)] > 0 && (Math.min(unlocked, MAXLEVEL) - 1) / 10 == page ? "أفضل نقاط في مرحلتك الحالية: " + best[Math.min(unlocked, MAXLEVEL)] : "اختر مرحلة للعب", W / 2, H * 0.90f, 19 * u, 0xFFFFFFFF, Paint.Align.CENTER);
    }

    private void drawPerks(Canvas c, float W, float H) {
        float u = H / 560f;
        header(c, W, H, u, "القدرات");
        wrap(c, "قدرة واحدة تُفعَّل في المراحل والتحدي اليومي والرحلة (بدون السباق). تُفتح بإكمال المراحل.", W / 2, H * 0.155f, W * 0.85f, 17 * u, 0xFFFFE9B0, 22 * u);
        float gap = 14 * u, cw = Math.min(215 * u, (W * 0.95f - 3 * gap) / 4), ch = 300 * u;
        float x0 = W / 2 - (4 * cw + 3 * gap) / 2, y0 = H * 0.25f;
        for (int i = 0; i < 4; i++) {
            int k = i + 1; RectF r = pkCard[i]; r.set(x0 + i * (cw + gap), y0, x0 + i * (cw + gap) + cw, y0 + ch);
            boolean open = perkOpen(k), on = perk == k && open;
            p.setStyle(Paint.Style.FILL); p.setColor(on ? 0xEE3A2A8F : 0xCC24174F); c.drawRoundRect(r, 24 * u, 24 * u, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3.5f * u); p.setColor(on ? 0xFF7DF9FF : 0x44FFFFFF); c.drawRoundRect(r, 24 * u, 24 * u, p); p.setStyle(Paint.Style.FILL);
            float ix = r.centerX(), iy = r.top + 58 * u; p.setColor(open ? 0x3300E5FF : 0x22FFFFFF); c.drawCircle(ix, iy, 38 * u, p);
            int ic = open ? 0xFFFFFFFF : 0x66FFFFFF;
            p.setColor(ic); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(6 * u); p.setStrokeCap(Paint.Cap.ROUND);
            if (k == 1) { tmp.set(ix - 18 * u, iy - 20 * u, ix + 18 * u, iy + 16 * u); c.drawArc(tmp, 0, 180, false, p); p.setColor(open ? 0xFFE63946 : ic); c.drawLine(ix - 18 * u, iy - 2 * u, ix - 18 * u, iy - 20 * u, p); p.setColor(open ? 0xFF7DF9FF : ic); c.drawLine(ix + 18 * u, iy - 2 * u, ix + 18 * u, iy - 20 * u, p); }
            else if (k == 2) { c.drawLine(ix - 22 * u, iy + 18 * u, ix + 22 * u, iy - 18 * u, p); p.setStyle(Paint.Style.FILL); c.drawCircle(ix + 22 * u, iy - 18 * u, 7 * u, p); }
            else if (k == 3) { p.setStyle(Paint.Style.FILL); path.reset(); path.moveTo(ix, iy - 24 * u); path.lineTo(ix + 20 * u, iy - 14 * u); path.quadTo(ix + 20 * u, iy + 14 * u, ix, iy + 26 * u); path.quadTo(ix - 20 * u, iy + 14 * u, ix - 20 * u, iy - 14 * u); path.close(); c.drawPath(path, p); }
            else { p.setStyle(Paint.Style.FILL); path.reset(); path.moveTo(ix - 16 * u, iy + 22 * u); path.quadTo(ix - 26 * u, iy - 10 * u, ix + 16 * u, iy - 24 * u); path.quadTo(ix + 22 * u, iy + 4 * u, ix - 16 * u, iy + 22 * u); path.close(); c.drawPath(path, p); }
            p.setStyle(Paint.Style.FILL); p.setStrokeCap(Paint.Cap.BUTT);
            text(c, PKN[k], r.centerX(), r.top + 128 * u, 21 * u, 0xFFFFFFFF, Paint.Align.CENTER);
            wrap(c, PKD[k], r.centerX(), r.top + 160 * u, cw - 24 * u, 15 * u, 0xFFFFE9B0, 20 * u);
            text(c, on ? "✓ مفعّلة" : open ? "اضغط للتفعيل" : "تفتح عند إكمال المرحلة " + (PKNEED[k] - 1), r.centerX(), r.bottom - 22 * u, open ? 16 * u : 14.5f * u, on ? 0xFF7DF9FF : open ? 0xFFFFE9B0 : 0xFFFFE066, Paint.Align.CENTER);
        }
        String ng = nextGoal(); if (!ng.isEmpty()) text(c, ng, W / 2, H * 0.93f, 16 * u, 0xFFB9A9F5, Paint.Align.CENTER);
        if (dMax >= 3) text(c, "القلب الذهبي مفتوح: الرحلة تبدأ بـ 4 قلوب", W / 2, H * 0.97f, 14 * u, 0xFFFFB3C1, Paint.Align.CENTER);
    }

    private void drawSkins(Canvas c, float W, float H) {
        float u = H / 560f;
        header(c, W, H, u, "الأزياء");
        float gap = 20 * u, cw = Math.min(250 * u, (W * 0.94f - 2 * gap) / 3), ch = 190 * u;
        float x0 = W / 2 - (3 * cw + 2 * gap) / 2, y0 = H * 0.19f;
        if (hw == null) hw = World.make(1);
        for (int i = 0; i < 6; i++) {
            RectF r = skCard[i]; int col = i % 3, row = i / 3;
            r.set(x0 + col * (cw + gap), y0 + row * (ch + gap), x0 + col * (cw + gap) + cw, y0 + row * (ch + gap) + ch);
            boolean open = SKNEED[i] <= totalStars();
            p.setStyle(Paint.Style.FILL); p.setColor(i == skin ? 0xEE3A2A8F : 0xCC24174F); c.drawRoundRect(r, 24 * u, 24 * u, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3.5f * u); p.setColor(i == skin ? 0xFF7DF9FF : 0x44FFFFFF); c.drawRoundRect(r, 24 * u, 24 * u, p); p.setStyle(Paint.Style.FILL);
            setSkin(i); hw.rope = null; hw.t = homeT; hw.vx = 300; hw.vy = -40 + 60 * (float) Math.sin(homeT * 2 + i);
            c.save(); c.translate(r.centerX(), r.top + 76 * u); c.scale(2.0f * u, 2.0f * u); drawHero(c, 0, 0, hw);
            if (!open) { p.setColor(0xAA14102E); c.drawCircle(0, 0, 46, p); } c.restore();
            if (!open) text(c, "🔒", r.centerX(), r.top + 88 * u, 34 * u, 0xFFFFFFFF, Paint.Align.CENTER);
            text(c, SKN[i], r.centerX(), r.top + 134 * u, 21 * u, 0xFFFFFFFF, Paint.Align.CENTER);
            text(c, i == skin ? "✓ مفعّل" : open ? "اضغط للاختيار" : "★ " + SKNEED[i] + " نجمة", r.centerX(), r.top + 166 * u, 17 * u, i == skin ? 0xFF7DF9FF : open ? 0xFFFFE9B0 : 0xFFFFE066, Paint.Align.CENTER);
        }
        setSkin(skin);
    }

    private void drawAch(Canvas c, float W, float H) {
        float u = H / 560f;
        header(c, W, H, u, "الإنجازات  " + achDone() + " / 10");
        float gap = 10 * u, cw = Math.min(430 * u, (W * 0.95f - gap) / 2), rh = 56 * u;
        float x0 = W / 2 - (2 * cw + gap) / 2, y0 = H * 0.17f;
        for (int i = 0; i < 10; i++) {
            int col = i % 2, row = i / 2;
            RectF r = new RectF(x0 + col * (cw + gap), y0 + row * (rh + gap), x0 + col * (cw + gap) + cw, y0 + row * (rh + gap) + rh);
            int cur = Math.min(achCur(i), ACHT[i]); boolean done = achCur(i) >= ACHT[i];
            p.setStyle(Paint.Style.FILL); p.setColor(done ? 0xEE2E6B4A : 0xCC24174F); c.drawRoundRect(r, 18 * u, 18 * u, p);
            text(c, ACHN[i], r.right - 16 * u, r.top + 24 * u, 20 * u, 0xFFFFFFFF, Paint.Align.RIGHT);
            text(c, ACHD[i], r.right - 16 * u, r.top + 45 * u, 15 * u, 0xFFE0D8FF, Paint.Align.RIGHT);
            float bx = r.left + 16 * u, bw = 110 * u;
            p.setColor(0x55000000); c.drawRoundRect(bx, r.centerY() + 6 * u, bx + bw, r.centerY() + 16 * u, 5 * u, 5 * u, p);
            p.setColor(done ? 0xFF7DF9A0 : 0xFFFFE066); c.drawRoundRect(bx, r.centerY() + 6 * u, bx + bw * cur / (float) ACHT[i], r.centerY() + 16 * u, 5 * u, 5 * u, p);
            text(c, done ? "✓" : cur + "/" + ACHT[i], bx + bw / 2, r.centerY() - 4 * u, 17 * u, 0xFFFFFFFF, Paint.Align.CENTER);
        }
        text(c, "مرات اللعب: " + plays + "      مرات السقوط: " + falls + "      أعلى مضاعف: ×" + maxCombo, W / 2, H * 0.17f + 5 * (rh + gap) + 22 * u, 18 * u, 0xFFFFE9B0, Paint.Align.CENTER);
    }

    private void drawSettings(Canvas c, float W, float H) {
        float u = H / 560f;
        p.setStyle(Paint.Style.FILL); p.setColor(0x99000000); c.drawRect(0, 0, W, H, p);
        RectF pn = new RectF(W / 2 - 300 * u, H * 0.08f, W / 2 + 300 * u, H * 0.92f);
        p.setColor(0xF02A1B5E); c.drawRoundRect(pn, 34 * u, 34 * u, p);
        text(c, "الإعدادات", W / 2, pn.top + 58 * u, 38 * u, 0xFF7DF9FF, Paint.Align.CENTER);
        String[] names = {"الصوت", "المؤثرات البصرية (غيوم وأثر الحركة)", "إظهار هدف الحبل", "اهتزاز عند السقوط"};
        boolean[] on = {!sfx.muted, fx, assist, haptic};
        RectF[] rows = {rowSound, rowFx, rowAssist, rowHaptic};
        for (int i = 0; i < 4; i++) {
            float y = pn.top + 84 * u + i * 66 * u;
            rows[i].set(pn.left + 30 * u, y, pn.right - 30 * u, y + 56 * u);
            p.setStyle(Paint.Style.FILL); p.setColor(0x553D2C8D); c.drawRoundRect(rows[i], 18 * u, 18 * u, p);
            text(c, names[i], rows[i].right - 20 * u, rows[i].centerY() + 8 * u, 21 * u, 0xFFFFFFFF, Paint.Align.RIGHT);
            RectF sw = new RectF(rows[i].left + 20 * u, rows[i].centerY() - 14 * u, rows[i].left + 76 * u, rows[i].centerY() + 14 * u);
            p.setColor(on[i] ? 0xFF3DDC84 : 0xFF777777); c.drawRoundRect(sw, 14 * u, 14 * u, p);
            p.setColor(0xFFFFFFFF); c.drawCircle(on[i] ? sw.right - 14 * u : sw.left + 14 * u, sw.centerY(), 11 * u, p);
        }
        btnBack.set(W / 2 - 100 * u, pn.bottom - 76 * u, W / 2 + 100 * u, pn.bottom - 22 * u); button(c, btnBack, "رجوع", 0xFFE8567A, 24 * u);
    }

    private void drawHelp(Canvas c, float W, float H) {
        float u = H / 560f;
        p.setStyle(Paint.Style.FILL); p.setColor(0x99000000); c.drawRect(0, 0, W, H, p);
        RectF pn = new RectF(W / 2 - 360 * u, H * 0.03f, W / 2 + 360 * u, H * 0.97f);
        p.setColor(0xF02A1B5E); c.drawRoundRect(pn, 34 * u, 34 * u, p);
        text(c, "كيف تلعب؟", W / 2, pn.top + 48 * u, 36 * u, 0xFF7DF9FF, Paint.Align.CENTER);
        String[] t = {"اضغط مع الاستمرار: يتعلق الثعلب بأقرب نقطة مضيئة أمامه ويتأرجح.",
            "اترك الشاشة: يطير الثعلب، ثم اضغط من جديد ليتعلق بالنقطة التالية.",
            "اترك في الوقت المناسب لتقفز أبعد. وأنت معلق اسحب إصبعك للخلف ثم اترك: قفزة أمامية سريعة.",
            "اجمع النجوم بسرعة متتالية لترفع المضاعف حتى ×5. النجمة البرتقالية تركّبك طيارة ثواني بلا سقوط.",
            "التقييم من 3 نجوم: واحدة للوصول، وثانية لنصف النجوم، وثالثة لجمعها كلها.",
            "بعد المرحلة 10 يفتح التحدي: مراحل متتالية بمحاولة واحدة ومجموع نقاط.",
            "اجمع النجوم لفتح أزياء جديدة، وأكمل الإنجازات من الشاشة الرئيسية.",
            "وضع الطائرة (زر الطائرة): اضغط للصعود واترك للهبوط، وتجنّب الصخور والألغام.",
            "من المرحلة 8 تتحرك النقاط، ومن 21 تتحرك الألغام. 8 عوالم و80 مرحلة.",
            "من المرحلة 31 تظهر سحب العاصفة: كل اصطدام يخصم 300 نقطة،",
            "وثلاثة اصطدامات تنهي المحاولة. وفي كل مرحلة عاشرة تواجه زعيم الحمم!",
            "أنماط إضافية: التحدي اليومي، الرحلة الكبرى، سباق الشبح، والتسلق اللانهائي.",
            "المهام اليومية والمتجر: اجمع عملات الفنك لتشتري ألوان الحبال وتأثيرات الطيران.",
            "القدرات (مغناطيس، وسادة، درع، ريشة) تُفتح بإكمال المراحل،",
            "وتفعّلها من زر «القدرات».",
            "بعد الفشل يمكنك اختيار «فرصة إضافية» مرة واحدة مجانية في كل محاولة،",
            "وتكمل من نفس المكان."};
        for (int i = 0; i < t.length; i++) text(c, t[i], W / 2, pn.top + 92 * u + i * 26 * u, 18 * u, 0xFFFFFFFF, Paint.Align.CENTER);
        text(c, "المس الشاشة للعودة", W / 2, pn.bottom - 18 * u, 18 * u, 0xFFFFE9B0, Paint.Align.CENTER);
    }

    private void drawPause(Canvas c, float W, float H) {
        float u = H / 560f;
        p.setStyle(Paint.Style.FILL); p.setColor(0xAA000000); c.drawRect(0, 0, W, H, p);
        RectF pn = new RectF(W / 2 - 200 * u, H * 0.14f, W / 2 + 200 * u, H * 0.86f);
        p.setColor(0xF02A1B5E); c.drawRoundRect(pn, 34 * u, 34 * u, p);
        text(c, "إيقاف مؤقت", W / 2, pn.top + 64 * u, 38 * u, 0xFF7DF9FF, Paint.Align.CENTER);
        btnResume.set(W / 2 - 150 * u, pn.top + 96 * u, W / 2 + 150 * u, pn.top + 160 * u); button(c, btnResume, "متابعة", 0xFFE8567A, 28 * u);
        btnPRestart.set(W / 2 - 150 * u, pn.top + 178 * u, W / 2 + 150 * u, pn.top + 238 * u); button(c, btnPRestart, mode == 4 ? "إنهاء الرحلة" : challenge ? "إعادة التحدي" : mode == 3 ? "رحلة جديدة" : "إعادة المرحلة", 0xFF5B6CFF, 24 * u);
        btnPMenu.set(W / 2 - 150 * u, pn.top + 256 * u, W / 2 + 150 * u, pn.top + 316 * u); button(c, btnPMenu, mode == 4 ? "حفظ والخروج" : "القائمة", 0xFF3D2C8D, 24 * u);
    }

    private void drawEnd(Canvas c, float W, float H) {
        float u = H / 560f;
        boolean win = w.won;
        p.setStyle(Paint.Style.FILL); p.setColor(win ? 0x99000000 : 0xB30A0518); c.drawRect(0, 0, W, H, p);
        RectF panel = new RectF(W / 2 - 250 * u, H * 0.07f, W / 2 + 250 * u, H * 0.95f);
        p.setColor(0xF02A1B5E); c.drawRoundRect(panel, 34 * u, 34 * u, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3 * u); p.setColor(win ? 0x887DF9FF : 0x88FF8A65); c.drawRoundRect(panel, 34 * u, 34 * u, p); p.setStyle(Paint.Style.FILL);
        String why = w.deathReason == null ? "" : w.deathReason;
        String title = !win && mode == 3 && svLives <= 0 ? "انتهت الرحلة!" : win ? (challenge && chDone ? "أكملت التحدي!" : "أحسنت!") : why.equals("hits") ? "ثلاث ضربات!" : why.equals("hazard") ? "انفجر اللغم!" : why.equals("chase") ? "لحقتك الحمم!" : why.equals("sky") ? "طرت عالياً!" : "سقطت في الحمم!";
        float y = panel.top + 62 * u;
        text(c, title, W / 2, y, 44 * u, win ? 0xFF7DF9FF : 0xFFFF8A65, Paint.Align.CENTER);
        y += 22 * u;
        if (win && !challenge) {
            text(c, "التقييم", W / 2, y + 16 * u, 18 * u, 0xFFFFE9B0, Paint.Align.CENTER);
            int s = Math.max(1, 1 + (w.starsGot * 2 >= w.stars.size() ? 1 : 0) + (w.starsGot == w.stars.size() ? 1 : 0));
            for (int i = 0; i < 3; i++) drawStar(c, W / 2 + (i - 1) * 56 * u, y + 56 * u, 20 * u, i < s ? 0xFFFFE066 : 0x55FFFFFF);
            y += 88 * u;
            if (!newUnl.isEmpty()) { String j = ""; for (String q : newUnl) j += (j.isEmpty() ? "" : "  •  ") + q; p.setTextSize(19 * u); y = wrap(c, "جديد!  " + j, W / 2, y, 440 * u, 19 * u, 0xFFFFE066, 24 * u) + 2 * u; }
            if (w.cub != null && mode == 0) { p.setTextSize(17 * u); y = wrap(c, w.cubGot ? "أنقذت الجرو!  الجراء المنقذة: " + cubsSaved() : "الجرو ما زال محبوساً بمسار جانبي  (الجراء المنقذة: " + cubsSaved() + ")", W / 2, y + 2 * u, 440 * u, 17 * u, w.cubGot ? 0xFFFFB86B : 0xFFB9A9F5, 22 * u); }
            String ng = nextGoal(); if (!ng.isEmpty() && mode != 2) y = wrap(c, ng, W / 2, y + 2 * u, 440 * u, 15 * u, 0xFFB9A9F5, 20 * u);
        } else if (!win) {
            // dizzy fox
            heroSad = true; setSkin(skin);
            if (hw == null) hw = World.make(1);
            hw.rope = null; hw.dead = true; hw.t = endT; hw.vx = 0; hw.vy = 0;
            c.save(); c.translate(W / 2, y + 44 * u); c.scale(1.9f * u, 1.9f * u); c.rotate((float) Math.sin(endT * 3) * 8f); drawHero(c, 0, 0, hw); c.restore();
            hw.dead = false; heroSad = false;
            for (int i = 0; i < 3; i++) { float a = endT * 3 + i * 2.09f; drawStar(c, W / 2 + (float) Math.cos(a) * 52 * u, y + 6 * u + (float) Math.sin(a) * 9 * u, 7 * u, 0xFFFFE066); }
            y += 96 * u;
            float prog = w.freefallMode ? Math.min(1f, Math.max(0f, w.py / Math.max(1f, w.freefallGoalY))) : w.spireMode ? Math.min(1f, Math.max(0f, (400f - w.spireBestY) / 3000f)) : Math.min(1f, Math.max(0f, (w.px - 100) / (w.endX - 100)));
            p.setColor(0x55000000); c.drawRoundRect(W / 2 - 170 * u, y, W / 2 + 170 * u, y + 14 * u, 7 * u, 7 * u, p);
            p.setColor(0xFFFF8A65); c.drawRoundRect(W / 2 - 170 * u, y, W / 2 - 170 * u + 340 * u * prog, y + 14 * u, 7 * u, 7 * u, p);
            if (w.spireMode) {
                int meters = Math.max(0, (int) ((400f - w.spireBestY) / 10f));
                text(c, "الارتفاع: " + meters + " م   (الأفضل: " + spireBestM + " م)", W / 2, y + 36 * u, 19 * u, 0xFFFFFFFF, Paint.Align.CENTER);
            } else {
                text(c, "وصلت إلى " + (int) (prog * 100) + "% من المرحلة", W / 2, y + 36 * u, 19 * u, 0xFFFFFFFF, Paint.Align.CENTER);
            }
            y += 44 * u;
            String tip = why.equals("hits") ? "سحب العاصفة تخصم نقاطاً، وثلاث ضربات تنهي المحاولة. اعبر بينها بتوقيت جيد."
                : why.equals("hazard") ? "الألغام الحمراء مميتة. غيّر لحظة تركك للحبل لتبتعد عنها."
                : why.equals("chase") ? "لا تتأخر! تأرجح بلا توقف وابقَ بعيداً عن الحمم خلفك."
                : why.equals("time") ? "انتهى الوقت! اجمع النجوم بسرعة لتمديد المؤقت."
                : why.equals("sky") ? "لا تطر عالياً جداً. اترك الحبل أبكر قليلاً."
                : "اترك الحبل في الوقت المناسب لتحافظ على ارتفاعك فوق الحمم.";
            y = wrap(c, tip, W / 2, y + 14 * u, 440 * u, 16.5f * u, 0xFFFFE9B0, 21 * u) - 6 * u;
        }
        text(c, "النجوم: " + w.starsGot + " من " + w.stars.size() + (w.flyers.isEmpty() ? "" : "     الاصطدامات: " + w.hits + " من " + World.MAXHITS) + (mode == 3 ? "     القلوب: " + svLives : "") + (mode == M_BOSSRUSH ? "     قلوب الزعماء: " + bossRushHearts : ""), W / 2, y + 12 * u, 19 * u, 0xFFFFE066, Paint.Align.CENTER);
        if (challenge) {
            text(c, "مجموع النقاط: " + chScore, W / 2, y + 42 * u, 24 * u, 0xFFFFFFFF, Paint.Align.CENTER);
            text(c, (newBest ? "رقم قياسي جديد! " : "الأفضل: ") + chBest, W / 2, y + 68 * u, 18 * u, newBest ? 0xFF7DF9FF : 0xFFFFE9B0, Paint.Align.CENTER);
        } else if (mode == 3) {
            text(c, "مجموع الرحلة: " + (svScore + (!win && svLives <= 0 ? 0 : 0)) + "   (" + svN + " مراحل)", W / 2, y + 42 * u, 22 * u, 0xFFFFFFFF, Paint.Align.CENTER);
            text(c, (newBest ? "رقم قياسي جديد! " : "الأفضل: ") + svBest + "  (" + svBestN + " مراحل)", W / 2, y + 68 * u, 18 * u, newBest ? 0xFF7DF9FF : 0xFFFFE9B0, Paint.Align.CENTER);
            if (oldSvBest > 0) text(c, "رقم قديم (قواعد 1.7): " + oldSvBest, W / 2, y + 83 * u, 13 * u, 0xFF9FA8D8, Paint.Align.CENTER);
        } else if (mode == 2) {
            text(c, "النقاط: " + score, W / 2, y + 42 * u, 24 * u, 0xFFFFFFFF, Paint.Align.CENTER);
            text(c, (newBest ? "رقم قياسي لليوم! " : "أفضل نتيجة اليوم: ") + (dDay == today() ? dBest : 0) + "     السلسلة: " + dStreak + " يوم", W / 2, y + 68 * u, 18 * u, newBest ? 0xFF7DF9FF : 0xFFFFE9B0, Paint.Align.CENTER);
            if (oldDBest > 0) text(c, "رقم قديم (قواعد 1.7): " + oldDBest, W / 2, y + 83 * u, 13 * u, 0xFF9FA8D8, Paint.Align.CENTER);
        } else if (mode == M_GHOST) {
            text(c, "الزمن: " + String.format(Locale.US, "%.2f", w.t) + "ث   •   النقاط: " + score, W / 2, y + 42 * u, 22 * u, 0xFFFFFFFF, Paint.Align.CENTER);
            text(c, (newBest ? "زمن قياسي جديد للشبح! " : "أفضل زمن: ") + (ghostBest != null ? String.format(Locale.US, "%.2fث", ghostBest.bestTime) : "--"), W / 2, y + 68 * u, 18 * u, newBest ? 0xFF7DF9FF : 0xFFFFE9B0, Paint.Align.CENTER);
        } else if (mode == M_BOSSRUSH) {
            text(c, "مجموع تحدي الزعماء: " + bossRushScore, W / 2, y + 42 * u, 22 * u, 0xFFFFFFFF, Paint.Align.CENTER);
            text(c, (newBest ? "رقم قياسي جديد! " : "الأفضل: ") + prefs.getInt("br_best", 0), W / 2, y + 68 * u, 18 * u, newBest ? 0xFF7DF9FF : 0xFFFFE9B0, Paint.Align.CENTER);
        } else {
            text(c, "النقاط: " + score, W / 2, y + 42 * u, 24 * u, 0xFFFFFFFF, Paint.Align.CENTER);
            text(c, (newBest ? "رقم قياسي جديد! " : "الأفضل: ") + (perkRun ? pbest[level] + " (بقدرة)" : best[level]), W / 2, y + 68 * u, 18 * u, newBest ? 0xFF7DF9FF : 0xFFFFE9B0, Paint.Align.CENTER);
            if (legacy[level] > 0) text(c, "رقم قديم قبل نظام الخصم: " + legacy[level], W / 2, y + 90 * u, 14 * u, 0xFFB9A9F5, Paint.Align.CENTER);
        }
        float by = y + (legacy[level] > 0 && mode == 0 && !challenge ? 104 : 86) * u;
        boolean canNext = win && (challenge ? !chDone : mode == 2 ? false : mode == 3 ? true : mode == M_BOSSRUSH ? bossRushIdx < 8 : mode == M_SPIRE ? false : level < MAXLEVEL);
        boolean ra = revAvail();
        String retry = win ? "إعادة" : (mode == 3 && svLives <= 0) ? "رحلة جديدة" : (mode == M_BOSSRUSH && bossRushHearts <= 0) ? "ابدأ من جديد" : "حاول مرة أخرى";
        if (canNext) {
            btnRetry.set(W / 2 - 220 * u, by, W / 2 - 15 * u, by + 54 * u); button(c, btnRetry, "إعادة", 0xFF5B6CFF, 22 * u);
            btnNext.set(W / 2 + 15 * u, by, W / 2 + 220 * u, by + 54 * u); button(c, btnNext, "التالية", 0xFFE8567A, 24 * u);
        } else {
            btnNext.setEmpty();
            btnRetry.set(W / 2 - 150 * u, by, W / 2 + 150 * u, by + 54 * u); button(c, btnRetry, retry, 0xFFE8567A, 24 * u);
        }
        if (ra) {
            btnMenu.set(W / 2 - 215 * u, by + 62 * u, W / 2 - 10 * u, by + 108 * u); button(c, btnMenu, "القائمة", 0xFF3D2C8D, 21 * u);
            btnRev.set(W / 2 + 10 * u, by + 62 * u, W / 2 + 215 * u, by + 108 * u); button(c, btnRev, "فرصة إضافية", 0xFF1E9E6A, 19 * u);
        } else {
            btnRev.setEmpty();
            btnMenu.set(W / 2 - 100 * u, by + 62 * u, W / 2 + 100 * u, by + 108 * u); button(c, btnMenu, "القائمة", 0xFF3D2C8D, 21 * u);
        }
    }

}
