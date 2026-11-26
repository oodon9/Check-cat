package com.example.termproject;

import android.content.Intent;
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

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private TextView tvGreeting, tvActiveTitle, tvActiveInfo, tvDate, tvTimerCount;
    private Button btnCheckIn, btnNavTimetable;
    private LinearLayout layoutTodayListContainer;
    private CountDownTimer countDownTimer;
    private NotificationHelper notificationHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvGreeting = findViewById(R.id.tvGreeting);
        tvActiveTitle = findViewById(R.id.tvActiveTitle);
        tvActiveInfo = findViewById(R.id.tvActiveInfo);
        tvDate = findViewById(R.id.tvDate);
        tvTimerCount = findViewById(R.id.tvTimerCount);
        btnCheckIn = findViewById(R.id.btnCheckIn);
        btnNavTimetable = findViewById(R.id.btnNavTimetable);
        layoutTodayListContainer = findViewById(R.id.layoutTodayListContainer);

        notificationHelper = new NotificationHelper(this);
        checkNotificationPermission();

        btnNavTimetable.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, TimeTableListActivity.class);
            startActivity(intent);
        });

        String userName = getIntent().getStringExtra("USER_NAME");
        if (userName == null) userName = "사용자";
        tvGreeting.setText(userName + " 님, 출석 잊지마세요!");
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateDateAndTimetable();
        displayTodayLessons();
    }

    private void updateDateAndTimetable() {
        Calendar now = Calendar.getInstance();
        Date currentDateObj = now.getTime();

        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy년 M월 d일 EEEE", Locale.KOREAN);
        tvDate.setText(dateFormat.format(currentDateObj));

        SimpleDateFormat dayFormat = new SimpleDateFormat("E요일", Locale.KOREAN);
        String todayDayOfWeek = dayFormat.format(currentDateObj);

        List<TimetableManager.Lesson> lessons = TimetableManager.getLessons(this);
        TimetableManager.Lesson targetLesson = null;

        // 💡 오늘 수업 중 현재 시간 기준 가장 알맞은(또는 다가오는) 수업 찾기 혹은 첫 수업 연결
        for (TimetableManager.Lesson lesson : lessons) {
            if (lesson.day != null && lesson.day.trim().equals(todayDayOfWeek)) {
                targetLesson = lesson;
                break;
            }
        }

        if (targetLesson != null) {
            tvActiveTitle.setText(targetLesson.subject);
            tvActiveInfo.setText(targetLesson.time + " • " + targetLesson.location);
            startAttendanceTimer(targetLesson.time, targetLesson.location, targetLesson.subject);
        } else {
            tvActiveTitle.setText("오늘 예정된 수업 없음");
            tvActiveInfo.setText("등록된 시간표를 확인해 보세요!");
            tvTimerCount.setText("--:--");
            btnCheckIn.setText("수업이 없는 날이에요 ☕");
            btnCheckIn.setEnabled(false);
        }
    }

    private void displayTodayLessons() {
        if (layoutTodayListContainer == null) return;
        layoutTodayListContainer.removeAllViews();

        List<TimetableManager.Lesson> allLessons = TimetableManager.getLessons(this);
        Calendar now = Calendar.getInstance();
        SimpleDateFormat dayFormat = new SimpleDateFormat("E요일", Locale.KOREAN);
        String todayDayOfWeek = dayFormat.format(now.getTime());

        List<TimetableManager.Lesson> todayLessons = new ArrayList<>();
        for (TimetableManager.Lesson lesson : allLessons) {
            if (lesson.day != null && lesson.day.trim().equals(todayDayOfWeek)) {
                todayLessons.add(lesson);
            }
        }

        if (todayLessons.isEmpty()) {
            TextView tvEmpty = new TextView(this);
            tvEmpty.setText("오늘 등록된 수업이 없어요! ☕️");
            tvEmpty.setTextSize(13);
            tvEmpty.setTextColor(Color.parseColor("#888888"));
            tvEmpty.setGravity(android.view.Gravity.CENTER);
            tvEmpty.setPadding(0, 30, 0, 30);
            layoutTodayListContainer.addView(tvEmpty);
            return;
        }

        for (TimetableManager.Lesson lesson : todayLessons) {
            CardView card = new CardView(this);
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            cardParams.setMargins(0, 0, 0, 12);
            card.setLayoutParams(cardParams);
            card.setRadius(dpToPx(12));
            card.setCardBackgroundColor(Color.parseColor("#F3F6EF"));
            card.setCardElevation(0);

            LinearLayout itemLayout = new LinearLayout(this);
            itemLayout.setOrientation(LinearLayout.VERTICAL);
            itemLayout.setPadding(dpToPx(14), dpToPx(14), dpToPx(14), dpToPx(14));

            TextView tvTitle = new TextView(this);
            tvTitle.setText(lesson.subject);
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

    // ⏰ [수정됨] 수업 시작 10분 전부터 시작 후 10분까지(총 20분 구간)만 타이머 및 출석 허용!
    private void startAttendanceTimer(String timeStr, String location, String subjectName) {
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }

        try {
            String startTimeOnly = timeStr.split(" ")[0]; // "14:00" 형태 추출
            String[] parts = startTimeOnly.split(":");
            int classHour = Integer.parseInt(parts[0]);
            int classMinute = Integer.parseInt(parts[1]);

            Calendar now = Calendar.getInstance();

            // 수업 시작 시간 캘린더
            Calendar classCalendar = (Calendar) now.clone();
            classCalendar.set(Calendar.HOUR_OF_DAY, classHour);
            classCalendar.set(Calendar.MINUTE, classMinute);
            classCalendar.set(Calendar.SECOND, 0);

            // 💡 출석 시작 시간 = 수업 시작 10분 전
            Calendar startOpenCalendar = (Calendar) classCalendar.clone();
            startOpenCalendar.add(Calendar.MINUTE, -10);

            // 💡 출석 마감 시간 = 수업 시작 10분 후
            Calendar deadlineCalendar = (Calendar) classCalendar.clone();
            deadlineCalendar.add(Calendar.MINUTE, 10);

            long currentTimeMillis = now.getTimeInMillis();
            long openTimeMillis = startOpenCalendar.getTimeInMillis();
            long deadlineTimeMillis = deadlineCalendar.getTimeInMillis();

            if (currentTimeMillis < openTimeMillis) {
                // 아직 출석 오픈 시간 전 (시작 10분 전보다 이른 경우)
                long diffToOpen = openTimeMillis - currentTimeMillis;

                // 만약 오늘 남은 시간이 너무 멀다면(예: 몇 시간 뒤) 보기 좋게 처리하거나 타이머 대기
                tvTimerCount.setText("시작 전");
                btnCheckIn.setText("아직 출석 시간이 아니에요");
                btnCheckIn.setEnabled(false);

            } else if (currentTimeMillis >= openTimeMillis && currentTimeMillis <= deadlineTimeMillis) {
                // 🎯 딱 출석 가능 구간 (시작 10분 전 ~ 시작 10분 후)
                long diffMillis = deadlineTimeMillis - currentTimeMillis;

                // 메인 화면에 들어올 때마다 울리지 않고, 이 구간에 진입했을 때 딱 한 번 알람이 가게 제어 가능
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
                        tvTimerCount.setText("00:00");
                        btnCheckIn.setText("출석 마감됨");
                        btnCheckIn.setEnabled(false);

                        notificationHelper.sendNotification(
                                1002,
                                "출석 마감 🚨",
                                subjectName + " 수업 출석 인정 시간이 종료되었습니다."
                        );
                    }
                }.start();

                btnCheckIn.setOnClickListener(v -> {
                    try {
                        String packageName = "kr.ac.ulsan.campusrock";
                        Intent launchIntent = getPackageManager().getLaunchIntentForPackage(packageName);
                        if (launchIntent != null) {
                            Toast.makeText(MainActivity.this, "[" + location + "] 출석 체크 앱을 실행합니다!", Toast.LENGTH_SHORT).show();
                            startActivity(launchIntent);
                        } else {
                            Toast.makeText(MainActivity.this, "기기에 출석 체크 앱이 설치되어 있지 않아요.", Toast.LENGTH_LONG).show();
                        }
                    } catch (Exception e) {
                        Toast.makeText(MainActivity.this, "앱을 실행하는 중 오류가 발생했습니다.", Toast.LENGTH_SHORT).show();
                    }
                });

            } else {
                // 이미 출석 마감 시간이 지난 경우
                tvTimerCount.setText("00:00");
                btnCheckIn.setText("출석 시간이 지났어요");
                btnCheckIn.setEnabled(false);
            }

        } catch (Exception e) {
            tvTimerCount.setText("--:--");
            btnCheckIn.setText("출석 체크하기");
        }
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
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
    }
}