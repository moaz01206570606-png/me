set -e
J=/usr/lib/android-sdk/platforms/android-23/android.jar
rm -rf out; mkdir -p out/classes
[ -f madify.keystore ] || keytool -genkeypair -keystore madify.keystore -storepass madify123 -keypass madify123 -alias m -keyalg RSA -validity 10000 -dname CN=Madify
javac --release 8 -nowarn -encoding utf-8 -cp $J -d out/classes src/app/madify/*.java
python3 -c 'import glob
for f in glob.glob("out/classes/**/*.class",recursive=True):
 b=bytearray(open(f,"rb").read());b[7]=51;open(f,"wb").write(b)'
dalvik-exchange --dex --output=out/classes.dex out/classes
aapt package -f -M AndroidManifest.xml -S res -A assets -I $J -F out/u.apk
(cd out && aapt add u.apk classes.dex >/dev/null)
zipalign -f 4 out/u.apk out/a.apk
apksigner sign --ks madify.keystore --ks-pass pass:madify123 --out out/Madify.apk out/a.apk
apksigner verify out/Madify.apk
