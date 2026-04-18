package com.yikanglife.app;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

public class GuidePagerAdapter extends FragmentStateAdapter {
    public GuidePagerAdapter(@NonNull FragmentActivity fa) { super(fa); }

    @NonNull @Override
    public Fragment createFragment(int position) {
        if (position == 0) return GuidePageFragment.newInstance("SOS", "一键求助，关键时刻更安心");
        if (position == 1) return GuidePageFragment.newInstance("健康", "健康数据，随手记录，长期可追踪");
        return GuidePageFragment.newInstance("大", "大字/高对比度/语音辅助，适合长辈使用");
    }

    @Override public int getItemCount() { return 3; }
}