package com.yikanglife.app;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class SosRecordAdapter extends RecyclerView.Adapter<SosRecordAdapter.VH> {

    public interface OnClick { void onClick(SosRecordListActivity.SosRecordUiModel m); }

    private final List<SosRecordListActivity.SosRecordUiModel> data;
    private final OnClick onClick;

    public SosRecordAdapter(List<SosRecordListActivity.SosRecordUiModel> data, OnClick onClick) {
        this.data = data;
        this.onClick = onClick;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_sos_record, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        SosRecordListActivity.SosRecordUiModel m = data.get(pos);

        h.tvStatus.setText(m.time + " " + m.statusText);
        h.tvTime.setText("#" + m.id);

        if ("已结案".equals(m.statusText)) {
            h.tvAvatar.setText("✓");
            h.tvAvatar.setTextColor(0xFF2E7D32);
        } else if ("已处理".equals(m.statusText)) {
            h.tvAvatar.setText("SOS");
            h.tvAvatar.setTextColor(0xFF1565C0);
        } else {
            h.tvAvatar.setText("SOS");
            h.tvAvatar.setTextColor(0xFFD32F2F);
        }

        h.itemView.setOnClickListener(v -> onClick.onClick(m));
        h.tvDetail.setOnClickListener(v -> onClick.onClick(m));
    }

    @Override public int getItemCount() { return data.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvAvatar, tvStatus, tvTime, tvDetail;
        VH(@NonNull View v) {
            super(v);
            tvAvatar = v.findViewById(R.id.tv_avatar);
            tvStatus = v.findViewById(R.id.tv_status);
            tvTime = v.findViewById(R.id.tv_time);
            tvDetail = v.findViewById(R.id.tv_detail);
        }
    }
}