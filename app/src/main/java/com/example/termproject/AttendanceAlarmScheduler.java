package com.example.termproject;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

public class AttendanceAlarmScheduler {

    private static final int MAX_SCHEDULED_ALARMS = 30;

    public static void scheduleUpcomingAlarms(Context context) {
        if (context == null) return;

        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        // 기존 예약 알람 정리
        cancelScheduledAlarms(context, alarmManager);

        SharedPreferencesNotiCheck notiCheck = () -> {
            android.content.SharedPreferences prefs =
                    context.getSharedPreferences(ProfileActivity.USER_PREFS, Context.MODE_PRIVATE);
            return prefs.getBoolean(ProfileActivity.KEY_NOTI_ENABLED, true);
        };
        if (!notiCheck.isEnabled()) {
            return;
        }

        List<TimetableManager.Lesson> lessons = TimetableManager.getLessons(context);
        if (lessons == null || lessons.isEmpty()) return;

        TimeZone seoulZone = TimeZone.getTimeZone("Asia/Seoul");
        Calendar now = Calendar.getInstance(seoulZone, Locale.KOREAN);
        long nowMillis = now.getTimeInMillis();

        int scheduledCount = 0;

        // 앞으로 7일치 요일 중 출석 시작 시각(수업 10분 전)이 아직 안 지난 알람 예약
        for (int dayOffset = 0; dayOffset < 7 && scheduledCount < MAX_SCHEDULED_ALARMS; dayOffset++) {
            Calendar targetDay = (Calendar) now.clone();
            targetDay.add(Calendar.DAY_OF_YEAR, dayOffset);
            String targetDayLabel = getKoreanDayLabel(targetDay.get(Calendar.DAY_OF_WEEK));

            for (TimetableManager.Lesson lesson : lessons) {
                if (scheduledCount >= MAX_SCHEDULED_ALARMS) break;
                if (lesson.day == null || !lesson.day.trim().equals(targetDayLabel)) continue;

                Long openMillis = computeOpenMillis(targetDay, lesson.time);
                if (openMillis == null || openMillis <= nowMillis) continue;

                int requestCode = buildRequestCode(dayOffset, lesson);
                PendingIntent pendingIntent = createAlarmPendingIntent(context, lesson, requestCode, true);

                setExactOrInexactAlarm(alarmManager, openMillis, pendingIntent);
                scheduledCount++;
            }
        }
    }

    public static void cancelAll(Context context) {
        if (context == null) return;
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager != null) {
            cancelScheduledAlarms(context, alarmManager);
        }
    }

    private static void cancelScheduledAlarms(Context context, AlarmManager alarmManager) {
        List<TimetableManager.Lesson> lessons = TimetableManager.getLessons(context);
        if (lessons == null) return;

        for (int dayOffset = 0; dayOffset < 7; dayOffset++) {
            for (TimetableManager.Lesson lesson : lessons) {
                int requestCode = buildRequestCode(dayOffset, lesson);
                PendingIntent pendingIntent = createAlarmPendingIntent(context, lesson, requestCode, false);
                if (pendingIntent != null) {
                    alarmManager.cancel(pendingIntent);
                    pendingIntent.cancel();
                }
            }
        }
    }

    private static PendingIntent createAlarmPendingIntent(
            Context context,
            TimetableManager.Lesson lesson,
            int requestCode,
            boolean createNew
    ) {
        Intent intent = new Intent(context, AttendanceAlarmReceiver.class);
        intent.putExtra(AttendanceAlarmReceiver.EXTRA_SUBJECT, lesson.subject);
        intent.putExtra(AttendanceAlarmReceiver.EXTRA_TIME, lesson.time);
        intent.putExtra(AttendanceAlarmReceiver.EXTRA_NOTI_ID, 2000 + (Math.abs(requestCode) % 500));

        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        if (!createNew) {
            flags |= PendingIntent.FLAG_NO_CREATE;
        }
        return PendingIntent.getBroadcast(context, requestCode, intent, flags);
    }

    private static void setExactOrInexactAlarm(AlarmManager alarmManager, long triggerAtMillis, PendingIntent operation) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation);
                    return;
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation);
                return;
            }
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation);
        } catch (SecurityException e) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation);
        }
    }

    private static Long computeOpenMillis(Calendar baseDay, String timeStr) {
        if (timeStr == null || timeStr.trim().isEmpty()) return null;
        try {
            String startTimeOnly = timeStr.trim().split("\\s+")[0];
            String[] parts = startTimeOnly.split(":");
            int hour = Integer.parseInt(parts[0]);
            int minute = Integer.parseInt(parts[1]);

            Calendar cal = (Calendar) baseDay.clone();
            cal.set(Calendar.HOUR_OF_DAY, hour);
            cal.set(Calendar.MINUTE, minute);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);

            // 수업 시작 10분 전부터 출석 인정 시작
            return cal.getTimeInMillis() - (10L * 60L * 1000L);
        } catch (Exception e) {
            return null;
        }
    }

    private static String getKoreanDayLabel(int calendarDayOfWeek) {
        switch (calendarDayOfWeek) {
            case Calendar.SUNDAY:
                return "일요일";
            case Calendar.MONDAY:
                return "월요일";
            case Calendar.TUESDAY:
                return "화요일";
            case Calendar.WEDNESDAY:
                return "수요일";
            case Calendar.THURSDAY:
                return "목요일";
            case Calendar.FRIDAY:
                return "금요일";
            case Calendar.SATURDAY:
                return "토요일";
            default:
                return "";
        }
    }

    private static int buildRequestCode(int dayOffset, TimetableManager.Lesson lesson) {
        String raw = dayOffset + "_" +
                (lesson.day != null ? lesson.day : "") + "_" +
                (lesson.time != null ? lesson.time : "") + "_" +
                (lesson.subject != null ? lesson.subject : "");
        return raw.hashCode();
    }

    @FunctionalInterface
    private interface SharedPreferencesNotiCheck {
        boolean isEnabled();
    }
}