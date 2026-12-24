package com.mady.mplayer;

import android.app.Activity;
import android.app.Dialog;
import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Auto & Manual GitHub Releases Update Checker with In-App APK Download & Telegram Channel integration. */
public final class UpdateChecker {

    public static final String GITHUB_RELEASES_URL = "https://github.com/madh3swaran/M-Player/releases";
    public static final String GITHUB_API_LATEST = "https://api.github.com/repos/madh3swaran/M-Player/releases/latest";
    public static final String TELEGRAM_CHANNEL_URL = "https://t.me/+P4u9eSIGmFoxZTk1";

    private static final String PREFS = "mplayer_update_prefs";
    private static final String KEY_LAST_CHECK = "last_check_ms";
    private static final long CHECK_INTERVAL_MS = 4L * 60L * 60L * 1000L; // 4 hours

    public static final class ReleaseInfo {
        public final String tagName;
        public final String title;
        public final String body;
        public final String htmlUrl;
        public final String apkDownloadUrl;
        public final boolean updateAvailable;

        public ReleaseInfo(String tagName, String title, String body, String htmlUrl,
                           String apkDownloadUrl, boolean updateAvailable) {
            this.tagName = tagName;
            this.title = title;
            this.body = body;
            this.htmlUrl = htmlUrl;
            this.apkDownloadUrl = apkDownloadUrl;
            this.updateAvailable = updateAvailable;
        }
    }

    private UpdateChecker() {}

    public static void checkSilentlyOnLaunch(Activity activity) {
        if (activity == null) return;
        SharedPreferences prefs = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        long now = System.currentTimeMillis();
        long last = prefs.getLong(KEY_LAST_CHECK, 0L);
        if (now - last < CHECK_INTERVAL_MS) return;
        prefs.edit().putLong(KEY_LAST_CHECK, now).apply();

        fetchLatest(activity, info -> {
            if (info != null && info.updateAvailable && !activity.isFinishing() && !activity.isDestroyed()) {
                showUpdateAvailableDialog(activity, info);
            }
        });
    }

    public static void checkManually(Activity activity) {
        if (activity == null) return;
        Toast.makeText(activity, "Checking GitHub for updates...", Toast.LENGTH_SHORT).show();
        activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putLong(KEY_LAST_CHECK, System.currentTimeMillis()).apply();

        fetchLatest(activity, info -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            if (info == null) {
                showFallbackDialog(activity,
                        "Could not reach GitHub Releases right now.\nCheck GitHub or our Telegram channel for updates.");
            } else if (info.updateAvailable) {
                showUpdateAvailableDialog(activity, info);
            } else {
                showFallbackDialog(activity,
                        "You are on the latest version: " + ThemeManager.getBuildLabel(activity)
                                + (info.tagName.isEmpty() ? "" : "\nLatest release: " + info.tagName));
            }
        });
    }

    private interface Callback {
        void onResult(ReleaseInfo info);
    }

    private static void fetchLatest(Context ctx, Callback cb) {
        Handler main = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            ReleaseInfo result = null;
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(GITHUB_API_LATEST).openConnection();
                conn.setConnectTimeout(6500);
                conn.setReadTimeout(7500);
                conn.setRequestProperty("Accept", "application/vnd.github+json");
                conn.setRequestProperty("User-Agent", "MPlayer-Android");

                if (conn.getResponseCode() == 200) {
                    StringBuilder sb = new StringBuilder();
                    try (BufferedReader br = new BufferedReader(
                            new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                        String line;
                        while ((line = br.readLine()) != null) sb.append(line).append('\n');
                    }
                    JSONObject json = new JSONObject(sb.toString());
                    String tag = json.optString("tag_name", "");
                    String name = json.optString("name", tag.isEmpty() ? "New Release" : tag);
                    String body = json.optString("body", "Bug fixes and performance improvements.");
                    String htmlUrl = json.optString("html_url", GITHUB_RELEASES_URL);
                    String apkUrl = "";

                    JSONArray assets = json.optJSONArray("assets");
                    if (assets != null) {
                        for (int i = 0; i < assets.length(); i++) {
                            JSONObject asset = assets.optJSONObject(i);
                            if (asset == null) continue;
                            String aName = asset.optString("name", "").toLowerCase();
                            String dl = asset.optString("browser_download_url", "");
                            if (aName.endsWith(".apk") && !dl.isEmpty()) {
                                apkUrl = dl;
                                break;
                            }
                        }
                    }

                    boolean newer = isRemoteNewer(ctx, tag, name);
                    result = new ReleaseInfo(tag, name, body, htmlUrl, apkUrl, newer);
                }
                conn.disconnect();
            } catch (Throwable ignored) {}

            ReleaseInfo finalRes = result;
            main.post(() -> cb.onResult(finalRes));
        }).start();
    }

    private static boolean isRemoteNewer(Context ctx, String tag, String name) {
        int currentCode = ThemeManager.getAppVersionCode(ctx);
        int currentBuild = extractNumber(ThemeManager.getBuildLabel(ctx), 0);

        String combined = (tag + " " + name).toLowerCase();
        // Check explicit "build N" pattern
        Matcher bm = Pattern.compile("build[\\s_-]*(\\d+)").matcher(combined);
        if (bm.find()) {
            try {
                int remoteBuild = Integer.parseInt(bm.group(1));
                if (currentBuild > 0) return remoteBuild > currentBuild;
            } catch (Throwable ignored) {}
        }

        // Fallback: check versionCode / tag integer (e.g. v16, 16)
        int remoteNum = extractNumber(tag, 0);
        if (remoteNum >= 10) {
            return remoteNum > currentCode;
        }
        return !tag.isEmpty() && !tag.equalsIgnoreCase(ThemeManager.getBuildLabel(ctx)) && remoteNum > currentBuild;
    }

    private static int extractNumber(String s, int fallback) {
        if (s == null) return fallback;
        Matcher m = Pattern.compile("(\\d+)").matcher(s);
        if (m.find()) {
            try { return Integer.parseInt(m.group(1)); } catch (Throwable ignored) {}
        }
        return fallback;
    }

    public static void showUpdateAvailableDialog(Activity activity, ReleaseInfo info) {
        ThemeManager.ThemeSpec spec = ThemeManager.getSpec(activity);
        float d = activity.getResources().getDisplayMetrics().density;

        Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout container = new LinearLayout(activity);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20 * d);
        container.setPadding(pad, pad, pad, pad);
        container.setBackground(ThemeManager.makePillDrawable(
                activity, spec.bgToolbar, (spec.accentPrimary & 0x00FFFFFF) | 0x80000000, 26f));

        TextView tvTitle = new TextView(activity);
        tvTitle.setText("Update Available");
        tvTitle.setTextColor(spec.textPrimary);
        tvTitle.setTextSize(19f);
        tvTitle.setTypeface(null, Typeface.BOLD);
        container.addView(tvTitle);

        TextView tvSub = new TextView(activity);
        tvSub.setText("Installed: " + ThemeManager.getBuildLabel(activity)
                + "  →  Latest: " + (!info.tagName.isEmpty() ? info.tagName : info.title));
        tvSub.setTextColor(spec.accentPrimary);
        tvSub.setTextSize(12.5f);
        tvSub.setTypeface(null, Typeface.BOLD);
        tvSub.setPadding(0, (int) (4 * d), 0, (int) (10 * d));
        container.addView(tvSub);

        ScrollView scroll = new ScrollView(activity);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, (int) (150 * d));
        sLp.bottomMargin = (int) (14 * d);
        scroll.setLayoutParams(sLp);
        scroll.setBackground(ThemeManager.makePillDrawable(activity, spec.bgPrimary, 0x22FFFFFF, 14f));
        scroll.setPadding((int) (12 * d), (int) (10 * d), (int) (12 * d), (int) (10 * d));

        TextView tvNotes = new TextView(activity);
        tvNotes.setText(info.body.isEmpty() ? "New update ready on GitHub!" : info.body);
        tvNotes.setTextColor(spec.textSecondary);
        tvNotes.setTextSize(12.5f);
        scroll.addView(tvNotes);
        container.addView(scroll);

        // Primary: In-app Download & Install Update
        TextView btnDownload = makeActionPill(activity,
                !info.apkDownloadUrl.isEmpty() ? "Download & Install Update" : "Download Update on GitHub",
                spec.accentPrimary, Color.WHITE, d);
        btnDownload.setOnClickListener(v -> {
            dialog.dismiss();
            if (!info.apkDownloadUrl.isEmpty()) {
                downloadAndInstallApk(activity, info.apkDownloadUrl, info.tagName);
            } else {
                openUrl(activity, !info.htmlUrl.isEmpty() ? info.htmlUrl : GITHUB_RELEASES_URL);
            }
        });
        container.addView(btnDownload);

        // Row: GitHub Releases | Telegram Channel
        LinearLayout linkRow = new LinearLayout(activity);
        linkRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rLp.topMargin = (int) (8 * d);
        linkRow.setLayoutParams(rLp);

        TextView btnGh = makeActionPill(activity, "GitHub", spec.bgCard, spec.textPrimary, d);
        LinearLayout.LayoutParams gLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        gLp.rightMargin = (int) (6 * d);
        btnGh.setLayoutParams(gLp);
        btnGh.setOnClickListener(v -> openUrl(activity, GITHUB_RELEASES_URL));

        TextView btnTg = makeActionPill(activity, "Telegram", spec.accentSecondary, Color.WHITE, d);
        btnTg.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        btnTg.setOnClickListener(v -> openUrl(activity, TELEGRAM_CHANNEL_URL));

        linkRow.addView(btnGh);
        linkRow.addView(btnTg);
        container.addView(linkRow);

        TextView btnLater = new TextView(activity);
        btnLater.setText("Later");
        btnLater.setTextColor(spec.textSecondary);
        btnLater.setTextSize(13f);
        btnLater.setGravity(Gravity.CENTER);
        btnLater.setPadding(0, (int) (12 * d), 0, (int) (2 * d));
        btnLater.setOnClickListener(v -> dialog.dismiss());
        container.addView(btnLater);

        dialog.setContentView(container);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setLayout(Math.round(activity.getResources().getDisplayMetrics().widthPixels * 0.88f),
                    LinearLayout.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }

    private static void showFallbackDialog(Activity activity, String message) {
        ThemeManager.ThemeSpec spec = ThemeManager.getSpec(activity);
        float d = activity.getResources().getDisplayMetrics().density;

        Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout container = new LinearLayout(activity);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20 * d);
        container.setPadding(pad, pad, pad, pad);
        container.setBackground(ThemeManager.makePillDrawable(
                activity, spec.bgToolbar, (spec.accentPrimary & 0x00FFFFFF) | 0x80000000, 26f));

        TextView tvTitle = new TextView(activity);
        tvTitle.setText("M Player Updates");
        tvTitle.setTextColor(spec.textPrimary);
        tvTitle.setTextSize(18f);
        tvTitle.setTypeface(null, Typeface.BOLD);
        container.addView(tvTitle);

        TextView tvMsg = new TextView(activity);
        tvMsg.setText(message);
        tvMsg.setTextColor(spec.textSecondary);
        tvMsg.setTextSize(13f);
        tvMsg.setPadding(0, (int) (8 * d), 0, (int) (14 * d));
        container.addView(tvMsg);

        TextView btnGh = makeActionPill(activity, "Open GitHub Releases", spec.accentPrimary, Color.WHITE, d);
        btnGh.setOnClickListener(v -> {
            dialog.dismiss();
            openUrl(activity, GITHUB_RELEASES_URL);
        });
        container.addView(btnGh);

        TextView btnTg = makeActionPill(activity, "Join Telegram Channel", spec.accentSecondary, Color.WHITE, d);
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tLp.topMargin = (int) (8 * d);
        btnTg.setLayoutParams(tLp);
        btnTg.setOnClickListener(v -> {
            dialog.dismiss();
            openUrl(activity, TELEGRAM_CHANNEL_URL);
        });
        container.addView(btnTg);

        TextView btnClose = new TextView(activity);
        btnClose.setText("Close");
        btnClose.setTextColor(spec.textSecondary);
        btnClose.setTextSize(13f);
        btnClose.setGravity(Gravity.CENTER);
        btnClose.setPadding(0, (int) (12 * d), 0, (int) (2 * d));
        btnClose.setOnClickListener(v -> dialog.dismiss());
        container.addView(btnClose);

        dialog.setContentView(container);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setLayout(Math.round(activity.getResources().getDisplayMetrics().widthPixels * 0.86f),
                    LinearLayout.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }

    private static TextView makeActionPill(Context ctx, String text, int bg, int fg, float d) {
        TextView btn = new TextView(ctx);
        btn.setText(text);
        btn.setTextColor(fg);
        btn.setTextSize(13f);
        btn.setTypeface(null, Typeface.BOLD);
        btn.setGravity(Gravity.CENTER);
        btn.setPadding((int) (12 * d), (int) (11 * d), (int) (12 * d), (int) (11 * d));
        btn.setBackground(ThemeManager.makePillDrawable(ctx, bg, 0x22FFFFFF, 16f));
        AnimUtils.attachTouchBounce(btn);
        return btn;
    }

    private static void downloadAndInstallApk(Context ctx, String apkUrl, String tag) {
        try {
            DownloadManager dm = (DownloadManager) ctx.getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm == null) {
                openUrl(ctx, apkUrl);
                return;
            }
            String fileName = "M-Player-" + (tag != null && !tag.isEmpty() ? tag.replaceAll("[^a-zA-Z0-9._-]", "_") : "Update") + ".apk";
            DownloadManager.Request req = new DownloadManager.Request(Uri.parse(apkUrl));
            req.setTitle("M Player Update");
            req.setDescription("Downloading " + fileName);
            req.setMimeType("application/vnd.android.package-archive");
            req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "MPlayer/" + fileName);

            long downloadId = dm.enqueue(req);
            Toast.makeText(ctx, "Downloading update in background...", Toast.LENGTH_LONG).show();

            Context appCtx = ctx.getApplicationContext();
            BroadcastReceiver receiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    long id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L);
                    if (id != downloadId) return;
                    try { appCtx.unregisterReceiver(this); } catch (Throwable ignored) {}
                    try {
                        Uri apkUri = dm.getUriForDownloadedFile(downloadId);
                        if (apkUri != null) {
                            Intent install = new Intent(Intent.ACTION_VIEW);
                            install.setDataAndType(apkUri, "application/vnd.android.package-archive");
                            install.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                            appCtx.startActivity(install);
                        }
                    } catch (Throwable ignored) {}
                }
            };
            IntentFilter filter = new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE);
            if (Build.VERSION.SDK_INT >= 33) {
                try {
                    Context.class.getMethod("registerReceiver", BroadcastReceiver.class, IntentFilter.class, int.class)
                            .invoke(appCtx, receiver, filter, 0x2);
                } catch (Throwable t) {
                    appCtx.registerReceiver(receiver, filter);
                }
            } else {
                appCtx.registerReceiver(receiver, filter);
            }
        } catch (Throwable t) {
            openUrl(ctx, apkUrl);
        }
    }

    private static void openUrl(Context ctx, String url) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
        } catch (Throwable t) {
            Toast.makeText(ctx, url, Toast.LENGTH_SHORT).show();
        }
    }
}
