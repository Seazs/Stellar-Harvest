package com.stellarharvest.util;

import java.util.Locale;

public final class Format {
    private static final String[] SUFFIXES = {"", "k", "M", "G", "T", "P", "E"};

    private Format() {}

    /** 1234567 -> "1.23M". */
    public static String compact(double value) {
        int i = 0;
        while (Math.abs(value) >= 1000 && i < SUFFIXES.length - 1) {
            value /= 1000;
            i++;
        }
        if (i == 0) return value == Math.floor(value) ? String.valueOf((long) value) : String.format(Locale.ROOT, "%.2f", value);
        return String.format(Locale.ROOT, value >= 100 ? "%.0f%s" : value >= 10 ? "%.1f%s" : "%.2f%s", value, SUFFIXES[i]);
    }

    /** Items/second as a readable rate ("3.20/s", "12.0/min"). */
    public static String rate(double perSecond) {
        if (perSecond <= 0) return "0/s";
        if (perSecond < 1) return compact(Math.round(perSecond * 60 * 100) / 100.0) + "/min";
        return compact(Math.round(perSecond * 100) / 100.0) + "/s";
    }
}
