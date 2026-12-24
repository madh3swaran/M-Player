package com.mady.mplayer;

import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.Window;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public final class ThemeManager {

    public interface OnChoiceSelected {
        void onSelected(int index);
    }

    public enum ThemeId {
        CLASSIC("classic", "Classic",
                0xFF0F1117, 0xFF171A23, 0xFF212533, 0xFF4F8BFF, 0xFF7CB2FF,
                0xFFF3F6FC, 0xFF94A3B8, 0xD90F1117, false, 20f),

        CARTOON_ANIME("cartoon_anime", "Cartoon / Anime",
                0xFF1C1E24, 0xFF252830, 0xFF323642, 0xFF60A5FA, 0xFF93C5FD,
                0xFFF8FAFC, 0xFF94A3B8, 0xD91C1E24, true, 24f),

        CHRISTMAS("christmas", "Christmas",
                0xFF0E1F15, 0xFF162E20, 0xFF1F3D2B, 0xFFEF4444, 0xFFFBBF24,
                0xFFFFF8F0, 0xFFA7F3D0, 0xD90E1F15, true, 22f),

        CUSTOM("custom", "Custom Theme",
                0xFF12151E, 0xFF1A1E2B, 0xFF242938, 0xFF38BDF8, 0xFFA78BFA,
                0xFFF8FAFC, 0xFF94A3B8, 0xD912151E, true, 22f);

        public final String key;
        public final String displayName;
        public final int bgPrimary;
        public final int bgToolbar;
        public final int bgCard;
        public final int accentPrimary;
        public final int accentSecondary;
        public final int textPrimary;
        public final int textSecondary;
        public final int playerHudBg;
        public final boolean outlinedStyle;
        public final float cornerDp;

        ThemeId(String key, String displayName, int bgPrimary, int bgToolbar, int bgCard,
                int accentPrimary, int accentSecondary, int textPrimary, int textSecondary,
                int playerHudBg, boolean outlinedStyle, float cornerDp) {
            this.key = key;
            this.displayName = displayName;
            this.bgPrimary = bgPrimary;
            this.bgToolbar = bgToolbar;
            this.bgCard = bgCard;
            this.accentPrimary = accentPrimary;
            this.accentSecondary = accentSecondary;
            this.textPrimary = textPrimary;
            this.textSecondary = textSecondary;
            this.playerHudBg = playerHudBg;
            this.outlinedStyle = outlinedStyle;
            this.cornerDp = cornerDp;
        }

        public static ThemeId fromKey(String key) {
            if (key == null) return CLASSIC;
            for (ThemeId t : values()) {
                if (t.key.equals(key)) return t;
            }
            return CLASSIC;
        }
    }

    public static final class ThemeSpec {
        public final ThemeId id;
        public final String name;
        public final int bgPrimary;
        public final int bgToolbar;
        public final int bgCard;
        public final int accentPrimary;
        public final int accentSecondary;
        public final int textPrimary;
        public final int textSecondary;
        public final int playerHudBg;
        public final boolean outlinedStyle;
        public final float cornerDp;

        ThemeSpec(ThemeId id, String name, int bgPrimary, int bgToolbar, int bgCard,
                  int accentPrimary, int accentSecondary, int textPrimary, int textSecondary,
                  int playerHudBg, boolean outlinedStyle, float cornerDp) {
            this.id = id;
            this.name = name;
            this.bgPrimary = bgPrimary;
            this.bgToolbar = bgToolbar;
            this.bgCard = bgCard;
            this.accentPrimary = accentPrimary;
            this.accentSecondary = accentSecondary;
            this.textPrimary = textPrimary;
            this.textSecondary = textSecondary;
            this.playerHudBg = playerHudBg;
            this.outlinedStyle = outlinedStyle;
            this.cornerDp = cornerDp;
        }
    }

    private static final String PREFS = "mplayer_prefs";
    private static final String KEY_THEME = "selected_theme";
    private static final String KEY_CUSTOM_NAME = "custom_theme_name";
    private static final String KEY_CUSTOM_BG = "custom_theme_bg";
    private static final String KEY_CUSTOM_ACCENT = "custom_theme_accent";
    private static final String KEY_CUSTOM_CORNER = "custom_theme_corner";
    private static final String KEY_CUSTOM_OUTLINE = "custom_theme_outline";
    private static final String KEY_CUSTOM_CREATED = "custom_theme_created";
    private static final String KEY_SEEN_VERSION = "last_seen_version_code";

    private ThemeManager() {}

    public static ThemeId getCurrentTheme(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return ThemeId.fromKey(sp.getString(KEY_THEME, ThemeId.CLASSIC.key));
    }

    public static ThemeSpec getSpec(Context ctx) {
        ThemeId id = getCurrentTheme(ctx);
        if (id != ThemeId.CUSTOM) {
            return new ThemeSpec(id, id.displayName, id.bgPrimary, id.bgToolbar, id.bgCard,
                    id.accentPrimary, id.accentSecondary, id.textPrimary, id.textSecondary,
                    id.playerHudBg, id.outlinedStyle, id.cornerDp);
        }
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String name = sp.getString(KEY_CUSTOM_NAME, "My Custom Theme");
        int bg = sp.getInt(KEY_CUSTOM_BG, 0xFF12151E);
        int accent = sp.getInt(KEY_CUSTOM_ACCENT, 0xFF38BDF8);
        float corner = sp.getFloat(KEY_CUSTOM_CORNER, 22f);
        boolean outlined = sp.getBoolean(KEY_CUSTOM_OUTLINE, true);
        boolean light = isLightColor(bg);
        int toolbar = shiftColor(bg, light ? -10 : 12);
        int card = shiftColor(bg, light ? -18 : 22);
        int textP = light ? 0xFF0F172A : 0xFFF8FAFC;
        int textS = light ? 0xFF475569 : 0xFF94A3B8;
        int hudBg = (bg & 0x00FFFFFF) | 0xD9000000;
        return new ThemeSpec(ThemeId.CUSTOM, name, bg, toolbar, card, accent, accent,
                textP, textS, hudBg, outlined, corner);
    }

    private static boolean isLightColor(int color) {
        double lum = (0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)) / 255.0;
        return lum > 0.6;
    }

    private static int shiftColor(int color, int delta) {
        int r = Math.max(0, Math.min(255, Color.red(color) + delta));
        int g = Math.max(0, Math.min(255, Color.green(color) + delta));
        int b = Math.max(0, Math.min(255, Color.blue(color) + delta));
        return Color.rgb(r, g, b);
    }

    public static void setTheme(Context ctx, ThemeId theme) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_THEME, theme.key)
                .apply();
    }

    public static void saveCustomTheme(Context ctx, String name, int bg, int accent, float cornerDp, boolean outlined) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_CUSTOM_NAME, name != null && !name.trim().isEmpty() ? name.trim() : "My Theme")
                .putInt(KEY_CUSTOM_BG, bg)
                .putInt(KEY_CUSTOM_ACCENT, accent)
                .putFloat(KEY_CUSTOM_CORNER, cornerDp)
                .putBoolean(KEY_CUSTOM_OUTLINE, outlined)
                .putBoolean(KEY_CUSTOM_CREATED, true)
                .putString(KEY_THEME, ThemeId.CUSTOM.key)
                .apply();
    }

    public static boolean hasCustomTheme(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_CUSTOM_CREATED, false);
    }

    public static void deleteCustomTheme(Context ctx) {
        android.content.SharedPreferences prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        android.content.SharedPreferences.Editor ed = prefs.edit()
                .remove(KEY_CUSTOM_NAME)
                .remove(KEY_CUSTOM_BG)
                .remove(KEY_CUSTOM_ACCENT)
                .remove(KEY_CUSTOM_CORNER)
                .remove(KEY_CUSTOM_OUTLINE)
                .putBoolean(KEY_CUSTOM_CREATED, false);
        if (ThemeId.CUSTOM.key.equals(prefs.getString(KEY_THEME, ThemeId.CLASSIC.key))) {
            ed.putString(KEY_THEME, ThemeId.CLASSIC.key);
        }
        ed.apply();
    }

    public static boolean isGridMode(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("view_grid_mode", false);
    }

    public static void setGridMode(Context ctx, boolean grid) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("view_grid_mode", grid).apply();
    }

    public static int getFolderSize(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("folder_size_mode", 1); // 0=Small,1=Med,2=Large
    }

    public static void setFolderSize(Context ctx, int size) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("folder_size_mode", size).apply();
    }

    // Hardware Acceleration: 0=Auto, 1=Full HW, 2=MediaCodec, 3=Software Only
    public static int getHwAccelMode(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("hw_accel_mode", 0);
    }

    public static void setHwAccelMode(Context ctx, int mode) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("hw_accel_mode", mode).apply();
    }

    public static boolean getCodecDeinterlace(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("codec_deinterlace", false);
    }

    public static void setCodecDeinterlace(Context ctx, boolean val) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("codec_deinterlace", val).apply();
    }

    public static boolean getCodecFrameSkip(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("codec_frame_skip", false);
    }

    public static void setCodecFrameSkip(Context ctx, boolean val) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("codec_frame_skip", val).apply();
    }

    public static String getSubtitleEncoding(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("sub_encoding", "UTF-8");
    }

    public static void setSubtitleEncoding(Context ctx, String enc) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("sub_encoding", enc).apply();
    }

    public static String getAudioOutputMode(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("audio_output_mode", "opensles");
    }

    public static void setAudioOutputMode(Context ctx, String mode) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("audio_output_mode", mode).apply();
    }

    public static boolean getAudioPassthrough(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("audio_passthrough", false);
    }

    public static void setAudioPassthrough(Context ctx, boolean val) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("audio_passthrough", val).apply();
    }

    public static int getAudioVolumeBoost(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("audio_volume_boost", 100);
    }

    public static void setAudioVolumeBoost(Context ctx, int pct) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("audio_volume_boost", pct).apply();
    }

    public static String getAudioLangPref(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("audio_lang_pref", "auto");
    }

    public static void setAudioLangPref(Context ctx, String lang) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("audio_lang_pref", lang).apply();
    }

    public static int getAudioEqPreset(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("audio_eq_preset", 0);
    }

    public static void setAudioEqPreset(Context ctx, int preset) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("audio_eq_preset", preset).apply();
    }

    public static long getDefaultAudioDelayMs(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong("audio_default_delay", 0L);
    }

    public static void setDefaultAudioDelayMs(Context ctx, long ms) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong("audio_default_delay", ms).apply();
    }

    // Video Settings
    public static int getDefaultAspectIdx(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("video_default_aspect", 0);
    }

    public static void setDefaultAspectIdx(Context ctx, int idx) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("video_default_aspect", idx).apply();
    }

    public static int getDefaultSpeedIdx(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("video_default_speed", 1);
    }

    public static void setDefaultSpeedIdx(Context ctx, int idx) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("video_default_speed", idx).apply();
    }

    public static int getDefaultEnhanceIdx(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("video_default_enhance", 0);
    }

    public static void setDefaultEnhanceIdx(Context ctx, int idx) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("video_default_enhance", idx).apply();
    }

    public static int getOrientationMode(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("video_orient_mode", 0);
    }

    public static void setOrientationMode(Context ctx, int mode) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("video_orient_mode", mode).apply();
    }

    public static boolean getResumePlayback(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("video_resume_pos", true);
    }

    public static void setResumePlayback(Context ctx, boolean val) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("video_resume_pos", val).apply();
    }

    public static void saveVideoPosition(Context ctx, String uri, long posMs) {
        if (uri == null || posMs < 2000) return;
        ctx.getSharedPreferences("mplayer_positions", Context.MODE_PRIVATE)
                .edit().putLong("pos_" + uri.hashCode(), posMs).apply();
    }

    public static long getSavedVideoPosition(Context ctx, String uri) {
        if (uri == null) return 0;
        return ctx.getSharedPreferences("mplayer_positions", Context.MODE_PRIVATE)
                .getLong("pos_" + uri.hashCode(), 0L);
    }

    public static int getSeekStepMs(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("video_seek_step_ms", 10000);
    }

    public static void setSeekStepMs(Context ctx, int ms) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("video_seek_step_ms", ms).apply();
    }

    public static boolean getBgAudioPlay(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("video_bg_audio", false);
    }

    public static void setBgAudioPlay(Context ctx, boolean val) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("video_bg_audio", val).apply();
    }

    public static int getAppVersionCode(Context ctx) {
        try {
            PackageInfo pi = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
            return pi.versionCode;
        } catch (Throwable t) {
            return 11;
        }
    }

    public static String getBuildLabel(Context ctx) {
        try {
            PackageInfo pi = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
            if (pi.versionName != null && !pi.versionName.isEmpty()) return pi.versionName;
        } catch (Throwable ignored) {}
        return "Build 1";
    }

    public static boolean shouldShowIntro(Context ctx) {
        int current = getAppVersionCode(ctx);
        int seen = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getInt(KEY_SEEN_VERSION, 0);
        return seen < current;
    }

    public static void markIntroSeen(Context ctx) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY_SEEN_VERSION, getAppVersionCode(ctx))
                .apply();
    }

    public static GradientDrawable makeCardDrawable(Context ctx, ThemeSpec spec) {
        float density = ctx.getResources().getDisplayMetrics().density;
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(spec.bgCard);
        gd.setCornerRadius(spec.cornerDp * density);
        if (spec.outlinedStyle) {
            gd.setStroke(Math.max(1, Math.round(0.9f * density)), (spec.accentPrimary & 0x00FFFFFF) | 0x38000000);
        } else {
            gd.setStroke(Math.max(1, Math.round(0.65f * density)), 0x14FFFFFF);
        }
        return gd;
    }

    public static GradientDrawable makeCardDrawable(Context ctx, ThemeId theme) {
        return makeCardDrawable(ctx, getSpec(ctx));
    }

    public static GradientDrawable makePillDrawable(Context ctx, int fillColor, int strokeColor, float radiusDp) {
        float density = ctx.getResources().getDisplayMetrics().density;
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fillColor);
        gd.setCornerRadius(radiusDp * density);
        if (strokeColor != Color.TRANSPARENT) {
            gd.setStroke((int) (1.5f * density), strokeColor);
        }
        return gd;
    }

    public static void showThemePickerDialog(Context ctx, Runnable onThemeChanged) {
        ThemeSpec current = getSpec(ctx);
        boolean showCustom = hasCustomTheme(ctx);
        float d = ctx.getResources().getDisplayMetrics().density;

        Dialog dialog = new Dialog(ctx);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout container = new LinearLayout(ctx);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20 * d);
        container.setPadding(pad, pad, pad, pad);
        container.setBackground(makePillDrawable(ctx, current.bgToolbar,
                (current.accentPrimary & 0x00FFFFFF) | 0x80000000, 28f));

        TextView title = new TextView(ctx);
        title.setText("Themes");
        title.setTextColor(current.textPrimary);
        title.setTextSize(19f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setPadding((int) (4 * d), 0, (int) (4 * d), (int) (14 * d));
        container.addView(title);

        for (ThemeId t : ThemeId.values()) {
            if (t == ThemeId.CUSTOM && !showCustom) continue;
            boolean selected = (t == current.id);
            int rowBg = t == ThemeId.CUSTOM && selected ? current.bgCard : t.bgCard;
            int rowAccent = t == ThemeId.CUSTOM ? getSpecForCustomAccent(ctx) : t.accentPrimary;
            int rowSec = t == ThemeId.CUSTOM ? rowAccent : t.accentSecondary;
            String rowName = t == ThemeId.CUSTOM
                    ? ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_CUSTOM_NAME, "Custom Theme")
                    : t.displayName;

            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            int rPad = (int) (14 * d);
            row.setPadding(rPad, rPad, rPad, rPad);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rowLp.bottomMargin = (int) (10 * d);
            row.setLayoutParams(rowLp);
            row.setBackground(makePillDrawable(ctx, rowBg, selected ? rowAccent : 0x1AFFFFFF, 18f));

            LinearLayout swatch = new LinearLayout(ctx);
            swatch.setOrientation(LinearLayout.HORIZONTAL);
            swatch.setGravity(Gravity.CENTER_VERTICAL);
            for (int col : new int[]{rowAccent, rowSec}) {
                TextView dot = new TextView(ctx);
                LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams((int) (15 * d), (int) (15 * d));
                dotLp.rightMargin = (int) (5 * d);
                dot.setLayoutParams(dotLp);
                dot.setBackground(makePillDrawable(ctx, col, Color.WHITE, 7.5f));
                swatch.addView(dot);
            }
            row.addView(swatch);

            TextView name = new TextView(ctx);
            LinearLayout.LayoutParams nameLp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            nameLp.leftMargin = (int) (10 * d);
            name.setLayoutParams(nameLp);
            name.setText(rowName);
            name.setTextColor(t.textPrimary);
            name.setTextSize(15f);
            name.setTypeface(null, selected ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
            row.addView(name);

            if (t == ThemeId.CUSTOM) {
                TextView editBtn = new TextView(ctx);
                editBtn.setText("EDIT");
                editBtn.setTextColor(rowAccent);
                editBtn.setTextSize(10.5f);
                editBtn.setTypeface(null, android.graphics.Typeface.BOLD);
                editBtn.setPadding((int) (10 * d), (int) (4 * d), (int) (10 * d), (int) (4 * d));
                editBtn.setBackground(makePillDrawable(ctx, Color.TRANSPARENT, rowAccent, 12f));
                LinearLayout.LayoutParams eLp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                eLp.rightMargin = (int) (6 * d);
                editBtn.setLayoutParams(eLp);
                editBtn.setOnClickListener(v -> {
                    dialog.dismiss();
                    showCreateThemeDialog(ctx, onThemeChanged, true);
                });
                AnimUtils.attachTouchBounce(editBtn);
                row.addView(editBtn);

                TextView delBtn = new TextView(ctx);
                delBtn.setText("DEL");
                delBtn.setTextColor(0xFFFF5252);
                delBtn.setTextSize(10.5f);
                delBtn.setTypeface(null, android.graphics.Typeface.BOLD);
                delBtn.setPadding((int) (9 * d), (int) (4 * d), (int) (9 * d), (int) (4 * d));
                delBtn.setBackground(makePillDrawable(ctx, Color.TRANSPARENT, 0xFFFF5252, 12f));
                LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                dLp.rightMargin = (int) (6 * d);
                delBtn.setLayoutParams(dLp);
                delBtn.setOnClickListener(v -> {
                    deleteCustomTheme(ctx);
                    dialog.dismiss();
                    if (onThemeChanged != null) onThemeChanged.run();
                    showThemePickerDialog(ctx, onThemeChanged);
                });
                AnimUtils.attachTouchBounce(delBtn);
                row.addView(delBtn);
            }

            if (selected) {
                TextView badge = new TextView(ctx);
                badge.setText("ACTIVE");
                badge.setTextColor(Color.WHITE);
                badge.setTextSize(10f);
                badge.setTypeface(null, android.graphics.Typeface.BOLD);
                badge.setPadding((int) (10 * d), (int) (4 * d), (int) (10 * d), (int) (4 * d));
                badge.setBackground(makePillDrawable(ctx, rowAccent, Color.TRANSPARENT, 12f));
                row.addView(badge);
            }

            row.setOnClickListener(v -> {
                setTheme(ctx, t);
                dialog.dismiss();
                if (onThemeChanged != null) onThemeChanged.run();
            });
            AnimUtils.attachTouchBounce(row);
            container.addView(row);
        }

        // "+ Create Custom Theme" option inside Themes popup
        TextView createBtn = new TextView(ctx);
        createBtn.setText("+ Create Custom Theme");
        createBtn.setTextColor(Color.WHITE);
        createBtn.setTextSize(14f);
        createBtn.setTypeface(null, android.graphics.Typeface.BOLD);
        createBtn.setGravity(Gravity.CENTER);
        createBtn.setPadding((int) (14 * d), (int) (12 * d), (int) (14 * d), (int) (12 * d));
        createBtn.setBackground(makePillDrawable(ctx, current.accentPrimary, Color.TRANSPARENT, 18f));
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cLp.topMargin = (int) (4 * d);
        createBtn.setLayoutParams(cLp);
        createBtn.setOnClickListener(v -> {
            dialog.dismiss();
            showCreateThemeDialog(ctx, onThemeChanged, false);
        });
        AnimUtils.attachTouchBounce(createBtn);
        container.addView(createBtn);

        TextView close = new TextView(ctx);
        close.setText("CLOSE");
        close.setTextColor(current.accentPrimary);
        close.setTextSize(13f);
        close.setTypeface(null, android.graphics.Typeface.BOLD);
        close.setGravity(Gravity.END);
        close.setPadding((int) (8 * d), (int) (12 * d), (int) (8 * d), (int) (2 * d));
        close.setOnClickListener(v -> dialog.dismiss());
        container.addView(close);

        dialog.setContentView(container);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int width = (int) (ctx.getResources().getDisplayMetrics().widthPixels * 0.88f);
            dialog.getWindow().setLayout(width, LinearLayout.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }

    private static int getSpecForCustomAccent(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getInt(KEY_CUSTOM_ACCENT, 0xFF38BDF8);
    }

    private static void showCreateThemeDialog(Context ctx, Runnable onThemeChanged, boolean isEdit) {
        ThemeSpec current = getSpec(ctx);
        float d = ctx.getResources().getDisplayMetrics().density;

        final int[] bgChoices = {0xFF0F1117, 0xFF1C1E24, 0xFF0B1F2E, 0xFF0E1F15, 0xFF1E132B, 0xFF211A14, 0xFFF1F5F9, 0xFFFAF8F5};
        final int[] accentChoices = {0xFF4F8BFF, 0xFF60A5FA, 0xFF10B981, 0xFFF59E0B, 0xFFEF4444, 0xFF8B5CF6, 0xFF90A4AE, 0xFFEC4899};
        final float[] cornerChoices = {10f, 18f, 26f};
        final String[] cornerLabels = {"Sharp", "Rounded", "Pill"};

        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        final int[] chosenBg = {isEdit ? sp.getInt(KEY_CUSTOM_BG, bgChoices[0]) : bgChoices[0]};
        final int[] chosenAccent = {isEdit ? sp.getInt(KEY_CUSTOM_ACCENT, accentChoices[0]) : accentChoices[0]};
        final float[] chosenCorner = {isEdit ? sp.getFloat(KEY_CUSTOM_CORNER, cornerChoices[1]) : cornerChoices[1]};
        final boolean[] chosenOutline = {isEdit ? sp.getBoolean(KEY_CUSTOM_OUTLINE, true) : true};

        Dialog dialog = new Dialog(ctx);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout container = new LinearLayout(ctx);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20 * d);
        container.setPadding(pad, pad, pad, pad);
        container.setBackground(makePillDrawable(ctx, current.bgToolbar,
                (current.accentPrimary & 0x00FFFFFF) | 0x80000000, 28f));

        TextView title = new TextView(ctx);
        title.setText(isEdit ? "Edit Custom Theme" : "Create Custom Theme");
        title.setTextColor(current.textPrimary);
        title.setTextSize(18f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        container.addView(title);

        EditText etName = new EditText(ctx);
        etName.setHint("Theme Name (e.g. Studio Blue)");
        if (isEdit) {
            etName.setText(sp.getString(KEY_CUSTOM_NAME, "My Custom Theme"));
        }
        etName.setTextColor(current.textPrimary);
        etName.setHintTextColor(current.textSecondary);
        etName.setTextSize(14f);
        etName.setPadding((int) (12 * d), (int) (10 * d), (int) (12 * d), (int) (10 * d));
        etName.setBackground(makePillDrawable(ctx, current.bgCard, 0x33FFFFFF, 14f));
        LinearLayout.LayoutParams etLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        etLp.topMargin = (int) (12 * d);
        etName.setLayoutParams(etLp);
        container.addView(etName);

        TextView bgLbl = new TextView(ctx);
        bgLbl.setText("Background Shade");
        bgLbl.setTextColor(current.textSecondary);
        bgLbl.setTextSize(12.5f);
        bgLbl.setPadding(0, (int) (12 * d), 0, (int) (6 * d));
        container.addView(bgLbl);

        android.widget.HorizontalScrollView bgScroll = new android.widget.HorizontalScrollView(ctx);
        bgScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout bgRow = new LinearLayout(ctx);
        bgRow.setOrientation(LinearLayout.HORIZONTAL);
        TextView[] bgDots = new TextView[bgChoices.length];
        for (int i = 0; i < bgChoices.length; i++) {
            final int idx = i;
            TextView dot = new TextView(ctx);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams((int) (34 * d), (int) (34 * d));
            dlp.rightMargin = (int) (8 * d);
            dot.setLayoutParams(dlp);
            dot.setBackground(makePillDrawable(ctx, bgChoices[i], idx == 0 ? Color.WHITE : 0x55FFFFFF, 17f));
            dot.setOnClickListener(v -> {
                chosenBg[0] = bgChoices[idx];
                for (int j = 0; j < bgDots.length; j++) {
                    bgDots[j].setBackground(makePillDrawable(ctx, bgChoices[j], j == idx ? Color.WHITE : 0x55FFFFFF, 17f));
                }
            });
            AnimUtils.attachTouchBounce(dot);
            bgDots[i] = dot;
            bgRow.addView(dot);
        }
        bgScroll.addView(bgRow);
        container.addView(bgScroll);

        TextView acLbl = new TextView(ctx);
        acLbl.setText("Accent Color");
        acLbl.setTextColor(current.textSecondary);
        acLbl.setTextSize(12.5f);
        acLbl.setPadding(0, (int) (12 * d), 0, (int) (6 * d));
        container.addView(acLbl);

        android.widget.HorizontalScrollView acScroll = new android.widget.HorizontalScrollView(ctx);
        acScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout acRow = new LinearLayout(ctx);
        acRow.setOrientation(LinearLayout.HORIZONTAL);
        TextView[] acDots = new TextView[accentChoices.length];
        for (int i = 0; i < accentChoices.length; i++) {
            final int idx = i;
            TextView dot = new TextView(ctx);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams((int) (34 * d), (int) (34 * d));
            dlp.rightMargin = (int) (8 * d);
            dot.setLayoutParams(dlp);
            dot.setBackground(makePillDrawable(ctx, accentChoices[i], idx == 0 ? Color.WHITE : Color.TRANSPARENT, 17f));
            dot.setOnClickListener(v -> {
                chosenAccent[0] = accentChoices[idx];
                for (int j = 0; j < acDots.length; j++) {
                    acDots[j].setBackground(makePillDrawable(ctx, accentChoices[j], j == idx ? Color.WHITE : Color.TRANSPARENT, 17f));
                }
            });
            AnimUtils.attachTouchBounce(dot);
            acDots[i] = dot;
            acRow.addView(dot);
        }
        acScroll.addView(acRow);
        container.addView(acScroll);

        TextView cornerLbl = new TextView(ctx);
        cornerLbl.setText("Corner & Border Style");
        cornerLbl.setTextColor(current.textSecondary);
        cornerLbl.setTextSize(12.5f);
        cornerLbl.setPadding(0, (int) (12 * d), 0, (int) (6 * d));
        container.addView(cornerLbl);

        LinearLayout styleRow = new LinearLayout(ctx);
        styleRow.setOrientation(LinearLayout.HORIZONTAL);
        TextView[] cornerPills = new TextView[cornerChoices.length];
        for (int i = 0; i < cornerChoices.length; i++) {
            final int idx = i;
            TextView pill = new TextView(ctx);
            pill.setText(cornerLabels[i]);
            pill.setTextColor(current.textPrimary);
            pill.setTextSize(12f);
            pill.setTypeface(null, android.graphics.Typeface.BOLD);
            pill.setPadding((int) (12 * d), (int) (7 * d), (int) (12 * d), (int) (7 * d));
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            plp.rightMargin = (int) (8 * d);
            pill.setLayoutParams(plp);
            pill.setBackground(makePillDrawable(ctx, current.bgCard, idx == 1 ? current.accentPrimary : 0x22FFFFFF, 14f));
            pill.setOnClickListener(v -> {
                chosenCorner[0] = cornerChoices[idx];
                for (int j = 0; j < cornerPills.length; j++) {
                    cornerPills[j].setBackground(makePillDrawable(ctx, current.bgCard, j == idx ? current.accentPrimary : 0x22FFFFFF, 14f));
                }
            });
            AnimUtils.attachTouchBounce(pill);
            cornerPills[i] = pill;
            styleRow.addView(pill);
        }

        TextView outlinePill = new TextView(ctx);
        outlinePill.setText("Outlined");
        outlinePill.setTextColor(current.textPrimary);
        outlinePill.setTextSize(12f);
        outlinePill.setTypeface(null, android.graphics.Typeface.BOLD);
        outlinePill.setPadding((int) (12 * d), (int) (7 * d), (int) (12 * d), (int) (7 * d));
        outlinePill.setBackground(makePillDrawable(ctx, current.bgCard, current.accentPrimary, 14f));
        outlinePill.setOnClickListener(v -> {
            chosenOutline[0] = !chosenOutline[0];
            outlinePill.setText(chosenOutline[0] ? "Outlined" : "Filled");
            outlinePill.setBackground(makePillDrawable(ctx, current.bgCard,
                    chosenOutline[0] ? current.accentPrimary : 0x22FFFFFF, 14f));
        });
        AnimUtils.attachTouchBounce(outlinePill);
        styleRow.addView(outlinePill);
        container.addView(styleRow);

        TextView saveBtn = new TextView(ctx);
        saveBtn.setText("SAVE & APPLY");
        saveBtn.setTextColor(Color.WHITE);
        saveBtn.setTextSize(14f);
        saveBtn.setTypeface(null, android.graphics.Typeface.BOLD);
        saveBtn.setGravity(Gravity.CENTER);
        saveBtn.setPadding((int) (14 * d), (int) (12 * d), (int) (14 * d), (int) (12 * d));
        saveBtn.setBackground(makePillDrawable(ctx, current.accentPrimary, Color.TRANSPARENT, 18f));
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sLp.topMargin = (int) (16 * d);
        saveBtn.setLayoutParams(sLp);
        saveBtn.setOnClickListener(v -> {
            saveCustomTheme(ctx, etName.getText().toString(), chosenBg[0], chosenAccent[0], chosenCorner[0], chosenOutline[0]);
            dialog.dismiss();
            if (onThemeChanged != null) onThemeChanged.run();
        });
        AnimUtils.attachTouchBounce(saveBtn);
        container.addView(saveBtn);

        dialog.setContentView(container);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int width = (int) (ctx.getResources().getDisplayMetrics().widthPixels * 0.90f);
            dialog.getWindow().setLayout(width, LinearLayout.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }

    /** Universal Material 3 rounded-corner popup for Player Audio, Subtitles, Speed & Enhance. */
    public static void showRoundedChoiceDialog(Context ctx, String titleText, String[] labels,
                                               int checkedIndex, OnChoiceSelected callback) {
        ThemeSpec current = getSpec(ctx);
        float d = ctx.getResources().getDisplayMetrics().density;

        Dialog dialog = new Dialog(ctx);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout container = new LinearLayout(ctx);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (18 * d);
        container.setPadding(pad, pad, pad, pad);
        container.setBackground(makePillDrawable(ctx, current.bgToolbar,
                (current.accentPrimary & 0x00FFFFFF) | 0x80000000, 28f));

        TextView title = new TextView(ctx);
        title.setText(titleText);
        title.setTextColor(current.textPrimary);
        title.setTextSize(17.5f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setPadding((int) (4 * d), 0, (int) (4 * d), (int) (12 * d));
        container.addView(title);

        ScrollView scroll = new ScrollView(ctx);
        int maxH = Math.round(ctx.getResources().getDisplayMetrics().heightPixels * 0.45f);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                labels.length > 5 ? maxH : LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout list = new LinearLayout(ctx);
        list.setOrientation(LinearLayout.VERTICAL);

        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            boolean selected = (i == checkedIndex);
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            int rPad = (int) (13 * d);
            row.setPadding(rPad, rPad, rPad, rPad);
            LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rLp.bottomMargin = (int) (8 * d);
            row.setLayoutParams(rLp);
            row.setBackground(makePillDrawable(ctx, current.bgCard,
                    selected ? current.accentPrimary : 0x1AFFFFFF, 16f));

            TextView tv = new TextView(ctx);
            tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            tv.setText(labels[i]);
            tv.setTextColor(current.textPrimary);
            tv.setTextSize(14f);
            tv.setTypeface(null, selected ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
            row.addView(tv);

            if (selected) {
                TextView badge = new TextView(ctx);
                badge.setText("ACTIVE");
                badge.setTextColor(Color.WHITE);
                badge.setTextSize(9.5f);
                badge.setTypeface(null, android.graphics.Typeface.BOLD);
                badge.setPadding((int) (8 * d), (int) (3 * d), (int) (8 * d), (int) (3 * d));
                badge.setBackground(makePillDrawable(ctx, current.accentPrimary, Color.TRANSPARENT, 10f));
                row.addView(badge);
            }

            row.setOnClickListener(v -> {
                dialog.dismiss();
                if (callback != null) callback.onSelected(idx);
            });
            AnimUtils.attachTouchBounce(row);
            list.addView(row);
        }

        scroll.addView(list);
        container.addView(scroll);

        TextView close = new TextView(ctx);
        close.setText("CANCEL");
        close.setTextColor(current.accentPrimary);
        close.setTextSize(12.5f);
        close.setTypeface(null, android.graphics.Typeface.BOLD);
        close.setGravity(Gravity.END);
        close.setPadding((int) (8 * d), (int) (10 * d), (int) (8 * d), (int) (2 * d));
        close.setOnClickListener(v -> dialog.dismiss());
        container.addView(close);

        dialog.setContentView(container);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int width = (int) (ctx.getResources().getDisplayMetrics().widthPixels * 0.80f);
            dialog.getWindow().setLayout(width, LinearLayout.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }

    /** Plain-text rounded-corner popup (no separate boxes/containers around lines). */
    public static void showRoundedTextDialog(Context ctx, String titleText, String bodyText) {
        ThemeSpec current = getSpec(ctx);
        float d = ctx.getResources().getDisplayMetrics().density;

        Dialog dialog = new Dialog(ctx);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout container = new LinearLayout(ctx);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20 * d);
        container.setPadding(pad, pad, pad, pad);
        container.setBackground(makePillDrawable(ctx, current.bgToolbar,
                (current.accentPrimary & 0x00FFFFFF) | 0x80000000, 28f));

        TextView title = new TextView(ctx);
        title.setText(titleText);
        title.setTextColor(current.textPrimary);
        title.setTextSize(18f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setPadding(0, 0, 0, (int) (10 * d));
        container.addView(title);

        ScrollView scroll = new ScrollView(ctx);
        int maxH = Math.round(ctx.getResources().getDisplayMetrics().heightPixels * 0.45f);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        scroll.setVerticalScrollBarEnabled(false);

        TextView body = new TextView(ctx);
        body.setText(bodyText);
        body.setTextColor(current.textSecondary);
        body.setTextSize(13.5f);
        body.setLineSpacing(0f, 1.4f);
        scroll.addView(body);
        container.addView(scroll);

        TextView close = new TextView(ctx);
        close.setText("CLOSE");
        close.setTextColor(current.accentPrimary);
        close.setTextSize(13f);
        close.setTypeface(null, android.graphics.Typeface.BOLD);
        close.setGravity(Gravity.END);
        close.setPadding((int) (8 * d), (int) (14 * d), (int) (8 * d), (int) (2 * d));
        close.setOnClickListener(v -> dialog.dismiss());
        container.addView(close);

        dialog.setContentView(container);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int width = (int) (ctx.getResources().getDisplayMetrics().widthPixels * 0.84f);
            dialog.getWindow().setLayout(width, LinearLayout.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }
}
