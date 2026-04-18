package com.yikanglife.app;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.location.Location;
import android.location.LocationManager;
import android.telephony.SmsManager;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import com.yikanglife.app.util.HttpUtil;
import com.yikanglife.app.util.UserSession;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.Response;

public class SosSendingActivity extends AppCompatActivity {
    private static final int REQ_PERM = 200;
    private static final long MAX_LOCATION_AGE = 10000; // 位置最大有效期10秒
    private static final float MIN_ACCURACY = 50; // 最小精度要求50米

    private UserSession session;
    private TextView tvLoc, tvCall, tvSms, tvBackend;
    private TextView tvLocDesc, tvCallDesc, tvSmsDesc, tvBackendDesc;
    private Button btnCallAgain, btnDone;

    private double lat = 0, lng = 0;
    private String addressText = "";
    private final ArrayList<String> contactPhones = new ArrayList<>();
    private String firstPhone = "";
    private boolean locOk = false;
    private int smsOkCount = 0;
    private volatile boolean backendOk = false;
    private boolean callStarted = false;
    private boolean hasLocationFromPrev = false;
    private volatile boolean flowCompleted = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sos_sending);

        session = new UserSession(this);

        ((TextView) findViewById(R.id.tv_title)).setText("发送中");
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        tvLoc = findViewById(R.id.tv_step_location);
        tvCall = findViewById(R.id.tv_step_call);
        tvSms = findViewById(R.id.tv_step_sms);
        tvBackend = findViewById(R.id.tv_step_backend);

        tvLocDesc = findViewById(R.id.tv_step_location_desc);
        tvCallDesc = findViewById(R.id.tv_step_call_desc);
        tvSmsDesc = findViewById(R.id.tv_step_sms_desc);
        tvBackendDesc = findViewById(R.id.tv_step_backend_desc);

        btnCallAgain = findViewById(R.id.btn_call_again);
        btnDone = findViewById(R.id.btn_done);

        btnDone.setEnabled(false); // 初始禁用，等流程完成
        btnDone.setText("处理中...");
        btnDone.setOnClickListener(v -> openResult());
        btnCallAgain.setOnClickListener(v -> {
            if (firstPhone.isEmpty()) {
                Toast.makeText(this, "没有可拨打联系人", Toast.LENGTH_SHORT).show();
                return;
            }
            startCall(firstPhone);
        });

        readLocationFromIntent();

        if (!hasAllPermissions()) {
            ActivityCompat.requestPermissions(this, new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.CALL_PHONE,
                    Manifest.permission.SEND_SMS
            }, REQ_PERM);
        } else {
            startFlow();
        }
    }

    private void readLocationFromIntent() {
        Intent intent = getIntent();
        hasLocationFromPrev = intent.getBooleanExtra("locOk", false);
        lat = intent.getDoubleExtra("lat", 0);
        lng = intent.getDoubleExtra("lng", 0);
        addressText = intent.getStringExtra("address");
        if (addressText == null) addressText = "";
    }

    private boolean hasAllPermissions() {
        return ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                && ActivityCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
                && ActivityCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED;
    }

    private void startFlow() {
        if (flowCompleted) return;

        setStep(tvLoc, "获取精确位置...", 0xFF1565C0);
        setStep(tvCall, "等待", 0xFF6B7280);
        setStep(tvSms, "等待", 0xFF6B7280);
        setStep(tvBackend, "等待", 0xFF6B7280);

        // 强制获取高精度实时位置
        getHighAccuracyLocation();
    }

    /**
     * 获取高精度位置（优先GPS，实时更新）
     */
    private void getHighAccuracyLocation() {
        LocationManager lm = (LocationManager) getSystemService(LOCATION_SERVICE);

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            useFallbackLocation("无定位权限");
            return;
        }

        // 检查定位服务是否开启
        boolean gpsEnabled = lm.isProviderEnabled(LocationManager.GPS_PROVIDER);
        boolean networkEnabled = lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER);

        if (!gpsEnabled && !networkEnabled) {
            useFallbackLocation("请开启GPS或网络定位");
            return;
        }

        // 获取所有可用位置，选择最优
        List<Location> allLocations = new ArrayList<>();

        // 获取GPS位置
        try {
            Location gpsLoc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            if (gpsLoc != null) {
                allLocations.add(gpsLoc);
                System.out.println("GPS缓存: " + formatLocation(gpsLoc));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        // 获取网络位置
        try {
            Location netLoc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            if (netLoc != null) {
                allLocations.add(netLoc);
                System.out.println("网络缓存: " + formatLocation(netLoc));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        // 获取融合位置（Android 12+）
        try {
            Location fusedLoc = lm.getLastKnownLocation(LocationManager.FUSED_PROVIDER);
            if (fusedLoc != null) {
                allLocations.add(fusedLoc);
                System.out.println("融合缓存: " + formatLocation(fusedLoc));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        // 选择最佳位置
        Location bestLocation = selectBestLocation(allLocations);

        // 如果缓存位置够新够准，直接使用
        if (bestLocation != null && isLocationFreshAndAccurate(bestLocation)) {
            useLocation(bestLocation, "高精度缓存");
            return;
        }

        // 否则请求实时更新
        tvLocDesc.setText("获取实时位置...");

        android.location.LocationListener listener = new android.location.LocationListener() {
            private int updateCount = 0;
            private Location bestRealTime = null;

            @Override
            public void onLocationChanged(@NonNull Location location) {
                updateCount++;
                System.out.println("实时更新 #" + updateCount + ": " + formatLocation(location));

                if (bestRealTime == null || location.getAccuracy() < bestRealTime.getAccuracy()) {
                    bestRealTime = location;
                }

                // GPS精度达到要求，或更新3次后停止
                if (location.getAccuracy() <= MIN_ACCURACY || updateCount >= 3) {
                    lm.removeUpdates(this);
                    useLocation(bestRealTime != null ? bestRealTime : location, "实时定位");
                }
            }

            @Override
            public void onProviderEnabled(@NonNull String provider) {}
            @Override
            public void onProviderDisabled(@NonNull String provider) {}
            @Override
            public void onStatusChanged(String provider, int status, Bundle extras) {}
        };

        // 同时请求GPS和网络定位
        try {
            if (gpsEnabled) {
                lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0, 0, listener);
            }
            if (networkEnabled) {
                lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 0, 0, listener);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        // 5秒超时
        new android.os.Handler(getMainLooper()).postDelayed(() -> {
            try {
                lm.removeUpdates(listener);
                if (!locOk) {
                    if (bestLocation != null) {
                        useLocation(bestLocation, "定位超时，使用缓存");
                    } else {
                        useFallbackLocation("定位失败");
                    }
                }
            } catch (Exception ignored) {}
        }, 5000);
    }

    private String formatLocation(Location loc) {
        return String.format("%.6f, %.6f (±%.1fm, %s, %d秒前)",
                loc.getLatitude(), loc.getLongitude(),
                loc.getAccuracy(), loc.getProvider(),
                (System.currentTimeMillis() - loc.getTime()) / 1000);
    }

    private Location selectBestLocation(List<Location> locations) {
        Location best = null;
        for (Location loc : locations) {
            if (best == null || isBetterLocation(loc, best)) {
                best = loc;
            }
        }
        return best;
    }

    private boolean isBetterLocation(Location newLoc, Location currentBest) {
        long timeDelta = newLoc.getTime() - currentBest.getTime();
        boolean isNewer = timeDelta > 0;
        int accuracyDelta = (int) (newLoc.getAccuracy() - currentBest.getAccuracy());
        boolean isMoreAccurate = accuracyDelta < -20;
        boolean isSameAccuracy = Math.abs(accuracyDelta) <= 20;

        if (isMoreAccurate) {
            return true;
        } else if (isNewer && isSameAccuracy) {
            return true;
        } else if (isNewer && timeDelta > 30000) {
            return true;
        }
        return false;
    }

    private boolean isLocationFreshAndAccurate(Location loc) {
        long age = System.currentTimeMillis() - loc.getTime();
        boolean fresh = age < MAX_LOCATION_AGE;
        boolean accurate = loc.getAccuracy() <= MIN_ACCURACY;
        System.out.println("位置评估: 年龄=" + age + "ms, 精度=" + loc.getAccuracy() + "m, 新鲜=" + fresh + ", 准确=" + accurate);
        return fresh && accurate;
    }

    private void useLocation(Location loc, String source) {
        locOk = true;
        lat = loc.getLatitude();
        lng = loc.getLongitude();
        addressText = ""; // 清空，让后端填充

        tvLocDesc.setText(String.format("定位成功[%s]\n%.6f, %.6f\n精度：±%.1f米",
                source, lat, lng, loc.getAccuracy()));
        setStep(tvLoc, "完成", 0xFF2E7D32);

        loadContactsThenRun();
    }

    private void useFallbackLocation(String reason) {
        if (hasLocationFromPrev && lat != 0 && lng != 0) {
            locOk = true;
            tvLocDesc.setText(reason + "，使用上次位置\n" + String.format("%.6f, %.6f", lat, lng));
            setStep(tvLoc, "完成", 0xFF2E7D32);
            loadContactsThenRun();
        } else {
            locOk = false;
            tvLocDesc.setText("定位失败：" + reason);
            setStep(tvLoc, "失败", 0xFFD32F2F);
            loadContactsThenRun();
        }
    }

    private void loadContactsThenRun() {
        setStep(tvCall, "进行中", 0xFF1565C0);
        tvCallDesc.setText("正在获取联系人...");

        HttpUtil.get("/contact/list?userId=" + session.getUserId(), new Callback() {
            @Override
            public void onFailure(@NonNull Call call, IOException e) {
                runOnUiThread(() -> {
                    contactPhones.clear();
                    firstPhone = "";
                    tvCallDesc.setText("未获取到联系人");
                    setStep(tvCall, "失败", 0xFFD32F2F);
                    startBackendFirst();
                });
            }

            @Override
            public void onResponse(@NonNull Call call, Response response) throws IOException {
                String body = response.body() != null ? response.body().string() : "";
                runOnUiThread(() -> {
                    try {
                        JSONObject obj = new JSONObject(body);
                        JSONArray arr = obj.optJSONArray("data");
                        contactPhones.clear();

                        if (arr != null) {
                            for (int i = 0; i < arr.length(); i++) {
                                String p = arr.getJSONObject(i).optString("contactPhone", "");
                                if (p != null && p.trim().length() == 11) {
                                    contactPhones.add(p.trim());
                                }
                            }
                        }

                        if (!contactPhones.isEmpty()) {
                            firstPhone = contactPhones.get(0);
                            callStarted = startCall(firstPhone);
                            tvCallDesc.setText("已发起拨号：" + maskPhone(firstPhone));
                            setStep(tvCall, callStarted ? "完成" : "失败", callStarted ? 0xFF2E7D32 : 0xFFD32F2F);
                        } else {
                            firstPhone = "";
                            tvCallDesc.setText("无联系人");
                            setStep(tvCall, "失败", 0xFFD32F2F);
                        }
                    } catch (Exception e) {
                        firstPhone = "";
                        tvCallDesc.setText("联系人解析失败");
                        setStep(tvCall, "失败", 0xFFD32F2F);
                    }
                    startBackendFirst();
                });
            }
        });
    }

    /**
     * 【关键修改】先执行后台写入，获取详细地址，再发送短信
     */
    private void startBackendFirst() {
        runOnUiThread(() -> {
            setStep(tvSms, "等待", 0xFF6B7280);
            tvSmsDesc.setText("正在获取位置信息...");
            setStep(tvBackend, "进行中", 0xFF1565C0);
            tvBackendDesc.setText("正在写入后台...");
        });

        // 在后台线程执行
        new Thread(() -> {
            doBackendWriteSync();
        }).start();
    }

    /**
     * 同步执行后台写入，等待地址返回
     */
    private void doBackendWriteSync() {
        if (flowCompleted) return;

        JSONObject json = new JSONObject();
        try {
            json.put("userId", session.getUserId());
            json.put("latitude", lat);
            json.put("longitude", lng);
            json.put("address", ""); // 空，让后端填充
        } catch (Exception ignored) {}

        System.out.println("开始后台写入: " + json.toString());

        // 使用同步请求，确保拿到地址后再发短信
        try {
            okhttp3.OkHttpClient client = new okhttp3.OkHttpClient.Builder()
                    .connectTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
                    .readTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
                    .build();

            okhttp3.RequestBody body = okhttp3.RequestBody.create(
                    json.toString(),
                    okhttp3.MediaType.parse("application/json; charset=utf-8"));

            okhttp3.Request request = new okhttp3.Request.Builder()
                    .url(HttpUtil.BASE_URL + "/sos/send")
                    .post(body)
                    .build();

            okhttp3.Response response = client.newCall(request).execute();
            String respBody = response.body() != null ? response.body().string() : "";

            System.out.println("后台写入响应: " + respBody);

            // 解析响应
            JSONObject obj = new JSONObject(respBody);
            backendOk = obj.optInt("code") == 200;

            // 【关键】获取后端返回的详细地址
            String serverAddress = obj.optString("address", "");
            double serverLat = obj.optDouble("wgsLat", lat);
            double serverLng = obj.optDouble("wgsLng", lng);

            if (!serverAddress.isEmpty() && !serverAddress.equals("null")) {
                addressText = serverAddress;
                System.out.println("后端返回地址: " + addressText);
            } else {
                addressText = "";
            }

            // 更新UI并发送短信
            final boolean finalBackendOk = backendOk;
            runOnUiThread(() -> {
                if (finalBackendOk) {
                    tvBackendDesc.setText("后台写入成功");
                    setStep(tvBackend, "完成", 0xFF2E7D32);
                } else {
                    tvBackendDesc.setText("后台写入失败");
                    setStep(tvBackend, "失败", 0xFFD32F2F);
                }
                runSmsWithAddress();
            });

        } catch (Exception e) {
            e.printStackTrace();
            backendOk = false;
            runOnUiThread(() -> {
                tvBackendDesc.setText("后台写入失败: " + e.getMessage());
                setStep(tvBackend, "失败", 0xFFD32F2F);
                runSmsWithAddress();
            });
        }
    }

    /**
     * 使用已获取的地址发送短信
     */
    private void runSmsWithAddress() {
        runOnUiThread(() -> {
            setStep(tvSms, "进行中", 0xFF1565C0);
            tvSmsDesc.setText("正在发送短信...");
        });

        new Thread(() -> {
            if (!contactPhones.isEmpty()) {
                String time = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA).format(new Date());

                // 坐标转换：WGS-84 → GCJ-02（用于地图链接）
                double[] gcjCoords = CoordinateConverter.wgs84ToGcj02(lat, lng);
                double gcjLat = gcjCoords[0];
                double gcjLng = gcjCoords[1];

                // 高德地图链接（GCJ-02坐标）
                String mapUrl = (lat != 0 || lng != 0) ?
                        String.format("https://uri.amap.com/marker?position=%.6f,%.6f&name=求助位置&coordinate=gaode",
                                gcjLng, gcjLat) : "";

                // ========== 【关键修复】位置信息 ==========
                String locationInfo;
                if (!addressText.isEmpty() && !addressText.contains("坐标：")) {
                    locationInfo = addressText;
                } else {
                    locationInfo = formatLocationFromCoords(lat, lng);
                }

                // ========== 【关键修复】坐标格式：明确标注纬度和经度 ==========
                String coordInfo = String.format("纬度：%.6f，经度：%.6f", lat, lng);

                // ========== 【关键修改】获取用户姓名 ==========
                String userName = session.getUserName();
                if (userName == null || userName.isEmpty() || "用户".equals(userName)) {
                    userName = "我"; // 如果没有设置姓名，用"我"
                }

                // ========== 【关键修改】构建短信内容（加上"我是XXX"）==========
                String msg = "【颐康生活SOS】我是" + userName + "，现在需要帮助！\n"
                        + "时间：" + time + "\n"
                        + "位置：" + locationInfo + "\n"
                        + "坐标：" + coordInfo;

                // 地图链接单独一行（如果有）
                if (!mapUrl.isEmpty()) {
                    msg = msg + "\n地图：" + mapUrl;
                }

                System.out.println("短信内容:\n" + msg);

                // 发送短信
                SmsManager sm = SmsManager.getDefault();
                for (String phone : contactPhones) {
                    try {
                        ArrayList<String> parts = sm.divideMessage(msg);
                        if (parts.size() == 1) {
                            sm.sendTextMessage(phone, null, msg, null, null);
                        } else {
                            sm.sendMultipartTextMessage(phone, null, parts, null, null);
                        }
                        smsOkCount++;
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            }

            // 更新UI
            final int finalSmsCount = smsOkCount;
            runOnUiThread(() -> {
                if (finalSmsCount > 0) {
                    tvSmsDesc.setText("短信发送成功 " + finalSmsCount + " 条");
                    setStep(tvSms, "完成", 0xFF2E7D32);
                } else {
                    tvSmsDesc.setText("短信发送失败");
                    setStep(tvSms, "失败", 0xFFD32F2F);
                }
                flowCompleted = true;
                btnDone.setEnabled(true);
                btnDone.setText("结束并返回");
            });
        }).start();
    }

    private String maskPhone(String phone) {
        if (phone.length() != 11) return phone;
        return phone.substring(0, 3) + "****" + phone.substring(7);
    }

    /**
     * 根据坐标格式化位置描述（当没有详细地址时）
     */
    private String formatLocationFromCoords(double lat, double lng) {
        String region = "";

        // 宜宾市范围
        if (lat > 28.0 && lat < 29.0 && lng > 104.0 && lng < 105.0) {
            region = "四川省宜宾市";
        }
        // 成都市范围
        else if (lat > 30.0 && lat < 31.5 && lng > 103.0 && lng < 104.5) {
            region = "四川省成都市";
        }

        if (!region.isEmpty()) {
            return region + String.format("（%.4f°, %.4f°）", lat, lng);
        }

        return String.format("%.4f°, %.4f°", lat, lng);
    }

    private boolean startCall(String phone) {
        try {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
            Intent intent = new Intent(Intent.ACTION_CALL, Uri.parse("tel:" + phone));
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void setStep(TextView tv, String text, int color) {
        tv.setText(text);
        tv.setTextColor(color);
    }

    private void openResult() {
        Intent it = new Intent(this, SosResultActivity.class);
        it.putExtra("locOk", locOk);
        it.putExtra("smsOkCount", smsOkCount);
        it.putExtra("backendOk", backendOk);
        it.putExtra("callStarted", callStarted);
        it.putExtra("address", addressText);
        it.putExtra("lat", lat);
        it.putExtra("lng", lng);
        startActivity(it);
        finish();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_PERM) {
            startFlow();
        }
    }
}