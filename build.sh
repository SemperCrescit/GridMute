#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
umask 077
export JAVA_TOOL_OPTIONS='-XX:ActiveProcessorCount=3 -Xmx512m -XX:-UsePerfData'
sha256sum -c tools.sha256
mkdir -p build
b=$(mktemp -d build/run.XXXXXXXX)
mkdir "$b"/{classes,test,dex}
javac --release 8 -encoding UTF-8 -classpath tools/android.jar:tools/xp.jar -d "$b/classes" src/io/github/sempercrescit/gridmute/*.java
javac --release 8 -cp "$b/classes" -d "$b/test" tests/Test.java
java -cp "$b/classes:$b/test" io.github.sempercrescit.gridmute.Test < tests/boxes.dat
java -cp tools/r8.jar com.android.tools.r8.D8 --min-api 26 --lib tools/android.jar --classpath tools/xp.jar --output "$b/dex" "$b"/classes/io/github/sempercrescit/gridmute/*.class
aapt package -f -M AndroidManifest.xml -S res -A assets -I tools/android.jar -F "$b/raw.apk"
python3 - "$b" <<'PY'
import sys, zipfile
from pathlib import Path
d=Path(sys.argv[1])
with zipfile.ZipFile(d/'raw.apk','a') as z:
    z.write(d/'dex/classes.dex','classes.dex',zipfile.ZIP_DEFLATED)
PY
zipalign -f 4 "$b/raw.apk" "$b/aligned.apk"
version=$(python3 -c 'import xml.etree.ElementTree as ET; print(ET.parse("AndroidManifest.xml").getroot().attrib["{http://schemas.android.com/apk/res/android}versionName"])')
[[ $version =~ ^[0-9]+(\.[0-9]+)*$ ]]
out="build/GridMute-$version.apk"
if [[ ${1:-} == --unsigned ]]; then
    cp "$b/aligned.apk" "build/GridMute-$version-unsigned.apk"
    echo "未签名：build/GridMute-$version-unsigned.apk"
    exit 0
fi
[[ -s private/signing.p12 && -s private/keypass ]] || { echo '缺少原签名；可用 --unsigned 测试，禁止自动换签。' >&2; exit 1; }
dpkg-deb -x tools/signer.deb "$b/signer"
apksigner() { java -cp "$b/signer/usr/share/java/apksigner.jar:/usr/share/java/apksig.jar" com.android.apksigner.ApkSignerTool "$@"; }
apksigner sign --ks private/signing.p12 --ks-pass file:private/keypass --out "$b/signed.apk" "$b/aligned.apk"
apksigner verify --verbose --print-certs "$b/signed.apk" | tee "$b/verify.txt"
grep -Fxq 'Signer #1 certificate SHA-256 digest: 21996d644491fc18554785d19c9926db231b61ee0b8332bf31dc473a18c8d3cd' "$b/verify.txt"
zipalign -c 4 "$b/signed.apk"
cp "$b/signed.apk" "$out"
echo "已验证：$out"
