package fr.carnet;

import android.app.ActionBar;
import android.app.Activity;
import android.content.Context;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** Couleurs, tailles et petits outils d'affichage partagés. */
final class Ui {
    static final int PRIMARY = 0xFFAD1457;
    static final int PRIMARY_DARK = 0xFF880E4F;
    static final int BG = 0xFFF6F3F4;
    static final int CARD = 0xFFFFFFFF;
    static final int TEXT = 0xFF1C1C1E;
    static final int SUB = 0xFF6B6F7B;

    private Ui() { }

    static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    static GradientDrawable round(int color, float radiusPx) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radiusPx);
        return g;
    }

    static void styleBar(Activity a) {
        ActionBar bar = a.getActionBar();
        if (bar != null) bar.setBackgroundDrawable(new ColorDrawable(PRIMARY));
        a.getWindow().setStatusBarColor(PRIMARY_DARK);
    }

    static final SimpleDateFormat DATE = new SimpleDateFormat("EEE d MMM yyyy", Locale.FRANCE);
    static final SimpleDateFormat TIME = new SimpleDateFormat("HH:mm", Locale.FRANCE);
    static final SimpleDateFormat DATETIME = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE);

    static String date(long ts) {
        String s = DATE.format(new Date(ts));
        return s.substring(0, 1).toUpperCase(Locale.FRANCE) + s.substring(1);
    }

    static String time(long ts) {
        return TIME.format(new Date(ts));
    }

    static long startOfWeek(long ts) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ts);
        c.setFirstDayOfWeek(Calendar.MONDAY);
        c.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    static long startOfMonth(long ts) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ts);
        c.set(Calendar.DAY_OF_MONTH, 1);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }
}
