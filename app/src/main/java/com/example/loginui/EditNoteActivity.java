package com.example.loginui;

import android.os.Bundle;
import android.os.Handler;
import android.util.TypedValue;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import android.text.TextWatcher;
import android.text.Editable;

import androidx.annotation.Nullable;
import androidx.appcompat.widget.Toolbar;

import com.example.loginui.db.AppDatabase;
import com.example.loginui.db.Note;
import com.example.loginui.db.NoteDao;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * 日记编辑界面
 * 功能：新建日记、编辑日记、删除日记、保存日记
 */
public class EditNoteActivity extends BaseActivity {
    // 标题和内容输入框
    private EditText etTitle, etContent;
    // 保存和删除按钮
    private Button btnSave, btnDelete;
    // 日期显示文本
    private TextView tvDate;
    // 当前用户名
    private String username;
    // 当前编辑的日记对象
    private Note currentNote;
    // 是否为编辑模式
    private boolean isEditMode = false;

    // 实时更新时间相关
    private Handler timeHandler;
    private Runnable timeRunnable;
    private static final long TIME_UPDATE_INTERVAL = 1000; // 1秒更新一次
    // 中国时区格式化器
    private SimpleDateFormat chinaDateFormat;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_note);

        // 初始化中国时区日期格式化器
        initChinaDateFormat();

        // 初始化视图
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        etTitle = findViewById(R.id.et_note_title);
        etContent = findViewById(R.id.et_note_content);
        btnSave = findViewById(R.id.btn_save_note);
        btnDelete = findViewById(R.id.btn_delete_note);
        tvDate = findViewById(R.id.tv_current_date);

        // 应用字体设置到输入框和日期等
        applyFontSettings();

        // 从Intent获取用户名
        username = getIntent().getStringExtra("username");

        // 初始化实时更新时间
        initRealTimeUpdate();

        // 新建模式下显示"创建于"时间
        String now = formatNow();
        if (tvDate != null) tvDate.setText("创建于: " + now);

        // 判断是否为编辑现有日记
        int noteId = getIntent().getIntExtra("note_id", -1);
        if (noteId != -1) {
            isEditMode = true;
            loadNote(noteId);
            btnDelete.setVisibility(Button.VISIBLE);
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle("编辑日记");
            }
        } else {
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle("新建日记");
            }
        }

        // 点击保存
        btnSave.setOnClickListener(v -> saveNote());

        // 点击删除（仅编辑模式显示）
        btnDelete.setOnClickListener(v -> deleteNote());

        // 实时更新时间显示：监听标题与内容输入
        setupRealtimeEditTime();
    }

    /**
     * 初始化中国时区日期格式化器
     */
    private void initChinaDateFormat() {
        chinaDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
        // 设置为中国时区 (UTC+8)
        chinaDateFormat.setTimeZone(TimeZone.getTimeZone("Asia/Shanghai"));
    }

    /**
     * 初始化实时更新时间功能
     */
    private void initRealTimeUpdate() {
        timeHandler = new Handler();
        timeRunnable = new Runnable() {
            @Override
            public void run() {
                updateTimeDisplay();
                timeHandler.postDelayed(this, TIME_UPDATE_INTERVAL);
            }
        };
        // 启动实时更新
        timeHandler.post(timeRunnable);
    }

    /**
     * 更新日期显示
     */
    private void updateTimeDisplay() {
        if (tvDate != null) {
            String currentText = tvDate.getText().toString();
            String prefix;

            if (currentText.contains("最后编辑于:")) {
                prefix = "最后编辑于: ";
            } else if (currentText.contains("创建于:")) {
                prefix = "创建于: ";
            } else {
                prefix = isEditMode ? "最后编辑于: " : "创建于: ";
            }

            tvDate.setText(prefix + formatNow());
        }
    }

    private void setupRealtimeEditTime() {
        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                // 文本改变时更新前缀，实时更新会处理时间部分
                if (tvDate != null) {
                    String prefix = isEditMode ? "最后编辑于: " : "创建于: ";
                    // 只更新前缀，时间部分由实时更新处理
                    String currentTime = formatNow();
                    tvDate.setText(prefix + currentTime);
                }
            }
            @Override public void afterTextChanged(Editable s) {}
        };
        if (etTitle != null) etTitle.addTextChangedListener(watcher);
        if (etContent != null) etContent.addTextChangedListener(watcher);
    }

    /**
     * 获取当前时间的格式化字符串（中国时区 UTC+8）
     */
    private String formatNow() {
        return chinaDateFormat.format(new Date());
    }

    private void loadNote(int noteId) {
        new Thread(() -> {
            AppDatabase db = AppDatabase.getDatabase(getApplicationContext());
            NoteDao noteDao = db.noteDao();
            // 根据ID查找日记
            for (Note note : noteDao.getNotesByUsername(username)) {
                if (note.id == noteId) {
                    currentNote = note;
                    runOnUiThread(() -> {
                        if (currentNote.title != null) {
                            etTitle.setText(currentNote.title);
                        }
                        etContent.setText(currentNote.content);
                        if (tvDate != null) {
                            String d = currentNote.date == null ? formatNow() : currentNote.date;
                            tvDate.setText("最后编辑于: " + d);
                        }
                    });
                    break;
                }
            }
        }).start();
    }

    private void saveNote() {
        String title = etTitle.getText().toString().trim();
        String content = etContent.getText().toString().trim();

        if (content.isEmpty()) {
            Toast.makeText(this, "请输入日记内容", Toast.LENGTH_SHORT).show();
            return;
        }

        String date = formatNow();
        if (tvDate != null) tvDate.setText((isEditMode ? "最后编辑于: " : "创建于: ") + date);

        new Thread(() -> {
            AppDatabase db = AppDatabase.getDatabase(getApplicationContext());
            NoteDao noteDao = db.noteDao();

            if (isEditMode && currentNote != null) {
                // 更新已有日记
                currentNote.title = title.isEmpty() ? null : title;
                currentNote.content = content;
                currentNote.date = date;
                noteDao.updateNote(currentNote);
            } else {
                // 新建日记
                Note newNote = new Note(title.isEmpty() ? null : title, content, date, username);
                noteDao.insertNote(newNote);
            }

            runOnUiThread(() -> {
                Toast.makeText(this, "保存成功", Toast.LENGTH_SHORT).show();
                finish();
            });
        }).start();
    }

    private void deleteNote() {
        if (currentNote == null) return;

        new android.app.AlertDialog.Builder(this)
                .setTitle("删除日记")
                .setMessage("确定要删除这篇日记吗？")
                .setPositiveButton("删除", (dialog, which) -> {
                    new Thread(() -> {
                        AppDatabase db = AppDatabase.getDatabase(getApplicationContext());
                        NoteDao noteDao = db.noteDao();
                        noteDao.deleteNote(currentNote);

                        runOnUiThread(() -> {
                            Toast.makeText(this, "删除成功", Toast.LENGTH_SHORT).show();
                            finish();
                        });
                    }).start();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // 移除定时更新，避免内存泄漏
        if (timeHandler != null && timeRunnable != null) {
            timeHandler.removeCallbacks(timeRunnable);
        }
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void applyFontSettings() {
        try {
            float savedSize = FontUtils.getSavedFontSp(this);

            // 仅应用字体大小（颜色通过布局的fixed_color约束）
            // 日记文本颜色固定为黑色，与登录/注册设置无关

            // 标题输入框
            if (etTitle != null) {
                etTitle.setTextColor(0xFF000000);
                etTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, savedSize * 1.1f);
            }

            // 内容输入框
            if (etContent != null) {
                etContent.setTextColor(0xFF000000);
                etContent.setTextSize(TypedValue.COMPLEX_UNIT_SP, savedSize);
            }

            // 日期文本
            if (tvDate != null) {
                tvDate.setTextColor(0xFF000000);
                tvDate.setTextSize(TypedValue.COMPLEX_UNIT_SP, savedSize * 0.75f);
            }

            // 保存按钮保持粉底白字
            if (btnSave != null) {
                btnSave.setTextColor(0xFFFFFFFF);
            }
        } catch (Exception e) {
            android.util.Log.e("EditNoteActivity", "applyFontSettings error", e);
        }
    }
}