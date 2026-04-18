package com.yikanglife.app;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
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

public class LoginActivity extends AppCompatActivity {
    private EditText etAccount, etPassword;
    private Button btnSubmit, btnOfflineMode;
    private View btnBack;  // ✅ 改成 View，不是 Button
    private TextView tvGoRegister;
    private ProgressBar progressBar;
    private UserSession session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // 设置标题（检查 view_topbar 里是否有 tv_title）
        TextView tvTitle = findViewById(R.id.tv_title);
        if (tvTitle != null) {
            tvTitle.setText("登录");
        }

        session = new UserSession(this);

        // 绑定控件
        etAccount = findViewById(R.id.et_phone);
        etPassword = findViewById(R.id.et_password);
        btnSubmit = findViewById(R.id.btn_submit_login);
        btnBack = findViewById(R.id.btn_back);  // ✅ FrameLayout 用 View 接收
        tvGoRegister = findViewById(R.id.tv_go_register);
        progressBar = findViewById(R.id.progress_bar);
        btnOfflineMode = findViewById(R.id.btn_offline_mode);

        // 返回按钮点击
        btnBack.setOnClickListener(v -> finish());

        // 去注册
        tvGoRegister.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
            startActivity(intent);
        });

        // 离线模式
        btnOfflineMode.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, HomeActivity.class);
            startActivity(intent);
        });

        // 登录按钮
        btnSubmit.setOnClickListener(v -> {
            String account = etAccount.getText().toString().trim();
            String password = etPassword.getText().toString().trim();
            if (account.isEmpty()) {
                Toast.makeText(this, "请输入账号", Toast.LENGTH_SHORT).show();
                return;
            }
            if (password.isEmpty()) {
                Toast.makeText(this, "请输入密码", Toast.LENGTH_SHORT).show();
                return;
            }
            doLogin(account, password);
        });
    }

    private void doLogin(String account, String password) {
        progressBar.setVisibility(View.VISIBLE);
        btnSubmit.setEnabled(false);

        JSONObject json = new JSONObject();
        try {
            json.put("phone", account);
            json.put("account", account);
            json.put("password", password);
        } catch (Exception ignored) {}

        HttpUtil.post("/user/login", json.toString(), new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    btnSubmit.setEnabled(true);
                    Toast.makeText(LoginActivity.this,
                            "网络连接失败，请检查网络\n错误: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                String bodyStr = response.body() != null ? response.body().string() : "";
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    btnSubmit.setEnabled(true);

                    try {
                        JSONObject result = new JSONObject(bodyStr);
                        int code = result.getInt("code");
                        if (code == 200) {
                            JSONObject data = result.getJSONObject("data");
                            session.saveLogin(
                                    data.getLong("id"),
                                    data.getString("name"),
                                    data.getString("phone"),
                                    data.optInt("age", 0),
                                    data.optInt("gender", 0)
                            );
                            Toast.makeText(LoginActivity.this,
                                    "登录成功！欢迎回来", Toast.LENGTH_SHORT).show();

                            Intent intent = new Intent(LoginActivity.this, HomeActivity.class);
                            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            startActivity(intent);
                        } else {
                            String msg = result.optString("msg", "登录失败");
                            Toast.makeText(LoginActivity.this, msg, Toast.LENGTH_LONG).show();
                        }
                    } catch (Exception e) {
                        Toast.makeText(LoginActivity.this,
                                "数据解析错误：" + bodyStr, Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }
}