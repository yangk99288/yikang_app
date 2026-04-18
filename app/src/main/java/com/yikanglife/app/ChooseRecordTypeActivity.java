package com.yikanglife.app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.FrameLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class ChooseRecordTypeActivity extends AppCompatActivity {
    // 16种指标类型
    public static final String TYPE_BP = "BP";
    public static final String TYPE_BS_FASTING = "BS_F";
    public static final String TYPE_BS_POST = "BS_P";
    public static final String TYPE_TC = "TC";
    public static final String TYPE_LDL = "LDL";
    public static final String TYPE_HDL = "HDL";
    public static final String TYPE_TG = "TG";
    public static final String TYPE_HR = "HR";
    public static final String TYPE_WT = "WT";
    public static final String TYPE_UA = "UA";
    public static final String TYPE_HGB = "HGB";
    public static final String TYPE_BONE = "BONE";
    public static final String TYPE_BO = "BO";
    public static final String TYPE_TEMP = "TEMP";
    public static final String TYPE_SLEEP = "SLEEP";
    public static final String TYPE_STEP = "STEP";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_choose_record_type);

        // 设置标题和返回按钮
        TextView tvTitle = findViewById(R.id.tv_title);
        FrameLayout btnBack = findViewById(R.id.btn_back);

        if (tvTitle != null) {
            tvTitle.setText("选择指标");
        }

        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        // 绑定所有指标类型的点击事件
        bindTypeClickers();
    }

    private void bindTypeClickers() {
        // 血压（特殊双输入）
        findViewById(R.id.item_bp).setOnClickListener(v -> open(TYPE_BP, true));

        // 血糖两项
        findViewById(R.id.item_bs_fasting).setOnClickListener(v -> open(TYPE_BS_FASTING, false));
        findViewById(R.id.item_bs_post).setOnClickListener(v -> open(TYPE_BS_POST, false));

        // 血脂四项
        findViewById(R.id.item_tc).setOnClickListener(v -> open(TYPE_TC, false));
        findViewById(R.id.item_ldl).setOnClickListener(v -> open(TYPE_LDL, false));
        findViewById(R.id.item_hdl).setOnClickListener(v -> open(TYPE_HDL, false));
        findViewById(R.id.item_tg).setOnClickListener(v -> open(TYPE_TG, false));

        // 其他单项
        findViewById(R.id.item_hr).setOnClickListener(v -> open(TYPE_HR, false));
        findViewById(R.id.item_wt).setOnClickListener(v -> open(TYPE_WT, false));
        findViewById(R.id.item_ua).setOnClickListener(v -> open(TYPE_UA, false));
        findViewById(R.id.item_hgb).setOnClickListener(v -> open(TYPE_HGB, false));
        findViewById(R.id.item_bone).setOnClickListener(v -> open(TYPE_BONE, false));
        findViewById(R.id.item_bo).setOnClickListener(v -> open(TYPE_BO, false));
        findViewById(R.id.item_temp).setOnClickListener(v -> open(TYPE_TEMP, false));
        findViewById(R.id.item_sleep).setOnClickListener(v -> open(TYPE_SLEEP, false));
        findViewById(R.id.item_step).setOnClickListener(v -> open(TYPE_STEP, false));
    }

    private void open(String type, boolean isDoubleInput) {
        Intent it = new Intent(this, HealthActivity.class);
        it.putExtra(HealthActivity.EXTRA_TYPE, type);
        it.putExtra(HealthActivity.EXTRA_DOUBLE_INPUT, isDoubleInput);
        startActivity(it);
    }
}