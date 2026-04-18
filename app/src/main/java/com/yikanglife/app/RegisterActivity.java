package com.yikanglife.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.yikanglife.app.util.HttpUtil;

import org.json.JSONObject;

import java.io.IOException;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.Response;

public class RegisterActivity extends AppCompatActivity {

    private EditText etName, etPhone, etPassword, etAge;
    private RadioGroup rgGender;
    private Button btnSubmit;
    private TextView tvGoLogin;
    private ProgressBar progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        // 设置标题
        ((TextView) findViewById(R.id.tv_title)).setText("注册");

        // 返回按钮
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        // 绑定控件
        etName = findViewById(R.id.et_name);
        etPhone = findViewById(R.id.et_phone);
        etPassword = findViewById(R.id.et_password);
        etAge = findViewById(R.id.et_age);
        rgGender = findViewById(R.id.rg_gender);
        btnSubmit = findViewById(R.id.btn_submit_register);
        tvGoLogin = findViewById(R.id.tv_go_login);
        progressBar = findViewById(R.id.progress_bar);

        // 去登录
        tvGoLogin.setOnClickListener(v -> {
            startActivity(new Intent(RegisterActivity.this, LoginActivity.class));
            finish();
        });

        // 注册按钮
        btnSubmit.setOnClickListener(v -> doRegister());
    }

    private void doRegister() {
        // 获取输入
        String name = etName.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        String ageStr = etAge.getText().toString().trim();

        // 验证
        if (name.isEmpty()) {
            Toast.makeText(this, "请输入姓名", Toast.LENGTH_SHORT).show();
            return;
        }
        if (phone.isEmpty()) {
            Toast.makeText(this, "请输入手机号", Toast.LENGTH_SHORT).show();
            return;
        }
        if (phone.length() != 11) {
            Toast.makeText(this, "请输入11位手机号", Toast.LENGTH_SHORT).show();
            return;
        }
        if (password.isEmpty()) {
            Toast.makeText(this, "请输入密码", Toast.LENGTH_SHORT).show();
            return;
        }
        if (password.length() < 6) {
            Toast.makeText(this, "密码至少6位", Toast.LENGTH_SHORT).show();
            return;
        }
        if (ageStr.isEmpty()) {
            Toast.makeText(this, "请输入年龄", Toast.LENGTH_SHORT).show();
            return;
        }

        int age;
        try {
            age = Integer.parseInt(ageStr);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "年龄请输入数字", Toast.LENGTH_SHORT).show();
            return;
        }

        // 性别 0=男 1=女
        int gender = (rgGender.getCheckedRadioButtonId() == R.id.rb_male) ? 0 : 1;

        // 显示加载
        progressBar.setVisibility(View.VISIBLE);
        btnSubmit.setEnabled(false);
        btnSubmit.setText("注册中...");

        // 构建JSON
        JSONObject json = new JSONObject();
        try {
            json.put("name", name);
            json.put("phone", phone);
            json.put("password", password);
            json.put("age", age);
            json.put("gender", gender);
        } catch (Exception e) {
            e.printStackTrace();
        }

        // 发送请求
        HttpUtil.post("/user/register", json.toString(), new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    btnSubmit.setEnabled(true);
                    btnSubmit.setText("立即注册");
                    Toast.makeText(RegisterActivity.this, "网络错误：" + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                String bodyStr = response.body() != null ? response.body().string() : "";
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    btnSubmit.setEnabled(true);
                    btnSubmit.setText("立即注册");

                    try {
                        JSONObject result = new JSONObject(bodyStr);
                        int code = result.getInt("code");

                        if (code == 200) {
                            // 注册成功
                            Toast.makeText(RegisterActivity.this, "注册成功！请登录", Toast.LENGTH_LONG).show();

                            // 跳转到登录页
                            Intent intent = new Intent(RegisterActivity.this, LoginActivity.class);
                            // 可选：把手机号带过去自动填充
                            intent.putExtra("autoFillPhone", phone);
                            startActivity(intent);
                            finish();
                        } else {
                            // 注册失败
                            String msg = result.optString("msg", "注册失败");
                            Toast.makeText(RegisterActivity.this, msg, Toast.LENGTH_LONG).show();
                        }
                    } catch (Exception e) {
                        Toast.makeText(RegisterActivity.this, "解析错误", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }
}