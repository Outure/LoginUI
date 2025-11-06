package com.example.loginui;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.SpannableString;
import android.text.style.AbsoluteSizeSpan;
import android.text.style.ForegroundColorSpan;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.LinearLayout;

import androidx.annotation.Nullable;
import androidx.appcompat.widget.Toolbar;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.loginui.db.AppDatabase;
import com.example.loginui.db.Note;
import com.example.loginui.db.NoteDao;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

import java.util.ArrayList;
import java.util.List;

public class UserActivity extends BaseActivity {
    private String username;
    private ListView lvNotes;
    private LinearLayout emptyView;
    private SwipeRefreshLayout swipeRefreshLayout;
    private EditText etSearch;
    private android.widget.TextView tvNoteCount;
    private NoteAdapter noteAdapter;
    private List<Note> allNotes = new ArrayList<>();
    private final List<Note> filteredNotes = new ArrayList<>();
    private SharedPreferences prefs;
    private String currentSortMode = "newest"; // newest, oldest, longest, shortest
    private boolean isInitializingChips = false; // 防止初始化时触发回调

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            setContentView(R.layout.activity_user);

            // 获取用户名
            username = getIntent().getStringExtra("username");
            if (username == null || username.isEmpty()) {
                android.widget.Toast.makeText(this, "用户信息错误", android.widget.Toast.LENGTH_SHORT).show();
                finish();
                return;
            }

            // 初始化偏好（仅用于排序）
            prefs = getSharedPreferences("NotePrefs", MODE_PRIVATE);
            currentSortMode = prefs.getString("sort_mode", "newest");

            // 设置工具栏
            Toolbar toolbar = findViewById(R.id.toolbar);
            setSupportActionBar(toolbar);
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle(username + "的日记本");
            }

            // 初始化视图
            swipeRefreshLayout = findViewById(R.id.swipe_refresh);
            lvNotes = findViewById(R.id.lv_notes);
            emptyView = findViewById(R.id.empty_view);
            tvNoteCount = findViewById(R.id.tv_note_count);
            etSearch = findViewById(R.id.et_search);
            ExtendedFloatingActionButton fabAdd = findViewById(R.id.fab_add_note);

            // 核心视图存在性检查
            if (lvNotes == null || etSearch == null || fabAdd == null) {
                android.widget.Toast.makeText(this, "界面加载失败", android.widget.Toast.LENGTH_SHORT).show();
                finish();
                return;
            }

        // 为空列表设置EmptyView
        if (emptyView != null) {
            lvNotes.setEmptyView(emptyView);
        }

        // 设置适配器
        noteAdapter = new NoteAdapter(this, filteredNotes);
        lvNotes.setAdapter(noteAdapter);

        // 加载日记
        loadNotes();

        // 下拉刷新
        if (swipeRefreshLayout != null) {
            swipeRefreshLayout.setOnRefreshListener(this::loadNotes);
        }

        // 搜索过滤
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { filterNotes(s.toString()); }
            @Override public void afterTextChanged(Editable s) {}
        });

        // 新建日记按钮
        fabAdd.setOnClickListener(v -> {
            Intent intent = new Intent(UserActivity.this, EditNoteActivity.class);
            intent.putExtra("username", username);
            startActivity(intent);
        });

        // 点击条目编辑
        lvNotes.setOnItemClickListener((parent, view, position, id) -> {
            Note note = filteredNotes.get(position);
            Intent intent = new Intent(UserActivity.this, EditNoteActivity.class);
            intent.putExtra("username", username);
            intent.putExtra("note_id", note.id);
            startActivity(intent);
        });

        // 长按删除
        lvNotes.setOnItemLongClickListener((parent, view, position, id) -> {
            Note note = filteredNotes.get(position);
            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("删除日记")
                    .setMessage("确定要删除这篇日记吗？")
                    .setNegativeButton("取消", null)
                    .setPositiveButton("删除", (d, w) -> deleteNote(note))
                    .show();
            return true;
        });

        // 排序选项 Chips
        ChipGroup chipGroup = findViewById(R.id.chip_group_sort);
        Chip chipNewest = findViewById(R.id.chip_sort_newest);
        Chip chipOldest = findViewById(R.id.chip_sort_oldest);
        Chip chipLongest = findViewById(R.id.chip_sort_longest);
        Chip chipShortest = findViewById(R.id.chip_sort_shortest);

        if (chipGroup != null) {
            isInitializingChips = true;
            // 先根据保存的排序模式设置选中项
            if ("newest".equals(currentSortMode) && chipNewest != null) chipNewest.setChecked(true);
            else if ("oldest".equals(currentSortMode) && chipOldest != null) chipOldest.setChecked(true);
            else if ("longest".equals(currentSortMode) && chipLongest != null) chipLongest.setChecked(true);
            else if ("shortest".equals(currentSortMode) && chipShortest != null) chipShortest.setChecked(true);

            // 布局完成后，强制刷新一次，避免首次显示时“√”与文本重叠
            chipGroup.post(() -> {
                try {
                    // 通过一次无副作用的切换来强制重测量
                    Chip selected = null;
                    if (chipNewest != null && chipNewest.isChecked()) selected = chipNewest;
                    else if (chipOldest != null && chipOldest.isChecked()) selected = chipOldest;
                    else if (chipLongest != null && chipLongest.isChecked()) selected = chipLongest;
                    else if (chipShortest != null && chipShortest.isChecked()) selected = chipShortest;

                    if (selected != null) {
                        // 暂时取消监听，避免触发排序
                        isInitializingChips = true;
                        selected.setChecked(false);
                        selected.setChecked(true);
                    }
                    chipGroup.requestLayout();
                    chipGroup.invalidate();
                } finally {
                    isInitializingChips = false;
                }
            });

            chipGroup.setOnCheckedChangeListener((group, checkedId) -> {
                if (isInitializingChips) return; // 初始化阶段忽略
                if (checkedId == R.id.chip_sort_newest) setSortMode("newest");
                else if (checkedId == R.id.chip_sort_oldest) setSortMode("oldest");
                else if (checkedId == R.id.chip_sort_longest) setSortMode("longest");
                else if (checkedId == R.id.chip_sort_shortest) setSortMode("shortest");
            });
        }
        } catch (Exception e) {
            android.util.Log.e("UserActivity", "onCreate error", e);
            android.widget.Toast.makeText(this, "页面加载失败: " + e.getMessage(), android.widget.Toast.LENGTH_LONG).show();
            finish();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 重新加载日记列表
        loadNotes();
        // 刷新适配器以应用字体设置变化
        if (noteAdapter != null) {
            noteAdapter.updateNotes(filteredNotes);
        }
        // 刷新右上角菜单的字体样式
        invalidateOptionsMenu();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_notes, menu);
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        // 将字体设置应用到溢出菜单项文本
        applyFontToMenu(menu);
        return super.onPrepareOptionsMenu(menu);
    }

    private void applyFontToMenu(Menu menu) {
        if (menu == null) return;
        try {
            int color = FontUtils.getSavedFontColor(this);
            float sp = FontUtils.getSavedFontSp(this);
            // 将 sp 转换为 px，AbsoluteSizeSpan 以 px 为单位（第二个参数 false 表示非 dip）
            int px = (int) (sp * getResources().getDisplayMetrics().scaledDensity);
            for (int i = 0; i < menu.size(); i++) {
                MenuItem item = menu.getItem(i);
                if (item == null || item.getTitle() == null) continue;
                SpannableString styled = new SpannableString(item.getTitle());
                styled.setSpan(new ForegroundColorSpan(color), 0, styled.length(), 0);
                styled.setSpan(new AbsoluteSizeSpan(px, false), 0, styled.length(), 0);
                item.setTitle(styled);
            }
        } catch (Exception ignored) {}
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.action_font_settings) {
            // 打开字体设置页面
            startActivity(new Intent(UserActivity.this, FontSettingsActivity.class));
            return true;
        }
        // 处理退出登录
        if (id == R.id.action_logout) {
            handleLogout();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    /**
     * 从数据库加载日记列表
     * 根据当前排序模式加载数据
     */
    private void loadNotes() {
        if (swipeRefreshLayout != null) swipeRefreshLayout.setRefreshing(true);
        new Thread(() -> {
            AppDatabase db = AppDatabase.getDatabase(getApplicationContext());
            NoteDao noteDao = db.noteDao();

            // 根据排序模式加载日记
            switch (currentSortMode) {
                case "oldest":
                    allNotes = noteDao.getNotesByUsernameOldestFirst(username);
                    break;
                case "longest":
                    allNotes = noteDao.getNotesByUsernameLongestFirst(username);
                    break;
                case "shortest":
                    allNotes = noteDao.getNotesByUsernameShortestFirst(username);
                    break;
                case "newest":
                default:
                    allNotes = noteDao.getNotesByUsernameNewestFirst(username);
                    break;
            }

            runOnUiThread(() -> {
                filterNotes(etSearch.getText() == null ? "" : etSearch.getText().toString());
                updateSearchHint();
                if (swipeRefreshLayout != null) swipeRefreshLayout.setRefreshing(false);
            });
        }).start();
    }

    /**
     * 根据搜索关键词过滤日记
     * @param query 搜索关键词
     */
    private void filterNotes(String query) {
        filteredNotes.clear();
        if (query == null || query.trim().isEmpty()) {
            filteredNotes.addAll(allNotes);
        } else {
            String lowerQuery = query.toLowerCase();
            for (Note note : allNotes) {
                String title = note.title == null ? "" : note.title;
                String content = note.content == null ? "" : note.content;
                if (title.toLowerCase().contains(lowerQuery) || content.toLowerCase().contains(lowerQuery)) {
                    filteredNotes.add(note);
                }
            }
        }
        noteAdapter.updateNotes(filteredNotes);
        updateSearchHint();
    }

    /**
     * 更新日记条数显示
     */
    private void updateSearchHint() {
        int count = allNotes == null ? 0 : allNotes.size();
        if (tvNoteCount != null) {
            tvNoteCount.setText(String.format("共%d条日记", count));
        }
    }

    /**
     * 处理退出登录
     * 清除登录状态并返回登录界面
     */
    private void handleLogout() {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("退出登录")
                .setMessage("确定要退出登录吗？")
                .setNegativeButton("取消", null)
                .setPositiveButton("确定", (dialog, which) -> {
                    // 清除登录状态
                    SharedPreferences loginPrefs = getSharedPreferences("LoginPrefs", MODE_PRIVATE);
                    loginPrefs.edit().clear().apply();

                    // 返回登录界面
                    Intent intent = new Intent(UserActivity.this, MainActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .show();
    }

    /**
     * 设置排序模式
     * @param mode 排序模式：newest/oldest/longest/shortest
     */
    private void setSortMode(String mode) {
        currentSortMode = mode;
        prefs.edit().putString("sort_mode", mode).apply();
        loadNotes();

        String message;
        switch (mode) {
            case "oldest": message = "按日期从旧到新排序"; break;
            case "longest": message = "按内容长度从长到短排序"; break;
            case "shortest": message = "按内容长度从短到长排序"; break;
            case "newest":
            default: message = "按日期从新到旧排序"; break;
        }
        android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_SHORT).show();
    }

    /**
     * 删除日记
     * @param note 要删除的日记对象
     */
    private void deleteNote(Note note) {
        if (note == null) return;
        if (swipeRefreshLayout != null) swipeRefreshLayout.setRefreshing(true);
        new Thread(() -> {
            AppDatabase db = AppDatabase.getDatabase(getApplicationContext());
            db.noteDao().deleteNote(note);
            runOnUiThread(() -> {
                android.widget.Toast.makeText(this, "删除成功", android.widget.Toast.LENGTH_SHORT).show();
                loadNotes();
                if (swipeRefreshLayout != null) swipeRefreshLayout.setRefreshing(false);
            });
        }).start();
    }
}
