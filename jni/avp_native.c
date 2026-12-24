#include <jni.h>
#include <stdio.h>
#include <string.h>
#include <stdint.h>
#include <android/log.h>

#define LOG_TAG "MPlayerNative"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)

JNIEXPORT jstring JNICALL
Java_com_mady_mplayer_NativeBridge_getEngineInfo(JNIEnv *env, jclass clazz) {
    return (*env)->NewStringUTF(
        env,
        "M Player Native C/JNI (arm64-v8a) | aos-AVP 6.6.16 + LibVLC/FFmpeg/dav1d All-Codec"
    );
}

JNIEXPORT jstring JNICALL
Java_com_mady_mplayer_NativeBridge_detectContainerHint(JNIEnv *env, jclass clazz, jstring jpath) {
    if (jpath == NULL) {
        return (*env)->NewStringUTF(env, "MEDIA");
    }
    const char *path = (*env)->GetStringUTFChars(env, jpath, NULL);
    if (path == NULL) {
        return (*env)->NewStringUTF(env, "MEDIA");
    }

    const char *result = "VIDEO";
    FILE *fp = fopen(path, "rb");
    if (fp != NULL) {
        uint8_t buf[16];
        size_t n = fread(buf, 1, sizeof(buf), fp);
        fclose(fp);

        if (n >= 4) {
            if (buf[0] == 0x1A && buf[1] == 0x45 && buf[2] == 0xDF && buf[3] == 0xA3) {
                result = "MKV/WEBM";
            } else if (n >= 8 && memcmp(buf + 4, "ftyp", 4) == 0) {
                result = "MP4/MOV";
            } else if (n >= 12 && memcmp(buf, "RIFF", 4) == 0 && memcmp(buf + 8, "AVI ", 4) == 0) {
                result = "AVI";
            } else if (buf[0] == 'F' && buf[1] == 'L' && buf[2] == 'V') {
                result = "FLV";
            } else if (buf[0] == 0x47) {
                result = "MPEG-TS";
            } else if (buf[0] == 0x30 && buf[1] == 0x26 && buf[2] == 0xB2 && buf[3] == 0x75) {
                result = "WMV/ASF";
            } else if (memcmp(buf, "OggS", 4) == 0) {
                result = "OGG";
            } else if (buf[0] == 0x00 && buf[1] == 0x00 && buf[2] == 0x01 && (buf[3] == 0xBA || buf[3] == 0xB3)) {
                result = "MPEG-PS";
            }
        }
    } else {
        const char *dot = strrchr(path, '.');
        if (dot != NULL) {
            if (strcasecmp(dot, ".mkv") == 0) result = "MKV";
            else if (strcasecmp(dot, ".mp4") == 0) result = "MP4";
            else if (strcasecmp(dot, ".avi") == 0) result = "AVI";
            else if (strcasecmp(dot, ".webm") == 0) result = "WEBM";
            else if (strcasecmp(dot, ".ts") == 0 || strcasecmp(dot, ".m2ts") == 0) result = "MPEG-TS";
            else if (strcasecmp(dot, ".flv") == 0) result = "FLV";
            else if (strcasecmp(dot, ".wmv") == 0) result = "WMV";
            else if (strcasecmp(dot, ".mov") == 0) result = "MOV";
            else if (strcasecmp(dot, ".3gp") == 0) result = "3GP";
        }
    }

    (*env)->ReleaseStringUTFChars(env, jpath, path);
    return (*env)->NewStringUTF(env, result);
}
