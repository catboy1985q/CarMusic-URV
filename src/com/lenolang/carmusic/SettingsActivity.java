package com.lenolang.carmusic;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.IBinder;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** 车机设置：皮肤主题、自定义强调色、歌词字号/行距、默认播放模式与后台播放。 */
public class SettingsActivity extends Activity {
    private ImageButton btnBack;
    private TextView titleText, secTheme, secLyric, secPlay;
    private TextView themeLabel, themeCurrent, accentLabel, sizeLabel, sizeValue;
    private TextView spaceLabel, spaceValue, spaceHint;
    private TextView modeLabel, bgPlayLabel, bgPlayHint;
    private Button sizeDown, sizeUp, spaceDown, spaceUp, bgToggle;
    private LinearLayout themeRow, accentRow, modeRow;
    private PlaybackService service;
    private boolean bound = false;
    private int iconPx = 18;

    private final ServiceConnection conn = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder binder) {
            service = ((PlaybackService.LocalBinder) binder).getService();
            bound = true;
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            service = null;
            bound = false;
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.settings);
        Fullscreen.apply(this);
        iconPx = ThemeManager.dip(this, 18);

        btnBack = (ImageButton) findViewById(R.id.set_back);
        titleText = (TextView) findViewById(R.id.set_title);
        secTheme = (TextView) findViewById(R.id.set_sec_theme);
        secLyric = (TextView) findViewById(R.id.set_sec_lyric);
        secPlay = (TextView) findViewById(R.id.set_sec_play);
        themeLabel = (TextView) findViewById(R.id.set_theme_label);
        themeCurrent = (TextView) findViewById(R.id.set_theme_current);
        accentLabel = (TextView) findViewById(R.id.set_accent_label);
        sizeLabel = (TextView) findViewById(R.id.set_size_label);
        sizeValue = (TextView) findViewById(R.id.set_size_value);
        spaceLabel = (TextView) findViewById(R.id.set_space_label);
        spaceValue = (TextView) findViewById(R.id.set_space_value);
        spaceHint = (TextView) findViewById(R.id.set_space_hint);
        modeLabel = (TextView) findViewById(R.id.set_mode_label);
        bgPlayLabel = (TextView) findViewById(R.id.set_bgplay_label);
        bgPlayHint = (TextView) findViewById(R.id.set_bgplay_hint);
        sizeDown = (Button) findViewById(R.id.set_size_down);
        sizeUp = (Button) findViewById(R.id.set_size_up);
        spaceDown = (Button) findViewById(R.id.set_space_down);
        spaceUp = (Button) findViewById(R.id.set_space_up);
        bgToggle = (Button) findViewById(R.id.set_bgplay_toggle);
        themeRow = (LinearLayout) findViewById(R.id.set_theme_row);
        accentRow = (LinearLayout) findViewById(R.id.set_accent_row);
        modeRow = (LinearLayout) findViewById(R.id.set_mode_row);

        btnBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        sizeDown.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int v2 = SettingsStore.setLyricSp(SettingsActivity.this,
                        SettingsStore.lyricSp(SettingsActivity.this) - SettingsStore.STEP_LYRIC_SP);
                updateValues();
                Toast.makeText(SettingsActivity.this, "歌词字号 " + v2 + "sp",
                        Toast.LENGTH_SHORT).show();
            }
        });
        sizeUp.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int v2 = SettingsStore.setLyricSp(SettingsActivity.this,
                        SettingsStore.lyricSp(SettingsActivity.this) + SettingsStore.STEP_LYRIC_SP);
                updateValues();
                Toast.makeText(SettingsActivity.this, "歌词字号 " + v2 + "sp",
                        Toast.LENGTH_SHORT).show();
            }
        });
        spaceDown.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                SettingsStore.setLyricSpacing(SettingsActivity.this,
                        SettingsStore.lyricSpacing(SettingsActivity.this)
                                - SettingsStore.STEP_LYRIC_SPACING);
                updateValues();
            }
        });
        spaceUp.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                SettingsStore.setLyricSpacing(SettingsActivity.this,
                        SettingsStore.lyricSpacing(SettingsActivity.this)
                                + SettingsStore.STEP_LYRIC_SPACING);
                updateValues();
            }
        });
        bgToggle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean on = !SettingsStore.backgroundPlay(SettingsActivity.this);
                SettingsStore.setBackgroundPlay(SettingsActivity.this, on);
                updateValues();
                applyTheme(ThemeManager.palette(SettingsActivity.this));
            }
        });

        if (!SettingsStore.hasDefaultPlayMode(this)) {
            SettingsStore.setDefaultPlayMode(this, SettingsStore.playMode(this));
        }
        bindService(new Intent(this, PlaybackService.class), conn, Context.BIND_AUTO_CREATE);
        updateValues();
        applyTheme(ThemeManager.palette(this));
    }

    private void updateValues() {
        sizeValue.setText(SettingsStore.lyricSp(this) + "sp");
        spaceValue.setText(SettingsStore.lyricSpacing(this) + "dp");
        bgToggle.setText(SettingsStore.backgroundPlay(this) ? "开" : "关");
    }

    /** 皮肤或强调色变化后即时重绘整个设置页。 */
    public void applyTheme(ThemeManager.Palette p) {
        ((View) findViewById(R.id.set_top_bar).getParent()).setBackgroundColor(p.bg);
        findViewById(R.id.set_top_bar).setBackgroundColor(p.top);
        btnBack.setImageDrawable(new IconDrawable(IconDrawable.BACK, p.textPrimary, iconPx));
        titleText.setTextColor(p.textPrimary);
        secTheme.setTextColor(p.accent);
        secLyric.setTextColor(p.accent);
        secPlay.setTextColor(p.accent);
        Drawable secBar = ThemeManager.sectionBar(this, p);
        TextView[] sections = new TextView[] { secTheme, secLyric, secPlay };
        for (int i = 0; i < sections.length; i++) {
            sections[i].setCompoundDrawablesWithIntrinsicBounds(secBar, null, null, null);
            sections[i].setCompoundDrawablePadding(ThemeManager.dip(this, 8));
        }
        themeLabel.setTextColor(p.textSecondary);
        themeCurrent.setTextColor(p.accent);
        accentLabel.setTextColor(p.textSecondary);
        modeLabel.setTextColor(p.textSecondary);
        sizeLabel.setTextColor(p.textPrimary);
        spaceLabel.setTextColor(p.textPrimary);
        bgPlayLabel.setTextColor(p.textPrimary);
        sizeValue.setTextColor(p.textSecondary);
        spaceValue.setTextColor(p.textSecondary);
        spaceHint.setTextColor(p.textMuted);
        bgPlayHint.setTextColor(p.textMuted);
        Drawable action = ThemeManager.actionBg(this, p, false);
        sizeDown.setBackgroundDrawable(action);
        sizeUp.setBackgroundDrawable(action);
        spaceDown.setBackgroundDrawable(action);
        spaceUp.setBackgroundDrawable(action);
        sizeDown.setTextColor(p.textPrimary);
        sizeUp.setTextColor(p.textPrimary);
        spaceDown.setTextColor(p.textPrimary);
        spaceUp.setTextColor(p.textPrimary);
        boolean on = SettingsStore.backgroundPlay(this);
        bgToggle.setBackgroundDrawable(ThemeManager.chipBg(this, p, on));
        bgToggle.setTextColor(on ? Color.WHITE : p.textSecondary);
        updateValues();
        renderThemeRow(p);
        renderAccentRow(p);
        renderModeRow(p);
    }

    /** 预设皮肤：一行小巧圆形色点，当前皮肤名显示在右侧，选中项带强调色外环。 */
    private void renderThemeRow(final ThemeManager.Palette p) {
        themeRow.removeAllViews();
        int current = SettingsStore.theme(this);
        themeCurrent.setText(SettingsStore.themeName(current));
        int size = ThemeManager.dip(this, 32);
        for (int i = 0; i < SettingsStore.THEME_COUNT; i++) {
            final int theme = i;
            boolean selected = i == current;
            View dot = new View(this);
            dot.setBackgroundDrawable(ThemeManager.themeSwatch(this, p, theme, selected));
            dot.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    SettingsStore.setTheme(SettingsActivity.this, theme);
                    applyTheme(ThemeManager.palette(SettingsActivity.this));
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.rightMargin = ThemeManager.dip(this, 16);
            themeRow.addView(dot, lp);
        }
    }

    /** 自定义强调色：与皮肤一致的小圆点，紧凑一字排开。 */
    private void renderAccentRow(final ThemeManager.Palette p) {
        accentRow.removeAllViews();
        int custom = SettingsStore.customAccent(this);
        int[] choices = ThemeManager.ACCENT_CHOICES;

        TextView follow = makeChip("跟随皮肤", custom == 0, p);
        follow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                SettingsStore.setCustomAccent(SettingsActivity.this, 0);
                applyTheme(ThemeManager.palette(SettingsActivity.this));
            }
        });
        accentRow.addView(follow, chipLpFixed(88));

        int size = ThemeManager.dip(this, 30);
        for (int i = 0; i < choices.length; i++) {
            final int color = choices[i];
            View dot = new View(this);
            dot.setBackgroundDrawable(ThemeManager.colorDot(this, p, color, custom == color));
            dot.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    SettingsStore.setCustomAccent(SettingsActivity.this, color);
                    applyTheme(ThemeManager.palette(SettingsActivity.this));
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.rightMargin = ThemeManager.dip(this, 14);
            accentRow.addView(dot, lp);
        }
    }

    private void renderModeRow(final ThemeManager.Palette p) {
        modeRow.removeAllViews();
        int current = SettingsStore.defaultPlayMode(this);
        for (int i = 0; i < 3; i++) {
            final int mode = i;
            TextView chip = makeChip(SettingsStore.playModeLabel(mode), mode == current, p);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    SettingsStore.setDefaultPlayMode(SettingsActivity.this, mode);
                    SettingsStore.setPlayMode(SettingsActivity.this, mode);
                    if (service != null) {
                        service.setPlayMode(mode);
                    }
                    applyTheme(ThemeManager.palette(SettingsActivity.this));
                }
            });
            modeRow.addView(chip, chipLp());
        }
    }

    private TextView makeChip(String text, boolean selected, ThemeManager.Palette p) {
        TextView chip = new TextView(this);
        chip.setText(text);
        chip.setTextSize(13);
        chip.setGravity(Gravity.CENTER);
        chip.setPadding(ThemeManager.dip(this, 6), ThemeManager.dip(this, 6),
                ThemeManager.dip(this, 6), ThemeManager.dip(this, 6));
        chip.setBackgroundDrawable(ThemeManager.chipBg(this, p, selected));
        chip.setTextColor(selected ? Color.WHITE : p.textSecondary);
        return chip;
    }

    private LinearLayout.LayoutParams chipLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.rightMargin = ThemeManager.dip(this, 8);
        return lp;
    }

    private LinearLayout.LayoutParams chipLpFixed(float widthDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ThemeManager.dip(this, widthDp), LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = ThemeManager.dip(this, 8);
        return lp;
    }

    @Override
    protected void onDestroy() {
        if (bound) {
            unbindService(conn);
            bound = false;
        }
        super.onDestroy();
    }
}
