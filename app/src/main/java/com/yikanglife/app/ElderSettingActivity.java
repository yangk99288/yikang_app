package com.yikanglife.app;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class ElderSettingActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_elder_setting);

        ((TextView)findViewById(R.id.tv_title)).setText("适老化设置");
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        // 先不做全局生效，避免你项目大改
        findViewById(R.id.sw_big).setOnClickListener(v ->
                Toast.makeText(this, "已切换（示意）", Toast.LENGTH_SHORT).show());
        findViewById(R.id.sw_contrast).setOnClickListener(v ->
                Toast.makeText(this, "已切换（示意）", Toast.LENGTH_SHORT).show());
    }
}