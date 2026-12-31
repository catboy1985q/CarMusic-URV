package com.lenolang.carmusic;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;

/** API 17 可用的运行时皮肤引擎：按预设与自定义强调色动态重建控件 Drawable。 */
public final class ThemeManager {
    /** 自定义强调色可选：云村红 / 深海蓝 / 极光绿 / 星云紫 / 暖阳橙。 */
    public static final int[] ACCENT_CHOICES = new int[] {
            0xFFEC4141, 0xFF3A78EA, 0xFF22A978, 0xFF8B5CF6, 0xFFE8832A
    };

    public static final class Palette {
        public int accent, accentLight, accentDark;
        public int bg, top, bar, stroke, popup, chip;
        public int textPrimary, textSecondary, textMuted;
        public int card1A, card1B, card2A, card2B, card3A, card3B;
        public int activeFill, activeStroke, rowActive;
        public boolean light;

        Palette(int accent, int bg, int top, int bar, int stroke, int popup, int chip,
                int textPrimary, int textSecondary, int textMuted,
                int card1A, int card1B, int card2A, int card2B, int card3A, int card3B,
                boolean light) {
            this.accent = accent;
            this.accentLight = blend(accent, Color.WHITE, 0.24f);
            this.accentDark = blend(accent, Color.BLACK, 0.22f);
            this.bg = bg;
            this.top = top;
            this.bar = bar;
            this.stroke = stroke;
            this.popup = popup;
            this.chip = chip;
            this.textPrimary = textPrimary;
            this.textSecondary = textSecondary;
            this.textMuted = textMuted;
            this.card1A = card1A;
            this.card1B = card1B;
            this.card2A = card2A;
            this.card2B = card2B;
            this.card3A = card3A;
            this.card3B = card3B;
            this.light = light;
            this.activeFill = blend(accent, bg, light ? 0.90f : 0.83f);
            this.activeStroke = accent;
            this.rowActive = blend(accent, bg, light ? 0.92f : 0.88f);
        }
    }

    private ThemeManager() {}

    public static Palette palette(Context ctx) {
        int theme = SettingsStore.theme(ctx);
        Palette p;
        if (theme == SettingsStore.THEME_BLUE_NIGHT) {
            p = new Palette(0xFF3A78EA, 0xFF040710, 0xFF0A1020, 0xFF161E30, 0xFF26324A,
                    0xFF1A2438, 0xFF1E2A40, 0xFFEFF4FF, 0xFF9FB2D4, 0xFF6B7C9E,
                    0xFF4C8FF7, 0xFF2250B8, 0xFF6B6FE0, 0xFF3F44A8, 0xFF2FB6C6, 0xFF1A7C9E,
                    false);
        } else if (theme == SettingsStore.THEME_GOLD_NIGHT) {
            p = new Palette(0xFFD9A441, 0xFF080706, 0xFF12100C, 0xFF221E18, 0xFF3A3328,
                    0xFF2A251D, 0xFF2B261E, 0xFFF6F1E6, 0xFFB8AC96, 0xFF827868,
                    0xFFE8B856, 0xFFB97E22, 0xFFA8864E, 0xFF6E542C, 0xFFD2643B, 0xFF9E3B22,
                    false);
        } else if (theme == SettingsStore.THEME_LIGHT) {
            p = new Palette(0xFFE03E3E, 0xFFF2F3F6, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFDCDFE6,
                    0xFFFFFFFF, 0xFFECEEF2, 0xFF1C1C20, 0xFF5C6068, 0xFF8A8E98,
                    0xFF4A86EE, 0xFF2B62CE, 0xFF6B75E0, 0xFF4A55B8, 0xFFEE6066, 0xFFCF3B42,
                    true);
        } else {
            p = new Palette(0xFFEC4141, 0xFF000000, 0xFF0B0B0E, 0xFF1C1C1E, 0xFF2A2A2E,
                    0xFF242429, 0xFF232327, 0xFFF5F5F7, 0xFFA1A1A9, 0xFF6C6C74,
                    0xFF3A78EA, 0xFF2352B8, 0xFF5863D6, 0xFF3B45A6, 0xFFE05258, 0xFFBC2C34,
                    false);
        }
        int custom = SettingsStore.customAccent(ctx);
        if (custom != 0) {
            p.accent = custom;
            p.accentLight = blend(custom, Color.WHITE, 0.24f);
            p.accentDark = blend(custom, Color.BLACK, 0.22f);
            p.activeFill = blend(custom, p.bg, p.light ? 0.90f : 0.83f);
            p.activeStroke = custom;
            p.rowActive = blend(custom, p.bg, p.light ? 0.92f : 0.88f);
        }
        return p;
    }

    public static int accent(Context ctx) {
        return palette(ctx).accent;
    }

    /** 四套预设各自的底色（用于小巧圆形皮肤色点）。 */
    public static int presetBg(int theme) {
        if (theme == SettingsStore.THEME_BLUE_NIGHT) {
            return 0xFF040710;
        }
        if (theme == SettingsStore.THEME_GOLD_NIGHT) {
            return 0xFF080706;
        }
        if (theme == SettingsStore.THEME_LIGHT) {
            return 0xFFF2F3F6;
        }
        return 0xFF000000;
    }

    /** 四套预设各自的默认强调色（用于皮肤预览色块）。 */
    public static int presetAccent(int theme) {
        if (theme == SettingsStore.THEME_BLUE_NIGHT) {
            return 0xFF3A78EA;
        }
        if (theme == SettingsStore.THEME_GOLD_NIGHT) {
            return 0xFFD9A441;
        }
        if (theme == SettingsStore.THEME_LIGHT) {
            return 0xFFE03E3E;
        }
        return 0xFFEC4141;
    }

    public static void apply(Activity activity) {
        Palette p = palette(activity);
        if (activity instanceof MainActivity) {
            ((MainActivity) activity).applyTheme(p);
        } else if (activity instanceof LyricActivity) {
            ((LyricActivity) activity).applyTheme(p);
        } else if (activity instanceof SettingsActivity) {
            ((SettingsActivity) activity).applyTheme(p);
        }
    }

    public static float dp(Context ctx, float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                ctx.getResources().getDisplayMetrics());
    }

    public static int dip(Context ctx, float v) {
        return (int) (dp(ctx, v) + 0.5f);
    }

    public static Drawable roundRect(Context ctx, int color, float radiusDp, int strokeColor) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setColor(color);
        g.setCornerRadius(dp(ctx, radiusDp));
        if (strokeColor != 0) {
            g.setStroke(Math.max(1, dip(ctx, 1)), strokeColor);
        }
        return g;
    }

    public static Drawable gradient(Context ctx, int start, int end, float radiusDp) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] { start, end });
        g.setShape(GradientDrawable.RECTANGLE);
        g.setCornerRadius(dp(ctx, radiusDp));
        return g;
    }

    public static Drawable oval(int color) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(color);
        return g;
    }

    /** 皮肤色点：32dp 外圈 + 底色圆 + 强调色小圆心，选中时加强调色环。 */
    public static Drawable themeSwatch(Context ctx, Palette p, int theme, boolean selected) {
        GradientDrawable ring = new GradientDrawable();
        ring.setShape(GradientDrawable.OVAL);
        ring.setColor(Color.TRANSPARENT);
        if (selected) {
            ring.setStroke(dip(ctx, 2), p.accent);
        }
        GradientDrawable base = new GradientDrawable();
        base.setShape(GradientDrawable.OVAL);
        base.setColor(presetBg(theme));
        base.setStroke(Math.max(1, dip(ctx, 1)),
                theme == SettingsStore.THEME_LIGHT ? 0xFFD5D8E0 : p.stroke);
        Drawable dot = oval(presetAccent(theme));
        LayerDrawable ld = new LayerDrawable(new Drawable[] { ring, base, dot });
        ld.setLayerInset(1, dip(ctx, 3), dip(ctx, 3), dip(ctx, 3), dip(ctx, 3));
        ld.setLayerInset(2, dip(ctx, 9), dip(ctx, 9), dip(ctx, 9), dip(ctx, 9));
        return ld;
    }

    /** 强调色小圆点：30dp，选中时一圈强调色描边。 */
    public static Drawable colorDot(Context ctx, Palette p, int color, boolean selected) {
        GradientDrawable ring = new GradientDrawable();
        ring.setShape(GradientDrawable.OVAL);
        ring.setColor(Color.TRANSPARENT);
        ring.setStroke(Math.max(1, dip(ctx, selected ? 2 : 1)),
                selected ? p.accent : p.stroke);
        Drawable dot = oval(color);
        LayerDrawable ld = new LayerDrawable(new Drawable[] { ring, dot });
        ld.setLayerInset(1, dip(ctx, 4), dip(ctx, 4), dip(ctx, 4), dip(ctx, 4));
        return ld;
    }

    /** 细进度条 / SeekBar：背景轨 + 强调色进度，API 17 可直接用于 ProgressBar。 */
    public static Drawable progress(Context ctx, int bg, int fg, int heightDp) {
        GradientDrawable bgShape = new GradientDrawable();
        bgShape.setShape(GradientDrawable.RECTANGLE);
        bgShape.setColor(bg);
        GradientDrawable fgShape = new GradientDrawable();
        fgShape.setShape(GradientDrawable.RECTANGLE);
        fgShape.setColor(fg);
        ClipDrawable clip = new ClipDrawable(fgShape, Gravity.LEFT, ClipDrawable.HORIZONTAL);
        LayerDrawable ld = new LayerDrawable(new Drawable[] { bgShape, clip });
        ld.setId(0, android.R.id.background);
        ld.setId(1, android.R.id.progress);
        ld.setLayerInset(0, 0, dip(ctx, heightDp / 2f), 0, dip(ctx, heightDp / 2f));
        ld.setLayerInset(1, 0, dip(ctx, heightDp / 2f), 0, dip(ctx, heightDp / 2f));
        return ld;
    }

    public static Drawable actionBg(Context ctx, Palette p, boolean active) {
        return active ? roundRect(ctx, p.activeFill, 6, p.activeStroke)
                : roundRect(ctx, p.chip, 6, 0);
    }

    public static Drawable popupBg(Context ctx, Palette p) {
        return roundRect(ctx, p.popup, 10, p.stroke);
    }

    /** API17 PopupWindow 圆角外会露出黑色窗口角，用页面底色包一层消除黑角。 */
    public static android.widget.FrameLayout popupWrap(Context ctx, Palette p, View card) {
        android.widget.FrameLayout wrap = new android.widget.FrameLayout(ctx);
        wrap.setBackgroundColor(p.bg);
        wrap.addView(card, new android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT));
        return wrap;
    }

    public static Drawable chipBg(Context ctx, Palette p, boolean active) {
        return active ? roundRect(ctx, p.accent, 18, 0)
                : roundRect(ctx, p.chip, 18, p.stroke);
    }

    /** 左侧导航项：网易云车机版式——选中时深色圆角底 + 左侧云村红竖条。 */
    public static Drawable sideItemBg(Context ctx, Palette p, boolean selected) {
        return new SideItemDrawable(ctx, p, selected);
    }

    /** 分组标题左侧的红色竖条（网易云设置页风格）。 */
    public static Drawable sectionBar(Context ctx, Palette p) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setColor(p.accent);
        g.setCornerRadius(dp(ctx, 1.5f));
        g.setSize(dip(ctx, 3), dip(ctx, 15));
        return g;
    }

    /** 侧栏选中态 Drawable：背景 + 左侧 3dp 强调色竖条，API 17 原生可用。 */
    private static final class SideItemDrawable extends android.graphics.drawable.Drawable {
        private final GradientDrawable bg;
        private final android.graphics.Paint barPaint;
        private final int barTop;
        private final int barWidth;
        private final boolean selected;

        SideItemDrawable(Context ctx, Palette p, boolean selected) {
            this.selected = selected;
            bg = (GradientDrawable) roundRect(ctx, p.chip, 0, 0);
            barPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            barPaint.setColor(p.accent);
            barTop = dip(ctx, 7);
            barWidth = dip(ctx, 3);
        }

        @Override
        public void draw(android.graphics.Canvas canvas) {
            android.graphics.Rect b = getBounds();
            if (b.isEmpty() || !selected) {
                return;
            }
            bg.setBounds(b);
            bg.draw(canvas);
            canvas.drawRect(b.left, b.top + barTop, b.left + barWidth, b.bottom - barTop, barPaint);
        }

        @Override
        public void setAlpha(int alpha) {
            bg.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(android.graphics.ColorFilter cf) {
            bg.setColorFilter(cf);
        }

        @Override
        public int getOpacity() {
            return android.graphics.PixelFormat.TRANSLUCENT;
        }
    }

    public static int blend(int c1, int c2, float ratio) {
        int r = (int) (((Color.red(c1) * (1f - ratio)) + Color.red(c2) * ratio) + 0.5f);
        int g = (int) (((Color.green(c1) * (1f - ratio)) + Color.green(c2) * ratio) + 0.5f);
        int b = (int) (((Color.blue(c1) * (1f - ratio)) + Color.blue(c2) * ratio) + 0.5f);
        return Color.argb(255, r, g, b);
    }
}
