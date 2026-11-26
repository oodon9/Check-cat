package com.example.termproject;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class TimetableManager {

    private static final String PREF_NAME = "TimetablePrefsMulti";
    private static final String KEY_LESSON_LIST = "LESSON_LIST";

    // 수업 정보를 담는 클래스
    public static class Lesson {
        public String subject;  // 과목명
        public String day;      // 요일 (예: "수요일")
        public String time;     // 시간 (예: "09:00")
        public String location; // 강의실

        public Lesson(String subject, String day, String time, String location) {
            this.subject = subject;
            this.day = day;
            this.time = time;
            this.location = location;
        }
    }

    // 1. 전체 시간표 목록 가져오기
    public static List<Lesson> getLessons(Context context) {
        List<Lesson> list = new ArrayList<>();
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String jsonStr = prefs.getString(KEY_LESSON_LIST, null);

        if (jsonStr != null) {
            try {
                JSONArray jsonArray = new JSONArray(jsonStr);
                for (int i = 0; i < jsonArray.length(); i++) {
                    JSONObject obj = jsonArray.getJSONObject(i);
                    list.add(new Lesson(
                            obj.getString("subject"),
                            obj.getString("day"),
                            obj.getString("time"),
                            obj.getString("location")
                    ));
                }
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }
        return list;
    }

    // 2. 새 시간표 추가하기
    public static void addLesson(Context context, Lesson newLesson) {
        List<Lesson> list = getLessons(context);
        list.add(newLesson);
        saveLessons(context, list);
    }

    // 3. 시간표 리스트 저장하기
    public static void saveLessons(Context context, List<Lesson> list) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        JSONArray jsonArray = new JSONArray();

        for (Lesson lesson : list) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("subject", lesson.subject);
                obj.put("day", lesson.day);
                obj.put("time", lesson.time);
                obj.put("location", lesson.location);
                jsonArray.put(obj);
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }

        prefs.edit().putString(KEY_LESSON_LIST, jsonArray.toString()).apply();
    }
}