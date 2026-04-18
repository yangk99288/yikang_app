package com.yikanglife.app;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class SosRecordDetailActivity extends AppCompatActivity {
    private TextView tvStatus, tvTime, tvAddress, tvCoords;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sos_record_detail);

        ((TextView) findViewById(R.id.tv_title)).setText("记录详情");
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        tvStatus = findViewById(R.id.tv_status);
        tvTime = findViewById(R.id.tv_time);
        tvAddress = findViewById(R.id.tv_address);
        tvCoords = findViewById(R.id.tv_coords);

        Intent it = getIntent();
        String status = it.getStringExtra("status");
        String time = it.getStringExtra("time");

        // 获取地址和坐标
        String address = it.getStringExtra("address");
        double lat = it.getDoubleExtra("lat", 0);
        double lng = it.getDoubleExtra("lng", 0);

        // ===== 状态显示 =====
        tvStatus.setText("状态：" + (status != null ? status : "未知"));
        if ("已结案".equals(status)) {
            tvStatus.setTextColor(0xFF2E7D32);
        } else if ("已处理".equals(status)) {
            tvStatus.setTextColor(0xFF1565C0);
        } else {
            tvStatus.setTextColor(0xFFD32F2F);
        }

        // ===== 时间显示 =====
        tvTime.setText(time != null ? time.replace("时间：", "").replace("\n", " ") : "未知");

        // ===== 位置显示：优先显示具体地名 =====
        String locationText;
        boolean hasRealAddress = address != null
                && !address.trim().isEmpty()
                && !"null".equals(address)
                && !address.contains("坐标：")  // 排除"坐标：xx,xx"格式的伪地址
                && !address.matches("^\\d+\\.\\d+.*"); // 排除以数字开头（坐标）的字符串

        if (hasRealAddress) {
            // 有具体地名，直接显示
            locationText = address;
        } else if (lat != 0 || lng != 0) {
            // 没有地名，但有坐标，尝试格式化为友好显示
            locationText = formatLocationFromCoords(lat, lng);
        } else {
            // 都没有
            locationText = "定位失败";
        }
        tvAddress.setText(locationText);

        // ===== 坐标行：总是显示详细坐标 =====
        String coordsText;
        if (lat != 0 || lng != 0) {
            coordsText = String.format("纬度：%.6f,经度： %.6f", lat, lng);
        } else {
            coordsText = "未获取";
        }
        tvCoords.setText(coordsText);

        // ===== 复制信息 =====
        findViewById(R.id.tv_copy).setOnClickListener(v -> {
            String info = String.format("求助状态：%s\n时间：%s\n位置：%s\n坐标：%s",
                    status != null ? status : "未知",
                    time != null ? time : "未知",
                    locationText,
                    coordsText);
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("SOS记录", info));
            Toast.makeText(this, "已复制到剪贴板", Toast.LENGTH_SHORT).show();
        });

        // ===== 返回列表 =====
        findViewById(R.id.tv_back).setOnClickListener(v -> finish());
    }

    /**
     * 将坐标格式化为可读的位置描述（当没有具体地名时）
     */
    private String formatLocationFromCoords(double lat, double lng) {
        // 可以根据坐标范围判断大致区域（示例：四川省宜宾市）
        String region = "";

        // 简单的区域判断（可根据实际使用范围扩展）
        if (lat > 28.0 && lat < 29.5 && lng > 104.0 && lng < 105.5) {
            region = "四川省宜宾市";
        } else if (lat > 30.0 && lat < 32.0 && lng > 103.0 && lng < 105.0) {
            region = "四川省成都市附近";
        }

        if (!region.isEmpty()) {
            return region + "（坐标定位）";
        }

        // 无法判断区域，返回简化坐标
        return String.format("%.4f°, %.4f°", lat, lng);
    }
}