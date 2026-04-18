package com.yikanglife.app;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.ImageView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

public class HomeActivity extends AppCompatActivity {

    private TextView tvTitle;
    private View btnBack;

    private View navHome, navHealth, navSos, navMine;
    private TextView tvHome, tvHealth, tvSos, tvMine;
    // 保留ImageView声明，但不再控制颜色
    private ImageView ivHomeIcon, ivHealthIcon, ivMineIcon;

    enum Tab { HOME, HEALTH, SOS, MINE }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        btnBack = findViewById(R.id.btn_back);
        tvTitle = findViewById(R.id.tv_title);

        bindBottomNav();

        // 检查是否有指定标签
        String targetTab = getIntent().getStringExtra("tab");
        if ("sos".equals(targetTab)) {
            selectTab(Tab.SOS);
        } else if (savedInstanceState == null) {
            selectTab(Tab.HOME);
        }

        navHome.setOnClickListener(v -> selectTab(Tab.HOME));
        navHealth.setOnClickListener(v -> selectTab(Tab.HEALTH));
        navSos.setOnClickListener(v -> selectTab(Tab.SOS));
        navMine.setOnClickListener(v -> selectTab(Tab.MINE));
    }

    private void bindBottomNav() {
        navHome = findViewById(R.id.nav_contact);
        navHealth = findViewById(R.id.nav_health);
        navSos = findViewById(R.id.nav_sos);
        navMine = findViewById(R.id.nav_mine);

        tvHome = findViewById(R.id.tv_contact);
        tvHealth = findViewById(R.id.tv_health);
        tvSos = findViewById(R.id.tv_sos);
        tvMine = findViewById(R.id.tv_mine);

        // 仅绑定控件，不再处理颜色
        ivHomeIcon = findViewById(R.id.iv_contact_icon);
        ivHealthIcon = findViewById(R.id.iv_health_icon);
        ivMineIcon = findViewById(R.id.iv_mine_icon);
    }

    private void selectTab(Tab tab) {
        // 1) 切标题 + 切 Fragment
        if (tab == Tab.HOME) {
            tvTitle.setText("紧急联系人");
            tvTitle.setTextSize(36);
            switchTo(new HomeFragment());

            btnBack.setVisibility(View.GONE);
            btnBack.setEnabled(false);
            btnBack.setClickable(false);
            tvTitle.setPadding(0, 0, 0, 0);

        } else if (tab == Tab.HEALTH) {
            tvTitle.setText("健康");
            tvTitle.setTextSize(40);
            switchTo(new HealthHomeFragment());

            btnBack.setVisibility(View.VISIBLE);
            btnBack.setEnabled(true);
            btnBack.setClickable(true);
            btnBack.setOnClickListener(v -> selectTab(Tab.HOME));
            tvTitle.setPadding(0, 0, 0, 0);

        } else if (tab == Tab.SOS) {
            tvTitle.setText("SOS");
            tvTitle.setTextSize(40);
            switchTo(new SosHomeFragment());

            btnBack.setVisibility(View.VISIBLE);
            btnBack.setEnabled(true);
            btnBack.setClickable(true);
            btnBack.setOnClickListener(v -> selectTab(Tab.HOME));
            tvTitle.setPadding(0, 0, 0, 0);

        } else {
            tvTitle.setText("我的");
            tvTitle.setTextSize(40);
            switchTo(new MineFragment());

            btnBack.setVisibility(View.VISIBLE);
            btnBack.setEnabled(true);
            btnBack.setClickable(true);
            btnBack.setOnClickListener(v -> selectTab(Tab.HOME));
            tvTitle.setPadding(0, 0, 0, 0);
        }

        // 仅保留背景选中态，删除颜色切换
        setNavSelected(tab);
    }

    private void setNavSelected(Tab tab) {
        // 仅保留背景选中态（可选：如果连背景都不想变，把这4行也删掉）
        navHome.setBackgroundResource(tab == Tab.HOME ? R.drawable.bg_nav_item_active : R.drawable.bg_nav_item_normal);
        navHealth.setBackgroundResource(tab == Tab.HEALTH ? R.drawable.bg_nav_item_active : R.drawable.bg_nav_item_normal);
        navMine.setBackgroundResource(tab == Tab.MINE ? R.drawable.bg_nav_item_active : R.drawable.bg_nav_item_normal);
        navSos.setBackgroundResource(tab == Tab.SOS ? R.drawable.bg_nav_item_active : R.drawable.bg_nav_item_normal);


        // 文字样式保留（可选：不想变粗就把下面的Typeface相关删掉）
        tvHome.setTextColor(0xFF1A1A1A);
        tvHealth.setTextColor(0xFF1A1A1A);
        tvMine.setTextColor(0xFF1A1A1A);
        tvSos.setTextColor(0xFFE74C3C);

        tvHome.setTypeface(null, tab == Tab.HOME ? Typeface.BOLD : Typeface.NORMAL);
        tvHealth.setTypeface(null, tab == Tab.HEALTH ? Typeface.BOLD : Typeface.NORMAL);
        tvMine.setTypeface(null, tab == Tab.MINE ? Typeface.BOLD : Typeface.NORMAL);
        tvSos.setTypeface(null, Typeface.BOLD);
    }

    private void switchTo(Fragment f) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.home_fragment_container, f)
                .commit();
    }
}