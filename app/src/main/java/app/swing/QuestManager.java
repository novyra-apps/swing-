package app.swing;

import android.content.SharedPreferences;

/** Manages daily quests, claimable coin rewards, and 7-day daily login streaks. */
public class QuestManager {
    public static final int Q_STARS = 0, Q_LEVELS = 1, Q_RUNNER_KILLS = 2, Q_TRICKS = 3, Q_PLANE_STARS = 4;
    public static final int QUEST_COUNT = 5;

    public static final String[] QUEST_TITLES = {
        "جامع النجوم المجري",
        "مستكشف المراحل",
        "صائد الوحوش والمطاردين",
        "بهلوان السماء",
        "طيار النخبة"
    };

    public static final String[] QUEST_DESC = {
        "اجمع 25 نجمة في أي نمط",
        "أكمل 3 مراحل بنجاح اليوم",
        "دمّر 5 أعداء في نمط الركض والإطلاق",
        "نفّذ 5 قفزات قاذفة أو تفادياً حرجاً",
        "اجمع 15 نجمة في وضع الطائرة"
    };

    public static final int[] QUEST_TARGETS = {25, 3, 5, 5, 15};
    public static final int[] QUEST_REWARDS = {80, 100, 120, 90, 110};
    public static final int[] LOGIN_REWARDS = {50, 75, 100, 130, 160, 200, 350};

    public static boolean isQuestCompleted(SharedPreferences prefs, int qIndex) {
        if (qIndex < 0 || qIndex >= QUEST_COUNT) return false;
        int day = GameView.today();
        int lastDay = prefs.getInt("q_day_" + qIndex, 0);
        if (lastDay != day) return false;
        return prefs.getInt("q_prog_" + qIndex, 0) >= QUEST_TARGETS[qIndex];
    }

    public static boolean isQuestClaimed(SharedPreferences prefs, int qIndex) {
        if (qIndex < 0 || qIndex >= QUEST_COUNT) return false;
        return prefs.getInt("q_claim_day_" + qIndex, 0) == GameView.today();
    }

    public static int getProgress(SharedPreferences prefs, int qIndex) {
        if (qIndex < 0 || qIndex >= QUEST_COUNT) return 0;
        int day = GameView.today();
        int lastDay = prefs.getInt("q_day_" + qIndex, 0);
        if (lastDay != day) return 0;
        return prefs.getInt("q_prog_" + qIndex, 0);
    }

    public static void addProgress(SharedPreferences prefs, int qIndex, int delta) {
        if (qIndex < 0 || qIndex >= QUEST_COUNT || delta <= 0) return;
        int day = GameView.today();
        int lastDay = prefs.getInt("q_day_" + qIndex, 0);
        int prog = lastDay == day ? prefs.getInt("q_prog_" + qIndex, 0) : 0;
        prog = Math.min(QUEST_TARGETS[qIndex], prog + delta);
        prefs.edit()
            .putInt("q_day_" + qIndex, day)
            .putInt("q_prog_" + qIndex, prog)
            .apply();
    }

    /** Claims quest reward coins if completed and not yet claimed today. Returns awarded coins (0 if unavailable). */
    public static int claimQuest(SharedPreferences prefs, int qIndex) {
        if (!isQuestCompleted(prefs, qIndex) || isQuestClaimed(prefs, qIndex)) return 0;
        int reward = QUEST_REWARDS[qIndex];
        int coins = prefs.getInt("coins", 0) + reward;
        prefs.edit()
            .putInt("q_claim_day_" + qIndex, GameView.today())
            .putInt("coins", coins)
            .apply();
        return reward;
    }

    public static int unclaimedCount(SharedPreferences prefs) {
        int n = 0;
        for (int i = 0; i < QUEST_COUNT; i++) if (isQuestCompleted(prefs, i) && !isQuestClaimed(prefs, i)) n++;
        return n;
    }

    public static boolean canClaimDailyLogin(SharedPreferences prefs) {
        return prefs.getInt("login_day", 0) != GameView.today();
    }

    public static int getLoginStreak(SharedPreferences prefs) {
        int last = prefs.getInt("login_day", 0);
        int streak = prefs.getInt("login_streak", 0);
        int today = GameView.today();
        if (last == today || last == today - 1) return Math.max(0, Math.min(7, streak));
        return 0;
    }

    /** Claims today's daily login reward and returns {dayIndex1To7, coinsAwarded}, or {0, 0} if already claimed today. */
    public static int[] claimDailyLogin(SharedPreferences prefs) {
        int today = GameView.today();
        int last = prefs.getInt("login_day", 0);
        if (last == today) return new int[]{0, 0};
        int streak = (last == today - 1) ? (prefs.getInt("login_streak", 0) % 7) + 1 : 1;
        int reward = LOGIN_REWARDS[streak - 1];
        int coins = prefs.getInt("coins", 0) + reward;
        prefs.edit()
            .putInt("login_day", today)
            .putInt("login_streak", streak)
            .putInt("coins", coins)
            .apply();
        return new int[]{streak, reward};
    }
}
