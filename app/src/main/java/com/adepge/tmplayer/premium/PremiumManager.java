package com.adepge.tmplayer.premium;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Keeps track of the user's plan (Free / Premium) and enforces the Free-plan limits:
 * <ul>
 *     <li>Free: {@link #FREE_SKIPS_PER_HOUR} skips per hour, and an ad break every
 *     {@link #SONGS_BETWEEN_ADS} songs</li>
 *     <li>Premium: unlimited skips, no ads</li>
 * </ul>
 *
 * Everything is stored locally in SharedPreferences. The payment step is a demo:
 * to charge real money later, call {@link #subscribe(Plan)} only after Google Play Billing
 * confirms the purchase (see README_PREMIUM.md).
 *
 * @author Manasvi
 */
public class PremiumManager {

    public static final int FREE_SKIPS_PER_HOUR = 6;
    public static final int SONGS_BETWEEN_ADS = 3;
    public static final long AD_DURATION_MS = 5000;

    private static final long HOUR_MS = 60L * 60L * 1000L;
    private static final long DAY_MS = 24L * HOUR_MS;

    private static final String PREFS = "com.adepge.tmplayer.premium";
    private static final String KEY_PLAN_ID = "plan_id";
    private static final String KEY_EXPIRY = "expiry_ms";
    private static final String KEY_TRIAL_USED = "trial_used";
    private static final String KEY_SKIPS = "skip_times";

    /** A purchasable plan. */
    public static class Plan {
        public final String id;
        public final String name;
        public final String price;
        public final int days;
        public final String description;
        public final boolean isTrial;

        public Plan(String id, String name, String price, int days, String description, boolean isTrial) {
            this.id = id;
            this.name = name;
            this.price = price;
            this.days = days;
            this.description = description;
            this.isTrial = isTrial;
        }
    }

    // Sample prices - change these to whatever you like
    public static final List<Plan> PLANS = Collections.unmodifiableList(Arrays.asList(
            new Plan("trial", "Free Trial", "₹0 for 30 days", 30,
                    "Try everything Premium has. One time only.", true),
            new Plan("mini", "Mini", "₹25 / week", 7,
                    "Premium for one week. No ads, unlimited skips.", false),
            new Plan("student", "Student", "₹59 / month", 30,
                    "Discounted Premium for students.", false),
            new Plan("individual", "Individual", "₹119 / month", 30,
                    "Premium for 1 account. No ads, unlimited skips.", false)
    ));

    private static PremiumManager instance;
    private final SharedPreferences prefs;

    private PremiumManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static synchronized PremiumManager getInstance(Context context) {
        if (instance == null) {
            instance = new PremiumManager(context);
        }
        return instance;
    }

    // ---------- Plan status ----------

    public boolean isPremium() {
        return getExpiry() > System.currentTimeMillis();
    }

    /** Expiry time in millis, 0 if the user never subscribed. */
    public long getExpiry() {
        return prefs.getLong(KEY_EXPIRY, 0);
    }

    public Plan getActivePlan() {
        if (!isPremium()) return null;
        String id = prefs.getString(KEY_PLAN_ID, null);
        for (Plan p : PLANS) {
            if (p.id.equals(id)) return p;
        }
        return null;
    }

    public int daysLeft() {
        long left = getExpiry() - System.currentTimeMillis();
        if (left <= 0) return 0;
        return (int) ((left + DAY_MS - 1) / DAY_MS); // round up
    }

    public boolean isTrialUsed() {
        return prefs.getBoolean(KEY_TRIAL_USED, false);
    }

    /** Activates a plan. If the user is already Premium, the new plan extends the current expiry. */
    public synchronized boolean subscribe(Plan plan) {
        if (plan.isTrial && isTrialUsed()) {
            return false;
        }
        long start = Math.max(System.currentTimeMillis(), getExpiry());
        SharedPreferences.Editor editor = prefs.edit()
                .putString(KEY_PLAN_ID, plan.id)
                .putLong(KEY_EXPIRY, start + plan.days * DAY_MS);
        if (plan.isTrial) {
            editor.putBoolean(KEY_TRIAL_USED, true);
        }
        editor.apply();
        return true;
    }

    /** Cancels Premium immediately (back to Free). */
    public synchronized void cancel() {
        prefs.edit().remove(KEY_PLAN_ID).putLong(KEY_EXPIRY, 0).apply();
    }

    // ---------- Skip limit (Free plan) ----------

    private List<Long> recentSkips() {
        long cutoff = System.currentTimeMillis() - HOUR_MS;
        List<Long> result = new ArrayList<>();
        String saved = prefs.getString(KEY_SKIPS, "");
        if (saved != null && !saved.isEmpty()) {
            for (String s : saved.split(",")) {
                try {
                    long t = Long.parseLong(s);
                    if (t > cutoff) result.add(t);
                } catch (NumberFormatException ignored) {
                    // skip bad value
                }
            }
        }
        return result;
    }

    /** Skips the user still has this hour. Integer.MAX_VALUE for Premium. */
    public int skipsLeft() {
        if (isPremium()) return Integer.MAX_VALUE;
        return Math.max(0, FREE_SKIPS_PER_HOUR - recentSkips().size());
    }

    public boolean canSkip() {
        return skipsLeft() > 0;
    }

    /** Call once every time a skip actually happens. Does nothing for Premium. */
    public synchronized void registerSkip() {
        if (isPremium()) return;
        List<Long> skips = recentSkips();
        skips.add(System.currentTimeMillis());
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < skips.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(skips.get(i));
        }
        prefs.edit().putString(KEY_SKIPS, sb.toString()).apply();
    }

    // ---------- Ads (Free plan) ----------

    public boolean showsAds() {
        return !isPremium();
    }
}
