package com.lenolang.carmusic;

import android.app.Activity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

/** Android 4.2（API17）全屏：隐藏系统状态栏与导航栏，内容顶到屏幕最上方。 */
public final class Fullscreen {
    private Fullscreen() {}

    public static void apply(Activity a) {
        Window w = a.getWindow();
        w.setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        View decor = w.getDecorView();
        decor.setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION);
    }
}
