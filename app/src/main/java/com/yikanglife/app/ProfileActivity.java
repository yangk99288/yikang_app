package com.yikanglife.app;
import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.yikanglife.app.util.HttpUtil;
import com.yikanglife.app.util.UserSession;
import org.json.JSONObject;
import java.io.IOException;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.Response;
import android.graphics.Typeface;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import androidx.core.content.ContextCompat;
import java.lang.reflect.Field;

public class ProfileActivity extends AppCompatActivity {
    private UserSession session;
    // 查看模式
    private LinearLayout layoutViewMode, layoutEditMode;
    private TextView tvName, tvPhone, tvAge, tvGender, tvBodyStatus, tvDiseaseStatus;
    private Button btnEditProfile, btnChangePwd;
    // 编辑模式
    private EditText etName, etAge, etBodyStatus, etDiseaseStatus;
    private TextView tvPhoneEdit;
    private RadioGroup rgGender;
    private RadioButton rbMale, rbFemale;
    private Button btnSave, btnCancel;
    private View btnBack;
    private ProgressBar progressBar;

    // 编辑缓存
    private String cacheName = "";
    private String cachePhone = "";
    private int cacheAge = 0;
    private int cacheGender = 0;
    private String cacheBodyStatus = "";
    private String cacheDiseaseStatus = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        session = new UserSession(this);
        bindViews();

        // 返回
        btnBack.setOnClickListener(v -> finish());
        // 进入编辑
        btnEditProfile.setOnClickListener(v -> setEditMode(true));
        // 取消编辑
        btnCancel.setOnClickListener(v -> {
            restoreEditFieldsFromCache();
            setEditMode(false);
        });
        // 保存
        btnSave.setOnClickListener(v -> saveProfile());
        // 修改密码
        btnChangePwd.setOnClickListener(v -> showChangePasswordDialog());

        // 默认查看模式
        setEditMode(false);
        // 本地缓存填充
        fillFromSessionToCache();
        renderViewModeFromCache();
        renderEditModeFromCache();
        // 拉取服务器数据
        loadProfileFromServer();
    }

    private void bindViews() {
        btnBack = findViewById(R.id.btn_back);
        progressBar = findViewById(R.id.progress_bar);
        layoutViewMode = findViewById(R.id.layout_view_mode);
        layoutEditMode = findViewById(R.id.layout_edit_mode);

        tvName = findViewById(R.id.tv_name);
        tvPhone = findViewById(R.id.tv_phone);
        tvAge = findViewById(R.id.tv_age);
        tvGender = findViewById(R.id.tv_gender);
        tvBodyStatus = findViewById(R.id.tv_body_status);
        tvDiseaseStatus = findViewById(R.id.tv_disease_status);

        btnEditProfile = findViewById(R.id.btn_edit_profile);
        btnChangePwd = findViewById(R.id.btn_change_password);

        etName = findViewById(R.id.et_name);
        etAge = findViewById(R.id.et_age);
        etBodyStatus = findViewById(R.id.et_body_status);
        etDiseaseStatus = findViewById(R.id.et_disease_status);
        tvPhoneEdit = findViewById(R.id.tv_phone_edit);

        rgGender = findViewById(R.id.rg_gender);
        rbMale = findViewById(R.id.rb_male);
        rbFemale = findViewById(R.id.rb_female);

        btnSave = findViewById(R.id.btn_save_profile);
        btnCancel = findViewById(R.id.btn_cancel_edit);
    }

    /**
     * 切换查看/编辑模式
     */
    private void setEditMode(boolean editing) {
        layoutViewMode.setVisibility(editing ? View.GONE : View.VISIBLE);
        layoutEditMode.setVisibility(editing ? View.VISIBLE : View.GONE);
    }

    /**
     * 从本地Session读数据到缓存
     */
    private void fillFromSessionToCache() {
        if (session == null) return;
        cacheName = session.getUserName();
        cachePhone = session.getUserPhone();
        cacheAge = session.getUserAge();
        cacheGender = session.getUserGender();
        cacheBodyStatus = session.getBodyStatus();
        cacheDiseaseStatus = session.getDiseaseStatus();
    }

    /**
     * 渲染查看模式
     */
    private void renderViewModeFromCache() {
        tvName.setText(emptyAsDash(cacheName));
        tvPhone.setText(emptyAsDash(cachePhone));
        tvAge.setText(cacheAge <= 0 ? "--" : cacheAge + " 岁");
        tvGender.setText(cacheGender == 0 ? "男" : "女");
        tvBodyStatus.setText(emptyAsDefault(cacheBodyStatus, "未填写"));
        tvDiseaseStatus.setText(emptyAsDefault(cacheDiseaseStatus, "未填写"));
    }

    /**
     * 渲染编辑模式
     */
    private void renderEditModeFromCache() {
        etName.setText(cacheName);
        tvPhoneEdit.setText(emptyAsDash(cachePhone));
        etAge.setText(cacheAge <= 0 ? "" : String.valueOf(cacheAge));
        if (cacheGender == 0) {
            rbMale.setChecked(true);
        } else {
            rbFemale.setChecked(true);
        }
        etBodyStatus.setText(cacheBodyStatus);
        etDiseaseStatus.setText(cacheDiseaseStatus);
    }

    /**
     * 取消编辑时恢复数据
     */
    private void restoreEditFieldsFromCache() {
        renderEditModeFromCache();
    }

    /**
     * 空字符串转--
     */
    private String emptyAsDash(String s) {
        return (s == null || s.trim().isEmpty()) ? "--" : s;
    }

    /**
     * 空字符串转默认值
     */
    private String emptyAsDefault(String s, String def) {
        return (s == null || s.trim().isEmpty()) ? def : s;
    }

    /**
     * 从服务器拉取个人信息
     */
    private void loadProfileFromServer() {
        if (session == null) return;
        HttpUtil.get("/user/profile?userId=" + session.getUserId(), new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> Toast.makeText(ProfileActivity.this, "加载失败：网络异常", Toast.LENGTH_SHORT).show());
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (response.body() == null) return;
                String body = response.body().string();
                runOnUiThread(() -> {
                    try {
                        JSONObject obj = new JSONObject(body);
                        if (obj.getInt("code") == 200) {
                            JSONObject data = obj.getJSONObject("data");
                            cacheName = data.optString("name", "");
                            cachePhone = data.optString("phone", "");
                            cacheAge = data.optInt("age", 0);
                            cacheGender = data.optInt("gender", 0);
                            cacheBodyStatus = data.optString("bodyStatus", "");
                            cacheDiseaseStatus = data.optString("diseaseStatus", "");

                            renderViewModeFromCache();
                            renderEditModeFromCache();

                            // 同步本地Session
                            if (session != null) {
                                session.updateProfileLocal(cacheName, cacheAge, cacheGender, cacheBodyStatus, cacheDiseaseStatus);
                            }
                        } else {
                            Toast.makeText(ProfileActivity.this, "加载失败：" + obj.optString("msg"), Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        Toast.makeText(ProfileActivity.this, "数据解析异常", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    /**
     * 保存个人信息
     */
    private void saveProfile() {
        String name = etName.getText().toString().trim();
        String ageStr = etAge.getText().toString().trim();
        int gender = (rgGender.getCheckedRadioButtonId() == R.id.rb_male) ? 0 : 1;
        String bodyStatus = etBodyStatus.getText().toString().trim();
        String diseaseStatus = etDiseaseStatus.getText().toString().trim();

        // 校验
        if (TextUtils.isEmpty(name)) {
            Toast.makeText(this, "姓名不能为空", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(ageStr)) {
            Toast.makeText(this, "请输入年龄", Toast.LENGTH_SHORT).show();
            return;
        }
        // 年龄数字异常捕获
        int age;
        try {
            age = Integer.parseInt(ageStr);
            if (age <= 0 || age > 150) {
                Toast.makeText(this, "请输入合法年龄", Toast.LENGTH_SHORT).show();
                return;
            }
        } catch (NumberFormatException e) {
            Toast.makeText(this, "年龄必须为数字", Toast.LENGTH_SHORT).show();
            return;
        }

        // 加载状态
        progressBar.setVisibility(View.VISIBLE);
        btnSave.setEnabled(false);

        // 构造参数
        JSONObject json = new JSONObject();
        try {
            json.put("userId", session.getUserId());
            json.put("name", name);
            json.put("age", age);
            json.put("gender", gender);
            json.put("bodyStatus", bodyStatus);
            json.put("diseaseStatus", diseaseStatus);
        } catch (Exception e) {
            e.printStackTrace();
        }

        HttpUtil.post("/user/updateProfile", json.toString(), new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    btnSave.setEnabled(true);
                    Toast.makeText(ProfileActivity.this, "网络错误", Toast.LENGTH_LONG).show();
                });
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (response.body() == null) {
                    runOnUiThread(() -> {
                        progressBar.setVisibility(View.GONE);
                        btnSave.setEnabled(true);
                        Toast.makeText(ProfileActivity.this, "服务器异常", Toast.LENGTH_SHORT).show();
                    });
                    return;
                }
                String body = response.body().string();
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    btnSave.setEnabled(true);
                    try {
                        JSONObject obj = new JSONObject(body);
                        if (obj.getInt("code") == 200) {
                            // 更新缓存
                            cacheName = name;
                            cacheAge = age;
                            cacheGender = gender;
                            cacheBodyStatus = bodyStatus;
                            cacheDiseaseStatus = diseaseStatus;

                            if (session != null) {
                                session.updateProfileLocal(cacheName, cacheAge, cacheGender, cacheBodyStatus, cacheDiseaseStatus);
                            }

                            renderViewModeFromCache();
                            setEditMode(false);
                            Toast.makeText(ProfileActivity.this, "保存成功", Toast.LENGTH_LONG).show();
                        } else {
                            Toast.makeText(ProfileActivity.this, obj.optString("msg", "保存失败"), Toast.LENGTH_LONG).show();
                        }
                    } catch (Exception e) {
                        Toast.makeText(ProfileActivity.this, "保存失败：数据异常", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    /**
     * 修改密码弹窗
     */
    private void showChangePasswordDialog() {
        View view = View.inflate(this, R.layout.dialog_confirm_delete, null);

        TextView tvTitle = view.findViewById(R.id.tv_title);
        TextView tvMessage = view.findViewById(R.id.tv_message);
        Button btnCancel = view.findViewById(R.id.btn_cancel);
        Button btnConfirm = view.findViewById(R.id.btn_confirm);

        tvTitle.setText("修改密码");
        tvMessage.setVisibility(View.GONE);

        LinearLayout contentLayout = (LinearLayout) tvMessage.getParent();
        LinearLayout inputLayout = new LinearLayout(this);
        inputLayout.setOrientation(LinearLayout.VERTICAL);
        inputLayout.setPadding(0, 20, 0, 20);

        // 旧密码
        TextView tvOldLabel = new TextView(this);
        tvOldLabel.setText("旧密码");
        tvOldLabel.setTextSize(32f);
        tvOldLabel.setTextColor(ContextCompat.getColor(this, R.color.text_dark));
        tvOldLabel.setTypeface(null, Typeface.BOLD);

        EditText etOld = new EditText(this);
        etOld.setHint("请输入旧密码");
        etOld.setHintTextColor(ContextCompat.getColor(this, R.color.text_hint));
        etOld.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        etOld.setTextSize(28f);
        etOld.setTextColor(ContextCompat.getColor(this, R.color.text_dark));
        etOld.setBackgroundResource(R.drawable.bg_input);
        etOld.setPadding(20, 16, 20, 16);
        etOld.setMinHeight(80);

        // 新密码
        TextView tvNewLabel = new TextView(this);
        tvNewLabel.setText("新密码（至少6位）");
        tvNewLabel.setTextSize(32f);
        tvNewLabel.setTextColor(ContextCompat.getColor(this, R.color.text_dark));
        tvNewLabel.setTypeface(null, Typeface.BOLD);
        tvNewLabel.setPadding(0, 16, 0, 0);

        EditText etNew = new EditText(this);
        etNew.setHint("请输入新密码");
        etNew.setHintTextColor(ContextCompat.getColor(this, R.color.text_hint));
        etNew.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        etNew.setTextSize(28f);
        etNew.setTextColor(ContextCompat.getColor(this, R.color.text_dark));
        etNew.setBackgroundResource(R.drawable.bg_input);
        etNew.setPadding(20, 16, 20, 16);
        etNew.setMinHeight(80);

        inputLayout.addView(tvOldLabel);
        inputLayout.addView(etOld);
        inputLayout.addView(tvNewLabel);
        inputLayout.addView(etNew);

        int titleIndex = contentLayout.indexOfChild(tvTitle);
        contentLayout.addView(inputLayout, titleIndex + 1);

        btnCancel.setText("取消");
        btnConfirm.setText("确认");

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(view)
                .setCancelable(false)
                .create();

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnConfirm.setOnClickListener(v -> {
            String oldPwd = etOld.getText().toString().trim();
            String newPwd = etNew.getText().toString().trim();

            if (TextUtils.isEmpty(oldPwd)) {
                Toast.makeText(this, "请输入旧密码", Toast.LENGTH_SHORT).show();
                return;
            }
            if (newPwd.length() < 6) {
                Toast.makeText(this, "新密码至少6位", Toast.LENGTH_SHORT).show();
                return;
            }

            dialog.dismiss();
            doChangePassword(oldPwd, newPwd);
        });

        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setLayout(
                    (int) (getResources().getDisplayMetrics().widthPixels * 0.92),
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
    }

    /**
     * 执行修改密码
     */
    private void doChangePassword(String oldPwd, String newPwd) {
        if (session == null) return;
        progressBar.setVisibility(View.VISIBLE);
        btnChangePwd.setEnabled(false);

        JSONObject json = new JSONObject();
        try {
            json.put("userId", session.getUserId());
            json.put("oldPassword", oldPwd);
            json.put("newPassword", newPwd);
        } catch (Exception e) {
            e.printStackTrace();
        }

        HttpUtil.post("/user/changePassword", json.toString(), new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    btnChangePwd.setEnabled(true);
                    Toast.makeText(ProfileActivity.this, "网络错误", Toast.LENGTH_LONG).show();
                });
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (response.body() == null) {
                    runOnUiThread(() -> {
                        progressBar.setVisibility(View.GONE);
                        btnChangePwd.setEnabled(true);
                        Toast.makeText(ProfileActivity.this, "服务器异常", Toast.LENGTH_SHORT).show();
                    });
                    return;
                }
                String body = response.body().string();
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    btnChangePwd.setEnabled(true);
                    try {
                        JSONObject obj = new JSONObject(body);
                        String msg = obj.optString("msg", "操作失败");
                        Toast.makeText(ProfileActivity.this, msg, Toast.LENGTH_LONG).show();
                        if (obj.getInt("code") == 200) {
                            // 修改成功，登出
                            if (session != null) {
                                session.logout();
                            }
                            finish();
                        }
                    } catch (Exception e) {
                        Toast.makeText(ProfileActivity.this, "解析异常", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    /**
     * 光标颜色（可选保留）
     */
    private void setEditTextCursorColor(EditText editText, int colorRes) {
        try {
            Field fCursorDrawableRes = TextView.class.getDeclaredField("mCursorDrawableRes");
            fCursorDrawableRes.setAccessible(true);
            int mCursorDrawableRes = fCursorDrawableRes.getInt(editText);
            Field fEditor = TextView.class.getDeclaredField("mEditor");
            fEditor.setAccessible(true);
            Object editor = fEditor.get(editText);
            Class<?> clazz = editor.getClass();
            Field fCursorDrawable = clazz.getDeclaredField("mCursorDrawable");
            fCursorDrawable.setAccessible(true);
            Drawable[] drawables = new Drawable[2];
            drawables[0] = ContextCompat.getDrawable(editText.getContext(), mCursorDrawableRes);
            drawables[1] = ContextCompat.getDrawable(editText.getContext(), mCursorDrawableRes);
            if (drawables[0] != null) {
                drawables[0].setColorFilter(ContextCompat.getColor(editText.getContext(), colorRes), PorterDuff.Mode.SRC_IN);
            }
            if (drawables[1] != null) {
                drawables[1].setColorFilter(ContextCompat.getColor(editText.getContext(), colorRes), PorterDuff.Mode.SRC_IN);
            }
            fCursorDrawable.set(editor, drawables);
        } catch (Exception ignored) {}
    }
}