package com.yikanglife.app;

import android.content.Intent;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.yikanglife.app.util.UserSession;

public class PrivacySecurityActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_privacy_security);
        TextView tvTitle = findViewById(R.id.tv_title);
        if (tvTitle != null) {
            tvTitle.setText("隐私与安全");
        }
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        findViewById(R.id.btn_permission_check).setOnClickListener(v ->
                startActivity(new Intent(this, PermissionCheckActivity.class)));

        UserSession session = new UserSession(this);
        findViewById(R.id.btn_logout).setOnClickListener(v -> {
            session.logout();
            Intent it = new Intent(this, LoginActivity.class);
            it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(it);
        });
    }
}