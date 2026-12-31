package com.lenolang.carmusic;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.view.KeyEvent;

/**
 * 系统媒体键接收器：供 RemoteControlClient 的 PendingIntent、车机方向盘按键、
 * 耳机线控与 StradaOS 媒体卡片控制播放使用（Android 4.0+）。
 */
public class MediaButtonReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context ctx, Intent intent) {
        if (!Intent.ACTION_MEDIA_BUTTON.equals(intent.getAction())) {
            return;
        }
        KeyEvent ev = (KeyEvent) intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT);
        if (ev == null || ev.getAction() != KeyEvent.ACTION_DOWN) {
            return;
        }
        // 服务不在时直接拉起，并让它恢复上次歌单与断点；统一走 ACTION_CMD 避免进程冷启动丢失按键
        Intent cmd = new Intent(ctx, PlaybackService.class);
        cmd.setAction(PlaybackService.ACTION_CMD);
        cmd.putExtra("key", ev.getKeyCode());
        ctx.startService(cmd);
    }
}
