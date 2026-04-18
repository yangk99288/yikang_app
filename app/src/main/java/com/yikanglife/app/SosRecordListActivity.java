package com.yikanglife.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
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

public class SosRecordListActivity extends AppCompatActivity {

    private UserSession session;
    private ProgressBar pb;
    private TextView tvEmpty;
    private SosRecordAdapter adapter;
    private final List<SosRecordUiModel> list = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sos_record_list);

        session = new UserSession(this);

        ((TextView) findViewById(R.id.tv_title)).setText("求助记录");
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        pb = findViewById(R.id.progress_bar);
        tvEmpty = findViewById(R.id.tv_empty);

        RecyclerView rv = findViewById(R.id.rv);
        rv.setLayoutManager(new LinearLayoutManager(this));

        // 使用新的适配器，支持日期时间分开显示
        adapter = new SosRecordAdapter(list, model -> {
            Intent it = new Intent(SosRecordListActivity.this, SosRecordDetailActivity.class);
            it.putExtra("recordId", model.id);
            it.putExtra("status", model.statusText);
            it.putExtra("time", model.fullTime); // 传递完整时间给详情页
            it.putExtra("desc", model.desc);
            it.putExtra("address", model.address);
            it.putExtra("lat", model.lat);
            it.putExtra("lng", model.lng);
            it.putExtra("rawStatus", model.rawStatus);
            startActivity(it);
        });
        rv.setAdapter(adapter);

        loadFromServer();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadFromServer();
    }

    private void loadFromServer() {
        pb.setVisibility(View.VISIBLE);
        tvEmpty.setVisibility(View.GONE);

        HttpUtil.get("/sos/listAll", new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> {
                    pb.setVisibility(View.GONE);
                    Toast.makeText(SosRecordListActivity.this,
                            "加载失败：" + e.getMessage(), Toast.LENGTH_LONG).show();
                    tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
                });
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                String body = response.body() != null ? response.body().string() : "";
                runOnUiThread(() -> {
                    pb.setVisibility(View.GONE);
                    try {
                        JSONObject obj = new JSONObject(body);
                        if (obj.optInt("code") != 200) {
                            tvEmpty.setVisibility(View.VISIBLE);
                            return;
                        }

                        long myUserId = session.getUserId();
                        JSONArray arr = obj.optJSONArray("data");
                        list.clear();

                        if (arr != null) {
                            for (int i = 0; i < arr.length(); i++) {
                                JSONObject s = arr.getJSONObject(i);
                                long userId = s.optLong("userId", -1);
                                if (userId != myUserId) continue;

                                long id = s.optLong("id");
                                String time = s.optString("createdAt", "时间未知");
                                String address = s.optString("address", "");
                                double lat = 0;
                                double lng = 0;
                                if ((address == null || address.isEmpty()) && (lat != 0 || lng != 0)) {
                                    address = "";
                                }
                                lat = s.optDouble("latitude", 0);
                                lng = s.optDouble("longitude", 0);
                                int status = s.optInt("status", 0);
                                String statusText = mapStatus(status);
                                String desc = (address == null || address.trim().isEmpty())
                                        ? ("坐标：" + lat + "," + lng)
                                        : ("位置：" + address);

                                // 解析时间，拆分日期和时间
                                String[] parsed = parseTime(time);
                                String dateStr = parsed[0]; // "03月29日"
                                String timeStr = parsed[1]; // "21:20:32"
                                String fullTime = parsed[2]; // 完整格式备用

                                list.add(new SosRecordUiModel(id, statusText, dateStr, timeStr,
                                        fullTime, desc, address, lat, lng, status));
                            }
                        }

                        adapter.notifyDataSetChanged();
                        tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);

                    } catch (Exception e) {
                        tvEmpty.setVisibility(View.VISIBLE);
                    }
                });
            }
        });
    }

    /**
     * 解析 ISO-8601 格式时间，转换为友好显示格式
     * 返回: ["3月29日", "21:20:32", "2026年3月29日 21:20:32"]
     */
    private String[] parseTime(String isoTime) {
        String[] result = {"--月--日", "--:--:--", isoTime};

        if (isoTime == null || isoTime.isEmpty()) {
            return result;
        }

        try {
            // 标准化处理
            String normalized = isoTime.replace("T", " ");

            // 去掉毫秒和时区
            if (normalized.contains(".")) {
                normalized = normalized.substring(0, normalized.indexOf("."));
            }

            // 解析成 Date
            SimpleDateFormat parser = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA);
            Date date = parser.parse(normalized);

            if (date != null) {
                // 格式化日期：3月29日（去掉前导零）
                SimpleDateFormat dateFmt = new SimpleDateFormat("M月d日", Locale.CHINA);
                result[0] = dateFmt.format(date);

                // 格式化时间：21:20:32
                SimpleDateFormat timeFmt = new SimpleDateFormat("HH:mm:ss", Locale.CHINA);
                result[1] = timeFmt.format(date);

                // 完整格式：2026年3月29日 21:20:32
                SimpleDateFormat fullFmt = new SimpleDateFormat("yyyy年M月d日 HH:mm:ss", Locale.CHINA);
                result[2] = fullFmt.format(date);
            }
        } catch (Exception e) {
            // 解析失败，使用应急处理
            if (isoTime.contains("T")) {
                String[] parts = isoTime.split("T");
                if (parts.length == 2) {
                    String datePart = parts[0]; // 2026-03-29
                    String timePart = parts[1]; // 21:20:32...

                    // 简化日期，去掉前导零
                    if (datePart.length() >= 10) {
                        String month = datePart.substring(5, 7);
                        String day = datePart.substring(8, 10);
                        // 去掉前导零
                        month = month.startsWith("0") ? month.substring(1) : month;
                        day = day.startsWith("0") ? day.substring(1) : day;
                        result[0] = month + "月" + day + "日";
                    }

                    // 简化时间
                    if (timePart.length() >= 8) {
                        result[1] = timePart.substring(0, 8);
                    }

                    result[2] = datePart + " " + result[1];
                }
            }
        }

        return result;
    }

    private String mapStatus(int status) {
        if (status == 2) return "已结案";
        if (status == 1) return "已处理";
        return "已发送";
    }

    // ========== 数据模型（新增 date/time 分开字段）==========

    public static class SosRecordUiModel {
        public final long id;
        public final String statusText;
        public final String date;      // 日期：03月29日
        public final String time;      // 时间：21:20:32
        public final String fullTime;  // 完整时间（给详情页用）
        public final String desc;
        public final String address;
        public final double lat, lng;
        public final int rawStatus;

        public SosRecordUiModel(long id, String statusText, String date, String time,
                                String fullTime, String desc, String address,
                                double lat, double lng, int rawStatus) {
            this.id = id;
            this.statusText = statusText;
            this.date = date;
            this.time = time;
            this.fullTime = fullTime;
            this.desc = desc;
            this.address = address;
            this.lat = lat;
            this.lng = lng;
            this.rawStatus = rawStatus;
        }
    }

    // ========== 适配器 ==========

    public static class SosRecordAdapter extends RecyclerView.Adapter<SosRecordAdapter.VH> {

        public interface OnClick {
            void onClick(SosRecordUiModel m);
        }

        private final List<SosRecordUiModel> data;
        private final OnClick onClick;

        public SosRecordAdapter(List<SosRecordUiModel> data, OnClick onClick) {
            this.data = data;
            this.onClick = onClick;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_sos_record, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            SosRecordUiModel m = data.get(pos);

            // 分开显示日期和时间
            h.tvDate.setText(m.date);      // 03月29日
            h.tvTime.setText(m.time);      // 21:20:32
            h.tvStatus.setText(m.statusText);

            // 状态图标颜色
            if ("已结案".equals(m.statusText)) {
                h.tvAvatar.setText("✓");
                h.tvAvatar.setTextColor(0xFF2E7D32);
            } else if ("已处理".equals(m.statusText)) {
                h.tvAvatar.setText("SOS");
                h.tvAvatar.setTextColor(0xFF1565C0);
            } else {
                h.tvAvatar.setText("SOS");
                h.tvAvatar.setTextColor(0xFFD32F2F);
            }

            h.itemView.setOnClickListener(v -> onClick.onClick(m));
            h.tvDetail.setOnClickListener(v -> onClick.onClick(m));
        }

        @Override
        public int getItemCount() {
            return data.size();
        }

        static class VH extends RecyclerView.ViewHolder {
            TextView tvAvatar, tvDate, tvTime, tvStatus, tvDetail;

            VH(@NonNull View v) {
                super(v);
                tvAvatar = v.findViewById(R.id.tv_avatar);
                tvDate = v.findViewById(R.id.tv_date);
                tvTime = v.findViewById(R.id.tv_time);
                tvStatus = v.findViewById(R.id.tv_status);
                tvDetail = v.findViewById(R.id.tv_detail);
            }
        }
    }
}