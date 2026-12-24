package com.mady.mplayer;

import android.app.Activity;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

public class LicenseActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_license);

        ThemeManager.ThemeSpec theme = ThemeManager.getSpec(this);

        LinearLayout root = findViewById(R.id.license_root);
        LinearLayout toolbar = findViewById(R.id.license_toolbar);
        ImageButton btnBack = findViewById(R.id.btn_lic_back);
        TextView tvHeader = findViewById(R.id.tv_lic_header);
        TextView tvSummary = findViewById(R.id.tv_source_summary);

        root.setBackgroundColor(theme.bgPrimary);
        toolbar.setBackgroundColor(theme.bgToolbar);
        android.graphics.Typeface disneyStyle;
        try {
            disneyStyle = android.graphics.Typeface.createFromAsset(getAssets(), "fonts/waltograph42.ttf");
        } catch (Throwable t) {
            disneyStyle = android.graphics.Typeface.create("cursive", android.graphics.Typeface.BOLD);
        }
        tvHeader.setTextColor(theme.textPrimary);
        tvHeader.setTypeface(disneyStyle);
        tvHeader.setTextSize(22f);
        tvSummary.setBackground(ThemeManager.makeCardDrawable(this, theme));
        tvSummary.setTextColor(theme.textPrimary);
        tvSummary.setTypeface(disneyStyle);
        tvSummary.setTextSize(17.5f);

        ThemeIconFactory.setThemedIcon(btnBack, ThemeIconFactory.IconType.BACK, theme, false);
        AnimUtils.attachTouchBounce(btnBack);
        btnBack.setOnClickListener(v -> finish());

        if (getWindow() != null) {
            getWindow().setStatusBarColor(theme.bgToolbar);
            getWindow().setNavigationBarColor(theme.bgPrimary);
        }

        String shortInfo =
                "M Player • " + ThemeManager.getBuildLabel(this) + "\n"
                + "Developer: Mady • Pure Java + C/JNI (Zero Kotlin)\n\n"
                + "Special Thanks:\n"
                + "Thanks to Nova Video Player (aos-AVP 6.6.16)\nfor the open-source foundation (Apache License 2.0)\n\n"
                + "Open-Source Components:\n"
                + "LibVLC Android (3.6.0) — LGPL-2.1+\n"
                + "FFmpeg • dav1d • libass • Opus\n\n"
                + "Native Core:\n"
                + NativeBridge.safeEngineInfo();

        tvSummary.setText(shortInfo);
    }
}
