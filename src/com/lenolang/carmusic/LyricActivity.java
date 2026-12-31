package com.lenolang.carmusic;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.ServiceConnection;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;

/** 网易云车机版风格歌词页：黑底 + 云村红高亮当前行。 */
public class LyricActivity extends Activity {
    private static final int C_WHITE = 0xFFFFFFFF;
    private int cAccent = 0xFFEC4141;
    private int cSecondary = 0xFFA1A1A9;
    private int cMuted = 0xFF6C6C74;
    private ThemeManager.Palette pal;

    private TextView songText, lyricText, sizeLabel, timeText;
    private ImageButton btnTopBack, btnPrev, btnPlay, btnNext, btnBack, btnMode, btnFav;
    private ImageView lyricIcon;
    private View sizeGroup;
    private Button btnSizeDown, btnSizeUp;
    private Drawable actionNormal, actionActive;
    private int lastSizeAction = 0; // -1 = A- 最近点击，1 = A+ 最近点击，0 = 尚未点击
    private SeekBar seekBar;
    private int lyricSp;
    private PlaybackService service;
    private boolean bound = false;
    private boolean seeking = false;
    private int lastIndex = -2;
    private boolean lastPlaying = false;
    private int iconPx = 22;
    private int smallPx = 20;
    private int lastPlayMode = -1;
    private String lastFavKey = null;
    private List<PlaylistStore.Playlist> playlists = new ArrayList<PlaylistStore.Playlist>();
    private final Handler ui = new Handler();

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
        setContentView(R.layout.lyric);
        Fullscreen.apply(this);
        pal = ThemeManager.palette(this);
        cAccent = pal.accent;
        cSecondary = pal.textSecondary;
        cMuted = pal.textMuted;

        float density = getResources().getDisplayMetrics().density;
        iconPx = (int) (22 * density + 0.5f);
        smallPx = (int) (20 * density + 0.5f);
        playlists = PlaylistStore.loadAll(this);

        songText = (TextView) findViewById(R.id.lyric_song);
        lyricText = (TextView) findViewById(R.id.lyric_text);
        sizeLabel = (TextView) findViewById(R.id.lyric_size_label);
        lyricSp = SettingsStore.lyricSp(this);
        lyricText.setTextSize(TypedValue.COMPLEX_UNIT_SP, lyricSp);
        actionNormal = ThemeManager.actionBg(this, pal, false);
        actionActive = ThemeManager.actionBg(this, pal, true);
        sizeGroup = findViewById(R.id.lyric_size_group);
        btnSizeDown = (Button) findViewById(R.id.lyric_size_down);
        btnSizeUp = (Button) findViewById(R.id.lyric_size_up);
        seekBar = (SeekBar) findViewById(R.id.lyric_seek);
        timeText = (TextView) findViewById(R.id.lyric_time);
        lyricIcon = (ImageView) findViewById(R.id.lyric_icon);
        btnTopBack = (ImageButton) findViewById(R.id.lyric_top_back);
        btnPrev = (ImageButton) findViewById(R.id.lyric_prev);
        btnPlay = (ImageButton) findViewById(R.id.lyric_play);
        btnNext = (ImageButton) findViewById(R.id.lyric_next);
        btnBack = (ImageButton) findViewById(R.id.lyric_back);
        btnMode = (ImageButton) findViewById(R.id.lyric_mode);
        btnFav = (ImageButton) findViewById(R.id.lyric_fav);

        lyricIcon.setImageDrawable(new IconDrawable(IconDrawable.MUSIC, cAccent, (int) (20 * density)));
        setCenterIcon(btnTopBack, new IconDrawable(IconDrawable.BACK, controlIconColor(), (int) (18 * density)));
        setCenterIcon(btnPrev, new IconDrawable(IconDrawable.PREV, controlIconColor(), iconPx));
        setCenterIcon(btnNext, new IconDrawable(IconDrawable.NEXT, controlIconColor(), iconPx));
        setCenterIcon(btnBack, new IconDrawable(IconDrawable.LIST, controlIconColor(), iconPx));
        setCenterIcon(btnPlay, new IconDrawable(IconDrawable.PLAY, C_WHITE, iconPx));
        setCenterIcon(btnMode, new IconDrawable(IconDrawable.REPEAT_ALL, cSecondary, smallPx));
        setCenterIcon(btnFav, new IconDrawable(IconDrawable.HEART_OUTLINE, controlIconColor(), smallPx));

        View.OnClickListener finishListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        };
        btnTopBack.setOnClickListener(finishListener);
        btnBack.setOnClickListener(finishListener);
        // A- / A+ 两等分：左半整片变小（A- 变红），右半整片变大（A+ 变红）。
        // 子 Button 设 clickable=false，全部触摸统一由父容器按中线判定，绝不出现死区或重复触发。
        sizeGroup.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    // 以 A+ 按钮左缘为界：与两个可见按钮的分界线完全重合，右侧透明延伸也归 A+
                    boolean up = event.getX() >= btnSizeUp.getLeft();
                    applySize(lyricSp + (up ? SettingsStore.STEP_LYRIC_SP : -SettingsStore.STEP_LYRIC_SP),
                            up ? 1 : -1);
                }
                return true;
            }
        });
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                if (fromUser && service != null) {
                    int dur = service.getDuration();
                    timeText.setText(formatTime((int) (dur * (long) progress / 1000L))
                            + " / " + formatTime(dur));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar sb) {
                seeking = true;
            }

            @Override
            public void onStopTrackingTouch(SeekBar sb) {
                seeking = false;
                if (service != null) {
                    service.seekTo((int) (service.getDuration() * (long) sb.getProgress() / 1000L));
                    lastIndex = -2;
                }
            }
        });
        updateSizeLabel();
        btnPrev.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (service != null) {
                    service.prev();
                }
            }
        });
        btnPlay.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (service != null) {
                    service.toggle();
                }
            }
        });
        btnNext.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (service != null) {
                    service.next();
                }
            }
        });
        // 与主界面播放栏完全一致：播放模式三态轮播
        btnMode.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (service == null) {
                    return;
                }
                int nextMode = service.cyclePlayMode();
                updateModeFavButtons();
                Toast.makeText(LyricActivity.this, SettingsStore.playModeLabel(nextMode),
                        Toast.LENGTH_SHORT).show();
            }
        });
        // 与主界面播放栏完全一致：心形弹出歌单选择
        btnFav.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Song cur = service == null ? null : service.getCurrent();
                if (cur == null) {
                    Toast.makeText(LyricActivity.this, "还没有播放歌曲，先选一首歌吧",
                            Toast.LENGTH_SHORT).show();
                    return;
                }
                promptAddToPlaylist(cur, btnFav);
            }
        });

        Intent intent = new Intent(this, PlaybackService.class);
        bindService(intent, conn, Context.BIND_AUTO_CREATE);
        ui.postDelayed(refresh, 200);
    }

    /** 纯图标 ImageButton 零内边距，图标在按钮内上下左右严格居中。 */
    private static void setCenterIcon(ImageButton btn, Drawable icon) {
        btn.setImageDrawable(icon);
    }

    private void applySize(int next, int action) {
        lyricSp = SettingsStore.setLyricSp(this, next);
        lyricText.setTextSize(TypedValue.COMPLEX_UNIT_SP, lyricSp);
        lastSizeAction = action;
        updateSizeLabel();
        Lrc lrc = service == null ? null : service.getLrc();
        int idx = lrc == null ? -1 : lrc.indexAt(service.getPosition());
        lastIndex = idx;
        renderLyric(lrc, idx);
    }

    private void updateSizeLabel() {
        sizeLabel.setText(lyricSp + "sp");
        boolean downActive = lastSizeAction < 0;
        boolean upActive = lastSizeAction > 0;
        btnSizeDown.setTextColor(downActive ? cAccent : pal.textPrimary);
        btnSizeDown.setBackgroundDrawable(downActive ? actionActive : actionNormal);
        btnSizeUp.setTextColor(upActive ? cAccent : pal.textPrimary);
        btnSizeUp.setBackgroundDrawable(upActive ? actionActive : actionNormal);
    }

    private static String formatTime(int msec) {
        int sec = Math.max(0, msec / 1000);
        int m = sec / 60;
        int s = sec % 60;
        return (m < 10 ? "0" : "") + m + ":" + (s < 10 ? "0" : "") + s;
    }

    private void updatePlayButton(boolean playing) {
        if (playing == lastPlaying) {
            return;
        }
        lastPlaying = playing;
        setCenterIcon(btnPlay, new IconDrawable(
                playing ? IconDrawable.PAUSE : IconDrawable.PLAY, C_WHITE, iconPx));
    }

    private int controlIconColor() {
        return pal != null && pal.light ? pal.textPrimary : C_WHITE;
    }

    /** 歌词页播放栏模式键与心形键，状态与主界面实时同源。 */
    private void updateModeFavButtons() {
        int modeVal = service == null ? SettingsStore.playMode(this) : service.getPlayMode();
        if (modeVal != lastPlayMode) {
            lastPlayMode = modeVal;
            int kind = modeVal == SettingsStore.PLAY_LOOP_ONE ? IconDrawable.REPEAT_ONE
                    : (modeVal == SettingsStore.PLAY_SHUFFLE ? IconDrawable.SHUFFLE
                    : IconDrawable.REPEAT_ALL);
            int color = modeVal == SettingsStore.PLAY_LOOP_ALL ? cSecondary : cAccent;
            setCenterIcon(btnMode, new IconDrawable(kind, color, smallPx));
        }
        Song cur = service == null ? null : service.getCurrent();
        String rid = cur == null || cur.rid == null ? "" : cur.rid;
        int active = PlaylistStore.loadActive(this, playlists);
        boolean liked = rid.length() > 0 && active >= 0 && active < playlists.size()
                && PlaylistStore.contains(playlists.get(active).songs, rid);
        String key = rid + "|" + liked;
        if (!key.equals(lastFavKey)) {
            lastFavKey = key;
            setCenterIcon(btnFav, new IconDrawable(
                    liked ? IconDrawable.HEART : IconDrawable.HEART_OUTLINE,
                    liked ? cAccent : controlIconColor(), smallPx));
        }
    }

    /** 歌词页心形：云村圆角浮层选歌单，逻辑与主界面一致。 */
    private void promptAddToPlaylist(final Song s, final View anchor) {
        final int cardW = dip(250);
        final LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundDrawable(ThemeManager.popupBg(this, pal));
        card.setPadding(dip(6), dip(6), dip(6), dip(6));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dip(10), dip(7), dip(10), dip(7));
        ImageView headIcon = new ImageView(this);
        headIcon.setImageDrawable(new IconDrawable(IconDrawable.HEART, cAccent, dip(16)));
        LinearLayout.LayoutParams headIconLp = new LinearLayout.LayoutParams(dip(22), dip(22));
        headIconLp.rightMargin = dip(8);
        head.addView(headIcon, headIconLp);
        TextView title = new TextView(this);
        title.setText("添加到歌单");
        title.setTextColor(pal.textPrimary);
        title.setTextSize(15);
        title.setTypeface(null, Typeface.BOLD);
        head.addView(title, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView sub = new TextView(this);
        sub.setText(s.name);
        sub.setTextColor(pal.textMuted);
        sub.setTextSize(11);
        sub.setSingleLine(true);
        sub.setEllipsize(android.text.TextUtils.TruncateAt.END);
        head.addView(sub, new LinearLayout.LayoutParams(dip(100),
                LinearLayout.LayoutParams.WRAP_CONTENT));
        card.addView(head, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        View divider = new View(this);
        divider.setBackgroundColor(pal.stroke);
        card.addView(divider, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 1));

        ScrollView scroller = new ScrollView(this);
        final LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroller.addView(list, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        card.addView(scroller, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        final PopupWindow popup = new PopupWindow(ThemeManager.popupWrap(this, pal, card), cardW,
                LinearLayout.LayoutParams.WRAP_CONTENT, true);
        popup.setOutsideTouchable(true);
        popup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

        for (int i = 0; i < playlists.size(); i++) {
            final PlaylistStore.Playlist p = playlists.get(i);
            final boolean exists = PlaylistStore.contains(p.songs, s.rid);
            final LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(dip(46));
            row.setPadding(dip(10), 0, dip(10), 0);
            row.setBackgroundResource(R.drawable.nc_popup_row);

            ImageView rowIcon = new ImageView(this);
            rowIcon.setImageDrawable(new IconDrawable(IconDrawable.MUSIC,
                    exists ? cAccent : cSecondary, dip(14)));
            rowIcon.setBackgroundResource(R.drawable.nc_popup_icon);
            rowIcon.setPadding(dip(7), dip(7), dip(7), dip(7));
            LinearLayout.LayoutParams rowIconLp = new LinearLayout.LayoutParams(dip(28), dip(28));
            rowIconLp.rightMargin = dip(10);
            row.addView(rowIcon, rowIconLp);

            TextView name = new TextView(this);
            name.setText(p.name);
            name.setTextColor(pal.textPrimary);
            name.setTextSize(15);
            name.setSingleLine(true);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            row.addView(name, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView cnt = new TextView(this);
            cnt.setText(p.songs.size() + " 首");
            cnt.setTextColor(pal.textMuted);
            cnt.setTextSize(11);
            cnt.setPadding(dip(8), 0, dip(8), 0);
            row.addView(cnt);

            ImageView status = new ImageView(this);
            status.setImageDrawable(new IconDrawable(
                    exists ? IconDrawable.HEART : IconDrawable.HEART_OUTLINE,
                    exists ? cAccent : cSecondary, dip(16)));
            row.addView(status, new LinearLayout.LayoutParams(dip(28), dip(28)));

            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    popup.dismiss();
                    if (exists) {
                        Toast.makeText(LyricActivity.this,
                                "「" + p.name + "」中已有这首歌", Toast.LENGTH_LONG).show();
                        return;
                    }
                    p.songs.add(s);
                    PlaylistStore.saveAll(LyricActivity.this, playlists,
                            PlaylistStore.loadActive(LyricActivity.this, playlists));
                    lastFavKey = null;
                    Toast.makeText(LyricActivity.this,
                            getString(R.string.toast_added, p.name, s.name),
                            Toast.LENGTH_LONG).show();
                }
            });
            list.addView(row, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT));
        }

        View divider2 = new View(this);
        divider2.setBackgroundColor(pal.stroke);
        list.addView(divider2, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 1));

        LinearLayout newRow = new LinearLayout(this);
        newRow.setOrientation(LinearLayout.HORIZONTAL);
        newRow.setGravity(Gravity.CENTER_VERTICAL);
        newRow.setMinimumHeight(dip(46));
        newRow.setPadding(dip(10), 0, dip(10), 0);
        newRow.setBackgroundResource(R.drawable.nc_popup_row);
        TextView newIcon = new TextView(this);
        newIcon.setText("＋");
        newIcon.setTextColor(cAccent);
        newIcon.setTextSize(18);
        newIcon.setGravity(Gravity.CENTER);
        newIcon.setBackgroundResource(R.drawable.nc_popup_icon);
        LinearLayout.LayoutParams newIconLp = new LinearLayout.LayoutParams(dip(28), dip(28));
        newIconLp.rightMargin = dip(10);
        newRow.addView(newIcon, newIconLp);
        TextView newText = new TextView(this);
        newText.setText("新建歌单并加入");
        newText.setTextColor(cAccent);
        newText.setTextSize(14);
        newRow.addView(newText, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView arrow = new TextView(this);
        arrow.setText("›");
        arrow.setTextColor(cAccent);
        arrow.setTextSize(20);
        newRow.addView(arrow);
        newRow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                popup.dismiss();
                promptNewPlaylist(s);
            }
        });
        list.addView(newRow, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        card.measure(View.MeasureSpec.makeMeasureSpec(cardW, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.UNSPECIFIED);
        int[] loc = new int[2];
        anchor.getLocationOnScreen(loc);
        int sw = getResources().getDisplayMetrics().widthPixels;
        int sh = getResources().getDisplayMetrics().heightPixels;
        int maxUp = loc[1] - dip(50);
        int maxDown = sh - (loc[1] + anchor.getHeight()) - dip(10);
        boolean above = maxUp >= maxDown;
        int maxH = Math.max(dip(120), above ? maxUp - dip(6) : maxDown - dip(6));
        int ph = Math.min(card.getMeasuredHeight(), Math.min(dip(260), maxH));
        int x = Math.max(dip(8), Math.min(loc[0] + anchor.getWidth() - cardW, sw - cardW - dip(8)));
        int y = above ? loc[1] - ph - dip(6) : loc[1] + anchor.getHeight() + dip(6);
        y = Math.max(dip(48), Math.min(y, sh - ph - dip(6)));
        popup.setWidth(cardW);
        popup.setHeight(ph);
        popup.showAtLocation(anchor, Gravity.TOP | Gravity.LEFT, x, y);
    }

    private void promptNewPlaylist(final Song s) {
        final EditText edit = new EditText(this);
        edit.setHint("输入歌单名称");
        edit.setTextColor(C_WHITE);
        edit.setTextSize(16);
        new AlertDialog.Builder(this)
                .setTitle("新建歌单")
                .setView(edit)
                .setPositiveButton("创建并加入", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String name = edit.getText().toString().trim();
                        if (name.length() == 0) {
                            Toast.makeText(LyricActivity.this, "请输入歌单名称",
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }
                        PlaylistStore.Playlist p = new PlaylistStore.Playlist(name);
                        p.songs.add(s);
                        playlists.add(p);
                        PlaylistStore.saveAll(LyricActivity.this, playlists, playlists.size() - 1);
                        lastFavKey = null;
                        Toast.makeText(LyricActivity.this,
                                getString(R.string.toast_added, name, s.name),
                                Toast.LENGTH_LONG).show();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private int dip(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private final Runnable refresh = new Runnable() {
        @Override
        public void run() {
            if (service != null) {
                Song cur = service.getCurrent();
                songText.setText(cur == null ? "" : cur.display());
                updatePlayButton(service.isPlaying());
                updateModeFavButtons();
                int pos = service.getPosition();
                int dur = service.getDuration();
                if (!seeking) {
                    int p = dur > 0 ? (int) (1000L * pos / dur) : 0;
                    if (p < 0) {
                        p = 0;
                    } else if (p > 1000) {
                        p = 1000;
                    }
                    seekBar.setProgress(p);
                    timeText.setText(formatTime(pos) + " / " + formatTime(dur));
                }
                Lrc lrc = service.getLrc();
                int idx = lrc.indexAt(pos);
                if (idx != lastIndex) {
                    lastIndex = idx;
                    renderLyric(lrc, idx);
                }
            }
            ui.postDelayed(this, 200);
        }
    };

    private void renderLyric(Lrc lrc, int idx) {
        if (lrc == null || lrc.lines().size() == 0 || idx < 0) {
            lyricText.setText(R.string.status_no_lyric);
            return;
        }
        int from = Math.max(0, idx - 2);
        int to = Math.min(lrc.lines().size() - 1, idx + 3);
        StringBuilder sb = new StringBuilder();
        List<int[]> ranges = new ArrayList<int[]>();
        for (int i = from; i <= to; i++) {
            int lineStart = sb.length();
            sb.append(lrc.lines().get(i).text).append('\n');
            ranges.add(new int[] { lineStart, sb.length(), Math.abs(i - idx) });
        }
        SpannableString sp = new SpannableString(sb.toString());
        for (int[] r : ranges) {
            if (r[2] == 0) {
                sp.setSpan(new ForegroundColorSpan(cAccent), r[0], r[1],
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                sp.setSpan(new StyleSpan(Typeface.BOLD), r[0], r[1],
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                sp.setSpan(new RelativeSizeSpan(1.16f), r[0], r[1],
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            } else {
                int color = r[2] == 1 ? pal.textPrimary : pal.textMuted;
                sp.setSpan(new ForegroundColorSpan(color), r[0], r[1],
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }
        lyricText.setText(sp);
    }

    /** 皮肤 / 行距 / 字号设置变化时即时重绘歌词页。 */
    public void applyTheme(ThemeManager.Palette p) {
        pal = p;
        cAccent = p.accent;
        cSecondary = p.textSecondary;
        cMuted = p.textMuted;
        actionNormal = ThemeManager.actionBg(this, p, false);
        actionActive = ThemeManager.actionBg(this, p, true);

        ((View) findViewById(R.id.lyric_top_bar).getParent()).setBackgroundColor(p.bg);
        findViewById(R.id.lyric_top_bar).setBackgroundColor(p.top);
        findViewById(R.id.lyric_player_bar).setBackgroundDrawable(
                ThemeManager.roundRect(this, p.bar, 10, 0));
        lyricText.setTextColor(p.textPrimary);
        lyricText.setLineSpacing(ThemeManager.dp(this, SettingsStore.lyricSpacing(this)), 1f);
        songText.setTextColor(p.textPrimary);
        sizeLabel.setTextColor(p.textSecondary);
        timeText.setTextColor(p.textSecondary);
        lyricIcon.setImageDrawable(new IconDrawable(IconDrawable.MUSIC, p.accent,
                (int) (20 * getResources().getDisplayMetrics().density)));
        btnPrev.setImageDrawable(new IconDrawable(IconDrawable.PREV, controlIconColor(), iconPx));
        btnNext.setImageDrawable(new IconDrawable(IconDrawable.NEXT, controlIconColor(), iconPx));
        btnBack.setImageDrawable(new IconDrawable(IconDrawable.LIST, controlIconColor(), iconPx));
        btnTopBack.setImageDrawable(new IconDrawable(IconDrawable.BACK, controlIconColor(),
                (int) (18 * getResources().getDisplayMetrics().density)));
        btnPlay.setBackgroundDrawable(ThemeManager.oval(p.accent));
        seekBar.setProgressDrawable(ThemeManager.progress(this, p.stroke, p.accent, 3));
        lastPlayMode = -1;
        lastFavKey = null;
        updateSizeLabel();
        updateModeFavButtons();
        Lrc lrc = service == null ? null : service.getLrc();
        renderLyric(lrc, lastIndex);
    }

    @Override
    protected void onResume() {
        super.onResume();
        playlists = PlaylistStore.loadAll(this);
        lastFavKey = null;
        ThemeManager.apply(this);
    }

    @Override
    protected void onDestroy() {
        ui.removeCallbacks(refresh);
        if (bound) {
            unbindService(conn);
            bound = false;
        }
        super.onDestroy();
    }
}
