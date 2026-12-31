package com.lenolang.carmusic;

import android.content.Context;
import android.content.SharedPreferences;

/** 歌词字号、播放模式、皮肤主题等本机设置持久化。 */
public final class SettingsStore {
    private static final String PREFS = "carmusic_settings";
    private static final String KEY_LYRIC_SP = "lyric_sp";
    private static final String KEY_PLAY_MODE = "play_mode";
    private static final String KEY_THEME = "theme";
    private static final String KEY_CUSTOM_ACCENT = "custom_accent";
    private static final String KEY_LYRIC_SPACING = "lyric_spacing";
    private static final String KEY_DEFAULT_PLAY_MODE = "default_play_mode";
    private static final String KEY_BACKGROUND_PLAY = "background_play";

    public static final int DEFAULT_LYRIC_SP = 26;
    public static final int MIN_LYRIC_SP = 16;
    public static final int MAX_LYRIC_SP = 48;
    public static final int STEP_LYRIC_SP = 6;

    public static final int DEFAULT_LYRIC_SPACING = 14;
    public static final int MIN_LYRIC_SPACING = 4;
    public static final int MAX_LYRIC_SPACING = 28;
    public static final int STEP_LYRIC_SPACING = 4;

    /** 顺序循环 / 单曲循环 / 随机播放，与网易云一致的三态轮播。 */
    public static final int PLAY_LOOP_ALL = 0;
    public static final int PLAY_LOOP_ONE = 1;
    public static final int PLAY_SHUFFLE = 2;

    /** 四套皮肤：云村红黑 / 深海蓝黑 / 曜石金黑 / 日光浅色。 */
    public static final int THEME_RED_NIGHT = 0;
    public static final int THEME_BLUE_NIGHT = 1;
    public static final int THEME_GOLD_NIGHT = 2;
    public static final int THEME_LIGHT = 3;
    public static final int THEME_COUNT = 4;

    private SettingsStore() {}

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static int lyricSp(Context ctx) {
        return clamp(prefs(ctx).getInt(KEY_LYRIC_SP, DEFAULT_LYRIC_SP));
    }

    public static int setLyricSp(Context ctx, int sp) {
        int v = clamp(sp);
        prefs(ctx).edit().putInt(KEY_LYRIC_SP, v).commit();
        return v;
    }

    public static int lyricSpacing(Context ctx) {
        return clampSpacing(prefs(ctx).getInt(KEY_LYRIC_SPACING, DEFAULT_LYRIC_SPACING));
    }

    public static int setLyricSpacing(Context ctx, int dp) {
        int v = clampSpacing(dp);
        prefs(ctx).edit().putInt(KEY_LYRIC_SPACING, v).commit();
        return v;
    }

    public static int playMode(Context ctx) {
        return clampMode(prefs(ctx).getInt(KEY_PLAY_MODE, PLAY_LOOP_ALL));
    }

    public static int setPlayMode(Context ctx, int mode) {
        int v = clampMode(mode);
        prefs(ctx).edit().putInt(KEY_PLAY_MODE, v).commit();
        return v;
    }

    public static boolean hasDefaultPlayMode(Context ctx) {
        return prefs(ctx).contains(KEY_DEFAULT_PLAY_MODE);
    }

    public static int defaultPlayMode(Context ctx) {
        return clampMode(prefs(ctx).getInt(KEY_DEFAULT_PLAY_MODE, PLAY_LOOP_ALL));
    }

    public static int setDefaultPlayMode(Context ctx, int mode) {
        int v = clampMode(mode);
        prefs(ctx).edit().putInt(KEY_DEFAULT_PLAY_MODE, v).commit();
        return v;
    }

    public static boolean backgroundPlay(Context ctx) {
        return prefs(ctx).getBoolean(KEY_BACKGROUND_PLAY, true);
    }

    public static boolean setBackgroundPlay(Context ctx, boolean on) {
        prefs(ctx).edit().putBoolean(KEY_BACKGROUND_PLAY, on).commit();
        return on;
    }

    public static int theme(Context ctx) {
        int v = prefs(ctx).getInt(KEY_THEME, THEME_RED_NIGHT);
        if (v < 0 || v >= THEME_COUNT) {
            return THEME_RED_NIGHT;
        }
        return v;
    }

    public static int setTheme(Context ctx, int theme) {
        int v = (theme >= 0 && theme < THEME_COUNT) ? theme : THEME_RED_NIGHT;
        prefs(ctx).edit().putInt(KEY_THEME, v).commit();
        return v;
    }

    /** 0 表示跟随当前皮肤默认强调色，其余为 ARGB 自定义色。 */
    public static int customAccent(Context ctx) {
        return prefs(ctx).getInt(KEY_CUSTOM_ACCENT, 0);
    }

    public static int setCustomAccent(Context ctx, int color) {
        prefs(ctx).edit().putInt(KEY_CUSTOM_ACCENT, color).commit();
        return color;
    }

    public static String themeName(int theme) {
        if (theme == THEME_BLUE_NIGHT) {
            return "深海蓝黑";
        }
        if (theme == THEME_GOLD_NIGHT) {
            return "曜石金黑";
        }
        if (theme == THEME_LIGHT) {
            return "日光浅色";
        }
        return "云村红黑";
    }

    public static String playModeLabel(int mode) {
        if (mode == PLAY_LOOP_ONE) {
            return "单曲循环";
        }
        if (mode == PLAY_SHUFFLE) {
            return "随机播放";
        }
        return "顺序循环";
    }

    private static int clampMode(int v) {
        if (v < PLAY_LOOP_ALL || v > PLAY_SHUFFLE) {
            return PLAY_LOOP_ALL;
        }
        return v;
    }

    private static int clamp(int v) {
        if (v < MIN_LYRIC_SP) {
            return MIN_LYRIC_SP;
        }
        if (v > MAX_LYRIC_SP) {
            return MAX_LYRIC_SP;
        }
        return v;
    }

    private static int clampSpacing(int v) {
        if (v < MIN_LYRIC_SPACING) {
            return MIN_LYRIC_SPACING;
        }
        if (v > MAX_LYRIC_SPACING) {
            return MAX_LYRIC_SPACING;
        }
        return v;
    }
}
