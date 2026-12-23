package com.mady.mplayer;

import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.Window;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import org.videolan.libvlc.MediaPlayer;

/** 10-Band Equalizer + Presets using LibVLC MediaPlayer.Equalizer in a Material 3 rounded dialog. */
public final class EqualizerDialog {

    private static final String PREFS = "mplayer_eq_prefs";
    private static final String[] BAND_LABELS = {
            "60Hz", "170Hz", "310Hz", "600Hz", "1kHz", "3kHz", "6kHz", "12kHz", "14kHz", "16kHz"
    };
    private static final String[] PRESET_NAMES = {
            "Flat", "Bass Boost", "Rock", "Pop", "Classical", "Electronic", "Vocal"
    };
    private static final float[][] PRESET_VALUES = {
            {0, 0, 0, 0, 0, 0, 0, 0, 0, 0},
            {7, 6, 4, 1, 0, 0, 1, 2, 3, 3},
            {5, 4, 2, -1, -2, 1, 4, 6, 6, 5},
            {-1, 2, 4, 5, 3, 0, -1, 1, 3, 4},
            {4, 3, 2, 0, -1, 0, 2, 3, 4, 5},
            {6, 5, 2, 0, -2, 2, 4, 5, 6, 6},
            {-2, -1, 1, 4, 6, 6, 4, 2, 0, -1}
    };

    private EqualizerDialog() {}

    public static void applySavedEqualizer(Context ctx, MediaPlayer player) {
        if (player == null) return;
        try {
            SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            if (!sp.getBoolean("eq_enabled", false)) {
                player.setEqualizer(null);
                return;
            }
            MediaPlayer.Equalizer eq = MediaPlayer.Equalizer.create();
            eq.setPreAmp(sp.getFloat("eq_preamp", 0f));
            int bands = Math.min(10, MediaPlayer.Equalizer.getBandCount());
            for (int i = 0; i < bands; i++) {
                eq.setAmp(i, sp.getFloat("eq_band_" + i, 0f));
            }
            player.setEqualizer(eq);
        } catch (Throwable ignored) {}
    }

    public static void show(Context ctx, MediaPlayer player) {
        ThemeManager.ThemeSpec spec = ThemeManager.getSpec(ctx);
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        float d = ctx.getResources().getDisplayMetrics().density;

        final boolean[] enabled = {sp.getBoolean("eq_enabled", true)};
        sp.edit().putBoolean("eq_enabled", enabled[0]).apply();

        Dialog dialog = new Dialog(ctx);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout container = new LinearLayout(ctx);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (18 * d);
        container.setPadding(pad, pad, pad, pad);
        container.setBackground(ThemeManager.makePillDrawable(
                ctx, spec.bgToolbar, (spec.accentPrimary & 0x00FFFFFF) | 0x80000000, 28f));

        // Header + Enable toggle
        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(ctx);
        title.setText("10-Band Equalizer");
        title.setTextColor(spec.textPrimary);
        title.setTextSize(18f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(title);

        TextView toggleBtn = new TextView(ctx);
        toggleBtn.setText(enabled[0] ? "ON" : "OFF");
        toggleBtn.setTextColor(Color.WHITE);
        toggleBtn.setTextSize(11.5f);
        toggleBtn.setTypeface(null, android.graphics.Typeface.BOLD);
        toggleBtn.setPadding((int) (12 * d), (int) (5 * d), (int) (12 * d), (int) (5 * d));
        toggleBtn.setBackground(ThemeManager.makePillDrawable(
                ctx, enabled[0] ? spec.accentPrimary : 0x44FFFFFF, Color.TRANSPARENT, 12f));
        header.addView(toggleBtn);
        container.addView(header);

        // Presets row
        HorizontalScrollView presetScroll = new HorizontalScrollView(ctx);
        presetScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout.LayoutParams psLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        psLp.topMargin = (int) (12 * d);
        psLp.bottomMargin = (int) (10 * d);
        presetScroll.setLayoutParams(psLp);

        LinearLayout presetRow = new LinearLayout(ctx);
        presetRow.setOrientation(LinearLayout.HORIZONTAL);
        SeekBar[] bandBars = new SeekBar[10];
        TextView[] bandValLabels = new TextView[10];

        for (int p = 0; p < PRESET_NAMES.length; p++) {
            final int pIdx = p;
            TextView pill = new TextView(ctx);
            pill.setText(PRESET_NAMES[p]);
            pill.setTextColor(spec.textPrimary);
            pill.setTextSize(12f);
            pill.setTypeface(null, android.graphics.Typeface.BOLD);
            pill.setPadding((int) (12 * d), (int) (6 * d), (int) (12 * d), (int) (6 * d));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = (int) (8 * d);
            pill.setLayoutParams(lp);
            pill.setBackground(ThemeManager.makePillDrawable(ctx, spec.bgCard, 0x33FFFFFF, 14f));
            pill.setOnClickListener(v -> {
                SharedPreferences.Editor ed = sp.edit();
                ed.putBoolean("eq_enabled", true);
                enabled[0] = true;
                toggleBtn.setText("ON");
                toggleBtn.setBackground(ThemeManager.makePillDrawable(ctx, spec.accentPrimary, Color.TRANSPARENT, 12f));
                for (int i = 0; i < 10; i++) {
                    float val = PRESET_VALUES[pIdx][i];
                    ed.putFloat("eq_band_" + i, val);
                    if (bandBars[i] != null) bandBars[i].setProgress(Math.round(val + 12f));
                    if (bandValLabels[i] != null) bandValLabels[i].setText(String.format("%+.0fdB", val));
                }
                ed.apply();
                applySavedEqualizer(ctx, player);
            });
            AnimUtils.attachTouchBounce(pill);
            presetRow.addView(pill);
        }
        presetScroll.addView(presetRow);
        container.addView(presetScroll);

        // 10 Bands Scroll
        ScrollView bandScroll = new ScrollView(ctx);
        int maxH = Math.round(ctx.getResources().getDisplayMetrics().heightPixels * 0.42f);
        bandScroll.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, maxH));
        LinearLayout bandList = new LinearLayout(ctx);
        bandList.setOrientation(LinearLayout.VERTICAL);

        for (int i = 0; i < 10; i++) {
            final int bandIdx = i;
            float savedVal = sp.getFloat("eq_band_" + i, 0f);
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, (int) (4 * d), 0, (int) (4 * d));

            TextView lbl = new TextView(ctx);
            lbl.setText(BAND_LABELS[i]);
            lbl.setTextColor(spec.textSecondary);
            lbl.setTextSize(11.5f);
            lbl.setWidth((int) (48 * d));
            row.addView(lbl);

            SeekBar sb = new SeekBar(ctx);
            sb.setMax(24); // -12dB to +12dB
            sb.setProgress(Math.max(0, Math.min(24, Math.round(savedVal + 12f))));
            sb.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            bandBars[i] = sb;
            row.addView(sb);

            TextView valTv = new TextView(ctx);
            valTv.setText(String.format("%+.0fdB", savedVal));
            valTv.setTextColor(spec.accentPrimary);
            valTv.setTextSize(11.5f);
            valTv.setGravity(Gravity.END);
            valTv.setWidth((int) (46 * d));
            bandValLabels[i] = valTv;
            row.addView(valTv);

            sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    if (fromUser) {
                        float db = progress - 12f;
                        valTv.setText(String.format("%+.0fdB", db));
                        sp.edit().putBoolean("eq_enabled", true).putFloat("eq_band_" + bandIdx, db).apply();
                        enabled[0] = true;
                        toggleBtn.setText("ON");
                        toggleBtn.setBackground(ThemeManager.makePillDrawable(ctx, spec.accentPrimary, Color.TRANSPARENT, 12f));
                        applySavedEqualizer(ctx, player);
                    }
                }
                @Override public void onStartTrackingTouch(SeekBar seekBar) {}
                @Override public void onStopTrackingTouch(SeekBar seekBar) {}
            });
            bandList.addView(row);
        }
        bandScroll.addView(bandList);
        container.addView(bandScroll);

        toggleBtn.setOnClickListener(v -> {
            enabled[0] = !enabled[0];
            sp.edit().putBoolean("eq_enabled", enabled[0]).apply();
            toggleBtn.setText(enabled[0] ? "ON" : "OFF");
            toggleBtn.setBackground(ThemeManager.makePillDrawable(
                    ctx, enabled[0] ? spec.accentPrimary : 0x44FFFFFF, Color.TRANSPARENT, 12f));
            applySavedEqualizer(ctx, player);
        });

        TextView close = new TextView(ctx);
        close.setText("DONE");
        close.setTextColor(spec.accentPrimary);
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
}
