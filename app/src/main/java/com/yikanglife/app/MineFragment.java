package com.yikanglife.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.yikanglife.app.util.UserSession;

public class MineFragment extends Fragment {

    public MineFragment() {
        super(R.layout.fragment_mine);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);

        UserSession session = new UserSession(requireContext());

        ((TextView) v.findViewById(R.id.tv_mine_name)).setText("用户：" + session.getUserName());
        ((TextView) v.findViewById(R.id.tv_mine_phone)).setText("手机号：" + session.getUserPhone());

        // 1. 用户卡 -> 个人信息 (保持原样)
        v.findViewById(R.id.card_user).setOnClickListener(x ->
                startActivity(new Intent(requireContext(), ProfileActivity.class)));

        // ✅ 2. 隐私与安全 -> 绑定整个 item_privacy 的点击
        View itemPrivacy = v.findViewById(R.id.item_privacy);
        if (itemPrivacy != null) {
            itemPrivacy.setOnClickListener(x ->
                    startActivity(new Intent(requireContext(), PrivacySecurityActivity.class)));
        }

        // ✅ 3. 帮助 -> 绑定整个 item_help 的点击
        View itemHelp = v.findViewById(R.id.item_help);
        if (itemHelp != null) {
            itemHelp.setOnClickListener(x ->
                    startActivity(new Intent(requireContext(), HelpActivity.class)));
        }

        // 健康评分说明
        View itemScoreGuide = v.findViewById(R.id.item_score_guide);
        if (itemScoreGuide != null) {
            itemScoreGuide.setOnClickListener(x ->
                    startActivity(new Intent(requireContext(), ScoreExplainActivity.class)));
        }
    }
}