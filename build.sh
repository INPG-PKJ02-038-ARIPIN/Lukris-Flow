set -e
export PATH=/tmp/android-15:$PATH
A=/tmp/android-35/android.jar
mkdir -p classes dex
java -jar /tmp/ecj.jar -nowarn -1.8 -classpath "$A" -d classes *.java
d8 --lib "$A" --min-api 29 --output dex classes/studio/lukris/camera/*.class
aapt2 compile --dir res -o resources.zip
aapt2 link -I "$A" --manifest AndroidManifest.xml -A assets -o base.apk resources.zip
python -c 'import zipfile;zipfile.ZipFile("base.apk","a").write("dex/classes.dex","classes.dex")'
python -c 'import zipfile,glob; z=zipfile.ZipFile("base.apk","a",8);[z.write(p) for p in glob.glob("lib/*/*.so")];z.close()'
zipalign -f 4 base.apk aligned.apk
export PASS=${PASS:-$(cat /tmp/apkpass)}
apksigner sign --ks "${KEYSTORE:-/tmp/lukris.p12}" --ks-pass env:PASS --out ../Lukris-Flow-7.8.1.apk aligned.apk
apksigner verify --verbose ../Lukris-Flow-7.8.1.apk
