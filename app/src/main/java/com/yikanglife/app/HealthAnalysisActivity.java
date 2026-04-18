package com.yikanglife.app;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.ViewFlipper;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.yikanglife.app.util.HttpUtil;
import com.yikanglife.app.util.UserSession;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.Response;

public class HealthAnalysisActivity extends AppCompatActivity {
    private ViewFlipper viewFlipper;
    private TextView tabOverall, tabIndicators;
    // 总体页面
    private TextView tvScore, tvScoreLevel, tvRiskCount;
    private TextView tvDietAdvice, tvExerciseAdvice, tvMedicalAdvice;
    private LinearLayout layoutAbnormalIndicators, cardUrgent, cardDiet, cardExercise, cardMedical;
    private TextView tvUrgent;
    // 指标详情页面
    private RecyclerView recyclerIndicators;
    private IndicatorAdapter indicatorAdapter;
    private List<IndicatorAnalysis> indicatorList = new ArrayList<>();
    // 数据
    private HealthData healthData = new HealthData();
    private List<String> abnormalIndicators = new ArrayList<>();
    private int riskLevel = 0;
    private int abnormalCount = 0;
    private int riskCount = 0;

    // ✅ 新增：保存评分结果供详情页使用
    private HealthScoreUtil.ScoreResult lastResult;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_health_analysis);
        initViews();
        loadData();
    }

    private void initViews() {
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        viewFlipper = findViewById(R.id.view_flipper);
        tabOverall = findViewById(R.id.tab_overall);
        tabIndicators = findViewById(R.id.tab_indicators);
        tvScore = findViewById(R.id.tv_score);
        tvScoreLevel = findViewById(R.id.tv_score_level);
        tvRiskCount = findViewById(R.id.tv_risk_count);
        layoutAbnormalIndicators = findViewById(R.id.layout_abnormal_indicators);
        cardUrgent = findViewById(R.id.card_urgent);
        cardDiet = findViewById(R.id.card_diet);
        cardExercise = findViewById(R.id.card_exercise);
        cardMedical = findViewById(R.id.card_medical);
        tvUrgent = findViewById(R.id.tv_urgent);
        tvDietAdvice = findViewById(R.id.tv_diet_advice);
        tvExerciseAdvice = findViewById(R.id.tv_exercise_advice);
        tvMedicalAdvice = findViewById(R.id.tv_medical_advice);
        recyclerIndicators = findViewById(R.id.recycler_indicators);
        recyclerIndicators.setLayoutManager(new LinearLayoutManager(this));
        indicatorAdapter = new IndicatorAdapter(indicatorList);
        recyclerIndicators.setAdapter(indicatorAdapter);
        // 性能优化
        recyclerIndicators.setHasFixedSize(false);
        recyclerIndicators.setItemViewCacheSize(20);
        recyclerIndicators.setItemAnimator(null);
        tabOverall.setOnClickListener(v -> showPage(0));
        tabIndicators.setOnClickListener(v -> showPage(1));
    }

    private void showPage(int index) {
        if (index == 0) {
            tabOverall.setBackgroundResource(R.drawable.bg_tab_selected);
            tabOverall.setTextColor(Color.WHITE);
            tabIndicators.setBackgroundResource(R.drawable.bg_tab_normal);
            tabIndicators.setTextColor(Color.parseColor("#666666"));
            viewFlipper.setDisplayedChild(0);
        } else {
            tabOverall.setBackgroundResource(R.drawable.bg_tab_normal);
            tabOverall.setTextColor(Color.parseColor("#666666"));
            tabIndicators.setBackgroundResource(R.drawable.bg_tab_selected);
            tabIndicators.setTextColor(Color.WHITE);
            viewFlipper.setDisplayedChild(1);
            indicatorAdapter.notifyDataSetChanged();
        }
    }

    private void loadData() {
        long userId = new UserSession(this).getUserId();
        HttpUtil.get("/health/list?userId=" + userId, new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> tvRiskCount.setText("加载失败，请检查网络"));
            }
            @Override
            public void onResponse(Call call, Response response) throws IOException {
                String body = response.body().string();
                runOnUiThread(() -> {
                    try {
                        JSONObject obj = new JSONObject(body);
                        JSONArray arr = obj.optJSONArray("data");
                        analyzeData(arr);
                        updateUI();
                    } catch (Exception e) {
                        tvRiskCount.setText("数据解析失败");
                    }
                });
            }
        });
    }

    private void analyzeData(JSONArray records) {
        if (records == null) return;
        healthData = new HealthData();
        for (int i = 0; i < records.length(); i++) {
            JSONObject r = records.optJSONObject(i);
            if (r == null) continue;
            int sys = r.optInt("systolicPressure", 0);
            int dia = r.optInt("diastolicPressure", 0);
            if (sys > 0 && healthData.sys == 0) healthData.sys = sys;
            if (dia > 0 && healthData.dia == 0) healthData.dia = dia;
            double bsFasting = r.optDouble("bloodSugarFasting", 0);
            double bsPost = r.optDouble("bloodSugarPost", 0);
            if (bsFasting > 0 && healthData.bsFasting == 0) healthData.bsFasting = bsFasting;
            if (bsPost > 0 && healthData.bsPost == 0) healthData.bsPost = bsPost;
            int hr = r.optInt("heartRate", 0);
            if (hr > 0 && healthData.hr == 0) healthData.hr = hr;
            double tc = r.optDouble("bloodFatTc", 0);
            double ldl = r.optDouble("bloodFatLdl", 0);
            double hdl = r.optDouble("bloodFatHdl", 0);
            double tg = r.optDouble("bloodFatTg", 0);
            if (tc > 0 && healthData.tc == 0) healthData.tc = tc;
            if (ldl > 0 && healthData.ldl == 0) healthData.ldl = ldl;
            if (hdl > 0 && healthData.hdl == 0) healthData.hdl = hdl;
            if (tg > 0 && healthData.tg == 0) healthData.tg = tg;
            double weight = r.optDouble("weight", 0);
            if (weight > 0 && healthData.weight == 0) healthData.weight = weight;
            double uric = r.optDouble("uricAcid", 0);
            if (uric > 0 && healthData.uric == 0) healthData.uric = uric;
            double hgb = r.optDouble("hemoglobin", 0);
            if (hgb > 0 && healthData.hgb == 0) healthData.hgb = hgb;
            if (r.has("boneDensity")) {
                double bone = r.optDouble("boneDensity", 0);
                if (healthData.bone == 0) healthData.bone = bone;
            }
            double oxygen = r.optDouble("bloodOxygen", 0);
            if (oxygen > 0 && healthData.oxygen == 0) healthData.oxygen = oxygen;
            double temp = r.optDouble("temperature", 0);
            if (temp > 0 && healthData.temp == 0) healthData.temp = temp;
            int sleep = r.optInt("sleepDuration", 0);
            if (sleep > 0 && healthData.sleep == 0) healthData.sleep = sleep;
            int steps = r.optInt("stepCount", 0);
            if (steps > 0 && healthData.steps == 0) healthData.steps = steps;
        }
        indicatorList.clear();
        abnormalIndicators.clear();
        abnormalCount = 0;
        riskCount = 0;
        riskLevel = 0;
        if (healthData.sys > 0 || healthData.dia > 0) {
            IndicatorAnalysis bp = analyzeBloodPressure();
            indicatorList.add(bp);
            if (!bp.isNormal) {
                abnormalIndicators.add("血压" + bp.status);
                abnormalCount++;
                riskLevel = Math.max(riskLevel, bp.riskLevel);
                if (bp.riskLevel >= 2) riskCount++;
            }
        }
        if (healthData.bsFasting > 0 || healthData.bsPost > 0) {
            IndicatorAnalysis bs = analyzeBloodSugar();
            indicatorList.add(bs);
            if (!bs.isNormal) {
                // ✅ 修复：糖尿病直接显示，不加"血糖"前缀；其他加"血糖"前缀
                if (bs.status.contains("糖尿病") || bs.status.contains("过高")) {
                    abnormalIndicators.add("血糖过高");
                } else {
                    abnormalIndicators.add("血糖" + bs.status);
                }
            }
        }
        if (healthData.tc > 0 || healthData.ldl > 0 || healthData.hdl > 0 || healthData.tg > 0) {
            IndicatorAnalysis fat = analyzeBloodFat();
            indicatorList.add(fat);
            if (!fat.isNormal) {
                abnormalIndicators.add("血脂" + fat.status);
                abnormalCount++;
                riskLevel = Math.max(riskLevel, fat.riskLevel);
                if (fat.riskLevel >= 2) riskCount++;
            }
        }
        if (healthData.hr > 0) {
            IndicatorAnalysis hr = analyzeHeartRate();
            indicatorList.add(hr);
            if (!hr.isNormal) {
                abnormalIndicators.add("心率" + hr.status);
                abnormalCount++;
                riskLevel = Math.max(riskLevel, hr.riskLevel);
                if (hr.riskLevel >= 2) riskCount++;
            }
        }
        if (healthData.weight > 0) {
            IndicatorAnalysis wt = analyzeWeight();
            indicatorList.add(wt);
            if (!wt.isNormal) {
                abnormalIndicators.add("体重" + wt.status);
                abnormalCount++;
                riskLevel = Math.max(riskLevel, wt.riskLevel);
            }
        }
        if (healthData.uric > 0) {
            IndicatorAnalysis ua = analyzeUricAcid();
            indicatorList.add(ua);
            if (!ua.isNormal) {
                abnormalIndicators.add("尿酸" + ua.status);
                abnormalCount++;
                riskLevel = Math.max(riskLevel, ua.riskLevel);
                if (ua.riskLevel >= 2) riskCount++;
            }
        }
        if (healthData.hgb > 0) {
            IndicatorAnalysis hgb = analyzeHemoglobin();
            indicatorList.add(hgb);
            if (!hgb.isNormal) {
                abnormalIndicators.add("血红蛋白" + hgb.status);
                abnormalCount++;
                riskLevel = Math.max(riskLevel, hgb.riskLevel);
                if (hgb.riskLevel >= 2) riskCount++;
            }
        }
        if (healthData.bone != 0) {
            IndicatorAnalysis bone = analyzeBone();
            indicatorList.add(bone);
            if (!bone.isNormal) {
                abnormalIndicators.add("骨密度" + bone.status);
                abnormalCount++;
                riskLevel = Math.max(riskLevel, bone.riskLevel);
                if (bone.riskLevel >= 2) riskCount++;
            }
        }
        if (healthData.oxygen > 0) {
            IndicatorAnalysis o2 = analyzeOxygen();
            indicatorList.add(o2);
            if (!o2.isNormal) {
                abnormalIndicators.add("血氧" + o2.status);
                abnormalCount++;
                riskLevel = Math.max(riskLevel, o2.riskLevel);
                if (o2.riskLevel >= 2) riskCount++;
            }
        }
        if (healthData.temp > 0) {
            IndicatorAnalysis temp = analyzeTemperature();
            indicatorList.add(temp);
            if (!temp.isNormal) {
                abnormalIndicators.add("体温" + temp.status);
                abnormalCount++;
                riskLevel = Math.max(riskLevel, temp.riskLevel);
                if (temp.riskLevel >= 2) riskCount++;
            }
        }
        if (healthData.sleep > 0) {
            IndicatorAnalysis sleep = analyzeSleep();
            indicatorList.add(sleep);
            if (!sleep.isNormal) {
                abnormalIndicators.add("睡眠" + sleep.status);
                abnormalCount++;
            }
        }
        if (healthData.steps > 0) {
            IndicatorAnalysis steps = analyzeSteps();
            indicatorList.add(steps);
            if (!steps.isNormal) {
                abnormalIndicators.add("步数" + steps.status);
                abnormalCount++;
            }
        }
    }

    // ========== 12个指标分析方法 ==========
    private IndicatorAnalysis analyzeBloodPressure() {
        IndicatorAnalysis a = new IndicatorAnalysis();
        a.name = "血压";
        a.value = healthData.sys + "/" + healthData.dia;
        a.unit = "mmHg";
        if (healthData.sys < 90 || healthData.dia < 60) {
            a.status = "偏低";
            a.isNormal = false;
            a.riskLevel = 2;
            a.cause = "血容量不足、心脏功能减退、药物影响、营养不良";
            a.risk = "头晕、乏力、晕厥，严重时休克、跌倒骨折";
            a.diet = "• 适当增加盐分摄入\n• 多喝水，每日2000ml以上\n• 少量多餐，避免餐后低血压";
            a.exercise = "• 避免剧烈运动和突然起立\n• 起床时先坐起30秒再站立\n• 可进行轻度散步，避免久站";
            a.medical = "• 如反复出现头晕，建议心内科就诊\n• 检查心电图、心脏超声";
        } else if (healthData.sys >= 140 || healthData.dia >= 90) {
            boolean highRisk = healthData.sys >= 160 || healthData.dia >= 100;
            a.status = highRisk ? "高危" : "偏高";
            a.isNormal = false;
            a.riskLevel = highRisk ? 3 : 2;
            a.cause = "高盐饮食、肥胖、缺乏运动、精神紧张、遗传因素";
            a.risk = "脑卒中、心肌梗死、肾功能衰竭、眼底病变";
            a.diet = "• 严格限盐，每日<5克\n• 多吃蔬菜水果，补充钾钙\n• 少吃腌制、加工食品";
            a.exercise = "• 每天快走30分钟，每周5次\n• 避免憋气用力动作\n• 太极拳、八段锦等柔和运动";
            a.medical = "• 建议2周内专科就诊\n• 可能需要降压药物治疗\n• 每月监测血压变化";
        } else {
            a.status = "正常";
            a.isNormal = true;
            a.riskLevel = 0;
            a.cause = "-";
            a.risk = "心血管风险较低";
            a.diet = "• 保持当前饮食习惯\n• 继续低盐饮食";
            a.exercise = "• 保持规律运动\n• 每周至少150分钟";
            a.medical = "• 每年体检监测";
        }
        return a;
    }

    private IndicatorAnalysis analyzeBloodSugar() {
        IndicatorAnalysis a = new IndicatorAnalysis();
        a.name = "血糖";
        String fastingStr = healthData.bsFasting > 0 ? String.format("%.1f", healthData.bsFasting) : "--";
        String postStr = healthData.bsPost > 0 ? String.format("%.1f", healthData.bsPost) : "--";
        a.value = "空腹" + fastingStr + " 餐后" + postStr;
        a.unit = "mmol/L";
        boolean diabetes = healthData.bsFasting >= 7.0 || healthData.bsPost >= 11.1;
        boolean preDiabetes = (healthData.bsFasting >= 6.1 && healthData.bsFasting < 7.0) || (healthData.bsPost >= 7.8 && healthData.bsPost < 11.1);
        if (diabetes) {
            a.status = "糖尿病";
            a.isNormal = false;
            a.riskLevel = 3;
            a.cause = "胰岛素分泌不足、胰岛素抵抗、遗传、肥胖、缺乏运动";
            a.risk = "视网膜病变、糖尿病肾病、神经病变、心脑血管病";
            a.diet = "• 严格控制总热量，定时定量\n• 低GI食物：燕麦、糙米、豆类\n• 每餐搭配蔬菜先吃\n• 严格限制甜食、含糖饮料";
            a.exercise = "• 餐后1小时运动30分钟\n• 快走、游泳、骑车等有氧运动\n• 每周至少150分钟";
            a.medical = "• 尽快内分泌科就诊\n• 可能需要降糖药物或胰岛素\n• 每3个月查糖化血红蛋白";
        } else if (preDiabetes) {
            a.status = "前期";
            a.isNormal = false;
            a.riskLevel = 2;
            a.cause = "糖代谢受损、胰岛素抵抗、肥胖、久坐";
            a.risk = "每年5-10%进展为糖尿病，心血管风险已增加";
            a.diet = "• 控制精制碳水，改吃粗粮\n• 每餐蔬菜占一半\n• 控制体重，减重5-10%可逆转";
            a.exercise = "• 每周至少150分钟中等强度运动\n• 增加日常活动量，减少久坐";
            a.medical = "• 每6个月复查血糖\n• 积极生活方式干预可逆转";
        } else {
            a.status = "正常";
            a.isNormal = true;
            a.riskLevel = 0;
            a.cause = "-";
            a.risk = "糖代谢正常";
            a.diet = "• 保持均衡饮食\n• 控制精制糖摄入";
            a.exercise = "• 保持规律运动";
            a.medical = "• 每年体检筛查";
        }
        return a;
    }

    private IndicatorAnalysis analyzeBloodFat() {
        IndicatorAnalysis a = new IndicatorAnalysis();
        a.name = "血脂";
        a.value = String.format("TC%.1f LDL%.1f HDL%.1f TG%.1f", healthData.tc, healthData.ldl, healthData.hdl, healthData.tg);
        a.unit = "mmol/L";
        boolean highLdl = healthData.ldl > 3.4;
        boolean lowHdl = healthData.hdl < 1.0 && healthData.hdl > 0;
        boolean highTg = healthData.tg > 2.3;
        if (highLdl || lowHdl || highTg) {
            a.status = "异常";
            a.isNormal = false;
            a.riskLevel = healthData.ldl > 4.1 ? 3 : 2;
            a.cause = "高脂饮食、肥胖、缺乏运动、遗传、糖尿病、甲减";
            a.risk = "动脉粥样硬化、冠心病、脑梗死、急性胰腺炎";
            a.diet = "• 严格限制动物脂肪、内脏\n• 用植物油代替猪油、黄油\n• 多吃深海鱼、坚果\n• 每天膳食纤维25-30克";
            a.exercise = "• 每周至少150分钟中等强度运动\n• 快走、游泳、骑车\n• 运动可降低LDL、升高HDL";
            a.medical = "• 心血管风险评估\n• LDL-C>4.1或高危者需他汀治疗\n• 每3-6个月复查血脂";
        } else {
            a.status = "正常";
            a.isNormal = true;
            a.riskLevel = 0;
            a.cause = "-";
            a.risk = "血脂控制良好";
            a.diet = "• 继续保持\n• 适量优质脂肪";
            a.exercise = "• 保持规律运动";
            a.medical = "• 每年复查";
        }
        return a;
    }

    private IndicatorAnalysis analyzeHeartRate() {
        IndicatorAnalysis a = new IndicatorAnalysis();
        a.name = "心率";
        a.value = String.valueOf(healthData.hr);
        a.unit = "次/分";
        if (healthData.hr < 50) {
            a.status = "过缓";
            a.isNormal = false;
            a.riskLevel = 2;
            a.cause = "运动员心脏、窦房结功能减退、药物、甲减";
            a.risk = "头晕、乏力、晕厥，严重时心脏停搏";
            a.diet = "• 避免浓茶咖啡\n• 适量补充镁";
            a.exercise = "• 避免剧烈运动\n• 监测运动时心率";
            a.medical = "• 查心电图、24小时动态心电图\n• 排除药物影响";
        } else if (healthData.hr > 100) {
            a.status = "过快";
            a.isNormal = false;
            a.riskLevel = 2;
            a.cause = "贫血、甲亢、心衰、发热、焦虑、咖啡因";
            a.risk = "心肌耗氧增加，长期可致心肌病";
            a.diet = "• 避免咖啡、浓茶、酒精\n• 补充铁（如贫血）";
            a.exercise = "• 先查明原因\n• 控制后再运动";
            a.medical = "• 查甲状腺功能、血常规\n• 心电图、心脏超声";
        } else {
            a.status = "正常";
            a.isNormal = true;
            a.riskLevel = 0;
            a.cause = "-";
            a.risk = "心率正常";
            a.diet = "• 正常饮食";
            a.exercise = "• 保持运动";
            a.medical = "• 常规监测";
        }
        return a;
    }

    private IndicatorAnalysis analyzeWeight() {
        IndicatorAnalysis a = new IndicatorAnalysis();
        a.name = "体重";
        a.value = String.format("%.1f", healthData.weight);
        a.unit = "kg";
        if (healthData.weight < 50) {
            a.status = "偏轻";
            a.isNormal = false;
            a.riskLevel = 1;
            a.cause = "营养摄入不足、消化吸收不良、慢性消耗性疾病";
            a.risk = "营养不良、免疫力下降、骨质疏松风险增加";
            a.diet = "• 增加优质蛋白质摄入\n• 适量增加碳水化合物\n• 少食多餐，增加坚果类零食";
            a.exercise = "• 适度力量训练增加肌肉\n• 避免过度有氧运动";
            a.medical = "• 排查消化吸收问题\n• 营养科咨询";
        } else if (healthData.weight > 85) {
            a.status = "偏重";
            a.isNormal = false;
            a.riskLevel = 1;
            a.cause = "能量摄入过多、缺乏运动、代谢减慢";
            a.risk = "高血压、糖尿病、关节负担加重";
            a.diet = "• 控制总热量摄入\n• 减少高脂高糖食物\n• 增加蔬菜比例";
            a.exercise = "• 每周150分钟中等强度运动\n• 快走、游泳等有氧运动";
            a.medical = "• 监测血压血糖\n• 必要时减重指导";
        } else {
            a.status = "正常";
            a.isNormal = true;
            a.riskLevel = 0;
            a.cause = "-";
            a.risk = "体重在正常范围";
            a.diet = "• 保持均衡饮食";
            a.exercise = "• 保持规律运动";
            a.medical = "• 定期监测";
        }
        return a;
    }

    private IndicatorAnalysis analyzeUricAcid() {
        IndicatorAnalysis a = new IndicatorAnalysis();
        a.name = "尿酸";
        a.value = String.format("%.0f", healthData.uric);
        a.unit = "μmol/L";
        if (healthData.uric > 420) {
            a.status = "偏高";
            a.isNormal = false;
            a.riskLevel = healthData.uric > 540 ? 3 : 2;
            a.cause = "高嘌呤饮食、饮酒、肥胖、肾功能减退、遗传";
            a.risk = "痛风性关节炎、尿酸肾结石、慢性肾病";
            a.diet = "• 严格戒酒，尤其是啤酒\n• 禁食动物内脏、海鲜、浓肉汤\n• 少吃红肉，多吃蔬菜\n• 多喝水，每日2500ml以上";
            a.exercise = "• 控制体重，避免剧烈运动\n• 急性期休息，缓解期适度运动";
            a.medical = "• 如>540或已痛风，需降尿酸药\n• 每3个月复查尿酸";
        } else {
            a.status = "正常";
            a.isNormal = true;
            a.riskLevel = 0;
            a.cause = "-";
            a.risk = "尿酸代谢正常";
            a.diet = "• 保持均衡\n• 适量饮水";
            a.exercise = "• 正常运动";
            a.medical = "• 年度检查";
        }
        return a;
    }

    private IndicatorAnalysis analyzeHemoglobin() {
        IndicatorAnalysis a = new IndicatorAnalysis();
        a.name = "血红蛋白";
        a.value = String.format("%.0f", healthData.hgb);
        a.unit = "g/L";
        if (healthData.hgb < 110) {
            a.status = "贫血";
            a.isNormal = false;
            a.riskLevel = 2;
            a.cause = "缺铁、维生素B12/叶酸缺乏、慢性失血、肿瘤、肾病";
            a.risk = "乏力、头晕、心悸、免疫力下降、心脏负荷增加";
            a.diet = "• 多吃红肉、动物肝脏、血制品\n• 搭配维生素C促进铁吸收\n• 深绿色蔬菜补叶酸";
            a.exercise = "• 贫血期间避免剧烈运动\n• 轻度活动如散步";
            a.medical = "• 查明贫血原因\n• 铁蛋白、维生素B12检查\n• 必要时胃肠镜排除肿瘤";
        } else {
            a.status = "正常";
            a.isNormal = true;
            a.riskLevel = 0;
            a.cause = "-";
            a.risk = "血液携氧能力正常";
            a.diet = "• 保持均衡";
            a.exercise = "• 正常运动";
            a.medical = "• 年度检查";
        }
        return a;
    }

    private IndicatorAnalysis analyzeBone() {
        IndicatorAnalysis a = new IndicatorAnalysis();
        a.name = "骨密度";
        a.value = String.format("T值 %.1f", healthData.bone);
        a.unit = "T值";
        if (healthData.bone <= -2.5) {
            a.status = "疏松";
            a.isNormal = false;
            a.riskLevel = 3;
            a.cause = "雌激素下降、钙摄入不足、维生素D缺乏、缺乏运动";
            a.risk = "骨折风险显著增加，髋部骨折可致命";
            a.diet = "• 每日钙1000-1200mg（牛奶、豆制品）\n• 维生素D 800-1000IU\n• 蛋白质充足但不过量";
            a.exercise = "• 负重运动：快走、慢跑\n• 抗阻运动：弹力带、哑铃\n• 平衡训练防跌倒";
            a.medical = "• 必须抗骨质疏松治疗\n• 双膦酸盐或地舒单抗\n• 每年骨密度复查";
        } else if (healthData.bone <= -1.0) {
            a.status = "减少";
            a.isNormal = false;
            a.riskLevel = 2;
            a.cause = "年龄增长、钙摄入不足、运动减少";
            a.risk = "骨折风险增加";
            a.diet = "• 增加钙和维生素D\n• 均衡营养";
            a.exercise = "• 增加负重运动";
            a.medical = "• 生活方式干预\n• 必要时药物\n• 定期复查";
        } else {
            a.status = "正常";
            a.isNormal = true;
            a.riskLevel = 0;
            a.cause = "-";
            a.risk = "骨量正常";
            a.diet = "• 保持钙摄入";
            a.exercise = "• 保持运动";
            a.medical = "• 定期筛查";
        }
        return a;
    }

    private IndicatorAnalysis analyzeOxygen() {
        IndicatorAnalysis a = new IndicatorAnalysis();
        a.name = "血氧";
        a.value = String.format("%.0f", healthData.oxygen);
        a.unit = "%";
        if (healthData.oxygen < 90) {
            a.status = "危险";
            a.isNormal = false;
            a.riskLevel = 3;
            a.cause = "肺炎、心衰、慢阻肺、肺栓塞、睡眠呼吸暂停";
            a.risk = "器官缺氧损伤，危及生命";
            a.diet = "• 保证营养，易消化";
            a.exercise = "• 绝对休息，吸氧";
            a.medical = "• 立即就医\n• 查找低氧原因\n• 可能需要住院治疗";
        } else if (healthData.oxygen < 95) {
            a.status = "偏低";
            a.isNormal = false;
            a.riskLevel = 2;
            a.cause = "轻度肺部疾病、睡眠呼吸暂停";
            a.risk = "长期缺氧影响器官功能";
            a.diet = "• 清淡饮食";
            a.exercise = "• 适度活动\n• 避免剧烈运动";
            a.medical = "• 呼吸科就诊\n• 睡眠监测";
        } else {
            a.status = "正常";
            a.isNormal = true;
            a.riskLevel = 0;
            a.cause = "-";
            a.risk = "氧合良好";
            a.diet = "• 正常";
            a.exercise = "• 正常";
            a.medical = "• 监测";
        }
        return a;
    }

    private IndicatorAnalysis analyzeTemperature() {
        IndicatorAnalysis a = new IndicatorAnalysis();
        a.name = "体温";
        a.value = String.format("%.1f", healthData.temp);
        a.unit = "℃";
        if (healthData.temp > 37.5) {
            a.status = "发热";
            a.isNormal = false;
            a.riskLevel = healthData.temp > 39 ? 3 : 2;
            a.cause = "感染、炎症、肿瘤、药物热";
            a.risk = "高热惊厥、脱水、器官损伤";
            a.diet = "• 多饮水，补充电解质\n• 清淡易消化\n• 适量蛋白质";
            a.exercise = "• 休息，暂停运动";
            a.medical = "• 查明发热原因\n• >38.5℃可用退热药\n• >39℃或持续3天就医";
        } else if (healthData.temp < 36.0) {
            a.status = "低体温";
            a.isNormal = false;
            a.riskLevel = 2;
            a.cause = "环境温度低、甲减、营养不良";
            a.risk = "心律失常、意识障碍";
            a.diet = "• 温热饮食\n• 增加热量";
            a.exercise = "• 保暖\n• 适度活动产热";
            a.medical = "• 保暖复温\n• 排查甲减";
        } else {
            a.status = "正常";
            a.isNormal = true;
            a.riskLevel = 0;
            a.cause = "-";
            a.risk = "体温正常";
            a.diet = "• 正常";
            a.exercise = "• 正常";
            a.medical = "• 监测";
        }
        return a;
    }

    private IndicatorAnalysis analyzeSleep() {
        IndicatorAnalysis a = new IndicatorAnalysis();
        double hours = healthData.sleep / 60.0;
        a.name = "睡眠";
        a.value = String.format("%.1f", hours);
        a.unit = "小时";
        if (hours < 6) {
            a.status = "不足";
            a.isNormal = false;
            a.riskLevel = 1;
            a.cause = "失眠、睡眠呼吸暂停、焦虑、夜间尿频";
            a.risk = "免疫力下降、记忆力减退、心血管风险↑";
            a.diet = "• 晚餐不过饱\n• 睡前2小时不进食\n• 避免咖啡、茶";
            a.exercise = "• 白天适度运动\n• 睡前放松，避免剧烈运动";
            a.medical = "• 睡眠呼吸暂停筛查\n• 必要时睡眠科就诊";
        } else if (hours > 9) {
            a.status = "过多";
            a.isNormal = false;
            a.riskLevel = 1;
            a.cause = "睡眠质量差、抑郁、甲减、睡眠呼吸暂停";
            a.risk = "认知功能下降、心血管风险";
            a.diet = "• 规律进餐时间";
            a.exercise = "• 增加日间活动\n• 减少白天小睡";
            a.medical = "• 评估睡眠质量\n• 排查甲减、抑郁";
        } else {
            a.status = "正常";
            a.isNormal = true;
            a.riskLevel = 0;
            a.cause = "-";
            a.risk = "睡眠充足";
            a.diet = "• 保持规律";
            a.exercise = "• 保持运动";
            a.medical = "• 维持";
        }
        return a;
    }

    private IndicatorAnalysis analyzeSteps() {
        IndicatorAnalysis a = new IndicatorAnalysis();
        a.name = "步数";
        a.value = String.valueOf(healthData.steps);
        a.unit = "步";
        if (healthData.steps < 3000) {
            a.status = "不足";
            a.isNormal = false;
            a.riskLevel = 1;
            a.cause = "久坐、活动量不足";
            a.risk = "心血管疾病风险增加、代谢减慢";
            a.diet = "• 控制总热量\n• 避免高糖高脂";
            a.exercise = "• 每天增加步行量\n• 从5000步开始逐步增加";
            a.medical = "• 制定运动计划\n• 必要时康复指导";
        } else if (healthData.steps < 6000) {
            a.status = "偏少";
            a.isNormal = false;
            a.riskLevel = 0;
            a.cause = "活动量略低";
            a.risk = "建议增加活动量";
            a.diet = "• 保持均衡";
            a.exercise = "• 争取达到8000步以上";
            a.medical = "• 继续监测";
        } else {
            a.status = "正常";
            a.isNormal = true;
            a.riskLevel = 0;
            a.cause = "-";
            a.risk = "活动量充足";
            a.diet = "• 保持均衡";
            a.exercise = "• 继续保持";
            a.medical = "• 维持现状";
        }
        return a;
    }

    // ✅ 修复：正确的 calculateScore 方法，只定义一次
    private int calculateScore() {
        HealthScoreUtil.HealthData d = new HealthScoreUtil.HealthData();
        d.sys = healthData.sys;
        d.dia = healthData.dia;
        d.bsFasting = healthData.bsFasting;
        d.bsPost = healthData.bsPost;
        d.hr = healthData.hr;
        d.tc = healthData.tc;
        d.ldl = healthData.ldl;
        d.hdl = healthData.hdl;
        d.tg = healthData.tg;
        d.weight = healthData.weight;
        d.uric = healthData.uric;
        d.hgb = healthData.hgb;
        d.bone = healthData.bone;
        d.oxygen = healthData.oxygen;
        d.temp = healthData.temp;
        d.sleep = healthData.sleep;
        d.steps = healthData.steps;

        lastResult = HealthScoreUtil.calculate(d);
        this.abnormalCount = lastResult.abnormalCount;
        this.riskCount = lastResult.riskCount;
        this.riskLevel = lastResult.riskLevel;
        return lastResult.score;
    }

    // ✅ 修复：正确的 updateUI 方法
    private void updateUI() {
        int score = calculateScore();
        tvScore.setText(String.valueOf(score));
        tvScoreLevel.setText(HealthScoreUtil.getScoreLevel(score));

        if (abnormalIndicators.isEmpty()) {
            tvRiskCount.setText("✓ 未发现明显异常");
            layoutAbnormalIndicators.setVisibility(View.GONE);
        } else {
            tvRiskCount.setText("发现 " + abnormalIndicators.size() + " 项异常，" + riskCount + " 项风险");
            layoutAbnormalIndicators.setVisibility(View.VISIBLE);
            layoutAbnormalIndicators.removeAllViews();
            android.widget.GridLayout grid = new android.widget.GridLayout(this);
            grid.setColumnCount(2);
            grid.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                    ));

            for (int i = 0; i < abnormalIndicators.size(); i++) {

                TextView badge = (TextView) LayoutInflater.from(this)
                        .inflate(R.layout.item_abnormal_badge, grid, false);
                badge.setText(abnormalIndicators.get(i));

                GridLayout.LayoutParams params = new GridLayout.LayoutParams();
                params.width = 0;
                params.height = GridLayout.LayoutParams.WRAP_CONTENT;
                params.columnSpec = GridLayout.spec(i % 2, 1f);
                params.setMargins(8, 8, 8, 8);
                badge.setLayoutParams(params);

                grid.addView(badge);
            }
             layoutAbnormalIndicators.addView(grid);
        }


        // ✅ 评分详情按钮点击
        findViewById(R.id.btn_score_detail).setOnClickListener(v -> {
            if (lastResult != null) {
                Intent it = new Intent(this, ScoreDetailActivity.class);
                it.putExtra("score", lastResult.score);
                it.putExtra("details", (java.io.Serializable) lastResult.details);
                startActivity(it);
            }
        });

        if (riskLevel >= 3) {
            cardUrgent.setVisibility(View.VISIBLE);
            tvUrgent.setText("您的健康风险较高，建议尽快就医");
        } else {
            cardUrgent.setVisibility(View.GONE);
        }

        generateOverallAdvice();
        indicatorAdapter.notifyDataSetChanged();
    }

    // ✅ 修复：正确的 generateOverallAdvice 方法
    private void generateOverallAdvice() {
        StringBuilder diet = new StringBuilder();
        StringBuilder exercise = new StringBuilder();
        StringBuilder medical = new StringBuilder();

        // 收集异常指标（按风险级别排序）
        List<IndicatorAnalysis> abnormals = new ArrayList<>();
        for (IndicatorAnalysis a : indicatorList) {
            if (!a.isNormal) abnormals.add(a);
        }
        abnormals.sort((a, b) -> b.riskLevel - a.riskLevel);

        if (indicatorList.isEmpty()) {
            tvDietAdvice.setText("📝 请先录入健康指标\n系统将为您生成专属建议。");
            tvExerciseAdvice.setText("🏃 建议每天步行30分钟\n保持基础运动量。");
            tvMedicalAdvice.setText("🏥 建议每年体检一次\n关注血压、血糖变化。");
            return;
        }

        if (abnormals.isEmpty()) {
            // 全部正常 - 保持建议
            diet.append("✓ 饮食均衡\n保持多样化，每天12种以上食物，少盐少油。");
            exercise.append("✓ 适度运动\n每周150分钟中等强度运动，如快走、太极。");
            medical.append("✓ 定期体检\n每年1次全面体检，继续保持健康生活方式。");
        } else {
            // 有异常：按风险类型归类，给出概括性建议
            boolean hasCardio = false, hasMetabolic = false, hasBone = false, hasOther = false;
            int highRisk = 0;
            for (IndicatorAnalysis a : abnormals) {
                if (a.riskLevel >= 3) highRisk++;
                if ("血压".equals(a.name) || "心率".equals(a.name) || "血氧".equals(a.name)) {
                    hasCardio = true;
                } else if ("血糖".equals(a.name) || "血脂".equals(a.name) || "尿酸".equals(a.name) || "体重".equals(a.name)) {
                    hasMetabolic = true;
                } else if ("骨密度".equals(a.name)) {
                    hasBone = true;
                } else {
                    hasOther = true;
                }
            }

            // 饮食建议（概括）
            diet.append("【重点方向】\n");
            if (hasCardio) {
                diet.append("• 限盐控油：每日盐<5g，减少腌制食品\n");
                diet.append("• 补钾护心：多吃香蕉、菠菜、土豆\n");
            }
            if (hasMetabolic) {
                diet.append("• 控糖减脂：减少精制碳水，增加粗粮\n");
                diet.append("• 优质蛋白：选择鱼、豆制品，少肥肉\n");
            }
            if (hasBone) {
                diet.append("• 补钙维D：每天500ml牛奶，适量晒太阳\n");
            }
            if (!hasCardio && !hasMetabolic && !hasBone) {
                diet.append("• 均衡饮食：荤素搭配，少食多餐\n");
            }
            diet.append("• 足量饮水：每天1500-1700ml");

            // 运动建议（概括）
            exercise.append("【运动原则】\n");
            if (highRisk > 0) {
                exercise.append("• 先评估再运动：建议先就医，经医生评估后制定运动方案\n");
                exercise.append("• 低强度起步：从散步、太极开始，避免剧烈运动\n");
            } else {
                exercise.append("• 规律运动：每天30分钟快走，每周5次\n");
                exercise.append("• 量力而行：微微出汗即可，避免过度疲劳\n");
            }
            if (hasBone) {
                exercise.append("• 防跌倒：进行平衡训练，避免高风险动作\n");
            }
            exercise.append("• 监测反应：运动前后测血压、心率");

            // 就医建议（概括）
            medical.append("【就医安排】\n");
            if (highRisk >= 2) {
                medical.append("⚠ 高危预警：建议2周内专科就诊，多项指标需综合调理\n");
                medical.append("• 携带近期所有检查报告\n");
                medical.append("• 可能需要调整用药方案\n");
            } else if (highRisk == 1 || riskLevel >= 2) {
                medical.append("• 建议1个月内专科就诊\n");
                medical.append("• 生活方式干预+定期监测\n");
            } else {
                medical.append("• 改善生活方式，3个月复查\n");
                medical.append("• 如指标持续异常，及时就医\n");
            }
            medical.append("• 紧急信号：胸痛、呼吸困难、晕厥立即就医");
        }

        tvDietAdvice.setText(diet.toString().trim());
        tvExerciseAdvice.setText(exercise.toString().trim());
        tvMedicalAdvice.setText(medical.toString().trim());
    }

    // ========== 数据类 ==========
    static class HealthData {
        int sys, dia, hr, sleep, steps;
        double bsFasting, bsPost, tc, ldl, hdl, tg;
        double weight, uric, hgb, bone, oxygen, temp;
    }

    static class IndicatorAnalysis {
        String name;
        String value;
        String unit;
        String status;
        boolean isNormal;
        int riskLevel;
        String cause;
        String risk;
        String diet;
        String exercise;
        String medical;
    }

    // ========== Adapter ==========
    class IndicatorAdapter extends RecyclerView.Adapter<IndicatorAdapter.VH> {
        private List<IndicatorAnalysis> data;
        private Set<Integer> expandedPositions = new HashSet<>();

        IndicatorAdapter(List<IndicatorAnalysis> data) {
            this.data = data;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_indicator_card, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            IndicatorAnalysis item = data.get(position);
            holder.tvName.setText(item.name);
            holder.tvValue.setText(item.value + " " + item.unit);
            holder.tvStatus.setText(item.status);

            // 状态背景色
            if (item.isNormal) {
                holder.tvStatus.setBackgroundResource(R.drawable.bg_status_normal);
            } else if (item.riskLevel >= 3) {
                holder.tvStatus.setBackgroundResource(R.drawable.bg_status_red);
            } else if (item.riskLevel == 2) {
                holder.tvStatus.setBackgroundResource(R.drawable.bg_status_orange);
            } else {
                holder.tvStatus.setBackgroundResource(R.drawable.bg_status_warning);
            }
            holder.tvStatus.setTextColor(Color.WHITE);
            holder.tvStatus.setPadding(dp(20), dp(10), dp(20), dp(10));

            // 详细内容
            holder.tvCause.setText(safe(item.cause));
            holder.tvRisk.setText(safe(item.risk));
            holder.tvDiet.setText(safe(item.diet));
            holder.tvExercise.setText(safe(item.exercise));
            holder.tvMedical.setText(safe(item.medical));

            // 展开/收起状态
            boolean isExpanded = expandedPositions.contains(position);
            holder.layoutDetails.setVisibility(isExpanded ? View.VISIBLE : View.GONE);
            holder.btnExpand.setText(isExpanded ? "点击收起 ▲" : "点击查看详细建议 ▼");

            // 展开按钮点击
            holder.btnExpand.setOnClickListener(v -> {
                int pos = holder.getAdapterPosition();
                if (pos == RecyclerView.NO_POSITION) return;
                if (expandedPositions.contains(pos)) {
                    expandedPositions.remove(pos);
                    notifyItemChanged(pos);
                    scrollToItemTop(pos);
                } else {
                    expandedPositions.add(pos);
                    notifyItemChanged(pos);
                }
            });

            // 收起按钮点击
            holder.btnCollapse.setOnClickListener(v -> {
                int pos = holder.getAdapterPosition();
                if (pos == RecyclerView.NO_POSITION) return;
                expandedPositions.remove(pos);
                notifyItemChanged(pos);
                scrollToItemTop(pos);
            });
        }

        private String safe(String s) {
            return (s == null || s.isEmpty()) ? "-" : s;
        }

        private int dp(int value) {
            return (int) (value * getResources().getDisplayMetrics().density);
        }

        private void scrollToItemTop(int position) {
            recyclerIndicators.post(() -> {
                LinearLayoutManager lm = (LinearLayoutManager) recyclerIndicators.getLayoutManager();
                if (lm != null) {
                    lm.scrollToPositionWithOffset(position, 0);
                }
            });
        }

        @Override
        public int getItemCount() {
            return data.size();
        }

        class VH extends RecyclerView.ViewHolder {
            TextView tvName, tvValue, tvStatus;
            TextView btnExpand, btnCollapse;
            TextView tvCause, tvRisk, tvDiet, tvExercise, tvMedical;
            LinearLayout layoutDetails;

            VH(View itemView) {
                super(itemView);
                tvName = itemView.findViewById(R.id.tv_indicator_name);
                tvValue = itemView.findViewById(R.id.tv_indicator_value);
                tvStatus = itemView.findViewById(R.id.tv_indicator_status);
                btnExpand = itemView.findViewById(R.id.btn_expand);
                btnCollapse = itemView.findViewById(R.id.btn_collapse);
                layoutDetails = itemView.findViewById(R.id.layout_details);
                tvCause = itemView.findViewById(R.id.tv_cause);
                tvRisk = itemView.findViewById(R.id.tv_risk);
                tvDiet = itemView.findViewById(R.id.tv_diet);
                tvExercise = itemView.findViewById(R.id.tv_exercise);
                tvMedical = itemView.findViewById(R.id.tv_medical);
            }
        }
    }
}