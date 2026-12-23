package com.mady.mplayer;

import android.app.Activity;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

/** Clean Material 3 Hub for Solid Streaming & Video Downloading (no Web Sniffer). */
public class StreamHubActivity extends Activity {

    private static final String STREAM_PREFS = "mplayer_stream_prefs";
    private static final String KEY_RECENT = "recent_streams_json";
    private static final int MAX_RECENT = 8;

    private LinearLayout root;
    private LinearLayout toolbar;
    private LinearLayout cardInput;
    private LinearLayout cardQuick;
    private LinearLayout cardRecent;
    private LinearLayout quickChipsRow;
    private LinearLayout recentContainer;

    private ImageButton btnBack;
    private TextView tvHeader;
    private TextView tvSubtitle;
    private TextView btnQualityPill;
    private TextView tvUrlLabel;
    private EditText etUrl;
    private TextView btnClearUrl;
    private TextView btnPaste;
    private TextView btnStream;
    private TextView btnDownload;
    private TextView tvStatus;
    private TextView tvQuickTitle;
    private TextView tvRecentTitle;
    private TextView btnClearRecent;

    private final String[] qualities = {"1080p", "720p", "480p", "360p"};
    private int qualityIdx = 0;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_stream_hub);

        bindViews();
        applyTheme();
        buildQuickChips();
        refreshRecentList();
        setupListeners();

        AnimUtils.animateStaggeredEntrance(cardInput, cardQuick, cardRecent);
    }

    private void bindViews() {
        root = findViewById(R.id.stream_root);
        toolbar = findViewById(R.id.stream_toolbar);
        cardInput = findViewById(R.id.card_url_input);
        cardQuick = findViewById(R.id.card_quick_platforms);
        cardRecent = findViewById(R.id.card_recent_streams);
        quickChipsRow = findViewById(R.id.quick_chips_row);
        recentContainer = findViewById(R.id.recent_list_container);

        btnBack = findViewById(R.id.btn_stream_back);
        tvHeader = findViewById(R.id.tv_stream_header);
        tvSubtitle = findViewById(R.id.tv_stream_subtitle);
        btnQualityPill = findViewById(R.id.btn_quality_pill);
        tvUrlLabel = findViewById(R.id.tv_url_label);
        etUrl = findViewById(R.id.et_stream_url);
        btnClearUrl = findViewById(R.id.btn_clear_url);
        btnPaste = findViewById(R.id.btn_paste_url);
        btnStream = findViewById(R.id.btn_do_stream);
        btnDownload = findViewById(R.id.btn_do_download);
        tvStatus = findViewById(R.id.tv_stream_status);
        tvQuickTitle = findViewById(R.id.tv_quick_title);
        tvRecentTitle = findViewById(R.id.tv_recent_title);
        btnClearRecent = findViewById(R.id.btn_clear_recent);

        AnimUtils.attachTouchBounce(
                btnBack, btnQualityPill, btnClearUrl, btnPaste, btnStream, btnDownload, btnClearRecent
        );
    }

    private void applyTheme() {
        ThemeManager.ThemeSpec theme = ThemeManager.getSpec(this);
        root.setBackgroundColor(theme.bgPrimary);
        toolbar.setBackgroundColor(theme.bgToolbar);
        tvHeader.setTextColor(theme.textPrimary);
        tvSubtitle.setTextColor(theme.textSecondary);

        cardInput.setBackground(ThemeManager.makeCardDrawable(this, theme));
        cardQuick.setBackground(ThemeManager.makeCardDrawable(this, theme));
        cardRecent.setBackground(ThemeManager.makeCardDrawable(this, theme));

        tvUrlLabel.setTextColor(theme.textPrimary);
        tvQuickTitle.setTextColor(theme.textPrimary);
        tvRecentTitle.setTextColor(theme.textPrimary);
        btnClearRecent.setTextColor(theme.accentPrimary);
        tvStatus.setTextColor(theme.textSecondary);

        etUrl.setTextColor(theme.textPrimary);
        etUrl.setHintTextColor(theme.textSecondary);
        etUrl.setBackground(ThemeManager.makePillDrawable(this, theme.bgPrimary, 0x33FFFFFF, 14f));

        btnQualityPill.setBackground(ThemeManager.makePillDrawable(this, theme.accentPrimary, Color.TRANSPARENT, 16f));
        btnClearUrl.setBackground(ThemeManager.makePillDrawable(this, theme.bgPrimary, 0x22FFFFFF, 14f));
        btnClearUrl.setTextColor(theme.textSecondary);
        btnPaste.setBackground(ThemeManager.makePillDrawable(this, theme.accentSecondary, Color.TRANSPARENT, 14f));
        btnStream.setBackground(ThemeManager.makePillDrawable(this, theme.accentPrimary, Color.TRANSPARENT, 16f));
        btnDownload.setBackground(ThemeManager.makePillDrawable(this, 0xFF10B981, Color.TRANSPARENT, 16f));

        ThemeIconFactory.setThemedIcon(btnBack, ThemeIconFactory.IconType.BACK, theme, false);

        if (getWindow() != null) {
            getWindow().setStatusBarColor(theme.bgToolbar);
            getWindow().setNavigationBarColor(theme.bgPrimary);
        }
    }

    private void buildQuickChips() {
        quickChipsRow.removeAllViews();
        ThemeManager.ThemeSpec theme = ThemeManager.getSpec(this);
        float d = getResources().getDisplayMetrics().density;

        String[][] items = {
                {"Live HLS (4K)", "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8"},
                {"Big Buck Bunny (MP4)", "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4"},
                {"Tears of Steel (MP4)", "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4"},
                {"Sintel (MP4)", "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4"}
        };

        for (String[] item : items) {
            TextView chip = new TextView(this);
            chip.setText(item[0]);
            chip.setTextColor(theme.textPrimary);
            chip.setTextSize(12f);
            chip.setTypeface(null, android.graphics.Typeface.BOLD);
            chip.setPadding((int) (13 * d), (int) (7 * d), (int) (13 * d), (int) (7 * d));
            chip.setBackground(ThemeManager.makePillDrawable(
                    this, theme.bgPrimary, theme.accentSecondary, 16f));

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = (int) (8 * d);
            chip.setLayoutParams(lp);
            AnimUtils.attachTouchBounce(chip);

            chip.setOnClickListener(v -> {
                etUrl.setText(item[1]);
                launchPlayer(item[1], item[0]);
            });
            quickChipsRow.addView(chip);
        }
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());

        btnQualityPill.setOnClickListener(v -> {
            qualityIdx = (qualityIdx + 1) % qualities.length;
            btnQualityPill.setText(qualities[qualityIdx]);
            Toast.makeText(this, "Preferred quality: " + qualities[qualityIdx], Toast.LENGTH_SHORT).show();
        });

        btnClearUrl.setOnClickListener(v -> {
            etUrl.setText("");
            tvStatus.setText("Paste any video or stream link above.");
        });

        btnPaste.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip() != null && cm.getPrimaryClip().getItemCount() > 0) {
                CharSequence txt = cm.getPrimaryClip().getItemAt(0).coerceToText(this);
                if (txt != null) {
                    etUrl.setText(txt.toString().trim());
                    tvStatus.setText("Link pasted — tap Stream Now or Download Video.");
                }
            }
        });

        etUrl.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_GO) {
                resolveAndAction(false);
                return true;
            }
            return false;
        });

        btnStream.setOnClickListener(v -> resolveAndAction(false));
        btnDownload.setOnClickListener(v -> resolveAndAction(true));

        btnClearRecent.setOnClickListener(v -> {
            getSharedPreferences(STREAM_PREFS, MODE_PRIVATE).edit().remove(KEY_RECENT).apply();
            refreshRecentList();
        });
    }

    private void resolveAndAction(boolean download) {
        String url = etUrl.getText().toString().trim();
        if (url.isEmpty()) {
            Toast.makeText(this, "Please paste a video or stream URL", Toast.LENGTH_SHORT).show();
            return;
        }
        setBusy(true);
        tvStatus.setText("Resolving " + qualities[qualityIdx] + " stream...");

        StreamDownloadHelper.resolve(url, qualities[qualityIdx], new StreamDownloadHelper.ResolveCallback() {
            @Override
            public void onResolved(StreamDownloadHelper.ResolvedMedia media) {
                mainHandler.post(() -> {
                    setBusy(false);
                    tvStatus.setText("Ready (" + media.sourceTag + "): " + media.title);
                    if (download) {
                        if (media.isHls) {
                            Toast.makeText(StreamHubActivity.this,
                                    "Live HLS (.m3u8) stream detected — opening in player!",
                                    Toast.LENGTH_LONG).show();
                            launchPlayer(media.streamUrl, media.title);
                        } else {
                            long id = StreamDownloadHelper.startDownload(
                                    StreamHubActivity.this, media.streamUrl, media.title);
                            Toast.makeText(StreamHubActivity.this,
                                    id >= 0 ? "Downloading to Downloads/MPlayer/" : "Download failed",
                                    Toast.LENGTH_LONG).show();
                        }
                    } else {
                        launchPlayer(media.streamUrl, media.title);
                    }
                });
            }

            @Override
            public void onFailed(String reason) {
                mainHandler.post(() -> {
                    setBusy(false);
                    tvStatus.setText(reason);
                    Toast.makeText(StreamHubActivity.this, reason, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void setBusy(boolean busy) {
        btnStream.setEnabled(!busy);
        btnDownload.setEnabled(!busy);
        btnStream.setAlpha(busy ? 0.65f : 1f);
        btnDownload.setAlpha(busy ? 0.65f : 1f);
    }

    private void launchPlayer(String streamUrl, String title) {
        saveRecentStream(title, streamUrl);
        refreshRecentList();

        Intent intent = new Intent(this, PlayerActivity.class);
        intent.setData(Uri.parse(streamUrl));
        intent.putExtra(PlayerActivity.EXTRA_TITLE, title);
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, 0);
    }

    private void saveRecentStream(String title, String url) {
        try {
            SharedPreferences prefs = getSharedPreferences(STREAM_PREFS, MODE_PRIVATE);
            JSONArray oldArr = new JSONArray(prefs.getString(KEY_RECENT, "[]"));
            JSONArray newArr = new JSONArray();

            JSONObject entry = new JSONObject();
            entry.put("title", title != null ? title : "Stream Video");
            entry.put("url", url);
            newArr.put(entry);

            for (int i = 0; i < oldArr.length() && newArr.length() < MAX_RECENT; i++) {
                JSONObject o = oldArr.optJSONObject(i);
                if (o != null && !url.equals(o.optString("url"))) {
                    newArr.put(o);
                }
            }
            prefs.edit().putString(KEY_RECENT, newArr.toString()).apply();
        } catch (Throwable ignored) {}
    }

    private void refreshRecentList() {
        recentContainer.removeAllViews();
        try {
            SharedPreferences prefs = getSharedPreferences(STREAM_PREFS, MODE_PRIVATE);
            JSONArray arr = new JSONArray(prefs.getString(KEY_RECENT, "[]"));
            if (arr.length() == 0) {
                cardRecent.setVisibility(View.GONE);
                return;
            }
            cardRecent.setVisibility(View.VISIBLE);
            ThemeManager.ThemeSpec theme = ThemeManager.getSpec(this);
            float d = getResources().getDisplayMetrics().density;

            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String title = o.optString("title", "Stream Video");
                String url = o.optString("url", "");
                if (url.isEmpty()) continue;

                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding((int) (10 * d), (int) (8 * d), (int) (10 * d), (int) (8 * d));
                LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                rLp.bottomMargin = (int) (6 * d);
                row.setLayoutParams(rLp);
                row.setBackground(ThemeManager.makePillDrawable(this, theme.bgPrimary, 0x22FFFFFF, 12f));

                LinearLayout textCol = new LinearLayout(this);
                textCol.setOrientation(LinearLayout.VERTICAL);
                textCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

                TextView tvT = new TextView(this);
                tvT.setText(title);
                tvT.setMaxLines(1);
                tvT.setEllipsize(TextUtils.TruncateAt.END);
                tvT.setTextColor(theme.textPrimary);
                tvT.setTextSize(12.5f);
                tvT.setTypeface(null, android.graphics.Typeface.BOLD);
                textCol.addView(tvT);

                TextView tvU = new TextView(this);
                tvU.setText(url);
                tvU.setMaxLines(1);
                tvU.setEllipsize(TextUtils.TruncateAt.MIDDLE);
                tvU.setTextColor(theme.textSecondary);
                tvU.setTextSize(10.5f);
                textCol.addView(tvU);

                row.addView(textCol);

                TextView playBtn = new TextView(this);
                playBtn.setText("PLAY");
                playBtn.setTextColor(Color.WHITE);
                playBtn.setTextSize(10.5f);
                playBtn.setTypeface(null, android.graphics.Typeface.BOLD);
                playBtn.setPadding((int) (10 * d), (int) (5 * d), (int) (10 * d), (int) (5 * d));
                playBtn.setBackground(ThemeManager.makePillDrawable(this, theme.accentPrimary, Color.TRANSPARENT, 10f));
                LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                pLp.leftMargin = (int) (8 * d);
                playBtn.setLayoutParams(pLp);
                AnimUtils.attachTouchBounce(playBtn);
                playBtn.setOnClickListener(v -> launchPlayer(url, title));
                row.addView(playBtn);

                recentContainer.addView(row);
            }
        } catch (Throwable ignored) {
            cardRecent.setVisibility(View.GONE);
        }
    }
}
