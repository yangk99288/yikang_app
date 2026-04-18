package com.yikanglife.app;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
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

public class ContactDetailActivity extends AppCompatActivity {

    private long id;
    private String name, phone, relation;
    private UserSession session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_emergency_contact_detail);

        session = new UserSession(this);

        ((TextView)findViewById(R.id.tv_title)).setText("联系人详情");
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        // 获取数据
        id = getIntent().getLongExtra("id", -1);
        name = getIntent().getStringExtra("name");
        phone = getIntent().getStringExtra("phone");
        relation = getIntent().getStringExtra("relation");

        // 显示信息（去掉重复前缀）
        ((TextView)findViewById(R.id.tv_name)).setText(name == null ? "--" : name);
        ((TextView)findViewById(R.id.tv_phone)).setText(phone == null ? "--" : phone);
        ((TextView)findViewById(R.id.tv_relation)).setText(relation == null ? "--" : relation);

        // 呼叫按钮
        findViewById(R.id.btn_call).setOnClickListener(v -> {
            if (phone == null || phone.trim().isEmpty()) {
                Toast.makeText(this, "电话号码为空", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent intent = new Intent(Intent.ACTION_CALL, Uri.parse("tel:" + phone));
            startActivity(intent);
        });

        // 编辑按钮
        findViewById(R.id.btn_edit).setOnClickListener(v -> {
            Intent it = new Intent(this, AddEmergencyContactActivity.class);
            it.putExtra("id", id);
            it.putExtra("name", name);
            it.putExtra("phone", phone);
            it.putExtra("relation", relation);
            startActivity(it);
        });

        // 删除按钮
        findViewById(R.id.btn_delete).setOnClickListener(v -> confirmDelete());
    }

    private void confirmDelete() {
        String message = "确定删除 " + name + " 吗？";

        ConfirmDeleteDialog.show(this, "删除联系人", message, "删除", () -> {
            doDelete();
        });
    }

    private void doDelete() {
        JSONObject json = new JSONObject();
        try {
            json.put("id", id);
            json.put("userId", session.getUserId());
        } catch (Exception ignored) {}

        HttpUtil.post("/contact/delete", json.toString(), new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() ->
                        Toast.makeText(ContactDetailActivity.this, "删除失败", Toast.LENGTH_SHORT).show());
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                String body = response.body() != null ? response.body().string() : "";
                runOnUiThread(() -> {
                    try {
                        JSONObject obj = new JSONObject(body);
                        if (obj.optInt("code") == 200) {
                            Toast.makeText(ContactDetailActivity.this, "删除成功", Toast.LENGTH_SHORT).show();
                            finish();
                        } else {
                            Toast.makeText(ContactDetailActivity.this,
                                    obj.optString("msg", "删除失败"), Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        Toast.makeText(ContactDetailActivity.this, "解析失败", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }
}