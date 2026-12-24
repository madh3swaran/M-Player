package com.mady.mplayer;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.AnimationDrawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.widget.ImageView;

public final class ThemeIconFactory {

    public enum IconType {
        PLAY,
        PAUSE,
        PREV,
        NEXT,
        REW,
        FWD,
        LOCK,
        UNLOCK,
        SCREENSHOT,
        SUBTITLE,
        AUDIO,
        ASPECT,
        ROTATE,
        BACK,
        THEME,
        INFO,
        FOLDER,
        BRIGHTNESS,
        VOLUME,
        LOGO,
        SETTINGS,
        CHANGELOG,
        GITHUB,
        TELEGRAM,
        SPEED,
        EXPAND,
        COLLAPSE,
        ENHANCE,
        SEARCH,
        MORE_VERT,
        VIEW_GRID,
        VIEW_LIST,
        MOVE,
        COPY,
        DELETE,
        RENAME,
        SHARE
    }

    private ThemeIconFactory() {}

    public static void setThemedIcon(ImageView target, IconType type, ThemeManager.ThemeId theme, boolean onDarkHud) {
        if (target == null) return;
        setThemedIcon(target, type, ThemeManager.getSpec(target.getContext()), onDarkHud);
    }

    /** Sets a Material 3 Expressive theme-styled icon without blinking. */
    public static void setThemedIcon(ImageView target, IconType type, ThemeManager.ThemeSpec spec, boolean onDarkHud) {
        if (target == null) return;
        target.setImageDrawable(createIconFrame(target.getContext(), type, spec, onDarkHud, 0));
    }

    public static Drawable createIcon(Context ctx, IconType type, ThemeManager.ThemeId theme, boolean onDarkHud) {
        return createIconFrame(ctx, type, ThemeManager.getSpec(ctx), onDarkHud, 0);
    }

    public static Drawable createIcon(Context ctx, IconType type, ThemeManager.ThemeSpec spec, boolean onDarkHud) {
        return createIconFrame(ctx, type, spec, onDarkHud, 0);
    }

    private static Drawable createIconFrame(Context ctx, IconType type, ThemeManager.ThemeSpec spec,
                                            boolean onDarkHud, int animFrame) {
        ThemeManager.ThemeId theme = spec.id;
        final int size = 128;
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);

        int primary = onDarkHud ? Color.WHITE : spec.textPrimary;
        int accent = spec.accentPrimary;
        int secondary = spec.accentSecondary;

        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        fill.setStyle(Paint.Style.FILL);
        fill.setColor(primary);

        Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        stroke.setStrokeJoin(Paint.Join.ROUND);
        stroke.setColor(primary);
        stroke.setStrokeWidth(theme == ThemeManager.ThemeId.CARTOON_ANIME ? 7.5f : 6.5f);

        Paint outline = new Paint(Paint.ANTI_ALIAS_FLAG);
        outline.setStyle(Paint.Style.STROKE);
        outline.setStrokeCap(Paint.Cap.ROUND);
        outline.setStrokeJoin(Paint.Join.ROUND);
        outline.setColor(0xFF131524);
        outline.setStrokeWidth(9f);

        if (theme == ThemeManager.ThemeId.CARTOON_ANIME) {
            fill.setColor(accent);
            // Smooth non-jumping animation: twinkling sparkle + soft accent shimmer
            if (type != IconType.LOGO && type != IconType.GITHUB && type != IconType.TELEGRAM) {
                float sr = animFrame == 1 ? 10.5f : (animFrame == 2 ? 6.5f : 8.5f);
                int sparkCol = animFrame == 0 ? secondary : (animFrame == 1 ? Color.WHITE : accent);
                drawSparkle(c, 106, 22, sr, sparkCol);
                if (animFrame == 1) {
                    drawSparkle(c, 22, 104, 6f, secondary);
                }
            }
        }

        switch (type) {
            case PLAY:
                drawFluentPlay(c, theme, fill, stroke, outline, accent, secondary, primary);
                break;
            case PAUSE:
                drawFluentPause(c, theme, fill, outline, accent, primary);
                break;
            case PREV:
                drawFluentPrevNext(c, true, theme, fill, outline, accent, primary);
                break;
            case NEXT:
                drawFluentPrevNext(c, false, theme, fill, outline, accent, primary);
                break;
            case REW:
                drawFluentSeekSkip(c, true, theme, stroke, accent, primary);
                break;
            case FWD:
                drawFluentSeekSkip(c, false, theme, stroke, accent, primary);
                break;
            case LOCK:
                drawFluentLock(c, true, theme, fill, stroke, outline, accent, secondary, primary);
                break;
            case UNLOCK:
                drawFluentLock(c, false, theme, fill, stroke, outline, accent, secondary, primary);
                break;
            case SCREENSHOT:
                drawFluentScreenshot(c, theme, fill, stroke, outline, accent, primary);
                break;
            case SUBTITLE:
                drawFluentSubtitle(c, theme, stroke, accent, primary);
                break;
            case AUDIO:
                drawFluentAudio(c, theme, fill, stroke, accent, primary);
                break;
            case ASPECT:
                drawFluentAspect(c, theme, stroke, accent, primary);
                break;
            case ROTATE:
                drawFluentRotate(c, theme, stroke, accent, primary);
                break;
            case BACK:
                drawFluentBack(c, stroke, primary);
                break;
            case THEME:
                drawFluentPalette(c, fill, stroke, accent, secondary, primary);
                break;
            case INFO:
                drawFluentInfo(c, fill, stroke, accent, primary);
                break;
            case FOLDER:
                drawFluentFolder(c, stroke, accent, primary);
                break;
            case BRIGHTNESS:
                drawFluentBrightness(c, fill, stroke, secondary);
                break;
            case VOLUME:
                drawFluentVolume(c, fill, stroke, accent, primary);
                break;
            case LOGO:
                drawLogo(c, theme, fill, accent, secondary);
                break;
            case SETTINGS:
                drawFluentSettings(c, stroke, accent, primary);
                break;
            case CHANGELOG:
                drawFluentChangelog(c, stroke, accent, primary);
                break;
            case GITHUB:
                drawGithub(c, fill, accent);
                break;
            case TELEGRAM:
                drawTelegram(c, fill, secondary);
                break;
            case SPEED:
                drawFluentSpeed(c, stroke, accent, primary);
                break;
            case EXPAND:
                drawFluentExpandCollapse(c, true, stroke, accent, primary);
                break;
            case COLLAPSE:
                drawFluentExpandCollapse(c, false, stroke, accent, primary);
                break;
            case ENHANCE:
                drawFluentEnhance(c, fill, stroke, accent, secondary, primary);
                break;
            case SEARCH:
                drawExpressiveSearch(c, stroke, accent, primary);
                break;
            case MORE_VERT:
                drawMoreVert(c, fill, accent, primary);
                break;
            case VIEW_GRID:
                drawViewGrid(c, fill, accent, primary);
                break;
            case VIEW_LIST:
                drawViewList(c, fill, stroke, accent, primary);
                break;
            case MOVE:
                drawMove(c, stroke, accent, primary);
                break;
            case COPY:
                drawCopy(c, stroke, accent, primary);
                break;
            case DELETE:
                drawDelete(c, stroke, accent, primary);
                break;
            case RENAME:
                drawRename(c, stroke, accent, primary);
                break;
            case SHARE:
                drawShare(c, fill, stroke, accent, primary);
                break;
        }

        return new BitmapDrawable(ctx.getResources(), bmp);
    }

    private static void drawSparkle(Canvas c, float cx, float cy, float r, int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        Path star = new Path();
        star.moveTo(cx, cy - r);
        star.quadTo(cx, cy, cx + r, cy);
        star.quadTo(cx, cy, cx, cy + r);
        star.quadTo(cx, cy, cx - r, cy);
        star.quadTo(cx, cy, cx, cy - r);
        star.close();
        c.drawPath(star, p);
    }

    private static void drawFluentPlay(Canvas c, ThemeManager.ThemeId theme, Paint fill, Paint stroke,
                                       Paint outline, int accent, int secondary, int primary) {
        if (theme == ThemeManager.ThemeId.CARTOON_ANIME) {
            Paint badge = new Paint(Paint.ANTI_ALIAS_FLAG);
            badge.setColor(accent);
            c.drawCircle(64, 64, 46, outline);
            c.drawCircle(64, 64, 43, badge);
            Path tri = new Path();
            tri.moveTo(52, 42);
            tri.lineTo(88, 64);
            tri.lineTo(52, 86);
            tri.close();
            fill.setColor(Color.WHITE);
            c.drawPath(tri, outline);
            c.drawPath(tri, fill);
            return;
        }
        // Win11 Fluent Media Player rounded-fill play triangle
        Path tri = new Path();
        tri.moveTo(42, 30);
        tri.lineTo(96, 64);
        tri.lineTo(42, 98);
        tri.close();
        fill.setColor(primary);
        c.drawPath(tri, fill);
        stroke.setColor(primary);
        stroke.setStrokeWidth(10f);
        c.drawPath(tri, stroke);
    }

    private static void drawFluentPause(Canvas c, ThemeManager.ThemeId theme, Paint fill,
                                        Paint outline, int accent, int primary) {
        if (theme == ThemeManager.ThemeId.CARTOON_ANIME) {
            Paint badge = new Paint(Paint.ANTI_ALIAS_FLAG);
            badge.setColor(accent);
            c.drawCircle(64, 64, 46, outline);
            c.drawCircle(64, 64, 43, badge);
            fill.setColor(Color.WHITE);
            RectF l = new RectF(46, 40, 58, 88);
            RectF r = new RectF(70, 40, 82, 88);
            c.drawRoundRect(l, 6, 6, outline);
            c.drawRoundRect(r, 6, 6, outline);
            c.drawRoundRect(l, 6, 6, fill);
            c.drawRoundRect(r, 6, 6, fill);
            return;
        }
        fill.setColor(primary);
        c.drawRoundRect(new RectF(40, 32, 54, 96), 7, 7, fill);
        c.drawRoundRect(new RectF(74, 32, 88, 96), 7, 7, fill);
    }

    private static void drawFluentPrevNext(Canvas c, boolean isPrev, ThemeManager.ThemeId theme,
                                           Paint fill, Paint outline, int accent, int primary) {
        fill.setColor(theme == ThemeManager.ThemeId.CARTOON_ANIME ? accent : primary);
        Path tri = new Path();
        if (isPrev) {
            c.drawRoundRect(new RectF(32, 38, 40, 90), 4, 4, fill);
            tri.moveTo(90, 38);
            tri.lineTo(48, 64);
            tri.lineTo(90, 90);
        } else {
            c.drawRoundRect(new RectF(88, 38, 96, 90), 4, 4, fill);
            tri.moveTo(38, 38);
            tri.lineTo(80, 64);
            tri.lineTo(38, 90);
        }
        tri.close();
        if (theme == ThemeManager.ThemeId.CARTOON_ANIME) {
            c.drawPath(tri, outline);
        }
        c.drawPath(tri, fill);
    }

    private static void drawFluentSeekSkip(Canvas c, boolean isRew, ThemeManager.ThemeId theme,
                                           Paint stroke, int accent, int primary) {
        stroke.setColor(theme == ThemeManager.ThemeId.CARTOON_ANIME ? accent : primary);
        RectF oval = new RectF(28, 30, 100, 102);
        if (isRew) {
            c.drawArc(oval, -50, 260, false, stroke);
            Path arrow = new Path();
            arrow.moveTo(40, 24);
            arrow.lineTo(26, 40);
            arrow.lineTo(44, 43);
            c.drawPath(arrow, stroke);
        } else {
            c.drawArc(oval, 230, -260, false, stroke);
            Path arrow = new Path();
            arrow.moveTo(88, 24);
            arrow.lineTo(102, 40);
            arrow.lineTo(84, 43);
            c.drawPath(arrow, stroke);
        }
        Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
        txt.setColor(primary);
        txt.setTextSize(28f);
        txt.setFakeBoldText(true);
        txt.setTextAlign(Paint.Align.CENTER);
        c.drawText("10", 64, 76, txt);
    }

    private static void drawFluentLock(Canvas c, boolean locked, ThemeManager.ThemeId theme,
                                       Paint fill, Paint stroke, Paint outline, int accent, int secondary, int primary) {
        int col = theme == ThemeManager.ThemeId.CARTOON_ANIME ? secondary : primary;
        stroke.setColor(col);
        fill.setColor(col);
        RectF shackle = new RectF(42, 24, 86, 66);
        if (locked) {
            c.drawArc(shackle, 180, 180, false, stroke);
            c.drawLine(42, 45, 42, 58, stroke);
            c.drawLine(86, 45, 86, 58, stroke);
        } else {
            c.drawArc(shackle, 180, 145, false, stroke);
            c.drawLine(42, 45, 42, 58, stroke);
        }
        RectF body = new RectF(34, 58, 94, 102);
        if (theme == ThemeManager.ThemeId.CARTOON_ANIME) {
            c.drawRoundRect(body, 14, 14, outline);
            fill.setColor(accent);
            c.drawRoundRect(body, 14, 14, fill);
            drawSparkle(c, 64, 80, 11, Color.WHITE);
        } else {
            c.drawRoundRect(body, 12, 12, stroke);
            c.drawCircle(64, 80, 6f, fill);
        }
    }

    private static void drawFluentScreenshot(Canvas c, ThemeManager.ThemeId theme, Paint fill, Paint stroke,
                                             Paint outline, int accent, int primary) {
        int col = theme == ThemeManager.ThemeId.CARTOON_ANIME ? accent : primary;
        stroke.setColor(col);
        RectF cam = new RectF(24, 40, 104, 96);
        Path top = new Path();
        top.moveTo(46, 40);
        top.lineTo(54, 26);
        top.lineTo(74, 26);
        top.lineTo(82, 40);
        if (theme == ThemeManager.ThemeId.CARTOON_ANIME) {
            c.drawRoundRect(cam, 14, 14, outline);
            fill.setColor(accent);
            c.drawRoundRect(cam, 14, 14, fill);
            c.drawPath(top, outline);
            fill.setColor(Color.WHITE);
            c.drawCircle(64, 68, 15, outline);
            c.drawCircle(64, 68, 13, fill);
        } else {
            c.drawRoundRect(cam, 12, 12, stroke);
            c.drawPath(top, stroke);
            c.drawCircle(64, 68, 14, stroke);
        }
    }

    private static void drawFluentSubtitle(Canvas c, ThemeManager.ThemeId theme, Paint stroke, int accent, int primary) {
        stroke.setColor(theme == ThemeManager.ThemeId.CARTOON_ANIME ? accent : primary);
        c.drawRoundRect(new RectF(24, 32, 104, 96), 12, 12, stroke);
        c.drawLine(38, 62, 70, 62, stroke);
        c.drawLine(78, 62, 90, 62, stroke);
        c.drawLine(38, 78, 56, 78, stroke);
        c.drawLine(64, 78, 90, 78, stroke);
    }

    private static void drawFluentAudio(Canvas c, ThemeManager.ThemeId theme, Paint fill, Paint stroke,
                                        int accent, int primary) {
        int col = theme == ThemeManager.ThemeId.CARTOON_ANIME ? accent : primary;
        stroke.setColor(col);
        fill.setColor(col);
        c.drawCircle(45, 86, 12, fill);
        c.drawCircle(85, 78, 12, fill);
        c.drawLine(55, 86, 55, 34, stroke);
        c.drawLine(95, 78, 95, 26, stroke);
        c.drawLine(55, 34, 95, 26, stroke);
    }

    private static void drawFluentAspect(Canvas c, ThemeManager.ThemeId theme, Paint stroke, int accent, int primary) {
        stroke.setColor(theme == ThemeManager.ThemeId.CARTOON_ANIME ? accent : primary);
        c.drawRoundRect(new RectF(24, 34, 104, 94), 10, 10, stroke);
        c.drawLine(38, 48, 52, 48, stroke);
        c.drawLine(38, 48, 38, 62, stroke);
        c.drawLine(90, 80, 76, 80, stroke);
        c.drawLine(90, 80, 90, 66, stroke);
    }

    private static void drawFluentRotate(Canvas c, ThemeManager.ThemeId theme, Paint stroke, int accent, int primary) {
        stroke.setColor(theme == ThemeManager.ThemeId.CARTOON_ANIME ? accent : primary);
        RectF arc = new RectF(30, 30, 98, 98);
        c.drawArc(arc, -30, 270, false, stroke);
        Path tip = new Path();
        tip.moveTo(96, 32);
        tip.lineTo(101, 52);
        tip.lineTo(80, 47);
        c.drawPath(tip, stroke);
    }

    private static void drawFluentBack(Canvas c, Paint stroke, int primary) {
        stroke.setColor(primary);
        c.drawLine(94, 64, 34, 64, stroke);
        c.drawLine(58, 40, 34, 64, stroke);
        c.drawLine(58, 88, 34, 64, stroke);
    }

    private static void drawFluentPalette(Canvas c, Paint fill, Paint stroke, int accent, int secondary, int primary) {
        stroke.setColor(primary);
        c.drawCircle(64, 64, 38, stroke);
        fill.setColor(accent);
        c.drawCircle(50, 50, 8, fill);
        fill.setColor(secondary);
        c.drawCircle(78, 48, 8, fill);
        fill.setColor(0xFF4ADE80);
        c.drawCircle(48, 78, 8, fill);
        fill.setColor(primary);
        c.drawCircle(78, 78, 8, fill);
    }

    private static void drawFluentInfo(Canvas c, Paint fill, Paint stroke, int accent, int primary) {
        stroke.setColor(primary);
        c.drawCircle(64, 64, 38, stroke);
        fill.setColor(accent);
        c.drawCircle(64, 45, 6f, fill);
        stroke.setColor(accent);
        c.drawLine(64, 60, 64, 86, stroke);
    }

    private static void drawFluentFolder(Canvas c, Paint stroke, int accent, int primary) {
        stroke.setColor(primary);
        Path p = new Path();
        p.moveTo(24, 38);
        p.lineTo(54, 38);
        p.lineTo(62, 48);
        p.lineTo(104, 48);
        p.lineTo(104, 94);
        p.lineTo(24, 94);
        p.close();
        c.drawPath(p, stroke);
        stroke.setColor(accent);
        c.drawLine(36, 62, 92, 62, stroke);
    }

    private static void drawFluentBrightness(Canvas c, Paint fill, Paint stroke, int secondary) {
        fill.setColor(secondary);
        stroke.setColor(secondary);
        c.drawCircle(64, 64, 17, fill);
        for (int i = 0; i < 8; i++) {
            double ang = Math.toRadians(i * 45);
            float x1 = (float) (64 + Math.cos(ang) * 26);
            float y1 = (float) (64 + Math.sin(ang) * 26);
            float x2 = (float) (64 + Math.cos(ang) * 38);
            float y2 = (float) (64 + Math.sin(ang) * 38);
            c.drawLine(x1, y1, x2, y2, stroke);
        }
    }

    private static void drawFluentVolume(Canvas c, Paint fill, Paint stroke, int accent, int primary) {
        fill.setColor(primary);
        stroke.setColor(accent);
        Path spk = new Path();
        spk.moveTo(28, 53);
        spk.lineTo(48, 53);
        spk.lineTo(70, 34);
        spk.lineTo(70, 94);
        spk.lineTo(48, 75);
        spk.lineTo(28, 75);
        spk.close();
        c.drawPath(spk, fill);
        c.drawArc(new RectF(70, 45, 90, 83), -55, 110, false, stroke);
        c.drawArc(new RectF(75, 32, 104, 96), -55, 110, false, stroke);
    }

    private static void drawLogo(Canvas c, ThemeManager.ThemeId theme, Paint fill, int accent, int secondary) {
        Paint gradPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        gradPaint.setShader(new android.graphics.LinearGradient(
                12f, 12f, 116f, 116f,
                new int[]{0xFF00D2FF, 0xFF2563EB, 0xFF7C3AED},
                null,
                android.graphics.Shader.TileMode.CLAMP));
        c.drawCircle(64, 64, 54, gradPaint);

        fill.setColor(0xFF0F172A);
        c.drawCircle(64, 64, 42, fill);

        Paint ant = new Paint(Paint.ANTI_ALIAS_FLAG);
        ant.setStyle(Paint.Style.STROKE);
        ant.setStrokeCap(Paint.Cap.ROUND);
        ant.setStrokeWidth(4f);
        ant.setColor(0xFF3DDC84);
        c.drawLine(50, 44, 43, 33, ant);
        c.drawLine(78, 44, 85, 33, ant);

        fill.setColor(0xFF3DDC84);
        c.drawArc(new RectF(40, 38, 88, 78), 180, 180, true, fill);
        fill.setColor(0xFF0F172A);
        c.drawCircle(54, 50, 3f, fill);
        c.drawCircle(74, 50, 3f, fill);

        // Smooth rounded-corner video player
        fill.setColor(0xFF1E293B);
        RectF playerBox = new RectF(36, 62, 92, 96);
        c.drawRoundRect(playerBox, 12, 12, fill);
        Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
        border.setStyle(Paint.Style.STROKE);
        border.setStrokeWidth(3f);
        border.setColor(0xFF38BDF8);
        c.drawRoundRect(playerBox, 12, 12, border);

        fill.setColor(Color.WHITE);
        Path tri = new Path();
        tri.moveTo(57, 69);
        tri.lineTo(75, 79);
        tri.lineTo(57, 89);
        tri.close();
        c.drawPath(tri, fill);
    }

    private static void drawFluentSettings(Canvas c, Paint stroke, int accent, int primary) {
        stroke.setColor(primary);
        c.drawCircle(64, 64, 18, stroke);
        stroke.setColor(accent);
        c.drawCircle(64, 64, 32, stroke);
        for (int i = 0; i < 8; i++) {
            double ang = Math.toRadians(i * 45);
            float x1 = (float) (64 + Math.cos(ang) * 32);
            float y1 = (float) (64 + Math.sin(ang) * 32);
            float x2 = (float) (64 + Math.cos(ang) * 44);
            float y2 = (float) (64 + Math.sin(ang) * 44);
            c.drawLine(x1, y1, x2, y2, stroke);
        }
    }

    private static void drawFluentChangelog(Canvas c, Paint stroke, int accent, int primary) {
        stroke.setColor(primary);
        c.drawRoundRect(new RectF(28, 24, 100, 104), 12, 12, stroke);
        stroke.setColor(accent);
        c.drawLine(44, 46, 84, 46, stroke);
        c.drawLine(44, 64, 84, 64, stroke);
        c.drawLine(44, 82, 70, 82, stroke);
    }

    private static void drawGithub(Canvas c, Paint fill, int accent) {
        fill.setColor(0xFF24292E);
        c.drawCircle(64, 64, 54, fill);
        Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(4f);
        ring.setColor(accent);
        c.drawCircle(64, 64, 52, ring);

        fill.setColor(Color.WHITE);
        c.drawCircle(64, 66, 26, fill);
        Path ears = new Path();
        ears.moveTo(41, 52);
        ears.lineTo(42, 33);
        ears.lineTo(56, 44);
        ears.moveTo(87, 52);
        ears.lineTo(86, 33);
        ears.lineTo(72, 44);
        c.drawPath(ears, fill);
        fill.setColor(0xFF24292E);
        c.drawCircle(54, 64, 4.5f, fill);
        c.drawCircle(74, 64, 4.5f, fill);
    }

    private static void drawTelegram(Canvas c, Paint fill, int secondary) {
        fill.setColor(0xFF229ED9);
        c.drawCircle(64, 64, 54, fill);
        Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(4f);
        ring.setColor(secondary);
        c.drawCircle(64, 64, 52, ring);

        fill.setColor(Color.WHITE);
        Path plane = new Path();
        plane.moveTo(32, 64);
        plane.lineTo(90, 40);
        plane.lineTo(78, 90);
        plane.lineTo(60, 75);
        plane.lineTo(49, 84);
        plane.lineTo(52, 69);
        plane.close();
        c.drawPath(plane, fill);
    }

    private static void drawFluentSpeed(Canvas c, Paint stroke, int accent, int primary) {
        stroke.setColor(primary);
        c.drawArc(new RectF(24, 30, 104, 110), 180, 180, false, stroke);
        stroke.setColor(accent);
        c.drawLine(64, 84, 86, 52, stroke);
        Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
        dot.setStyle(Paint.Style.FILL);
        dot.setColor(accent);
        c.drawCircle(64, 84, 7, dot);
    }

    private static void drawFluentExpandCollapse(Canvas c, boolean expand, Paint stroke, int accent, int primary) {
        stroke.setColor(accent);
        c.drawCircle(64, 64, 40, stroke);
        stroke.setColor(primary);
        if (expand) {
            c.drawLine(44, 56, 64, 76, stroke);
            c.drawLine(84, 56, 64, 76, stroke);
        } else {
            c.drawLine(44, 72, 64, 52, stroke);
            c.drawLine(84, 72, 64, 52, stroke);
        }
    }

    private static void drawFluentEnhance(Canvas c, Paint fill, Paint stroke, int accent, int secondary, int primary) {
        // Fluent Magic Wand + Sparkle Stars
        stroke.setColor(primary);
        c.drawLine(30, 98, 76, 52, stroke);
        stroke.setColor(accent);
        c.drawLine(64, 64, 76, 52, stroke);
        drawSparkle(c, 84, 36, 16, secondary);
        drawSparkle(c, 42, 42, 10, accent);
    }

    private static void drawExpressiveSearch(Canvas c, Paint stroke, int accent, int primary) {
        stroke.setColor(primary);
        c.drawCircle(56, 56, 26, stroke);
        stroke.setColor(accent);
        stroke.setStrokeWidth(9f);
        c.drawLine(76, 76, 98, 98, stroke);
    }

    private static void drawMoreVert(Canvas c, Paint fill, int accent, int primary) {
        fill.setColor(primary);
        c.drawCircle(64, 34, 8f, fill);
        fill.setColor(accent);
        c.drawCircle(64, 64, 8f, fill);
        fill.setColor(primary);
        c.drawCircle(64, 94, 8f, fill);
    }

    private static void drawViewGrid(Canvas c, Paint fill, int accent, int primary) {
        fill.setColor(primary);
        c.drawRoundRect(new RectF(26, 26, 58, 58), 8f, 8f, fill);
        c.drawRoundRect(new RectF(70, 70, 102, 102), 8f, 8f, fill);
        fill.setColor(accent);
        c.drawRoundRect(new RectF(70, 26, 102, 58), 8f, 8f, fill);
        c.drawRoundRect(new RectF(26, 70, 58, 102), 8f, 8f, fill);
    }

    private static void drawViewList(Canvas c, Paint fill, Paint stroke, int accent, int primary) {
        fill.setColor(accent);
        c.drawCircle(32, 38, 6f, fill);
        c.drawCircle(32, 64, 6f, fill);
        c.drawCircle(32, 90, 6f, fill);
        stroke.setColor(primary);
        c.drawLine(48, 38, 100, 38, stroke);
        c.drawLine(48, 64, 100, 64, stroke);
        c.drawLine(48, 90, 100, 90, stroke);
    }

    private static void drawMove(Canvas c, Paint stroke, int accent, int primary) {
        stroke.setColor(primary);
        c.drawRoundRect(new RectF(26, 36, 78, 92), 10f, 10f, stroke);
        stroke.setColor(accent);
        c.drawLine(64, 64, 102, 64, stroke);
        c.drawLine(88, 50, 102, 64, stroke);
        c.drawLine(88, 78, 102, 64, stroke);
    }

    private static void drawCopy(Canvas c, Paint stroke, int accent, int primary) {
        stroke.setColor(accent);
        c.drawRoundRect(new RectF(28, 28, 76, 78), 8f, 8f, stroke);
        stroke.setColor(primary);
        c.drawRoundRect(new RectF(48, 48, 98, 98), 8f, 8f, stroke);
    }

    private static void drawDelete(Canvas c, Paint stroke, int accent, int primary) {
        stroke.setColor(accent);
        c.drawLine(32, 40, 96, 40, stroke);
        c.drawLine(52, 30, 76, 30, stroke);
        stroke.setColor(primary);
        c.drawRoundRect(new RectF(38, 40, 90, 98), 8f, 8f, stroke);
        c.drawLine(54, 54, 54, 84, stroke);
        c.drawLine(74, 54, 74, 84, stroke);
    }

    private static void drawRename(Canvas c, Paint stroke, int accent, int primary) {
        stroke.setColor(primary);
        c.drawLine(34, 94, 84, 44, stroke);
        stroke.setColor(accent);
        c.drawLine(72, 34, 94, 56, stroke);
        c.drawLine(30, 98, 98, 98, stroke);
    }

    private static void drawShare(Canvas c, Paint fill, Paint stroke, int accent, int primary) {
        stroke.setColor(primary);
        c.drawLine(40, 64, 86, 36, stroke);
        c.drawLine(40, 64, 86, 92, stroke);
        fill.setColor(accent);
        c.drawCircle(38, 64, 10f, fill);
        fill.setColor(primary);
        c.drawCircle(88, 36, 10f, fill);
        c.drawCircle(88, 92, 10f, fill);
    }
}
