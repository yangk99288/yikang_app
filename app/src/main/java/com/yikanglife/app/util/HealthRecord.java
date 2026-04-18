package com.yikanglife.app.util;

public class HealthRecord {
    // 基础字段
    public long id;
    public String recordTime;

    // 血压
    public int systolicPressure;
    public int diastolicPressure;

    // 血糖（旧字段兼容）
    public double bloodSugar;

    // 血糖（新）
    public double bloodSugarFasting;
    public double bloodSugarPost;

    // 血脂四项（新）
    public double bloodFatTc;
    public double bloodFatLdl;
    public double bloodFatHdl;
    public double bloodFatTg;

    // 其他指标
    public int heartRate;
    public double weight;
    public double uricAcid;
    public double hemoglobin;
    public double boneDensity;
    public double bloodOxygen;
    public double temperature;
    public int sleepDuration;
    public int stepCount;

    // 分析结果
    public String bloodPressureLevel;
    public String bloodSugarLevel;
    public String healthRisk;
    public String advice;
    public String remark;

    // 显示用字段
    public String type;
    public String label;
    public String value;
    public String unit;
    public String createTime;

    // 旧构造函数（保留兼容）
    public HealthRecord(int sp, int dp, int hr, double bs, String rm, String time) {
        this.systolicPressure = sp;
        this.diastolicPressure = dp;
        this.heartRate = hr;
        this.bloodSugar = bs;
        this.remark = rm;
        this.recordTime = time;
    }

    // 新构造函数
    public HealthRecord() {}
}