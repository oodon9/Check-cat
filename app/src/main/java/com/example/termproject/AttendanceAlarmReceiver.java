package com.example.termproject;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

public class AttendanceAlarmReceiver extends BroadcastReceiver {

    public static final String EXTRA_SUBJECT = "extra_subject";
    public static final String EXTRA_TIME = "extra_time";
    public static final String EXTRA_NOTI_ID = "extra_noti_id";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) return;

        SharedPreferences userPrefs = context.getSharedPreferences(ProfileActivity.USER_PREFS, Context.MODE_PRIVATE);
        boolean notiEnabled = userPrefs.getBoolean(ProfileActivity.KEY_NOTI_ENABLED, true);
        if (!notiEnabled) {
            return;
        }

        String subject = intent.getStringExtra(EXTRA_SUBJECT);
        String time = intent.getStringExtra(EXTRA_TIME);
        int notiId = intent.getIntExtra(EXTRA_NOTI_ID, 2001);

        if (subject == null || subject.trim().isEmpty()) {
            subject = "수업";
        }

        String body = (time != null && !time.trim().isEmpty())
                ? subject + " (" + time + ") 출석 인정 시간이 시작되었습니다!"
                : subject + " 수업 출석 인정 시간(시작 전후 10분)이 시작되었습니다.";

        NotificationHelper helper = new NotificationHelper(context);
        helper.sendNotification(notiId, "출석 체크 시간이에요! 🐱", body);
    }
}