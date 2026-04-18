package com.yikanglife.app;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class HealthScoreUtil {

    public static class HealthData {
        public int sys = 0, dia = 0, hr = 0, sleep = 0, steps = 0;
        public double bsFasting = 0, bsPost = 0;
        public double tc = 0, ldl = 0, hdl = 0, tg = 0;
        public double weight = 0, uric = 0, hgb = 0, bone = 0, oxygen = 0, temp = 0;
    }

    // ✅ 实现 Serializable
    public static class ScoreDetail implements Serializable {
        private static final long serialVersionUID = 1L;

        public String itemName;
        public String status;
        public int deduct;
        public String reason;

        public ScoreDetail(String name, String status, int deduct, String reason) {
            this.itemName = name;
            this.status = status;
            this.deduct = deduct;
            this.reason = reason;
        }
    }

    public static class ScoreResult {
        public int score;
        public int abnormalCount;
        public int riskCount;
        public int riskLevel;
        public List<ScoreDetail> details = new ArrayList<>();
    }

    /**
     * 评分算法（老年版）
     */
    public static ScoreResult calculate(HealthData d) {
        ScoreResult r = new ScoreResult();
        int abnormal = 0, risk = 0, maxRisk = 0;
        double totalDeduct = 0;

        // 1.血压
        if (d.sys > 0 && d.dia > 0) {
            int dd = 0;
            String status = "";
            if (d.sys >= 160 || d.dia >= 100) {
                dd = 15; status = "过高"; risk++; maxRisk = 3;
            } else if (d.sys >= 150 || d.dia >= 90) {
                dd = 10; status = "偏高"; risk++; maxRisk = 2;
            } else if (d.sys < 90 || d.dia < 60) {
                dd = 8; status = "偏低"; risk++; maxRisk = 2;
            }
            if (dd > 0) {
                totalDeduct += dd;
                abnormal++;
                r.details.add(new ScoreDetail("血压", status, dd, "老年人血压控制目标<150/90"));
            }
        }

        // 2.血糖
        if (d.bsFasting > 0 || d.bsPost > 0) {
            int dd = 0;
            String status = "";
            if (d.bsFasting >= 7.0 || d.bsPost >= 11.1) {
                dd = 15; status = "偏高"; risk++; maxRisk = Math.max(maxRisk, 3);
            } else if (d.bsFasting >= 6.1 || d.bsPost >= 7.8) {
                dd = 8; status = "偏高"; risk++; maxRisk = Math.max(maxRisk, 2);
            }
            if (dd > 0) {
                totalDeduct += dd;
                abnormal++;
                r.details.add(new ScoreDetail("血糖", status, dd, "老年人血糖控制目标空腹<7.0"));
            }
        }

        // 3.血脂
        if (d.tc > 0 || d.ldl > 0 || d.tg > 0) {
            int dd = 0;
            String status = "";
            if (d.ldl > 4.1) {
                dd = 12; status = "过高"; risk++; maxRisk = Math.max(maxRisk, 3);
            } else if (d.ldl > 3.4 || d.tg > 2.3) {
                dd = 8; status = "异常"; risk++; maxRisk = Math.max(maxRisk, 2);
            }
            if (dd > 0) {
                totalDeduct += dd;
                abnormal++;
                r.details.add(new ScoreDetail("血脂", status, dd, "老年人LDL目标<3.4"));
            }
        }

        // 4.心率
        if (d.hr > 0) {
            int dd = 0;
            String status = "";
            if (d.hr < 50 || d.hr > 100) {
                dd = 8; status = d.hr < 50 ? "过缓" : "过快";
                risk++; maxRisk = Math.max(maxRisk, 2);
            }
            if (dd > 0) {
                totalDeduct += dd;
                abnormal++;
                r.details.add(new ScoreDetail("心率", status, dd, "老年人心率50-100次/分"));
            }
        }

        // 5.体重
        if (d.weight > 0 && (d.weight < 45 || d.weight > 80)) {
            int dd = (d.weight < 40 || d.weight > 85) ? 6 : 4;
            String status = d.weight < 45 ? "偏轻" : "偏重";
            totalDeduct += dd;
            abnormal++;
            maxRisk = Math.max(maxRisk, 1);
            r.details.add(new ScoreDetail("体重", status, dd, "老年人BMI建议20-27"));
        }

        // 6.尿酸
        if (d.uric > 420) {
            int dd = d.uric > 540 ? 10 : 6;
            String status = d.uric > 540 ? "过高" : "偏高";
            totalDeduct += dd;
            abnormal++;
            risk++;
            maxRisk = Math.max(maxRisk, 2);
            r.details.add(new ScoreDetail("尿酸", status, dd, "老年人尿酸<420μmol/L"));
        }

        // 7.血红蛋白
        if (d.hgb > 0 && d.hgb < 110) {
            totalDeduct += 8;
            abnormal++;
            risk++;
            maxRisk = Math.max(maxRisk, 2);
            r.details.add(new ScoreDetail("血红蛋白", "偏低", 8, "老年人血红蛋白≥110g/L"));
        }

        // 8.骨密度
        if (d.bone <= -2.5) {
            int dd = d.bone <= -3.0 ? 12 : 8;
            String status = d.bone <= -3.0 ? "严重疏松" : "疏松";
            totalDeduct += dd;
            abnormal++;
            risk++;
            maxRisk = Math.max(maxRisk, 3);
            r.details.add(new ScoreDetail("骨密度", status, dd, "老年人T值>-2.5"));
        }

        // 9.血氧
        if (d.oxygen > 0 && d.oxygen < 95) {
            int dd = d.oxygen < 90 ? 12 : 6;
            String status = d.oxygen < 90 ? "危险" : "偏低";
            totalDeduct += dd;
            abnormal++;
            risk++;
            maxRisk = Math.max(maxRisk, 3);
            r.details.add(new ScoreDetail("血氧", status, dd, "老年人血氧≥95%"));
        }

        // 10.体温
        if (d.temp > 0 && (d.temp < 36.0 || d.temp > 37.5)) {
            int dd = d.temp > 38.5 ? 8 : 5;
            String status = d.temp > 37.5 ? "发热" : "偏低";
            totalDeduct += dd;
            abnormal++;
            risk++;
            maxRisk = Math.max(maxRisk, 2);
            r.details.add(new ScoreDetail("体温", status, dd, "老年人体温36-37.5℃"));
        }

        // 11.睡眠
        if (d.sleep > 0) {
            double h = d.sleep / 60.0;
            if (h < 5 || h > 9) {
                int dd = (h < 4 || h > 10) ? 5 : 3;
                String status = h < 5 ? "不足" : "过多";
                totalDeduct += dd;
                abnormal++;
                maxRisk = Math.max(maxRisk, 1);
                r.details.add(new ScoreDetail("睡眠", status, dd, "老年人睡眠6-8小时"));
            }
        }

        // 12.步数
        if (d.steps > 0 && d.steps < 3000) {
            totalDeduct += 3;
            abnormal++;
            maxRisk = Math.max(maxRisk, 1);
            r.details.add(new ScoreDetail("步数", "不足", 3, "老年人建议3000-8000步"));
        }

        // 多项异常衰减
        if (abnormal >= 4) {
            double oldDeduct = totalDeduct;
            totalDeduct = totalDeduct * 0.9;
            r.details.add(new ScoreDetail("多项异常", "衰减", -(int)(oldDeduct - totalDeduct), "4项以上异常按90%计分"));
        }

        int score = Math.max(40, (int)(100 - totalDeduct));
        r.score = score;
        r.abnormalCount = abnormal;
        r.riskCount = risk;
        r.riskLevel = maxRisk;

        // 添加基础分记录（放在最后）
        r.details.add(0, new ScoreDetail("基础分", "满分", 100, "初始分值"));

        return r;
    }

    public static int getScoreColor(int score) {
        if (score >= 85) return 0xFF27AE60;
        if (score >= 70) return 0xFFF39C12;
        return 0xFFE74C3C;
    }

    public static String getScoreLevel(int score) {
        if (score >= 90) return "优秀";
        if (score >= 80) return "良好";
        if (score >= 65) return "一般";
        if (score >= 50) return "需关注";
        return "需重视";
    }
}