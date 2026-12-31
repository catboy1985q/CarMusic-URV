package com.lenolang.carmusic;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.media.AudioManager;
import android.media.RemoteControlClient;
import android.media.MediaMetadataRetriever;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

/**
 * 对外媒体桥接（Android 4.0–4.3 / API14–18）：
 *  1) 注册 RemoteControlClient，StradaOS 通过系统 IRemoteControlDisplay 读取标题/歌手/专辑/时长/封面/播放状态；
 *  2) 同步发送 com.android.music.* 广播，兼容 StradaOS 广播通道及常见车机桌面。
 * 仅使用 API17 可用接口，不引入新依赖。
 */
public class MediaBridge {
    private static final String ACTION_META_CHANGED = "com.android.music.metachanged";
    private static final String ACTION_STATE_CHANGED = "com.android.music.playstatechanged";
    private static final String ACTION_QUEUE_CHANGED = "com.android.music.queuechanged";
    /** 当前歌词行对外广播，供 StradaOS 的 Halo Arco 左侧歌词卡读取。 */
    public static final String ACTION_LYRIC = "com.lenolang.carmusic.LYRIC";
    public static final String ACTION_REQUEST_LYRIC = "com.lenolang.carmusic.REQUEST_LYRIC";

    private static final int FLAGS = RemoteControlClient.FLAG_KEY_MEDIA_PLAY
            | RemoteControlClient.FLAG_KEY_MEDIA_PAUSE
            | RemoteControlClient.FLAG_KEY_MEDIA_PLAY_PAUSE
            | RemoteControlClient.FLAG_KEY_MEDIA_STOP
            | RemoteControlClient.FLAG_KEY_MEDIA_NEXT
            | RemoteControlClient.FLAG_KEY_MEDIA_PREVIOUS;

    private final Context ctx;
    private final AudioManager am;
    private final ComponentName receiver;
    private final Handler tick = new Handler(Looper.getMainLooper());
    private RemoteControlClient rcc;
    private boolean registered;
    private int state = RemoteControlClient.PLAYSTATE_STOPPED;
    private String title = "", artist = "", album = "";
    private long durationMs = -1;
    private Bitmap art;
    private String lastLyric;
    private BroadcastReceiver lyricReq;

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            tick.removeCallbacks(this);
            if (state == RemoteControlClient.PLAYSTATE_PLAYING) {
                broadcastState(true, -1);
                publishLyric(false);
                tick.postDelayed(this, 1000);
            }
        }
    };

    public MediaBridge(Context c) {
        ctx = c.getApplicationContext();
        am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
        receiver = new ComponentName(ctx, MediaButtonReceiver.class);
        register();
    }

    private void register() {
        try {
            am.registerMediaButtonEventReceiver(receiver);
            Intent btn = new Intent(Intent.ACTION_MEDIA_BUTTON);
            btn.setComponent(receiver);
            PendingIntent pi = PendingIntent.getBroadcast(ctx, 0, btn,
                    PendingIntent.FLAG_UPDATE_CURRENT);
            rcc = new RemoteControlClient(pi);
            rcc.setTransportControlFlags(FLAGS);
            am.registerRemoteControlClient(rcc);
            registered = true;
            Log.i("CarMusic", "MediaBridge registered RemoteControlClient");
        } catch (Throwable e) {
            registered = false;
            rcc = null;
            Log.w("CarMusic", "MediaBridge register failed: " + e);
        }
        lyricReq = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                publishLyric(true);
            }
        };
        try {
            ctx.registerReceiver(lyricReq, new IntentFilter(ACTION_REQUEST_LYRIC));
        } catch (Throwable e) {
            lyricReq = null;
        }
    }

    /** 重新注册媒体键接收器，把本应用顶到系统媒体键队列最前面。 */
    public void reassert() {
        if (am != null && receiver != null) {
            try { am.registerMediaButtonEventReceiver(receiver); } catch (Throwable ignored) { }
        }
    }

    public void release() {
        tick.removeCallbacks(ticker);
        try {
            if (lyricReq != null) {
                ctx.unregisterReceiver(lyricReq);
                lyricReq = null;
            }
        } catch (Throwable ignored) {
        }
        try {
            if (rcc != null) {
                rcc.setPlaybackState(RemoteControlClient.PLAYSTATE_STOPPED);
                am.unregisterRemoteControlClient(rcc);
            }
            am.unregisterMediaButtonEventReceiver(receiver);
        } catch (Throwable ignored) {
        }
        registered = false;
        rcc = null;
    }

    /** 曲目切换：元数据与封面同步到系统远程控制显示与广播。 */
    public void publishSong(Song s, long durationMs) {
        title = s == null ? "" : (s.name == null ? "" : s.name);
        artist = s == null ? "" : (s.artist == null ? "" : s.artist);
        album = s == null ? "" : (s.album == null ? "" : s.album);
        this.durationMs = durationMs > 0 ? durationMs : (s != null && s.duration > 0 ? s.duration * 1000L : -1);
        art = cover(ThemeManager.accent(ctx));
        lastLyric = null;
        applyMetadata();
        broadcastMeta();
        broadcastQueue();
        publishLyric(true);
    }

    /** 仅更新时长（MediaPlayer 准备好后拿到真实时长）。 */
    public void updateDuration(long durationMs) {
        if (durationMs <= 0 || durationMs == this.durationMs) {
            return;
        }
        this.durationMs = durationMs;
        applyMetadata();
        broadcastMeta();
    }

    public void setState(int playbackState) {
        state = playbackState;
        tick.removeCallbacks(ticker);
        if (rcc != null && registered) {
            try {
                rcc.setPlaybackState(playbackState);
            } catch (Throwable ignored) {
            }
        }
        broadcastState(playbackState == RemoteControlClient.PLAYSTATE_PLAYING, -1);
        publishLyric(true);
        if (state == RemoteControlClient.PLAYSTATE_PLAYING) {
            tick.postDelayed(ticker, 1000);
        }
    }

    /** 对外发布当前歌词行及上下文；只有行内容或播放状态变化时才发广播。 */
    private void publishLyric(boolean force) {
        PlaybackService svc = PlaybackService.active();
        Lrc lrc = svc == null ? null : svc.getLrc();
        long pos = svc == null ? -1 : svc.getPosition();
        int idx = lrc == null ? -1 : lrc.indexAt(pos < 0 ? 0 : pos);
        java.util.List<Lrc.Line> ls = lrc == null ? null : lrc.lines();
        String line = idx >= 0 ? ls.get(idx).text : "";
        String prev = idx > 0 ? ls.get(idx - 1).text : "";
        String next = ls != null && idx + 1 < ls.size() ? ls.get(idx + 1).text : "";
        boolean playing = state == RemoteControlClient.PLAYSTATE_PLAYING;
        // 展开歌词卡时一次多显示几行：随广播带出当前行前后各 3 行窗口
        java.util.ArrayList<String> window = new java.util.ArrayList<String>();
        int cur = -1;
        if (ls != null && idx >= 0 && idx < ls.size()) {
            int from = Math.max(0, idx - 3), to = Math.min(ls.size() - 1, idx + 3);
            for (int k = from; k <= to; k++) window.add(ls.get(k).text);
            cur = idx - from;
        }
        String sig = playing + "|" + line + "|" + prev + "|" + next + "|" + cur + "|" + window.toString();
        if (!force && sig.equals(lastLyric)) {
            return;
        }
        lastLyric = sig;
        Intent i = new Intent(ACTION_LYRIC);
        i.putExtra("line", line);
        i.putExtra("prev", prev);
        i.putExtra("next", next);
        i.putStringArrayListExtra("lines", window);
        i.putExtra("cur", cur);
        i.putExtra("track", title);
        i.putExtra("playing", playing);
        i.putExtra("position", pos);
        i.putExtra("duration", durationMs);
        ctx.sendBroadcast(i);
    }

    private void applyMetadata() {
        if (rcc == null || !registered) {
            return;
        }
        try {
            RemoteControlClient.MetadataEditor ed = rcc.editMetadata(true);
            ed.putString(MediaMetadataRetriever.METADATA_KEY_TITLE, title);
            ed.putString(MediaMetadataRetriever.METADATA_KEY_ARTIST, artist);
            ed.putString(MediaMetadataRetriever.METADATA_KEY_ALBUM, album);
            if (durationMs > 0) {
                ed.putLong(MediaMetadataRetriever.METADATA_KEY_DURATION, durationMs);
            }
            if (art != null) {
                ed.putBitmap(RemoteControlClient.MetadataEditor.BITMAP_KEY_ARTWORK, art);
            }
            ed.apply();
        } catch (Throwable e) {
            Log.w("CarMusic", "MediaBridge metadata failed: " + e);
        }
    }

    private void broadcastMeta() {
        Intent i = new Intent(ACTION_META_CHANGED);
        i.putExtra("track", title);
        i.putExtra("artist", artist);
        i.putExtra("album", album);
        if (durationMs > 0) {
            i.putExtra("duration", durationMs);
        }
        i.putExtra("playing", state == RemoteControlClient.PLAYSTATE_PLAYING);
        ctx.sendBroadcast(i);
    }

    private void broadcastState(boolean playing, long positionMs) {
        Intent i = new Intent(ACTION_STATE_CHANGED);
        i.putExtra("track", title);
        i.putExtra("artist", artist);
        i.putExtra("album", album);
        i.putExtra("playing", playing);
        i.putExtra("playstate", playing ? 1 : 0);
        if (durationMs > 0) {
            i.putExtra("duration", durationMs);
        }
        if (positionMs >= 0) {
            i.putExtra("position", positionMs);
        }
        ctx.sendBroadcast(i);
    }

    private void broadcastQueue() {
        try {
            ctx.sendBroadcast(new Intent(ACTION_QUEUE_CHANGED));
        } catch (Throwable ignored) {
        }
    }

    /** 生成跟随皮肤的云村黑胶封面，让 StradaOS 音乐卡片有封面可显示。 */
    private static Bitmap cover(int accent) {
        try {
            int size = 256;
            Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(b);
            c.drawColor(0xFF121216);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setColor(accent);
            c.drawCircle(size / 2f, size / 2f, 104, p);
            p.setColor(0xFF1B1B20);
            c.drawCircle(size / 2f, size / 2f, 88, p);
            p.setColor(0xFF2C2C34);
            for (int r = 34; r <= 80; r += 10) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1.5f);
                c.drawCircle(size / 2f, size / 2f, r, p);
            }
            p.setStyle(Paint.Style.FILL);
            p.setColor(accent);
            c.drawCircle(size / 2f, size / 2f, 22, p);
            p.setColor(0xFF121216);
            c.drawCircle(size / 2f, size / 2f, 6, p);
            return b;
        } catch (Throwable e) {
            return null;
        }
    }
}
