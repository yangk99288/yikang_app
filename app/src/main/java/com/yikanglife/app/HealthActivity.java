package com.yikanglife.app;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;  // 单输入布局是FrameLayout
import android.widget.LinearLayout; // 双输入布局是LinearLayout
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.yikanglife.app.util.HttpUtil;
import com.yikanglife.app.util.UserSession;

import org.json.JSONObject;

import java.io.IOException;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.Response;

public class HealthActivity extends AppCompatActivity {
    public static final String EXTRA_TYPE = "type";
    public static final String EXTRA_DOUBLE_INPUT = "double_input";

    private TextView tvTitle;
    private View btnBack;

    // ========== 关键修复：类型与XML完全一致 ==========
    private LinearLayout layoutDoubleInput;   // XML里是LinearLayout
    private EditText etValue1, etValue2;
    private TextView tvLabel1, tvLabel2;

    private FrameLayout layoutSingleInput;    // XML里是FrameLayout
    private EditText etSingleValue;
    private TextView tvHintNumber, tvHintUnit;

    private EditText etNote;
    private Button btnSave, btnCancel;
    private ProgressBar progressBar;

    private String type;
    private boolean isDoubleInput;
    private LinearLayout layoutHintSingle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_health_record_new);

        type = getIntent().getStringExtra(EXTRA_TYPE);
        isDoubleInput = getIntent().getBooleanExtra(EXTRA_DOUBLE_INPUT, false);

        initViews();
        setupUI();
        setupListeners();
    }

    private void initViews() {
        tvTitle = findViewById(R.id.tv_title);
        btnBack = findViewById(R.id.btn_back);
        btnBack.setOnClickListener(v -> finish());

        // ========== 双输入布局（LinearLayout）==========
        layoutDoubleInput = findViewById(R.id.layout_double_input);  // ✅ LinearLayout
        etValue1 = findViewById(R.id.et_value1);
        etValue2 = findViewById(R.id.et_value2);
        tvLabel1 = findViewById(R.id.tv_label1);
        tvLabel2 = findViewById(R.id.tv_label2);

        // ========== 单输入布局（FrameLayout）==========
        layoutSingleInput = findViewById(R.id.layout_single_input);   // ✅ FrameLayout
        etSingleValue = findViewById(R.id.et_single_value);
        tvHintNumber = findViewById(R.id.tv_hint_number);
        tvHintUnit = findViewById(R.id.tv_hint_unit);
        layoutHintSingle = findViewById(R.id.layout_hint_single);

        etNote = findViewById(R.id.et_note);
        btnSave = findViewById(R.id.btn_save);
        btnCancel = findViewById(R.id.btn_cancel);
        progressBar = findViewById(R.id.progress_bar);

        btnCancel.setOnClickListener(v -> finish());
        btnSave.setOnClickListener(v -> submit());
    }

    private void setupUI() {
        // 根据类型设置标题和输入模式
        if (isDoubleInput) {
            layoutDoubleInput.setVisibility(View.VISIBLE);
            layoutSingleInput.setVisibility(View.GONE);
        } else {
            layoutDoubleInput.setVisibility(View.GONE);
            layoutSingleInput.setVisibility(View.VISIBLE);
        }

        if (type == null) {
            Toast.makeText(this, "类型错误", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        switch (type) {
            // ========== 双输入 ==========
            case ChooseRecordTypeActivity.TYPE_BP:
                tvTitle.setText("记录血压");
                tvLabel1.setText("收缩压（高压）");
                tvLabel2.setText("舒张压（低压）");
                if (etValue1 != null) etValue1.setHint("如：120");
                if (etValue2 != null) etValue2.setHint("如：80");
                break;

            // ========== 单输入 - 血糖 ==========
            case ChooseRecordTypeActivity.TYPE_BS_FASTING:
                tvTitle.setText("空腹血糖");
                if (tvHintNumber != null) tvHintNumber.setText("5.6");
                if (tvHintUnit != null) tvHintUnit.setText(" mmol/L");
                break;

            case ChooseRecordTypeActivity.TYPE_BS_POST:
                tvTitle.setText("餐后2小时血糖");
                if (tvHintNumber != null) tvHintNumber.setText("7.8");
                if (tvHintUnit != null) tvHintUnit.setText(" mmol/L");
                break;

            // ========== 单输入 - 血脂 ==========
            case ChooseRecordTypeActivity.TYPE_TC:
                tvTitle.setText("总胆固醇");
                if (tvHintNumber != null) tvHintNumber.setText("4.5");
                if (tvHintUnit != null) tvHintUnit.setText(" mmol/L");
                break;

            case ChooseRecordTypeActivity.TYPE_LDL:
                tvTitle.setText("低密度脂蛋白");
                if (tvHintNumber != null) tvHintNumber.setText("2.5");
                if (tvHintUnit != null) tvHintUnit.setText(" mmol/L");
                break;

            case ChooseRecordTypeActivity.TYPE_HDL:
                tvTitle.setText("高密度脂蛋白");
                if (tvHintNumber != null) tvHintNumber.setText("1.2");
                if (tvHintUnit != null) tvHintUnit.setText(" mmol/L");
                break;

            case ChooseRecordTypeActivity.TYPE_TG:
                tvTitle.setText("甘油三酯");
                if (tvHintNumber != null) tvHintNumber.setText("1.5");
                if (tvHintUnit != null) tvHintUnit.setText(" mmol/L");
                break;

            // ========== 单输入 - 其他 ==========
            case ChooseRecordTypeActivity.TYPE_HR:
                tvTitle.setText("心率");
                if (tvHintNumber != null) tvHintNumber.setText("72");
                if (tvHintUnit != null) tvHintUnit.setText(" 次/分");
                break;

            case ChooseRecordTypeActivity.TYPE_WT:
                tvTitle.setText("体重");
                if (tvHintNumber != null) tvHintNumber.setText("65.5");
                if (tvHintUnit != null) tvHintUnit.setText(" kg");
                break;

            case ChooseRecordTypeActivity.TYPE_UA:
                tvTitle.setText("尿酸");
                if (tvHintNumber != null) tvHintNumber.setText("350");
                if (tvHintUnit != null) tvHintUnit.setText(" μmol/L");
                break;

            case ChooseRecordTypeActivity.TYPE_HGB:
                tvTitle.setText("血红蛋白");
                if (tvHintNumber != null) tvHintNumber.setText("130");
                if (tvHintUnit != null) tvHintUnit.setText(" g/L");
                break;

            case ChooseRecordTypeActivity.TYPE_BONE:
                tvTitle.setText("骨密度");
                if (tvHintNumber != null) tvHintNumber.setText("-1.5");
                if (tvHintUnit != null) tvHintUnit.setText(" T值");
                break;

            case ChooseRecordTypeActivity.TYPE_BO:
                tvTitle.setText("血氧饱和度");
                if (tvHintNumber != null) tvHintNumber.setText("98");
                if (tvHintUnit != null) tvHintUnit.setText(" %");
                break;

            case ChooseRecordTypeActivity.TYPE_TEMP:
                tvTitle.setText("体温");
                if (tvHintNumber != null) tvHintNumber.setText("36.5");
                if (tvHintUnit != null) tvHintUnit.setText(" ℃");
                break;

            case ChooseRecordTypeActivity.TYPE_SLEEP:
                tvTitle.setText("睡眠时长");
                if (tvHintNumber != null) tvHintNumber.setText("7.5");
                if (tvHintUnit != null) tvHintUnit.setText(" 小时");
                break;

            case ChooseRecordTypeActivity.TYPE_STEP:
                tvTitle.setText("今日步数");
                if (tvHintNumber != null) tvHintNumber.setText("8000");
                if (tvHintUnit != null) tvHintUnit.setText(" 步");
                break;
        }
    }

    private void setupListeners() {
        TextWatcher hideHintWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (layoutHintSingle != null) {
                    layoutHintSingle.setVisibility(s.length() > 0 ? View.GONE : View.VISIBLE);
                }
            }
            @Override
            public void afterTextChanged(Editable s) {}
        };
        if (etSingleValue != null) {
            etSingleValue.addTextChangedListener(hideHintWatcher);
        }
    }

    private void submit() {
        UserSession session = new UserSession(this);
        long userId = session.getUserId();
        String note = etNote.getText().toString().trim();

        JSONObject obj = new JSONObject();
        try {
            obj.put("userId", userId);
            obj.put("type", type);
            obj.put("note", note);

            if (isDoubleInput) {
                // 双值输入（血压）
                String v1 = etValue1.getText().toString().trim();
                String v2 = etValue2.getText().toString().trim();

                if (v1.isEmpty() || v2.isEmpty()) {
                    Toast.makeText(this, "请填写完整数值", Toast.LENGTH_SHORT).show();
                    return;
                }

                int val1 = Integer.parseInt(v1);
                int val2 = Integer.parseInt(v2);

                if (ChooseRecordTypeActivity.TYPE_BP.equals(type)) {
                    obj.put("systolicPressure", val1);
                    obj.put("diastolicPressure", val2);
                }
            } else {
                // 单值输入
                String valStr = etSingleValue.getText().toString().trim();
                if (valStr.isEmpty()) {
                    Toast.makeText(this, "请填写数值", Toast.LENGTH_SHORT).show();
                    return;
                }

                double d = Double.parseDouble(valStr);

                switch (type) {
                    case ChooseRecordTypeActivity.TYPE_BS_FASTING:
                        obj.put("bloodSugarFasting", d);
                        break;
                    case ChooseRecordTypeActivity.TYPE_BS_POST:
                        obj.put("bloodSugarPost", d);
                        break;
                    case ChooseRecordTypeActivity.TYPE_TC:
                        obj.put("bloodFatTc", d);
                        break;
                    case ChooseRecordTypeActivity.TYPE_LDL:
                        obj.put("bloodFatLdl", d);
                        break;
                    case ChooseRecordTypeActivity.TYPE_HDL:
                        obj.put("bloodFatHdl", d);
                        break;
                    case ChooseRecordTypeActivity.TYPE_TG:
                        obj.put("bloodFatTg", d);
                        break;
                    case ChooseRecordTypeActivity.TYPE_HR:
                        obj.put("heartRate", (int)d);
                        break;
                    case ChooseRecordTypeActivity.TYPE_WT:
                        obj.put("weight", d);
                        break;
                    case ChooseRecordTypeActivity.TYPE_UA:
                        obj.put("uricAcid", d);
                        break;
                    case ChooseRecordTypeActivity.TYPE_HGB:
                        obj.put("hemoglobin", d);
                        break;
                    case ChooseRecordTypeActivity.TYPE_BONE:
                        obj.put("boneDensity", d);
                        break;
                    case ChooseRecordTypeActivity.TYPE_BO:
                        obj.put("bloodOxygen", d);
                        break;
                    case ChooseRecordTypeActivity.TYPE_TEMP:
                        obj.put("temperature", d);
                        break;
                    case ChooseRecordTypeActivity.TYPE_SLEEP:
                        obj.put("sleepDuration", (int)(d * 60)); // 小时转分钟
                        break;
                    case ChooseRecordTypeActivity.TYPE_STEP:
                        obj.put("stepCount", (int)d);
                        break;
                }
            }
        } catch (Exception e) {
            Toast.makeText(this, "输入格式错误", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);

        HttpUtil.post("/health/add", obj.toString(), new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> {
                    setLoading(false);
                    Toast.makeText(HealthActivity.this, "网络错误", Toast.LENGTH_SHORT).show();
                });
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                String body = response.body() != null ? response.body().string() : "";
                runOnUiThread(() -> {
                    setLoading(false);
                    try {
                        JSONObject res = new JSONObject(body);
                        if (res.optInt("code") == 200) {
                            Toast.makeText(HealthActivity.this, "保存成功", Toast.LENGTH_SHORT).show();
                            finish();
                        } else {
                            Toast.makeText(HealthActivity.this, "保存失败", Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        Toast.makeText(HealthActivity.this, "解析错误", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    private void setLoading(boolean loading) {
        if (progressBar != null) {
            progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        }
        if (btnSave != null) {
            btnSave.setEnabled(!loading);
        }
    }
}