package com.yikanglife.app;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.Collections;
import java.util.List;

public class ContactAdapter extends RecyclerView.Adapter<ContactAdapter.VH>
        implements ItemTouchHelperAdapter {

    public interface OnItemClickListener {
        void onItemClick(Contact contact);
    }

    private final Context context;
    private List<Contact> data;
    private final OnItemClickListener listener;

    public ContactAdapter(Context context, List<Contact> data, OnItemClickListener listener) {
        this.context = context;
        this.data = data;
        this.listener = listener;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_contact_drag, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Contact c = data.get(position);

        // 序号
        h.tvOrder.setText(String.valueOf(position + 1));

        // 姓名+关系
        String nameText = (c.relation == null || c.relation.isEmpty())
                ? c.name
                : (c.relation + " · " + c.name);
        h.tvNameRelation.setText(nameText);

        // 电话
        h.tvPhone.setText(c.phone != null ? c.phone : "--");

        // 点击整个条目进入详情
        h.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemClick(c);
            }
        });
    }

    @Override
    public int getItemCount() {
        return data.size();
    }

    // 拖拽排序
    @Override
    public void onItemMove(int fromPosition, int toPosition) {
        Collections.swap(data, fromPosition, toPosition);
        notifyItemMoved(fromPosition, toPosition);
    }

    @Override
    public void onItemDismiss(int position) {
        // 不支持滑动删除
    }

    public List<Contact> getData() {
        return data;
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvOrder, tvNameRelation, tvPhone;

        VH(@NonNull View itemView) {
            super(itemView);
            tvOrder = itemView.findViewById(R.id.tv_order);
            tvNameRelation = itemView.findViewById(R.id.tv_name_relation);
            tvPhone = itemView.findViewById(R.id.tv_phone);
        }
    }
}