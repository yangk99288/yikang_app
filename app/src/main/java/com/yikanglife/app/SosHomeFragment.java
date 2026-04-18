package com.yikanglife.app;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class SosHomeFragment extends Fragment {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable triggerRunnable;

    public SosHomeFragment() {
        super(R.layout.fragment_sos_home);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);

        View circle = v.findViewById(R.id.btn_sos_circle);

        triggerRunnable = () -> {
            Intent it = new Intent(requireContext(), SosConfirmActivity.class);
            it.putExtra("isTest", false);
            startActivity(it);
        };

        circle.setOnTouchListener((view, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                handler.postDelayed(triggerRunnable, 2000);
                view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
                return true;
            } else if (event.getAction() == MotionEvent.ACTION_UP
                    || event.getAction() == MotionEvent.ACTION_CANCEL) {
                handler.removeCallbacks(triggerRunnable);
                return true;
            }
            return false;
        });

        v.findViewById(R.id.btn_test_sos).setOnClickListener(x -> {
            Intent it = new Intent(requireContext(), SosConfirmActivity.class);
            it.putExtra("isTest", true);
            startActivity(it);
        });

        v.findViewById(R.id.btn_sos_records).setOnClickListener(x ->
                startActivity(new Intent(requireContext(), SosRecordListActivity.class)));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        handler.removeCallbacksAndMessages(null);
    }
}