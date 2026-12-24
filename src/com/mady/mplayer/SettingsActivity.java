package com.mady.mplayer;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class SettingsActivity extends Activity {

    private LinearLayout root;
    private LinearLayout toolbar;
    private ImageButton btnBack;
    private TextView tvHeader;

    private LinearLayout cardTheme;
    private ImageView ivTheme;
    private TextView tvThemeTitle;
    private TextView tvThemeValue;
    private TextView tvThemeAction;

    private LinearLayout cardStream;
    private ImageView ivStream;
    private TextView tvStreamTitle;
    private TextView tvStreamSub;
    private TextView tvStreamAction;

    private LinearLayout cardVideo;
    private ImageView ivVideo;
    private TextView tvVideoTitle;
    private TextView tvVideoSub;
    private TextView tvVideoAction;

    private LinearLayout cardHwAccel;
    private ImageView ivHw;
    private TextView tvHwTitle;
    private TextView tvHwSub;
    private TextView tvHwAction;

    private LinearLayout cardCodec;
    private ImageView ivCodec;
    private TextView tvCodecTitle;
    private TextView tvCodecSub;
    private TextView tvCodecAction;

    private LinearLayout cardAudio;
    private ImageView ivAudio;
    private TextView tvAudioTitle;
    private TextView tvAudioSub;
    private TextView tvAudioAction;

    private LinearLayout cardUpdateChecker;
    private ImageView ivUpdate;
    private TextView tvUpdTitle;
    private TextView tvUpdSub;
    private TextView tvUpdAction;

    private LinearLayout cardDevIntro;
    private TextView tvDevLabel;
    private TextView tvDevName;
    private TextView tvDevBio;
    private ImageButton btnGithub;
    private ImageButton btnTelegram;

    private LinearLayout cardLicense;
    private ImageView ivLicense;
    private TextView tvLicTitle;
    private TextView tvLicSub;
    private TextView tvLicAction;

    private LinearLayout cardIntroReplay;
    private ImageView ivIntro;
    private TextView tvIntroTitle;
    private TextView tvIntroSub;
    private TextView tvIntroAction;

    private final String[] hwLabels = {
            "Auto (Recommended)",
            "Full Hardware (Zero-Copy)",
            "MediaCodec",
            "Software Only (All-Codec)"
    };
    private final String[] eqLabels = {"Flat", "Bass Boost", "Cinema", "Vocal Clarity", "Rock"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        bindViews();
        applyTheme();
        setupListeners();
        AnimUtils.attachTouchBounce(
                btnBack, cardTheme, cardStream, cardVideo, cardHwAccel, cardCodec, cardAudio,
                cardUpdateChecker, btnGithub, btnTelegram, cardLicense, cardIntroReplay
        );
        AnimUtils.animateStaggeredEntrance(
                cardTheme, cardStream, cardVideo, cardHwAccel, cardCodec, cardAudio,
                cardUpdateChecker, cardDevIntro, cardLicense, cardIntroReplay
        );
        cardDevIntro.postDelayed(() -> {
            tvDevName.animate().scaleX(1.07f).scaleY(1.07f).setDuration(350)
                    .withEndAction(() -> tvDevName.animate().scaleX(1f).scaleY(1f).setDuration(350).start())
                    .start();
        }, 320);
    }

    private void bindViews() {
        root = findViewById(R.id.settings_root);
        toolbar = findViewById(R.id.settings_toolbar);
        btnBack = findViewById(R.id.btn_set_back);
        tvHeader = findViewById(R.id.tv_set_header);

        cardTheme = findViewById(R.id.card_theme);
        ivTheme = findViewById(R.id.iv_set_theme);
        tvThemeTitle = findViewById(R.id.tv_set_theme_title);
        tvThemeValue = findViewById(R.id.tv_set_theme_value);
        tvThemeAction = findViewById(R.id.tv_set_theme_action);

        cardStream = findViewById(R.id.card_stream);
        ivStream = findViewById(R.id.iv_set_stream);
        tvStreamTitle = findViewById(R.id.tv_set_stream_title);
        tvStreamSub = findViewById(R.id.tv_set_stream_sub);
        tvStreamAction = findViewById(R.id.tv_set_stream_action);

        cardVideo = findViewById(R.id.card_video_settings);
        ivVideo = findViewById(R.id.iv_set_video);
        tvVideoTitle = findViewById(R.id.tv_set_video_title);
        tvVideoSub = findViewById(R.id.tv_set_video_sub);
        tvVideoAction = findViewById(R.id.tv_set_video_action);

        cardHwAccel = findViewById(R.id.card_hw_accel);
        ivHw = findViewById(R.id.iv_set_hw);
        tvHwTitle = findViewById(R.id.tv_set_hw_title);
        tvHwSub = findViewById(R.id.tv_set_hw_sub);
        tvHwAction = findViewById(R.id.tv_set_hw_action);

        cardCodec = findViewById(R.id.card_codec_settings);
        ivCodec = findViewById(R.id.iv_set_codec);
        tvCodecTitle = findViewById(R.id.tv_set_codec_title);
        tvCodecSub = findViewById(R.id.tv_set_codec_sub);
        tvCodecAction = findViewById(R.id.tv_set_codec_action);

        cardAudio = findViewById(R.id.card_audio_settings);
        ivAudio = findViewById(R.id.iv_set_audio);
        tvAudioTitle = findViewById(R.id.tv_set_audio_title);
        tvAudioSub = findViewById(R.id.tv_set_audio_sub);
        tvAudioAction = findViewById(R.id.tv_set_audio_action);

        cardUpdateChecker = findViewById(R.id.card_update_checker);
        ivUpdate = findViewById(R.id.iv_set_update);
        tvUpdTitle = findViewById(R.id.tv_set_upd_title);
        tvUpdSub = findViewById(R.id.tv_set_upd_sub);
        tvUpdAction = findViewById(R.id.tv_set_upd_action);

        cardDevIntro = findViewById(R.id.card_dev_intro);
        tvDevLabel = findViewById(R.id.tv_dev_label);
        tvDevName = findViewById(R.id.tv_dev_name);
        tvDevBio = findViewById(R.id.tv_dev_bio);
        btnGithub = findViewById(R.id.btn_social_github);
        btnTelegram = findViewById(R.id.btn_social_telegram);

        cardLicense = findViewById(R.id.card_license);
        ivLicense = findViewById(R.id.iv_set_license);
        tvLicTitle = findViewById(R.id.tv_set_lic_title);
        tvLicSub = findViewById(R.id.tv_set_lic_sub);
        tvLicAction = findViewById(R.id.tv_set_lic_action);

        cardIntroReplay = findViewById(R.id.card_intro_replay);
        ivIntro = findViewById(R.id.iv_set_intro);
        tvIntroTitle = findViewById(R.id.tv_set_intro_title);
        tvIntroSub = findViewById(R.id.tv_set_intro_sub);
        tvIntroAction = findViewById(R.id.tv_set_intro_action);
    }

    private void applyTheme() {
        ThemeManager.ThemeSpec theme = ThemeManager.getSpec(this);

        root.setBackgroundColor(theme.bgPrimary);
        toolbar.setBackgroundColor(theme.bgToolbar);
        tvHeader.setTextColor(theme.textPrimary);

        cardTheme.setBackground(ThemeManager.makeCardDrawable(this, theme));
        tvThemeTitle.setTextColor(theme.textPrimary);
        tvThemeValue.setTextColor(theme.textSecondary);
        tvThemeValue.setText(theme.name);
        tvThemeAction.setTextColor(theme.accentPrimary);

        cardStream.setBackground(ThemeManager.makeCardDrawable(this, theme));
        tvStreamTitle.setTextColor(theme.textPrimary);
        tvStreamSub.setTextColor(theme.textSecondary);
        tvStreamAction.setTextColor(theme.accentPrimary);

        String[] aspects = {"Fit", "Fill", "16:9", "4:3", "Stretch"};
        String[] speeds = {"0.5x", "1.0x", "1.25x", "1.5x", "2.0x"};
        cardVideo.setBackground(ThemeManager.makeCardDrawable(this, theme));
        tvVideoTitle.setTextColor(theme.textPrimary);
        tvVideoSub.setTextColor(theme.textSecondary);
        tvVideoSub.setText(aspects[Math.min(ThemeManager.getDefaultAspectIdx(this), 4)]
                + " • " + speeds[Math.min(ThemeManager.getDefaultSpeedIdx(this), 4)]
                + " • Seek " + (ThemeManager.getSeekStepMs(this) / 1000) + "s"
                + (ThemeManager.getResumePlayback(this) ? " • Resume" : ""));
        tvVideoAction.setTextColor(theme.accentPrimary);

        int hwIdx = Math.max(0, Math.min(ThemeManager.getHwAccelMode(this), hwLabels.length - 1));
        cardHwAccel.setBackground(ThemeManager.makeCardDrawable(this, theme));
        tvHwTitle.setTextColor(theme.textPrimary);
        tvHwSub.setTextColor(theme.textSecondary);
        tvHwSub.setText(hwLabels[hwIdx]);
        tvHwAction.setTextColor(theme.accentPrimary);

        cardCodec.setBackground(ThemeManager.makeCardDrawable(this, theme));
        tvCodecTitle.setTextColor(theme.textPrimary);
        tvCodecSub.setTextColor(theme.textSecondary);
        tvCodecSub.setText("Deinterlace: " + (ThemeManager.getCodecDeinterlace(this) ? "On" : "Off")
                + " • Skip: " + (ThemeManager.getCodecFrameSkip(this) ? "On" : "Off")
                + " • " + ThemeManager.getSubtitleEncoding(this));
        tvCodecAction.setTextColor(theme.accentPrimary);

        int eqIdx = Math.max(0, Math.min(ThemeManager.getAudioEqPreset(this), eqLabels.length - 1));
        cardAudio.setBackground(ThemeManager.makeCardDrawable(this, theme));
        tvAudioTitle.setTextColor(theme.textPrimary);
        tvAudioSub.setTextColor(theme.textSecondary);
        tvAudioSub.setText(ThemeManager.getAudioOutputMode(this).toUpperCase()
                + " • EQ: " + eqLabels[eqIdx]
                + " • Boost: " + ThemeManager.getAudioVolumeBoost(this) + "%");
        tvAudioAction.setTextColor(theme.accentPrimary);

        cardUpdateChecker.setBackground(ThemeManager.makeCardDrawable(this, theme));
        tvUpdTitle.setTextColor(theme.textPrimary);
        tvUpdSub.setTextColor(theme.textSecondary);
        tvUpdSub.setText("GitHub & Telegram • Installed: " + ThemeManager.getBuildLabel(this));
        tvUpdAction.setTextColor(theme.accentPrimary);

        // Elegant Signature Dev Card Styling
        float d = getResources().getDisplayMetrics().density;
        GradientDrawable devBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{theme.bgToolbar, theme.bgCard, theme.bgToolbar});
        devBg.setCornerRadius(22f * d);
        devBg.setStroke(Math.max(1, Math.round(0.9f * d)), (theme.accentPrimary & 0x00FFFFFF) | 0x55000000);
        cardDevIntro.setBackground(devBg);
        tvDevLabel.setBackground(ThemeManager.makePillDrawable(
                this, (theme.accentPrimary & 0x00FFFFFF) | 0x1E000000,
                (theme.accentPrimary & 0x00FFFFFF) | 0x44000000, 14f));
        tvDevLabel.setTextColor(theme.accentPrimary);
        tvDevName.setTextColor(theme.textPrimary);
        try {
            android.graphics.Typeface sigFont = android.graphics.Typeface.createFromAsset(
                    getAssets(), "fonts/waltograph42.ttf");
            tvDevName.setTypeface(sigFont);
        } catch (Throwable t) {
            tvDevName.setTypeface(android.graphics.Typeface.SERIF, android.graphics.Typeface.BOLD_ITALIC);
        }
        tvDevBio.setTypeface(android.graphics.Typeface.SERIF, android.graphics.Typeface.ITALIC);
        tvDevBio.setTextColor(theme.textSecondary);

        cardLicense.setBackground(ThemeManager.makeCardDrawable(this, theme));
        tvLicTitle.setTextColor(theme.textPrimary);
        tvLicSub.setTextColor(theme.textSecondary);
        tvLicAction.setTextColor(theme.accentPrimary);

        cardIntroReplay.setBackground(ThemeManager.makeCardDrawable(this, theme));
        tvIntroTitle.setTextColor(theme.textPrimary);
        tvIntroSub.setTextColor(theme.textSecondary);
        tvIntroSub.setText(ThemeManager.getBuildLabel(this) + " — View welcome & update notes");
        tvIntroAction.setTextColor(theme.accentPrimary);

        ThemeIconFactory.setThemedIcon(btnBack, ThemeIconFactory.IconType.BACK, theme, false);
        ThemeIconFactory.setThemedIcon(ivTheme, ThemeIconFactory.IconType.THEME, theme, false);
        ThemeIconFactory.setThemedIcon(ivStream, ThemeIconFactory.IconType.LOGO, theme, false);
        ThemeIconFactory.setThemedIcon(ivVideo, ThemeIconFactory.IconType.PLAY, theme, false);
        ThemeIconFactory.setThemedIcon(ivHw, ThemeIconFactory.IconType.ENHANCE, theme, false);
        ThemeIconFactory.setThemedIcon(ivCodec, ThemeIconFactory.IconType.SUBTITLE, theme, false);
        ThemeIconFactory.setThemedIcon(ivAudio, ThemeIconFactory.IconType.AUDIO, theme, false);
        ThemeIconFactory.setThemedIcon(ivUpdate, ThemeIconFactory.IconType.SPEED, theme, false);
        ThemeIconFactory.setThemedIcon(btnGithub, ThemeIconFactory.IconType.GITHUB, theme, false);
        ThemeIconFactory.setThemedIcon(btnTelegram, ThemeIconFactory.IconType.TELEGRAM, theme, false);
        ThemeIconFactory.setThemedIcon(ivLicense, ThemeIconFactory.IconType.INFO, theme, false);
        ThemeIconFactory.setThemedIcon(ivIntro, ThemeIconFactory.IconType.CHANGELOG, theme, false);

        if (getWindow() != null) {
            getWindow().setStatusBarColor(theme.bgToolbar);
            getWindow().setNavigationBarColor(theme.bgPrimary);
        }
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());

        cardTheme.setOnClickListener(v ->
                ThemeManager.showThemePickerDialog(this, this::applyTheme));

        cardStream.setOnClickListener(v -> {
            startActivity(new Intent(this, StreamHubActivity.class));
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });

        cardVideo.setOnClickListener(v -> showVideoSettingsDialog());

        cardHwAccel.setOnClickListener(v ->
                ThemeManager.showRoundedChoiceDialog(this, "Hardware Acceleration", hwLabels,
                        ThemeManager.getHwAccelMode(this), idx -> {
                            ThemeManager.setHwAccelMode(this, idx);
                            applyTheme();
                        }));

        cardCodec.setOnClickListener(v -> showCodecSettingsDialog());
        cardAudio.setOnClickListener(v -> showAudioSettingsDialog());
        cardUpdateChecker.setOnClickListener(v -> UpdateChecker.checkManually(this));

        btnGithub.setOnClickListener(v -> openUrl(UpdateChecker.GITHUB_RELEASES_URL));
        btnTelegram.setOnClickListener(v -> openUrl(UpdateChecker.TELEGRAM_CHANNEL_URL));

        cardLicense.setOnClickListener(v -> {
            startActivity(new Intent(this, LicenseActivity.class));
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });

        cardIntroReplay.setOnClickListener(v -> {
            startActivity(new Intent(this, IntroActivity.class));
            overridePendingTransition(0, 0);
        });
    }

    private void showVideoSettingsDialog() {
        String[] aspects = {"Fit Screen", "Crop / Fill", "16:9", "4:3", "Stretch"};
        String[] speeds = {"0.5x", "1.0x", "1.25x", "1.5x", "2.0x"};
        String[] enhances = {"Off", "Vivid HDR", "Cinema Crisp", "Bright Boost"};
        String[] orients = {"Auto by Video", "Portrait", "Landscape"};

        String[] opts = {
                "Default Aspect Ratio: " + aspects[Math.min(ThemeManager.getDefaultAspectIdx(this), 4)],
                "Default Playback Speed: " + speeds[Math.min(ThemeManager.getDefaultSpeedIdx(this), 4)],
                "Default Video Enhance: " + enhances[Math.min(ThemeManager.getDefaultEnhanceIdx(this), 3)],
                "Orientation Mode: " + orients[Math.min(ThemeManager.getOrientationMode(this), 2)],
                "Resume Playback Position: " + (ThemeManager.getResumePlayback(this) ? "ON" : "OFF"),
                "Seek Step Duration: " + (ThemeManager.getSeekStepMs(this) / 1000) + "s",
                "Background Audio Play: " + (ThemeManager.getBgAudioPlay(this) ? "ON" : "OFF")
        };

        ThemeManager.showRoundedChoiceDialog(this, "Video Settings", opts, 0, idx -> {
            if (idx == 0) {
                ThemeManager.showRoundedChoiceDialog(this, "Default Aspect Ratio", aspects,
                        ThemeManager.getDefaultAspectIdx(this), i -> {
                            ThemeManager.setDefaultAspectIdx(this, i);
                            applyTheme();
                        });
            } else if (idx == 1) {
                ThemeManager.showRoundedChoiceDialog(this, "Default Playback Speed", speeds,
                        ThemeManager.getDefaultSpeedIdx(this), i -> {
                            ThemeManager.setDefaultSpeedIdx(this, i);
                            applyTheme();
                        });
            } else if (idx == 2) {
                ThemeManager.showRoundedChoiceDialog(this, "Default Video Enhance", enhances,
                        ThemeManager.getDefaultEnhanceIdx(this), i -> {
                            ThemeManager.setDefaultEnhanceIdx(this, i);
                            applyTheme();
                        });
            } else if (idx == 3) {
                ThemeManager.showRoundedChoiceDialog(this, "Orientation Mode", orients,
                        ThemeManager.getOrientationMode(this), i -> {
                            ThemeManager.setOrientationMode(this, i);
                            applyTheme();
                        });
            } else if (idx == 4) {
                ThemeManager.setResumePlayback(this, !ThemeManager.getResumePlayback(this));
                applyTheme();
                showVideoSettingsDialog();
            } else if (idx == 5) {
                String[] sLabels = {"5 seconds", "10 seconds", "15 seconds", "30 seconds"};
                int[] sVals = {5000, 10000, 15000, 30000};
                int cur = 1;
                for (int i = 0; i < sVals.length; i++) {
                    if (sVals[i] == ThemeManager.getSeekStepMs(this)) cur = i;
                }
                ThemeManager.showRoundedChoiceDialog(this, "Seek Step Duration", sLabels, cur, i -> {
                    ThemeManager.setSeekStepMs(this, sVals[i]);
                    applyTheme();
                });
            } else {
                ThemeManager.setBgAudioPlay(this, !ThemeManager.getBgAudioPlay(this));
                applyTheme();
                showVideoSettingsDialog();
            }
        });
    }

    private void showCodecSettingsDialog() {
        String[] opts = {
                "Deinterlacing: " + (ThemeManager.getCodecDeinterlace(this) ? "ON" : "OFF"),
                "Frame Skip (4K/High Bitrate): " + (ThemeManager.getCodecFrameSkip(this) ? "ON" : "OFF"),
                "Subtitle Encoding: " + ThemeManager.getSubtitleEncoding(this)
        };
        ThemeManager.showRoundedChoiceDialog(this, "Codec & Subtitle Settings", opts, 0, idx -> {
            if (idx == 0) {
                ThemeManager.setCodecDeinterlace(this, !ThemeManager.getCodecDeinterlace(this));
                applyTheme();
                showCodecSettingsDialog();
            } else if (idx == 1) {
                ThemeManager.setCodecFrameSkip(this, !ThemeManager.getCodecFrameSkip(this));
                applyTheme();
                showCodecSettingsDialog();
            } else {
                String[] encs = {"UTF-8", "Windows-1252", "ISO-8859-1", "UTF-16"};
                int cur = 0;
                for (int i = 0; i < encs.length; i++) {
                    if (encs[i].equals(ThemeManager.getSubtitleEncoding(this))) cur = i;
                }
                ThemeManager.showRoundedChoiceDialog(this, "Subtitle Encoding", encs, cur, eIdx -> {
                    ThemeManager.setSubtitleEncoding(this, encs[eIdx]);
                    applyTheme();
                });
            }
        });
    }

    private void showAudioSettingsDialog() {
        int eqIdx = Math.max(0, Math.min(ThemeManager.getAudioEqPreset(this), eqLabels.length - 1));
        String[] opts = {
                "Audio Output: " + ("audiotrack".equals(ThemeManager.getAudioOutputMode(this)) ? "AudioTrack (Hi-Res)" : "OpenSL ES (Low Latency)"),
                "Equalizer Preset: " + eqLabels[eqIdx],
                "Digital Passthrough (SPDIF): " + (ThemeManager.getAudioPassthrough(this) ? "ON" : "OFF"),
                "Volume Boost: " + ThemeManager.getAudioVolumeBoost(this) + "%",
                "Default Audio Sync: " + ThemeManager.getDefaultAudioDelayMs(this) + " ms",
                "Preferred Audio Language: " + ThemeManager.getAudioLangPref(this).toUpperCase()
        };
        ThemeManager.showRoundedChoiceDialog(this, "Audio Settings", opts, 0, idx -> {
            if (idx == 0) {
                String next = "audiotrack".equals(ThemeManager.getAudioOutputMode(this)) ? "opensles" : "audiotrack";
                ThemeManager.setAudioOutputMode(this, next);
                applyTheme();
                showAudioSettingsDialog();
            } else if (idx == 1) {
                ThemeManager.showRoundedChoiceDialog(this, "Audio Equalizer Preset", eqLabels, eqIdx, pIdx -> {
                    ThemeManager.setAudioEqPreset(this, pIdx);
                    applyTheme();
                });
            } else if (idx == 2) {
                ThemeManager.setAudioPassthrough(this, !ThemeManager.getAudioPassthrough(this));
                applyTheme();
                showAudioSettingsDialog();
            } else if (idx == 3) {
                String[] boostLabels = {"100% (Standard)", "125%", "150%", "200% (Max Boost)"};
                int[] boostVals = {100, 125, 150, 200};
                int cur = 0;
                for (int i = 0; i < boostVals.length; i++) {
                    if (boostVals[i] == ThemeManager.getAudioVolumeBoost(this)) cur = i;
                }
                ThemeManager.showRoundedChoiceDialog(this, "Audio Volume Boost", boostLabels, cur, bIdx -> {
                    ThemeManager.setAudioVolumeBoost(this, boostVals[bIdx]);
                    applyTheme();
                });
            } else if (idx == 4) {
                String[] dLabels = {"0 ms (Normal)", "-100 ms", "+100 ms", "+250 ms"};
                long[] dVals = {0L, -100L, 100L, 250L};
                int cur = 0;
                for (int i = 0; i < dVals.length; i++) {
                    if (dVals[i] == ThemeManager.getDefaultAudioDelayMs(this)) cur = i;
                }
                ThemeManager.showRoundedChoiceDialog(this, "Default Audio Sync Offset", dLabels, cur, dIdx -> {
                    ThemeManager.setDefaultAudioDelayMs(this, dVals[dIdx]);
                    applyTheme();
                });
            } else {
                String[] langLabels = {"Auto", "English (en)", "Tamil (ta)", "Hindi (hi)", "Japanese (ja)", "Spanish (es)"};
                String[] langCodes = {"auto", "en", "ta", "hi", "ja", "es"};
                int cur = 0;
                for (int i = 0; i < langCodes.length; i++) {
                    if (langCodes[i].equals(ThemeManager.getAudioLangPref(this))) cur = i;
                }
                ThemeManager.showRoundedChoiceDialog(this, "Preferred Audio Language", langLabels, cur, lIdx -> {
                    ThemeManager.setAudioLangPref(this, langCodes[lIdx]);
                    applyTheme();
                });
            }
        });
    }

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Throwable t) {
            Toast.makeText(this, url, Toast.LENGTH_SHORT).show();
        }
    }
}
