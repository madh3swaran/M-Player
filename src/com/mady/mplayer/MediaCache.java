package com.mady.mplayer;

import android.content.Context;
import android.net.Uri;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

/** Fast local binary cache so Videos load instantaneously without rescanning on every open. */
public final class MediaCache {

    private static final String VIDEO_CACHE = "video_cache_v1.bin";

    private MediaCache() {}

    public static void saveVideos(Context ctx, List<VideoItem> list) {
        File f = new File(ctx.getFilesDir(), VIDEO_CACHE);
        try (DataOutputStream dos = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(f)))) {
            dos.writeInt(list.size());
            for (VideoItem v : list) {
                dos.writeLong(v.id);
                dos.writeUTF(v.title != null ? v.title : "");
                dos.writeUTF(v.path != null ? v.path : "");
                dos.writeUTF(v.folderName != null ? v.folderName : "");
                dos.writeUTF(v.uri != null ? v.uri.toString() : "");
                dos.writeLong(v.durationMs);
                dos.writeLong(v.sizeBytes);
                dos.writeInt(v.width);
                dos.writeInt(v.height);
                dos.writeUTF(v.containerBadge != null ? v.containerBadge : "VIDEO");
            }
        } catch (Throwable ignored) {}
    }

    public static List<VideoItem> loadVideos(Context ctx) {
        List<VideoItem> out = new ArrayList<>();
        File f = new File(ctx.getFilesDir(), VIDEO_CACHE);
        if (!f.exists()) return out;
        try (DataInputStream dis = new DataInputStream(new BufferedInputStream(new FileInputStream(f)))) {
            int n = dis.readInt();
            for (int i = 0; i < n; i++) {
                long id = dis.readLong();
                String title = dis.readUTF();
                String path = dis.readUTF();
                String folder = dis.readUTF();
                String uriStr = dis.readUTF();
                long dur = dis.readLong();
                long size = dis.readLong();
                int w = dis.readInt();
                int h = dis.readInt();
                String badge = dis.readUTF();
                out.add(new VideoItem(id, title, path.isEmpty() ? null : path, folder,
                        Uri.parse(uriStr), dur, size, w, h, badge));
            }
        } catch (Throwable ignored) {}
        return out;
    }
}
