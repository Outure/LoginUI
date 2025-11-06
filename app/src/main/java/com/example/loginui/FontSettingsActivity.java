package com.example.loginui;

import android.os.Bundle;
import android.util.Log;
import android.util.TypedValue;
import android.content.Intent;
import android.widget.ImageButton;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import android.util.DisplayMetrics;
import android.widget.Button;
import android.graphics.Color;

import androidx.appcompat.app.AlertDialog;

/**
 * 字体设置页
 * 功能：调节字体大小（15/18/21基准）、自定义字体颜色（RGB），保存后全局生效。
 */
public class FontSettingsActivity extends BaseActivity {
    // 字体大小范围：最小15sp，标准18sp，最大21sp
    private static final int MIN_FONT_SP = 15;
    private static final int MAX_FONT_SP = 21;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_font_settings);
        try {
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle(R.string.font_settings_title);
                getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            }

            TextView preview = findViewById(R.id.tv_preview);
            SeekBar seekBar = findViewById(R.id.seek_font_size);
            // RGB三色调节与数值显示
            SeekBar seekR = findViewById(R.id.seek_r);
            SeekBar seekG = findViewById(R.id.seek_g);
            SeekBar seekB = findViewById(R.id.seek_b);
            TextView tvR = findViewById(R.id.tv_r_value);
            TextView tvG = findViewById(R.id.tv_g_value);
            TextView tvB = findViewById(R.id.tv_b_value);
            // 尺寸刻度标记（位于容器外）
            final TextView markerSmall = findViewById(R.id.marker_small);
            final TextView standardMarker = findViewById(R.id.standard_marker);
            final TextView markerLarge = findViewById(R.id.marker_large);

            // 读取已保存的字体大小与颜色
            float savedSize = FontUtils.getSavedFontSp(this);
            int savedColor = FontUtils.getSavedFontColor(this);
            // 标准值为区间中点
            int range = MAX_FONT_SP - MIN_FONT_SP;
            float standardFont = MIN_FONT_SP + range / 2f;
            final int[] currentColor = new int[]{savedColor};

            // 初始化RGB滑块与数值
            int savedR = (savedColor >> 16) & 0xFF;
            int savedG = (savedColor >> 8) & 0xFF;
            int savedB = savedColor & 0xFF;
            if (seekR != null) seekR.setProgress(savedR);
            if (seekG != null) seekG.setProgress(savedG);
            if (seekB != null) seekB.setProgress(savedB);
            if (tvR != null) tvR.setText(String.valueOf(savedR));
            if (tvG != null) tvG.setText(String.valueOf(savedG));
            if (tvB != null) tvB.setText(String.valueOf(savedB));

            // 计算预览文本所需的px（独立于系统fontScale）
            DisplayMetrics dm = getResources().getDisplayMetrics();
            float currentScale = savedSize / FontUtils.BASE_SP;
            if (currentScale <= 0f) currentScale = 1f;
            float fontScaleConfig = getResources().getConfiguration().fontScale;
            float baseScaledDensity = dm.density * fontScaleConfig / currentScale;

            // 应用已保存的大小与颜色至预览
            preview.setTextSize(TypedValue.COMPLEX_UNIT_PX, savedSize * baseScaledDensity);
            try { preview.setTextColor(savedColor); } catch (Exception ignored) {}

            // 设置大小滑块范围与初始进度
            seekBar.setMax(range);
            int initialProgress = Math.round(savedSize) - MIN_FONT_SP;
            if (initialProgress < 0) initialProgress = 0;
            if (initialProgress > range) initialProgress = range;
            seekBar.setProgress(initialProgress);

            // 三个刻度标签点击快速跳转（不保存）
            if (standardMarker != null) {
                standardMarker.setOnClickListener(v -> {
                    int standardProgress = Math.round(standardFont) - MIN_FONT_SP;
                    if (standardProgress < 0) standardProgress = 0;
                    if (standardProgress > range) standardProgress = range;
                    seekBar.setProgress(standardProgress);
                    float newSize = MIN_FONT_SP + seekBar.getProgress();
                    preview.setTextSize(TypedValue.COMPLEX_UNIT_PX, newSize * baseScaledDensity);
                });
            }
            if (markerSmall != null) {
                markerSmall.setOnClickListener(v -> {
                    seekBar.setProgress(0);
                    float newSize = MIN_FONT_SP + seekBar.getProgress();
                    preview.setTextSize(TypedValue.COMPLEX_UNIT_PX, newSize * baseScaledDensity);
                });
            }
            if (markerLarge != null) {
                markerLarge.setOnClickListener(v -> {
                    seekBar.setProgress(range);
                    float newSize = MIN_FONT_SP + seekBar.getProgress();
                    preview.setTextSize(TypedValue.COMPLEX_UNIT_PX, newSize * baseScaledDensity);
                });
            }

            // 顶部按钮
            ImageButton btnBack = findViewById(R.id.btn_back);
            TextView btnSave = findViewById(R.id.btn_save);
            btnBack.setOnClickListener(v -> finish());

            // 重置颜色按钮（粉色）——不自动保存，需点“保存”确认
            Button btnReset = findViewById(R.id.btn_reset_color);
            if (btnReset != null) {
                btnReset.setOnClickListener(v -> {
                    int defaultColor = FontUtils.DEFAULT_FONT_COLOR;
                    currentColor[0] = defaultColor;
                    int dr = Color.red(defaultColor);
                    int dg = Color.green(defaultColor);
                    int db = Color.blue(defaultColor);
                    if (seekR != null) seekR.setProgress(dr);
                    if (seekG != null) seekG.setProgress(dg);
                    if (seekB != null) seekB.setProgress(db);
                    if (tvR != null) tvR.setText(String.valueOf(dr));
                    if (tvG != null) tvG.setText(String.valueOf(dg));
                    if (tvB != null) tvB.setText(String.valueOf(db));
                    try { preview.setTextColor(defaultColor); } catch (Exception ignored) {}
                    Toast.makeText(FontSettingsActivity.this, "已重置字体颜色", Toast.LENGTH_SHORT).show();
                });
            }

            // 保存按钮：确认后写入并全局应用
            btnSave.setOnClickListener(v -> {
                float currentSp = MIN_FONT_SP + seekBar.getProgress();
                boolean sizeChanged = Math.abs(currentSp - savedSize) >= 0.01f;
                boolean colorChanged = currentColor[0] != savedColor;
                if (!sizeChanged && !colorChanged) { finish(); return; }
                new AlertDialog.Builder(FontSettingsActivity.this)
                        .setTitle(R.string.save)
                        .setMessage(R.string.save_confirm_message)
                        .setNegativeButton(android.R.string.cancel, (dialog, which) -> dialog.dismiss())
                        .setPositiveButton(android.R.string.ok, (dialog, which) -> {
                            FontUtils.saveFontSp(FontSettingsActivity.this, currentSp);
                            try { FontUtils.saveFontColor(FontSettingsActivity.this, currentColor[0]); } catch (Exception ignored) {}
                            try { FontUtils.applyFontScale(getApplicationContext(), currentSp); } catch (Exception ignored) {}
                            try { FontUtils.notifyFontChanged(); } catch (Exception ignored) {}
                            Toast.makeText(FontSettingsActivity.this, R.string.save_success, Toast.LENGTH_SHORT).show();
                            finish();
                        }).show();
            });

            // 大小滑块：仅更新预览，不自动保存
            seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    int newSize = MIN_FONT_SP + progress;
                    preview.setTextSize(TypedValue.COMPLEX_UNIT_PX, newSize * baseScaledDensity);
                }
                @Override public void onStartTrackingTouch(SeekBar seekBar) {}
                @Override public void onStopTrackingTouch(SeekBar seekBar) {}
            });

            // 三个刻度标签固定大小，不参与自动缩放
            if (markerSmall != null) {
                markerSmall.setTag("no_scale");
                float px = 15f * baseScaledDensity;
                markerSmall.setTextSize(TypedValue.COMPLEX_UNIT_PX, px);
            }
            if (standardMarker != null) {
                standardMarker.setTag("no_scale");
                float px = 18f * baseScaledDensity;
                standardMarker.setTextSize(TypedValue.COMPLEX_UNIT_PX, px);
            }
            if (markerLarge != null) {
                markerLarge.setTag("no_scale");
                float px = 21f * baseScaledDensity;
                markerLarge.setTextSize(TypedValue.COMPLEX_UNIT_PX, px);
            }

            // RGB滑块监听：更新预览颜色与数值
            SeekBar.OnSeekBarChangeListener rgbListener = new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    int r = seekR != null ? seekR.getProgress() : 0;
                    int g = seekG != null ? seekG.getProgress() : 0;
                    int b = seekB != null ? seekB.getProgress() : 0;
                    currentColor[0] = 0xFF000000 | (r << 16) | (g << 8) | b;
                    if (tvR != null) tvR.setText(String.valueOf(r));
                    if (tvG != null) tvG.setText(String.valueOf(g));
                    if (tvB != null) tvB.setText(String.valueOf(b));
                    try { preview.setTextColor(currentColor[0]); } catch (Exception ignored) {}
                }
                @Override public void onStartTrackingTouch(SeekBar seekBar) {}
                @Override public void onStopTrackingTouch(SeekBar seekBar) {}
            };
            if (seekR != null) seekR.setOnSeekBarChangeListener(rgbListener);
            if (seekG != null) seekG.setOnSeekBarChangeListener(rgbListener);
            if (seekB != null) seekB.setOnSeekBarChangeListener(rgbListener);
        } catch (Exception e) {
            Log.e("FontSettingsActivity", "onCreate error", e);
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
