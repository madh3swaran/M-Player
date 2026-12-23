package com.mady.mplayer;

import android.net.Uri;

public class VideoItem {
    public final long id;
    public final String title;
    public final String path;
    public final String folderName;
    public final Uri uri;
    public final long durationMs;
    public final long sizeBytes;
    public final int width;
    public final int height;
    public final String containerBadge;

    public VideoItem(long id, String title, String path, String folderName, Uri uri, long durationMs,
                     long sizeBytes, int width, int height, String containerBadge) {
        this.id = id;
        this.title = title;
        this.path = path;
        this.folderName = folderName != null && !folderName.isEmpty() ? folderName : "Internal Storage";
        this.uri = uri;
        this.durationMs = durationMs;
        this.sizeBytes = sizeBytes;
        this.width = width;
        this.height = height;
        this.containerBadge = containerBadge;
    }
}
