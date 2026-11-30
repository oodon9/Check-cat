package com.example.termproject;

import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;

public class AttendanceHistoryActivity extends AppCompatActivity {

    private static final String ATTENDANCE_PREFS = "CheckCatAttendancePrefs";
    private static final String KEY_ATTENDED_SET = "attended_lessons_";
    private static final String KEY_LATE_SET = "late_lessons_";

    private static class SubjectStats {
        final String subject;
        final List<TimetableManager.Lesson> lessons = new ArrayList<>();
        int presentCount = 0;
        int lateCount = 0;
        int absentCount = 0;

        SubjectStats(String subject) {
            this.subject = subject;
        }
    }

    private ImageButton btnBackHistory;
    private LinearLayout layoutHistoryContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_attendance_history);

        btnBackHistory = findViewById(R.id.btnBackHistory);
        layoutHistoryContainer = findViewById(R.id.layoutHistoryContainer);

        btnBackHistory.setOnClickListener(v -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();
        renderSubjectHistory();
    }

    private void renderSubjectHistory() {
        layoutHistoryContainer.removeAllViews();

        List<TimetableManager.Lesson> allLessons = TimetableManager.getLessons(this);
        if (allLessons == null || allLessons.isEmpty()) {
            addEmptyView("등록된 과목이 없어요. 시간표를 먼저 등록해 보세요!");
            return;
        }

        Map<String, SubjectStats> statsMap = new LinkedHashMap<>();
        for (TimetableManager.Lesson lesson : allLessons) {
            if (lesson == null || lesson.subject == null || lesson.subject.trim().isEmpty()) continue;
            String subjectName = lesson.subject.trim();
            SubjectStats stats = statsMap.get(subjectName);
            if (stats == null) {
                stats = new SubjectStats(subjectName);
                statsMap.put(subjectName, stats);
            }
            stats.lessons.add(lesson);
        }

        SharedPreferences attendancePrefs = getSharedPreferences(ATTENDANCE_PREFS, MODE_PRIVATE);
        TimeZone seoulZone = TimeZone.getTimeZone("Asia/Seoul");
        Calendar now = Calendar.getInstance(seoulZone, Locale.KOREAN);
        long nowMillis = now.getTimeInMillis();

        List<String> recordedDates = collectRecordedDates(attendancePrefs, now);

        for (SubjectStats stats : statsMap.values()) {
            for (TimetableManager.Lesson lesson : stats.lessons) {
                String lessonKey = buildLessonKey(lesson);

                for (String dateKey : recordedDates) {
                    Date targetDate = parseDateKey(dateKey, seoulZone);
                    if (targetDate == null) continue;

                    Calendar dayCal = Calendar.getInstance(seoulZone, Locale.KOREAN);
                    dayCal.setTime(targetDate);
                    String dayLabel = getKoreanDayLabel(dayCal.get(Calendar.DAY_OF_WEEK));

                    if (lesson.day != null && lesson.day.trim().equals(dayLabel)) {
                        boolean attended = isLessonInSet(attendancePrefs, KEY_ATTENDED_SET + dateKey, lessonKey);
                        boolean late = isLessonInSet(attendancePrefs, KEY_LATE_SET + dateKey, lessonKey);

                        if (attended) {
                            stats.presentCount++;
                        } else if (late) {
                            stats.lateCount++;
                        } else {
                            Long lateDeadlineMillis = computeLateDeadlineMillis(dayCal, lesson.time);
                            if (lateDeadlineMillis != null && nowMillis > lateDeadlineMillis) {
                                stats.absentCount++;
                            }
                        }
                    }
                }
            }

            addSubjectCard(stats);
        }
    }

    private List<String> collectRecordedDates(SharedPreferences prefs, Calendar now) {
        List<String> dateKeys = new ArrayList<>();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.KOREAN);
        sdf.setTimeZone(TimeZone.getTimeZone("Asia/Seoul"));

        Map<String, ?> allEntries = prefs.getAll();
        for (String key : allEntries.keySet()) {
            if (key == null) continue;
            if (key.startsWith(KEY_ATTENDED_SET)) {
                String dateStr = key.substring(KEY_ATTENDED_SET.length());
                if (!dateKeys.contains(dateStr)) dateKeys.add(dateStr);
            } else if (key.startsWith(KEY_LATE_SET)) {
                String dateStr = key.substring(KEY_LATE_SET.length());
                if (!dateKeys.contains(dateStr)) dateKeys.add(dateStr);
            }
        }

        String todayKey = sdf.format(now.getTime());
        if (!dateKeys.contains(todayKey)) {
            dateKeys.add(todayKey);
        }
        return dateKeys;
    }

    private Date parseDateKey(String dateKey, TimeZone zone) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.KOREAN);
            sdf.setTimeZone(zone);
            return sdf.parse(dateKey);
        } catch (Exception e) {
            return null;
        }
    }

    private Long computeLateDeadlineMillis(Calendar baseDay, String timeStr) {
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

            // 수업 시작 20분 후 지각 마감(이후 결석)
            return cal.getTimeInMillis() + (20L * 60L * 1000L);
        } catch (Exception e) {
            return null;
        }
    }

    private boolean isLessonInSet(SharedPreferences prefs, String fullKey, String lessonKey) {
        Set<String> set = prefs.getStringSet(fullKey, null);
        return set != null && set.contains(lessonKey);
    }

    private String buildLessonKey(TimetableManager.Lesson lesson) {
        return (lesson.day != null ? lesson.day : "") + "_" +
                (lesson.time != null ? lesson.time : "") + "_" +
                (lesson.subject != null ? lesson.subject : "");
    }

    private String getKoreanDayLabel(int calendarDayOfWeek) {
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

    private void addSubjectCard(SubjectStats stats) {
        CardView card = new CardView(this);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, 0, 0, dpToPx(12));
        card.setLayoutParams(params);
        card.setRadius(dpToPx(16));
        card.setCardBackgroundColor(Color.parseColor("#FFFFFF"));
        card.setCardElevation(0);

        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.VERTICAL);
        inner.setPadding(dpToPx(16), dpToPx(16), dpToPx(16), dpToPx(16));

        TextView tvSubject = new TextView(this);
        tvSubject.setText(stats.subject);
        tvSubject.setTextSize(16);
        tvSubject.setTypeface(null, Typeface.BOLD);
        tvSubject.setTextColor(Color.parseColor("#28372E"));

        TextView tvCounts = new TextView(this);
        tvCounts.setText("출석 " + stats.presentCount + "회  ·  지각 " + stats.lateCount + "회  ·  결석 " + stats.absentCount + "회");
        tvCounts.setTextSize(13);
        tvCounts.setTextColor(Color.parseColor("#426B4A"));
        tvCounts.setPadding(0, dpToPx(6), 0, 0);

        inner.addView(tvSubject);
        inner.addView(tvCounts);
        card.addView(inner);
        layoutHistoryContainer.addView(card);
    }

    private void addEmptyView(String message) {
        TextView tvEmpty = new TextView(this);
        tvEmpty.setText(message);
        tvEmpty.setTextSize(13);
        tvEmpty.setTextColor(Color.parseColor("#888888"));
        tvEmpty.setGravity(android.view.Gravity.CENTER);
        tvEmpty.setPadding(0, dpToPx(40), 0, dpToPx(40));
        layoutHistoryContainer.addView(tvEmpty);
    }

    private int dpToPx(int dp) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics()
        );
    }
}