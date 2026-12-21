package com.mady.mplayer;

import android.app.Activity;
import android.content.Intent;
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

    private LinearLayout cardIntroReplay;
    private ImageView ivIntro;
    private TextView tvIntroTitle;
    private TextView tvIntroSub;
    private TextView tvIntroAction;

    private LinearLayout cardLicense;
    private ImageView ivLicense;
    private TextView tvLicTitle;
    private TextView tvLicSub;
    private TextView tvLicAction;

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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        bindViews();
        applyTheme();
        setupListeners();
        AnimUtils.attachTouchBounce(
                btnBack, cardTheme, cardIntroReplay, cardLicense, cardUpdateChecker, btnGithub, btnTelegram
        );
        AnimUtils.animateStaggeredEntrance(
                cardTheme, cardIntroReplay, cardLicense, cardUpdateChecker, cardDevIntro
        );
        cardDevIntro.postDelayed(() -> {
            tvDevName.animate().scaleX(1.08f).scaleY(1.08f).setDuration(350)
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

        cardIntroReplay = findViewById(R.id.card_intro_replay);
        ivIntro = findViewById(R.id.iv_set_intro);
        tvIntroTitle = findViewById(R.id.tv_set_intro_title);
        tvIntroSub = findViewById(R.id.tv_set_intro_sub);
        tvIntroAction = findViewById(R.id.tv_set_intro_action);

        cardLicense = findViewById(R.id.card_license);
        ivLicense = findViewById(R.id.iv_set_license);
        tvLicTitle = findViewById(R.id.tv_set_lic_title);
        tvLicSub = findViewById(R.id.tv_set_lic_sub);
        tvLicAction = findViewById(R.id.tv_set_lic_action);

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

        cardIntroReplay.setBackground(ThemeManager.makeCardDrawable(this, theme));
        tvIntroTitle.setTextColor(theme.textPrimary);
        tvIntroSub.setTextColor(theme.textSecondary);
        tvIntroAction.setTextColor(theme.accentPrimary);

        cardLicense.setBackground(ThemeManager.makeCardDrawable(this, theme));
        tvLicTitle.setTextColor(theme.textPrimary);
        tvLicSub.setTextColor(theme.textSecondary);
        tvLicAction.setTextColor(theme.accentPrimary);

        cardUpdateChecker.setBackground(ThemeManager.makeCardDrawable(this, theme));
        tvUpdTitle.setTextColor(theme.textPrimary);
        tvUpdSub.setTextColor(theme.textSecondary);
        tvUpdSub.setText("Installed: " + ThemeManager.getBuildLabel(this));
        tvUpdAction.setTextColor(theme.accentPrimary);

        cardDevIntro.setBackground(ThemeManager.makeCardDrawable(this, theme));
        tvDevLabel.setTextColor(theme.accentPrimary);
        tvDevName.setTextColor(theme.textPrimary);
        tvDevBio.setTextColor(theme.textSecondary);

        ThemeIconFactory.setThemedIcon(btnBack, ThemeIconFactory.IconType.BACK, theme, false);
        ThemeIconFactory.setThemedIcon(ivTheme, ThemeIconFactory.IconType.THEME, theme, false);
        ThemeIconFactory.setThemedIcon(ivIntro, ThemeIconFactory.IconType.CHANGELOG, theme, false);
        ThemeIconFactory.setThemedIcon(ivLicense, ThemeIconFactory.IconType.INFO, theme, false);
        ThemeIconFactory.setThemedIcon(ivUpdate, ThemeIconFactory.IconType.ENHANCE, theme, false);
        ThemeIconFactory.setThemedIcon(btnGithub, ThemeIconFactory.IconType.GITHUB, theme, false);
        ThemeIconFactory.setThemedIcon(btnTelegram, ThemeIconFactory.IconType.TELEGRAM, theme, false);

        if (getWindow() != null) {
            getWindow().setStatusBarColor(theme.bgToolbar);
            getWindow().setNavigationBarColor(theme.bgPrimary);
        }
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());

        cardTheme.setOnClickListener(v ->
                ThemeManager.showThemePickerDialog(this, this::applyTheme));

        cardIntroReplay.setOnClickListener(v -> {
            startActivity(new Intent(this, IntroActivity.class));
            overridePendingTransition(0, 0);
        });

        cardLicense.setOnClickListener(v -> {
            startActivity(new Intent(this, LicenseActivity.class));
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });

        cardUpdateChecker.setOnClickListener(v -> {
            String buildLbl = ThemeManager.getBuildLabel(this);
            String[] opts = {
                    "Current: M Player (" + buildLbl + ") — Up to date",
                    "Open Developer Releases (GitHub)"
            };
            ThemeManager.showRoundedChoiceDialog(this, "Update Checker", opts, 0, idx -> {
                if (idx == 1) {
                    openUrl("https://github.com/madh3swaran");
                } else {
                    Toast.makeText(this, "M Player " + buildLbl + " is up to date", Toast.LENGTH_SHORT).show();
                }
            });
        });

        btnGithub.setOnClickListener(v -> openUrl("https://github.com/madh3swaran"));
        btnTelegram.setOnClickListener(v -> openUrl("https://t.me/madh3swaran"));
    }

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Throwable t) {
            Toast.makeText(this, url, Toast.LENGTH_SHORT).show();
        }
    }
}
