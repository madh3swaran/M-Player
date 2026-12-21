#!/data/user/0/com.agy/files/usr/bin/bash
set -euo pipefail

PROJ="/data/user/0/com.agy/files/.gemini/antigravity-app/scratch/m-player"
VLC_JAR="/data/user/0/com.agy/files/.gemini/antigravity-app/scratch/libs/vlc-extracted/classes.jar"
ANDROID_JAR="$PREFIX/share/java/android.jar"
KEYSTORE="/data/user/0/com.agy/files/.gemini/antigravity-app/scratch/mplayer-release.keystore"

rm -rf "$PROJ/build/gen" "$PROJ/build/obj" "$PROJ/build/dex" "$PROJ/build/apk"
mkdir -p "$PROJ/build/gen" "$PROJ/build/obj" "$PROJ/build/dex" "$PROJ/build/apk"

echo "[1/6] Compiling native C/JNI library..."
aarch64-linux-android-clang -march=armv8-a -shared -fPIC -O2 \
  "$PROJ/jni/avp_native.c" -llog -o "$PROJ/lib/arm64-v8a/libavpnative.so"

echo "[2/6] Compiling resources with aapt2..."
aapt2 compile --dir "$PROJ/res" -o "$PROJ/build/res.zip"
aapt2 link \
  -I "/system/framework/framework-res.apk" \
  --manifest "$PROJ/AndroidManifest.xml" \
  -A "$PROJ/assets" \
  --java "$PROJ/build/gen" \
  -o "$PROJ/build/apk/unaligned.apk" \
  "$PROJ/build/res.zip"

echo "[3/6] Compiling Java sources (no Kotlin)..."
find "$PROJ/src" "$PROJ/build/gen" -name "*.java" > "$PROJ/build/sources.txt"
javac -source 8 -target 8 \
  -classpath "$ANDROID_JAR:$VLC_JAR" \
  -d "$PROJ/build/obj" \
  @"$PROJ/build/sources.txt"

echo "[4/6] Dexing classes with d8..."
d8 --min-api 24 --lib "$ANDROID_JAR" --output "$PROJ/build/dex" \
  $(find "$PROJ/build/obj" -name "*.class") "$VLC_JAR"

echo "[5/6] Packaging DEX + native arm64-v8a libraries..."
cp "$PROJ/build/dex/classes.dex" "$PROJ/build/apk/classes.dex"
mkdir -p "$PROJ/build/apk/lib/arm64-v8a"
cp "$PROJ/lib/arm64-v8a/"*.so "$PROJ/build/apk/lib/arm64-v8a/"

python3 - "$PROJ/build/apk" <<'PYEOF'
import os, sys, zipfile
apk_dir = sys.argv[1]
apk_path = os.path.join(apk_dir, "unaligned.apk")
with zipfile.ZipFile(apk_path, "a") as zf:
    zf.write(os.path.join(apk_dir, "classes.dex"), "classes.dex", compress_type=zipfile.ZIP_DEFLATED)
    so_dir = os.path.join(apk_dir, "lib", "arm64-v8a")
    for fn in sorted(os.listdir(so_dir)):
        if fn.endswith(".so"):
            zf.write(os.path.join(so_dir, fn), f"lib/arm64-v8a/{fn}", compress_type=zipfile.ZIP_STORED)
PYEOF

echo "[6/6] Signing APK with persistent keystore..."
if [ ! -f "$KEYSTORE" ]; then
  keytool -genkeypair -v -keystore "$KEYSTORE" -storepass mplayerpass -alias mplayerkey \
    -keypass mplayerpass -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=MPlayer,OU=mady,O=MPlayer,C=US" >/dev/null 2>&1
fi

OUT_APK="$PROJ/build/M-Player.apk"
apksigner sign --ks "$KEYSTORE" --ks-pass pass:mplayerpass --key-pass pass:mplayerpass \
  --out "$OUT_APK" "$PROJ/build/apk/unaligned.apk"
apksigner verify "$OUT_APK"

mkdir -p "/storage/emulated/0/apps"
cp "$OUT_APK" "/storage/emulated/0/apps/M-Player.apk"

echo "[7/7] Exporting clean source .zip and .tar.gz to apps folder..."
SRC_ZIP="/storage/emulated/0/apps/M-Player-Source.zip"
SRC_TGZ="/storage/emulated/0/apps/M-Player-Source.tar.gz"
rm -f "$SRC_ZIP" "$SRC_TGZ"

python3 - "$PROJ" "$SRC_ZIP" "$SRC_TGZ" <<'PYEOF'
import os, sys, zipfile, tarfile

proj_dir, zip_out, tgz_out = sys.argv[1], sys.argv[2], sys.argv[3]
base_name = "M-Player-Source"

def should_skip(rel_path):
    parts = rel_path.split(os.sep)
    if parts[0] == "build":
        return True
    if rel_path.endswith((".apk", ".keystore", ".jks")):
        return True
    return False

with zipfile.ZipFile(zip_out, "w", compression=zipfile.ZIP_DEFLATED) as zf, \
     tarfile.open(tgz_out, "w:gz") as tf:
    for root, dirs, files in os.walk(proj_dir):
        dirs[:] = sorted(d for d in dirs if d != "build")
        for fn in sorted(files):
            full = os.path.join(root, fn)
            rel = os.path.relpath(full, proj_dir)
            if should_skip(rel):
                continue
            arc = os.path.join(base_name, rel)
            zf.write(full, arc)
            tf.add(full, arcname=arc)
PYEOF

ls -lh "$OUT_APK" "/storage/emulated/0/apps/M-Player.apk" "$SRC_ZIP" "$SRC_TGZ"
echo "BUILD_SUCCESS"
