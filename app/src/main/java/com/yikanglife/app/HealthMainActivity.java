package com.yikanglife.app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.yikanglife.app.util.HttpUtil;
import com.yikanglife.app.util.UserSession;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.Locale;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.Response;

public class HealthMainActivity extends AppCompatActivity {

    private UserSession session;
    private TextView tvBp, tvHr, tvBs, tvTime, tvSync;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_health_main);

        session = new UserSession(this);

        ((TextView)findViewById(R.id.tv_title)).setText("健康");
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        tvBp = findViewById(R.id.tv_bp);
        tvHr = findViewById(R.id.tv_hr);
        tvBs = findViewById(R.id.tv_bs);
        tvTime = findViewById(R.id.tv_time);
        tvSync = findViewById(R.id.tv_sync);

        findViewById(R.id.btn_record).setOnClickListener(v ->
                startActivity(new Intent(this, ChooseRecordTypeActivity.class)));

        findViewById(R.id.btn_history).setOnClickListener(v ->
                startActivity(new Intent(this, HealthHistoryActivity.class)));
    }

    @Override protected void onResume() {
        super.onResume();
        loadLatestHealth();
    }

    private void loadLatestHealth() {
        tvSync.setText("同步：进行中...");

        HttpUtil.get("/health/list?userId=" + session.getUserId(), new Callback() {
            @Override public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> {
                    tvSync.setText("同步：失败");
                    Toast.makeText(HealthMainActivity.this, "获取健康数据失败：" + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
            }

            @Override public void onResponse(Call call, Response response) throws IOException {
                String body = response.body() != null ? response.body().string() : "";
                runOnUiThread(() -> {
                    try {
                        JSONObject obj = new JSONObject(body);
                        if (obj.optInt("code") != 200) {
                            tvSync.setText("同步：失败");
                            return;
                        }

                        JSONArray arr = obj.optJSONArray("data");
                        if (arr == null || arr.length() == 0) {
                            tvSync.setText("同步：完成");
                            tvBp.setText("血压：--/--");
                            tvHr.setText("心率：-- bpm");
                            tvBs.setText("血糖：-- mmol/L");
                            tvTime.setText("更新时间：--");
                            return;
                        }

                        Integer latestSp = null, latestDp = null, latestHr = null;
                        Double latestBs = null;
                        String latestTime = null;

                        for (int i = 0; i < arr.length(); i++) {
                            JSONObject r = arr.getJSONObject(i);

                            String type = getType(r);

                            int sp = optIntAny(r, "systolicPressure", "systolic");
                            int dp = optIntAny(r, "diastolicPressure", "diastolic");
                            int hr = optIntAny(r, "heartRate", "hr");
                            double bs = optDoubleAny(r, "bloodSugar", "bs", "sugar");
                            double value = optDoubleAny(r, "value");
                            String time = r.optString("recordTime", "");

                            if (hr <= 0 && "HR".equals(type) && value > 0) hr = (int) value;
                            if (bs <= 0 && "BS".equals(type) && value > 0) bs = value;

                            if ((latestSp == null || latestDp == null) && (sp > 0 || dp > 0)) {
                                latestSp = sp;
                                latestDp = dp;
                            }
                            if (latestHr == null && hr > 0) latestHr = hr;
                            if (latestBs == null && bs > 0) latestBs = bs;
                            if (latestTime == null && time != null && !time.trim().isEmpty()) latestTime = time;

                            if (latestSp != null && latestDp != null && latestHr != null
                                    && latestBs != null && latestTime != null) {
                                break;
                            }
                        }

                        tvSync.setText("同步：完成");
                        tvBp.setText("血压：" + (latestSp == null ? "--" : latestSp) + "/" + (latestDp == null ? "--" : latestDp));
                        tvHr.setText("心率：" + (latestHr == null ? "--" : latestHr) + " bpm");
                        tvBs.setText("血糖：" + (latestBs == null ? "--" : stripZero(latestBs)) + " mmol/L");
                        tvTime.setText("更新时间：" + (latestTime == null ? "--" : latestTime));

                    } catch (Exception e) {
                        tvSync.setText("同步：失败");
                    }
                });
            }
        });
    }

    private String getType(JSONObject r) {
        String t = r.optString("type", "");
        if (t == null || t.trim().isEmpty()) t = r.optString("recordType", "");
        return t == null ? "" : t.trim().toUpperCase(Locale.ROOT);
    }

    private int optIntAny(JSONObject o, String... keys) {
        for (String k : keys) {
            try {
                if (o.has(k) && !o.isNull(k)) {
                    Object v = o.get(k);
                    if (v instanceof Number) return ((Number) v).intValue();
                    String s = String.valueOf(v).trim();
                    if (!s.isEmpty()) return (int) Double.parseDouble(s);
                }
            } catch (Exception ignored) {}
        }
        return 0;
    }

    private double optDoubleAny(JSONObject o, String... keys) {
        for (String k : keys) {
            try {
                if (o.has(k) && !o.isNull(k)) {
                    Object v = o.get(k);
                    if (v instanceof Number) return ((Number) v).doubleValue();
                    String s = String.valueOf(v).trim();
                    if (!s.isEmpty()) return Double.parseDouble(s);
                }
            } catch (Exception ignored) {}
        }
        return 0;
    }

    private String stripZero(double d) {
        if (Math.abs(d - (int) d) < 0.000001) return String.valueOf((int) d);
        return String.valueOf(d);
    }
}