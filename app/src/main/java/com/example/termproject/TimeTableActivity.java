package com.example.termproject;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import java.util.ArrayList;
import java.util.List;

public class TimeTableActivity extends AppCompatActivity {

    private EditText etSubjectName, etLocation;
    private Spinner spinnerDay, spinnerTime;
    private Button btnAddCurrentLesson, btnConfirmTimetable;
    private LinearLayout layoutPreviewContainer;

    private List<TimetableManager.Lesson> tempLessons = new ArrayList<>();
    private String userName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_time_table);

        userName = getIntent().getStringExtra("USER_NAME");
        if (userName == null) userName = "사용자";

        etSubjectName = findViewById(R.id.etSubjectName);
        spinnerDay = findViewById(R.id.spinnerDay);
        etLocation = findViewById(R.id.etLocation);
        spinnerTime = findViewById(R.id.spinnerTime);
        btnAddCurrentLesson = findViewById(R.id.btnAddCurrentLesson);
        btnConfirmTimetable = findViewById(R.id.btnConfirmTimetable);
        layoutPreviewContainer = findViewById(R.id.layoutPreviewContainer);

        String[] dayList = {"월요일", "화요일", "수요일", "목요일", "금요일", "토요일", "일요일"};
        ArrayAdapter<String> dayAdapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, dayList) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView view = (TextView) super.getView(position, convertView, parent);
                view.setTextColor(Color.parseColor("#111111"));
                return view;
            }
            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                TextView view = (TextView) super.getDropDownView(position, convertView, parent);
                view.setTextColor(Color.parseColor("#111111"));
                view.setPadding(30, 30, 30, 30);
                return view;
            }
        };
        dayAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerDay.setAdapter(dayAdapter);

        String[] timeList = {
                "09:00 (1교시)", "10:00 (2교시)", "11:00 (3교시)", "12:00 (4교시)",
                "13:00 (5교시)", "14:00 (6교시)", "15:00 (7교시)", "16:00 (8교시)",
                "17:00 (9교시)", "18:00 (10교시)"
        };
        ArrayAdapter<String> timeAdapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, timeList) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView view = (TextView) super.getView(position, convertView, parent);
                view.setTextColor(Color.parseColor("#111111"));
                return view;
            }
            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                TextView view = (TextView) super.getDropDownView(position, convertView, parent);
                view.setTextColor(Color.parseColor("#111111"));
                view.setPadding(30, 30, 30, 30);
                return view;
            }
        };
        timeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerTime.setAdapter(timeAdapter);

        btnAddCurrentLesson.setOnClickListener(v -> {
            String subject = etSubjectName.getText().toString().trim();
            String day = spinnerDay.getSelectedItem().toString().trim();
            String time = spinnerTime.getSelectedItem().toString().trim();
            String location = etLocation.getText().toString().trim();

            if (subject.isEmpty() || location.isEmpty()) {
                Toast.makeText(this, "과목명과 강의실을 모두 입력해 주세요!", Toast.LENGTH_SHORT).show();
                return;
            }

            TimetableManager.Lesson candidate = new TimetableManager.Lesson(subject, day, time, location);

            if (TimetableManager.hasConflict(tempLessons, candidate)) {
                showOverlapDialog(day, time);
                return;
            }

            tempLessons.add(candidate);
            updatePreviewList();

            etSubjectName.setText("");
            etLocation.setText("");
            Toast.makeText(this, "목록에 추가되었습니다! (총 " + tempLessons.size() + "개)", Toast.LENGTH_SHORT).show();
        });

        btnConfirmTimetable.setOnClickListener(v -> {
            List<TimetableManager.Lesson> finalLessons = new ArrayList<>();
            for (TimetableManager.Lesson lesson : tempLessons) {
                if (!TimetableManager.hasConflict(finalLessons, lesson)) {
                    finalLessons.add(lesson);
                }
            }

            if (!finalLessons.isEmpty()) {
                TimetableManager.saveLessons(this, finalLessons);
                Toast.makeText(this, "총 " + finalLessons.size() + "개 시간표가 등록되었어요!", Toast.LENGTH_SHORT).show();
            } else {
                TimetableManager.saveLessons(this, new ArrayList<>());
                Toast.makeText(this, "등록된 수업이 없어 메인 화면으로 돌아갑니다.", Toast.LENGTH_SHORT).show();
            }

            Intent intent = new Intent(TimeTableActivity.this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            intent.putExtra("USER_NAME", userName);
            startActivity(intent);
            finish();
        });
    }

    private void showOverlapDialog(String day, String time) {
        new AlertDialog.Builder(this)
                .setTitle("수업 시간 중복 ⚠️")
                .setMessage(day + " " + time + " 시간대에 이미 추가된 수업이 있어요!\n수업이 겹쳐서 등록할 수 없어요.")
                .setPositiveButton("확인", null)
                .setCancelable(true)
                .show();
    }

    private void updatePreviewList() {
        layoutPreviewContainer.removeAllViews();

        if (tempLessons.isEmpty()) {
            TextView tvEmpty = new TextView(this);
            tvEmpty.setText("아직 추가된 수업이 없어요.");
            tvEmpty.setTextSize(13);
            tvEmpty.setTextColor(Color.parseColor("#888888"));
            tvEmpty.setGravity(android.view.Gravity.CENTER);
            tvEmpty.setPadding(0, 20, 0, 20);
            layoutPreviewContainer.addView(tvEmpty);
            return;
        }

        for (int i = 0; i < tempLessons.size(); i++) {
            final int index = i;
            TimetableManager.Lesson lesson = tempLessons.get(i);

            CardView card = new CardView(this);
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            cardParams.setMargins(0, 0, 0, 12);
            card.setLayoutParams(cardParams);
            card.setRadius(dpToPx(10));
            card.setCardBackgroundColor(Color.parseColor("#F3F6EF"));
            card.setCardElevation(0);

            LinearLayout itemLayout = new LinearLayout(this);
            itemLayout.setOrientation(LinearLayout.VERTICAL);
            itemLayout.setPadding(dpToPx(12), dpToPx(12), dpToPx(12), dpToPx(12));

            TextView tvTitle = new TextView(this);
            tvTitle.setText(lesson.subject);
            tvTitle.setTextSize(14);
            tvTitle.setTypeface(null, Typeface.BOLD);
            tvTitle.setTextColor(Color.parseColor("#28372E"));

            TextView tvSub = new TextView(this);
            tvSub.setText(lesson.day + " " + lesson.time + " | " + lesson.location);
            tvSub.setTextSize(12);
            tvSub.setTextColor(Color.parseColor("#5A6554"));
            tvSub.setPadding(0, dpToPx(2), 0, 0);

            itemLayout.addView(tvTitle);
            itemLayout.addView(tvSub);
            card.addView(itemLayout);

            card.setOnLongClickListener(v -> {
                new AlertDialog.Builder(this)
                        .setTitle("삭제 확인")
                        .setMessage("[" + lesson.subject + "] 수업을 삭제하시겠어요?")
                        .setPositiveButton("삭제", (dialog, which) -> {
                            tempLessons.remove(index);
                            updatePreviewList();
                        })
                        .setNegativeButton("취소", null)
                        .show();
                return true;
            });

            layoutPreviewContainer.addView(card);
        }
    }

    private int dpToPx(int dp) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics()
        );
    }
}