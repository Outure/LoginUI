package com.example.loginui;

import android.animation.ObjectAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;

import com.example.loginui.db.AppDatabase;
import com.example.loginui.db.User;
import com.example.loginui.db.UserDao;
import com.google.android.material.bottomsheet.BottomSheetDialog;

/**
 * 登录首页
 * 功能：账号密码登录、表单校验、密码显示/隐藏、底部“更多”菜单、跳转到用户页面/设置/数据库。
 */
public class MainActivity extends BaseActivity {

    // 输入与按钮
    private EditText user;
    private EditText password;
    private ImageButton btnClearUsername;
    private ImageButton btnClearPassword;
    private ImageButton btnShowPassword;
    private Button btnLogin;
    private CheckBox checkBox;

    // 底部功能按钮
    private ImageButton btnPhoneLogin;
    private ImageButton btnEmailLogin;
    private ImageButton btnRegister;
    private ImageButton btnMore;

    // 其他
    private boolean isPasswordVisible = false;
    private BottomSheetDialog bottomSheetDialog;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 绑定控件
        user = findViewById(R.id.et_username);
        password = findViewById(R.id.et_password);
        btnClearUsername = findViewById(R.id.btn_clear_username);
        btnClearPassword = findViewById(R.id.btn_clear_password);
        btnShowPassword = findViewById(R.id.btn_show_password);
        btnLogin = findViewById(R.id.btn_login);
        checkBox = findViewById(R.id.cb_agreement);

        btnPhoneLogin = findViewById(R.id.btn_phone_login);
        btnEmailLogin = findViewById(R.id.btn_email_login);
        btnRegister = findViewById(R.id.btn_register);
        btnMore = findViewById(R.id.btn_more);

        // 文本变化：控制清除/显示密码按钮与登录按钮状态
        user.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                btnClearUsername.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
                updateLoginButtonState();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        password.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                boolean hasText = s.length() > 0;
                btnClearPassword.setVisibility(hasText ? View.VISIBLE : View.GONE);
                btnShowPassword.setVisibility(hasText ? View.VISIBLE : View.GONE);
                updateLoginButtonState();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        // 基本点击事件
        btnClearUsername.setOnClickListener(v -> user.setText(""));
        btnClearPassword.setOnClickListener(v -> password.setText(""));
        btnShowPassword.setOnClickListener(v -> togglePasswordVisibility());
        btnLogin.setOnClickListener(v -> handleLogin());

        // 底部快捷按钮
        btnPhoneLogin.setOnClickListener(v -> showCustomToast("手机号登录"));
        btnEmailLogin.setOnClickListener(v -> showCustomToast("邮箱登录"));
        btnRegister.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, RegisterActivity.class);
            startActivity(intent);
        });

        // 初始化“更多”底部菜单
        initBottomSheet();
        btnMore.setOnClickListener(v -> bottomSheetDialog.show());

        // 首次刷新登录按钮状态
        updateLoginButtonState();
    }

    /**
     * 初始化底部“更多”菜单
     */
    private void initBottomSheet() {
        ViewGroup contentParent = findViewById(android.R.id.content);
        View bottomSheetView = LayoutInflater.from(this).inflate(R.layout.bottom_sheet_more, contentParent, false);
        bottomSheetDialog = new BottomSheetDialog(this, R.style.BottomSheetDialogTheme);
        // 菜单项点击事件
        bottomSheetDialog.setContentView(bottomSheetView);

        // 列表数据
        String[] moreItems = {"忘记密码", "重置密码", "问题反馈", "字体设置", "数据库"};
        ListView listView = bottomSheetView.findViewById(R.id.list_more);
        listView.setClipToOutline(true);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.list_item_more, R.id.text1, moreItems);
        listView.setAdapter(adapter);

        listView.setOnItemClickListener((parent, view, position, id) -> {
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
                    // 字体设置
                    startActivity(new Intent(MainActivity.this, FontSettingsActivity.class));
                    break;
                case 4:
                    // 数据库演示
                    startActivity(new Intent(MainActivity.this, DatabaseActivity.class));
                    break;
            }
        });
    }

    /**
     * 切换密码显示/隐藏
     */
    private void togglePasswordVisibility() {
        if (isPasswordVisible) {
            password.setTransformationMethod(PasswordTransformationMethod.getInstance());
            btnShowPassword.setImageResource(R.drawable.ic_visibility);
            isPasswordVisible = false;
        } else {
            password.setTransformationMethod(HideReturnsTransformationMethod.getInstance());
            btnShowPassword.setImageResource(R.drawable.ic_visibility_off);
            isPasswordVisible = true;
        }
        password.setSelection(password.getText().length());
    }

    /**
     * 更新登录按钮选中态（用于状态样式）
     */
    private void updateLoginButtonState() {
        String u = user.getText().toString().trim();
        String p = password.getText().toString().trim();
        boolean hasInput = !u.isEmpty() && !p.isEmpty();
        btnLogin.setSelected(hasInput);
    }

    /**
     * 处理登录：校验表单、检查协议勾选、查询数据库、成功后跳转用户页
     */
    private void handleLogin() {
        String username = user.getText().toString().trim();
        String passwordText = password.getText().toString().trim();

        if (username.isEmpty() && passwordText.isEmpty()) { showCustomToast("请输入账号和密码"); return; }
        if (username.isEmpty()) { showCustomToast("请输入账号"); return; }
        if (passwordText.isEmpty()) { showCustomToast("请输入密码"); return; }
        if (!checkBox.isChecked()) { shakeView(checkBox); return; }

        new Thread(() -> {
            AppDatabase db = AppDatabase.getDatabase(getApplicationContext());
            UserDao userDao = db.userDao();
            User userFromDb = userDao.getUserByUsername(username);
            runOnUiThread(() -> {
                if (userFromDb != null && passwordText.equals(userFromDb.password)) {
                    showSuccessToast("登录成功");
                    Intent intent = new Intent(MainActivity.this, UserActivity.class);
                    intent.putExtra("username", username);
                    startActivity(intent);
                } else {
                    showCustomToast("账号或密码错误");
                }
            });
        }).start();
    }

    /**
     * 显示统一样式的提示 Toast
     */
    private void showCustomToast(String message) {
        LayoutInflater inflater = getLayoutInflater();
        ViewGroup parent = findViewById(android.R.id.content);
        View layout = inflater.inflate(R.layout.custom_toast, parent, false);

        TextView text = layout.findViewById(R.id.tv_toast_message);
        text.setText(message);
        try {
            int savedColor = FontUtils.getSavedFontColor(this);
            float savedSize = FontUtils.getSavedFontSp(this);
            float scaleFactor = savedSize / FontUtils.BASE_SP;
            float toastBaseSp = 14f;
            text.setTextColor(savedColor);
            text.setTextSize(TypedValue.COMPLEX_UNIT_SP, toastBaseSp * scaleFactor);
        } catch (Exception ignored) {}

        Toast toast = new Toast(getApplicationContext());
        toast.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.TOP, 0, 200);
        toast.setDuration(Toast.LENGTH_SHORT);
        toast.setView(layout);
        toast.show();
    }

    /**
     * 显示成功样式的提示 Toast（带成功图标）
     */
    private void showSuccessToast(String message) {
        LayoutInflater inflater = getLayoutInflater();
        View layout = inflater.inflate(R.layout.custom_toast, findViewById(android.R.id.content), false);
        TextView text = layout.findViewById(R.id.tv_toast_message);
        text.setText(message);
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

    /**
     * 轻微抖动效果，用于提示（如未勾选协议）
     */
    private void shakeView(View view) {
        ObjectAnimator animator = ObjectAnimator.ofFloat(view, "translationX", 0, 25, -25, 25, -25, 15, -15, 6, -6, 0);
        animator.setDuration(600);
        animator.start();
    }
}
