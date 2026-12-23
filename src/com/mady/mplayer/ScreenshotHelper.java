package com.mady.mplayer;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.view.PixelCopy;
import android.view.SurfaceView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class ScreenshotHelper {

    public interface Callback {
        void onCaptured(Bitmap bitmap, String savedLocation);
        void onFailed(String reason);
    }

    private ScreenshotHelper() {}

    public static void captureSurface(Context ctx, SurfaceView surfaceView, Callback callback) {
        if (surfaceView == null || surfaceView.getWidth() <= 0 || surfaceView.getHeight() <= 0) {
            callback.onFailed("Video surface not ready");
            return;
        }
        if (!surfaceView.getHolder().getSurface().isValid()) {
            callback.onFailed("Video frame not active");
            return;
        }

        final Bitmap bmp = Bitmap.createBitmap(
                surfaceView.getWidth(),
                surfaceView.getHeight(),
                Bitmap.Config.ARGB_8888
        );

        Handler mainHandler = new Handler(Looper.getMainLooper());
        try {
            PixelCopy.request(surfaceView, bmp, copyResult -> {
                if (copyResult == PixelCopy.SUCCESS) {
                    new Thread(() -> {
                        String saved = saveBitmapToGallery(ctx.getApplicationContext(), bmp);
                        mainHandler.post(() -> {
                            if (saved != null) {
                                callback.onCaptured(bmp, saved);
                            } else {
                                callback.onFailed("Could not save screenshot");
                            }
                        });
                    }).start();
                } else {
                    mainHandler.post(() -> callback.onFailed("PixelCopy error: " + copyResult));
                }
            }, mainHandler);
        } catch (Throwable t) {
            callback.onFailed(t.getMessage() != null ? t.getMessage() : "Capture failed");
        }
    }

    private static String saveBitmapToGallery(Context ctx, Bitmap bmp) {
        String ts = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        String filename = "MPlayer_" + ts + ".png";

        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Images.Media.DISPLAY_NAME, filename);
                values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
                values.put("relative_path", Environment.DIRECTORY_PICTURES + "/MPlayer");
                ContentResolver resolver = ctx.getContentResolver();
                Uri uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
                if (uri == null) return null;
                try (OutputStream out = resolver.openOutputStream(uri)) {
                    if (out == null) return null;
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
                }
                return "Pictures/MPlayer/" + filename;
            } else {
                File dir = new File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                        "MPlayer"
                );
                if (!dir.exists() && !dir.mkdirs()) return null;
                File outFile = new File(dir, filename);
                try (FileOutputStream fos = new FileOutputStream(outFile)) {
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
                }
                return outFile.getAbsolutePath();
            }
        } catch (Throwable t) {
            return null;
        }
    }
}
