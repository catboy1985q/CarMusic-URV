package com.lenolang.carmusic;

import android.app.Notification;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.RemoteControlClient;
import android.os.Binder;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.view.KeyEvent;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.json.JSONArray;
import org.json.JSONObject;

/** 后台播放服务：直链解析在子线程，MediaPlayer 操作全部在主线程。 */
public class PlaybackService extends Service {
    public class LocalBinder extends Binder {
        public PlaybackService getService() {
            return PlaybackService.this;
        }
    }

    public static final String ACTION_CMD = "com.lenolang.carmusic.MEDIA_CMD";
    private static final String PREFS = "carmusic_playback";
    private static final int NOTIF_ID = 1;

    private static PlaybackService active;
    private MediaBridge bridge;

    public static PlaybackService active() {
        return active;
    }

    private final IBinder binder = new LocalBinder();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<Song> playlist = new ArrayList<Song>();
    private MediaPlayer player;
    private int index = -1;
    private String status = "";
    private boolean preparing = false;
    private boolean prepared = false;
    private int resolveToken = 0;
    private Lrc lrc = new Lrc();
    private AudioManager audioManager;
    private AudioManager.OnAudioFocusChangeListener focusListener;
    private int playMode = SettingsStore.PLAY_LOOP_ALL;
    private int prevIndex = -1;
    private final Random random = new Random();
    private SharedPreferences statePrefs;
    private long savedPos;
    private boolean pendingSeek, resumeOnGain, savedWasPlaying;
    private final Runnable keepAlive = new Runnable() {
        @Override public void run() {
            main.removeCallbacks(this);
            if (bridge != null) bridge.reassert();   // 保持媒体键优先级，避免被系统音乐抢走
            saveState();
            main.postDelayed(this, 5000);
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        active = this;
        bridge = new MediaBridge(this);
        playMode = SettingsStore.playMode(this);
        audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        statePrefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        restoreState();
        focusListener = new AudioManager.OnAudioFocusChangeListener() {
            @Override
            public void onAudioFocusChange(int focusChange) {
                if (focusChange == AudioManager.AUDIOFOCUS_LOSS) {
                    resumeOnGain = false;
                    pause();
                } else if (focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
                        || focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) {
                    if (isPlaying()) { resumeOnGain = true; pause(); }
                } else if (focusChange == AudioManager.AUDIOFOCUS_GAIN) {
                    if (resumeOnGain) { resumeOnGain = false; resume(); }
                }
            }
        };
        updateNotification();
        main.postDelayed(keepAlive, 5000);
    }

    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_CMD.equals(intent.getAction())) {
            handleMediaKey(intent.getIntExtra("key", KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE));
        } else if (intent == null && savedWasPlaying && playlist.size() > 0) {
            // 进程被系统回收后 START_STICKY 重建：自动恢复上次播放
            play(index < 0 ? 0 : index);
        }
        return START_STICKY;
    }

    /** 媒体键统一入口：即便服务进程已不在，也由 MediaButtonReceiver startService 到这里执行。 */
    private void handleMediaKey(int key) {
        if (key == KeyEvent.KEYCODE_MEDIA_PLAY || key == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
                || key == KeyEvent.KEYCODE_HEADSETHOOK) {
            if (player == null) {
                if (playlist.isEmpty()) restoreState();
                if (!playlist.isEmpty()) play(index < 0 ? 0 : index);
                else resume();
            } else toggle();
        } else if (key == KeyEvent.KEYCODE_MEDIA_PAUSE || key == KeyEvent.KEYCODE_MEDIA_STOP) {
            pause();
        } else if (key == KeyEvent.KEYCODE_MEDIA_NEXT) {
            next();
        } else if (key == KeyEvent.KEYCODE_MEDIA_PREVIOUS) {
            prev();
        }
    }

    @Override
    public void onDestroy() {
        main.removeCallbacks(keepAlive);
        saveState();
        stopForeground(true);
        resolveToken++;
        if (bridge != null) {
            bridge.release();
            bridge = null;
        }
        active = null;
        stopPlayer();
        if (audioManager != null && focusListener != null) {
            audioManager.abandonAudioFocus(focusListener);
        }
        super.onDestroy();
    }

    public void setPlaylist(List<Song> songs) {
        playlist.clear();
        prevIndex = -1;
        if (songs != null) {
            playlist.addAll(songs);
        }
        saveState();
    }

    public int getPlayMode() {
        return playMode;
    }

    public void setPlayMode(int mode) {
        playMode = SettingsStore.setPlayMode(this, mode);
    }

    /** 顺序循环 → 单曲循环 → 随机播放，循环切换并持久化。 */
    public int cyclePlayMode() {
        int next = (playMode + 1) % 3;
        playMode = SettingsStore.setPlayMode(this, next);
        return playMode;
    }

    public List<Song> getPlaylist() {
        return playlist;
    }

    public Song getCurrent() {
        if (index < 0 || index >= playlist.size()) {
            return null;
        }
        return playlist.get(index);
    }

    public int getIndex() {
        return index;
    }

    public String getStatus() {
        return status;
    }

    public Lrc getLrc() {
        return lrc;
    }

    public boolean isPlaying() {
        return player != null && player.isPlaying();
    }

    public boolean isPreparing() {
        return preparing;
    }

    public int getPosition() {
        if (!prepared || player == null) {
            return 0;
        }
        try {
            return player.getCurrentPosition();
        } catch (Exception e) {
            return 0;
        }
    }

    public int getDuration() {
        if (!prepared || player == null) {
            return 0;
        }
        try {
            return player.getDuration();
        } catch (Exception e) {
            return 0;
        }
    }

    public void seekTo(int msec) {
        savedPos = msec;
        if (!prepared || player == null) {
            return;
        }
        try {
            int dur = player.getDuration();
            if (msec < 0) {
                msec = 0;
            }
            if (dur > 0 && msec > dur) {
                msec = dur;
            }
            player.seekTo(msec);
            saveState();
        } catch (Exception e) {
            // 忽略播放器状态异常
        }
    }

    public void play(int idx) {
        if (playlist.size() == 0) {
            status = getString(R.string.status_no_result);
            return;
        }
        if (idx < 0 || idx >= playlist.size()) {
            idx = 0;
        }
        index = idx;
        savedPos = 0;
        savedWasPlaying = true;
        saveState();
        if (bridge != null) bridge.reassert();
        final Song song = playlist.get(index);
        final int token = ++resolveToken;
        status = getString(R.string.status_resolving);
        lrc = new Lrc();
        stopPlayer();
        preparing = true;
        if (bridge != null) {
            bridge.publishSong(song, song.duration > 0 ? song.duration * 1000L : -1);
            bridge.setState(RemoteControlClient.PLAYSTATE_BUFFERING);
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String finalUrl = KuwoApi.directUrl(song.rid);
                final String finalLyric = KuwoApi.lyric(song.rid);
                main.post(new Runnable() {
                    @Override
                    public void run() {
                        if (token != resolveToken) {
                            return;
                        }
                        startPlayback(song, finalUrl, finalLyric);
                    }
                });
            }
        }, "resolve-song").start();
    }

    private void startPlayback(Song song, String url, String lyric) {
        preparing = false;
        if (url == null || url.length() == 0) {
            status = getString(R.string.status_load_failed);
            Toast.makeText(this, status, Toast.LENGTH_SHORT).show();
            return;
        }
        song.url = url;
        song.lyric = lyric;
        lrc = new Lrc();
        lrc.parse(lyric);
        if (audioManager != null) {
            audioManager.requestAudioFocus(focusListener,
                    AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN);
        }
        try {
            player = new MediaPlayer();
            player.setAudioStreamType(AudioManager.STREAM_MUSIC);
            player.setDataSource(url);
            player.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                @Override
                public void onPrepared(MediaPlayer mp) {
                    prepared = true;
                    if (pendingSeek && savedPos > 0 && savedPos < mp.getDuration()) {
                        mp.seekTo((int) savedPos);
                    }
                    pendingSeek = false;
                    if (bridge != null) {
                        bridge.updateDuration(mp.getDuration());
                        bridge.setState(RemoteControlClient.PLAYSTATE_PLAYING);
                    }
                    mp.start();
                    updateNotification();
                    Song s = getCurrent();
                    status = getString(R.string.status_playing,
                            s == null ? "" : s.display());
                }
            });
            player.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override
                public void onCompletion(MediaPlayer mp) {
                    if (playMode == SettingsStore.PLAY_LOOP_ONE) {
                        play(index);
                    } else {
                        next();
                    }
                }
            });
            player.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                @Override
                public boolean onError(MediaPlayer mp, int what, int extra) {
                    status = getString(R.string.status_load_failed);
                    if (bridge != null) {
                        bridge.setState(RemoteControlClient.PLAYSTATE_ERROR);
                    }
                    stopPlayer();
                    Toast.makeText(PlaybackService.this, status, Toast.LENGTH_SHORT).show();
                    return true;
                }
            });
            player.prepareAsync();
        } catch (Exception e) {
            status = getString(R.string.status_load_failed);
            stopPlayer();
            Toast.makeText(this, status, Toast.LENGTH_SHORT).show();
        }
    }

    public void pause() {
        if (player != null) {
            try {
                if (player.isPlaying()) {
                    player.pause();
                    if (bridge != null) {
                        bridge.setState(RemoteControlClient.PLAYSTATE_PAUSED);
                        bridge.reassert();
                    }
                    savedWasPlaying = false;
                    savedPos = getPosition();
                    saveState();
                    updateNotification();
                }
            } catch (Exception e) {
                // 忽略播放器状态异常
            }
        }
    }

    public void resume() {
        if (player != null) {
            try {
                if (!player.isPlaying()) {
                    player.start();
                    if (bridge != null) {
                        bridge.setState(RemoteControlClient.PLAYSTATE_PLAYING);
                        bridge.reassert();
                    }
                    savedWasPlaying = true;
                    saveState();
                    updateNotification();
                    Song s = getCurrent();
                    status = getString(R.string.status_playing, s == null ? "" : s.display());
                }
            } catch (Exception e) {
                status = getString(R.string.status_load_failed);
            }
        } else if (playlist.size() > 0) {
            play(index < 0 ? 0 : index);
        }
    }

    public void toggle() {
        if (isPlaying()) {
            pause();
        } else {
            resume();
        }
    }

    public void next() {
        int size = playlist.size();
        if (size == 0) {
            return;
        }
        prevIndex = index;
        if (playMode == SettingsStore.PLAY_SHUFFLE && size > 1) {
            int nextIdx = random.nextInt(size - 1);
            if (nextIdx >= index) {
                nextIdx++;
            }
            play(nextIdx);
        } else {
            play((index + 1) % size);
        }
    }

    public void prev() {
        int size = playlist.size();
        if (size == 0) {
            return;
        }
        if (playMode == SettingsStore.PLAY_SHUFFLE && prevIndex >= 0 && prevIndex < size) {
            int target = prevIndex;
            prevIndex = index;
            play(target);
        } else {
            play((index - 1 + size) % size);
        }
    }

    private void stopPlayer() {
        prepared = false;
        if (player != null) {
            try {
                player.reset();
                player.release();
            } catch (Exception e) {
                // 忽略
            }
            player = null;
        }
    }

    /** 前台服务通知 + 媒体键重注册，保证切出应用后常驻且主题按钮能控制到本应用。 */
    private void updateNotification() {
        try {
            Song s = getCurrent();
            String title = s == null ? "车机音乐" : s.display();
            String sub = isPlaying() ? "正在播放" : "已暂停";
            Notification n = new Notification(R.drawable.ic_launcher, title, System.currentTimeMillis());
            n.flags = Notification.FLAG_ONGOING_EVENT | Notification.FLAG_NO_CLEAR;
            Intent open = new Intent(this, MainActivity.class);
            open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            n.contentIntent = PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_UPDATE_CURRENT);
            n.setLatestEventInfo(this, title, sub, n.contentIntent);
            startForeground(NOTIF_ID, n);
        } catch (Throwable ignored) { }
    }

    private void saveState() {
        if (statePrefs == null) return;
        try {
            JSONArray arr = new JSONArray();
            for (Song s : playlist) {
                JSONObject o = new JSONObject();
                o.put("rid", s.rid); o.put("name", s.name); o.put("artist", s.artist);
                o.put("album", s.album); o.put("duration", s.duration);
                o.put("ext", s.ext); o.put("sizeText", s.sizeText);
                arr.put(o);
            }
            statePrefs.edit()
                .putString("queue", arr.toString())
                .putInt("index", index)
                .putLong("pos", player != null && prepared ? getPosition() : savedPos)
                .putBoolean("playing", savedWasPlaying)
                .apply();
        } catch (Throwable ignored) { }
    }

    private void restoreState() {
        if (statePrefs == null) return;
        try {
            String q = statePrefs.getString("queue", "");
            if (q == null || q.length() == 0) return;
            playlist.clear();
            JSONArray arr = new JSONArray(q);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Song s = new Song();
                s.rid = o.optString("rid", ""); s.name = o.optString("name", "");
                s.artist = o.optString("artist", ""); s.album = o.optString("album", "");
                s.duration = o.optInt("duration", 0); s.ext = o.optString("ext", "");
                s.sizeText = o.optString("sizeText", "");
                playlist.add(s);
            }
            int idx = statePrefs.getInt("index", -1);
            index = idx >= 0 && idx < playlist.size() ? idx : (playlist.isEmpty() ? -1 : 0);
            savedPos = statePrefs.getLong("pos", 0);
            savedWasPlaying = statePrefs.getBoolean("playing", false);
            pendingSeek = savedPos > 0;
        } catch (Throwable ignored) { }
    }
}
