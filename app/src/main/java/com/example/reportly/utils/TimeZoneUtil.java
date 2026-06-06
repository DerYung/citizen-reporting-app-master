package com.example.reportly.utils;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Utility class for consistent timezone handling across the app.
 * Uses Malaysia timezone (Asia/Kuala_Lumpur, UTC+8).
 */
public class TimeZoneUtil {
    
    public static final String MALAYSIA_TIMEZONE_ID = "Asia/Kuala_Lumpur";
    public static final TimeZone MALAYSIA_TIMEZONE = TimeZone.getTimeZone(MALAYSIA_TIMEZONE_ID);
    
    /**
     * Get a Calendar instance set to Malaysia timezone.
     */
    public static Calendar getMalaysiaCalendar() {
        return Calendar.getInstance(MALAYSIA_TIMEZONE);
    }
    
    /**
     * Get a SimpleDateFormat with Malaysia timezone.
     * @param pattern The date format pattern (e.g., "dd MMM yyyy")
     */
    public static SimpleDateFormat getMalaysiaDateFormat(String pattern) {
        SimpleDateFormat sdf = new SimpleDateFormat(pattern, Locale.getDefault());
        sdf.setTimeZone(MALAYSIA_TIMEZONE);
        return sdf;
    }
    
    /**
     * Get a SimpleDateFormat with Malaysia timezone and specific locale.
     * @param pattern The date format pattern
     * @param locale The locale to use
     */
    public static SimpleDateFormat getMalaysiaDateFormat(String pattern, Locale locale) {
        SimpleDateFormat sdf = new SimpleDateFormat(pattern, locale);
        sdf.setTimeZone(MALAYSIA_TIMEZONE);
        return sdf;
    }
}
