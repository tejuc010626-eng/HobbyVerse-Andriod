package com.example.hobbyverse.utils;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Calendar-date helpers. All dates are local-timezone "yyyy-MM-dd" strings, which sort
 * and compare correctly as text in SQLite. Weeks start on Monday.
 */
public final class DateUtils {

    public static final String DB_PATTERN = "yyyy-MM-dd";
    private static final long DAY_MS = 24L * 60L * 60L * 1000L;

    private DateUtils() {
    }

    private static SimpleDateFormat dbFormat() {
        SimpleDateFormat f = new SimpleDateFormat(DB_PATTERN, Locale.US);
        f.setTimeZone(TimeZone.getDefault());
        f.setLenient(false);
        return f;
    }

    /** Today's local date. */
    public static String today() {
        return toDbDate(System.currentTimeMillis());
    }

    public static String toDbDate(long epochMillis) {
        return dbFormat().format(new Date(epochMillis));
    }

    public static String toDbDate(Calendar cal) {
        return dbFormat().format(cal.getTime());
    }

    /** Parses a db date into a Calendar at local noon (DST-safe arithmetic), or null if invalid. */
    public static Calendar parse(String dbDate) {
        if (dbDate == null) return null;
        try {
            Date d = dbFormat().parse(dbDate);
            if (d == null) return null;
            Calendar c = Calendar.getInstance();
            c.setTime(d);
            c.set(Calendar.HOUR_OF_DAY, 12);
            c.set(Calendar.MINUTE, 0);
            c.set(Calendar.SECOND, 0);
            c.set(Calendar.MILLISECOND, 0);
            return c;
        } catch (ParseException e) {
            return null;
        }
    }

    public static boolean isValid(String dbDate) {
        return parse(dbDate) != null;
    }

    public static String addDays(String dbDate, int days) {
        Calendar c = parse(dbDate);
        if (c == null) return dbDate;
        c.add(Calendar.DAY_OF_MONTH, days);
        return toDbDate(c);
    }

    /** Whole calendar days from {@code from} to {@code to} (positive if to is later). */
    public static int daysBetween(String from, String to) {
        Calendar a = parse(from);
        Calendar b = parse(to);
        if (a == null || b == null) return Integer.MAX_VALUE;
        return (int) Math.round((b.getTimeInMillis() - a.getTimeInMillis()) / (double) DAY_MS);
    }

    /** Monday of the week containing the given date. */
    public static String startOfWeek(String dbDate) {
        Calendar c = parse(dbDate);
        if (c == null) return dbDate;
        int dow = c.get(Calendar.DAY_OF_WEEK);            // Sunday=1 ... Saturday=7
        int offsetFromMonday = (dow + 5) % 7;             // Monday=0 ... Sunday=6
        c.add(Calendar.DAY_OF_MONTH, -offsetFromMonday);
        return toDbDate(c);
    }

    public static String endOfWeek(String dbDate) {
        return addDays(startOfWeek(dbDate), 6);
    }

    public static String startOfMonth(String dbDate) {
        Calendar c = parse(dbDate);
        if (c == null) return dbDate;
        c.set(Calendar.DAY_OF_MONTH, 1);
        return toDbDate(c);
    }

    public static String endOfMonth(String dbDate) {
        Calendar c = parse(dbDate);
        if (c == null) return dbDate;
        c.set(Calendar.DAY_OF_MONTH, c.getActualMaximum(Calendar.DAY_OF_MONTH));
        return toDbDate(c);
    }

    /** "12 Mar 2026" */
    public static String formatDisplay(String dbDate) {
        Calendar c = parse(dbDate);
        if (c == null) return dbDate == null ? "" : dbDate;
        return new SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(c.getTime());
    }

    /** "12 Mar" */
    public static String formatShort(String dbDate) {
        Calendar c = parse(dbDate);
        if (c == null) return dbDate == null ? "" : dbDate;
        return new SimpleDateFormat("d MMM", Locale.getDefault()).format(c.getTime());
    }

    /** "Saturday, 12 December" */
    public static String formatHeaderDate() {
        return new SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(new Date());
    }

    /** Time-of-day greeting based on the local clock. */
    public static String greeting() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour >= 5 && hour < 12) return "Good morning";
        if (hour >= 12 && hour < 17) return "Good afternoon";
        return "Good evening";
    }

    /** "1h 25m", "40m", "0m" */
    public static String formatDuration(long seconds) {
        long totalMinutes = Math.max(0, seconds) / 60;
        long h = totalMinutes / 60;
        long m = totalMinutes % 60;
        if (h == 0) return m + "m";
        if (m == 0) return h + "h";
        return h + "h " + m + "m";
    }

    /** Hours with one decimal, e.g. "12.5". */
    public static String formatHours(long seconds) {
        double hours = Math.max(0, seconds) / 3600.0;
        if (hours == Math.floor(hours)) return String.valueOf((long) hours);
        return String.format(Locale.US, "%.1f", hours);
    }

    /** Stopwatch format "HH:MM:SS". */
    public static String formatClock(long millis) {
        long totalSeconds = Math.max(0, millis) / 1000;
        long h = totalSeconds / 3600;
        long m = (totalSeconds % 3600) / 60;
        long s = totalSeconds % 60;
        return String.format(Locale.US, "%02d:%02d:%02d", h, m, s);
    }
}
