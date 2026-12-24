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
import android.media.MediaScannerConnection;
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
import android.widget.GridView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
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
    private static final int REQ_DELETE_MEDIA = 1003;
    private static final String PERM_READ_MEDIA_VIDEO = "android.permission.READ_MEDIA_VIDEO";

    private static class FolderGroup {
        final String name;
        String folderPath = "";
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
    private LinearLayout viewIconBar;
    private LinearLayout actionBottomBar;
    private LinearLayout actionButtonsRow;
    private TextView btnBackFolders;
    private TextView tvCurrentFolder;
    private TextView tvSelectionTitle;
    private TextView btnSelectionClose;
    private ImageView ivAppLogo;
    private ImageButton btnViewOptions;
    private ImageButton btnModeList;
    private ImageButton btnModeGrid;
    private TextView btnSizeS;
    private TextView btnSizeM;
    private TextView btnSizeL;
    private ImageButton btnSearchToggle;
    private ImageButton btnSettings;
    private EditText etSearch;
    private TextView btnRefresh;
    private GridView lvVideos;
    private LinearLayout emptyView;
    private TextView tvEmptyTitle;
    private TextView tvEmptySub;
    private Button btnGrantOrOpen;

    private final List<VideoItem> allVideos = new ArrayList<>();
    private final List<FolderGroup> videoFolders = new ArrayList<>();
    private final List<FolderGroup> filteredFolders = new ArrayList<>();
    private final List<VideoItem> filteredVideos = new ArrayList<>();
    private final List<Long> pendingDeleteIds = new ArrayList<>();

    private String selectedFolderName = null;
    private boolean searchExpanded = false;
    private boolean viewBarExpanded = false;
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
        if (actionBottomBar.getVisibility() == View.VISIBLE) {
            hideActionBottomBar();
        } else if (selectedFolderName != null) {
            transitionFolderOrItems(null);
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        unregisterBackBarCallback();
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
        viewIconBar = findViewById(R.id.view_icon_bar);
        actionBottomBar = findViewById(R.id.action_bottom_bar);
        actionButtonsRow = findViewById(R.id.action_buttons_row);
        btnBackFolders = findViewById(R.id.btn_back_folders);
        tvCurrentFolder = findViewById(R.id.tv_current_folder);
        tvSelectionTitle = findViewById(R.id.tv_selection_title);
        btnSelectionClose = findViewById(R.id.btn_selection_close);
        ivAppLogo = findViewById(R.id.btn_app_logo);
        btnViewOptions = findViewById(R.id.btn_view_options);
        btnModeList = findViewById(R.id.btn_mode_list);
        btnModeGrid = findViewById(R.id.btn_mode_grid);
        btnSizeS = findViewById(R.id.btn_size_s);
        btnSizeM = findViewById(R.id.btn_size_m);
        btnSizeL = findViewById(R.id.btn_size_l);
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
        AnimUtils.attachTouchBounce(ivAppLogo, btnViewOptions, btnModeList, btnModeGrid,
                btnSizeS, btnSizeM, btnSizeL, btnSearchToggle, btnSettings, btnRefresh,
                btnGrantOrOpen, btnSelectionClose);
    }

    private void applyTheme() {
        ThemeManager.ThemeSpec theme = ThemeManager.getSpec(this);
        mainRoot.setBackgroundColor(theme.bgPrimary);
        mainToolbar.setBackgroundColor(theme.bgToolbar);
        viewIconBar.setBackgroundColor(theme.bgToolbar);
        actionBottomBar.setBackgroundColor(theme.bgToolbar);
        searchContainer.setBackground(ThemeManager.makePillDrawable(
                this, theme.bgCard, Color.TRANSPARENT, 22f));
        etSearch.setTextColor(theme.textPrimary);
        etSearch.setHintTextColor(theme.textSecondary);
        btnRefresh.setTextColor(theme.accentPrimary);
        btnBackFolders.setTextColor(theme.accentPrimary);
        tvCurrentFolder.setTextColor(theme.textPrimary);
        tvSelectionTitle.setTextColor(theme.textPrimary);
        btnSelectionClose.setTextColor(theme.accentPrimary);

        tvEmptyTitle.setTextColor(theme.textPrimary);
        tvEmptySub.setTextColor(theme.textSecondary);
        btnGrantOrOpen.setBackground(ThemeManager.makePillDrawable(
                this, theme.accentPrimary, Color.TRANSPARENT, theme.cornerDp));
        btnGrantOrOpen.setTextColor(Color.WHITE);

        ThemeIconFactory.setThemedIcon(ivAppLogo, ThemeIconFactory.IconType.LOGO, theme, false);
        ThemeIconFactory.setThemedIcon(btnModeList, ThemeIconFactory.IconType.VIEW_LIST, theme, false);
        ThemeIconFactory.setThemedIcon(btnModeGrid, ThemeIconFactory.IconType.VIEW_GRID, theme, false);
        ThemeIconFactory.setThemedIcon(btnSearchToggle, ThemeIconFactory.IconType.SEARCH, theme, false);
        ThemeIconFactory.setThemedIcon(btnSettings, ThemeIconFactory.IconType.SETTINGS, theme, false);

        if (getWindow() != null) {
            getWindow().setStatusBarColor(theme.bgToolbar);
            getWindow().setNavigationBarColor(theme.bgToolbar);
        }
        applyViewLayoutSettings();
    }

    private void applyViewLayoutSettings() {
        ThemeManager.ThemeSpec theme = ThemeManager.getSpec(this);
        boolean grid = ThemeManager.isGridMode(this);
        int fSize = ThemeManager.getFolderSize(this);
        ThemeIconFactory.setThemedIcon(btnViewOptions,
                grid ? ThemeIconFactory.IconType.VIEW_GRID : ThemeIconFactory.IconType.VIEW_LIST, theme, false);

        btnModeList.setBackground(ThemeManager.makePillDrawable(
                this, !grid ? theme.accentPrimary : theme.bgCard, Color.TRANSPARENT, 12f));
        btnModeGrid.setBackground(ThemeManager.makePillDrawable(
                this, grid ? theme.accentPrimary : theme.bgCard, Color.TRANSPARENT, 12f));

        TextView[] szBtns = {btnSizeS, btnSizeM, btnSizeL};
        for (int i = 0; i < 3; i++) {
            boolean active = (fSize == i);
            szBtns[i].setBackground(ThemeManager.makePillDrawable(
                    this, active ? theme.accentPrimary : theme.bgCard, Color.TRANSPARENT, 10f));
            szBtns[i].setTextColor(active ? Color.WHITE : theme.textSecondary);
        }

        if (grid) {
            lvVideos.setNumColumns(fSize == 0 ? 3 : 2);
        } else {
            lvVideos.setNumColumns(1);
        }
        adapter.notifyDataSetChanged();
    }

    private void setupListeners() {
        btnViewOptions.setOnClickListener(v -> {
            viewBarExpanded = !viewBarExpanded;
            AnimUtils.animateVisibility(viewIconBar, viewBarExpanded, 16f);
        });
        btnModeList.setOnClickListener(v -> {
            ThemeManager.setGridMode(this, false);
            applyViewLayoutSettings();
        });
        btnModeGrid.setOnClickListener(v -> {
            ThemeManager.setGridMode(this, true);
            applyViewLayoutSettings();
        });
        btnSizeS.setOnClickListener(v -> {
            ThemeManager.setFolderSize(this, 0);
            applyViewLayoutSettings();
        });
        btnSizeM.setOnClickListener(v -> {
            ThemeManager.setFolderSize(this, 1);
            applyViewLayoutSettings();
        });
        btnSizeL.setOnClickListener(v -> {
            ThemeManager.setFolderSize(this, 2);
            applyViewLayoutSettings();
        });
        btnSelectionClose.setOnClickListener(v -> hideActionBottomBar());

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
            hideActionBottomBar();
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
            hideActionBottomBar();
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

        lvVideos.setOnItemLongClickListener((parent, view, position, id) -> {
            if (selectedFolderName == null) {
                if (position >= 0 && position < filteredFolders.size()) {
                    showFolderLongPressDialog(filteredFolders.get(position));
                    return true;
                }
            } else {
                if (position >= 0 && position < filteredVideos.size()) {
                    showVideoLongPressDialog(filteredVideos.get(position));
                    return true;
                }
            }
            return false;
        });
    }

    private void transitionFolderOrItems(String targetFolder) {
        hideActionBottomBar();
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
        } else if (requestCode == REQ_DELETE_MEDIA && resultCode == RESULT_OK && !pendingDeleteIds.isEmpty()) {
            List<VideoItem> updated = new ArrayList<>();
            for (VideoItem v : allVideos) {
                if (!pendingDeleteIds.contains(v.id)) updated.add(v);
            }
            pendingDeleteIds.clear();
            MediaCache.saveVideos(this, updated);
            rebuildLists(updated);
            Toast.makeText(this, "Deleted successfully", Toast.LENGTH_SHORT).show();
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
                if (item.path != null) {
                    File pf = new File(item.path).getParentFile();
                    if (pf != null) fg.folderPath = pf.getAbsolutePath();
                }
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

    private Object backInvokedCallbackObj = null;

    private void showActionBottomBar() {
        registerBackBarCallback();
        AnimUtils.animateVisibility(actionBottomBar, true, 24f);
    }

    private void hideActionBottomBar() {
        unregisterBackBarCallback();
        if (actionBottomBar != null && actionBottomBar.getVisibility() == View.VISIBLE) {
            AnimUtils.animateVisibility(actionBottomBar, false, 24f);
        }
    }

    private void registerBackBarCallback() {
        if (Build.VERSION.SDK_INT < 33 || backInvokedCallbackObj != null) return;
        try {
            Class<?> cbClass = Class.forName("android.window.OnBackInvokedCallback");
            Object cb = java.lang.reflect.Proxy.newProxyInstance(
                    cbClass.getClassLoader(),
                    new Class<?>[]{cbClass},
                    (proxy, method, args) -> {
                        if ("onBackInvoked".equals(method.getName())) {
                            mainHandler.post(this::hideActionBottomBar);
                        }
                        return null;
                    });
            Object dispatcher = Activity.class.getMethod("getOnBackInvokedDispatcher").invoke(this);
            if (dispatcher != null) {
                dispatcher.getClass()
                        .getMethod("registerOnBackInvokedCallback", int.class, cbClass)
                        .invoke(dispatcher, 0, cb);
                backInvokedCallbackObj = cb;
            }
        } catch (Throwable ignored) {}
    }

    private void unregisterBackBarCallback() {
        if (Build.VERSION.SDK_INT < 33 || backInvokedCallbackObj == null) return;
        try {
            Class<?> cbClass = Class.forName("android.window.OnBackInvokedCallback");
            Object dispatcher = Activity.class.getMethod("getOnBackInvokedDispatcher").invoke(this);
            if (dispatcher != null) {
                dispatcher.getClass()
                        .getMethod("unregisterOnBackInvokedCallback", cbClass)
                        .invoke(dispatcher, backInvokedCallbackObj);
            }
        } catch (Throwable ignored) {}
        backInvokedCallbackObj = null;
    }

    private void addActionChip(String label, ThemeIconFactory.IconType iconType, int bgColor, Runnable onClick) {
        ThemeManager.ThemeSpec theme = ThemeManager.getSpec(this);
        float d = getResources().getDisplayMetrics().density;

        LinearLayout chip = new LinearLayout(this);
        chip.setOrientation(LinearLayout.VERTICAL);
        chip.setGravity(Gravity.CENTER);
        chip.setPadding((int) (12 * d), (int) (8 * d), (int) (12 * d), (int) (8 * d));
        chip.setBackground(ThemeManager.makePillDrawable(this, bgColor, 0x22FFFFFF, 14f));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = (int) (8 * d);
        chip.setLayoutParams(lp);
        chip.setMinimumWidth((int) (64 * d));

        ImageView iv = new ImageView(this);
        LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams((int) (22 * d), (int) (22 * d));
        iv.setLayoutParams(iLp);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        ThemeIconFactory.setThemedIcon(iv, iconType, theme, false);
        chip.addView(iv);

        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(10.5f);
        tv.setTypeface(null, android.graphics.Typeface.BOLD);
        tv.setPadding(0, (int) (3 * d), 0, 0);
        chip.addView(tv);

        AnimUtils.attachTouchBounce(chip);
        chip.setOnClickListener(v -> {
            hideActionBottomBar();
            onClick.run();
        });
        actionButtonsRow.addView(chip);
    }

    private void showFolderLongPressDialog(FolderGroup fg) {
        ThemeManager.ThemeSpec theme = ThemeManager.getSpec(this);
        tvSelectionTitle.setText("Folder: " + fg.name + " (" + fg.videos.size() + ")");
        actionButtonsRow.removeAllViews();

        addActionChip("Open", ThemeIconFactory.IconType.FOLDER, theme.accentPrimary,
                () -> transitionFolderOrItems(fg.name));
        addActionChip("Play All", ThemeIconFactory.IconType.PLAY, theme.accentSecondary, () -> {
            if (!fg.videos.isEmpty()) {
                ArrayList<String> uris = new ArrayList<>();
                ArrayList<String> titles = new ArrayList<>();
                for (VideoItem v : fg.videos) {
                    uris.add(v.uri.toString());
                    titles.add(v.title);
                }
                Intent intent = new Intent(this, PlayerActivity.class);
                intent.putStringArrayListExtra(PlayerActivity.EXTRA_URI_LIST, uris);
                intent.putStringArrayListExtra(PlayerActivity.EXTRA_TITLE_LIST, titles);
                intent.putExtra(PlayerActivity.EXTRA_INDEX, 0);
                startActivity(intent);
                overridePendingTransition(android.R.anim.fade_in, 0);
            }
        });
        addActionChip("Rename", ThemeIconFactory.IconType.RENAME, theme.bgCard,
                () -> showRenameFolderDialog(fg));
        addActionChip("Info", ThemeIconFactory.IconType.INFO, theme.bgCard, () -> {
            String info = "Folder: " + fg.name + "\n\n"
                    + "Videos: " + fg.videos.size() + "\n"
                    + "Total Size: " + formatSize(fg.totalBytes) + "\n"
                    + "Path: " + (fg.folderPath.isEmpty() ? "Internal Storage" : fg.folderPath);
            ThemeManager.showRoundedTextDialog(this, "Folder Info", info);
        });
        addActionChip("Delete", ThemeIconFactory.IconType.DELETE, 0xFFB91C1C,
                () -> performDeleteFolder(fg));

        showActionBottomBar();
    }

    private void showVideoLongPressDialog(VideoItem item) {
        ThemeManager.ThemeSpec theme = ThemeManager.getSpec(this);
        tvSelectionTitle.setText(item.title);
        actionButtonsRow.removeAllViews();

        addActionChip("Play", ThemeIconFactory.IconType.PLAY, theme.accentPrimary, () -> {
            int idx = filteredVideos.indexOf(item);
            if (idx >= 0) launchVideoPlayer(idx);
        });
        addActionChip("Move", ThemeIconFactory.IconType.MOVE, theme.bgCard,
                () -> showFolderPickerAndCopyOrMove(item, true));
        addActionChip("Copy", ThemeIconFactory.IconType.COPY, theme.bgCard,
                () -> showFolderPickerAndCopyOrMove(item, false));
        addActionChip("Rename", ThemeIconFactory.IconType.RENAME, theme.bgCard,
                () -> showRenameVideoDialog(item));
        addActionChip("Share", ThemeIconFactory.IconType.SHARE, theme.accentSecondary,
                () -> shareVideoItem(item));
        addActionChip("Info", ThemeIconFactory.IconType.INFO, theme.bgCard, () -> {
            String dims = (item.width > 0 && item.height > 0) ? (item.width + " × " + item.height) : "Unknown";
            String info = "Title: " + item.title + "\n\n"
                    + "Dimensions: " + dims + "\n"
                    + "Size: " + formatSize(item.sizeBytes) + "\n"
                    + "Source Folder: " + item.folderName + "\n"
                    + "Duration: " + formatDuration(item.durationMs) + "\n"
                    + "Format: " + item.containerBadge + "\n"
                    + "Path: " + (item.path != null ? item.path : item.uri.toString());
            ThemeManager.showRoundedTextDialog(this, "Video Info", info);
        });
        addActionChip("Delete", ThemeIconFactory.IconType.DELETE, 0xFFB91C1C,
                () -> performDeleteVideo(item));

        showActionBottomBar();
    }

    private void shareVideoItem(VideoItem item) {
        try {
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("video/*");
            share.putExtra(Intent.EXTRA_STREAM, item.uri);
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(share, "Share " + item.title));
        } catch (Throwable t) {
            Toast.makeText(this, "Cannot share this video", Toast.LENGTH_SHORT).show();
        }
    }

    private void showRenameVideoDialog(VideoItem item) {
        if (item.path == null) {
            Toast.makeText(this, "Rename not supported for this URI", Toast.LENGTH_SHORT).show();
            return;
        }
        showTextInputDialog("Rename Video", item.title, newName -> {
            ioPool.execute(() -> {
                File src = new File(item.path);
                File dst = new File(src.getParentFile(), newName);
                boolean ok = src.renameTo(dst);
                mainHandler.post(() -> {
                    if (ok) {
                        MediaScannerConnection.scanFile(this,
                                new String[]{dst.getAbsolutePath()}, null, (p, u) -> scheduleBackgroundSync());
                        Toast.makeText(this, "Renamed to " + newName, Toast.LENGTH_SHORT).show();
                        scheduleBackgroundSync();
                    } else {
                        Toast.makeText(this, "Could not rename video", Toast.LENGTH_SHORT).show();
                    }
                });
            });
        });
    }

    private void showRenameFolderDialog(FolderGroup fg) {
        if (fg.folderPath.isEmpty()) {
            Toast.makeText(this, "Cannot rename root folder", Toast.LENGTH_SHORT).show();
            return;
        }
        showTextInputDialog("Rename Folder", fg.name, newName -> {
            ioPool.execute(() -> {
                File src = new File(fg.folderPath);
                File dst = new File(src.getParentFile(), newName);
                boolean ok = src.renameTo(dst);
                mainHandler.post(() -> {
                    if (ok) {
                        Toast.makeText(this, "Folder renamed to " + newName, Toast.LENGTH_SHORT).show();
                        scheduleBackgroundSync();
                    } else {
                        Toast.makeText(this, "Could not rename folder", Toast.LENGTH_SHORT).show();
                    }
                });
            });
        });
    }

    private interface TextInputCallback {
        void onSubmit(String text);
    }

    private void showTextInputDialog(String heading, String initial, TextInputCallback cb) {
        ThemeManager.ThemeSpec spec = ThemeManager.getSpec(this);
        float d = getResources().getDisplayMetrics().density;
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20 * d);
        container.setPadding(pad, pad, pad, pad);
        container.setBackground(ThemeManager.makePillDrawable(
                this, spec.bgToolbar, (spec.accentPrimary & 0x00FFFFFF) | 0x80000000, 24f));

        TextView title = new TextView(this);
        title.setText(heading);
        title.setTextColor(spec.textPrimary);
        title.setTextSize(17f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        container.addView(title);

        EditText et = new EditText(this);
        et.setText(initial);
        et.setTextColor(spec.textPrimary);
        et.setPadding((int) (12 * d), (int) (10 * d), (int) (12 * d), (int) (10 * d));
        LinearLayout.LayoutParams eLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        eLp.topMargin = (int) (12 * d);
        et.setLayoutParams(eLp);
        et.setBackground(ThemeManager.makePillDrawable(this, spec.bgCard, 0x33FFFFFF, 14f));
        container.addView(et);

        TextView btnOk = new TextView(this);
        btnOk.setText("Save");
        btnOk.setTextColor(Color.WHITE);
        btnOk.setTextSize(14f);
        btnOk.setTypeface(null, android.graphics.Typeface.BOLD);
        btnOk.setGravity(Gravity.CENTER);
        btnOk.setPadding(0, (int) (11 * d), 0, (int) (11 * d));
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bLp.topMargin = (int) (12 * d);
        btnOk.setLayoutParams(bLp);
        btnOk.setBackground(ThemeManager.makePillDrawable(this, spec.accentPrimary, Color.TRANSPARENT, 16f));
        btnOk.setOnClickListener(v -> {
            String val = et.getText().toString().trim();
            if (val.isEmpty()) return;
            dialog.dismiss();
            cb.onSubmit(val);
        });
        container.addView(btnOk);

        dialog.setContentView(container);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setLayout(Math.round(getResources().getDisplayMetrics().widthPixels * 0.84f),
                    LinearLayout.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }

    private void showFolderPickerAndCopyOrMove(VideoItem item, boolean move) {
        List<FolderGroup> targets = new ArrayList<>();
        for (FolderGroup fg : videoFolders) {
            if (!fg.folderPath.isEmpty() && !fg.name.equals(item.folderName)) {
                targets.add(fg);
            }
        }
        String[] opts = new String[targets.size() + 1];
        for (int i = 0; i < targets.size(); i++) {
            opts[i] = targets.get(i).name + " (" + targets.get(i).folderPath + ")";
        }
        opts[targets.size()] = "+ Create New Folder...";

        ThemeManager.showRoundedChoiceDialog(this,
                (move ? "Move to Folder" : "Copy to Folder"), opts, 0, idx -> {
                    if (idx < targets.size()) {
                        performCopyOrMove(item, new File(targets.get(idx).folderPath), move);
                    } else {
                        showCreateFolderDialog(item, move);
                    }
                });
    }

    private void showCreateFolderDialog(VideoItem item, boolean move) {
        ThemeManager.ThemeSpec spec = ThemeManager.getSpec(this);
        float d = getResources().getDisplayMetrics().density;
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20 * d);
        container.setPadding(pad, pad, pad, pad);
        container.setBackground(ThemeManager.makePillDrawable(
                this, spec.bgToolbar, (spec.accentPrimary & 0x00FFFFFF) | 0x80000000, 24f));

        TextView title = new TextView(this);
        title.setText("New Folder Name");
        title.setTextColor(spec.textPrimary);
        title.setTextSize(17f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        container.addView(title);

        EditText et = new EditText(this);
        et.setHint("e.g. Movies");
        et.setTextColor(spec.textPrimary);
        et.setHintTextColor(spec.textSecondary);
        et.setPadding((int) (12 * d), (int) (10 * d), (int) (12 * d), (int) (10 * d));
        LinearLayout.LayoutParams eLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        eLp.topMargin = (int) (12 * d);
        et.setLayoutParams(eLp);
        et.setBackground(ThemeManager.makePillDrawable(this, spec.bgCard, 0x33FFFFFF, 14f));
        container.addView(et);

        TextView btnOk = new TextView(this);
        btnOk.setText(move ? "Move Here" : "Copy Here");
        btnOk.setTextColor(Color.WHITE);
        btnOk.setTextSize(14f);
        btnOk.setTypeface(null, android.graphics.Typeface.BOLD);
        btnOk.setGravity(Gravity.CENTER);
        btnOk.setPadding(0, (int) (11 * d), 0, (int) (11 * d));
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bLp.topMargin = (int) (12 * d);
        btnOk.setLayoutParams(bLp);
        btnOk.setBackground(ThemeManager.makePillDrawable(this, spec.accentPrimary, Color.TRANSPARENT, 16f));
        btnOk.setOnClickListener(v -> {
            String name = et.getText().toString().trim();
            if (name.isEmpty()) return;
            dialog.dismiss();
            File baseDir = new File("/storage/emulated/0/Movies", name);
            if (!baseDir.exists()) baseDir.mkdirs();
            performCopyOrMove(item, baseDir, move);
        });
        container.addView(btnOk);

        dialog.setContentView(container);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setLayout(Math.round(getResources().getDisplayMetrics().widthPixels * 0.84f),
                    LinearLayout.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }

    private void performCopyOrMove(VideoItem item, File targetDir, boolean move) {
        ioPool.execute(() -> {
            boolean ok = false;
            File dest = null;
            try {
                if (!targetDir.exists()) targetDir.mkdirs();
                String fileName = item.path != null ? new File(item.path).getName() : item.title;
                dest = new File(targetDir, fileName);
                if (dest.exists()) {
                    dest = new File(targetDir, System.currentTimeMillis() + "_" + fileName);
                }
                if (move && item.path != null) {
                    File src = new File(item.path);
                    if (src.renameTo(dest)) {
                        ok = true;
                    }
                }
                if (!ok) {
                    try (InputStream in = item.path != null
                            ? new FileInputStream(new File(item.path))
                            : getContentResolver().openInputStream(item.uri);
                         OutputStream out = new FileOutputStream(dest)) {
                        if (in != null) {
                            byte[] buf = new byte[65536];
                            int len;
                            while ((len = in.read(buf)) > 0) {
                                out.write(buf, 0, len);
                            }
                            ok = true;
                        }
                    }
                    if (ok && move) {
                        if (item.path != null) new File(item.path).delete();
                        try { getContentResolver().delete(item.uri, null, null); } catch (Throwable ignored) {}
                    }
                }
            } catch (Throwable ignored) {}

            boolean finalOk = ok;
            File finalDest = dest;
            mainHandler.post(() -> {
                if (finalOk && finalDest != null) {
                    MediaScannerConnection.scanFile(this,
                            new String[]{finalDest.getAbsolutePath()}, null,
                            (p, u) -> scheduleBackgroundSync());
                    Toast.makeText(this,
                            (move ? "Moved to " : "Copied to ") + targetDir.getName(),
                            Toast.LENGTH_SHORT).show();
                    scheduleBackgroundSync();
                } else {
                    Toast.makeText(this, "Operation failed (storage permission)", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void performDeleteVideo(VideoItem item) {
        List<Uri> uris = new ArrayList<>();
        List<Long> ids = new ArrayList<>();
        List<String> paths = new ArrayList<>();
        uris.add(item.uri);
        ids.add(item.id);
        if (item.path != null) paths.add(item.path);
        requestMediaDelete(uris, ids, paths);
    }

    private void performDeleteFolder(FolderGroup fg) {
        List<Uri> uris = new ArrayList<>();
        List<Long> ids = new ArrayList<>();
        List<String> paths = new ArrayList<>();
        for (VideoItem item : fg.videos) {
            uris.add(item.uri);
            ids.add(item.id);
            if (item.path != null) paths.add(item.path);
        }
        requestMediaDelete(uris, ids, paths);
    }

    private void requestMediaDelete(List<Uri> uris, List<Long> ids, List<String> paths) {
        if (uris.isEmpty()) return;
        ioPool.execute(() -> {
            List<Uri> remainingUris = new ArrayList<>();
            List<Long> remainingIds = new ArrayList<>();
            List<Long> deletedIds = new ArrayList<>();
            android.app.PendingIntent recoverablePi = null;

            for (int i = 0; i < uris.size(); i++) {
                Uri u = uris.get(i);
                long id = ids.get(i);
                boolean d = false;
                try {
                    if (getContentResolver().delete(u, null, null) > 0) d = true;
                } catch (SecurityException se) {
                    if (Build.VERSION.SDK_INT == 29
                            && "android.app.RecoverableSecurityException".equals(se.getClass().getName())) {
                        try {
                            Object ua = se.getClass().getMethod("getUserAction").invoke(se);
                            if (ua != null) {
                                recoverablePi = (android.app.PendingIntent) ua.getClass()
                                        .getMethod("getActionIntent").invoke(ua);
                            }
                        } catch (Throwable ignored) {}
                    }
                } catch (Throwable ignored) {}
                if (!d && i < paths.size() && paths.get(i) != null) {
                    try { d = new File(paths.get(i)).delete(); } catch (Throwable ignored) {}
                }
                if (d) {
                    deletedIds.add(id);
                } else {
                    remainingUris.add(u);
                    remainingIds.add(id);
                }
            }

            if (remainingUris.isEmpty()) {
                mainHandler.post(() -> {
                    removeDeletedIdsFromUi(deletedIds);
                    Toast.makeText(this, "Deleted successfully", Toast.LENGTH_SHORT).show();
                });
                return;
            }

            if (Build.VERSION.SDK_INT >= 30) {
                try {
                    java.lang.reflect.Method m = MediaStore.class.getMethod(
                            "createDeleteRequest",
                            android.content.ContentResolver.class,
                            java.util.Collection.class);
                    android.app.PendingIntent pi = (android.app.PendingIntent) m.invoke(
                            null, getContentResolver(), remainingUris);
                    if (pi != null) {
                        pendingDeleteIds.clear();
                        pendingDeleteIds.addAll(remainingIds);
                        android.app.PendingIntent finalPi = pi;
                        mainHandler.post(() -> {
                            if (!deletedIds.isEmpty()) removeDeletedIdsFromUi(deletedIds);
                            try {
                                startIntentSenderForResult(
                                        finalPi.getIntentSender(), REQ_DELETE_MEDIA, null, 0, 0, 0);
                            } catch (Throwable t) {
                                Toast.makeText(this, "Could not open delete prompt", Toast.LENGTH_SHORT).show();
                            }
                        });
                        return;
                    }
                } catch (Throwable ignored) {}
            } else if (recoverablePi != null) {
                pendingDeleteIds.clear();
                pendingDeleteIds.addAll(remainingIds);
                android.app.PendingIntent finalPi = recoverablePi;
                mainHandler.post(() -> {
                    if (!deletedIds.isEmpty()) removeDeletedIdsFromUi(deletedIds);
                    try {
                        startIntentSenderForResult(
                                finalPi.getIntentSender(), REQ_DELETE_MEDIA, null, 0, 0, 0);
                    } catch (Throwable t) {
                        Toast.makeText(this, "Could not open delete prompt", Toast.LENGTH_SHORT).show();
                    }
                });
                return;
            }

            mainHandler.post(() -> {
                if (!deletedIds.isEmpty()) {
                    removeDeletedIdsFromUi(deletedIds);
                    Toast.makeText(this, "Deleted " + deletedIds.size() + " item(s)", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "Could not delete video", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void removeDeletedIdsFromUi(List<Long> removedIds) {
        if (removedIds.isEmpty()) return;
        List<VideoItem> updated = new ArrayList<>();
        for (VideoItem v : allVideos) {
            if (!removedIds.contains(v.id)) updated.add(v);
        }
        MediaCache.saveVideos(this, updated);
        rebuildLists(updated);
    }

    private class BrowserAdapter extends BaseAdapter {
        @Override
        public int getViewTypeCount() {
            return 2;
        }

        @Override
        public int getItemViewType(int position) {
            return ThemeManager.isGridMode(MainActivity.this) ? 1 : 0;
        }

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
            boolean grid = ThemeManager.isGridMode(MainActivity.this);
            ViewHolder vh;
            if (convertView == null) {
                convertView = LayoutInflater.from(MainActivity.this).inflate(
                        grid ? R.layout.item_video_grid : R.layout.item_video, parent, false);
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
            int fSize = ThemeManager.getFolderSize(MainActivity.this);
            ViewGroup.LayoutParams tLp = vh.thumbFrame.getLayoutParams();
            if (selectedFolderName == null) {
                if (grid) {
                    tLp.width = ViewGroup.LayoutParams.MATCH_PARENT;
                    tLp.height = Math.round((fSize == 0 ? 82 : (fSize == 1 ? 108 : 138)) * d);
                } else {
                    tLp.width = Math.round((fSize == 0 ? 72 : (fSize == 1 ? 104 : 136)) * d);
                    tLp.height = Math.round((fSize == 0 ? 48 : (fSize == 1 ? 64 : 84)) * d);
                }
            } else {
                if (grid) {
                    tLp.width = ViewGroup.LayoutParams.MATCH_PARENT;
                    tLp.height = Math.round((fSize == 0 ? 82 : (fSize == 1 ? 108 : 132)) * d);
                } else {
                    tLp.width = Math.round(104 * d);
                    tLp.height = Math.round(62 * d);
                }
            }
            vh.thumbFrame.setLayoutParams(tLp);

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
                int padPx = Math.round((fSize == 0 ? 12 : (fSize == 1 ? 18 : 24)) * d);
                vh.ivThumb.setPadding(padPx, Math.round(10 * d), padPx, Math.round(10 * d));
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
