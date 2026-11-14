package com.example.noticepal.utils;

import android.content.Context;
import android.content.SharedPreferences;

public class SharedPrefManager {
    private static final String PREF_NAME = "NoticePalPrefs";
    private static final String KEY_ROLE = "user_role";
    private static final String KEY_DEPARTMENT = "user_department";
    private static final String KEY_NAME = "user_name";

    private final SharedPreferences prefs;

    public SharedPrefManager(Context context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void saveUserSession(String role, String department, String name) {
        prefs.edit()
            .putString(KEY_ROLE, role)
            .putString(KEY_DEPARTMENT, department)
            .putString(KEY_NAME, name)
            .apply();
    }

    public String getUserRole() {
        return prefs.getString(KEY_ROLE, Constants.ROLE_STUDENT);
    }

    public String getUserDepartment() {
        return prefs.getString(KEY_DEPARTMENT, Constants.DEPT_ALL);
    }

    public String getUserName() {
        return prefs.getString(KEY_NAME, "");
    }

    public void clearSession() {
        prefs.edit().clear().apply();
    }
}
