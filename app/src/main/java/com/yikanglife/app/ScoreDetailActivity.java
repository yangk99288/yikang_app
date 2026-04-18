package com.yikanglife.app;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import java.util.List;

public class ScoreDetailActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_score_detail);

        TextView tvTitle = findViewById(R.id.tv_title);
        if (tvTitle != null) tvTitle.setText("评分详情");

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        // 获取传递的数据
        int score = getIntent().getIntExtra("score", 100);
        int baseScore = getIntent().getIntExtra("baseScore", 100);
        List<HealthScoreUtil.ScoreDetail> details = (List<HealthScoreUtil.ScoreDetail>) getIntent().getSerializableExtra("details");

        TextView tvFinalScore = findViewById(R.id.tv_final_score);
        tvFinalScore.setText(String.valueOf(score));

        LinearLayout container = findViewById(R.id.layout_details);

        if (details != null && !details.isEmpty()) {
            for (HealthScoreUtil.ScoreDetail d : details) {
                if ("基础分".equals(d.itemName)) continue; // 跳过基础分，只显示扣分

                View item = getLayoutInflater().inflate(R.layout.item_score_detail, container, false);
                TextView tvName = item.findViewById(R.id.tv_name);
                TextView tvStatus = item.findViewById(R.id.tv_status);
                TextView tvDeduct = item.findViewById(R.id.tv_deduct);
                TextView tvReason = item.findViewById(R.id.tv_reason);

                tvName.setText(d.itemName);
                tvStatus.setText(d.status);
                tvDeduct.setText("-" + d.deduct + "分");
                tvReason.setText(d.reason);

                // 根据扣分多少显示不同颜色
                if (d.deduct >= 10) {
                    tvDeduct.setTextColor(0xFFE74C3C); // 红色
                } else if (d.deduct >= 6) {
                    tvDeduct.setTextColor(0xFFF39C12); // 橙色
                } else {
                    tvDeduct.setTextColor(0xFF666666); // 灰色
                }

                container.addView(item);
            }
        }

        // 显示最终计算
        View summary = getLayoutInflater().inflate(R.layout.item_score_detail_summary, container, false);
        TextView tvSum = summary.findViewById(R.id.tv_summary);
        tvSum.setText("最终得分：" + score + " 分");
        container.addView(summary);
    }
}