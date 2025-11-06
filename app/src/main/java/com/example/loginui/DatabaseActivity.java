package com.example.loginui;

import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.example.loginui.db.AppDatabase;
import com.example.loginui.db.User;
import com.example.loginui.db.UserDao;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DatabaseActivity extends AppCompatActivity {

    private EditText etUsername; // 按需求移除了密码输入框，仅保留用户名
    private Button btnAddUser, btnDeleteUser, btnUpdateUser, btnListAllUsers;
    private TextView tvUserList;
    private AppDatabase db;
    private UserDao userDao;
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_database);

        etUsername = findViewById(R.id.etUsername);
        btnAddUser = findViewById(R.id.btnAddUser);
        btnDeleteUser = findViewById(R.id.btnDeleteUser);
        btnUpdateUser = findViewById(R.id.btnUpdateUser);
        btnListAllUsers = findViewById(R.id.btnListAllUsers);
        tvUserList = findViewById(R.id.tvUserList);

        // 复用全局单例数据库
        db = AppDatabase.getDatabase(getApplicationContext());
        userDao = db.userDao();

        btnAddUser.setOnClickListener(v -> promptForPasswordAndExecute(this::addUserWithPassword));
        btnDeleteUser.setOnClickListener(v -> deleteUser());
        btnUpdateUser.setOnClickListener(v -> promptForPasswordAndExecute(this::updateUserWithPassword));
        btnListAllUsers.setOnClickListener(v -> listAllUsers());
    }

    // 弹窗输入密码，并回调返回用户输入的密码（非空）
    private void promptForPasswordAndExecute(PasswordCallback callback) {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(getString(R.string.input_password))
                .setView(input)
                .setPositiveButton(getString(R.string.ok), (d, which) -> {
                    String pwd = input.getText().toString().trim();
                    if (pwd.isEmpty()) {
                        Toast.makeText(DatabaseActivity.this, getString(R.string.password_empty), Toast.LENGTH_SHORT).show();
                        return;
                    }
                    callback.onPasswordEntered(pwd);
                })
                .setNegativeButton(getString(R.string.cancel), (d, which) -> d.dismiss())
                .create();
        dialog.show();
    }

    private interface PasswordCallback {
        void onPasswordEntered(String password);
    }

    // 添加用户（带密码）
    private void addUserWithPassword(String password) {
        String username = etUsername.getText().toString().trim();
        if (username.isEmpty()) {
            Toast.makeText(this, getString(R.string.hint_username) + getString(R.string.password_empty), Toast.LENGTH_SHORT).show();
            return;
        }
        executorService.execute(() -> {
            User existing = userDao.getUserByUsername(username);
            if (existing != null) {
                runOnUiThread(() -> Toast.makeText(DatabaseActivity.this, getString(R.string.user_exists), Toast.LENGTH_SHORT).show());
                return;
            }
            User user = new User();
            user.username = username;
            user.password = password;
            userDao.insertUser(user);
            runOnUiThread(() -> {
                Toast.makeText(DatabaseActivity.this, getString(R.string.user_added), Toast.LENGTH_SHORT).show();
                listAllUsers();
            });
        });
    }

    // 删除指定用户名用户
    private void deleteUser() {
        String username = etUsername.getText().toString().trim();
        if (username.isEmpty()) {
            Toast.makeText(this, getString(R.string.hint_username) + getString(R.string.password_empty), Toast.LENGTH_SHORT).show();
            return;
        }
        executorService.execute(() -> {
            userDao.deleteUserByUsername(username);
            runOnUiThread(() -> {
                Toast.makeText(DatabaseActivity.this, getString(R.string.user_deleted), Toast.LENGTH_SHORT).show();
                listAllUsers();
            });
        });
    }

    // 更新指定用户名用户的密码
    private void updateUserWithPassword(String password) {
        String username = etUsername.getText().toString().trim();
        if (username.isEmpty()) {
            Toast.makeText(this, getString(R.string.hint_username) + getString(R.string.password_empty), Toast.LENGTH_SHORT).show();
            return;
        }
        executorService.execute(() -> {
            User existing = userDao.getUserByUsername(username);
            if (existing == null) {
                runOnUiThread(() -> Toast.makeText(DatabaseActivity.this, getString(R.string.user_not_found), Toast.LENGTH_SHORT).show());
                return;
            }
            userDao.updateUserPassword(username, password);
            runOnUiThread(() -> {
                Toast.makeText(DatabaseActivity.this, getString(R.string.user_updated), Toast.LENGTH_SHORT).show();
                listAllUsers();
            });
        });
    }

    // 列表：用户名为空则显示全部，否则仅显示匹配用户
    private void listAllUsers() {
        String username = etUsername.getText().toString().trim();
        executorService.execute(() -> {
            StringBuilder sb = new StringBuilder();
            if (username.isEmpty()) {
                List<User> users = userDao.getAllUsers();
                if (users.isEmpty()) {
                    sb.append(getString(R.string.no_users));
                } else {
                    sb.append(getString(R.string.all_users_prefix)).append('\n');
                    for (User user : users) {
                        sb.append("ID: ").append(user.id)
                                .append("，用户名: ").append(user.username)
                                .append("，密码: ").append(user.password).append('\n');
                    }
                }
            } else {
                User user = userDao.getUserByUsername(username);
                if (user == null) {
                    sb.append(getString(R.string.user_not_found)).append(username);
                } else {
                    sb.append(getString(R.string.user_label)).append('\n')
                            .append("ID: ").append(user.id)
                            .append("，用户名: ").append(user.username)
                            .append("，密码: ").append(user.password).append('\n');
                }
            }
            final String out = sb.toString();
            runOnUiThread(() -> tvUserList.setText(out));
        });
    }
}
