package com.example.termproject;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.util.TypedValue;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class MainActivity extends AppCompatActivity {

    public static final String PREFS_NAME = "CheckCatAttendancePrefs";
    public static final String KEY_ATTENDED_SET = "attended_lessons_";
    public static final String KEY_LATE_SET = "late_lessons_";
    private static final String KEY_NOTIFIED_OPEN_SET = "notified_open_lessons_";
    private static final String CAMPUSROCK_PACKAGE = "com.bnksystem.bnkscm";

    private TextView tvGreeting, tvStatusBadge, tvActiveTitle, tvActiveInfo, tvDate, tvTimerCount;
    private TextView tvPresentCount, tvLateCount, tvAbsentCount;
    private Button btnCheckIn, btnNavTimetable, btnNavHistory, btnNavProfile;
    private LinearLayout layoutTodayListContainer;
    private CountDownTimer countDownTimer;
    private NotificationHelper notificationHelper;

    private boolean waitingCampusRockResult = false;
    private String pendingTodayKey = null;
    private String pendingLessonKey = null;
    private String pendingSubject = null;
    private String pendingLessonTime = null;
    private AlertDialog confirmDialog = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvGreeting = findViewById(R.id.tvGreeting);
        tvStatusBadge = findViewById(R.id.tvStatusBadge);
        tvActiveTitle = findViewById(R.id.tvActiveTitle);
        tvActiveInfo = findViewById(R.id.tvActiveInfo);
        tvDate = findViewById(R.id.tvDate);
        tvTimerCount = findViewById(R.id.tvTimerCount);
        tvPresentCount = findViewById(R.id.tvPresentCount);
        tvLateCount = findViewById(R.id.tvLateCount);
        tvAbsentCount = findViewById(R.id.tvAbsentCount);
        btnCheckIn = findViewById(R.id.btnCheckIn);
        btnNavTimetable = findViewById(R.id.btnNavTimetable);
        btnNavHistory = findViewById(R.id.btnNavHistory);
        btnNavProfile = findViewById(R.id.btnNavProfile);
        layoutTodayListContainer = findViewById(R.id.layoutTodayListContainer);

        notificationHelper = new NotificationHelper(this);
        checkNotificationPermission();

        syncIncomingUserName(getIntent());

        btnNavTimetable.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, TimeTableListActivity.class);
            startActivity(intent);
        });

        btnNavHistory.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AttendanceHistoryActivity.class);
            startActivity(intent);
        });

        btnNavProfile.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, ProfileActivity.class);
            intent.putExtra("USER_NAME", getCurrentUserName());
            startActivity(intent);
        });
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        syncIncomingUserName(intent);
        updateGreetingText();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateGreetingText();
        refreshMainScreen();

        if (waitingCampusRockResult) {
            waitingCampusRockResult = false;
            showAttendanceConfirmDialog();
        }
    }

    private void showAttendanceConfirmDialog() {
        if (pendingTodayKey == null || pendingLessonKey == null || pendingSubject == null) {
            return;
        }
        if (isFinishing() || isDestroyed()) {
            return;
        }
        if (confirmDialog != null && confirmDialog.isShowing()) {
            confirmDialog.dismiss();
        }

        String subjectName = pendingSubject;
        String targetTodayKey = pendingTodayKey;
        String targetLessonKey = pendingLessonKey;
        String targetLessonTime = pendingLessonTime;

        confirmDialog = new AlertDialog.Builder(this)
                .setTitle("출석 확인 🐱")
                .setMessage("[" + subjectName + "] 출석을 완료했나요?")
                .setCancelable(false)
                .setPositiveButton("네, 출석했어요!", (dialog, which) -> {
                    Calendar now = Calendar.getInstance();
                    long[] window = getAttendanceWindowMillis(now, targetLessonTime);
                    boolean isLateNow = window != null && now.getTimeInMillis() > window[1];

                    if (isLateNow) {
                        markLessonLate(targetTodayKey, targetLessonKey);
                        Toast.makeText(this, "[" + subjectName + "] 지각 출석이 완료되었어요! ⏰", Toast.LENGTH_SHORT).show();
                    } else {
                        markLessonAttended(targetTodayKey, targetLessonKey);
                        Toast.makeText(this, "[" + subjectName + "] 출석이 완료되었어요! 🎉", Toast.LENGTH_SHORT).show();
                    }

                    clearPendingCheckIn();
                    refreshMainScreen();
                })
                .setNegativeButton("아니오", (dialog, which) -> {
                    clearPendingCheckIn();
                    Toast.makeText(this, "출석 완료로 처리되지 않았어요. 다시 시도해 주세요!", Toast.LENGTH_SHORT).show();
                    refreshMainScreen();
                })
                .create();

        confirmDialog.show();
    }

    private void clearPendingCheckIn() {
        pendingTodayKey = null;
        pendingLessonKey = null;
        pendingSubject = null;
        pendingLessonTime = null;
    }

    private void syncIncomingUserName(Intent intent) {
        if (intent == null) return;
        String incomingName = intent.getStringExtra("USER_NAME");
        if (incomingName != null && !incomingName.trim().isEmpty() && !incomingName.trim().equals("사용자")) {
            SharedPreferences userPrefs = getSharedPreferences(ProfileActivity.USER_PREFS, MODE_PRIVATE);
            userPrefs.edit().putString(ProfileActivity.KEY_USER_NAME, incomingName.trim()).apply();
        }
    }

    private String getCurrentUserName() {
        SharedPreferences userPrefs = getSharedPreferences(ProfileActivity.USER_PREFS, MODE_PRIVATE);
        String savedName = userPrefs.getString(ProfileActivity.KEY_USER_NAME, "");
        if (savedName != null && !savedName.trim().isEmpty()) {
            return savedName.trim();
        }
        String intentName = getIntent().getStringExtra("USER_NAME");
        if (intentName != null && !intentName.trim().isEmpty()) {
            return intentName.trim();
        }
        return "사용자";
    }

    private void updateGreetingText() {
        tvGreeting.setText(getCurrentUserName() + " 님, 출석 잊지마세요!");
    }

    private boolean isNotificationEnabled() {
        SharedPreferences userPrefs = getSharedPreferences(ProfileActivity.USER_PREFS, MODE_PRIVATE);
        return userPrefs.getBoolean(ProfileActivity.KEY_NOTI_ENABLED, true);
    }

    private void sendNotificationIfEnabled(int id, String title, String message) {
        if (isNotificationEnabled()) {
            notificationHelper.sendNotification(id, title, message);
        }
    }

    private void refreshMainScreen() {
        Calendar now = Calendar.getInstance();
        Date currentDateObj = now.getTime();

        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy년 M월 d일 EEEE", Locale.KOREAN);
        tvDate.setText(dateFormat.format(currentDateObj));

        SimpleDateFormat dayFormat = new SimpleDateFormat("E요일", Locale.KOREAN);
        String todayDayOfWeek = dayFormat.format(currentDateObj);

        SimpleDateFormat keyDateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.KOREAN);
        String todayKey = keyDateFormat.format(currentDateObj);

        List<TimetableManager.Lesson> allLessons = TimetableManager.getLessons(this);
        List<TimetableManager.Lesson> todayLessons = new ArrayList<>();

        for (TimetableManager.Lesson lesson : allLessons) {
            if (lesson.day != null && lesson.day.trim().equals(todayDayOfWeek)
                    && !TimetableManager.hasConflict(todayLessons, lesson)) {
                todayLessons.add(lesson);
            }
        }

        todayLessons.sort(Comparator.comparingInt(l -> parseStartMinutes(l.time)));

        updateAttendanceSummary(todayKey, todayLessons, now);
        displayTodayLessons(todayKey, todayLessons);
        selectAndBindTargetLesson(todayKey, todayLessons, now);

        AttendanceAlarmScheduler.scheduleUpcomingAlarms(this);
    }

    private void selectAndBindTargetLesson(String todayKey, List<TimetableManager.Lesson> todayLessons, Calendar now) {
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }

        if (todayLessons.isEmpty()) {
            tvStatusBadge.setText("오늘 수업 없음");
            tvActiveTitle.setText("오늘 예정된 수업 없음");
            tvActiveInfo.setText("등록된 시간표를 확인해 보세요!");
            tvTimerCount.setText("--:--");
            btnCheckIn.setText("수업이 없는 날이에요 ☕");
            btnCheckIn.setEnabled(false);
            return;
        }

        long nowMillis = now.getTimeInMillis();
        TimetableManager.Lesson activeWindowLesson = null;
        TimetableManager.Lesson nextUpcomingLesson = null;

        for (TimetableManager.Lesson lesson : todayLessons) {
            long[] window = getAttendanceWindowMillis(now, lesson.time);
            if (window == null) continue;
            long openMillis = window[0];
            long lateDeadlineMillis = window[2];

            if (nowMillis >= openMillis && nowMillis <= lateDeadlineMillis) {
                activeWindowLesson = lesson;
                break;
            } else if (nowMillis < openMillis && nextUpcomingLesson == null) {
                nextUpcomingLesson = lesson;
            }
        }

        TimetableManager.Lesson targetLesson;
        if (activeWindowLesson != null) {
            targetLesson = activeWindowLesson;
        } else if (nextUpcomingLesson != null) {
            targetLesson = nextUpcomingLesson;
        } else {
            targetLesson = todayLessons.get(todayLessons.size() - 1);
        }

        tvActiveTitle.setText(targetLesson.subject);
        tvActiveInfo.setText(targetLesson.time + " • " + targetLesson.location);
        startAttendanceTimer(todayKey, targetLesson, now);
    }

    private void startAttendanceTimer(String todayKey, TimetableManager.Lesson lesson, Calendar now) {
        long[] window = getAttendanceWindowMillis(now, lesson.time);
        if (window == null) {
            tvStatusBadge.setText("시간 확인 필요");
            tvTimerCount.setText("--:--");
            btnCheckIn.setText("출석 체크하기");
            btnCheckIn.setEnabled(false);
            return;
        }

        long openTimeMillis = window[0];
        long presentDeadlineMillis = window[1];
        long lateDeadlineMillis = window[2];
        long currentTimeMillis = now.getTimeInMillis();
        String lessonUniqueKey = buildLessonKey(lesson);

        if (isLessonAttended(todayKey, lessonUniqueKey)) {
            tvStatusBadge.setText("출석 완료 ✨");
            tvTimerCount.setText("완료");
            btnCheckIn.setText("출석 완료되었어요 ✅");
            btnCheckIn.setEnabled(false);
            return;
        }

        if (isLessonLate(todayKey, lessonUniqueKey)) {
            tvStatusBadge.setText("지각 처리됨 ⏰");
            tvTimerCount.setText("지각");
            btnCheckIn.setText("지각 출석 완료되었어요 ⏰");
            btnCheckIn.setEnabled(false);
            return;
        }

        if (currentTimeMillis < openTimeMillis) {
            tvStatusBadge.setText("아직 출석 시간이 아니에요");
            tvTimerCount.setText("시작 전");
            btnCheckIn.setText("수업 10분 전부터 가능해요");
            btnCheckIn.setEnabled(false);

        } else if (currentTimeMillis <= presentDeadlineMillis) {
            long diffMillis = presentDeadlineMillis - currentTimeMillis;
            tvStatusBadge.setText("출석 인정 시간 진행 중!");

            if (!hasNotifiedOpen(todayKey, lessonUniqueKey)) {
                markNotifiedOpen(todayKey, lessonUniqueKey);
                sendNotificationIfEnabled(
                        1001,
                        "출석 체크 시간이에요! 🐱",
                        lesson.subject + " 수업 출석 인정 시간(시작 전후 10분)이 시작되었습니다."
                );
            }

            countDownTimer = new CountDownTimer(diffMillis, 1000) {
                @Override
                public void onTick(long millisUntilFinished) {
                    long minutes = (millisUntilFinished / 1000) / 60;
                    long seconds = (millisUntilFinished / 1000) % 60;
                    tvTimerCount.setText(String.format(Locale.KOREAN, "%02d:%02d", minutes, seconds));
                    btnCheckIn.setText("출석 체크하기");
                    btnCheckIn.setEnabled(true);
                }

                @Override
                public void onFinish() {
                    refreshMainScreen();
                }
            }.start();

            btnCheckIn.setOnClickListener(v -> handleCheckInClick(todayKey, lesson, lessonUniqueKey));

        } else if (currentTimeMillis <= lateDeadlineMillis) {
            long diffMillis = lateDeadlineMillis - currentTimeMillis;
            tvStatusBadge.setText("지각 인정 시간 진행 중 ⏰");

            countDownTimer = new CountDownTimer(diffMillis, 1000) {
                @Override
                public void onTick(long millisUntilFinished) {
                    long minutes = (millisUntilFinished / 1000) / 60;
                    long seconds = (millisUntilFinished / 1000) % 60;
                    tvTimerCount.setText(String.format(Locale.KOREAN, "%02d:%02d", minutes, seconds));
                    btnCheckIn.setText("지각 출석 체크하기");
                    btnCheckIn.setEnabled(true);
                }

                @Override
                public void onFinish() {
                    tvTimerCount.setText("00:00");
                    tvStatusBadge.setText("출석 인정 시간 종료");
                    btnCheckIn.setText("출석 마감됨");
                    btnCheckIn.setEnabled(false);

                    if (!isLessonAttended(todayKey, lessonUniqueKey) && !isLessonLate(todayKey, lessonUniqueKey)) {
                        sendNotificationIfEnabled(
                                1002,
                                "출석 마감 🚨",
                                lesson.subject + " 수업 출석·지각 인정 시간이 종료되었습니다."
                        );
                        refreshMainScreen();
                    }
                }
            }.start();

            btnCheckIn.setOnClickListener(v -> handleCheckInClick(todayKey, lesson, lessonUniqueKey));

        } else {
            tvStatusBadge.setText("출석 시간 마감");
            tvTimerCount.setText("00:00");
            btnCheckIn.setText("출석 시간이 지났어요");
            btnCheckIn.setEnabled(false);
        }
    }

    private void handleCheckInClick(String todayKey, TimetableManager.Lesson lesson, String lessonUniqueKey) {
        Intent launchIntent = getPackageManager().getLaunchIntentForPackage(CAMPUSROCK_PACKAGE);
        if (launchIntent == null) {
            waitingCampusRockResult = false;
            clearPendingCheckIn();
            Toast.makeText(this, "앱이 설치되어 있지 않아요. 먼저 설치해 주세요!", Toast.LENGTH_SHORT).show();
            return;
        }

        pendingTodayKey = todayKey;
        pendingLessonKey = lessonUniqueKey;
        pendingSubject = lesson.subject;
        pendingLessonTime = lesson.time;
        waitingCampusRockResult = true;

        launchCampusRockApp();
    }

    private void launchCampusRockApp() {
        try {
            Intent launchIntent = getPackageManager().getLaunchIntentForPackage(CAMPUSROCK_PACKAGE);
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(launchIntent);
            } else {
                waitingCampusRockResult = false;
                clearPendingCheckIn();
                Toast.makeText(this, "런처 인텐트를 찾지 못했어요: " + CAMPUSROCK_PACKAGE, Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            waitingCampusRockResult = false;
            clearPendingCheckIn();
            Toast.makeText(this, "앱 실행 오류: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void updateAttendanceSummary(String todayKey, List<TimetableManager.Lesson> todayLessons, Calendar now) {
        int presentCount = 0;
        int lateCount = 0;
        int absentCount = 0;
        long nowMillis = now.getTimeInMillis();

        for (TimetableManager.Lesson lesson : todayLessons) {
            String key = buildLessonKey(lesson);
            if (isLessonAttended(todayKey, key)) {
                presentCount++;
            } else if (isLessonLate(todayKey, key)) {
                lateCount++;
            } else {
                long[] window = getAttendanceWindowMillis(now, lesson.time);
                if (window != null && nowMillis > window[2]) {
                    absentCount++;
                }
            }
        }

        tvPresentCount.setText(String.valueOf(presentCount));
        tvLateCount.setText(String.valueOf(lateCount));
        tvAbsentCount.setText(String.valueOf(absentCount));
    }

    private void displayTodayLessons(String todayKey, List<TimetableManager.Lesson> todayLessons) {
        if (layoutTodayListContainer == null) return;
        layoutTodayListContainer.removeAllViews();

        if (todayLessons.isEmpty()) {
            TextView tvEmpty = new TextView(this);
            tvEmpty.setText("오늘 등록된 수업이 없어요");
            tvEmpty.setTextSize(13);
            tvEmpty.setTextColor(Color.parseColor("#888888"));
            tvEmpty.setGravity(android.view.Gravity.CENTER);
            tvEmpty.setPadding(0, 30, 0, 30);
            layoutTodayListContainer.addView(tvEmpty);
            return;
        }

        for (TimetableManager.Lesson lesson : todayLessons) {
            String key = buildLessonKey(lesson);
            boolean attended = isLessonAttended(todayKey, key);
            boolean late = isLessonLate(todayKey, key);

            CardView card = new CardView(this);
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            cardParams.setMargins(0, 0, 0, 12);
            card.setLayoutParams(cardParams);
            card.setRadius(dpToPx(12));

            if (attended) {
                card.setCardBackgroundColor(Color.parseColor("#E6F0DF"));
            } else if (late) {
                card.setCardBackgroundColor(Color.parseColor("#FFF4E0"));
            } else {
                card.setCardBackgroundColor(Color.parseColor("#F3F6EF"));
            }
            card.setCardElevation(0);

            LinearLayout itemLayout = new LinearLayout(this);
            itemLayout.setOrientation(LinearLayout.VERTICAL);
            itemLayout.setPadding(dpToPx(14), dpToPx(14), dpToPx(14), dpToPx(14));

            TextView tvTitle = new TextView(this);
            if (attended) {
                tvTitle.setText(lesson.subject + "  •  출석 완료 ✅");
            } else if (late) {
                tvTitle.setText(lesson.subject + "  •  지각 ⏰");
            } else {
                tvTitle.setText(lesson.subject);
            }
            tvTitle.setTextSize(15);
            tvTitle.setTypeface(null, Typeface.BOLD);
            tvTitle.setTextColor(Color.parseColor("#28372E"));

            TextView tvSub = new TextView(this);
            tvSub.setText(lesson.time + " | " + lesson.location);
            tvSub.setTextSize(12);
            tvSub.setTextColor(Color.parseColor("#5A6554"));
            tvSub.setPadding(0, dpToPx(3), 0, 0);

            itemLayout.addView(tvTitle);
            itemLayout.addView(tvSub);
            card.addView(itemLayout);

            layoutTodayListContainer.addView(card);
        }
    }

    // [0]: 출석 시작(수업 10분 전), [1]: 정상 출석 마감(수업 10분 후), [2]: 지각 마감(수업 20분 후)
    private long[] getAttendanceWindowMillis(Calendar baseNow, String timeStr) {
        try {
            String startTimeOnly = timeStr.split(" ")[0];
            String[] parts = startTimeOnly.split(":");
            int classHour = Integer.parseInt(parts[0]);
            int classMinute = Integer.parseInt(parts[1]);

            Calendar classCalendar = (Calendar) baseNow.clone();
            classCalendar.set(Calendar.HOUR_OF_DAY, classHour);
            classCalendar.set(Calendar.MINUTE, classMinute);
            classCalendar.set(Calendar.SECOND, 0);
            classCalendar.set(Calendar.MILLISECOND, 0);

            long openMillis = classCalendar.getTimeInMillis() - (10L * 60L * 1000L);
            long presentDeadlineMillis = classCalendar.getTimeInMillis() + (10L * 60L * 1000L);
            long lateDeadlineMillis = classCalendar.getTimeInMillis() + (20L * 60L * 1000L);
            return new long[]{openMillis, presentDeadlineMillis, lateDeadlineMillis};
        } catch (Exception e) {
            return null;
        }
    }

    private int parseStartMinutes(String timeStr) {
        try {
            String startTimeOnly = timeStr.split(" ")[0];
            String[] parts = startTimeOnly.split(":");
            return Integer.parseInt(parts[0]) * 60 + Integer.parseInt(parts[1]);
        } catch (Exception e) {
            return Integer.MAX_VALUE;
        }
    }

    private String buildLessonKey(TimetableManager.Lesson lesson) {
        return (lesson.day != null ? lesson.day : "") + "_" +
                (lesson.time != null ? lesson.time : "") + "_" +
                (lesson.subject != null ? lesson.subject : "");
    }

    private boolean isLessonAttended(String todayKey, String lessonKey) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        Set<String> set = prefs.getStringSet(KEY_ATTENDED_SET + todayKey, null);
        return set != null && set.contains(lessonKey);
    }

    private void markLessonAttended(String todayKey, String lessonKey) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        Set<String> existing = prefs.getStringSet(KEY_ATTENDED_SET + todayKey, null);
        Set<String> updated = existing != null ? new HashSet<>(existing) : new HashSet<>();
        updated.add(lessonKey);
        prefs.edit().putStringSet(KEY_ATTENDED_SET + todayKey, updated).apply();
    }

    private boolean isLessonLate(String todayKey, String lessonKey) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        Set<String> set = prefs.getStringSet(KEY_LATE_SET + todayKey, null);
        return set != null && set.contains(lessonKey);
    }

    private void markLessonLate(String todayKey, String lessonKey) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        Set<String> existing = prefs.getStringSet(KEY_LATE_SET + todayKey, null);
        Set<String> updated = existing != null ? new HashSet<>(existing) : new HashSet<>();
        updated.add(lessonKey);
        prefs.edit().putStringSet(KEY_LATE_SET + todayKey, updated).apply();
    }

    private boolean hasNotifiedOpen(String todayKey, String lessonKey) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        Set<String> set = prefs.getStringSet(KEY_NOTIFIED_OPEN_SET + todayKey, null);
        return set != null && set.contains(lessonKey);
    }

    private void markNotifiedOpen(String todayKey, String lessonKey) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        Set<String> existing = prefs.getStringSet(KEY_NOTIFIED_OPEN_SET + todayKey, null);
        Set<String> updated = existing != null ? new HashSet<>(existing) : new HashSet<>();
        updated.add(lessonKey);
        prefs.edit().putStringSet(KEY_NOTIFIED_OPEN_SET + todayKey, updated).apply();
    }

    private void checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }
    }

    private int dpToPx(int dp) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics()
        );
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (confirmDialog != null && confirmDialog.isShowing()) {
            confirmDialog.dismiss();
        }
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
    }
}