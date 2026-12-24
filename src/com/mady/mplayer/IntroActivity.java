package com.mady.mplayer;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class IntroActivity extends Activity {

    private LinearLayout rootSheet;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_intro);

        ThemeManager.markIntroSeen(this);
        ThemeManager.ThemeSpec theme = ThemeManager.getSpec(this);

        FrameLayout backdrop = findViewById(R.id.intro_backdrop);
        rootSheet = findViewById(R.id.intro_root);
        ScrollView scroll = findViewById(R.id.intro_scroll);
        ImageView ivLogo = findViewById(R.id.iv_intro_logo);
        TextView tvTitle = findViewById(R.id.tv_intro_title);
        TextView tvTagline = findViewById(R.id.tv_intro_tagline);
        TextView tvFeatures = findViewById(R.id.tv_intro_features);
        TextView tvChangelogHeading = findViewById(R.id.tv_changelog_heading);
        TextView tvChangelog = findViewById(R.id.tv_intro_changelog);
        Button btnContinue = findViewById(R.id.btn_intro_continue);

        // Set scroll height to ~34% of screen height so entire sheet sits cleanly in bottom half
        int screenH = getResources().getDisplayMetrics().heightPixels;
        scroll.getLayoutParams().height = Math.round(screenH * 0.30f);

        float d = getResources().getDisplayMetrics().density;
        GradientDrawable sheetBg = new GradientDrawable();
        sheetBg.setColor(theme.bgToolbar);
        float r = 24f * d;
        sheetBg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        rootSheet.setBackground(sheetBg);

        tvTitle.setTextColor(theme.textPrimary);
        tvTagline.setTextColor(theme.textSecondary);
        tvChangelogHeading.setTextColor(theme.accentPrimary);

        ThemeIconFactory.setThemedIcon(ivLogo, ThemeIconFactory.IconType.LOGO, theme, false);

        tvFeatures.setTextColor(theme.textPrimary);
        tvFeatures.setText(
                "• All-Codec Video Player (MKV, MP4, AV1, HEVC, VP9, FLV)\n"
                + "• Solid Multi-Platform Stream & Download (Settings → Stream Video)\n"
                + "• Automatic GitHub Releases Update Checker & In-App Installer\n"
                + "• Instant Cached Background Video Sync & Expressive M3 Themes"
        );

        tvChangelog.setTextColor(theme.textSecondary);
        tvChangelog.setText(
                "Latest Update\n"
                + "  - Grid / List view switcher + Small, Medium & Large folder sizes\n"
                + "  - Long-press videos for Move, Copy, Delete & full Video Info\n"
                + "  - Long-press folders for Open, Folder Info & Delete\n"
                + "  - Added Codec, Hardware Acceleration & Audio settings in M Player Settings\n"
                + "  - Custom theme Delete option, 3-dot player menu & bottom rotation lock"
        );

        btnContinue.setBackground(ThemeManager.makePillDrawable(
                this, theme.accentPrimary, Color.TRANSPARENT, theme.cornerDp));
        btnContinue.setTextColor(Color.WHITE);
        AnimUtils.attachTouchBounce(btnContinue);

        btnContinue.setOnClickListener(v -> finishIntro());
        backdrop.setOnClickListener(v -> finishIntro());
        rootSheet.setOnClickListener(v -> {}); // consume inside clicks

        // Slide-up entrance animation
        rootSheet.setTranslationY(screenH * 0.5f);
        rootSheet.setAlpha(0.2f);
        rootSheet.animate()
                .translationY(0f)
                .alpha(1f)
                .setDuration(280)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    @Override
    public void onBackPressed() {
        finishIntro();
    }

    private void finishIntro() {
        ThemeManager.markIntroSeen(this);
        rootSheet.animate()
                .translationY(rootSheet.getHeight() > 0 ? rootSheet.getHeight() : 600f)
                .alpha(0f)
                .setDuration(200)
                .withEndAction(() -> {
                    finish();
                    overridePendingTransition(0, 0);
                })
                .start();
    }
}
