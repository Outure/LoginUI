package com.example.loginui;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Color;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class FontUtils {
    // 统一的基准字体大小（sp）
    public static final float BASE_SP = 18f;
    // 旧版本使用的基准值（用于迁移）
    private static final float OLD_BASE_SP = 20f;
    // 保存字体大小时所对应的基准key（用于迁移判断）
    private static final String KEY_SAVED_BASE = "font_saved_base_sp";
    private static final String PREFS = "settings";
    private static final String KEY_FONT_SP = "font_size_sp";
    private static final String KEY_FONT_COLOR = "font_color";
    // 默认字体颜色（灰色 #666666）
    public static final int DEFAULT_FONT_COLOR = Color.parseColor("#666666");

    // 进程内字体变化监听器（弱引用，避免内存泄漏）
    public interface OnFontChangeListener {
        void onFontChanged();
    }

    private static final List<WeakReference<OnFontChangeListener>> listeners = new ArrayList<>();

    public static void addOnFontChangeListener(OnFontChangeListener l) {
        if (l == null) return;
        synchronized (listeners) {
            // 去重
            for (WeakReference<OnFontChangeListener> ref : listeners) {
                OnFontChangeListener existing = ref.get();
                if (existing == l) return;
            }
            listeners.add(new WeakReference<>(l));
        }
    }

    public static void removeOnFontChangeListener(OnFontChangeListener l) {
        if (l == null) return;
        synchronized (listeners) {
            Iterator<WeakReference<OnFontChangeListener>> it = listeners.iterator();
            while (it.hasNext()) {
                OnFontChangeListener existing = it.next().get();
                if (existing == null || existing == l) {
                    it.remove();
                }
            }
        }
    }

    public static void notifyFontChanged() {
        synchronized (listeners) {
            Iterator<WeakReference<OnFontChangeListener>> it = listeners.iterator();
            while (it.hasNext()) {
                OnFontChangeListener l = it.next().get();
                if (l == null) {
                    it.remove();
                    continue;
                }
                try {
                    l.onFontChanged();
                } catch (Exception ignored) {
                }
            }
        }
    }

    public static float getSavedFontSp(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        // 首次没有保存则返回默认基准值
        if (!prefs.contains(KEY_FONT_SP)) {
            return BASE_SP;
        }

        float raw = prefs.getFloat(KEY_FONT_SP, BASE_SP);
        // 读取保存时使用的基准，用于跨版本迁移
        float savedBase = prefs.getFloat(KEY_SAVED_BASE, OLD_BASE_SP);
        if (Float.compare(savedBase, BASE_SP) != 0) {
            // 将旧基准下的绝对sp转换为当前基准下的近似视觉大小
            float migrated = raw * (BASE_SP / savedBase);
            // 限制合理范围，避免极端值
            if (migrated < 8f) migrated = 8f;
            if (migrated > 72f) migrated = 72f;
            prefs.edit().putFloat(KEY_FONT_SP, migrated).putFloat(KEY_SAVED_BASE, BASE_SP).apply();
            // 最佳努力：立刻在进程内应用字体缩放（不强制重启）
            try {
                applyFontScale(context, migrated);
            } catch (Exception ignored) {
            }
            return migrated;
        }

        return raw;
    }

    public static void saveFontSp(Context context, float sp) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        prefs.edit().putFloat(KEY_FONT_SP, sp).putFloat(KEY_SAVED_BASE, BASE_SP).apply();
    }

    // 保存/读取字体颜色（ARGB int）
    public static int getSavedFontColor(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return prefs.getInt(KEY_FONT_COLOR, DEFAULT_FONT_COLOR);
    }

    public static void saveFontColor(Context context, int color) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        prefs.edit().putInt(KEY_FONT_COLOR, color).apply();
    }

    public static void applyFontScale(Context context, float fontSp) {
        float scale = fontSp / BASE_SP;
        Resources res = context.getResources();
        Configuration config = res.getConfiguration();
        if (Float.compare(config.fontScale, scale) == 0) return;
        Configuration newConfig = new Configuration(config);
        newConfig.fontScale = scale;
        // 使用新配置创建上下文，确保后续获取资源时按新fontScale计算
        context.createConfigurationContext(newConfig);
    }
}
