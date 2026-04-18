package com.yikanglife.app;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.yikanglife.app.util.HttpUtil;
import com.yikanglife.app.util.UserSession;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.Response;

public class HealthHomeFragment extends Fragment {
    // 核心指标
    private TextView tvSync, tvHealthScore, tvHealthStatus, tvBp, tvBpLevel;
    private TextView tvBsFasting, tvBsPost, tvHr;
    // 血脂
    private TextView tvTc, tvLdl, tvHdl, tvTg;
    // 其他指标
    private TextView tvWeight, tvUric, tvHgb, tvBone, tvOxygen, tvTemp;
    // 生活方式
    private TextView tvSleep, tvSteps;

    // 保存评分结果
    private int currentScore = 100;
    private List<HealthScoreUtil.ScoreDetail> currentDetails;
    private View scoreDetailBtn;

    public HealthHomeFragment() {
        super(R.layout.fragment_health_home);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);
        initViews(v);

        // 设置按钮点击
        v.findViewById(R.id.btn_record).setOnClickListener(x -> {
            startActivity(new Intent(requireContext(), ChooseRecordTypeActivity.class));
        });
        v.findViewById(R.id.btn_analysis).setOnClickListener(x -> {
            startActivity(new Intent(requireContext(), HealthAnalysisActivity.class));
        });
        v.findViewById(R.id.btn_history).setOnClickListener(x -> {
            startActivity(new Intent(requireContext(), HealthHistoryActivity.class));
        });

        // 评分详情按钮
        scoreDetailBtn = v.findViewById(R.id.btn_score_detail);
        if (scoreDetailBtn != null) {
            scoreDetailBtn.setOnClickListener(x -> {
                if (currentDetails != null) {
                    Intent it = new Intent(requireContext(), ScoreDetailActivity.class);
                    it.putExtra("score", currentScore);
                    it.putExtra("details", (java.io.Serializable) currentDetails);
                    startActivity(it);
                }
            });
        }
    }

    private void initViews(View v) {
        tvSync = v.findViewById(R.id.tv_sync);
        tvHealthScore = v.findViewById(R.id.tv_health_score);
        tvHealthStatus = v.findViewById(R.id.tv_health_status);

        // 核心指标
        tvBp = v.findViewById(R.id.tv_bp);
        tvBpLevel = v.findViewById(R.id.tv_bp_level);
        tvBsFasting = v.findViewById(R.id.tv_bs_fasting);
        tvBsPost = v.findViewById(R.id.tv_bs_post);
        tvHr = v.findViewById(R.id.tv_hr);

        // 血脂
        tvTc = v.findViewById(R.id.tv_tc);
        tvLdl = v.findViewById(R.id.tv_ldl);
        tvHdl = v.findViewById(R.id.tv_hdl);
        tvTg = v.findViewById(R.id.tv_tg);

        // 其他指标
        tvWeight = v.findViewById(R.id.tv_weight);
        tvUric = v.findViewById(R.id.tv_uric);
        tvHgb = v.findViewById(R.id.tv_hgb);
        tvBone = v.findViewById(R.id.tv_bone);
        tvOxygen = v.findViewById(R.id.tv_oxygen);
        tvTemp = v.findViewById(R.id.tv_temp);

        // 生活方式
        tvSleep = v.findViewById(R.id.tv_sleep);
        tvSteps = v.findViewById(R.id.tv_steps);
    }

    @Override
    public void onResume() {
        super.onResume();
        loadLatest();
    }

    private void loadLatest() {
        UserSession session = new UserSession(requireContext());
        long userId = session.getUserId();

        if (tvSync != null) {
            tvSync.setText("同步：进行中...");
        }

        HttpUtil.get("/health/list?userId=" + userId, new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    if (tvSync != null) {
                        tvSync.setText("同步：失败");
                    }
                    Toast.makeText(requireContext(), "加载失败", Toast.LENGTH_SHORT).show();
                });
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                String body = response.body() != null ? response.body().string() : "";
                if (!isAdded()) return;

                requireActivity().runOnUiThread(() -> {
                    try {
                        JSONObject obj = new JSONObject(body);
                        if (obj.optInt("code") != 200) {
                            if (tvSync != null) tvSync.setText("同步：失败");
                            return;
                        }

                        JSONArray arr = obj.optJSONArray("data");
                        HealthDataSummary summary = analyzeHealthData(arr);

                        // 使用统一评分工具
                        HealthScoreUtil.HealthData d = new HealthScoreUtil.HealthData();
                        d.sys = summary.sys;
                        d.dia = summary.dia;
                        d.bsFasting = summary.bsFasting;
                        d.bsPost = summary.bsPost;
                        d.hr = summary.hr;
                        d.tc = summary.tc;
                        d.ldl = summary.ldl;
                        d.hdl = summary.hdl;
                        d.tg = summary.tg;
                        d.weight = summary.weight;
                        d.uric = summary.uric;
                        d.hgb = summary.hgb;
                        d.bone = summary.bone;
                        d.oxygen = summary.oxygen;
                        d.temp = summary.temp;
                        d.sleep = summary.sleep;
                        d.steps = summary.steps;

                        HealthScoreUtil.ScoreResult result = HealthScoreUtil.calculate(d);
                        currentScore = result.score;
                        currentDetails = result.details;

                        summary.abnormalCount = result.abnormalCount;
                        summary.riskCount = result.riskCount;

                        if (tvHealthScore != null) {
                            tvHealthScore.setText(String.valueOf(currentScore));
                            tvHealthScore.setTextColor(0xFFFFFFFF);
                        }

                        String status = HealthScoreUtil.getScoreLevel(currentScore);
                        if (summary.abnormalCount > 0) {
                            status = status + " · " + summary.abnormalCount + "项异常";
                        }
                        if (tvHealthStatus != null) {
                            tvHealthStatus.setText(status);
                        }

                        displayLatestData(arr, summary);

                        if (tvSync != null) {
                            tvSync.setText("同步：完成");
                        }

                    } catch (Exception e) {
                        if (tvSync != null) {
                            tvSync.setText("同步：失败");
                        }
                        e.printStackTrace();
                    }
                });
            }
        });
    }

    // ========== 健康数据分析类 ==========
    static class HealthDataSummary {
        int sys = 0, dia = 0;
        String bpLevel = "";
        double bsFasting = 0, bsPost = 0;
        String bsFastingLevel = "", bsPostLevel = "";
        int hr = 0;
        String hrLevel = "";
        double tc = 0, ldl = 0, hdl = 0, tg = 0;
        double weight = 0, uric = 0, hgb = 0, bone = 0, oxygen = 0, temp = 0;
        int sleep = 0, steps = 0;
        String sleepLevel = "", stepsLevel = "";
        int abnormalCount = 0;
        int riskCount = 0;
    }

    private HealthDataSummary analyzeHealthData(JSONArray records) {
        HealthDataSummary s = new HealthDataSummary();
        if (records == null) return s;

        for (int i = 0; i < records.length(); i++) {
            try {
                JSONObject r = records.optJSONObject(i);
                if (r == null) continue;

                // 血压
                if (s.sys == 0) {
                    s.sys = r.optInt("systolicPressure", 0);
                    s.dia = r.optInt("diastolicPressure", 0);
                }
                // 空腹血糖
                if (s.bsFasting == 0) s.bsFasting = r.optDouble("bloodSugarFasting", 0);
                // 餐后血糖
                if (s.bsPost == 0) s.bsPost = r.optDouble("bloodSugarPost", 0);
                // 心率
                if (s.hr == 0) s.hr = r.optInt("heartRate", 0);
                // 血脂
                if (s.tc == 0) s.tc = r.optDouble("bloodFatTc", 0);
                if (s.ldl == 0) s.ldl = r.optDouble("bloodFatLdl", 0);
                if (s.hdl == 0) s.hdl = r.optDouble("bloodFatHdl", 0);
                if (s.tg == 0) s.tg = r.optDouble("bloodFatTg", 0);
                // 其他
                if (s.weight == 0) s.weight = r.optDouble("weight", 0);
                if (s.uric == 0) s.uric = r.optDouble("uricAcid", 0);
                if (s.hgb == 0) s.hgb = r.optDouble("hemoglobin", 0);
                if (s.bone == 0 && r.has("boneDensity")) s.bone = r.optDouble("boneDensity", 0);
                if (s.oxygen == 0) s.oxygen = r.optDouble("bloodOxygen", 0);
                if (s.temp == 0) s.temp = r.optDouble("temperature", 0);
                if (s.sleep == 0) s.sleep = r.optInt("sleepDuration", 0);
                if (s.steps == 0) s.steps = r.optInt("stepCount", 0);
            } catch (Exception ignored) {}
        }

        // 判断各指标等级
        s.bpLevel = judgeBpLevel(s.sys, s.dia);
        s.bsFastingLevel = judgeBsFastingLevel(s.bsFasting);
        s.bsPostLevel = judgeBsPostLevel(s.bsPost);
        s.hrLevel = judgeHrLevel(s.hr);
        s.sleepLevel = judgeSleepLevel(s.sleep);
        s.stepsLevel = judgeStepsLevel(s.steps);

        // 统计异常
        s.abnormalCount = countAbnormal(s);
        s.riskCount = countRisk(s);

        return s;
    }

    // ========== 各项指标判断标准 ==========
    private String judgeBpLevel(int sys, int dia) {
        if (sys <= 0 || dia <= 0) return "";
        if (sys < 90 || dia < 60) return "低血压";
        if (sys < 120 && dia < 80) return "正常";
        if (sys < 130 && dia < 85) return "正常高值";
        if (sys < 140 || dia < 90) return "1级高血压";
        if (sys < 160 || dia < 100) return "2级高血压";
        if (sys >= 180 || dia >= 110) return "3级高血压";
        return "偏高";
    }

    private String judgeBsFastingLevel(double v) {
        if (v <= 0) return "";
        if (v < 3.9) return "偏低";
        if (v <= 6.1) return "正常";
        if (v < 7.0) return "空腹血糖受损";
        if (v < 8.0) return "轻度升高";
        return "明显升高";
    }

    private String judgeBsPostLevel(double v) {
        if (v <= 0) return "";
        if (v < 3.9) return "偏低";
        if (v <= 7.8) return "正常";
        if (v < 11.1) return "糖耐量异常";
        return "糖尿病范围";
    }

    private String judgeHrLevel(int v) {
        if (v <= 0) return "";
        if (v < 50) return "心动过缓";
        if (v <= 60) return "偏慢";
        if (v <= 100) return "正常";
        if (v <= 120) return "偏快";
        return "心动过速";
    }

    private String judgeSleepLevel(int minutes) {
        if (minutes <= 0) return "";
        double hours = minutes / 60.0;
        if (hours < 4) return "严重不足";
        if (hours < 6) return "不足";
        if (hours <= 9) return "正常";
        return "过多";
    }

    private String judgeStepsLevel(int v) {
        if (v <= 0) return "";
        if (v < 3000) return "不足";
        if (v < 6000) return "偏少";
        if (v < 10000) return "正常";
        return "优秀";
    }

    private int countAbnormal(HealthDataSummary s) {
        int count = 0;
        if (isAbnormal(s.bpLevel)) count++;
        if (isAbnormal(s.bsFastingLevel)) count++;
        if (isAbnormal(s.bsPostLevel)) count++;
        if (isAbnormal(s.hrLevel)) count++;
        if (isAbnormal(s.sleepLevel)) count++;
        if (isAbnormal(s.stepsLevel)) count++;
        return count;
    }

    private int countRisk(HealthDataSummary s) {
        int count = 0;
        if (s.bpLevel.contains("高血压") || s.bpLevel.contains("低血压")) count++;
        if (s.bsFastingLevel.contains("受损") || s.bsFastingLevel.contains("升高")) count++;
        if (s.bsPostLevel.contains("异常") || s.bsPostLevel.contains("糖尿病")) count++;
        if (s.hrLevel.contains("心动")) count++;
        return count;
    }

    private boolean isAbnormal(String level) {
        if (level == null || level.isEmpty()) return false;
        return !level.equals("正常") && !level.equals("理想") && !level.equals("优秀");
    }

    // ========== 显示数据 ==========
    private void displayLatestData(JSONArray records, HealthDataSummary summary) {
        // 血压
        if (summary.sys > 0 && summary.dia > 0) {
            if (tvBp != null) tvBp.setText(summary.sys + "/" + summary.dia);
            displayLevel(tvBpLevel, summary.bpLevel);
        } else {
            if (tvBp != null) tvBp.setText("--/--");
            if (tvBpLevel != null) tvBpLevel.setVisibility(View.GONE);
        }

        // 血糖
        if (tvBsFasting != null) {
            tvBsFasting.setText(summary.bsFasting > 0 ?
                    String.format(Locale.CHINA, "%.1f", summary.bsFasting) : "--");
        }
        if (tvBsPost != null) {
            tvBsPost.setText(summary.bsPost > 0 ?
                    String.format(Locale.CHINA, "%.1f", summary.bsPost) : "--");
        }

        // 心率
        if (tvHr != null) {
            tvHr.setText(summary.hr > 0 ? String.valueOf(summary.hr) : "--");
        }

        // 血脂
        if (tvTc != null) {
            tvTc.setText(summary.tc > 0 ?
                    String.format(Locale.CHINA, "总胆固醇\n%.1f", summary.tc) : "总胆固醇\n--");
        }
        if (tvLdl != null) {
            tvLdl.setText(summary.ldl > 0 ?
                    String.format(Locale.CHINA, "低密度\n%.1f", summary.ldl) : "低密度\n--");
        }
        if (tvHdl != null) {
            tvHdl.setText(summary.hdl > 0 ?
                    String.format(Locale.CHINA, "高密度\n%.1f", summary.hdl) : "高密度\n--");
        }
        if (tvTg != null) {
            tvTg.setText(summary.tg > 0 ?
                    String.format(Locale.CHINA, "甘油三酯\n%.1f", summary.tg) : "甘油三酯\n--");
        }

        // 其他指标
        if (tvWeight != null) {
            tvWeight.setText(summary.weight > 0 ?
                    String.format(Locale.CHINA, "%.1f", summary.weight) : "--");
        }
        if (tvUric != null) {
            tvUric.setText(summary.uric > 0 ?
                    String.format(Locale.CHINA, "%.0f", summary.uric) : "--");
        }
        if (tvHgb != null) {
            tvHgb.setText(summary.hgb > 0 ?
                    String.format(Locale.CHINA, "%.0f", summary.hgb) : "--");
        }
        if (tvBone != null) {
            tvBone.setText(summary.bone != 0 ?
                    String.format(Locale.CHINA, "%.1f", summary.bone) : "--");
        }
        if (tvOxygen != null) {
            tvOxygen.setText(summary.oxygen > 0 ?
                    String.format(Locale.CHINA, "%.0f", summary.oxygen) : "--");
        }
        if (tvTemp != null) {
            tvTemp.setText(summary.temp > 0 ?
                    String.format(Locale.CHINA, "%.1f", summary.temp) : "--");
        }

        // 生活方式
        if (tvSleep != null) {
            tvSleep.setText(summary.sleep > 0 ?
                    String.format(Locale.CHINA, "%.1f小时", summary.sleep / 60.0) : "--小时");
        }
        if (tvSteps != null) {
            tvSteps.setText(summary.steps > 0 ? String.valueOf(summary.steps) : "--");
        }
    }

    private void displayLevel(TextView tv, String level) {
        if (tv == null) return;
        if (level != null && !level.isEmpty() && !level.equals("正常")) {
            tv.setText(level);
            tv.setTextColor(getLevelColor(level));
            tv.setVisibility(View.VISIBLE);
        } else {
            tv.setVisibility(View.GONE);
        }
    }

    private int getLevelColor(String level) {
        if (level == null) return Color.GRAY;
        if (level.contains("正常") || level.contains("理想") || level.contains("优秀"))
            return Color.parseColor("#2ECC71");
        if (level.contains("1级") || level.contains("偏低") || level.contains("偏慢") ||
                level.contains("偏快") || level.contains("不足") || level.contains("边缘"))
            return Color.parseColor("#F39C12");
        return Color.parseColor("#E74C3C");
    }
}