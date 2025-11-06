package com.example.loginui;

import android.animation.ObjectAnimator;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ListView;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;
import android.util.TypedValue;
import android.util.Log;
import android.content.Intent;
import android.widget.ImageView;

import androidx.activity.EdgeToEdge;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.loginui.db.AppDatabase;
import com.example.loginui.db.User;
import com.example.loginui.db.UserDao;
import com.google.android.material.bottomsheet.BottomSheetDialog;

/**
 * 用户注册界面
 * 功能：用户注册、密码确认、输入验证、跳转字体设置
 */
public class RegisterActivity extends BaseActivity {

    // 输入框控件
    private EditText etUsername, etPhone, etPassword, etConfirmPassword;
    // 注册按钮
    private Button btnRegister;
    // 清除按钮
    private ImageButton btnClearUsername, btnClearPhone, btnClearPassword, btnClearConfirmPassword;
    // 密码显示切换按钮
    private ImageButton btnShowPassword, btnShowConfirmPassword;
    // 底部操作按钮
    private ImageButton btnQQRegister, btnWechatRegister, btnEmailRegister, btnMore;
    // 返回按钮
    private ImageButton btnBack;
    // 密码可见性标志
    private boolean isPasswordVisible = false;
    private boolean isConfirmPasswordVisible = false;
    // 用户协议勾选框
    private CheckBox checkBox;
    // 底部弹出菜单
    private BottomSheetDialog bottomSheetDialog;

    // 注册页面专用的文本标签（动态查找以避免静态lint错误）
    private TextView tvQqLabel, tvWechatLabel, tvEmailRegisterLabel, tvMoreLabel;

    // 字体变化监听器
    private FontUtils.OnFontChangeListener fontListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_register);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // 初始化控件
        etUsername = findViewById(R.id.et_username);
        etPhone = findViewById(R.id.et_phone);
        etPassword = findViewById(R.id.et_password);
        etConfirmPassword = findViewById(R.id.et_confirm_password);
        btnRegister = findViewById(R.id.btn_register);

        btnClearUsername = findViewById(R.id.btn_clear_username);
        btnClearPhone = findViewById(R.id.btn_clear_phone);
        btnClearPassword = findViewById(R.id.btn_clear_password);
        btnClearConfirmPassword = findViewById(R.id.btn_clear_confirm_password);

        btnShowPassword = findViewById(R.id.btn_show_password);
        btnShowConfirmPassword = findViewById(R.id.btn_show_confirm_password);

        btnBack = findViewById(R.id.btn_back);
        checkBox = findViewById(R.id.cb_agreement);

        // 初始化底部按钮
        btnQQRegister = findViewById(R.id.btn_qq_register);
        btnWechatRegister = findViewById(R.id.btn_wechat_register);
        btnEmailRegister = findViewById(R.id.btn_register_icon);
        btnMore = findViewById(R.id.btn_more);
        // 注册字体变化监听器，设置改变时更新页面
        // find the TextView labels we will update (only these) using dynamic lookup - this avoids static lint errors
        int idQq = getResources().getIdentifier("tv_qq_label", "id", getPackageName());
        if (idQq != 0) tvQqLabel = findViewById(idQq);
        int idWechat = getResources().getIdentifier("tv_wechat_label", "id", getPackageName());
        if (idWechat != 0) tvWechatLabel = findViewById(idWechat);
        int idEmail = getResources().getIdentifier("tv_email_register_label", "id", getPackageName());
        if (idEmail != 0) tvEmailRegisterLabel = findViewById(idEmail);
        int idMore = getResources().getIdentifier("tv_more_label", "id", getPackageName());
        if (idMore != 0) tvMoreLabel = findViewById(idMore);
        // 菜单列表项数据
        applySavedFontSettings();

        // Register listener so register page updates when settings change
        fontListener = () -> runOnUiThread(this::applySavedFontSettings);
        FontUtils.addOnFontChangeListener(fontListener);

        // 初始化 BottomSheetDialog
        ViewGroup parent = (ViewGroup) findViewById(android.R.id.content);
        View bottomSheetView = getLayoutInflater().inflate(R.layout.bottom_sheet_more, parent, false);
        bottomSheetDialog = new BottomSheetDialog(this, R.style.BottomSheetDialogTheme);
        bottomSheetDialog.setContentView(bottomSheetView);

        // 列表数据
        // Add a "字体设置" item and handle navigation to FontSettingsActivity
        String[] moreItems = {"忘记密码", "重置密码", "问题反馈", "字体设置"};
        ListView listView = bottomSheetView.findViewById(R.id.list_more);
        listView.setClipToOutline(true);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.list_item_more, R.id.text1, moreItems);
        listView.setAdapter(adapter);

        listView.setOnItemClickListener((parentView, view, position, id) -> {
            bottomSheetDialog.dismiss();
            switch (position) {
                case 0:
                    showCustomToast("忘记密码");
                    break;
                case 1:
                    showCustomToast("重置密码");
                    break;
                case 2:
                    showCustomToast("问题反馈");
                    break;
                case 3:
                    // 跳转到字体设置页面
                    Intent intent = new Intent(RegisterActivity.this, FontSettingsActivity.class);
                    startActivity(intent);
                    break;
            }
        });

        btnMore.setOnClickListener(v -> bottomSheetDialog.show());

        setupTextWatchers();
        setupClickListeners();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            if (fontListener != null) FontUtils.removeOnFontChangeListener(fontListener);
        } catch (Exception ignored) {}
    }

    // Apply saved font size/color to register page TextViews only (do NOT touch the CheckBox text or EditText hints)
    private void applySavedFontSettings() {
        try {
            float savedSize = FontUtils.getSavedFontSp(this);
            int savedColor = FontUtils.getSavedFontColor(this);
            float scaleFactor = savedSize / FontUtils.BASE_SP;
            float baseLabelSp = 12f;
            float labelSp = baseLabelSp * scaleFactor;

            if (tvQqLabel != null) {
                tvQqLabel.setTextColor(savedColor);
                tvQqLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, labelSp);
            }
            if (tvWechatLabel != null) {
                tvWechatLabel.setTextColor(savedColor);
                tvWechatLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, labelSp);
            }
            if (tvEmailRegisterLabel != null) {
                tvEmailRegisterLabel.setTextColor(savedColor);
                tvEmailRegisterLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, labelSp);
            }
            if (tvMoreLabel != null) {
                tvMoreLabel.setTextColor(savedColor);
                tvMoreLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, labelSp);
            }
            // do NOT change checkBox textColor or EditText hint colors
        } catch (Exception e) {
            Log.e("RegisterActivity", "applySavedFontSettings error", e);
        }
    }

    private void setupTextWatchers() {
        // 用户名输入框监听器
        etUsername.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                btnClearUsername.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
                updateRegisterButtonState();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        // 手机号输入框监听器
        etPhone.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                btnClearPhone.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
                updateRegisterButtonState();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        // 密码输入框监听器
        etPassword.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                boolean hasText = s.length() > 0;
                btnClearPassword.setVisibility(hasText ? View.VISIBLE : View.GONE);
                btnShowPassword.setVisibility(hasText ? View.VISIBLE : View.GONE);
                updateRegisterButtonState();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        // 确认密码输入框监听器
        etConfirmPassword.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                boolean hasText = s.length() > 0;
                btnClearConfirmPassword.setVisibility(hasText ? View.VISIBLE : View.GONE);
                btnShowConfirmPassword.setVisibility(hasText ? View.VISIBLE : View.GONE);
                updateRegisterButtonState();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void setupClickListeners() {
        // 返回按钮点击事件
        btnBack.setOnClickListener(v -> finish());

        // 清除按钮点击事件
        btnClearUsername.setOnClickListener(v -> etUsername.setText(""));
        btnClearPhone.setOnClickListener(v -> etPhone.setText(""));
        btnClearPassword.setOnClickListener(v -> etPassword.setText(""));
        btnClearConfirmPassword.setOnClickListener(v -> etConfirmPassword.setText(""));

        // 显示密码按钮点击事件
        btnShowPassword.setOnClickListener(v -> togglePasswordVisibility());
        btnShowConfirmPassword.setOnClickListener(v -> toggleConfirmPasswordVisibility());

        // 注册按钮点击事件
        btnRegister.setOnClickListener(v -> handleRegister());

        // 底部按钮点击事件
        btnQQRegister.setOnClickListener(v -> showCustomToast("QQ注册"));
        btnWechatRegister.setOnClickListener(v -> showCustomToast("微信注册"));
        btnEmailRegister.setOnClickListener(v -> showCustomToast("邮箱注册"));
    }

    private void togglePasswordVisibility() {
        if (isPasswordVisible) {
            etPassword.setTransformationMethod(PasswordTransformationMethod.getInstance());
            btnShowPassword.setImageResource(R.drawable.ic_visibility);
            isPasswordVisible = false;
        } else {
            etPassword.setTransformationMethod(HideReturnsTransformationMethod.getInstance());
            btnShowPassword.setImageResource(R.drawable.ic_visibility_off);
            isPasswordVisible = true;
        }
        etPassword.setSelection(etPassword.getText().length());
    }

    private void toggleConfirmPasswordVisibility() {
        if (isConfirmPasswordVisible) {
            etConfirmPassword.setTransformationMethod(PasswordTransformationMethod.getInstance());
            btnShowConfirmPassword.setImageResource(R.drawable.ic_visibility);
            isConfirmPasswordVisible = false;
        } else {
            etConfirmPassword.setTransformationMethod(HideReturnsTransformationMethod.getInstance());
            btnShowConfirmPassword.setImageResource(R.drawable.ic_visibility_off);
            isConfirmPasswordVisible = true;
        }
        etConfirmPassword.setSelection(etConfirmPassword.getText().length());
    }

    private void updateRegisterButtonState() {
        String username = etUsername.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        String confirmPassword = etConfirmPassword.getText().toString().trim();

        boolean hasAllInput = !username.isEmpty() && !phone.isEmpty() && !password.isEmpty() && !confirmPassword.isEmpty();
        btnRegister.setSelected(hasAllInput);
    }

    private void handleRegister() {
        String username = etUsername.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        String confirmPassword = etConfirmPassword.getText().toString().trim();

        // 输入验证
        if (username.isEmpty()) {
            showCustomToast("请输入用户名");
            return;
        }
        if (phone.isEmpty()) {
            showCustomToast("请输入手机号");
            return;
        }
        if (password.isEmpty()) {
            showCustomToast("请输入密码");
            return;
        }
        if (confirmPassword.isEmpty()) {
            showCustomToast("请确认密码");
            return;
        }
        if (!password.equals(confirmPassword)) {
            showCustomToast("两次密码输入不一致");
            return;
        }

        if (!checkBox.isChecked()) {
            shakeView(checkBox);
            return;
        }

        new Thread(() -> {
            AppDatabase db = AppDatabase.getDatabase(getApplicationContext());
            UserDao userDao = db.userDao();
            User existingUser = userDao.getUserByUsername(username);
            if (existingUser == null) {
                User newUser = new User();
                newUser.username = username;
                newUser.password = password;
                userDao.insertUser(newUser);
                runOnUiThread(() -> {
                    showSuccessToast("注册成功");
                    Intent resultIntent = new Intent();
                    resultIntent.putExtra("username", username);
                    setResult(RESULT_OK, resultIntent);
                    finish(); // 关闭注册页面
                });
            } else {
                runOnUiThread(() -> showCustomToast("用户名已存在"));
            }
        }).start();
    }

    private void showCustomToast(String message) {
        LayoutInflater inflater = getLayoutInflater();
        View layout = inflater.inflate(R.layout.custom_toast, findViewById(android.R.id.content), false);
        TextView text = layout.findViewById(R.id.tv_toast_message);
        text.setText(message);
        try {
            int savedColor = FontUtils.getSavedFontColor(this);
            float savedSize = FontUtils.getSavedFontSp(this);
            float scaleFactor = savedSize / FontUtils.BASE_SP;
            text.setTextColor(savedColor);
            text.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f * scaleFactor);
        } catch (Exception ignored) {}

        Toast toast = new Toast(getApplicationContext());
        toast.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.TOP, 0, 200);
        toast.setDuration(Toast.LENGTH_SHORT);
        toast.setView(layout);
        toast.show();
    }

    private void showSuccessToast(String message) {
        LayoutInflater inflater = getLayoutInflater();
        View layout = inflater.inflate(R.layout.custom_toast, findViewById(android.R.id.content), false);
        TextView text = layout.findViewById(R.id.tv_toast_message);
        text.setText(message);
        // set success icon
        ImageView icon = layout.findViewById(R.id.iv_toast_icon);
        if (icon != null) icon.setImageResource(R.drawable.ic_success);
        try {
            int savedColor = FontUtils.getSavedFontColor(this);
            float savedSize = FontUtils.getSavedFontSp(this);
            float scaleFactor = savedSize / FontUtils.BASE_SP;
            text.setTextColor(savedColor);
            text.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f * scaleFactor);
        } catch (Exception ignored) {}
        Toast toast = new Toast(getApplicationContext());
        toast.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.TOP, 0, 200);
        toast.setDuration(Toast.LENGTH_SHORT);
        toast.setView(layout);
        toast.show();
    }

    private void shakeView(View view) {
        ObjectAnimator animator = ObjectAnimator.ofFloat(view, "translationX", 0, 25, -25, 25, -25, 15, -15, 6, -6, 0);
        animator.setDuration(600);
        animator.start();
    }
}
