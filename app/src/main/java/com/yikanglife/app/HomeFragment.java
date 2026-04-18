package com.yikanglife.app;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.yikanglife.app.util.HttpUtil;
import com.yikanglife.app.util.UserSession;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.Response;

public class HomeFragment extends Fragment implements ContactAdapter.OnItemClickListener {

    private View cardOffline;
    private TextView tvCount;
    private RecyclerView rvContacts;
    private LinearLayout layoutEmpty;
    private View btnAdd;

    private UserSession session;
    private final List<Contact> contacts = new ArrayList<>();
    private ContactAdapter adapter;
    private ItemTouchHelper itemTouchHelper;

    private AlertDialog currentDialog = null;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);

        session = new UserSession(requireContext());

        cardOffline = v.findViewById(R.id.card_offline);
        tvCount = v.findViewById(R.id.tv_count);
        rvContacts = v.findViewById(R.id.rv_contacts);
        layoutEmpty = v.findViewById(R.id.layout_empty);
        btnAdd = v.findViewById(R.id.btn_add);

        // 初始化 RecyclerView
        rvContacts.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new ContactAdapter(requireContext(), contacts, this);
        rvContacts.setAdapter(adapter);

        // 设置拖拽功能
        ItemTouchHelperCallback callback = new ItemTouchHelperCallback(adapter);
        itemTouchHelper = new ItemTouchHelper(callback);
        itemTouchHelper.attachToRecyclerView(rvContacts);

        // 关闭离线提示
        View btnOfflineOk = v.findViewById(R.id.btn_offline_ok);
        if (btnOfflineOk != null) {
            btnOfflineOk.setOnClickListener(x -> cardOffline.setVisibility(View.GONE));
        }

        // 添加联系人
        if (btnAdd != null) {
            btnAdd.setOnClickListener(x -> {
                if (contacts.size() >= 5) {
                    Toast.makeText(requireContext(), "最多添加5位紧急联系人", Toast.LENGTH_SHORT).show();
                    return;
                }
                startActivity(new Intent(requireContext(), AddEmergencyContactActivity.class));
            });
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        loadContacts();
    }

    @Override
    public void onPause() {
        super.onPause();
        dismissCurrentDialog();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        dismissCurrentDialog();
    }

    // 点击联系人进入详情
    @Override
    public void onItemClick(Contact contact) {
        Intent intent = new Intent(requireContext(), ContactDetailActivity.class);
        intent.putExtra("id", contact.id);
        intent.putExtra("name", contact.name);
        intent.putExtra("phone", contact.phone);
        intent.putExtra("relation", contact.relation);
        startActivity(intent);
    }


    private void loadContacts() {
        long userId = session.getUserId();

        HttpUtil.get("/contact/list?userId=" + userId, new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    if (cardOffline != null) cardOffline.setVisibility(View.VISIBLE);
                    showEmpty();
                });
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response)
                    throws IOException {
                String body = response.body() != null ? response.body().string() : "";
                if (!isAdded()) return;

                requireActivity().runOnUiThread(() -> {
                    try {
                        JSONObject obj = new JSONObject(body);
                        int code = obj.optInt("code");

                        if (code != 200) {
                            showEmpty();
                            return;
                        }

                        contacts.clear();
                        JSONArray arr = obj.optJSONArray("data");
                        if (arr != null) {
                            for (int i = 0; i < arr.length(); i++) {
                                JSONObject c = arr.getJSONObject(i);
                                long id = c.optLong("id");
                                String name = getStringSafe(c, "contactName", "contact_name", "name");
                                String phone = getStringSafe(c, "contactPhone", "contact_phone", "phone");
                                String relation = getStringSafe(c, "relationship", "relation");

                                contacts.add(new Contact(id, name, phone, relation));
                            }
                        }

                        refreshList();
                        if (cardOffline != null) cardOffline.setVisibility(View.GONE);

                    } catch (Exception e) {
                        showEmpty();
                    }
                });
            }
        });
    }

    private String getStringSafe(JSONObject obj, String... keys) {
        for (String key : keys) {
            if (obj.has(key) && !obj.isNull(key)) {
                String value = obj.optString(key, "");
                if (!value.isEmpty()) return value;
            }
        }
        return "";
    }

    private void refreshList() {
        if (tvCount != null) {
            tvCount.setText(String.valueOf(contacts.size()));
        }

        adapter.notifyDataSetChanged();

        if (contacts.isEmpty()) {
            showEmpty();
        } else {
            if (layoutEmpty != null) layoutEmpty.setVisibility(View.GONE);
            rvContacts.setVisibility(View.VISIBLE);
        }
    }

    private void dismissCurrentDialog() {
        if (currentDialog != null && currentDialog.isShowing()) {
            currentDialog.dismiss();
            currentDialog = null;
        }
    }

    private void showEmpty() {
        if (tvCount != null) tvCount.setText("0");
        contacts.clear();
        adapter.notifyDataSetChanged();
        rvContacts.setVisibility(View.GONE);
        if (layoutEmpty != null) layoutEmpty.setVisibility(View.VISIBLE);
    }
}