package com.yikanglife.app;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;

import com.yikanglife.app.util.AppPrefs;
import com.yikanglife.app.util.UserSession;

/**
 * 启动页 / 闪屏页
 * 负责判断跳转到哪个页面
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private static final long SPLASH_DELAY_MS = 1500; // 1.5秒闪屏时间

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // ✅ 必须先设置布局，否则会黑屏/闪退
        setContentView(R.layout.activity_main);

        Log.d(TAG, "启动页 onCreate");

        // 延迟跳转，让用户看到启动画面
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            try {
                checkAndNavigate();
            } catch (Exception e) {
                Log.e(TAG, "跳转失败: " + e.getMessage(), e);
                // 出错时默认去登录页
                goToLogin();
            }
        }, SPLASH_DELAY_MS);
    }

    /**
     * 判断应该跳转到哪个页面
     */
    private void checkAndNavigate() {
        AppPrefs prefs = new AppPrefs(this);
        UserSession session = new UserSession(this);

        Log.d(TAG, "引导完成=" + prefs.isGuideDone() + ", 已登录=" + session.isLogin());

        if (!prefs.isGuideDone()) {
            // 首次使用，去引导页
            Log.d(TAG, "去引导页");
            startActivity(new Intent(this, GuideActivity.class));
        } else if (session.isLogin()) {
            // 已登录，去首页
            Log.d(TAG, "去首页");
            startActivity(new Intent(this, HomeActivity.class));
        } else {
            // 未登录，去登录页
            Log.d(TAG, "去登录页");
            goToLogin();
        }

        // 关闭启动页
        finish();
    }

    private void goToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "启动页 onDestroy");
    }
}