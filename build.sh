set -e

SDK_DIR="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/usr/local/lib/android/sdk}}"

BUILD_TOOLS_DIR=$(find "$SDK_DIR/build-tools" -mindepth 1 -maxdepth 1 -type d 2>/dev/null | sort -V | tail -n 1)
if [ -z "$BUILD_TOOLS_DIR" ]; then
  echo "build-tools not found in $SDK_DIR/build-tools"
  exit 1
fi
export PATH="$BUILD_TOOLS_DIR:$SDK_DIR/platform-tools:$PATH"

ANDROID_JAR=$(find "$SDK_DIR/platforms" -name "android.jar" 2>/dev/null | sort -V | tail -n 1)
if [ -z "$ANDROID_JAR" ]; then
  echo "android.jar not found in $SDK_DIR/platforms"
  exit 1
fi

rm -rf out
mkdir -p out/classes out/dex

[ -f madify.keystore ] || keytool -genkeypair \
  -keystore madify.keystore \
  -storepass madify123 \
  -keypass madify123 \
  -alias m \
  -keyalg RSA \
  -validity 10000 \
  -dname CN=Madify

javac --release 8 -nowarn -encoding utf-8 -cp "$ANDROID_JAR" -d out/classes $(find src -name "*.java")

if command -v d8 >/dev/null 2>&1; then
  d8 --output out/dex $(find out/classes -name "*.class")
  cp out/dex/classes.dex out/classes.dex
elif command -v dalvik-exchange >/dev/null 2>&1; then
  dalvik-exchange --dex --output=out/classes.dex out/classes
else
  dx --dex --output=out/classes.dex out/classes
fi

aapt package -f -M AndroidManifest.xml -S res -A assets -I "$ANDROID_JAR" -F out/u.apk
(cd out && aapt add u.apk classes.dex >/dev/null)
zipalign -f 4 out/u.apk out/a.apk
apksigner sign --ks madify.keystore --ks-pass pass:madify123 --out out/Madify.apk out/a.apk
apksigner verify out/Madify.apk
