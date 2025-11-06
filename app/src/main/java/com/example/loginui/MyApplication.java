package com.example.loginui;

import android.app.Application;

public class MyApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        // 应用启动时按已保存的字体大小设置全局字体缩放
        float sp = FontUtils.getSavedFontSp(this);
        FontUtils.applyFontScale(this, sp);
    }
}
