package com.yikanglife.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

public class SosResultActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sos_result);

        ((TextView)findViewById(R.id.tv_title)).setText("求助已发送");
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        // 获取数据
        boolean locOk = getIntent().getBooleanExtra("locOk", false);
        int smsOkCount = getIntent().getIntExtra("smsOkCount", 0);
        boolean backendOk = getIntent().getBooleanExtra("backendOk", false);
        boolean callStarted = getIntent().getBooleanExtra("callStarted", false);
        String address = getIntent().getStringExtra("address");
        double lat = getIntent().getDoubleExtra("lat", 0);
        double lng = getIntent().getDoubleExtra("lng", 0);

        TextView tvResult = findViewById(R.id.tv_result);
        TextView tvHint = findViewById(R.id.tv_hint);
        TextView tvDetail = findViewById(R.id.tv_detail);
        View bannerLocFail = findViewById(R.id.banner_loc_fail);

        // 判断整体是否成功（至少有一个成功就算成功）
        boolean anySuccess = callStarted || smsOkCount > 0 || backendOk;

        // 设置整体结果
        if (anySuccess) {
            tvResult.setText("已完成");
            tvResult.setTextColor(0xFF2E7D32); // 绿色
            tvHint.setText("求助流程已执行，请保持电话畅通");
        } else {
            tvResult.setText("发送失败");
            tvResult.setTextColor(0xFFD32F2F); // 红色
            tvHint.setText("请检查权限/网络后重试");
        }

        // 定位失败提示
        bannerLocFail.setVisibility(locOk ? View.GONE : View.VISIBLE);

        // 构建详细结果
        StringBuilder detail = new StringBuilder();

        // 电话
        detail.append("电话呼叫：");
        if (callStarted) {
            detail.append("成功\n");
        } else {
            detail.append("失败（无联系人或权限不足）\n");
        }

        // 短信
        detail.append("短信发送：");
        if (smsOkCount > 0) {
            detail.append("成功（").append(smsOkCount).append("条）\n");
        } else {
            detail.append("失败\n");
        }

        // 后台
        detail.append("后台写入：");
        if (backendOk) {
            detail.append("成功\n");
        } else {
            detail.append("失败\n");
        }

        // 位置
        detail.append("位置信息：").append(locOk ? "成功\n" : "失败\n");

        // 具体位置
        String pos;
        if (address != null && !address.trim().isEmpty() && !address.contains("坐标：")) {
            pos = address;
        } else if (lat != 0 || lng != 0) {
            pos = String.format(Locale.CHINA, "坐标：%.6f, %.6f", lat, lng);
        } else {
            pos = "未获取";
        }
        detail.append("位置：").append(pos);

        tvDetail.setText(detail.toString());

        // 按钮事件
        findViewById(R.id.btn_view_records).setOnClickListener(v ->
                startActivity(new Intent(this, SosRecordListActivity.class)));

        findViewById(R.id.btn_done).setOnClickListener(v -> {
            Intent intent = new Intent(this, HomeActivity.class);
            intent.putExtra("tab", "sos");
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        });
    }
}