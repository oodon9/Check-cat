package com.example.termproject;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

public class ProfileActivity extends AppCompatActivity {

    public static final String USER_PREFS = "CheckCatUserPrefs";
    public static final String KEY_USER_NAME = "user_name";
    public static final String KEY_NOTI_ENABLED = "noti_enabled";

    private EditText etProfileName;
    private SwitchCompat switchNotification;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        ImageButton btnBack = findViewById(R.id.btnBackProfile);
        etProfileName = findViewById(R.id.etProfileName);
        Button btnSaveName = findViewById(R.id.btnSaveName);
        switchNotification = findViewById(R.id.switchNotification);
        Button btnResetAttendance = findViewById(R.id.btnResetAttendance);
        Button btnResetTimetable = findViewById(R.id.btnResetTimetable);

        SharedPreferences userPrefs = getSharedPreferences(USER_PREFS, MODE_PRIVATE);
        String savedName = userPrefs.getString(KEY_USER_NAME, "");
        if (savedName.isEmpty()) {
            String intentName = getIntent().getStringExtra("USER_NAME");
            if (intentName != null) savedName = intentName;
        }
        etProfileName.setText(savedName);

        boolean notiEnabled = userPrefs.getBoolean(KEY_NOTI_ENABLED, true);
        switchNotification.setChecked(notiEnabled);

        btnBack.setOnClickListener(v -> finish());

        btnSaveName.setOnClickListener(v -> {
            String newName = etProfileName.getText().toString().trim();
            if (newName.isEmpty()) {
                Toast.makeText(this, "이름을 입력해 주세요!", Toast.LENGTH_SHORT).show();
                return;
            }
            userPrefs.edit().putString(KEY_USER_NAME, newName).apply();
            Toast.makeText(this, "이름이 '" + newName + "'(으)로 저장되었어요! ✨", Toast.LENGTH_SHORT).show();
        });

        switchNotification.setOnCheckedChangeListener((buttonView, isChecked) -> {
            userPrefs.edit().putBoolean(KEY_NOTI_ENABLED, isChecked).apply();
            Toast.makeText(this, isChecked ? "출석 알림이 켜졌어요 🔔" : "출석 알림이 꺼졌어요 🔕", Toast.LENGTH_SHORT).show();
        });

        btnResetAttendance.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("출석 기록 초기화")
                .setMessage("지금까지 체크한 출석 기록을 모두 지울까요?")
                .setPositiveButton("초기화", (dialog, which) -> {
                    getSharedPreferences("CheckCatAttendancePrefs", MODE_PRIVATE).edit().clear().apply();
                    Toast.makeText(this, "출석 기록이 초기화되었어요.", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("취소", null)
                .show());

        btnResetTimetable.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("시간표 전체 삭제")
                .setMessage("등록된 모든 수업 시간표를 삭제할까요?")
                .setPositiveButton("삭제", (dialog, which) -> {
                    TimetableManager.saveLessons(this, new java.util.ArrayList<>());
                    Toast.makeText(this, "등록된 시간표가 모두 삭제되었어요.", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("취소", null)
                .show());
    }
}