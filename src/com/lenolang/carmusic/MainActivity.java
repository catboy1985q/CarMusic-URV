package com.lenolang.carmusic;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.ServiceConnection;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.AsyncTask;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.PopupWindow;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** 网易云车机版风格主界面：在线搜歌 + 多个歌单 + 按曲风随机 + 播放控制。 */
public class MainActivity extends Activity {
    /** 动态皮肤色，applyTheme() 时随主题刷新，下方所有动态控件自动跟随。 */
    private int cAccent = 0xFFEC4141;
    private int cWhite = 0xFFFFFFFF;
    private int cSecondary = 0xFFA1A1A9;
    private int cMuted = 0xFF6C6C74;
    private ThemeManager.Palette pal;

    private static final int MODE_SEARCH = 0;
    private static final int MODE_PLAYLIST = 1;
    private static final int MODE_GENRE = 2;
    private static final int MODE_ARTIST = 3;
    private static final int MODE_RECENT = 4;
    private static final int MODE_DISCOVER = 5;

    private static final String[] GENRES = new String[] {
            "摇滚", "流行", "民谣", "古典", "电子", "说唱", "抒情", "怀旧", "爵士", "古风"
    };

    private EditText searchInput;
    private Button searchBtn;
    private ImageButton btnPrev, btnPlay, btnNext, btnList, btnFav, btnMode;
    private Button navSearch, navDiscover, navPlaylist, navGenre, navArtist, navRecent, navLyric;
    private Button discoverRadio;
    private Button playlistPlayAll, playlistClear, playlistRename, playlistDelete;
    private Button genreRefresh, genrePlay;
    private Button artistRefresh, artistPlay;
    private Button recentPlay, recentClear;
    private TextView statusText, listHint, nowPlaying, timeText, navCount, topBrand;
    private View topBar, navSide, playerBar;
    private TextView playlistTitle, genreTitle, artistTitle, recentTitle, discoverTitle;
    private ImageView appIcon, nowIcon, cardSearchIcon, cardPlayIcon, cardFavIcon;
    private TextView cardSearchTitle, cardSearchSub, cardPlayTitle, cardPlaySub, cardFavTitle, cardFavSub;
    private DiscDrawable disc;
    private ProgressBar playProgress;
    private ListView songList;
    private LinearLayout searchArea, playlistArea, genreArea, artistArea, recentArea, discoverArea;
    private LinearLayout playlistTabs, genreTabs, artistTabs, discoverTabs;
    private HorizontalScrollView playlistScroller, genreScroller, artistScroller, discoverScroller;
    private View cardSearch, cardPlay, cardFav, nowInfo;
    private SongAdapter adapter;

    private List<Song> songs = new ArrayList<Song>();
    private List<Song> recentSongs = new ArrayList<Song>();
    private List<PlaylistStore.Playlist> playlists = new ArrayList<PlaylistStore.Playlist>();
    private List<String> artists = new ArrayList<String>();
    private int activePlaylist = 0;
    private int mode = MODE_SEARCH;
    private String currentGenre = GENRES[0];
    private String currentArtist = "";
    private boolean artistLoaded = false;
    private final Random random = new Random();
    private boolean genreBusy = false;
    private boolean artistBusy = false;
    private boolean discoverBusy = false;
    private String currentChart = DiscoverStore.CHARTS[0][0];
    private boolean radioMode = false;
    private PlaybackService service;
    private final Handler ui = new Handler();
    private boolean bound = false;
    private int iconPx = 22;
    private int navIconPx = 17;
    private int heartPx = 18;
    private boolean lastPlaying = false;
    private String lastCurrentRid = "";
    private int lastPlayMode = -1;
    private String lastFavKey = null;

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
        setContentView(R.layout.main);
        Fullscreen.apply(this);
        pal = ThemeManager.palette(this);
        cAccent = pal.accent;
        cSecondary = pal.textSecondary;
        cMuted = pal.textMuted;

        float density = getResources().getDisplayMetrics().density;
        iconPx = (int) (22 * density + 0.5f);
        playlists = PlaylistStore.loadAll(this);
        activePlaylist = PlaylistStore.loadActive(this, playlists);
        artists = ArtistStore.loadAll(this);
        currentArtist = ArtistStore.loadCurrent(this, artists);
        recentSongs = RecentStore.load(this);

        searchInput = (EditText) findViewById(R.id.search_input);
        searchBtn = (Button) findViewById(R.id.search_btn);
        statusText = (TextView) findViewById(R.id.status_text);
        listHint = (TextView) findViewById(R.id.list_hint);
        nowPlaying = (TextView) findViewById(R.id.now_playing);
        timeText = (TextView) findViewById(R.id.time_text);
        topBar = findViewById(R.id.top_bar);
        navSide = findViewById(R.id.nav_side);
        playerBar = findViewById(R.id.player_bar);
        topBrand = (TextView) findViewById(R.id.top_brand);
        appIcon = (ImageView) findViewById(R.id.app_icon);
        nowIcon = (ImageView) findViewById(R.id.now_icon);
        cardSearchIcon = (ImageView) findViewById(R.id.card_search_icon);
        cardSearchTitle = (TextView) findViewById(R.id.card_search_title_text);
        cardSearchSub = (TextView) findViewById(R.id.card_search_sub_text);
        cardPlayTitle = (TextView) findViewById(R.id.card_play_title_text);
        cardPlaySub = (TextView) findViewById(R.id.card_play_sub_text);
        cardFavTitle = (TextView) findViewById(R.id.card_fav_title_text);
        cardFavSub = (TextView) findViewById(R.id.card_fav_sub_text);
        cardPlayIcon = (ImageView) findViewById(R.id.card_play_icon);
        cardFavIcon = (ImageView) findViewById(R.id.card_fav_icon);
        navCount = (TextView) findViewById(R.id.nav_count);
        playlistTitle = (TextView) findViewById(R.id.playlist_title);
        genreTitle = (TextView) findViewById(R.id.genre_title);
        artistTitle = (TextView) findViewById(R.id.artist_title);
        playProgress = (ProgressBar) findViewById(R.id.play_progress);
        songList = (ListView) findViewById(R.id.song_list);
        searchArea = (LinearLayout) findViewById(R.id.search_area);
        playlistArea = (LinearLayout) findViewById(R.id.playlist_area);
        genreArea = (LinearLayout) findViewById(R.id.genre_area);
        artistArea = (LinearLayout) findViewById(R.id.artist_area);
        recentArea = (LinearLayout) findViewById(R.id.recent_area);
        discoverArea = (LinearLayout) findViewById(R.id.discover_area);
        discoverTabs = (LinearLayout) findViewById(R.id.discover_tabs);
        discoverScroller = (HorizontalScrollView) findViewById(R.id.discover_scroller);
        discoverTitle = (TextView) findViewById(R.id.discover_title);
        discoverRadio = (Button) findViewById(R.id.discover_radio);
        recentTitle = (TextView) findViewById(R.id.recent_title);
        recentPlay = (Button) findViewById(R.id.recent_play);
        recentClear = (Button) findViewById(R.id.recent_clear);
        playlistTabs = (LinearLayout) findViewById(R.id.playlist_tabs);
        genreTabs = (LinearLayout) findViewById(R.id.genre_tabs);
        artistTabs = (LinearLayout) findViewById(R.id.artist_tabs);
        playlistScroller = (HorizontalScrollView) findViewById(R.id.playlist_scroller);
        genreScroller = (HorizontalScrollView) findViewById(R.id.genre_scroller);
        artistScroller = (HorizontalScrollView) findViewById(R.id.artist_scroller);
        cardSearch = findViewById(R.id.card_search);
        cardPlay = findViewById(R.id.card_play);
        cardFav = findViewById(R.id.card_fav);
        navSearch = (Button) findViewById(R.id.nav_search);
        navDiscover = (Button) findViewById(R.id.nav_discover);
        navPlaylist = (Button) findViewById(R.id.nav_playlist);
        navGenre = (Button) findViewById(R.id.nav_genre);
        navArtist = (Button) findViewById(R.id.nav_artist);
        navRecent = (Button) findViewById(R.id.nav_recent);
        navLyric = (Button) findViewById(R.id.nav_lyric);
        playlistPlayAll = (Button) findViewById(R.id.playlist_play_all);
        playlistClear = (Button) findViewById(R.id.playlist_clear);
        playlistRename = (Button) findViewById(R.id.playlist_rename);
        playlistDelete = (Button) findViewById(R.id.playlist_delete);
        genreRefresh = (Button) findViewById(R.id.genre_refresh);
        genrePlay = (Button) findViewById(R.id.genre_play);
        artistRefresh = (Button) findViewById(R.id.artist_refresh);
        artistPlay = (Button) findViewById(R.id.artist_play);
        btnPrev = (ImageButton) findViewById(R.id.btn_prev);
        btnPlay = (ImageButton) findViewById(R.id.btn_play);
        nowInfo = findViewById(R.id.now_info);
        btnNext = (ImageButton) findViewById(R.id.btn_next);
        btnList = (ImageButton) findViewById(R.id.btn_list);
        btnFav = (ImageButton) findViewById(R.id.btn_fav);
        btnMode = (ImageButton) findViewById(R.id.btn_mode);

        int small = (int) (18 * density + 0.5f);
        navIconPx = (int) (17 * density + 0.5f);
        heartPx = (int) (18 * density + 0.5f);
        int big = (int) (26 * density + 0.5f);
        int discPx = (int) (42 * density + 0.5f);

        appIcon.setImageResource(R.drawable.ic_launcher);
        disc = new DiscDrawable(discPx, false);
        nowIcon.setImageDrawable(disc);
        cardSearchIcon.setImageDrawable(new IconDrawable(IconDrawable.SEARCH, cWhite, big));
        cardPlayIcon.setImageDrawable(new IconDrawable(IconDrawable.PLAY, cWhite, big));
        cardFavIcon.setImageDrawable(new IconDrawable(IconDrawable.HEART, cWhite, big));
        setLeftIcon(navSearch, new IconDrawable(IconDrawable.SEARCH, cAccent, navIconPx));
        setLeftIcon(navDiscover, new IconDrawable(IconDrawable.DISCOVER, cSecondary, navIconPx));
        setLeftIcon(navPlaylist, new IconDrawable(IconDrawable.HEART, cSecondary, navIconPx));
        setLeftIcon(navGenre, new IconDrawable(IconDrawable.DICE, cSecondary, navIconPx));
        setLeftIcon(navArtist, new IconDrawable(IconDrawable.ARTIST, cSecondary, navIconPx));
        setLeftIcon(navRecent, new IconDrawable(IconDrawable.CLOCK, cSecondary, navIconPx));
        setLeftIcon(navLyric, new IconDrawable(IconDrawable.LYRIC, cSecondary, navIconPx));
        searchInput.setCompoundDrawablesWithIntrinsicBounds(
                new IconDrawable(IconDrawable.SEARCH, cMuted, small), null, null, null);
        int ctrl = controlIconColor();
        setCenterIcon(btnPrev, new IconDrawable(IconDrawable.PREV, ctrl, iconPx));
        setCenterIcon(btnNext, new IconDrawable(IconDrawable.NEXT, ctrl, iconPx));
        setCenterIcon(btnList, new IconDrawable(IconDrawable.LIST, ctrl, iconPx));
        setCenterIcon(btnPlay, new IconDrawable(IconDrawable.PLAY, cWhite, iconPx));
        setCenterIcon(btnFav, new IconDrawable(IconDrawable.HEART_OUTLINE, controlIconColor(), (int) (20 * density + 0.5f)));

        adapter = new SongAdapter();
        songList.setAdapter(adapter);

        topBrand.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showTopMenu(v);
            }
        });
        searchBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                doSearch();
            }
        });
        searchInput.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_SEARCH
                        || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                    doSearch();
                    return true;
                }
                return false;
            }
        });

        navSearch.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setMode(MODE_SEARCH);
                searchInput.requestFocus();
            }
        });
        navDiscover.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setMode(MODE_DISCOVER);
                if (songs.size() == 0 && !discoverBusy) {
                    loadDiscoverChart(currentChart);
                }
            }
        });
        discoverRadio.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                loadHeartRadio();
            }
        });
        navPlaylist.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setMode(MODE_PLAYLIST);
            }
        });
        navGenre.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setMode(MODE_GENRE);
                if (songs.size() == 0) {
                    loadGenre();
                }
            }
        });
        navArtist.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setMode(MODE_ARTIST);
                if (!artistLoaded) {
                    loadArtist();
                }
            }
        });
        navRecent.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setMode(MODE_RECENT);
            }
        });
        navLyric.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, LyricActivity.class));
            }
        });

        cardSearch.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setMode(MODE_SEARCH);
                searchInput.requestFocus();
            }
        });
        cardPlay.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                playCurrentOrToggle();
            }
        });
        cardFav.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setMode(MODE_PLAYLIST);
            }
        });

        playlistPlayAll.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                List<Song> cur = activeSongs();
                if (service == null || cur.size() == 0) {
                    Toast.makeText(MainActivity.this, R.string.playlist_empty, Toast.LENGTH_SHORT).show();
                    return;
                }
                service.setPlaylist(new ArrayList<Song>(cur));
                service.play(0);
            }
        });
        playlistClear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                List<Song> cur = activeSongs();
                if (cur.size() == 0) {
                    return;
                }
                cur.clear();
                savePlaylists();
                updateCounts();
                renderPlaylistTabs();
                adapter.notifyDataSetChanged();
                Toast.makeText(MainActivity.this, R.string.toast_cleared, Toast.LENGTH_SHORT).show();
            }
        });
        playlistRename.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                promptPlaylistName(active().name, false);
            }
        });
        playlistDelete.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmDeletePlaylist();
            }
        });

        genreRefresh.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                loadGenre();
            }
        });
        genrePlay.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (service == null || songs.size() == 0) {
                    Toast.makeText(MainActivity.this, "请先随机获取歌曲", Toast.LENGTH_SHORT).show();
                    return;
                }
                service.setPlaylist(new ArrayList<Song>(songs));
                service.play(0);
            }
        });

        artistRefresh.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                loadArtist();
            }
        });
        artistPlay.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (service == null || songs.size() == 0) {
                    Toast.makeText(MainActivity.this, "请先选择歌手获取歌曲", Toast.LENGTH_SHORT).show();
                    return;
                }
                service.setPlaylist(new ArrayList<Song>(songs));
                service.play(0);
            }
        });

        recentPlay.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (service == null || recentSongs.size() == 0) {
                    Toast.makeText(MainActivity.this, R.string.recent_empty, Toast.LENGTH_SHORT).show();
                    return;
                }
                service.setPlaylist(new ArrayList<Song>(recentSongs));
                service.play(0);
            }
        });
        recentClear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (recentSongs.size() == 0) {
                    return;
                }
                recentSongs.clear();
                RecentStore.clear(MainActivity.this);
                updateCounts();
                updateRecentHint();
                adapter.notifyDataSetChanged();
                Toast.makeText(MainActivity.this, R.string.recent_cleared, Toast.LENGTH_SHORT).show();
            }
        });

        btnPrev.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (service == null || service.getPlaylist().size() == 0) {
                    Toast.makeText(MainActivity.this, "还没有播放歌曲", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (service.getPlaylist().size() == 1) {
                    Toast.makeText(MainActivity.this, "播放队列只有 1 首", Toast.LENGTH_SHORT).show();
                    return;
                }
                service.prev();
            }
        });
        btnPlay.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                playCurrentOrToggle();
            }
        });
        btnNext.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (service == null || service.getPlaylist().size() == 0) {
                    Toast.makeText(MainActivity.this, "还没有播放歌曲", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (service.getPlaylist().size() == 1) {
                    Toast.makeText(MainActivity.this, "播放队列只有 1 首", Toast.LENGTH_SHORT).show();
                    return;
                }
                service.next();
            }
        });
        View.OnClickListener openLyric = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, LyricActivity.class));
            }
        };
        nowInfo.setOnClickListener(openLyric);
        // 列表按钮：与主流音乐 App 一致，弹出「播放队列」浮层，任何页面都有响应
        btnList.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showQueuePopup(v);
            }
        });
        // 播放栏心形：与歌曲行心形一致，点开歌单选择浮层（歌单模式为移出当前歌单）
        btnFav.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Song cur = service == null ? null : service.getCurrent();
                if (cur == null) {
                    Toast.makeText(MainActivity.this, "还没有播放歌曲，先选一首歌吧",
                            Toast.LENGTH_SHORT).show();
                    return;
                }
                handleRowAction(cur, -1, btnFav);
            }
        });
        // 播放模式：顺序循环 → 单曲循环 → 随机播放（网易云风格）
        btnMode.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (service == null) {
                    return;
                }
                int nextMode = service.cyclePlayMode();
                updateModeButton();
                updateFavButton();
                Toast.makeText(MainActivity.this, SettingsStore.playModeLabel(nextMode),
                        Toast.LENGTH_SHORT).show();
            }
        });

        setMode(MODE_SEARCH);
        Intent intent = new Intent(this, PlaybackService.class);
        startService(intent);
        bindService(intent, conn, Context.BIND_AUTO_CREATE);
        ui.postDelayed(refresh, 300);
    }

    private static void setLeftIcon(Button btn, Drawable icon) {
        btn.setCompoundDrawablesWithIntrinsicBounds(icon, null, null, null);
    }

    /** 纯图标 ImageButton 零内边距，图标在按钮内上下左右严格居中。 */
    private static void setCenterIcon(ImageButton btn, Drawable icon) {
        btn.setImageDrawable(icon);
    }

    private PlaylistStore.Playlist active() {
        if (activePlaylist < 0 || activePlaylist >= playlists.size()) {
            activePlaylist = 0;
        }
        return playlists.get(activePlaylist);
    }

    private List<Song> activeSongs() {
        return active().songs;
    }

    private void savePlaylists() {
        PlaylistStore.saveAll(this, playlists, activePlaylist);
    }

    private List<Song> currentData() {
        if (mode == MODE_PLAYLIST) {
            return activeSongs();
        }
        if (mode == MODE_RECENT) {
            return recentSongs;
        }
        return songs;
    }

    /** 尚未选歌时直接播放当前页面列表，避免底部播放按钮无响应。 */
    private void playCurrentOrToggle() {
        if (service == null) {
            return;
        }
        if (service.getCurrent() == null && currentData().size() > 0) {
            service.setPlaylist(new ArrayList<Song>(currentData()));
            service.play(0);
        } else if (service.getCurrent() == null) {
            Toast.makeText(this, "还没有播放歌曲，先选一首歌吧", Toast.LENGTH_SHORT).show();
        } else {
            service.toggle();
        }
    }

    private void setMode(int newMode) {
        mode = newMode;
        searchArea.setVisibility(mode == MODE_SEARCH ? View.VISIBLE : View.GONE);
        playlistArea.setVisibility(mode == MODE_PLAYLIST ? View.VISIBLE : View.GONE);
        genreArea.setVisibility(mode == MODE_GENRE ? View.VISIBLE : View.GONE);
        artistArea.setVisibility(mode == MODE_ARTIST ? View.VISIBLE : View.GONE);
        recentArea.setVisibility(mode == MODE_RECENT ? View.VISIBLE : View.GONE);
        discoverArea.setVisibility(mode == MODE_DISCOVER ? View.VISIBLE : View.GONE);
        navSearch.setSelected(mode == MODE_SEARCH);
        navDiscover.setSelected(mode == MODE_DISCOVER);
        navPlaylist.setSelected(mode == MODE_PLAYLIST);
        navGenre.setSelected(mode == MODE_GENRE);
        navArtist.setSelected(mode == MODE_ARTIST);
        navRecent.setSelected(mode == MODE_RECENT);
        navSearch.setBackgroundDrawable(ThemeManager.sideItemBg(this, pal, mode == MODE_SEARCH));
        navDiscover.setBackgroundDrawable(ThemeManager.sideItemBg(this, pal, mode == MODE_DISCOVER));
        navPlaylist.setBackgroundDrawable(ThemeManager.sideItemBg(this, pal, mode == MODE_PLAYLIST));
        navGenre.setBackgroundDrawable(ThemeManager.sideItemBg(this, pal, mode == MODE_GENRE));
        navArtist.setBackgroundDrawable(ThemeManager.sideItemBg(this, pal, mode == MODE_ARTIST));
        navRecent.setBackgroundDrawable(ThemeManager.sideItemBg(this, pal, mode == MODE_RECENT));
        navLyric.setBackgroundDrawable(ThemeManager.sideItemBg(this, pal, false));
        navSearch.setTextColor(mode == MODE_SEARCH ? pal.textPrimary : cSecondary);
        navDiscover.setTextColor(mode == MODE_DISCOVER ? pal.textPrimary : cSecondary);
        navPlaylist.setTextColor(mode == MODE_PLAYLIST ? pal.textPrimary : cSecondary);
        navGenre.setTextColor(mode == MODE_GENRE ? pal.textPrimary : cSecondary);
        navArtist.setTextColor(mode == MODE_ARTIST ? pal.textPrimary : cSecondary);
        navRecent.setTextColor(mode == MODE_RECENT ? pal.textPrimary : cSecondary);
        navLyric.setTextColor(pal.textPrimary);
        setLeftIcon(navSearch, new IconDrawable(IconDrawable.SEARCH,
                mode == MODE_SEARCH ? cAccent : cSecondary, navIconPx));
        setLeftIcon(navDiscover, new IconDrawable(IconDrawable.DISCOVER,
                mode == MODE_DISCOVER ? cAccent : cSecondary, navIconPx));
        setLeftIcon(navPlaylist, new IconDrawable(IconDrawable.HEART,
                mode == MODE_PLAYLIST ? cAccent : cSecondary, navIconPx));
        setLeftIcon(navGenre, new IconDrawable(IconDrawable.DICE,
                mode == MODE_GENRE ? cAccent : cSecondary, navIconPx));
        setLeftIcon(navArtist, new IconDrawable(IconDrawable.ARTIST,
                mode == MODE_ARTIST ? cAccent : cSecondary, navIconPx));
        setLeftIcon(navRecent, new IconDrawable(IconDrawable.CLOCK,
                mode == MODE_RECENT ? cAccent : cSecondary, navIconPx));
        setLeftIcon(navLyric, new IconDrawable(IconDrawable.LYRIC, cSecondary, navIconPx));
        updateCounts();
        if (mode == MODE_PLAYLIST) {
            renderPlaylistTabs();
            listHint.setText(activeSongs().size() == 0
                    ? getString(R.string.playlist_empty)
                    : "点击歌曲播放，点心形图标可移出当前歌单");
        } else if (mode == MODE_GENRE) {
            renderGenreTabs();
            listHint.setText(R.string.genre_hint);
        } else if (mode == MODE_ARTIST) {
            renderArtistTabs();
            listHint.setText(R.string.artist_hint);
        } else if (mode == MODE_RECENT) {
            updateRecentHint();
        } else if (mode == MODE_DISCOVER) {
            renderDiscoverTabs();
            listHint.setText(radioMode
                    ? R.string.discover_radio_hint : R.string.discover_hint);
        } else {
            listHint.setText("点击歌曲播放，点心形图标选择歌单加入");
        }
        adapter.notifyDataSetChanged();
    }

    private void updateRecentHint() {
        listHint.setText(recentSongs.size() == 0
                ? getString(R.string.recent_empty)
                : getString(R.string.recent_hint));
    }

    private void updateCounts() {
        navCount.setText(playlists.size() + " 个歌单 · " + activeSongs().size() + " 首");
        playlistTitle.setText(getString(R.string.playlist_count, active().name, activeSongs().size()));
        genreTitle.setText(getString(R.string.genre_title, currentGenre));
        artistTitle.setText(getString(R.string.artist_title, currentArtist));
        recentTitle.setText(getString(R.string.recent_count, recentSongs.size()));
        discoverTitle.setText(getString(R.string.discover_title,
                radioMode ? getString(R.string.discover_radio) : currentChart));
    }

    private Button chip(String text, boolean selected) {
        Button b = new Button(this);
        b.setBackgroundDrawable(ThemeManager.chipBg(this, pal, selected));
        b.setTextColor(selected ? cWhite : cSecondary);
        b.setTextSize(13);
        b.setTypeface(null, android.graphics.Typeface.BOLD);
        b.setPadding((int) (14 * getResources().getDisplayMetrics().density),
                0, (int) (14 * getResources().getDisplayMetrics().density), 0);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setText(text);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                (int) (30 * getResources().getDisplayMetrics().density));
        lp.leftMargin = (int) (6 * getResources().getDisplayMetrics().density);
        b.setLayoutParams(lp);
        return b;
    }

    /** 标签条自动滚到当前选中项，避免进入页面时看不到自己选的歌单/曲风/歌手。 */
    private void scrollTabIntoView(final HorizontalScrollView scroller,
                                   final LinearLayout tabs, final int index) {
        scroller.post(new Runnable() {
            @Override
            public void run() {
                if (index < 0 || index >= tabs.getChildCount() || scroller.getWidth() <= 0) {
                    return;
                }
                View child = tabs.getChildAt(index);
                int left = child.getLeft();
                int right = child.getRight();
                int pad = (int) (12 * getResources().getDisplayMetrics().density);
                int sLeft = scroller.getScrollX();
                int sRight = sLeft + scroller.getWidth();
                if (left < sLeft + pad) {
                    scroller.scrollTo(Math.max(0, left - pad), 0);
                } else if (right > sRight - pad) {
                    scroller.scrollTo(right - scroller.getWidth() + pad, 0);
                }
            }
        });
    }

    private int indexOf(String[] list, String value) {
        for (int i = 0; i < list.length; i++) {
            if (list[i].equals(value)) {
                return i;
            }
        }
        return 0;
    }

    private int indexOf(List<String> list, String value) {
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).equals(value)) {
                return i;
            }
        }
        return 0;
    }

    private void renderPlaylistTabs() {
        playlistTabs.removeAllViews();
        for (int i = 0; i < playlists.size(); i++) {
            final int idx = i;
            PlaylistStore.Playlist p = playlists.get(i);
            boolean sel = idx == activePlaylist;
            Button b = chip(p.name + " (" + p.songs.size() + ")", sel);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    activePlaylist = idx;
                    savePlaylists();
                    setMode(MODE_PLAYLIST);
                }
            });
            playlistTabs.addView(b);
        }
        Button add = chip(getString(R.string.playlist_new), false);
        add.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                promptPlaylistName("", true);
            }
        });
        playlistTabs.addView(add);
        scrollTabIntoView(playlistScroller, playlistTabs, activePlaylist);
    }

    private void renderGenreTabs() {
        genreTabs.removeAllViews();
        for (int i = 0; i < GENRES.length; i++) {
            final String g = GENRES[i];
            boolean sel = g.equals(currentGenre);
            Button b = chip(g, sel);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    currentGenre = g;
                    updateCounts();
                    renderGenreTabs();
                    loadGenre();
                }
            });
            genreTabs.addView(b);
        }
        scrollTabIntoView(genreScroller, genreTabs, indexOf(GENRES, currentGenre));
    }

    private void renderArtistTabs() {
        artistTabs.removeAllViews();
        for (int i = 0; i < artists.size(); i++) {
            final String a = artists.get(i);
            boolean sel = a.equals(currentArtist);
            Button b = chip(a, sel);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    currentArtist = a;
                    ArtistStore.saveCurrent(MainActivity.this, currentArtist);
                    updateCounts();
                    renderArtistTabs();
                    loadArtist();
                }
            });
            artistTabs.addView(b);
        }
        Button add = chip(getString(R.string.artist_add), false);
        add.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                promptArtistName();
            }
        });
        artistTabs.addView(add);
        scrollTabIntoView(artistScroller, artistTabs, indexOf(artists, currentArtist));
    }

    private AlertDialog.Builder dialogBuilder() {
        return new AlertDialog.Builder(this, R.style.CarDialog);
    }

    private TextView dialogTitle(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(cAccent);
        tv.setTextSize(19);
        tv.setTypeface(null, android.graphics.Typeface.BOLD);
        float d = getResources().getDisplayMetrics().density;
        tv.setPadding((int) (18 * d), (int) (16 * d), (int) (18 * d), (int) (10 * d));
        return tv;
    }

    private void accentPositive(AlertDialog d) {
        Button b = d.getButton(AlertDialog.BUTTON_POSITIVE);
        if (b != null) {
            b.setTextColor(cAccent);
        }
        int divId = getResources().getIdentifier("titleDivider", "id", "android");
        if (divId != 0) {
            View div = d.findViewById(divId);
            if (div != null) {
                div.setBackgroundColor(cAccent);
            }
        }
    }

    private EditText dialogInput(String hint, String initial) {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setHint(hint);
        input.setBackgroundResource(R.drawable.nc_dialog_edit);
        input.setTextColor(cWhite);
        input.setHintTextColor(cMuted);
        input.setTextSize(16);
        if (initial != null) {
            input.setText(initial);
            input.setSelection(input.length());
        }
        return input;
    }

    private void promptArtistName() {
        final EditText input = dialogInput("例如：周深、周华健", null);
        final AlertDialog d = dialogBuilder()
                .setCustomTitle(dialogTitle(getString(R.string.artist_add_title)))
                .setView(input)
                .setPositiveButton("确定", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String name = input.getText().toString().trim();
                        if (name.length() == 0) {
                            Toast.makeText(MainActivity.this, "请输入歌手名称",
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }
                        if (!ArtistStore.addCustom(MainActivity.this, artists, name)) {
                            Toast.makeText(MainActivity.this, "该歌手已在列表中",
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }
                        currentArtist = name;
                        updateCounts();
                        renderArtistTabs();
                        loadArtist();
                        Toast.makeText(MainActivity.this,
                                "已添加歌手「" + name + "」", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
        accentPositive(d);
    }

    private void promptPlaylistName(final String initial, final boolean isNew) {
        promptPlaylistName(initial, isNew, null);
    }

    private void promptPlaylistName(final String initial, final boolean isNew, final Song pending) {
        final EditText input = dialogInput("例如：摇滚收藏", initial);
        final AlertDialog d = dialogBuilder()
                .setCustomTitle(dialogTitle(isNew ? "新建歌单" : "重命名歌单"))
                .setView(input)
                .setPositiveButton("确定", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String name = input.getText().toString().trim();
                        if (name.length() == 0) {
                            Toast.makeText(MainActivity.this, "请输入歌单名称", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        if (isNew) {
                            PlaylistStore.Playlist created = new PlaylistStore.Playlist(name);
                            if (pending != null) {
                                created.songs.add(pending);
                            }
                            playlists.add(created);
                            activePlaylist = playlists.size() - 1;
                            savePlaylists();
                            Toast.makeText(MainActivity.this,
                                    pending == null ? "已新建歌单「" + name + "」"
                                            : "已新建歌单「" + name + "」并加入「" + pending.name + "」",
                                    Toast.LENGTH_LONG).show();
                        } else {
                            active().name = name;
                            savePlaylists();
                            Toast.makeText(MainActivity.this, "已重命名为「" + name + "」",
                                    Toast.LENGTH_SHORT).show();
                        }
                        setMode(MODE_PLAYLIST);
                    }
                })
                .setNegativeButton("取消", null)
                .show();
        accentPositive(d);
    }

    private void confirmDeletePlaylist() {
        final String name = active().name;
        final AlertDialog d = dialogBuilder()
                .setCustomTitle(dialogTitle("删除歌单"))
                .setMessage("确定删除歌单「" + name + "」？其中的歌曲也会一并移除。")
                .setPositiveButton("删除", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (playlists.size() <= 1) {
                            activeSongs().clear();
                            savePlaylists();
                            Toast.makeText(MainActivity.this, "至少保留一个歌单，已清空其歌曲",
                                    Toast.LENGTH_SHORT).show();
                        } else {
                            playlists.remove(activePlaylist);
                            if (activePlaylist >= playlists.size()) {
                                activePlaylist = playlists.size() - 1;
                            }
                            savePlaylists();
                            Toast.makeText(MainActivity.this, "已删除歌单「" + name + "」",
                                    Toast.LENGTH_SHORT).show();
                        }
                        setMode(MODE_PLAYLIST);
                    }
                })
                .setNegativeButton("取消", null)
                .show();
        accentPositive(d);
    }

    private void updatePlayButton(boolean playing) {
        if (playing == lastPlaying) {
            return;
        }
        lastPlaying = playing;
        setCenterIcon(btnPlay, new IconDrawable(
                playing ? IconDrawable.PAUSE : IconDrawable.PLAY, cWhite, iconPx));
        disc.setPlaying(playing);
        nowIcon.invalidate();
    }

    private int controlIconColor() {
        return pal != null && pal.light ? pal.textPrimary : cWhite;
    }

    /** 播放栏模式按钮图标：顺序循环 / 单曲循环 / 随机播放，非默认高亮云村红。 */
    private void updateModeButton() {
        int modeVal = service == null ? SettingsStore.playMode(this) : service.getPlayMode();
        if (modeVal == lastPlayMode) {
            return;
        }
        lastPlayMode = modeVal;
        int kind = modeVal == SettingsStore.PLAY_LOOP_ONE ? IconDrawable.REPEAT_ONE
                : (modeVal == SettingsStore.PLAY_SHUFFLE ? IconDrawable.SHUFFLE
                : IconDrawable.REPEAT_ALL);
        int color = modeVal == SettingsStore.PLAY_LOOP_ALL ? cSecondary : cAccent;
        setCenterIcon(btnMode, new IconDrawable(kind, color,
                (int) (20 * getResources().getDisplayMetrics().density + 0.5f)));
    }

    /** 播放栏心形：当前歌曲已加入当前歌单时实心红心，否则白色空心心形。 */
    private void updateFavButton() {
        Song cur = service == null ? null : service.getCurrent();
        String rid = cur == null || cur.rid == null ? "" : cur.rid;
        boolean liked = rid.length() > 0 && PlaylistStore.contains(activeSongs(), rid);
        String key = rid + "|" + liked;
        if (key.equals(lastFavKey)) {
            return;
        }
        lastFavKey = key;
        setCenterIcon(btnFav, new IconDrawable(
                liked ? IconDrawable.HEART : IconDrawable.HEART_OUTLINE,
                liked ? cAccent : controlIconColor(), (int) (20 * getResources().getDisplayMetrics().density + 0.5f)));
    }

    private static String fmtTime(int ms) {
        int total = Math.max(0, ms / 1000);
        return String.format("%02d:%02d", total / 60, total % 60);
    }

    private void doSearch() {
        String kw = searchInput.getText().toString().trim();
        if (kw.length() == 0) {
            Toast.makeText(this, "请输入歌名或歌手", Toast.LENGTH_SHORT).show();
            return;
        }
        statusText.setText(R.string.status_searching);
        new SearchTask().execute(kw);
    }

    private final class SearchTask extends AsyncTask<String, Void, List<Song>> {
        private String error = "";

        @Override
        protected List<Song> doInBackground(String... params) {
            try {
                return KuwoApi.search(params[0], 30);
            } catch (Exception e) {
                error = e == null ? "" : e.getMessage();
                return new ArrayList<Song>();
            }
        }

        @Override
        protected void onPostExecute(List<Song> result) {
            artistLoaded = false;
            songs = result == null ? new ArrayList<Song>() : result;
            setMode(MODE_SEARCH);
            if (songs.size() == 0) {
                String msg = getString(error != null && error.length() > 0
                        ? R.string.status_network_error : R.string.status_no_result);
                statusText.setText(msg);
                listHint.setText(msg);
            } else {
                statusText.setText("找到 " + songs.size() + " 首");
                listHint.setText("点击歌曲播放，点心形图标选择歌单加入");
            }
        }
    }

    private void renderDiscoverTabs() {
        discoverTabs.removeAllViews();
        for (int i = 0; i < DiscoverStore.CHARTS.length; i++) {
            final String label = DiscoverStore.CHARTS[i][0];
            boolean sel = !radioMode && label.equals(currentChart);
            Button b = chip(label, sel);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    radioMode = false;
                    currentChart = label;
                    updateCounts();
                    renderDiscoverTabs();
                    loadDiscoverChart(label);
                }
            });
            discoverTabs.addView(b);
        }
        int idx = radioMode ? 0 : indexOf(DiscoverStore.CHARTS, currentChart, 0);
        scrollTabIntoView(discoverScroller, discoverTabs, idx);
    }

    private int indexOf(String[][] arr, String value, int col) {
        for (int i = 0; i < arr.length; i++) {
            if (arr[i][col].equals(value)) {
                return i;
            }
        }
        return 0;
    }

    /** 加载热歌/榜单分类（基于稳定的酷我搜索接口，按热度相关结果展示）。 */
    private void loadDiscoverChart(final String label) {
        if (discoverBusy) {
            return;
        }
        discoverBusy = true;
        radioMode = false;
        currentChart = label;
        statusText.setText(getString(R.string.discover_loading, label));
        listHint.setText(getString(R.string.discover_loading, label));
        updateCounts();
        new DiscoverTask(label).execute();
    }

    private final class DiscoverTask extends AsyncTask<Void, Void, List<Song>> {
        private final String label;
        private String error = "";

        DiscoverTask(String label) {
            this.label = label;
        }

        @Override
        protected List<Song> doInBackground(Void... params) {
            try {
                return DiscoverStore.chart(DiscoverStore.chartKeyword(label), 30);
            } catch (Exception e) {
                error = e == null ? "" : e.getMessage();
                return new ArrayList<Song>();
            }
        }

        @Override
        protected void onPostExecute(List<Song> result) {
            discoverBusy = false;
            if (radioMode || !label.equals(currentChart)) {
                return;
            }
            songs = result == null ? new ArrayList<Song>() : result;
            setMode(MODE_DISCOVER);
            if (songs.size() == 0) {
                String msg = getString(error != null && error.length() > 0
                        ? R.string.status_network_error : R.string.status_no_result);
                statusText.setText(msg);
                listHint.setText(msg);
            } else {
                statusText.setText(label + " · " + songs.size() + " 首");
                listHint.setText(R.string.discover_hint);
            }
        }
    }

    /** 心动电台：按所有歌单中红心歌曲的歌手自动延伸推荐。 */
    private List<Song> likedSongs() {
        Map<String, Boolean> seen = new HashMap<String, Boolean>();
        List<Song> out = new ArrayList<Song>();
        for (int i = 0; i < playlists.size(); i++) {
            List<Song> list = playlists.get(i).songs;
            for (int j = 0; j < list.size(); j++) {
                Song s = list.get(j);
                if (s != null && s.rid.length() > 0 && !seen.containsKey(s.rid)) {
                    seen.put(s.rid, Boolean.TRUE);
                    out.add(s);
                }
            }
        }
        return out;
    }

    private void loadHeartRadio() {
        if (discoverBusy) {
            return;
        }
        discoverBusy = true;
        radioMode = true;
        statusText.setText(R.string.discover_radio_loading);
        listHint.setText(R.string.discover_radio_loading);
        updateCounts();
        new HeartRadioTask(likedSongs()).execute();
    }

    private final class HeartRadioTask extends AsyncTask<Void, Void, List<Song>> {
        private final List<Song> liked;
        private String error = "";

        HeartRadioTask(List<Song> liked) {
            this.liked = liked;
        }

        @Override
        protected List<Song> doInBackground(Void... params) {
            try {
                return DiscoverStore.heartRadio(liked, 4, 8, 32);
            } catch (Exception e) {
                error = e == null ? "" : e.getMessage();
                return new ArrayList<Song>();
            }
        }

        @Override
        protected void onPostExecute(List<Song> result) {
            discoverBusy = false;
            if (!radioMode) {
                return;
            }
            songs = result == null ? new ArrayList<Song>() : result;
            setMode(MODE_DISCOVER);
            if (songs.size() == 0) {
                String msg = getString(error != null && error.length() > 0
                        ? R.string.status_network_error : R.string.status_no_result);
                statusText.setText(msg);
                listHint.setText(msg);
            } else {
                statusText.setText(getString(R.string.discover_radio)
                        + " · " + songs.size() + " 首"
                        + (liked.size() == 0 ? "（暂无红心，先看热歌榜）" : "（按红心歌手推荐）"));
                listHint.setText(R.string.discover_radio_hint);
            }
        }
    }

    private void loadGenre() {
        if (genreBusy) {
            return;
        }
        genreBusy = true;
        final String genre = currentGenre;
        final int page = random.nextInt(16);
        statusText.setText(getString(R.string.genre_loading, genre));
        listHint.setText(getString(R.string.genre_loading, genre));
        new GenreTask(genre, page).execute();
    }

    private final class GenreTask extends AsyncTask<Void, Void, List<Song>> {
        private final String genre;
        private final int page;
        private String error = "";

        GenreTask(String genre, int page) {
            this.genre = genre;
            this.page = page;
        }

        @Override
        protected List<Song> doInBackground(Void... params) {
            try {
                return KuwoApi.search(genre, 30, page);
            } catch (Exception e) {
                error = e == null ? "" : e.getMessage();
                return new ArrayList<Song>();
            }
        }

        @Override
        protected void onPostExecute(List<Song> result) {
            genreBusy = false;
            artistLoaded = false;
            if (!genre.equals(currentGenre)) {
                return;
            }
            songs = result == null ? new ArrayList<Song>() : result;
            Collections.shuffle(songs, random);
            setMode(MODE_GENRE);
            if (songs.size() == 0) {
                String msg = getString(error != null && error.length() > 0
                        ? R.string.status_network_error : R.string.status_no_result);
                statusText.setText(msg);
                listHint.setText(msg);
            } else {
                statusText.setText(genre + " · 随机 " + songs.size() + " 首");
                listHint.setText(genre + " · 已随机取 " + songs.size()
                        + " 首，可点心形图标选择歌单加入");
            }
        }
    }

    private void loadArtist() {
        if (artistBusy) {
            return;
        }
        artistBusy = true;
        final String artist = currentArtist;
        final int page = random.nextInt(4);
        statusText.setText(getString(R.string.artist_loading, artist));
        listHint.setText(getString(R.string.artist_loading, artist));
        new ArtistTask(artist, page).execute();
    }

    private final class ArtistTask extends AsyncTask<Void, Void, List<Song>> {
        private final String artist;
        private final int page;
        private String error = "";

        ArtistTask(String artist, int page) {
            this.artist = artist;
            this.page = page;
        }

        @Override
        protected List<Song> doInBackground(Void... params) {
            List<Song> raw = new ArrayList<Song>();
            List<Song> matched = new ArrayList<Song>();
            try {
                raw = KuwoApi.search(artist, 60, page);
                addMatched(matched, raw, artist);
                if (matched.size() < 20 && page != 0) {
                    try {
                        List<Song> first = KuwoApi.search(artist, 60, 0);
                        if (raw.size() == 0) {
                            raw = first;
                        }
                        addMatched(matched, first, artist);
                    } catch (Exception ignore) {
                        // 首页补抓失败时保留当前结果
                    }
                }
            } catch (Exception e) {
                error = e == null ? "" : e.getMessage();
            }
            return matched.size() > 0 ? matched : raw;
        }

        private void addMatched(List<Song> out, List<Song> src, String keyArtist) {
            String key = keyArtist.toLowerCase();
            for (Song s : src) {
                String a = s.artist == null ? "" : s.artist.toLowerCase();
                if (a.contains(key) && !PlaylistStore.contains(out, s.rid)) {
                    out.add(s);
                }
            }
        }

        @Override
        protected void onPostExecute(List<Song> result) {
            artistBusy = false;
            if (!artist.equals(currentArtist)) {
                return;
            }
            artistLoaded = true;
            songs = result == null ? new ArrayList<Song>() : result;
            Collections.shuffle(songs, random);
            setMode(MODE_ARTIST);
            if (songs.size() == 0) {
                String msg = getString(error != null && error.length() > 0
                        ? R.string.status_network_error : R.string.status_no_result);
                statusText.setText(msg);
                listHint.setText(msg);
            } else {
                statusText.setText(artist + " · " + songs.size() + " 首");
                listHint.setText(artist + " · 共 " + songs.size()
                        + " 首，可点心形图标选择歌单加入");
            }
        }
    }

    private final Runnable refresh = new Runnable() {
        @Override
        public void run() {
            if (service != null) {
                String st = service.getStatus();
                if (st != null && st.length() > 0) {
                    statusText.setText(st);
                }
                Song cur = service.getCurrent();
                nowPlaying.setText(cur == null ? getString(R.string.player_empty) : cur.display());
                String rid = cur == null ? "" : cur.rid;
                if (!rid.equals(lastCurrentRid)) {
                    lastCurrentRid = rid;
                    if (cur != null && rid != null && rid.length() > 0) {
                        RecentStore.add(MainActivity.this, recentSongs, cur);
                        updateCounts();
                        if (mode == MODE_RECENT) {
                            updateRecentHint();
                        }
                    }
                    adapter.notifyDataSetChanged();
                }
                updatePlayButton(service.isPlaying());
                updateModeButton();
                updateFavButton();
                int pos = service.getPosition();
                int dur = service.getDuration();
                playProgress.setProgress(dur > 0 ? (int) (1000L * pos / dur) : 0);
                timeText.setText(fmtTime(pos) + " / " + fmtTime(dur));
            }
            ui.postDelayed(this, 300);
        }
    };

    private final class SongAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return currentData().size();
        }

        @Override
        public Object getItem(int position) {
            return currentData().get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            ViewHolder h;
            if (convertView == null) {
                convertView = getLayoutInflater().inflate(R.layout.song_item, null);
                h = new ViewHolder();
                h.root = (LinearLayout) convertView.findViewById(R.id.item_root);
                h.index = (TextView) convertView.findViewById(R.id.item_index);
                h.name = (TextView) convertView.findViewById(R.id.item_name);
                h.sub = (TextView) convertView.findViewById(R.id.item_sub);
                h.icon = (ImageView) convertView.findViewById(R.id.item_icon);
                h.action = (ImageButton) convertView.findViewById(R.id.item_action);
                convertView.setTag(h);
            } else {
                h = (ViewHolder) convertView.getTag();
            }
            final Song s = currentData().get(position);
            final int pos = position;
            final ImageButton actionBtn = h.action;
            h.name.setText(s.display());
            h.name.setTextColor(pal.textPrimary);
            h.sub.setText(s.sub());
            h.sub.setTextColor(pal.textMuted);
            h.index.setText(String.format("%02d", position + 1));

            Song cur = service == null ? null : service.getCurrent();
            boolean active = cur != null && cur.rid != null && cur.rid.equals(s.rid);
            h.root.setBackgroundColor(active ? pal.rowActive : pal.bg);
            h.index.setBackgroundDrawable(ThemeManager.roundRect(MainActivity.this,
                    active ? pal.accent : pal.chip, 6, 0));
            h.index.setTextColor(active ? cWhite : cMuted);
            h.icon.setImageDrawable(new IconDrawable(IconDrawable.MUSIC,
                    active ? cAccent : pal.stroke, (int) (16 * getResources().getDisplayMetrics().density)));

            // 行点击只负责播放；收藏动作严格限定在右侧心形按钮自身的点击区域，绝不外扩兜底
            h.root.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (service != null) {
                        List<Song> data = currentData();
                        if (pos < data.size()) {
                            service.setPlaylist(new ArrayList<Song>(data));
                            service.play(pos);
                        }
                    }
                }
            });

            if (mode == MODE_PLAYLIST) {
                h.action.setImageDrawable(new IconDrawable(
                        IconDrawable.HEART, cAccent, heartPx));
            } else {
                boolean inList = PlaylistStore.contains(activeSongs(), s.rid);
                h.action.setImageDrawable(new IconDrawable(
                        inList ? IconDrawable.HEART : IconDrawable.HEART_OUTLINE,
                        inList ? cAccent : cSecondary, heartPx));
            }
            h.action.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    handleRowAction(s, pos, actionBtn);
                }
            });
            return convertView;
        }
    }

    /** 心形收藏动作：非歌单模式弹出歌单选择浮层，歌单模式从当前歌单移除；pos=-1 表示播放栏。 */
    private void handleRowAction(Song s, int pos, View anchor) {
        if (mode == MODE_PLAYLIST) {
            List<Song> curList = activeSongs();
            int target = pos;
            if (target < 0 || target >= curList.size()) {
                target = -1;
                for (int i = 0; i < curList.size(); i++) {
                    Song item = curList.get(i);
                    if (item.rid != null && item.rid.equals(s.rid)) {
                        target = i;
                        break;
                    }
                }
            }
            if (target >= 0) {
                curList.remove(target);
                savePlaylists();
                updateCounts();
                renderPlaylistTabs();
                adapter.notifyDataSetChanged();
                updateFavButton();
                Toast.makeText(this, R.string.toast_removed, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "这首歌不在当前歌单中", Toast.LENGTH_SHORT).show();
            }
        } else {
            promptAddToPlaylist(s, anchor);
        }
    }

    private int dip(float dp) {
        return (int) (dp * getResources().getDisplayMetrics().density + 0.5f);
    }

    /** 底部列表按钮：弹出「播放队列」浮层，显示当前队列并支持点歌切换、定位当前曲目。 */
    private void showQueuePopup(final View anchor) {
        final List<Song> queue = service == null ? null : service.getPlaylist();
        final int count = queue == null ? 0 : queue.size();
        final int cardW = dip(300);
        final LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundDrawable(ThemeManager.popupBg(this, pal));
        card.setPadding(dip(6), dip(6), dip(6), dip(6));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dip(10), dip(9), dip(10), dip(9));
        ImageView headIcon = new ImageView(this);
        headIcon.setImageDrawable(new IconDrawable(IconDrawable.LIST, cAccent, dip(16)));
        LinearLayout.LayoutParams headIconLp = new LinearLayout.LayoutParams(dip(22), dip(22));
        headIconLp.rightMargin = dip(8);
        head.addView(headIcon, headIconLp);
        TextView title = new TextView(this);
        title.setText(getString(R.string.queue_title, count));
        title.setTextColor(pal.textPrimary);
        title.setTextSize(15);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        head.addView(title, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView hint = new TextView(this);
        hint.setText("点击切歌");
        hint.setTextColor(cMuted);
        hint.setTextSize(11);
        head.addView(hint);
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

        if (count == 0) {
            TextView empty = new TextView(this);
            empty.setText(R.string.queue_empty);
            empty.setTextColor(cSecondary);
            empty.setTextSize(13);
            empty.setPadding(dip(12), dip(22), dip(12), dip(22));
            empty.setGravity(Gravity.CENTER);
            list.addView(empty, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT));
        } else {
            final int currentIndex = service.getIndex();
            for (int i = 0; i < count; i++) {
                final int idx = i;
                final Song s = queue.get(i);
                final boolean active = idx == currentIndex;
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setMinimumHeight(dip(46));
                row.setPadding(dip(8), 0, dip(10), 0);
                row.setBackgroundResource(R.drawable.nc_popup_row);

                ImageView icon = new ImageView(this);
                icon.setImageDrawable(new IconDrawable(
                        active ? IconDrawable.MUSIC : IconDrawable.PLAY,
                        active ? cAccent : cSecondary, dip(13)));
                icon.setBackgroundResource(R.drawable.nc_popup_icon);
                icon.setPadding(dip(7), dip(7), dip(7), dip(7));
                LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dip(28), dip(28));
                iconLp.rightMargin = dip(10);
                row.addView(icon, iconLp);

                LinearLayout mid = new LinearLayout(this);
                mid.setOrientation(LinearLayout.VERTICAL);
                TextView name = new TextView(this);
                name.setText(s.display());
                name.setTextColor(active ? cAccent : cWhite);
                name.setTextSize(14);
                name.setSingleLine(true);
                name.setEllipsize(android.text.TextUtils.TruncateAt.END);
                mid.addView(name, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT));
                TextView sub = new TextView(this);
                sub.setText(active ? getString(R.string.queue_now) : s.artist);
                sub.setTextColor(active ? cAccent : cMuted);
                sub.setTextSize(11);
                sub.setSingleLine(true);
                sub.setEllipsize(android.text.TextUtils.TruncateAt.END);
                mid.addView(sub, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT));
                row.addView(mid, new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

                row.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        popup.dismiss();
                        if (service != null && idx < service.getPlaylist().size()) {
                            service.play(idx);
                        }
                    }
                });
                list.addView(row, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT));
            }
        }

        card.measure(View.MeasureSpec.makeMeasureSpec(cardW, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.UNSPECIFIED);
        int screenW = getResources().getDisplayMetrics().widthPixels;
        int screenH = getResources().getDisplayMetrics().heightPixels;
        int[] loc = new int[2];
        anchor.getLocationOnScreen(loc);
        int maxUp = loc[1] - dip(48);
        int maxDown = screenH - (loc[1] + anchor.getHeight()) - dip(10);
        boolean above = maxUp >= maxDown;
        int maxH = Math.max(dip(120), above ? maxUp - dip(6) : maxDown - dip(6));
        int ph = Math.min(card.getMeasuredHeight(), Math.min(dip(300), maxH));
        int x = loc[0] + anchor.getWidth() - cardW - dip(4);
        x = Math.max(dip(126), Math.min(x, screenW - cardW - dip(8)));
        int y = above ? loc[1] - ph - dip(6) : loc[1] + anchor.getHeight() + dip(6);
        y = Math.max(dip(46), Math.min(y, screenH - ph - dip(6)));
        popup.setWidth(cardW);
        popup.setHeight(ph);
        popup.showAtLocation(anchor, Gravity.TOP | Gravity.LEFT, x, y);
    }

    /** 点心形弹出锚定在按钮旁的云村圆角浮层菜单，选目标歌单加入（网易云风格）。 */
    private void promptAddToPlaylist(final Song s, final View anchor) {
        final int cardW = dip(268);
        final LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundDrawable(ThemeManager.popupBg(this, pal));
        card.setPadding(dip(6), dip(6), dip(6), dip(6));

        // 标题行：左侧「添加到歌单」+ 右侧歌名（省略）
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
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        head.addView(title, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView sub = new TextView(this);
        sub.setText(s.name);
        sub.setTextColor(cMuted);
        sub.setTextSize(11);
        sub.setSingleLine(true);
        sub.setEllipsize(android.text.TextUtils.TruncateAt.END);
        head.addView(sub, new LinearLayout.LayoutParams(dip(110),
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
            row.setMinimumHeight(dip(48));
            row.setPadding(dip(8), 0, dip(10), 0);
            row.setBackgroundResource(R.drawable.nc_popup_row);

            ImageView icon = new ImageView(this);
            icon.setImageDrawable(new IconDrawable(IconDrawable.MUSIC,
                    exists ? cAccent : cSecondary, dip(14)));
            icon.setBackgroundResource(R.drawable.nc_popup_icon);
            icon.setPadding(dip(7), dip(7), dip(7), dip(7));
            LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dip(28), dip(28));
            iconLp.rightMargin = dip(10);
            row.addView(icon, iconLp);

            LinearLayout mid = new LinearLayout(this);
            mid.setOrientation(LinearLayout.VERTICAL);
            TextView name = new TextView(this);
            name.setText(p.name);
            name.setTextColor(pal.textPrimary);
            name.setTextSize(15);
            name.setSingleLine(true);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            mid.addView(name, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            TextView cnt = new TextView(this);
            cnt.setText(p.songs.size() + " 首");
            cnt.setTextColor(cMuted);
            cnt.setTextSize(11);
            mid.addView(cnt, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            row.addView(mid, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            ImageView status = new ImageView(this);
            status.setImageDrawable(new IconDrawable(
                    exists ? IconDrawable.HEART : IconDrawable.HEART_OUTLINE,
                    exists ? cAccent : cSecondary, dip(16)));
            status.setPadding(dip(6), dip(6), dip(6), dip(6));
            row.addView(status, new LinearLayout.LayoutParams(dip(32), dip(32)));

            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    popup.dismiss();
                    if (exists) {
                        Toast.makeText(MainActivity.this,
                                "「" + p.name + "」中已有这首歌", Toast.LENGTH_LONG).show();
                        return;
                    }
                    p.songs.add(s);
                    savePlaylists();
                    updateCounts();
                    renderPlaylistTabs();
                    adapter.notifyDataSetChanged();
                    updateFavButton();
                    Toast.makeText(MainActivity.this,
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
        newRow.setPadding(dip(8), 0, dip(10), 0);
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
                promptPlaylistName(null, true, s);
            }
        });
        list.addView(newRow, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        card.measure(View.MeasureSpec.makeMeasureSpec(cardW, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.UNSPECIFIED);
        int screenW = getResources().getDisplayMetrics().widthPixels;
        int screenH = getResources().getDisplayMetrics().heightPixels;
        int[] loc = new int[2];
        anchor.getLocationOnScreen(loc);
        int maxUp = loc[1] - dip(48);
        int maxDown = screenH - (loc[1] + anchor.getHeight()) - dip(10);
        boolean above = maxUp >= maxDown;
        int maxH = Math.max(dip(120), above ? maxUp : maxDown);
        int ph = Math.min(card.getMeasuredHeight(), Math.min(dip(260), maxH));
        int x = loc[0] + anchor.getWidth() - cardW - dip(4);
        x = Math.max(dip(126), Math.min(x, screenW - cardW - dip(8)));
        int y = above ? loc[1] - ph - dip(6) : loc[1] + anchor.getHeight() + dip(6);
        y = Math.max(dip(46), Math.min(y, screenH - ph - dip(6)));
        popup.setWidth(cardW);
        popup.setHeight(ph);
        popup.showAtLocation(anchor, Gravity.TOP | Gravity.LEFT, x, y);
    }

    /** 皮肤切换后重绘主界面所有可见控件（设置页返回时经 onResume 自动调用）。 */
    public void applyTheme(ThemeManager.Palette p) {
        pal = p;
        cAccent = p.accent;
        cSecondary = p.textSecondary;
        cMuted = p.textMuted;

        ((View) topBar.getParent()).setBackgroundColor(p.bg);
        topBar.setBackgroundColor(p.top);
        navSide.setBackgroundColor(p.top);
        playerBar.setBackgroundDrawable(ThemeManager.roundRect(this, p.bar, 10, 0));
        topBrand.setBackgroundDrawable(ThemeManager.roundRect(this, p.accent, 5, 0));
        searchInput.setBackgroundDrawable(ThemeManager.roundRect(this, p.bar, 8, p.stroke));
        searchInput.setTextColor(p.textPrimary);
        searchInput.setHintTextColor(p.textMuted);
        searchInput.setCompoundDrawablesWithIntrinsicBounds(
                new IconDrawable(IconDrawable.SEARCH, p.textMuted, dip(18)), null, null, null);
        searchBtn.setBackgroundDrawable(ThemeManager.roundRect(this, p.accent, 8, 0));
        // 网易云车机风：克制深色渐变卡片 + 彩色圆形图标徽章，随皮肤联动
        cardSearch.setBackgroundDrawable(ThemeManager.gradient(this,
                ThemeManager.blend(p.bar, p.card1A, 0.38f),
                ThemeManager.blend(p.bar, p.card1B, 0.28f), 10));
        cardPlay.setBackgroundDrawable(ThemeManager.gradient(this,
                ThemeManager.blend(p.bar, p.card2A, 0.38f),
                ThemeManager.blend(p.bar, p.card2B, 0.28f), 10));
        cardFav.setBackgroundDrawable(ThemeManager.gradient(this,
                ThemeManager.blend(p.bar, p.card3A, 0.38f),
                ThemeManager.blend(p.bar, p.card3B, 0.28f), 10));
        cardSearchIcon.setBackgroundDrawable(ThemeManager.oval(p.card1A));
        cardPlayIcon.setBackgroundDrawable(ThemeManager.oval(p.card2A));
        cardFavIcon.setBackgroundDrawable(ThemeManager.oval(p.card3A));
        int iconPad = dip(5);
        cardSearchIcon.setPadding(iconPad, iconPad, iconPad, iconPad);
        cardPlayIcon.setPadding(iconPad, iconPad, iconPad, iconPad);
        cardFavIcon.setPadding(iconPad, iconPad, iconPad, iconPad);
        cardSearchIcon.setImageDrawable(new IconDrawable(IconDrawable.SEARCH, cWhite, dip(15)));
        cardPlayIcon.setImageDrawable(new IconDrawable(IconDrawable.PLAY, cWhite, dip(15)));
        cardFavIcon.setImageDrawable(new IconDrawable(IconDrawable.HEART, cWhite, dip(15)));
        int cardTitleColor = p.light ? p.textPrimary : cWhite;
        cardSearchTitle.setTextColor(cardTitleColor);
        cardPlayTitle.setTextColor(cardTitleColor);
        cardFavTitle.setTextColor(cardTitleColor);
        cardSearchSub.setTextColor(p.light ? p.textSecondary : 0xFFDCE7FF);
        cardPlaySub.setTextColor(p.light ? p.textSecondary : 0xFFE2E5FF);
        cardFavSub.setTextColor(p.light ? p.textSecondary : 0xFFFFE2E2);
        btnPlay.setBackgroundDrawable(ThemeManager.oval(p.accent));
        playProgress.setProgressDrawable(ThemeManager.progress(this, p.stroke, p.accent, 3));

        Drawable action = ThemeManager.roundRect(this, p.chip, 6, 0);
        playlistRename.setBackgroundDrawable(action);
        playlistClear.setBackgroundDrawable(action);
        playlistDelete.setBackgroundDrawable(action);
        genreRefresh.setBackgroundDrawable(action);
        artistRefresh.setBackgroundDrawable(action);
        recentClear.setBackgroundDrawable(action);
        Button[] secondaryBtns = new Button[] {
                playlistRename, playlistClear, playlistDelete,
                genreRefresh, artistRefresh, recentClear
        };
        for (int i = 0; i < secondaryBtns.length; i++) {
            secondaryBtns[i].setTextColor(i == 3 || i == 4 ? p.textPrimary : p.textSecondary);
        }
        Button[] accentBtns = new Button[] {
                playlistPlayAll, genrePlay, artistPlay, recentPlay, discoverRadio
        };
        for (int i = 0; i < accentBtns.length; i++) {
            accentBtns[i].setBackgroundDrawable(ThemeManager.roundRect(this, p.accent, 8, 0));
        }
        TextView[] primaryTexts = new TextView[] {
                statusText, listHint, nowPlaying, navCount,
                playlistTitle, genreTitle, artistTitle, recentTitle, discoverTitle
        };
        for (int i = 0; i < primaryTexts.length; i++) {
            primaryTexts[i].setTextColor(i == 0 || i == 1 ? p.textMuted : p.textPrimary);
        }
        timeText.setTextColor(p.textMuted);
        int ctrl = controlIconColor();
        setCenterIcon(btnPrev, new IconDrawable(IconDrawable.PREV, ctrl, iconPx));
        setCenterIcon(btnNext, new IconDrawable(IconDrawable.NEXT, ctrl, iconPx));
        setCenterIcon(btnList, new IconDrawable(IconDrawable.LIST, ctrl, iconPx));
        setCenterIcon(btnPlay, new IconDrawable(
                lastPlaying ? IconDrawable.PAUSE : IconDrawable.PLAY, cWhite, iconPx));
        songList.setDivider(new ColorDrawable(p.stroke));
        lastPlayMode = -1;
        lastFavKey = null;
        updateModeButton();
        updateFavButton();
        setMode(mode);
    }

    /** 顶栏「车机音乐」胶囊菜单：返回桌面（按后台播放设置）、退出并停止播放、设置。 */
    private void showTopMenu(final View anchor) {
        final int cardW = dip(256);
        final LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundDrawable(ThemeManager.popupBg(this, pal));
        card.setPadding(dip(5), dip(5), dip(5), dip(5));

        final PopupWindow[] box = new PopupWindow[1];
        boolean bgOn = SettingsStore.backgroundPlay(this);
        addMenuRow(card, IconDrawable.HOME,
                bgOn ? "返回桌面（后台播放）" : "返回桌面（停止播放）",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        box[0].dismiss();
                        if (!SettingsStore.backgroundPlay(MainActivity.this)) {
                            stopService(new Intent(MainActivity.this, PlaybackService.class));
                        }
                        Intent home = new Intent(Intent.ACTION_MAIN);
                        home.addCategory(Intent.CATEGORY_HOME);
                        home.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(home);
                    }
                });
        addMenuRow(card, IconDrawable.EXIT, "退出并停止播放", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                box[0].dismiss();
                stopService(new Intent(MainActivity.this, PlaybackService.class));
                finish();
            }
        });
        View divider = new View(this);
        divider.setBackgroundColor(pal.stroke);
        card.addView(divider, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 1));
        addMenuRow(card, IconDrawable.SETTINGS, "设置", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                box[0].dismiss();
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            }
        });

        // API17 的 PopupWindow 圆角外会露出黑色窗口角，用页面底色包一层消除黑角
        final PopupWindow popup = new PopupWindow(ThemeManager.popupWrap(this, pal, card), cardW,
                LinearLayout.LayoutParams.WRAP_CONTENT, true);
        box[0] = popup;
        popup.setOutsideTouchable(true);
        popup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        card.measure(View.MeasureSpec.makeMeasureSpec(cardW, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.UNSPECIFIED);
        int ph = card.getMeasuredHeight();
        int[] loc = new int[2];
        anchor.getLocationOnScreen(loc);
        int sw = getResources().getDisplayMetrics().widthPixels;
        int sh = getResources().getDisplayMetrics().heightPixels;
        int x = Math.max(dip(8), Math.min(loc[0], sw - cardW - dip(8)));
        int y = Math.max(dip(46), Math.min(loc[1] + anchor.getHeight() + dip(4), sh - ph - dip(8)));
        popup.setWidth(cardW);
        popup.setHeight(ph);
        popup.showAtLocation(anchor, Gravity.TOP | Gravity.LEFT, x, y);
    }

    /** 网易云车机风菜单行：左侧图标 + 文字 + 右侧箭头，按压态高亮。 */
    private void addMenuRow(LinearLayout parent, int iconKind, String text,
                            View.OnClickListener click) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dip(50));
        row.setPadding(dip(10), 0, dip(10), 0);
        row.setBackgroundResource(R.drawable.nc_popup_row);

        ImageView icon = new ImageView(this);
        icon.setImageDrawable(new IconDrawable(iconKind,
                iconKind == IconDrawable.SETTINGS ? cAccent : cSecondary, dip(18)));
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dip(22), dip(22));
        iconLp.rightMargin = dip(10);
        row.addView(icon, iconLp);

        TextView label = new TextView(this);
        label.setText(text);
        label.setTextSize(15);
        label.setTextColor(pal.textPrimary);
        label.setSingleLine(true);
        label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        row.addView(label, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        ImageView arrow = new ImageView(this);
        arrow.setImageDrawable(new IconDrawable(IconDrawable.CHEVRON, cMuted, dip(14)));
        row.addView(arrow, new LinearLayout.LayoutParams(dip(18), dip(18)));

        row.setOnClickListener(click);
        parent.addView(row, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
    }

    @Override
    protected void onResume() {
        super.onResume();
        ThemeManager.apply(this);
    }

    private static final class ViewHolder {
        LinearLayout root;
        TextView index;
        TextView name;
        TextView sub;
        ImageView icon;
        ImageButton action;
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
