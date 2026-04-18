package com.yikanglife.app;

import android.os.Bundle;
import android.widget.EditText;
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

public class AddEmergencyContactActivity extends AppCompatActivity {

    private UserSession session;
    private long editId = -1;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_emergency_contact);

        session = new UserSession(this);

        EditText etName = findViewById(R.id.et_name);
        EditText etPhone = findViewById(R.id.et_phone);
        EditText etRelation = findViewById(R.id.et_relation);

        editId = getIntent().getLongExtra("id", -1);
        boolean isEdit = editId != -1;

        ((TextView)findViewById(R.id.tv_title)).setText(isEdit ? "编辑联系人" : "新增联系人");
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        if (isEdit) {
            etName.setText(getIntent().getStringExtra("name"));
            etPhone.setText(getIntent().getStringExtra("phone"));
            etRelation.setText(getIntent().getStringExtra("relation"));
        }

        findViewById(R.id.btn_save).setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String phone = etPhone.getText().toString().trim();
            String relation = etRelation.getText().toString().trim();

            if (name.isEmpty()) { Toast.makeText(this, "请填写姓名", Toast.LENGTH_SHORT).show(); return; }
            if (phone.length() != 11) { Toast.makeText(this, "请填写11位手机号", Toast.LENGTH_SHORT).show(); return; }
            if (relation.isEmpty()) { Toast.makeText(this, "请填写关系", Toast.LENGTH_SHORT).show(); return; }

            saveContact(name, phone, relation, isEdit);
        });
    }

    private void saveContact(String name, String phone, String relation, boolean isEdit) {
        JSONObject json = new JSONObject();
        try {
            // 先用驼峰命名（Java后端通常用这个）
            json.put("userId", session.getUserId());
            json.put("contactName", name);
            json.put("contactPhone", phone);
            json.put("relationship", relation);
            if (isEdit) json.put("id", editId);
        } catch (Exception ignored) {}

        // 打印调试信息
        final String requestBody = json.toString();
        System.out.println("==== 发送请求 ====");
        System.out.println("URL: " + HttpUtil.BASE_URL + (isEdit ? "/contact/update" : "/contact/add"));
        System.out.println("Body: " + requestBody);
        System.out.println("UserId from session: " + session.getUserId());

        String api = isEdit ? "/contact/update" : "/contact/add";
        HttpUtil.post(api, requestBody, new Callback() {
            @Override public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> {
                    System.out.println("==== 网络错误 ====");
                    System.out.println(e.getMessage());
                    Toast.makeText(AddEmergencyContactActivity.this,
                            "网络错误: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }

            @Override public void onResponse(Call call, Response response) throws IOException {
                String body = response.body() != null ? response.body().string() : "";
                System.out.println("==== 服务器响应 ====");
                System.out.println("HTTP Code: " + response.code());
                System.out.println("Body: " + body);

                runOnUiThread(() -> {
                    try {
                        JSONObject obj = new JSONObject(body);
                        int code = obj.optInt("code");
                        String msg = obj.optString("msg", "未知错误");

                        if (code == 200) {
                            Toast.makeText(AddEmergencyContactActivity.this,
                                    isEdit ? "修改成功" : "新增成功", Toast.LENGTH_SHORT).show();
                            finish();
                        } else {
                            // 显示详细错误
                            Toast.makeText(AddEmergencyContactActivity.this,
                                    "失败: " + msg + "\nCode: " + code, Toast.LENGTH_LONG).show();
                        }
                    } catch (Exception e) {
                        Toast.makeText(AddEmergencyContactActivity.this,
                                "解析失败: " + body, Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }
}