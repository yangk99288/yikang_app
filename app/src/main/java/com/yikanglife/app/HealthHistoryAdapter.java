package com.yikanglife.app;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class HealthHistoryAdapter extends RecyclerView.Adapter<HealthHistoryAdapter.VH> {

    public static class Item {
        public final String title;
        public final String time;
        public final String detail;
        public Item(String title, String time, String detail) {
            this.title = title;
            this.time = time;
            this.detail = detail;
        }
    }

    private final List<Item> data;
    public HealthHistoryAdapter(List<Item> data) { this.data = data; }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_health_history, parent, false);
        return new VH(v);
    }

    @Override public void onBindViewHolder(@NonNull VH h, int position) {
        Item it = data.get(position);
        h.tvTitle.setText(it.title);
        h.tvTime.setText(it.time);
        h.tvDetail.setText(it.detail);
    }

    @Override public int getItemCount() { return data.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvTitle, tvTime, tvDetail;
        VH(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tv_title);
            tvTime = itemView.findViewById(R.id.tv_time);
            tvDetail = itemView.findViewById(R.id.tv_detail);
        }
    }
}