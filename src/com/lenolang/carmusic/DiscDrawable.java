package com.lenolang.carmusic;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/** 自绘黑胶唱片封面（网易云车机风），API 17 可用，无需图片资源。 */
public class DiscDrawable extends Drawable {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int size;
    private boolean playing;

    public DiscDrawable(int sizePx, boolean playing) {
        size = sizePx;
        this.playing = playing;
    }

    public void setPlaying(boolean p) {
        playing = p;
    }

    @Override
    public void draw(Canvas canvas) {
        RectF b = new RectF(getBounds());
        if (b.isEmpty()) {
            return;
        }
        float cx = b.centerX();
        float cy = b.centerY();
        float r = Math.min(b.width(), b.height()) / 2f;

        // 唱片外沿
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF2C2C32);
        canvas.drawCircle(cx, cy, r, paint);

        // 黑胶主体
        paint.setColor(0xFF121216);
        canvas.drawCircle(cx, cy, r * 0.94f, paint);

        // 纹路
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1f, r * 0.025f));
        paint.setColor(0xFF26262C);
        for (int i = 3; i >= 1; i--) {
            canvas.drawCircle(cx, cy, r * (0.42f + i * 0.15f), paint);
        }

        // 红色中心标
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(playing ? 0xFFEC4141 : 0xFFB53438);
        canvas.drawCircle(cx, cy, r * 0.34f, paint);

        // 中心孔
        paint.setColor(0xFF1C1C20);
        canvas.drawCircle(cx, cy, r * 0.08f, paint);

        // 小红点装饰，模拟旋转标记
        paint.setColor(0xFFFFFFFF);
        canvas.drawCircle(cx, cy - r * 0.21f, Math.max(1.5f, r * 0.045f), paint);
    }

    @Override
    public int getIntrinsicWidth() {
        return size;
    }

    @Override
    public int getIntrinsicHeight() {
        return size;
    }

    @Override
    public void setAlpha(int alpha) {
        paint.setAlpha(alpha);
    }

    @Override
    public void setColorFilter(ColorFilter cf) {
        paint.setColorFilter(cf);
    }

    @Override
    public int getOpacity() {
        return PixelFormat.OPAQUE;
    }
}
