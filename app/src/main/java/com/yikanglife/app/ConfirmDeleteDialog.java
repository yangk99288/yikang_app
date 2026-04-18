package com.yikanglife.app;

import android.app.AlertDialog;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

/**
 * 通用删除确认弹窗工具类 - 大字体适配老年人
 */
public class ConfirmDeleteDialog {

    /**
     * 显示删除确认弹窗
     * @param context 上下文
     * @param title 标题文字
     * @param message 提示内容
     * @param confirmText 确认按钮文字（如"删除"）
     * @param listener 确认回调
     */
    public static void show(Context context, String title, String message,
                            String confirmText, OnConfirmListener listener) {

        AlertDialog.Builder builder = new AlertDialog.Builder(context);

        // 加载通用布局
        View view = View.inflate(context, R.layout.dialog_confirm_delete, null);

        // 绑定控件
        TextView tvTitle = view.findViewById(R.id.tv_title);
        TextView tvMessage = view.findViewById(R.id.tv_message);
        Button btnCancel = view.findViewById(R.id.btn_cancel);
        Button btnConfirm = view.findViewById(R.id.btn_confirm);

        // 设置内容
        tvTitle.setText(title != null ? title : "确认删除");
        tvMessage.setText(message != null ? message : "确定要删除吗？");
        btnConfirm.setText(confirmText != null ? confirmText : "删除");

        // 创建弹窗
        AlertDialog dialog = builder.setView(view)
                .setCancelable(false)
                .create();

        // 按钮事件
        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnConfirm.setOnClickListener(v -> {
            dialog.dismiss();
            if (listener != null) {
                listener.onConfirm();
            }
        });

        // 显示弹窗
        dialog.show();

        // 设置弹窗大小和样式
        if (dialog.getWindow() != null) {
            dialog.getWindow().setLayout(
                    (int)(context.getResources().getDisplayMetrics().widthPixels * 0.9),
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
    }

    /**
     * 简化版本 - 使用默认"删除"按钮文字
     */
    public static void show(Context context, String title, String message,
                            OnConfirmListener listener) {
        show(context, title, message, "删除", listener);
    }

    /**
     * 最简化版本 - 只传内容和回调
     */
    public static void show(Context context, String message, OnConfirmListener listener) {
        show(context, "确认删除", message, "删除", listener);
    }

    public interface OnConfirmListener {
        void onConfirm();
    }
}