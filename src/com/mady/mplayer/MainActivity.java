package com.mady.mplayer;

import android.Manifest;
import android.app.Activity;
import android.app.Dialog;
import android.content.ContentUris;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.ContentObserver;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.drawable.ColorDrawable;
import android.media.ThumbnailUtils;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.LruCache;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.animation.DecelerateInterpolator;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private static final int REQ_STORAGE_PERM = 1001;
    private static final int REQ_OPEN_FILE = 1002;
    private static final String PERM_READ_MEDIA_VIDEO = "android.permission.READ_MEDIA_VIDEO";

    private static class FolderGroup {
        final String name;
        final List<VideoItem> videos = new ArrayList<>();
        long totalBytes = 0;

        FolderGroup(String name) {
            this.name = name;
        }
    }

    private LinearLayout mainRoot;
    private LinearLayout mainToolbar;
    private LinearLayout searchContainer;
    private LinearLayout folderNavBar;
    private TextView btnBackFolders;
    private TextView tvCurrentFolder;
    private ImageView ivAppLogo;
    private ImageButton btnSearchToggle;
    private ImageButton btnSettings;
    private EditText etSearch;
    private TextView btnRefresh;
    private ListView lvVideos;
    private LinearLayout emptyView;
    private TextView tvEmptyTitle;
    private TextView tvEmptySub;
    private Button btnGrantOrOpen;

    private final List<VideoItem> allVideos = new ArrayList<>();
    private final List<FolderGroup> videoFolders = new ArrayList<>();
    private final List<FolderGroup> filteredFolders = new ArrayList<>();
    private final List<VideoItem> filteredVideos = new ArrayList<>();

    private String selectedFolderName = null;
    private boolean searchExpanded = false;
    private boolean bgSyncRunning = false;

    private BrowserAdapter adapter;
    private final ExecutorService ioPool = Executors.newFixedThreadPool(2);
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final LruCache<Long, Bitmap> thumbCache = new LruCache<>(60);

    private final ContentObserver mediaObserver = new ContentObserver(new Handler(Looper.getMainLooper())) {
        @Override
        public void onChange(boolean selfChange) {
            scheduleBackgroundSync();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        bindViews();
        applyTheme();
        setupListeners();
        loadCacheImmediatelyAndSyncInBackground();
        registerMediaObservers();
        UpdateChecker.checkSilentlyOnLaunch(this);

        if (ThemeManager.shouldShowIntro(this)) {
            startActivity(new Intent(this, IntroActivity.class));
            overridePendingTransition(0, 0);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyTheme();
    }

    @Override
    public void onBackPressed() {
        if (selectedFolderName != null) {
            transitionFolderOrItems(null);
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try { getContentResolver().unregisterContentObserver(mediaObserver); } catch (Throwable ignored) {}
        ioPool.shutdownNow();
    }

    private void registerMediaObservers() {
        try {
            getContentResolver().registerContentObserver(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, true, mediaObserver);
        } catch (Throwable ignored) {}
    }

    private void bindViews() {
        mainRoot = findViewById(R.id.main_root);
        mainToolbar = findViewById(R.id.main_toolbar);
        searchContainer = findViewById(R.id.search_container);
        folderNavBar = findViewById(R.id.folder_nav_bar);
        btnBackFolders = findViewById(R.id.btn_back_folders);
        tvCurrentFolder = findViewById(R.id.tv_current_folder);
        ivAppLogo = findViewById(R.id.btn_app_logo);
        btnSearchToggle = findViewById(R.id.btn_search_toggle);
        btnSettings = findViewById(R.id.btn_settings);
        etSearch = findViewById(R.id.et_search);
        btnRefresh = findViewById(R.id.btn_refresh);
        lvVideos = findViewById(R.id.lv_videos);
        emptyView = findViewById(R.id.empty_view);
        tvEmptyTitle = findViewById(R.id.tv_empty_title);
        tvEmptySub = findViewById(R.id.tv_empty_sub);
        btnGrantOrOpen = findViewById(R.id.btn_grant_or_open);

        adapter = new BrowserAdapter();
        lvVideos.setAdapter(adapter);
        AnimUtils.attachTouchBounce(ivAppLogo, btnSearchToggle, btnSettings, btnRefresh, btnGrantOrOpen);
    }

    private void applyTheme() {
        ThemeManager.ThemeSpec theme = ThemeManager.getSpec(this);
        mainRoot.setBackgroundColor(theme.bgPrimary);
        mainToolbar.setBackgroundColor(theme.bgToolbar);
        searchContainer.setBackground(ThemeManager.makePillDrawable(
                this, theme.bgCard, Color.TRANSPARENT, 22f));
        etSearch.setTextColor(theme.textPrimary);
        etSearch.setHintTextColor(theme.textSecondary);
        btnRefresh.setTextColor(theme.accentPrimary);
        btnBackFolders.setTextColor(theme.accentPrimary);
        tvCurrentFolder.setTextColor(theme.textPrimary);

        tvEmptyTitle.setTextColor(theme.textPrimary);
        tvEmptySub.setTextColor(theme.textSecondary);
        btnGrantOrOpen.setBackground(ThemeManager.makePillDrawable(
                this, theme.accentPrimary, Color.TRANSPARENT, theme.cornerDp));
        btnGrantOrOpen.setTextColor(Color.WHITE);

        ThemeIconFactory.setThemedIcon(ivAppLogo, ThemeIconFactory.IconType.LOGO, theme, false);
        ThemeIconFactory.setThemedIcon(btnSearchToggle, ThemeIconFactory.IconType.SEARCH, theme, false);
        ThemeIconFactory.setThemedIcon(btnSettings, ThemeIconFactory.IconType.SETTINGS, theme, false);

        if (getWindow() != null) {
            getWindow().setStatusBarColor(theme.bgToolbar);
            getWindow().setNavigationBarColor(theme.bgToolbar);
        }
        adapter.notifyDataSetChanged();
    }

    private void setupListeners() {

        btnSearchToggle.setOnClickListener(v -> {
            searchExpanded = !searchExpanded;
            AnimUtils.animateVisibility(searchContainer, searchExpanded, -16f);
            if (!searchExpanded && etSearch.getText() != null && etSearch.getText().length() > 0) {
                etSearch.setText("");
            }
        });
        btnGrantOrOpen.setOnClickListener(v -> {
            if (!hasStoragePermission()) {
                requestStoragePermission();
            } else {
                openDocumentPicker();
            }
        });
        btnSettings.setOnClickListener(v -> {
            selectedFolderName = null;
            if (searchExpanded) {
                searchExpanded = false;
                searchContainer.setVisibility(View.GONE);
                etSearch.setText("");
            }
            applyFilter();
            startActivity(new Intent(this, SettingsActivity.class));
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });
        btnRefresh.setOnClickListener(v -> {
            Toast.makeText(this, "Syncing media in background...", Toast.LENGTH_SHORT).show();
            scheduleBackgroundSync();
        });
        btnBackFolders.setOnClickListener(v -> transitionFolderOrItems(null));

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilter();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        lvVideos.setOnItemClickListener((parent, view, position, id) -> {
            if (selectedFolderName == null) {
                if (position >= 0 && position < filteredFolders.size()) {
                    transitionFolderOrItems(filteredFolders.get(position).name);
                }
            } else {
                if (position >= 0 && position < filteredVideos.size()) {
                    launchVideoPlayer(position);
                }
            }
        });
    }

    private void transitionFolderOrItems(String targetFolder) {
        lvVideos.animate().cancel();
        lvVideos.animate()
                .alpha(0f)
                .translationY(targetFolder == null ? 10f : -10f)
                .setDuration(110)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> {
                    selectedFolderName = targetFolder;
                    applyFilter();
                    lvVideos.setTranslationY(targetFolder == null ? -10f : 10f);
                    lvVideos.animate()
                            .alpha(1f)
                            .translationY(0f)
                            .setDuration(140)
                            .setInterpolator(new DecelerateInterpolator())
                            .start();
                })
                .start();
    }

    private boolean hasStoragePermission() {
        if (Build.VERSION.SDK_INT >= 33) {
            return checkSelfPermission(PERM_READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED;
        }
        return checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestStoragePermission() {
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(new String[]{PERM_READ_MEDIA_VIDEO}, REQ_STORAGE_PERM);
        } else {
            requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, REQ_STORAGE_PERM);
        }
    }

    private void loadCacheImmediatelyAndSyncInBackground() {
        ioPool.execute(() -> {
            List<VideoItem> cachedV = MediaCache.loadVideos(this);
            if (!cachedV.isEmpty()) {
                mainHandler.post(() -> rebuildLists(cachedV));
            }
            if (hasStoragePermission()) {
                scheduleBackgroundSync();
            } else {
                mainHandler.post(this::requestStoragePermission);
            }
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_STORAGE_PERM) {
            if (hasStoragePermission()) {
                scheduleBackgroundSync();
            } else {
                updateEmptyState(true);
            }
        }
    }

    private void openDocumentPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"video/*", "application/octet-stream"});
        startActivityForResult(intent, REQ_OPEN_FILE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_OPEN_FILE && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            try {
                getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Throwable ignored) {}
            Intent p = new Intent(this, PlayerActivity.class);
            p.setData(uri);
            p.putExtra(PlayerActivity.EXTRA_TITLE, uri.getLastPathSegment());
            startActivity(p);
            overridePendingTransition(android.R.anim.fade_in, 0);
        }
    }

    private void scheduleBackgroundSync() {
        if (bgSyncRunning || !hasStoragePermission()) return;
        bgSyncRunning = true;
        ioPool.execute(() -> {
            Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);
            try {
                List<VideoItem> scannedV = scanVideosInternal();

                boolean changed = scannedV.size() != allVideos.size();
                if (!changed && !scannedV.isEmpty() && !allVideos.isEmpty()) {
                    changed = scannedV.get(0).id != allVideos.get(0).id;
                }

                if (changed || (allVideos.isEmpty() && !scannedV.isEmpty())) {
                    MediaCache.saveVideos(this, scannedV);
                    mainHandler.post(() -> rebuildLists(scannedV));
                }
            } finally {
                bgSyncRunning = false;
            }
        });
    }

    private void rebuildLists(List<VideoItem> videos) {
        allVideos.clear();
        allVideos.addAll(videos);

        Map<String, FolderGroup> vMap = new LinkedHashMap<>();
        for (VideoItem item : allVideos) {
            FolderGroup fg = vMap.get(item.folderName);
            if (fg == null) {
                fg = new FolderGroup(item.folderName);
                vMap.put(item.folderName, fg);
            }
            fg.videos.add(item);
            fg.totalBytes += item.sizeBytes;
        }
        videoFolders.clear();
        videoFolders.addAll(vMap.values());

        applyFilter();
    }

    private List<VideoItem> scanVideosInternal() {
        List<VideoItem> scanned = new ArrayList<>();
        String[] projection = new String[]{
                MediaStore.Video.Media._ID,
                MediaStore.Video.Media.DISPLAY_NAME,
                MediaStore.Video.Media.DATA,
                MediaStore.Video.Media.DURATION,
                MediaStore.Video.Media.SIZE,
                MediaStore.Video.Media.WIDTH,
                MediaStore.Video.Media.HEIGHT,
                "bucket_display_name"
        };
        String sortOrder = MediaStore.Video.Media.DATE_MODIFIED + " DESC";
        try (Cursor cursor = getContentResolver().query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI, projection, null, null, sortOrder)) {
            if (cursor != null) {
                int cId = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID);
                int cName = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME);
                int cData = cursor.getColumnIndex(MediaStore.Video.Media.DATA);
                int cDur = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION);
                int cSize = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE);
                int cW = cursor.getColumnIndex(MediaStore.Video.Media.WIDTH);
                int cH = cursor.getColumnIndex(MediaStore.Video.Media.HEIGHT);
                int cBucket = cursor.getColumnIndex("bucket_display_name");

                while (cursor.moveToNext()) {
                    long id = cursor.getLong(cId);
                    String title = cursor.getString(cName);
                    String path = cData >= 0 ? cursor.getString(cData) : null;
                    long dur = cursor.getLong(cDur);
                    long size = cursor.getLong(cSize);
                    int w = cW >= 0 ? cursor.getInt(cW) : 0;
                    int h = cH >= 0 ? cursor.getInt(cH) : 0;
                    String folder = cBucket >= 0 ? cursor.getString(cBucket) : null;
                    if ((folder == null || folder.isEmpty()) && path != null) {
                        File parent = new File(path).getParentFile();
                        folder = parent != null ? parent.getName() : "Storage";
                    }
                    if (folder == null || folder.isEmpty()) folder = "Internal Storage";
                    Uri uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id);
                    String badge = extBadge(path != null ? path : title, "VIDEO");
                    scanned.add(new VideoItem(id, title != null ? title : "Video", path, folder, uri, dur, size, w, h, badge));
                }
            }
        } catch (Throwable ignored) {}
        return scanned;
    }


    private static String extBadge(String name, String fallback) {
        if (name == null) return fallback;
        int dot = name.lastIndexOf('.');
        if (dot > 0 && dot < name.length() - 1) {
            return name.substring(dot + 1).toUpperCase(Locale.US);
        }
        return fallback;
    }

    private void applyFilter() {
        String q = etSearch.getText() != null ? etSearch.getText().toString().trim().toLowerCase(Locale.US) : "";

        if (selectedFolderName == null) {
            folderNavBar.setVisibility(View.GONE);
            filteredFolders.clear();
            for (FolderGroup fg : videoFolders) {
                if (q.isEmpty() || fg.name.toLowerCase(Locale.US).contains(q)) {
                    filteredFolders.add(fg);
                }
            }
            adapter.notifyDataSetChanged();
            updateEmptyState(filteredFolders.isEmpty());
        } else {
            folderNavBar.setVisibility(View.VISIBLE);
            tvCurrentFolder.setText("/ " + selectedFolderName);
            filteredVideos.clear();
            for (VideoItem item : allVideos) {
                if (!selectedFolderName.equals(item.folderName)) continue;
                if (q.isEmpty() || item.title.toLowerCase(Locale.US).contains(q)) {
                    filteredVideos.add(item);
                }
            }
            adapter.notifyDataSetChanged();
            updateEmptyState(filteredVideos.isEmpty());
        }
    }

    private void updateEmptyState(boolean empty) {
        emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
        lvVideos.setVisibility(empty ? View.GONE : View.VISIBLE);
    }


    private void launchVideoPlayer(int index) {
        ArrayList<String> uris = new ArrayList<>();
        ArrayList<String> titles = new ArrayList<>();
        for (VideoItem item : filteredVideos) {
            uris.add(item.uri.toString());
            titles.add(item.title);
        }
        Intent intent = new Intent(this, PlayerActivity.class);
        intent.putStringArrayListExtra(PlayerActivity.EXTRA_URI_LIST, uris);
        intent.putStringArrayListExtra(PlayerActivity.EXTRA_TITLE_LIST, titles);
        intent.putExtra(PlayerActivity.EXTRA_INDEX, index);
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, 0);
    }

    private static String formatDuration(long ms) {
        if (ms <= 0) return "00:00";
        long totalSec = ms / 1000;
        long h = totalSec / 3600;
        long m = (totalSec % 3600) / 60;
        long s = totalSec % 60;
        if (h > 0) return String.format(Locale.US, "%d:%02d:%02d", h, m, s);
        return String.format(Locale.US, "%02d:%02d", m, s);
    }

    private static String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        double kb = bytes / 1024.0;
        if (kb < 1024) return String.format(Locale.US, "%.0f KB", kb);
        double mb = kb / 1024.0;
        if (mb < 1024) return String.format(Locale.US, "%.1f MB", mb);
        return String.format(Locale.US, "%.2f GB", mb / 1024.0);
    }

    private class BrowserAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            if (selectedFolderName == null) return filteredFolders.size();
            return filteredVideos.size();
        }

        @Override
        public Object getItem(int position) {
            if (selectedFolderName == null) return filteredFolders.get(position);
            return filteredVideos.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            ViewHolder vh;
            if (convertView == null) {
                convertView = LayoutInflater.from(MainActivity.this).inflate(R.layout.item_video, parent, false);
                vh = new ViewHolder(convertView);
                convertView.setTag(vh);
            } else {
                vh = (ViewHolder) convertView.getTag();
            }

            ThemeManager.ThemeSpec theme = ThemeManager.getSpec(MainActivity.this);
            vh.card.setBackgroundColor(Color.TRANSPARENT);
            vh.tvTitle.setTextColor(theme.textPrimary);
            vh.tvMeta.setTextColor(theme.textSecondary);

            float d = getResources().getDisplayMetrics().density;
            final float cornerRadiusDp = (selectedFolderName == null) ? 14f : 6f;
            vh.thumbFrame.setClipToOutline(true);
            vh.thumbFrame.setOutlineProvider(new ViewOutlineProvider() {
                @Override
                public void getOutline(View view, Outline outline) {
                    outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), cornerRadiusDp * d);
                }
            });

            if (selectedFolderName == null) {
                FolderGroup fg = filteredFolders.get(position);
                vh.thumbFrame.setBackground(ThemeManager.makePillDrawable(
                        MainActivity.this, theme.bgCard, Color.TRANSPARENT, 14f));
                vh.ivThumb.setTag(null);
                vh.ivThumb.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                vh.ivThumb.setPadding(22, 12, 22, 12);
                ThemeIconFactory.setThemedIcon(vh.ivThumb, ThemeIconFactory.IconType.FOLDER, theme, false);
                vh.tvDuration.setVisibility(View.GONE);
                vh.tvTitle.setText(fg.name);
                vh.tvCodecBadge.setText("FOLDER");
                vh.tvCodecBadge.setBackground(ThemeManager.makePillDrawable(
                        MainActivity.this, theme.accentSecondary, Color.TRANSPARENT, 4f));
                int count = fg.videos.size();
                String unit = (count == 1 ? " video" : " videos");
                vh.tvMeta.setText(count + unit + " • " + formatSize(fg.totalBytes));
            } else {
                VideoItem item = filteredVideos.get(position);
                vh.thumbFrame.setBackground(ThemeManager.makePillDrawable(
                        MainActivity.this, 0xFF0B0E14, Color.TRANSPARENT, 6f));
                vh.ivThumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
                vh.ivThumb.setPadding(0, 0, 0, 0);
                vh.tvDuration.setVisibility(View.VISIBLE);
                vh.tvDuration.setText(formatDuration(item.durationMs));
                vh.tvTitle.setText(item.title);
                vh.tvCodecBadge.setText(item.containerBadge);
                vh.tvCodecBadge.setBackground(ThemeManager.makePillDrawable(
                        MainActivity.this, theme.accentPrimary, Color.TRANSPARENT, 4f));

                String res = (item.width > 0 && item.height > 0) ? (item.width + "x" + item.height + " • ") : "";
                vh.tvMeta.setText(res + formatSize(item.sizeBytes));

                vh.ivThumb.setTag(item.id);
                Bitmap cached = thumbCache.get(item.id);
                if (cached != null) {
                    vh.ivThumb.setImageBitmap(cached);
                } else {
                    vh.ivThumb.setImageBitmap(null);
                    ioPool.execute(() -> {
                        Bitmap thumb = loadThumb(item);
                        if (thumb != null) {
                            thumbCache.put(item.id, thumb);
                            mainHandler.post(() -> {
                                Object tag = vh.ivThumb.getTag();
                                if (tag instanceof Long && ((Long) tag) == item.id) {
                                    vh.ivThumb.setImageBitmap(thumb);
                                }
                            });
                        }
                    });
                }
            }
            return convertView;
        }

        private Bitmap loadThumb(VideoItem item) {
            try {
                Bitmap b = MediaStore.Video.Thumbnails.getThumbnail(
                        getContentResolver(), item.id, MediaStore.Video.Thumbnails.MINI_KIND, null);
                if (b != null) return b;
                if (item.path != null) {
                    return ThumbnailUtils.createVideoThumbnail(
                            item.path, MediaStore.Images.Thumbnails.MINI_KIND);
                }
            } catch (Throwable ignored) {}
            return null;
        }
    }

    private static class ViewHolder {
        final LinearLayout card;
        final View thumbFrame;
        final ImageView ivThumb;
        final TextView tvDuration;
        final TextView tvTitle;
        final TextView tvCodecBadge;
        final TextView tvMeta;

        ViewHolder(View v) {
            card = v.findViewById(R.id.item_card);
            thumbFrame = v.findViewById(R.id.thumb_frame);
            ivThumb = v.findViewById(R.id.iv_thumb);
            tvDuration = v.findViewById(R.id.tv_duration);
            tvTitle = v.findViewById(R.id.tv_title);
            tvCodecBadge = v.findViewById(R.id.tv_codec_badge);
            tvMeta = v.findViewById(R.id.tv_meta);
        }
    }
}
