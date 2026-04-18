package com.yikanglife.app;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.core.content.ContextCompat;

public class GuidePageFragment extends Fragment {

    public static GuidePageFragment newInstance(String icon, String text) {
        GuidePageFragment f = new GuidePageFragment();
        Bundle b = new Bundle();
        b.putString("icon", icon);
        b.putString("text", text);
        f.setArguments(b);
        return f;
    }

    public GuidePageFragment() { super(R.layout.fragment_guide_page); }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        TextView tvIcon = v.findViewById(R.id.tv_icon);
        TextView tvText = v.findViewById(R.id.tv_text);

        String iconText = getArguments() == null ? "" : getArguments().getString("icon", "");
        String descText = getArguments() == null ? "" : getArguments().getString("text", "");

        tvIcon.setText(iconText);
        tvText.setText(descText);

        // 颜色逻辑
        if ("SOS".equals(iconText)) {
            tvIcon.setTextColor(ContextCompat.getColor(requireContext(), R.color.sos_red));
        } else if ("健康".equals(iconText)) {
            // ✅ 健康设为橙色，和桌面图标一致！
            tvIcon.setTextColor(ContextCompat.getColor(requireContext(), R.color.primary_orange));
        } else {
            // 其他用深橙色
            tvIcon.setTextColor(ContextCompat.getColor(requireContext(), R.color.primary_orange_dark));
        }
    }
}