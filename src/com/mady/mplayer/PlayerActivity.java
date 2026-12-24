package com.mady.mplayer;

import android.animation.ObjectAnimator;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RelativeLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import org.videolan.libvlc.LibVLC;
import org.videolan.libvlc.Media;
import org.videolan.libvlc.MediaPlayer;
import org.videolan.libvlc.interfaces.IVLCVout;

import java.util.ArrayList;
import java.util.Locale;

public class PlayerActivity extends Activity implements IVLCVout.OnNewVideoLayoutListener {

    public static final String EXTRA_URI_LIST = "extra_uri_list";
    public static final String EXTRA_TITLE_LIST = "extra_title_list";
    public static final String EXTRA_INDEX = "extra_index";
    public static final String EXTRA_TITLE = "extra_title";
    public static final String EXTRA_USER_AGENT = "extra_user_agent";
    public static final String EXTRA_REFERER = "extra_referer";
    public static final String EXTRA_BUFFER_MS = "extra_buffer_ms";

    private String customUserAgent = "";
    private String customReferer = "";
    private int networkBufferMs = 1500;

    private enum AspectMode {
        FIT("Fit Screen"),
        FILL("Crop / Fill"),
        RATIO_16_9("16:9"),
        RATIO_4_3("4:3"),
        STRETCH("Stretch");

        final String label;
        AspectMode(String label) { this.label = label; }
    }

    private enum EnhanceMode {
        OFF("Off", 1.0f, 1.0f, 1.0f, 1.0f),
        VIVID("Vivid HDR", 1.14f, 1.24f, 1.04f, 1.05f),
        CINEMA("Cinema Crisp", 1.18f, 1.08f, 0.98f, 1.02f),
        BRIGHT("Bright Boost", 1.08f, 1.10f, 1.18f, 1.12f);

        final String label;
        final float contrast;
        final float saturation;
        final float brightness;
        final float gamma;
        EnhanceMode(String label, float contrast, float saturation, float brightness, float gamma) {
            this.label = label;
            this.contrast = contrast;
            this.saturation = saturation;
            this.brightness = brightness;
            this.gamma = gamma;
        }
    }

    private SurfaceView videoSurface;
    private SurfaceView subtitleSurface;
    private View gestureOverlay;

    private RelativeLayout hudControls;
    private LinearLayout hudTopWrapper;
    private LinearLayout hudTopBar;
    private LinearLayout hudQuickBar;
    private LinearLayout hudBottomBar;
    private LinearLayout hudBrightness;
    private LinearLayout hudVolume;
    private LinearLayout hudCenterInfo;
    private LinearLayout screenshotToast;

    private ImageView ivHudBrightness;
    private View trackBrightness;
    private View fillBrightness;
    private TextView tvHudBrightness;
    private ImageView ivHudVolume;
    private View trackVolume;
    private View fillVolume;
    private TextView tvHudVolume;
    private TextView tvCenterPrimary;
    private TextView tvCenterSecondary;
    private ImageView ivScreenshotPreview;
    private TextView tvScreenshotLabel;
    private android.widget.FrameLayout seekPreviewCard;
    private ImageView ivSeekPreview;
    private TextView tvSeekPreviewTime;

    private ImageButton btnBack;
    private TextView tvVideoTitle;
    private TextView btnDecoderMode;
    private LinearLayout btnSpeedWrap;
    private ImageView ivSpeedTop;
    private TextView btnSpeed;
    private ImageButton btnExpandTools;
    private ImageButton btnPlayerSettings;

    private ImageButton btnAudioTrack;
    private ImageButton btnSubtitles;
    private ImageButton btnScreenshot;
    private ImageButton btnAspect;
    private ImageButton btnEnhance;
    private ImageButton btnRotate;

    private TextView tvTimeCurrent;
    private SeekBar seekBar;
    private TextView tvTimeTotal;

    private ImageButton btnLock;
    private ImageButton btnPrev;
    private ImageButton btnRew;
    private ImageButton btnPlayPause;
    private ImageButton btnFwd;
    private ImageButton btnNext;
    private ImageButton btnUnlock;

    private LibVLC libVLC;
    private MediaPlayer mediaPlayer;
    private ParcelFileDescriptor activePfd;
    private String activePreviewPath = null;
    private android.media.MediaMetadataRetriever previewRetriever = null;
    private final java.util.concurrent.ExecutorService previewPool =
            java.util.concurrent.Executors.newSingleThreadExecutor();
    private volatile long previewRequestSeq = 0;

    private ArrayList<String> uriList = new ArrayList<>();
    private ArrayList<String> titleList = new ArrayList<>();
    private int currentIndex = 0;

    private boolean useHwDecoder = true;
    private boolean isLocked = false;
    private boolean hudVisible = true;
    private boolean toolsExpanded = false;
    private boolean autoOrientedForCurrentVideo = false;
    private boolean userSeeking = false;
    private long savedResumePosMs = -1;
    private long pendingResumePromptMs = 0;
    private boolean resumePromptShownForCurrent = false;
    private boolean wasPlayingBeforePause = false;
    private boolean surfaceNeedsRebind = false;
    private long pendingTargetTimeMs = -1;
    private long pendingTargetDeadlineMs = 0;
    private ObjectAnimator seekBarAnim;
    private float currentSpeed = 1.0f;
    private long audioDelayMs = 0;
    private AspectMode aspectMode = AspectMode.FIT;
    private EnhanceMode enhanceMode = EnhanceMode.OFF;

    private int videoWidth = 0;
    private int videoHeight = 0;
    private int videoSarNum = 1;
    private int videoSarDen = 1;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private AudioManager audioManager;

    private final Runnable hideHudRunnable = () -> setHudVisible(false);
    private final Runnable progressRunnable = new Runnable() {
        @Override
        public void run() {
            updateProgressUi();
            handler.postDelayed(this, 400);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_player);

        audioManager = (AudioManager) getSystemService(AUDIO_SERVICE);

        bindViews();
        parsePlaylist(getIntent());
        initVlc();
        syncToolsForOrientation(getResources().getConfiguration().orientation, false);
        applyTheme();
        setupListeners();
        setupGestures();
        hideSystemBars();
        applyPlaybackDefaultsAndPlay();
    }

    private void applyPlaybackDefaultsAndPlay() {
        float[] speedDefaults = {0.5f, 1.0f, 1.25f, 1.5f, 2.0f};
        int sIdx = Math.max(0, Math.min(ThemeManager.getDefaultSpeedIdx(this), speedDefaults.length - 1));
        currentSpeed = speedDefaults[sIdx];
        btnSpeed.setText(String.format(Locale.US, "%.2gx", currentSpeed));

        AspectMode[] aModes = AspectMode.values();
        aspectMode = aModes[Math.max(0, Math.min(ThemeManager.getDefaultAspectIdx(this), aModes.length - 1))];

        EnhanceMode[] eModes = EnhanceMode.values();
        enhanceMode = eModes[Math.max(0, Math.min(ThemeManager.getDefaultEnhanceIdx(this), eModes.length - 1))];

        audioDelayMs = ThemeManager.getDefaultAudioDelayMs(this);

        long saved = (ThemeManager.getResumePlayback(this) && !uriList.isEmpty())
                ? ThemeManager.getSavedVideoPosition(this, uriList.get(currentIndex))
                : 0L;
        pendingResumePromptMs = saved > 3000 ? saved : 0L;
        resumePromptShownForCurrent = false;
        playCurrentIndex(0);
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyTheme();
        hideSystemBars();
        if (surfaceNeedsRebind && mediaPlayer != null) {
            reattachVlcSurfaceAndResume();
        }
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        syncToolsForOrientation(newConfig.orientation, true);
        handler.postDelayed(this::updateSurfaceLayout, 80);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        parsePlaylist(intent);
        applyPlaybackDefaultsAndPlay();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mediaPlayer != null) {
            savedResumePosMs = mediaPlayer.getTime();
            if (!uriList.isEmpty() && ThemeManager.getResumePlayback(this)) {
                ThemeManager.saveVideoPosition(this, uriList.get(currentIndex), savedResumePosMs);
            }
            wasPlayingBeforePause = mediaPlayer.isPlaying();
            if (wasPlayingBeforePause && !ThemeManager.getBgAudioPlay(this)) {
                mediaPlayer.pause();
            }
            updatePlayPauseIcon();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (mediaPlayer != null && !uriList.isEmpty() && ThemeManager.getResumePlayback(this)) {
            long pos = mediaPlayer.getTime();
            if (pos > 2000) {
                ThemeManager.saveVideoPosition(this, uriList.get(currentIndex), pos);
            }
        }
        handler.removeCallbacksAndMessages(null);
        if (previewRetriever != null) {
            try { previewRetriever.release(); } catch (Throwable ignored) {}
            previewRetriever = null;
        }
        previewPool.shutdownNow();
        releasePlayer();
    }

    private void bindViews() {
        videoSurface = findViewById(R.id.video_surface);
        subtitleSurface = findViewById(R.id.subtitle_surface);
        subtitleSurface.setZOrderMediaOverlay(true);
        subtitleSurface.getHolder().setFormat(PixelFormat.TRANSLUCENT);
        gestureOverlay = findViewById(R.id.gesture_overlay);

        hudControls = findViewById(R.id.hud_controls);
        hudTopWrapper = findViewById(R.id.hud_top_wrapper);
        hudTopBar = findViewById(R.id.hud_top_bar);
        hudQuickBar = findViewById(R.id.hud_quick_bar);
        hudBottomBar = findViewById(R.id.hud_bottom_bar);
        hudBrightness = findViewById(R.id.hud_brightness);
        hudVolume = findViewById(R.id.hud_volume);
        hudCenterInfo = findViewById(R.id.hud_center_info);
        screenshotToast = findViewById(R.id.screenshot_toast);

        ivHudBrightness = findViewById(R.id.iv_hud_brightness);
        trackBrightness = findViewById(R.id.track_brightness);
        fillBrightness = findViewById(R.id.fill_brightness);
        tvHudBrightness = findViewById(R.id.tv_hud_brightness);
        ivHudVolume = findViewById(R.id.iv_hud_volume);
        trackVolume = findViewById(R.id.track_volume);
        fillVolume = findViewById(R.id.fill_volume);
        tvHudVolume = findViewById(R.id.tv_hud_volume);
        tvCenterPrimary = findViewById(R.id.tv_center_primary);
        tvCenterSecondary = findViewById(R.id.tv_center_secondary);
        ivScreenshotPreview = findViewById(R.id.iv_screenshot_preview);
        tvScreenshotLabel = findViewById(R.id.tv_screenshot_label);
        seekPreviewCard = findViewById(R.id.seek_preview_card);
        ivSeekPreview = findViewById(R.id.iv_seek_preview);
        tvSeekPreviewTime = findViewById(R.id.tv_seek_preview_time);
        if (seekPreviewCard != null) {
            float d = getResources().getDisplayMetrics().density;
            seekPreviewCard.setBackground(ThemeManager.makePillDrawable(this, 0xE6121722, 0x44FFFFFF, 12f));
            seekPreviewCard.setClipToOutline(true);
            seekPreviewCard.setOutlineProvider(new android.view.ViewOutlineProvider() {
                @Override
                public void getOutline(View view, android.graphics.Outline outline) {
                    outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), 12f * d);
                }
            });
        }

        btnBack = findViewById(R.id.btn_back);
        tvVideoTitle = findViewById(R.id.tv_video_title);
        btnDecoderMode = findViewById(R.id.btn_decoder_mode);
        btnSpeedWrap = findViewById(R.id.btn_speed_wrap);
        ivSpeedTop = findViewById(R.id.iv_speed_top);
        btnSpeed = findViewById(R.id.btn_speed);
        btnExpandTools = findViewById(R.id.btn_expand_tools);
        btnPlayerSettings = findViewById(R.id.btn_player_settings);

        btnAudioTrack = findViewById(R.id.btn_audio_track);
        btnSubtitles = findViewById(R.id.btn_subtitles);
        btnScreenshot = findViewById(R.id.btn_screenshot);
        btnAspect = findViewById(R.id.btn_aspect);
        btnEnhance = findViewById(R.id.btn_enhance);
        btnRotate = findViewById(R.id.btn_rotate);

        tvTimeCurrent = findViewById(R.id.tv_time_current);
        seekBar = findViewById(R.id.seek_bar);
        seekBar.setMax(1000);
        tvTimeTotal = findViewById(R.id.tv_time_total);

        btnLock = findViewById(R.id.btn_lock);
        btnPrev = findViewById(R.id.btn_prev);
        btnRew = findViewById(R.id.btn_rew);
        btnPlayPause = findViewById(R.id.btn_play_pause);
        btnFwd = findViewById(R.id.btn_fwd);
        btnNext = findViewById(R.id.btn_next);
        btnUnlock = findViewById(R.id.btn_unlock);

        btnSpeed.setText(String.format(Locale.US, "%.2gx", currentSpeed));
        AnimUtils.attachTouchBounce(
                btnBack, btnDecoderMode, btnSpeedWrap, btnRotate, btnPlayerSettings,
                btnLock, btnPrev, btnRew, btnPlayPause, btnFwd, btnNext, btnExpandTools,
                btnAudioTrack, btnSubtitles, btnScreenshot, btnAspect, btnEnhance, btnUnlock
        );
    }

    private void parsePlaylist(Intent intent) {
        uriList.clear();
        titleList.clear();
        if (intent == null) return;

        customUserAgent = intent.getStringExtra(EXTRA_USER_AGENT);
        if (customUserAgent == null) customUserAgent = "";
        customReferer = intent.getStringExtra(EXTRA_REFERER);
        if (customReferer == null) customReferer = "";
        networkBufferMs = intent.getIntExtra(EXTRA_BUFFER_MS, 1500);
        if (networkBufferMs < 300) networkBufferMs = 300;

        ArrayList<String> uris = intent.getStringArrayListExtra(EXTRA_URI_LIST);
        ArrayList<String> titles = intent.getStringArrayListExtra(EXTRA_TITLE_LIST);
        if (uris != null && !uris.isEmpty()) {
            uriList.addAll(uris);
            if (titles != null && titles.size() == uris.size()) {
                titleList.addAll(titles);
            } else {
                for (String u : uris) titleList.add(Uri.parse(u).getLastPathSegment());
            }
            currentIndex = Math.max(0, Math.min(intent.getIntExtra(EXTRA_INDEX, 0), uriList.size() - 1));
        } else if (intent.getData() != null) {
            Uri data = intent.getData();
            uriList.add(data.toString());
            String t = intent.getStringExtra(EXTRA_TITLE);
            titleList.add(t != null ? t : (data.getLastPathSegment() != null ? data.getLastPathSegment() : "Video"));
            currentIndex = 0;
        }
    }

    private void initVlc() {
        useHwDecoder = ThemeManager.getHwAccelMode(this) != 3;
        ArrayList<String> options = new ArrayList<>();
        options.add("--aout=" + ThemeManager.getAudioOutputMode(this));
        options.add("--network-caching=1500");
        options.add("--file-caching=1200");
        options.add("--drop-late-frames");
        options.add("--audio-time-stretch");
        if (ThemeManager.getCodecFrameSkip(this)) {
            options.add("--skip-frames");
        }
        if (ThemeManager.getCodecDeinterlace(this)) {
            options.add("--deinterlace=1");
        }
        if (ThemeManager.getAudioPassthrough(this)) {
            options.add("--spdif");
        }
        String subEnc = ThemeManager.getSubtitleEncoding(this);
        if (subEnc != null && !subEnc.isEmpty()) {
            options.add("--subsdec-encoding=" + subEnc);
        }
        String audioLang = ThemeManager.getAudioLangPref(this);
        if (audioLang != null && !"auto".equals(audioLang)) {
            options.add("--audio-language=" + audioLang);
        }
        options.add("--video-filter=adjust");
        libVLC = new LibVLC(this, options);
        mediaPlayer = new MediaPlayer(libVLC);

        IVLCVout vout = mediaPlayer.getVLCVout();
        vout.setVideoView(videoSurface);
        vout.setSubtitlesView(subtitleSurface);
        vout.attachViews(this);

        videoSurface.getHolder().addCallback(new SurfaceHolder.Callback() {
            @Override
            public void surfaceCreated(SurfaceHolder holder) {
                if (surfaceNeedsRebind && mediaPlayer != null) {
                    reattachVlcSurfaceAndResume();
                }
            }

            @Override
            public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
                if (mediaPlayer != null && width > 0 && height > 0) {
                    IVLCVout v = mediaPlayer.getVLCVout();
                    if (v.areViewsAttached()) {
                        v.setWindowSize(width, height);
                    }
                }
                updateSurfaceLayout();
            }

            @Override
            public void surfaceDestroyed(SurfaceHolder holder) {
                if (mediaPlayer != null) {
                    surfaceNeedsRebind = true;
                    IVLCVout v = mediaPlayer.getVLCVout();
                    if (v.areViewsAttached()) {
                        v.detachViews();
                    }
                }
            }
        });

        mediaPlayer.setEventListener(event -> {
            switch (event.type) {
                case MediaPlayer.Event.Playing:
                    handler.post(() -> updatePlayPauseIcon());
                    if (pendingResumePromptMs > 3000 && !resumePromptShownForCurrent) {
                        handler.postDelayed(this::showResumePromptIfNeeded, 350);
                    }
                    break;
                case MediaPlayer.Event.Paused:
                case MediaPlayer.Event.Stopped:
                    handler.post(this::updatePlayPauseIcon);
                    break;
                case MediaPlayer.Event.EndReached:
                    handler.post(() -> {
                        if (!uriList.isEmpty()) {
                            ThemeManager.saveVideoPosition(PlayerActivity.this, uriList.get(currentIndex), 0L);
                        }
                        if (currentIndex + 1 < uriList.size()) {
                            currentIndex++;
                            playCurrentIndex(0);
                        } else {
                            updatePlayPauseIcon();
                        }
                    });
                    break;
                case MediaPlayer.Event.EncounteredError:
                    handler.post(() -> Toast.makeText(
                            PlayerActivity.this,
                            "Playback error — try switching HW/SW mode",
                            Toast.LENGTH_SHORT
                    ).show());
                    break;
            }
        });

        handler.post(progressRunnable);
    }

    private void showResumePromptIfNeeded() {
        if (pendingResumePromptMs <= 3000 || resumePromptShownForCurrent || mediaPlayer == null || isFinishing()) return;
        resumePromptShownForCurrent = true;
        long targetMs = pendingResumePromptMs;
        pendingResumePromptMs = 0;

        long total = mediaPlayer.getLength();
        if (total > 0 && targetMs >= total - 2000) return;

        if (mediaPlayer.isPlaying()) {
            mediaPlayer.pause();
        }
        String[] opts = {
                "Continue from " + formatTime(targetMs),
                "Start from Beginning"
        };
        ThemeManager.showRoundedChoiceDialog(this, "Resume Video?", opts, 0, idx -> {
            if (mediaPlayer == null) return;
            if (idx == 0) {
                mediaPlayer.setTime(targetMs);
            }
            mediaPlayer.play();
            updatePlayPauseIcon();
        });
    }

    private void reattachVlcSurfaceAndResume() {
        if (mediaPlayer == null || !videoSurface.getHolder().getSurface().isValid()) return;
        surfaceNeedsRebind = false;
        IVLCVout vout = mediaPlayer.getVLCVout();
        if (!vout.areViewsAttached()) {
            vout.setVideoView(videoSurface);
            vout.setSubtitlesView(subtitleSurface);
            vout.attachViews(this);
        }
        long resumeMs = Math.max(0, savedResumePosMs);
        mediaPlayer.stop();
        playCurrentIndex(resumeMs);
        if (!wasPlayingBeforePause) {
            handler.postDelayed(() -> {
                if (mediaPlayer != null && mediaPlayer.isPlaying()) {
                    mediaPlayer.pause();
                    updatePlayPauseIcon();
                }
            }, 350);
        }
    }

    private void releasePlayer() {
        closeActivePfd();
        if (mediaPlayer != null) {
            mediaPlayer.stop();
            mediaPlayer.getVLCVout().detachViews();
            mediaPlayer.release();
            mediaPlayer = null;
        }
        if (libVLC != null) {
            libVLC.release();
            libVLC = null;
        }
    }

    private void closeActivePfd() {
        if (activePfd != null) {
            try { activePfd.close(); } catch (Throwable ignored) {}
            activePfd = null;
        }
    }

    private void playCurrentIndex(long seekToMs) {
        if (uriList.isEmpty() || mediaPlayer == null) return;
        autoOrientedForCurrentVideo = false;
        Uri uri = Uri.parse(uriList.get(currentIndex));
        String title = titleList.get(currentIndex);
        tvVideoTitle.setText(title);

        closeActivePfd();
        activePreviewPath = null;
        if (previewRetriever != null) {
            try { previewRetriever.release(); } catch (Throwable ignored) {}
            previewRetriever = null;
        }

        String realPath = null;
        if ("file".equalsIgnoreCase(uri.getScheme())) {
            realPath = uri.getPath();
        } else if ("content".equalsIgnoreCase(uri.getScheme())) {
            try (android.database.Cursor c = getContentResolver().query(uri,
                    new String[]{android.provider.MediaStore.Video.Media.DATA},
                    null, null, null)) {
                if (c != null && c.moveToFirst()) {
                    int idx = c.getColumnIndex(android.provider.MediaStore.Video.Media.DATA);
                    if (idx >= 0) realPath = c.getString(idx);
                }
            } catch (Throwable ignored) {}
        }

        Media media = null;
        if (realPath != null && new java.io.File(realPath).canRead()) {
            activePreviewPath = realPath;
            media = new Media(libVLC, realPath);
        } else {
            try {
                if ("content".equalsIgnoreCase(uri.getScheme())) {
                    activePfd = getContentResolver().openFileDescriptor(uri, "r");
                    if (activePfd != null) {
                        media = new Media(libVLC, activePfd.getFileDescriptor());
                    }
                }
            } catch (Throwable ignored) {}
        }

        if (media == null) {
            media = new Media(libVLC, uri);
        }

        int hwMode = ThemeManager.getHwAccelMode(this);
        boolean hwEnabled = useHwDecoder && hwMode != 3;
        media.setHWDecoderEnabled(hwEnabled, hwEnabled && (hwMode == 1 || hwMode == 2));
        String scheme = uri.getScheme() != null ? uri.getScheme().toLowerCase(Locale.US) : "";
        if ("http".equals(scheme) || "https".equals(scheme) || "rtsp".equals(scheme)
                || "rtmp".equals(scheme) || "udp".equals(scheme) || "mms".equals(scheme)) {
            media.addOption(":network-caching=" + networkBufferMs);
            media.addOption(":http-reconnect");
            if ("rtsp".equals(scheme)) {
                media.addOption(":rtsp-tcp");
            }
            if (!customUserAgent.isEmpty()) {
                media.addOption(":http-user-agent=" + customUserAgent);
            }
            if (!customReferer.isEmpty()) {
                media.addOption(":http-referrer=" + customReferer);
            }
        }
        if (enhanceMode != EnhanceMode.OFF) {
            media.addOption(":video-filter=adjust");
            media.addOption(":contrast=" + enhanceMode.contrast);
            media.addOption(":saturation=" + enhanceMode.saturation);
            media.addOption(":brightness=" + enhanceMode.brightness);
            media.addOption(":gamma=" + enhanceMode.gamma);
        }
        if (mediaPlayer.isPlaying()) {
            mediaPlayer.stop();
        }
        mediaPlayer.setMedia(media);
        media.release();
        mediaPlayer.setAspectRatio(null);
        mediaPlayer.setScale(0);

        int boost = ThemeManager.getAudioVolumeBoost(this);
        if (boost != 100) {
            mediaPlayer.setVolume(boost);
        }
        int eqPreset = ThemeManager.getAudioEqPreset(this);
        if (eqPreset > 0) {
            try {
                int[] vlcPresets = {0, 12, 13, 17, 14}; // Flat, LargeHall/Bass, Techno/Cinema, Pop/Vocal, Rock
                int p = eqPreset < vlcPresets.length ? vlcPresets[eqPreset] : 0;
                mediaPlayer.setEqualizer(MediaPlayer.Equalizer.createFromPreset(p));
            } catch (Throwable ignored) {}
        }
        if (audioDelayMs != 0) {
            mediaPlayer.setAudioDelay(audioDelayMs * 1000L);
        }
        mediaPlayer.setRate(currentSpeed);
        mediaPlayer.play();
        handler.postDelayed(this::updateSurfaceLayout, 150);
        if (seekToMs > 0) {
            handler.postDelayed(() -> {
                if (mediaPlayer != null) mediaPlayer.setTime(seekToMs);
            }, 250);
        }
        updateDecoderBadge();
        scheduleHudHide();
    }

    private void applyTheme() {
        ThemeManager.ThemeSpec theme = ThemeManager.getSpec(this);

        hudTopBar.setBackgroundColor(theme.playerHudBg);
        btnPlayerSettings.setBackgroundColor(theme.playerHudBg);
        hudQuickBar.setBackgroundColor(theme.playerHudBg);
        hudBottomBar.setBackgroundColor(theme.playerHudBg);
        hudBrightness.setBackground(ThemeManager.makePillDrawable(
                this, theme.playerHudBg, theme.outlinedStyle ? theme.accentPrimary : Color.TRANSPARENT, 22f));
        hudVolume.setBackground(ThemeManager.makePillDrawable(
                this, theme.playerHudBg, theme.outlinedStyle ? theme.accentSecondary : Color.TRANSPARENT, 22f));
        trackBrightness.setBackground(ThemeManager.makePillDrawable(this, 0x33FFFFFF, Color.TRANSPARENT, 9f));
        fillBrightness.setBackground(ThemeManager.makePillDrawable(this, theme.accentSecondary, Color.TRANSPARENT, 9f));
        trackVolume.setBackground(ThemeManager.makePillDrawable(this, 0x33FFFFFF, Color.TRANSPARENT, 9f));
        fillVolume.setBackground(ThemeManager.makePillDrawable(this, theme.accentPrimary, Color.TRANSPARENT, 9f));
        hudCenterInfo.setBackground(ThemeManager.makePillDrawable(
                this, theme.playerHudBg, theme.outlinedStyle ? theme.accentPrimary : Color.TRANSPARENT, 12f));
        screenshotToast.setBackground(ThemeManager.makePillDrawable(
                this, theme.playerHudBg, theme.accentPrimary, 10f));
        btnUnlock.setBackground(ThemeManager.makePillDrawable(
                this, theme.playerHudBg, theme.accentPrimary, 24f));

        tvCenterSecondary.setTextColor(theme.accentPrimary);
        btnDecoderMode.setBackground(ThemeManager.makePillDrawable(
                this, useHwDecoder ? theme.accentPrimary : theme.accentSecondary, Color.TRANSPARENT, 6f));
        btnSpeedWrap.setBackground(ThemeManager.makePillDrawable(
                this, 0x33FFFFFF, theme.outlinedStyle ? theme.accentSecondary : Color.TRANSPARENT, 6f));

        ThemeIconFactory.setThemedIcon(btnBack, ThemeIconFactory.IconType.BACK, theme, true);
        ThemeIconFactory.setThemedIcon(ivSpeedTop, ThemeIconFactory.IconType.SPEED, theme, true);
        ThemeIconFactory.setThemedIcon(btnExpandTools,
                toolsExpanded ? ThemeIconFactory.IconType.COLLAPSE : ThemeIconFactory.IconType.EXPAND, theme, true);
        ThemeIconFactory.setThemedIcon(btnPlayerSettings, ThemeIconFactory.IconType.MORE_VERT, theme, true);

        ThemeIconFactory.setThemedIcon(btnAudioTrack, ThemeIconFactory.IconType.AUDIO, theme, true);
        ThemeIconFactory.setThemedIcon(btnSubtitles, ThemeIconFactory.IconType.SUBTITLE, theme, true);
        ThemeIconFactory.setThemedIcon(btnScreenshot, ThemeIconFactory.IconType.SCREENSHOT, theme, true);
        ThemeIconFactory.setThemedIcon(btnAspect, ThemeIconFactory.IconType.ASPECT, theme, true);
        ThemeIconFactory.setThemedIcon(btnEnhance, ThemeIconFactory.IconType.ENHANCE, theme, true);
        ThemeIconFactory.setThemedIcon(btnRotate, ThemeIconFactory.IconType.ROTATE, theme, true);

        ThemeIconFactory.setThemedIcon(btnLock, ThemeIconFactory.IconType.LOCK, theme, true);
        ThemeIconFactory.setThemedIcon(btnUnlock, ThemeIconFactory.IconType.UNLOCK, theme, true);
        ThemeIconFactory.setThemedIcon(btnPrev, ThemeIconFactory.IconType.PREV, theme, true);
        ThemeIconFactory.setThemedIcon(btnRew, ThemeIconFactory.IconType.REW, theme, true);
        ThemeIconFactory.setThemedIcon(btnFwd, ThemeIconFactory.IconType.FWD, theme, true);
        ThemeIconFactory.setThemedIcon(btnNext, ThemeIconFactory.IconType.NEXT, theme, true);

        ThemeIconFactory.setThemedIcon(ivHudBrightness, ThemeIconFactory.IconType.BRIGHTNESS, theme, true);
        ThemeIconFactory.setThemedIcon(ivHudVolume, ThemeIconFactory.IconType.VOLUME, theme, true);

        updatePlayPauseIcon();
    }

    private void updatePlayPauseIcon() {
        ThemeManager.ThemeSpec theme = ThemeManager.getSpec(this);
        boolean playing = mediaPlayer != null && mediaPlayer.isPlaying();
        ThemeIconFactory.setThemedIcon(
                btnPlayPause,
                playing ? ThemeIconFactory.IconType.PAUSE : ThemeIconFactory.IconType.PLAY,
                theme,
                true
        );
    }

    private void updateDecoderBadge() {
        ThemeManager.ThemeSpec theme = ThemeManager.getSpec(this);
        btnDecoderMode.setText(useHwDecoder ? "HW" : "SW");
        btnDecoderMode.setBackground(ThemeManager.makePillDrawable(
                this, useHwDecoder ? theme.accentPrimary : theme.accentSecondary, Color.TRANSPARENT, 6f));
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());

        btnPlayPause.setOnClickListener(v -> {
            if (mediaPlayer == null) return;
            if (mediaPlayer.isPlaying()) {
                mediaPlayer.pause();
            } else {
                mediaPlayer.play();
            }
            updatePlayPauseIcon();
            scheduleHudHide();
        });

        btnRew.setOnClickListener(v -> seekBy(-ThemeManager.getSeekStepMs(this)));
        btnFwd.setOnClickListener(v -> seekBy(ThemeManager.getSeekStepMs(this)));

        btnPrev.setOnClickListener(v -> {
            if (currentIndex > 0) {
                currentIndex--;
                playCurrentIndex(0);
            }
        });
        btnNext.setOnClickListener(v -> {
            if (currentIndex + 1 < uriList.size()) {
                currentIndex++;
                playCurrentIndex(0);
            }
        });

        btnDecoderMode.setOnClickListener(v -> {
            long pos = mediaPlayer != null ? mediaPlayer.getTime() : 0;
            useHwDecoder = !useHwDecoder;
            playCurrentIndex(pos);
            showCenterOverlay(useHwDecoder ? "HW Decoder" : "SW Decoder", "All-Codec Engine");
        });

        btnSpeedWrap.setOnClickListener(v -> showSpeedDialog());
        btnEnhance.setOnClickListener(v -> showEnhanceDialog());
        btnExpandTools.setOnClickListener(v -> {
            setToolsExpanded(!toolsExpanded, true);
            scheduleHudHide();
        });
        btnAudioTrack.setOnClickListener(v -> showTrackDialog(true));
        btnSubtitles.setOnClickListener(v -> showTrackDialog(false));
        btnScreenshot.setOnClickListener(v -> takeInbuiltScreenshot());
        btnPlayerSettings.setOnClickListener(v -> showPlayerSettingsDialog());

        btnLock.setOnClickListener(v -> {
            isLocked = true;
            setHudVisible(false);
            btnUnlock.setVisibility(View.VISIBLE);
            handler.postDelayed(() -> btnUnlock.setVisibility(View.GONE), 2500);
        });

        btnUnlock.setOnClickListener(v -> {
            isLocked = false;
            btnUnlock.setVisibility(View.GONE);
            setHudVisible(true);
        });

        btnAspect.setOnClickListener(v -> {
            AspectMode[] modes = AspectMode.values();
            aspectMode = modes[(aspectMode.ordinal() + 1) % modes.length];
            updateSurfaceLayout();
            showCenterOverlay(aspectMode.label, "Aspect Ratio");
            scheduleHudHide();
        });

        btnRotate.setOnClickListener(v -> {
            int orient = getResources().getConfiguration().orientation;
            if (orient == Configuration.ORIENTATION_LANDSCAPE) {
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
            } else {
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
            }
            scheduleHudHide();
        });

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                if (fromUser && mediaPlayer != null) {
                    long len = mediaPlayer.getLength();
                    if (len > 0) {
                        long target = (len * progress) / 1000L;
                        tvTimeCurrent.setText(formatTime(target));
                        updateSeekPreview(target);
                    }
                }
            }
            @Override
            public void onStartTrackingTouch(SeekBar sb) {
                userSeeking = true;
                handler.removeCallbacks(hideHudRunnable);
                handler.removeCallbacks(hidePreviewRunnable);
            }
            @Override
            public void onStopTrackingTouch(SeekBar sb) {
                userSeeking = false;
                if (mediaPlayer != null) {
                    long len = mediaPlayer.getLength();
                    if (len > 0) {
                        long target = (len * sb.getProgress()) / 1000L;
                        seekToExact(target, null);
                    }
                }
                handler.postDelayed(hidePreviewRunnable, 800);
                scheduleHudHide();
            }
        });
    }

    private void setupGestures() {
        GestureDetector detector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onSingleTapConfirmed(MotionEvent e) {
                if (isLocked) {
                    btnUnlock.setVisibility(View.VISIBLE);
                    handler.postDelayed(() -> btnUnlock.setVisibility(View.GONE), 2500);
                } else {
                    setHudVisible(!hudVisible);
                }
                return true;
            }

            @Override
            public boolean onDoubleTap(MotionEvent e) {
                if (isLocked) return true;
                int step = ThemeManager.getSeekStepMs(PlayerActivity.this);
                if (e.getX() < gestureOverlay.getWidth() / 2f) {
                    seekBy(-step);
                } else {
                    seekBy(step);
                }
                return true;
            }
        });

        gestureOverlay.setOnTouchListener(new View.OnTouchListener() {
            float startX, startY;
            int mode = 0; // 0=none, 1=brightness, 2=volume, 3=seek
            float startBrightness;
            int startVolume;
            long startTimeMs;
            long pendingSeekMs = -1;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                detector.onTouchEvent(event);
                if (isLocked) return true;

                float w = v.getWidth();
                float h = v.getHeight();

                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        startX = event.getX();
                        startY = event.getY();
                        mode = 0;
                        pendingSeekMs = -1;
                        WindowManager.LayoutParams lp = getWindow().getAttributes();
                        startBrightness = lp.screenBrightness < 0 ? 0.5f : lp.screenBrightness;
                        startVolume = audioManager != null ? audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) : 5;
                        startTimeMs = mediaPlayer != null ? mediaPlayer.getTime() : 0;
                        break;

                    case MotionEvent.ACTION_MOVE:
                        float dx = event.getX() - startX;
                        float dy = event.getY() - startY;
                        if (mode == 0 && (Math.abs(dx) > 28 || Math.abs(dy) > 28)) {
                            if (Math.abs(dx) > Math.abs(dy)) {
                                mode = 3;
                            } else if (startX < w * 0.5f) {
                                mode = 1;
                            } else {
                                mode = 2;
                            }
                        }

                        if (mode == 1) {
                            float delta = -dy / (h * 0.7f);
                            float nb = Math.max(0.02f, Math.min(1.0f, startBrightness + delta));
                            WindowManager.LayoutParams p = getWindow().getAttributes();
                            p.screenBrightness = nb;
                            getWindow().setAttributes(p);
                            int pct = Math.round(nb * 100);
                            updateVerticalCapsule(trackBrightness, fillBrightness, pct);
                            tvHudBrightness.setText(pct + "%");
                            hudBrightness.setVisibility(View.VISIBLE);
                        } else if (mode == 2 && audioManager != null) {
                            int maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
                            float delta = (-dy / (h * 0.7f)) * maxVol;
                            int nv = Math.max(0, Math.min(maxVol, Math.round(startVolume + delta)));
                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, nv, 0);
                            int pct = maxVol > 0 ? Math.round((nv * 100f) / maxVol) : 0;
                            updateVerticalCapsule(trackVolume, fillVolume, pct);
                            tvHudVolume.setText(pct + "%");
                            hudVolume.setVisibility(View.VISIBLE);
                        } else if (mode == 3 && mediaPlayer != null) {
                            long total = mediaPlayer.getLength();
                            if (total > 0) {
                                long shift = (long) ((dx / w) * 90000L);
                                pendingSeekMs = Math.max(0, Math.min(total, startTimeMs + shift));
                                String sign = shift >= 0 ? "+" : "-";
                                tvCenterPrimary.setText(formatTime(pendingSeekMs));
                                tvCenterSecondary.setText("[" + sign + formatTime(Math.abs(shift)) + "]");
                                hudCenterInfo.setVisibility(View.VISIBLE);
                            }
                        }
                        break;

                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        hudBrightness.setVisibility(View.GONE);
                        hudVolume.setVisibility(View.GONE);
                        if (mode == 3 && pendingSeekMs >= 0 && mediaPlayer != null) {
                            seekToExact(pendingSeekMs, null);
                        }
                        if (mode == 3) {
                            handler.postDelayed(() -> hudCenterInfo.setVisibility(View.GONE), 600);
                        }
                        mode = 0;
                        break;
                }
                return true;
            }
        });
    }

    private void seekBy(long deltaMs) {
        if (mediaPlayer == null) return;
        long total = mediaPlayer.getLength();
        long base = (pendingTargetTimeMs >= 0 && SystemClock.uptimeMillis() < pendingTargetDeadlineMs)
                ? pendingTargetTimeMs
                : Math.max(0, mediaPlayer.getTime());
        long target = Math.max(0, total > 0 ? Math.min(total, base + deltaMs) : base + deltaMs);
        String sign = deltaMs >= 0 ? "+" : "-";
        String deltaLabel = "[" + sign + (Math.abs(deltaMs) / 1000) + "s]";
        seekToExact(target, deltaLabel);
        scheduleHudHide();
    }

    private void seekToExact(long targetMs, String overlaySub) {
        if (mediaPlayer == null) return;
        long total = mediaPlayer.getLength();
        long clamped = Math.max(0, total > 0 ? Math.min(total, targetMs) : targetMs);
        pendingTargetTimeMs = clamped;
        pendingTargetDeadlineMs = SystemClock.uptimeMillis() + 750;
        boolean wasPlaying = mediaPlayer.isPlaying();
        mediaPlayer.setTime(clamped);
        if (wasPlaying && !mediaPlayer.isPlaying()) {
            mediaPlayer.play();
        }

        tvTimeCurrent.setText(formatTime(clamped));
        if (total > 0) {
            tvTimeTotal.setText(formatTime(total));
            int targetProg = (int) Math.max(0, Math.min(1000, (clamped * 1000L) / total));
            animateSeekBarTo(targetProg);
        }
        if (overlaySub != null) {
            String primary = total > 0 ? (formatTime(clamped) + " / " + formatTime(total)) : formatTime(clamped);
            showCenterOverlay(primary, overlaySub);
        }
        updateSeekPreview(clamped);
    }

    private final Runnable hidePreviewRunnable = () -> {
        if (seekPreviewCard != null && seekPreviewCard.getVisibility() == View.VISIBLE) {
            AnimUtils.animateVisibility(seekPreviewCard, false, 12f);
        }
    };

    private void updateSeekPreview(long targetMs) {
        if (seekPreviewCard == null || isLocked) return;
        tvSeekPreviewTime.setText(formatTime(targetMs));
        if (seekPreviewCard.getVisibility() != View.VISIBLE) {
            AnimUtils.animateVisibility(seekPreviewCard, true, 12f);
        }
        handler.removeCallbacks(hidePreviewRunnable);
        if (!userSeeking) {
            handler.postDelayed(hidePreviewRunnable, 950);
        }

        final long reqId = ++previewRequestSeq;
        final String path = activePreviewPath;
        final Uri uri = !uriList.isEmpty() ? Uri.parse(uriList.get(currentIndex)) : null;
        if (previewPool == null || previewPool.isShutdown()) return;

        previewPool.execute(() -> {
            try {
                if (reqId != previewRequestSeq) return;
                if (previewRetriever == null) {
                    android.media.MediaMetadataRetriever mmr = new android.media.MediaMetadataRetriever();
                    if (path != null && new java.io.File(path).canRead()) {
                        mmr.setDataSource(path);
                    } else if (uri != null && "content".equalsIgnoreCase(uri.getScheme())) {
                        mmr.setDataSource(PlayerActivity.this, uri);
                    } else {
                        return;
                    }
                    previewRetriever = mmr;
                }
                if (reqId != previewRequestSeq) return;
                android.graphics.Bitmap bmp = previewRetriever.getFrameAtTime(
                        targetMs * 1000L, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
                if (bmp != null && reqId == previewRequestSeq) {
                    handler.post(() -> {
                        if (reqId == previewRequestSeq && ivSeekPreview != null) {
                            ivSeekPreview.setImageBitmap(bmp);
                        }
                    });
                }
            } catch (Throwable ignored) {}
        });
    }

    private void animateSeekBarTo(int targetProg) {
        if (seekBarAnim != null) {
            seekBarAnim.cancel();
        }
        int start = seekBar.getProgress();
        if (Math.abs(targetProg - start) <= 4) {
            seekBar.setProgress(targetProg);
            return;
        }
        seekBarAnim = ObjectAnimator.ofInt(seekBar, "progress", start, targetProg);
        seekBarAnim.setDuration(220);
        seekBarAnim.setInterpolator(new DecelerateInterpolator());
        seekBarAnim.start();
    }

    private void showCenterOverlay(String primary, String secondary) {
        tvCenterPrimary.setText(primary);
        tvCenterSecondary.setText(secondary);
        hudCenterInfo.setVisibility(View.VISIBLE);
        handler.postDelayed(() -> hudCenterInfo.setVisibility(View.GONE), 1100);
    }

    private void takeInbuiltScreenshot() {
        ScreenshotHelper.captureSurface(this, videoSurface, new ScreenshotHelper.Callback() {
            @Override
            public void onCaptured(Bitmap bitmap, String savedLocation) {
                ivScreenshotPreview.setImageBitmap(bitmap);
                tvScreenshotLabel.setText("Saved: " + savedLocation);
                screenshotToast.setVisibility(View.VISIBLE);
                handler.postDelayed(() -> screenshotToast.setVisibility(View.GONE), 2800);
            }

            @Override
            public void onFailed(String reason) {
                Toast.makeText(PlayerActivity.this, "Screenshot failed: " + reason, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showSpeedDialog() {
        final float[] speeds = {0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f};
        final String[] labels = {"0.5x", "0.75x", "1.0x (Normal)", "1.25x", "1.5x", "2.0x"};
        int checked = 2;
        for (int i = 0; i < speeds.length; i++) {
            if (Math.abs(speeds[i] - currentSpeed) < 0.05f) checked = i;
        }
        ThemeManager.showRoundedChoiceDialog(this, "Playback Speed", labels, checked, which -> {
            currentSpeed = speeds[which];
            if (mediaPlayer != null) mediaPlayer.setRate(currentSpeed);
            btnSpeed.setText(String.format(Locale.US, "%.2gx", currentSpeed));
        });
    }

    private void showTrackDialog(boolean audio) {
        if (mediaPlayer == null) return;
        MediaPlayer.TrackDescription[] tracks = audio
                ? mediaPlayer.getAudioTracks()
                : mediaPlayer.getSpuTracks();
        if (tracks == null || tracks.length == 0) {
            Toast.makeText(this, audio ? "No audio tracks" : "No subtitle tracks", Toast.LENGTH_SHORT).show();
            return;
        }
        int currentId = audio ? mediaPlayer.getAudioTrack() : mediaPlayer.getSpuTrack();
        String[] names = new String[tracks.length];
        int checked = 0;
        for (int i = 0; i < tracks.length; i++) {
            names[i] = tracks[i].name != null ? tracks[i].name : ("Track " + tracks[i].id);
            if (tracks[i].id == currentId) checked = i;
        }
        ThemeManager.showRoundedChoiceDialog(this, audio ? "Audio Track" : "Subtitle Track", names, checked, which -> {
            if (audio) {
                mediaPlayer.setAudioTrack(tracks[which].id);
            } else {
                mediaPlayer.setSpuTrack(tracks[which].id);
            }
        });
    }

    private void showEnhanceDialog() {
        EnhanceMode[] modes = EnhanceMode.values();
        String[] labels = new String[modes.length];
        int checked = 0;
        for (int i = 0; i < modes.length; i++) {
            labels[i] = modes[i].label;
            if (modes[i] == enhanceMode) checked = i;
        }
        ThemeManager.showRoundedChoiceDialog(this, "Video Enhance", labels, checked, which -> {
            enhanceMode = modes[which];
            long pos = mediaPlayer != null ? mediaPlayer.getTime() : 0;
            playCurrentIndex(pos);
            showCenterOverlay("Enhance: " + enhanceMode.label, "Video Filter");
        });
    }

    private void syncToolsForOrientation(int orientation, boolean animate) {
        boolean isLandscape = (orientation == Configuration.ORIENTATION_LANDSCAPE);
        float d = getResources().getDisplayMetrics().density;
        if (hudTopWrapper != null) {
            hudTopWrapper.setOrientation(isLandscape ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
            LinearLayout.LayoutParams topLp = (LinearLayout.LayoutParams) hudTopBar.getLayoutParams();
            LinearLayout.LayoutParams quickLp = (LinearLayout.LayoutParams) hudQuickBar.getLayoutParams();
            if (isLandscape) {
                topLp.width = 0;
                topLp.weight = 1f;
                quickLp.width = ViewGroup.LayoutParams.WRAP_CONTENT;
                quickLp.height = (int) (52 * d);
                btnExpandTools.setVisibility(View.GONE);
                int iconW = (int) (36 * d);
                for (ImageButton b : new ImageButton[]{btnAudioTrack, btnSubtitles, btnScreenshot, btnAspect, btnEnhance}) {
                    LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) b.getLayoutParams();
                    lp.width = iconW;
                    lp.weight = 0f;
                    b.setLayoutParams(lp);
                }
            } else {
                topLp.width = ViewGroup.LayoutParams.MATCH_PARENT;
                topLp.weight = 0f;
                quickLp.width = ViewGroup.LayoutParams.MATCH_PARENT;
                quickLp.height = (int) (46 * d);
                btnExpandTools.setVisibility(View.VISIBLE);
                for (ImageButton b : new ImageButton[]{btnAudioTrack, btnSubtitles, btnScreenshot, btnAspect, btnEnhance}) {
                    LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) b.getLayoutParams();
                    lp.width = 0;
                    lp.weight = 1f;
                    b.setLayoutParams(lp);
                }
            }
            hudTopBar.setLayoutParams(topLp);
            hudQuickBar.setLayoutParams(quickLp);
        }
        setToolsExpanded(isLandscape, animate);
    }

    private void setToolsExpanded(boolean expanded, boolean animate) {
        toolsExpanded = expanded;
        if (animate) {
            AnimUtils.animateVisibility(hudQuickBar, expanded, -24f);
        } else {
            hudQuickBar.setVisibility(expanded ? View.VISIBLE : View.GONE);
        }
        if (btnExpandTools != null) {
            ThemeManager.ThemeSpec theme = ThemeManager.getSpec(this);
            ThemeIconFactory.setThemedIcon(
                    btnExpandTools,
                    expanded ? ThemeIconFactory.IconType.COLLAPSE : ThemeIconFactory.IconType.EXPAND,
                    theme,
                    true);
        }
    }

    private void updateVerticalCapsule(View track, View fill, int pct) {
        if (track == null || fill == null) return;
        int trackH = track.getHeight();
        if (trackH <= 0) {
            trackH = Math.round(104f * getResources().getDisplayMetrics().density);
        }
        int targetH = Math.max(0, Math.min(trackH, Math.round(trackH * (pct / 100f))));
        ViewGroup.LayoutParams lp = fill.getLayoutParams();
        lp.height = targetH;
        fill.setLayoutParams(lp);
    }

    private void showPlayerSettingsDialog() {
        String[] options = {
                "Video Info",
                "10-Band Equalizer",
                "Audio Sync Correction (" + audioDelayMs + " ms)",
                "Playback Speed (" + String.format(Locale.US, "%.2gx", currentSpeed) + ")",
                "Video Enhance (" + enhanceMode.label + ")",
                "Aspect Ratio (" + aspectMode.label + ")",
                "Audio Track",
                "Subtitle Track",
                "Decoder Mode (" + (useHwDecoder ? "HW" : "SW") + ")"
        };
        ThemeManager.showRoundedChoiceDialog(this, "Player Settings", options, -1, which -> {
            switch (which) {
                case 0:
                    showVideoInfoDialog();
                    break;
                case 1:
                    EqualizerDialog.show(this, mediaPlayer);
                    break;
                case 2:
                    showCorrectionDialog();
                    break;
                case 3:
                    showSpeedDialog();
                    break;
                case 4:
                    showEnhanceDialog();
                    break;
                case 5:
                    AspectMode[] modes = AspectMode.values();
                    aspectMode = modes[(aspectMode.ordinal() + 1) % modes.length];
                    updateSurfaceLayout();
                    showCenterOverlay(aspectMode.label, "Aspect Ratio");
                    break;
                case 6:
                    showTrackDialog(true);
                    break;
                case 7:
                    showTrackDialog(false);
                    break;
                case 8:
                    long pos = mediaPlayer != null ? mediaPlayer.getTime() : 0;
                    useHwDecoder = !useHwDecoder;
                    playCurrentIndex(pos);
                    showCenterOverlay(useHwDecoder ? "HW Decoder" : "SW Decoder", "All-Codec Engine");
                    break;
            }
        });
    }

    private void showCorrectionDialog() {
        final long[] delays = {-500, -250, -100, 0, 100, 250, 500};
        final String[] labels = {"-500 ms", "-250 ms", "-100 ms", "0 ms (Sync)", "+100 ms", "+250 ms", "+500 ms"};
        int checked = 3;
        for (int i = 0; i < delays.length; i++) {
            if (delays[i] == audioDelayMs) checked = i;
        }
        ThemeManager.showRoundedChoiceDialog(this, "Audio Sync Correction", labels, checked, which -> {
            audioDelayMs = delays[which];
            if (mediaPlayer != null) {
                mediaPlayer.setAudioDelay(audioDelayMs * 1000L);
            }
            showCenterOverlay("Audio Sync: " + audioDelayMs + " ms", "Correction Applied");
        });
    }

    private void showVideoInfoDialog() {
        String title = !titleList.isEmpty() ? titleList.get(currentIndex) : "Unknown";
        String uriStr = !uriList.isEmpty() ? uriList.get(currentIndex) : "";
        long total = mediaPlayer != null ? mediaPlayer.getLength() : 0;
        long cur = mediaPlayer != null ? Math.max(0, mediaPlayer.getTime()) : 0;
        int audioCount = (mediaPlayer != null && mediaPlayer.getAudioTracks() != null) ? mediaPlayer.getAudioTracks().length : 0;
        int spuCount = (mediaPlayer != null && mediaPlayer.getSpuTracks() != null) ? mediaPlayer.getSpuTracks().length : 0;
        String dims = (videoWidth > 0 && videoHeight > 0) ? (videoWidth + " × " + videoHeight) : "Detecting...";

        long sizeBytes = 0;
        String sourceFolder = "Stream / External";
        String fullPath = uriStr;
        try {
            Uri uri = Uri.parse(uriStr);
            if ("file".equalsIgnoreCase(uri.getScheme()) && uri.getPath() != null) {
                java.io.File f = new java.io.File(uri.getPath());
                sizeBytes = f.length();
                if (f.getParentFile() != null) sourceFolder = f.getParentFile().getName();
                fullPath = f.getAbsolutePath();
            } else if ("content".equalsIgnoreCase(uri.getScheme())) {
                try (android.database.Cursor c = getContentResolver().query(uri,
                        new String[]{android.provider.MediaStore.Video.Media.DATA,
                                android.provider.MediaStore.Video.Media.SIZE,
                                android.provider.OpenableColumns.SIZE},
                        null, null, null)) {
                    if (c != null && c.moveToFirst()) {
                        int dIdx = c.getColumnIndex(android.provider.MediaStore.Video.Media.DATA);
                        int sIdx = c.getColumnIndex(android.provider.MediaStore.Video.Media.SIZE);
                        int oIdx = c.getColumnIndex(android.provider.OpenableColumns.SIZE);
                        if (dIdx >= 0 && c.getString(dIdx) != null) {
                            fullPath = c.getString(dIdx);
                            java.io.File pf = new java.io.File(fullPath).getParentFile();
                            if (pf != null) sourceFolder = pf.getName();
                        }
                        if (sIdx >= 0) sizeBytes = c.getLong(sIdx);
                        if (sizeBytes <= 0 && oIdx >= 0) sizeBytes = c.getLong(oIdx);
                    }
                } catch (Throwable ignored) {}
            } else if (uri.getHost() != null) {
                sourceFolder = uri.getHost();
            }
        } catch (Throwable ignored) {}

        String sizeStr = sizeBytes > 0 ? formatFileSize(sizeBytes) : "Streaming / Unknown";

        String infoText =
                "Title: " + title + "\n\n"
                + "Dimensions: " + dims + "\n"
                + "Size: " + sizeStr + "\n"
                + "Source Folder: " + sourceFolder + "\n"
                + "Duration: " + formatTime(cur) + " / " + formatTime(total) + "\n"
                + "Decoder: " + (useHwDecoder ? "HW (Hardware)" : "SW (Software All-Codec)") + "\n"
                + "Speed: " + String.format(Locale.US, "%.2gx", currentSpeed) + "\n"
                + "Enhance: " + enhanceMode.label + "\n"
                + "Audio Sync: " + audioDelayMs + " ms\n"
                + "Audio Tracks: " + audioCount + "  |  Subtitles: " + spuCount + "\n"
                + "Aspect Ratio: " + aspectMode.label + "\n\n"
                + "Path: " + fullPath;
        ThemeManager.showRoundedTextDialog(this, "Video Info", infoText);
    }

    private static String formatFileSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        double kb = bytes / 1024.0;
        if (kb < 1024) return String.format(Locale.US, "%.0f KB", kb);
        double mb = kb / 1024.0;
        if (mb < 1024) return String.format(Locale.US, "%.1f MB", mb);
        return String.format(Locale.US, "%.2f GB", mb / 1024.0);
    }

    private void setHudVisible(boolean visible) {
        hudVisible = visible;
        AnimUtils.animateVisibility(hudControls, visible, 0f);
        if (visible) {
            scheduleHudHide();
        }
    }

    private void scheduleHudHide() {
        handler.removeCallbacks(hideHudRunnable);
        if (!isLocked && hudVisible) {
            handler.postDelayed(hideHudRunnable, 4000);
        }
    }

    private void updateProgressUi() {
        if (mediaPlayer == null || userSeeking) return;
        long total = mediaPlayer.getLength();
        long cur = mediaPlayer.getTime();
        if (pendingTargetTimeMs >= 0 && SystemClock.uptimeMillis() < pendingTargetDeadlineMs) {
            cur = pendingTargetTimeMs;
        } else {
            pendingTargetTimeMs = -1;
        }
        if (total > 0) {
            tvTimeTotal.setText(formatTime(total));
            tvTimeCurrent.setText(formatTime(Math.max(0, cur)));
            int prog = (int) Math.max(0, Math.min(1000, (cur * 1000L) / total));
            animateSeekBarTo(prog);
        }
    }

    @Override
    public void onNewVideoLayout(IVLCVout vlcVout, int width, int height,
                                  int visibleWidth, int visibleHeight, int sarNum, int sarDen) {
        if (width * height == 0) return;
        videoWidth = visibleWidth > 0 ? visibleWidth : width;
        videoHeight = visibleHeight > 0 ? visibleHeight : height;
        videoSarNum = sarNum > 0 ? sarNum : 1;
        videoSarDen = sarDen > 0 ? sarDen : 1;
        handler.post(() -> {
            if (!autoOrientedForCurrentVideo) {
                autoOrientedForCurrentVideo = true;
                int oMode = ThemeManager.getOrientationMode(this);
                if (oMode == 1) {
                    setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
                } else if (oMode == 2) {
                    setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
                } else {
                    double effectiveW = videoWidth * ((double) videoSarNum / (double) videoSarDen);
                    if (effectiveW > videoHeight) {
                        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
                    } else if (videoHeight > effectiveW) {
                        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
                    }
                }
            }
            updateSurfaceLayout();
        });
    }

    private void updateSurfaceLayout() {
        int sw = getWindow().getDecorView().getWidth();
        int sh = getWindow().getDecorView().getHeight();
        if (sw == 0 || sh == 0 || videoWidth == 0 || videoHeight == 0) return;

        double ar = ((double) videoWidth / (double) videoHeight) * ((double) videoSarNum / (double) videoSarDen);
        if (aspectMode == AspectMode.RATIO_16_9) ar = 16.0 / 9.0;
        else if (aspectMode == AspectMode.RATIO_4_3) ar = 4.0 / 3.0;

        double dar = (double) sw / (double) sh;
        int targetW = sw;
        int targetH = sh;

        if (aspectMode == AspectMode.STRETCH) {
            targetW = sw;
            targetH = sh;
        } else if (aspectMode == AspectMode.FILL) {
            if (dar < ar) targetW = (int) Math.ceil(sh * ar);
            else targetH = (int) Math.ceil(sw / ar);
        } else {
            if (dar < ar) targetH = (int) Math.ceil(sw / ar);
            else targetW = (int) Math.ceil(sh * ar);
        }

        ViewGroup.LayoutParams lpV = videoSurface.getLayoutParams();
        lpV.width = targetW;
        lpV.height = targetH;
        videoSurface.setLayoutParams(lpV);

        ViewGroup.LayoutParams lpS = subtitleSurface.getLayoutParams();
        lpS.width = targetW;
        lpS.height = targetH;
        subtitleSurface.setLayoutParams(lpS);

        if (mediaPlayer != null && targetW > 0 && targetH > 0) {
            IVLCVout vout = mediaPlayer.getVLCVout();
            if (vout.areViewsAttached()) {
                vout.setWindowSize(targetW, targetH);
            }
            mediaPlayer.setAspectRatio(null);
            mediaPlayer.setScale(0);
        }
    }

    private void hideSystemBars() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    private static String formatTime(long ms) {
        if (ms <= 0) return "00:00";
        long sec = ms / 1000;
        long h = sec / 3600;
        long m = (sec % 3600) / 60;
        long s = sec % 60;
        if (h > 0) return String.format(Locale.US, "%d:%02d:%02d", h, m, s);
        return String.format(Locale.US, "%02d:%02d", m, s);
    }
}
