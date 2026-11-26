package com.example.termproject;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import java.util.List;

public class TimeTableListActivity extends AppCompatActivity {

    private Button btnBackToHome, btnAddTimetable;
    private LinearLayout layoutListContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_time_table_list);

        btnBackToHome = findViewById(R.id.btnBackToHome);
        btnAddTimetable = findViewById(R.id.btnAddTimetable);
        layoutListContainer = findViewById(R.id.layoutListContainer);

        // 메인으로 돌아가기
        btnBackToHome.setOnClickListener(v -> {
            Intent intent = new Intent(TimeTableListActivity.this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        });

        // 시간표 추가 화면으로 이동
        btnAddTimetable.setOnClickListener(v -> {
            Intent intent = new Intent(TimeTableListActivity.this, TimeTableActivity.class);
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        displayTimetableList(); // 화면에 들어올 때마다 목록 최신화
    }

    // 📋 저장된 시간표를 뷰로 하나씩 만들어 띄우기 (+ 꾹 눌러서 삭제 기능)
    private void displayTimetableList() {
        if (layoutListContainer == null) return;
        layoutListContainer.removeAllViews(); // 기존 뷰 초기화

        List<TimetableManager.Lesson> lessons = TimetableManager.getLessons(this);

        if (lessons.isEmpty()) {
            TextView tvEmpty = new TextView(this);
            tvEmpty.setText("등록된 시간표가 없습니다.\n시간표를 등록해 보세요!");
            tvEmpty.setTextSize(14);
            tvEmpty.setTextColor(Color.parseColor("#888888"));
            tvEmpty.setGravity(android.view.Gravity.CENTER);
            tvEmpty.setPadding(0, 40, 0, 40);
            layoutListContainer.addView(tvEmpty);
            return;
        }

        // 시간표 카드 하나씩 동적으로 생성해서 띄우기
        for (int i = 0; i < lessons.size(); i++) {
            final int index = i;
            TimetableManager.Lesson lesson = lessons.get(i);

            CardView card = new CardView(this);
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            cardParams.setMargins(0, 0, 0, 24);
            card.setLayoutParams(cardParams);
            card.setRadius(dpToPx(12));
            card.setCardBackgroundColor(Color.parseColor("#F3F6EF"));
            card.setCardElevation(0);

            LinearLayout itemLayout = new LinearLayout(this);
            itemLayout.setOrientation(LinearLayout.VERTICAL);
            itemLayout.setPadding(dpToPx(16), dpToPx(16), dpToPx(16), dpToPx(16));

            TextView tvTitle = new TextView(this);
            tvTitle.setText(lesson.subject);
            tvTitle.setTextSize(16);
            tvTitle.setTypeface(null, Typeface.BOLD);
            tvTitle.setTextColor(Color.parseColor("#28372E"));

            TextView tvSub = new TextView(this);
            tvSub.setText(lesson.day + " " + lesson.time + " | " + lesson.location);
            tvSub.setTextSize(13);
            tvSub.setTextColor(Color.parseColor("#5A6554"));
            tvSub.setPadding(0, dpToPx(4), 0, 0);

            itemLayout.addView(tvTitle);
            itemLayout.addView(tvSub);
            card.addView(itemLayout);

            // 🗑️ [핵심] 카드를 꾹(Long Click) 누르면 삭제 다이얼로그 띄우기
            card.setOnLongClickListener(v -> {
                new AlertDialog.Builder(TimeTableListActivity.this)
                        .setTitle("시간표 삭제")
                        .setMessage("[" + lesson.subject + "] 수업을 삭제하시겠습니까?")
                        .setPositiveButton("삭제", (dialog, which) -> {
                            lessons.remove(index);
                            TimetableManager.saveLessons(TimeTableListActivity.this, lessons);
                            displayTimetableList(); // 화면 새로고침
                            Toast.makeText(TimeTableListActivity.this, "시간표가 삭제되었습니다.", Toast.LENGTH_SHORT).show();
                        })
                        .setNegativeButton("취소", null)
                        .show();
                return true;
            });

            layoutListContainer.addView(card);
        }
    }

    private int dpToPx(int dp) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics()
        );
    }
}