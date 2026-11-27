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

    public static class Lesson {
        public String subject;
        public String day;
        public String time;
        public String location;

        public Lesson(String subject, String day, String time, String location) {
            this.subject = subject;
            this.day = day;
            this.time = time;
            this.location = location;
        }
    }

    public static List<Lesson> getLessons(Context context) {
        List<Lesson> list = new ArrayList<>();
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String jsonStr = prefs.getString(KEY_LESSON_LIST, null);

        if (jsonStr != null) {
            try {
                JSONArray jsonArray = new JSONArray(jsonStr);
                for (int i = 0; i < jsonArray.length(); i++) {
                    JSONObject obj = jsonArray.getJSONObject(i);
                    Lesson lesson = new Lesson(
                            obj.getString("subject"),
                            obj.getString("day"),
                            obj.getString("time"),
                            obj.getString("location")
                    );
                    if (!hasConflict(list, lesson)) {
                        list.add(lesson);
                    }
                }
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }
        return list;
    }

    public static boolean hasConflict(List<Lesson> list, Lesson candidate) {
        if (list == null || candidate == null) return false;
        String cDay = candidate.day != null ? candidate.day.trim() : "";
        String cTime = candidate.time != null ? candidate.time.trim() : "";
        for (Lesson existing : list) {
            String eDay = existing.day != null ? existing.day.trim() : "";
            String eTime = existing.time != null ? existing.time.trim() : "";
            if (!cDay.isEmpty() && cDay.equals(eDay) && !cTime.isEmpty() && cTime.equals(eTime)) {
                return true;
            }
        }
        return false;
    }

    public static boolean addLesson(Context context, Lesson newLesson) {
        List<Lesson> list = getLessons(context);
        if (hasConflict(list, newLesson)) {
            return false;
        }
        list.add(newLesson);
        saveLessons(context, list);
        return true;
    }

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