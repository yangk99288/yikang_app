package com.yikanglife.app;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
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

public class HealthHistoryActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private TextView tvEmpty, tvTitle;
    private FrameLayout btnBack;
    private HealthRecordAdapter adapter;
    private List<HealthRecord> records = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_health_history);

        tvTitle = findViewById(R.id.tv_title);
        btnBack = findViewById(R.id.btn_back);
        tvTitle.setText("健康记录");
        btnBack.setOnClickListener(v -> finish());

        recyclerView = findViewById(R.id.recycler_view);
        tvEmpty = findViewById(R.id.tv_empty);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new HealthRecordAdapter(records, this::onDeleteClick);
        recyclerView.setAdapter(adapter);

        findViewById(R.id.btn_add).setOnClickListener(v -> {
            startActivity(new Intent(this, ChooseRecordTypeActivity.class));
        });

        loadData();
    }

    private void onDeleteClick(HealthRecord record, int position) {
        String message = "确定要删除这条" + record.label + "记录吗？";
        ConfirmDeleteDialog.show(this, "确认删除", message, () -> {
            deleteRecord(record.id, position);
        });
    }

    private void deleteRecord(long recordId, int position) {
        JSONObject json = new JSONObject();
        try {
            json.put("id", recordId);
            json.put("userId", new UserSession(this).getUserId());
        } catch (Exception ignored) {}

        HttpUtil.post("/health/delete", json.toString(), new Callback() {
            @Override public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> Toast.makeText(HealthHistoryActivity.this,
                        "删除失败: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            }
            @Override public void onResponse(Call call, Response response) throws IOException {
                String body = response.body() != null ? response.body().string() : "";
                runOnUiThread(() -> {
                    try {
                        JSONObject obj = new JSONObject(body);
                        if (obj.optInt("code") == 200) {
                            records.remove(position);
                            adapter.notifyItemRemoved(position);
                            if (records.isEmpty()) {
                                tvEmpty.setVisibility(View.VISIBLE);
                                recyclerView.setVisibility(View.GONE);
                            }
                            Toast.makeText(HealthHistoryActivity.this, "删除成功", Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        Toast.makeText(HealthHistoryActivity.this, "删除失败", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    @Override protected void onResume() {
        super.onResume();
        loadData();
    }

    private void loadData() {
        UserSession session = new UserSession(this);
        long userId = session.getUserId();

        HttpUtil.get("/health/list?userId=" + userId, new Callback() {
            @Override public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> Toast.makeText(HealthHistoryActivity.this,
                        "加载失败", Toast.LENGTH_SHORT).show());
            }
            @Override public void onResponse(Call call, Response response) throws IOException {
                String body = response.body() != null ? response.body().string() : "";
                Log.d("HealthHistory", "响应: " + body);

                runOnUiThread(() -> {
                    try {
                        JSONObject obj = new JSONObject(body);
                        if (obj.optInt("code") != 200) {
                            Toast.makeText(HealthHistoryActivity.this, "加载失败", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        records.clear();
                        JSONArray arr = obj.optJSONArray("data");
                        if (arr != null) {
                            for (int i = 0; i < arr.length(); i++) {
                                try {
                                    JSONObject r = arr.getJSONObject(i);
                                    HealthRecord record = parseRecord(r);
                                    if (record != null) {
                                        records.add(record);
                                    }
                                } catch (Exception e) {
                                    Log.e("HealthHistory", "解析单条记录失败", e);
                                }
                            }
                        }

                        adapter.notifyDataSetChanged();

                        if (records.isEmpty()) {
                            tvEmpty.setVisibility(View.VISIBLE);
                            recyclerView.setVisibility(View.GONE);
                        } else {
                            tvEmpty.setVisibility(View.GONE);
                            recyclerView.setVisibility(View.VISIBLE);
                        }
                    } catch (Exception e) {
                        Log.e("HealthHistory", "解析错误", e);
                        Toast.makeText(HealthHistoryActivity.this,
                                "解析错误: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    // ========== 关键修复：完善 parseRecord 方法 ==========
    private HealthRecord parseRecord(JSONObject r) {
        HealthRecord record = new HealthRecord();

        try {
            record.id = r.optLong("id");
            record.recordTime = r.optString("recordTime", r.optString("createTime", ""));
            record.createTime = r.optString("createTime", record.recordTime);

            // 解析各种指标
            record.systolicPressure = optIntAny(r, "systolicPressure", "systolic");
            record.diastolicPressure = optIntAny(r, "diastolicPressure", "diastolic");
            record.bloodSugarFasting = optDoubleAny(r, "bloodSugarFasting", "fastingSugar");
            record.bloodSugarPost = optDoubleAny(r, "bloodSugarPost", "postSugar");
            record.bloodSugar = optDoubleAny(r, "bloodSugar", "sugar");
            record.bloodFatTc = optDoubleAny(r, "bloodFatTc", "tc");
            record.bloodFatLdl = optDoubleAny(r, "bloodFatLdl", "ldl");
            record.bloodFatHdl = optDoubleAny(r, "bloodFatHdl", "hdl");
            record.bloodFatTg = optDoubleAny(r, "bloodFatTg", "tg");
            record.heartRate = optIntAny(r, "heartRate", "hr");
            record.weight = optDoubleAny(r, "weight");
            record.uricAcid = optDoubleAny(r, "uricAcid", "ua");
            record.hemoglobin = optDoubleAny(r, "hemoglobin", "hgb");
            record.boneDensity = optDoubleAny(r, "boneDensity", "bone");
            record.bloodOxygen = optDoubleAny(r, "bloodOxygen", "bo", "oxygen");
            record.temperature = optDoubleAny(r, "temperature", "temp");
            record.sleepDuration = optIntAny(r, "sleepDuration", "sleep");
            record.stepCount = optIntAny(r, "stepCount", "steps");

            // 分析结果
            record.bloodPressureLevel = r.optString("bloodPressureLevel", "");
            record.bloodSugarLevel = r.optString("bloodSugarLevel", "");
            record.healthRisk = r.optString("healthRisk", "");
            record.advice = r.optString("advice", "");
            record.remark = r.optString("remark", "");

            // 关键：生成显示用的 label, value, unit
            generateDisplayInfo(record);

        } catch (Exception e) {
            Log.e("HealthHistory", "解析记录异常", e);
            return null;
        }

        return record;
    }

    // 生成显示信息
    private void generateDisplayInfo(HealthRecord record) {
        // 判断这是什么类型的记录，生成对应的显示文本
        if (record.systolicPressure > 0 || record.diastolicPressure > 0) {
            record.type = "BP";
            record.label = "血压";
            record.value = record.systolicPressure + "/" + record.diastolicPressure;
            record.unit = "mmHg";
        } else if (record.bloodSugarFasting > 0) {
            record.type = "BS_F";
            record.label = "空腹血糖";
            record.value = String.valueOf(record.bloodSugarFasting);
            record.unit = "mmol/L";
        } else if (record.bloodSugarPost > 0) {
            record.type = "BS_P";
            record.label = "餐后血糖";
            record.value = String.valueOf(record.bloodSugarPost);
            record.unit = "mmol/L";
        } else if (record.bloodSugar > 0) {
            record.type = "BS";
            record.label = "血糖";
            record.value = String.valueOf(record.bloodSugar);
            record.unit = "mmol/L";
        } else if (record.bloodFatTc > 0) {
            record.type = "TC";
            record.label = "总胆固醇";
            record.value = String.valueOf(record.bloodFatTc);
            record.unit = "mmol/L";
        } else if (record.bloodFatLdl > 0) {
            record.type = "LDL";
            record.label = "低密度脂蛋白";
            record.value = String.valueOf(record.bloodFatLdl);
            record.unit = "mmol/L";
        } else if (record.bloodFatHdl > 0) {
            record.type = "HDL";
            record.label = "高密度脂蛋白";
            record.value = String.valueOf(record.bloodFatHdl);
            record.unit = "mmol/L";
        } else if (record.bloodFatTg > 0) {
            record.type = "TG";
            record.label = "甘油三酯";
            record.value = String.valueOf(record.bloodFatTg);
            record.unit = "mmol/L";
        } else if (record.heartRate > 0) {
            record.type = "HR";
            record.label = "心率";
            record.value = String.valueOf(record.heartRate);
            record.unit = "次/分";
        } else if (record.weight > 0) {
            record.type = "WT";
            record.label = "体重";
            record.value = String.valueOf(record.weight);
            record.unit = "kg";
        } else if (record.uricAcid > 0) {
            record.type = "UA";
            record.label = "尿酸";
            record.value = String.valueOf((int)record.uricAcid);
            record.unit = "μmol/L";
        } else if (record.hemoglobin > 0) {
            record.type = "HGB";
            record.label = "血红蛋白";
            record.value = String.valueOf((int)record.hemoglobin);
            record.unit = "g/L";
        } else if (record.boneDensity != 0) {  // 骨密度可能为负值
            record.type = "BONE";
            record.label = "骨密度";
            record.value = String.valueOf(record.boneDensity);
            record.unit = "T值";
        } else if (record.bloodOxygen > 0) {
            record.type = "BO";
            record.label = "血氧";
            record.value = String.valueOf((int)record.bloodOxygen);
            record.unit = "%";
        } else if (record.temperature > 0) {
            record.type = "TEMP";
            record.label = "体温";
            record.value = String.valueOf(record.temperature);
            record.unit = "℃";
        } else if (record.sleepDuration > 0) {
            record.type = "SLEEP";
            record.label = "睡眠";
            record.value = String.format(Locale.CHINA, "%.1f", record.sleepDuration / 60.0);
            record.unit = "小时";
        } else if (record.stepCount > 0) {
            record.type = "STEP";
            record.label = "步数";
            record.value = String.valueOf(record.stepCount);
            record.unit = "步";
        } else {
            // 未知类型
            record.type = "UNKNOWN";
            record.label = "未知";
            record.value = "--";
            record.unit = "";
        }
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

    // ========== 数据类 ==========
    static class HealthRecord {
        long id;
        String recordTime;
        String createTime;

        // 血压
        int systolicPressure;
        int diastolicPressure;

        // 血糖
        double bloodSugar;
        double bloodSugarFasting;
        double bloodSugarPost;

        // 血脂
        double bloodFatTc;
        double bloodFatLdl;
        double bloodFatHdl;
        double bloodFatTg;

        // 其他
        int heartRate;
        double weight;
        double uricAcid;
        double hemoglobin;
        double boneDensity;
        double bloodOxygen;
        double temperature;
        int sleepDuration;
        int stepCount;

        // 分析结果
        String bloodPressureLevel;
        String bloodSugarLevel;
        String healthRisk;
        String advice;
        String remark;

        // 显示用字段
        String type;
        String label;
        String value;
        String unit;
    }

    interface OnDeleteClickListener {
        void onDeleteClick(HealthRecord record, int position);
    }

    // ========== 适配器 ==========
    class HealthRecordAdapter extends RecyclerView.Adapter<HealthRecordAdapter.ViewHolder> {
        private List<HealthRecord> data;
        private OnDeleteClickListener deleteListener;

        HealthRecordAdapter(List<HealthRecord> data, OnDeleteClickListener listener) {
            this.data = data;
            this.deleteListener = listener;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_health_history, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            HealthRecord r = data.get(position);

            // 格式化时间
            String timeStr = r.createTime;
            try {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA);
                Date date = sdf.parse(r.createTime);
                if (date != null) {
                    timeStr = sdf.format(date);
                }
            } catch (Exception ignored) {}

            holder.tvTime.setText(timeStr);

            // 关键修复：使用 label, value, unit 显示
            String displayText = r.label + ": " + r.value + " " + r.unit;
            holder.tvContent.setText(displayText);

            // 删除按钮
            holder.btnDelete.setOnClickListener(v -> {
                if (deleteListener != null) {
                    deleteListener.onDeleteClick(r, holder.getAdapterPosition());
                }
            });
        }

        @Override
        public int getItemCount() {
            return data.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvTime, tvContent;
            TextView btnDelete;

            ViewHolder(View itemView) {
                super(itemView);
                tvTime = itemView.findViewById(R.id.tv_time);
                tvContent = itemView.findViewById(R.id.tv_content);
                btnDelete = itemView.findViewById(R.id.btn_delete);
            }
        }
    }
}