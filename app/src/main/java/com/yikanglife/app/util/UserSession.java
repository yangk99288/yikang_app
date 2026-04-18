package com.yikanglife.app.util;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 用户会话管理类
 * 负责保存和读取登录状态、用户信息
 */
public class UserSession {

    private static final String PREF_NAME = "yikang_session";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_USER_NAME = "user_name";
    private static final String KEY_USER_PHONE = "user_phone";
    private static final String KEY_USER_AGE = "user_age";
    private static final String KEY_USER_GENDER = "user_gender";
    private static final String KEY_IS_LOGIN = "is_login";

    private final SharedPreferences prefs;

    public UserSession(Context context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    /** 保存登录信息 */
    public void saveLogin(long userId, String name, String phone, int age, int gender) {
        prefs.edit()
                .putLong(KEY_USER_ID, userId)
                .putString(KEY_USER_NAME, name)
                .putString(KEY_USER_PHONE, phone)
                .putInt(KEY_USER_AGE, age)
                .putInt(KEY_USER_GENDER, gender)
                .putBoolean(KEY_IS_LOGIN, true)
                .apply();
    }

    /** 判断是否已登录 */
    public boolean isLogin() {
        return prefs.getBoolean(KEY_IS_LOGIN, false);
    }

    /** 获取用户ID */
    public long getUserId() {
        return prefs.getLong(KEY_USER_ID, -1);
    }

    /** 获取用户姓名 */
    public String getUserName() {
        return prefs.getString(KEY_USER_NAME, "用户");
    }

    /** 获取手机号 */
    public String getUserPhone() {
        return prefs.getString(KEY_USER_PHONE, "");
    }

    /** 获取年龄 */
    public int getUserAge() {
        return prefs.getInt(KEY_USER_AGE, 0);
    }

    /** 获取性别 0男 1女 */
    public int getUserGender() {
        return prefs.getInt(KEY_USER_GENDER, 0);
    }

    /** 退出登录，清除所有数据 */
    public void logout() {
        prefs.edit().clear().apply();
    }

    private static final String KEY_BODY_STATUS = "body_status";
    private static final String KEY_DISEASE_STATUS = "disease_status";

    public void saveLogin(long userId, String name, String phone, int age, int gender,
                          String bodyStatus, String diseaseStatus) {
        prefs.edit()
                .putLong(KEY_USER_ID, userId)
                .putString(KEY_USER_NAME, name)
                .putString(KEY_USER_PHONE, phone)
                .putInt(KEY_USER_AGE, age)
                .putInt(KEY_USER_GENDER, gender)
                .putString(KEY_BODY_STATUS, bodyStatus)
                .putString(KEY_DISEASE_STATUS, diseaseStatus)
                .putBoolean(KEY_IS_LOGIN, true)
                .apply();
    }

    public String getBodyStatus() {
        return prefs.getString(KEY_BODY_STATUS, "");
    }

    public String getDiseaseStatus() {
        return prefs.getString(KEY_DISEASE_STATUS, "");
    }

    // 单独更新资料（不改登录状态）
    public void updateProfileLocal(String name, int age, int gender, String bodyStatus, String diseaseStatus) {
        prefs.edit()
                .putString(KEY_USER_NAME, name)
                .putInt(KEY_USER_AGE, age)
                .putInt(KEY_USER_GENDER, gender)
                .putString(KEY_BODY_STATUS, bodyStatus)
                .putString(KEY_DISEASE_STATUS, diseaseStatus)
                .apply();
    }
}
