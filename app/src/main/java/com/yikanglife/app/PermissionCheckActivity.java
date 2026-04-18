package com.yikanglife.app;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

public class PermissionCheckActivity extends AppCompatActivity {

    private static final int REQ = 500;

    private TextView tvLoc, tvCall, tvSms;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_permission_check);

        ((TextView) findViewById(R.id.tv_title)).setText("权限检查");
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        tvLoc = findViewById(R.id.tv_location_status);
        tvCall = findViewById(R.id.tv_call_status);
        tvSms = findViewById(R.id.tv_sms_status);

        findViewById(R.id.btn_request_all).setOnClickListener(v -> requestAll());
        findViewById(R.id.btn_open_settings).setOnClickListener(v -> openAppSettings());
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshUI();
    }

    private void refreshUI() {
        tvLoc.setText("定位：" + (has(Manifest.permission.ACCESS_FINE_LOCATION) ? "已开启" : "未开启"));
        tvCall.setText("电话：" + (has(Manifest.permission.CALL_PHONE) ? "已开启" : "未开启"));
        tvSms.setText("短信：" + (has(Manifest.permission.SEND_SMS) ? "已开启" : "未开启"));
    }

    private boolean has(String perm) {
        return ActivityCompat.checkSelfPermission(this, perm) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestAll() {
        ActivityCompat.requestPermissions(this, new String[] {
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.CALL_PHONE,
                Manifest.permission.SEND_SMS
        }, REQ);
    }

    private void openAppSettings() {
        Intent it = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        it.setData(Uri.parse("package:" + getPackageName()));
        startActivity(it);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ) refreshUI();
    }
}