package com.lenolang.carmusic;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/** API 17 可用的自绘矢量图标，避免依赖 VectorDrawable(API 21+) 与老式系统图标。 */
public class IconDrawable extends Drawable {
    public static final int PLAY = 1;
    public static final int PAUSE = 2;
    public static final int PREV = 3;
    public static final int NEXT = 4;
    public static final int LYRIC = 5;
    public static final int SEARCH = 6;
    public static final int MUSIC = 7;
    public static final int BACK = 8;
    public static final int LIST = 9;
    public static final int INFO = 10;
    public static final int HEART = 11;
    public static final int DICE = 12;
    public static final int ARTIST = 13;
    public static final int CLOCK = 14;
    public static final int HEART_OUTLINE = 15;
    public static final int REPEAT_ALL = 16;
    public static final int REPEAT_ONE = 17;
    public static final int SHUFFLE = 18;
    public static final int DISCOVER = 19;
    public static final int HOME = 20;
    public static final int EXIT = 21;
    public static final int SETTINGS = 22;
    public static final int CHEVRON = 23;

    private final Path path = new Path();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int size;
    private boolean outlined = false;

    public IconDrawable(int kind, int color, int sizePx) {
        size = sizePx;
        paint.setColor(color);
        paint.setStyle(Paint.Style.FILL);
        stroke.setColor(color);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(9f);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        stroke.setStrokeJoin(Paint.Join.ROUND);
        build(kind);
    }

    private void build(int kind) {
        switch (kind) {
            case PLAY:
                path.moveTo(28, 16);
                path.lineTo(86, 50);
                path.lineTo(28, 84);
                path.close();
                break;
            case PAUSE:
                path.addRect(new RectF(24, 18, 42, 82), Path.Direction.CW);
                path.addRect(new RectF(58, 18, 76, 82), Path.Direction.CW);
                break;
            case PREV:
                path.addRect(new RectF(14, 20, 24, 80), Path.Direction.CW);
                path.moveTo(84, 18);
                path.lineTo(32, 50);
                path.lineTo(84, 82);
                path.close();
                break;
            case NEXT:
                path.addRect(new RectF(76, 20, 86, 80), Path.Direction.CW);
                path.moveTo(16, 18);
                path.lineTo(68, 50);
                path.lineTo(16, 82);
                path.close();
                break;
            case LYRIC:
                path.addOval(new RectF(16, 66, 40, 86), Path.Direction.CW);
                path.addRect(new RectF(36, 22, 43, 72), Path.Direction.CW);
                path.moveTo(36, 22);
                path.lineTo(70, 32);
                path.lineTo(70, 41);
                path.lineTo(43, 32);
                path.close();
                path.addRect(new RectF(56, 55, 88, 62), Path.Direction.CW);
                path.addRect(new RectF(56, 71, 82, 78), Path.Direction.CW);
                break;
            case SEARCH:
                path.addCircle(42, 42, 22, Path.Direction.CW);
                path.addCircle(42, 42, 14, Path.Direction.CCW);
                path.moveTo(58, 58);
                path.lineTo(64, 52);
                path.lineTo(86, 74);
                path.lineTo(80, 80);
                path.close();
                break;
            case MUSIC:
                path.addOval(new RectF(16, 66, 42, 86), Path.Direction.CW);
                path.addOval(new RectF(60, 56, 86, 76), Path.Direction.CW);
                path.addRect(new RectF(38, 22, 45, 72), Path.Direction.CW);
                path.addRect(new RectF(82, 14, 89, 62), Path.Direction.CW);
                path.moveTo(38, 22);
                path.lineTo(89, 14);
                path.lineTo(89, 24);
                path.lineTo(45, 32);
                path.close();
                break;
            case BACK:
                // 网易云式细线返回箭头，克制不抢眼
                outlined = true;
                path.moveTo(82, 50);
                path.lineTo(20, 50);
                path.moveTo(44, 26);
                path.lineTo(20, 50);
                path.lineTo(44, 74);
                break;
            case LIST:
                path.addRect(new RectF(14, 20, 86, 30), Path.Direction.CW);
                path.addRect(new RectF(14, 45, 86, 55), Path.Direction.CW);
                path.addRect(new RectF(14, 70, 64, 80), Path.Direction.CW);
                break;
            case INFO:
                path.addCircle(50, 24, 9, Path.Direction.CW);
                path.addRect(new RectF(42, 40, 58, 84), Path.Direction.CW);
                break;
            case HEART:
                buildHeart();
                break;
            case HEART_OUTLINE:
                outlined = true;
                buildHeart();
                break;
            case REPEAT_ALL:
            case REPEAT_ONE:
                outlined = true;
                // 上弧箭头：从左向右
                path.moveTo(22, 44);
                path.lineTo(22, 34);
                path.quadTo(22, 22, 36, 22);
                path.lineTo(72, 22);
                path.quadTo(82, 22, 82, 32);
                path.lineTo(82, 40);
                path.moveTo(74, 32);
                path.lineTo(82, 40);
                path.lineTo(90, 32);
                // 下弧箭头：从右向左
                path.moveTo(78, 56);
                path.lineTo(78, 66);
                path.quadTo(78, 78, 64, 78);
                path.lineTo(28, 78);
                path.quadTo(18, 78, 18, 68);
                path.lineTo(18, 60);
                path.moveTo(10, 68);
                path.lineTo(18, 60);
                path.lineTo(26, 68);
                if (kind == REPEAT_ONE) {
                    // 中央「1」表示单曲循环
                    path.moveTo(44, 46);
                    path.lineTo(53, 40);
                    path.lineTo(53, 62);
                    path.moveTo(46, 62);
                    path.lineTo(60, 62);
                }
                break;
            case SHUFFLE:
                outlined = true;
                path.moveTo(14, 26);
                path.cubicTo(36, 26, 40, 74, 84, 74);
                path.moveTo(74, 65);
                path.lineTo(84, 74);
                path.lineTo(74, 83);
                path.moveTo(14, 74);
                path.cubicTo(36, 74, 40, 26, 84, 26);
                path.moveTo(74, 17);
                path.lineTo(84, 26);
                path.lineTo(74, 35);
                break;
            case DISCOVER:
                path.addCircle(50, 50, 38, Path.Direction.CW);
                path.addCircle(50, 50, 31, Path.Direction.CCW);
                path.moveTo(64, 36);
                path.lineTo(56, 56);
                path.lineTo(36, 64);
                path.lineTo(44, 44);
                path.close();
                break;
            case HOME:
                outlined = true;
                path.moveTo(12, 48);
                path.lineTo(50, 14);
                path.lineTo(88, 48);
                path.moveTo(22, 44);
                path.lineTo(22, 86);
                path.lineTo(78, 86);
                path.lineTo(78, 44);
                path.moveTo(40, 86);
                path.lineTo(40, 60);
                path.lineTo(60, 60);
                path.lineTo(60, 86);
                break;
            case EXIT:
                outlined = true;
                path.moveTo(50, 14);
                path.lineTo(50, 52);
                path.addArc(new RectF(18, 32, 82, 92), 145, 250);
                break;
            case SETTINGS:
                outlined = true;
                path.addCircle(50, 50, 24, Path.Direction.CW);
                path.addCircle(50, 50, 16, Path.Direction.CCW);
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4.0;
                    path.moveTo((float) (50 + 28 * Math.cos(a)), (float) (50 + 28 * Math.sin(a)));
                    path.lineTo((float) (50 + 40 * Math.cos(a)), (float) (50 + 40 * Math.sin(a)));
                }
                break;
            case CHEVRON:
                outlined = true;
                path.moveTo(38, 22);
                path.lineTo(66, 50);
                path.lineTo(38, 78);
                break;
            case DICE:
                path.addRect(new RectF(12, 12, 88, 88), Path.Direction.CW);
                path.addRect(new RectF(22, 22, 78, 78), Path.Direction.CCW);
                path.addCircle(34, 34, 6, Path.Direction.CW);
                path.addCircle(50, 50, 6, Path.Direction.CW);
                path.addCircle(66, 66, 6, Path.Direction.CW);
                break;
            case ARTIST:
                path.addCircle(50, 30, 15, Path.Direction.CW);
                path.moveTo(14, 86);
                path.cubicTo(14, 60, 30, 52, 50, 52);
                path.cubicTo(70, 52, 86, 60, 86, 86);
                path.close();
                break;
            case CLOCK:
                path.addCircle(50, 50, 38, Path.Direction.CW);
                path.addCircle(50, 50, 31, Path.Direction.CCW);
                path.addRect(new RectF(46, 24, 54, 52), Path.Direction.CW);
                path.addRect(new RectF(50, 46, 72, 54), Path.Direction.CW);
                path.addCircle(50, 50, 5, Path.Direction.CW);
                break;
            default:
                break;
        }
    }

    private void buildHeart() {
        path.moveTo(50, 84);
        path.cubicTo(10, 58, 10, 24, 32, 20);
        path.cubicTo(42, 18, 48, 24, 50, 30);
        path.cubicTo(52, 24, 58, 18, 68, 20);
        path.cubicTo(90, 24, 90, 58, 50, 84);
        path.close();
    }

    @Override
    public void draw(Canvas canvas) {
        RectF b = new RectF(getBounds());
        if (b.isEmpty()) {
            return;
        }
        canvas.save();
        canvas.translate(b.left, b.top);
        canvas.scale(b.width() / 100f, b.height() / 100f);
        canvas.drawPath(path, outlined ? stroke : paint);
        canvas.restore();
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
        stroke.setAlpha(alpha);
    }

    @Override
    public void setColorFilter(ColorFilter cf) {
        paint.setColorFilter(cf);
        stroke.setColorFilter(cf);
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
