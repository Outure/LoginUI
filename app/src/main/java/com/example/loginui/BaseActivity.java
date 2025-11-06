package com.example.loginui;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

/**
 * BaseActivity：根据保存的字体大小（sp）对页面视图进行缩放。
 * 通过在 View 的 tag（R.id.tag_view_props）中保存原始属性，保证缩放操作可重复且无副作用。
 */
public class BaseActivity extends AppCompatActivity {

    // 进程内字体变更监听器（用于运行时字体设置变化时刷新界面）
    private final FontUtils.OnFontChangeListener fontChangeListener = () -> {
        try {
            recreate();
        } catch (Exception ignored) {
        }
    };

    private static class ViewProps {
        float originalTextPx;
        int paddingLeft, paddingTop, paddingRight, paddingBottom;
        int marginLeft, marginTop, marginRight, marginBottom;
        boolean hasText;
    }

    @Override
    protected void attachBaseContext(Context newBase) {
        // 读取保存的字体 sp，并创建带有自定义 fontScale 的 Context
        float savedSp = FontUtils.getSavedFontSp(newBase);
        float scale = savedSp / FontUtils.BASE_SP;
        Configuration overrideConfig = new Configuration(newBase.getResources().getConfiguration());
        overrideConfig.fontScale = scale;
        Context context = newBase.createConfigurationContext(overrideConfig);
        super.attachBaseContext(context);
    }

    @Override
    protected void onStart() {
        super.onStart();
        try {
            FontUtils.addOnFontChangeListener(fontChangeListener);
        } catch (Exception ignored) {
            // 忽略异常
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        try {
            FontUtils.removeOnFontChangeListener(fontChangeListener);
        } catch (Exception ignored) {
            // 若未注册则忽略
        }
    }

    @Override
    public void setContentView(int layoutResID) {
        super.setContentView(layoutResID);
        applyFontScalingToContent();
    }

    @Override
    public void setContentView(View view) {
        super.setContentView(view);
        applyFontScalingToContent();
    }

    @Override
    public void setContentView(View view, ViewGroup.LayoutParams params) {
        super.setContentView(view, params);
        applyFontScalingToContent();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 再次应用缩放，防止运行时字体设置变更后未刷新
        applyFontScalingToContent();
    }

    private void applyFontScalingToContent() {
        View content = findViewById(android.R.id.content);
        if (content != null) {
            float savedSp = FontUtils.getSavedFontSp(this);
            float scale = savedSp / FontUtils.BASE_SP;
            applyScaleRecursive(content, scale);
        }
    }

    private void applyScaleRecursive(@NonNull View v, float scale) {
        // 支持通过通用 tag 值“no_scale”跳过该 View 的尺寸缩放
        Object genericTag = v.getTag();
        boolean skipScale = "no_scale".equals(genericTag);
        // 即便跳过尺寸缩放，也会尝试应用全局颜色
        Object tag = v.getTag(R.id.tag_view_props);
        ViewProps props = null;
        if (tag instanceof ViewProps) {
            props = (ViewProps) tag;
        }

        // TextView（及子类）处理文本大小与颜色
        if (v instanceof TextView) {
            TextView tv = (TextView) v;
            // 将保存的颜色应用到每个 TextView，使颜色设置具有全局效果
            try {
                int viewId = tv.getId();
                // 登录/注册按钮以及“重置颜色”按钮保持白色，不改变其颜色
                if (viewId == R.id.btn_login || viewId == R.id.btn_register || viewId == R.id.btn_reset_color) {
                    tv.setTextColor(Color.WHITE);
                } else if ("fixed_color".equals(genericTag)) {
                    // 对标记为 fixed_color 的视图（如日记内容、保存按钮）保持 XML 原始颜色
                } else {
                    // 其他文本视图使用用户保存的颜色（包含 CheckBox 文本）
                    int color = FontUtils.getSavedFontColor(this);
                    tv.setTextColor(color);
                }
            } catch (Exception ignored) {}
            if (props == null) {
                props = new ViewProps();
                props.hasText = true;
                // 记录原始文本大小（px）
                props.originalTextPx = tv.getTextSize();
                props.paddingLeft = tv.getPaddingLeft();
                props.paddingTop = tv.getPaddingTop();
                props.paddingRight = tv.getPaddingRight();
                props.paddingBottom = tv.getPaddingBottom();
                ViewGroup.LayoutParams lp = tv.getLayoutParams();
                if (lp instanceof ViewGroup.MarginLayoutParams) {
                    ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) lp;
                    props.marginLeft = mlp.leftMargin;
                    props.marginTop = mlp.topMargin;
                    props.marginRight = mlp.rightMargin;
                    props.marginBottom = mlp.bottomMargin;
                }
                tv.setTag(R.id.tag_view_props, props);
            }
            // 若未选择跳过，则按比例缩放文本大小
            if (!skipScale) {
                tv.setTextSize(TypedValue.COMPLEX_UNIT_PX, props.originalTextPx * scale);
            }
            // 若未选择跳过，则按比例缩放内边距
            if (!skipScale) {
                tv.setPadding((int) (props.paddingLeft * scale), (int) (props.paddingTop * scale), (int) (props.paddingRight * scale), (int) (props.paddingBottom * scale));
            }
            // 按比例缩放外边距
            ViewGroup.LayoutParams lp = tv.getLayoutParams();
            if (lp instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) lp;
                if (!skipScale) {
                    mlp.leftMargin = (int) (props.marginLeft * scale);
                    mlp.topMargin = (int) (props.marginTop * scale);
                    mlp.rightMargin = (int) (props.marginRight * scale);
                    mlp.bottomMargin = (int) (props.marginBottom * scale);
                }
                tv.setLayoutParams(mlp);
            }
        } else {
            // 非文本视图：记录原始内外边距并按比例缩放
            if (props == null) {
                props = new ViewProps();
                props.hasText = false;
                props.paddingLeft = v.getPaddingLeft();
                props.paddingTop = v.getPaddingTop();
                props.paddingRight = v.getPaddingRight();
                props.paddingBottom = v.getPaddingBottom();
                ViewGroup.LayoutParams lp = v.getLayoutParams();
                if (lp instanceof ViewGroup.MarginLayoutParams) {
                    ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) lp;
                    props.marginLeft = mlp.leftMargin;
                    props.marginTop = mlp.topMargin;
                    props.marginRight = mlp.rightMargin;
                    props.marginBottom = mlp.bottomMargin;
                }
                v.setTag(R.id.tag_view_props, props);
            }
            if (!skipScale) {
                v.setPadding((int) (props.paddingLeft * scale), (int) (props.paddingTop * scale), (int) (props.paddingRight * scale), (int) (props.paddingBottom * scale));
            }
            ViewGroup.LayoutParams lp = v.getLayoutParams();
            if (lp instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) lp;
                if (!skipScale) {
                    mlp.leftMargin = (int) (props.marginLeft * scale);
                    mlp.topMargin = (int) (props.marginTop * scale);
                    mlp.rightMargin = (int) (props.marginRight * scale);
                    mlp.bottomMargin = (int) (props.marginBottom * scale);
                }
                v.setLayoutParams(mlp);
            }
        }

        // 递归处理子视图
        if (v instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) v;
            for (int i = 0; i < vg.getChildCount(); i++) {
                applyScaleRecursive(vg.getChildAt(i), scale);
            }
        }
    }
}
