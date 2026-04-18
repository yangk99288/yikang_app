package com.yikanglife.app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;

import com.yikanglife.app.util.AppPrefs;

public class GuideActivity extends AppCompatActivity {
    private ViewPager2 pager;
    private Button btnSkip, btnNext;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_guide);

        pager = findViewById(R.id.pager);
        btnSkip = findViewById(R.id.btn_skip);
        btnNext = findViewById(R.id.btn_next);

        pager.setAdapter(new GuidePagerAdapter(this));

        btnSkip.setOnClickListener(v -> finishGuide());
        btnNext.setOnClickListener(v -> {
            int p = pager.getCurrentItem();
            if (p < 2) pager.setCurrentItem(p + 1, true);
            else finishGuide();
        });
    }

    private void finishGuide() {
        new AppPrefs(this).setGuideDone(true);
        startActivity(new Intent(this, PermissionGuideActivity.class));
        finish();
    }
}