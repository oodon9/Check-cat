package com.example.termproject;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class SignUpActivity extends AppCompatActivity {

    private EditText etName;
    private Button btnNextToTimetable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sign_up);

        etName = findViewById(R.id.etName);
        btnNextToTimetable = findViewById(R.id.btnNextToTimetable);

        btnNextToTimetable.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();

            if (name.isEmpty()) {
                Toast.makeText(SignUpActivity.this, "이름을 입력해 주세요!", Toast.LENGTH_SHORT).show();
                return;
            }

            // 시간표 등록 화면으로 이동하면서 이름 전달
            Intent intent = new Intent(SignUpActivity.this, TimeTableActivity.class);
            intent.putExtra("USER_NAME", name);
            startActivity(intent);
        });
    }
}