package com.yikanglife.app;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.yikanglife.app.util.HttpUtil;
import com.yikanglife.app.util.UserSession;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.Response;

public class SosConfirmActivity extends AppCompatActivity {
    private CountDownTimer timer;
    private int secondsLeft = 20;
    private TextView tvContactsPreview, tvCountdownTitle, tvLocationState;
    private ProgressBar pb;
    private UserSession session;
    private FusedLocationProviderClient fused;
    private double lat = 0, lng = 0;
    private String addressText = "";
    private boolean locOk = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sos_confirm);
        session = new UserSession(this);
        fused = LocationServices.getFusedLocationProviderClient(this);

        boolean isTest = getIntent().getBooleanExtra("isTest", false);
        ((TextView)findViewById(R.id.tv_title)).setText("确认求助");
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        tvCountdownTitle = findViewById(R.id.tv_countdown_title);
        tvLocationState = findViewById(R.id.tv_location_state);
        pb = findViewById(R.id.pb);
        Button btnCancel = findViewById(R.id.btn_cancel);
        Button btnSendNow = findViewById(R.id.btn_send_now);
        tvContactsPreview = findViewById(R.id.tv_contacts_preview);

        loadRealContacts();
        startLocationUpdate();

        btnCancel.setOnClickListener(v -> finish());
        btnSendNow.setOnClickListener(v -> goSending(isTest));

        pb.setMax(20);
        pb.setProgress(20);

        timer = new CountDownTimer(20000, 1000) {
            @Override
            public void onTick(long ms) {
                secondsLeft--;
                tvCountdownTitle.setText(secondsLeft + " 秒后将自动发送");
                pb.setProgress(secondsLeft);
            }
            @Override
            public void onFinish() {
                goSending(isTest);
            }
        }.start();
    }

    // 只获取坐标，不转地址
    private void startLocationUpdate() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        fused.getLastLocation().addOnSuccessListener(this, location -> {
            if (location != null) {
                locOk = true;
                lat = location.getLatitude();
                lng = location.getLongitude();
                addressText = "";

                // ========== 【新增】转换坐标用于显示 ==========
                double[] gcj = CoordinateConverter.wgs84ToGcj02(lat, lng);

                runOnUiThread(() -> {
                    tvCountdownTitle.setText("✅ 定位成功，" + secondsLeft + " 秒后发送");
                    // 显示两种坐标，方便调试
                    tvLocationState.setText(String.format(
                            "GPS: %.5f, %.5f\n高德: %.5f, %.5f",
                            lat, lng, gcj[0], gcj[1]));
                });
            } else {
                requestFreshLocation();
            }
        }).addOnFailureListener(e -> {
            requestFreshLocation();
        });
    }

    // 请求新鲜定位
    private void requestFreshLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        com.google.android.gms.location.LocationRequest request =
                new com.google.android.gms.location.LocationRequest.Builder(10000).build();

        com.google.android.gms.location.LocationCallback callback =
                new com.google.android.gms.location.LocationCallback() {
                    @Override
                    public void onLocationResult(@NonNull com.google.android.gms.location.LocationResult locationResult) {
                        Location location = locationResult.getLastLocation();
                        if (location != null) {
                            locOk = true;
                            lat = location.getLatitude();
                            lng = location.getLongitude();
                            addressText = "";
                            runOnUiThread(() -> {
                                tvCountdownTitle.setText("✅ 定位成功，" + secondsLeft + " 秒后发送");
                                tvLocationState.setText("坐标：" + String.format("%.5f, %.5f", lat, lng));
                            });
                        }
                        fused.removeLocationUpdates(this);
                    }
                };

        fused.requestLocationUpdates(request, callback, null);
        new android.os.Handler(getMainLooper()).postDelayed(() -> {
            fused.removeLocationUpdates(callback);
        }, 5000);
    }

    private void loadRealContacts() {
        tvContactsPreview.setText("正在读取联系人...");
        HttpUtil.get("/contact/list?userId=" + session.getUserId(), new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                runOnUiThread(() -> tvContactsPreview.setText("暂无联系人，请先添加"));
            }
            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                String body = response.body() != null ? response.body().string() : "";
                runOnUiThread(() -> {
                    try {
                        JSONObject obj = new JSONObject(body);
                        JSONArray arr = obj.optJSONArray("data");
                        if (arr != null && arr.length() > 0) {
                            StringBuilder sb = new StringBuilder();
                            for (int i = 0; i < arr.length(); i++) {
                                JSONObject c = arr.getJSONObject(i);
                                String rel = c.optString("relationship", "");
                                String name = c.optString("contactName", "");
                                sb.append(rel).append(":").append(name);
                                if (i < arr.length() - 1) sb.append(" | ");
                            }
                            tvContactsPreview.setText(sb.toString());
                        } else {
                            tvContactsPreview.setText("尚未设置紧急联系人");
                        }
                    } catch (Exception e) {
                        tvContactsPreview.setText("联系人加载失败");
                    }
                });
            }
        });
    }

    private void goSending(boolean isTest){
        if (timer != null) timer.cancel();
        Intent it = new Intent(this, SosSendingActivity.class);
        it.putExtra("isTest", isTest);
        it.putExtra("lat", lat);
        it.putExtra("lng", lng);
        it.putExtra("address", addressText);
        it.putExtra("locOk", locOk);
        startActivity(it);
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (timer != null) timer.cancel();
    }
}