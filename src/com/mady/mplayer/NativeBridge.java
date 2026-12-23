package com.mady.mplayer;

public final class NativeBridge {
    private static boolean sLoaded = false;

    static {
        try {
            System.loadLibrary("avpnative");
            sLoaded = true;
        } catch (Throwable t) {
            sLoaded = false;
        }
    }

    private NativeBridge() {}

    public static String safeEngineInfo() {
        if (!sLoaded) {
            return "M Player Java Core | LibVLC/FFmpeg All-Codec Engine";
        }
        return getEngineInfo();
    }

    public static String safeContainerHint(String path) {
        if (!sLoaded || path == null) {
            return "VIDEO";
        }
        return detectContainerHint(path);
    }

    public static native String getEngineInfo();
    public static native String detectContainerHint(String path);
}
