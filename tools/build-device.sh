#!/bin/sh
# Build a CLDC 1.1 / MIDP 2.0 MIDlet without requiring an installed Wireless Toolkit.
set -eu
ROOT=$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)
cd "$ROOT"
JAVA="${JAVA:-java}"
MVN="${MVN:-mvn}"
JAR="${JAR:-jar}"
rm -rf build/device
mkdir -p build/device/lib build/device/classes build/device/preverified
"$MVN" --batch-mode --no-transfer-progress dependency:copy-dependencies \
  -DincludeScope=provided -DoutputDirectory=build/device/lib
ECJ=$(find build/device/lib -maxdepth 1 -name 'ecj-*.jar' | head -n 1)
CLDC=$(find build/device/lib -maxdepth 1 -name 'cldcapi11-*.jar' | head -n 1)
MIDP=$(find build/device/lib -maxdepth 1 -name 'midpapi20-*.jar' | head -n 1)
JSR75=$(find build/device/lib -maxdepth 1 -name 'microemu-jsr-75-*.jar' | head -n 1)
[ -n "$ECJ" ] && [ -f "$ECJ" ] || { echo "ECJ compiler dependency missing" >&2; exit 2; }
[ -n "$CLDC" ] && [ -f "$CLDC" ] || { echo "CLDC 1.1 API stubs missing" >&2; exit 2; }
[ -n "$MIDP" ] && [ -f "$MIDP" ] || { echo "MIDP 2.0 API stubs missing" >&2; exit 2; }
[ -n "$JSR75" ] && [ -f "$JSR75" ] || { echo "JSR-75 FileConnection API stubs missing" >&2; exit 2; }
find src/com -name '*.java' -print | sort > build/device/sources.txt
"$JAVA" -jar "$ECJ" -source 1.3 -target cldc1.1 \
  -bootclasspath "$CLDC:$MIDP:$JSR75" -encoding UTF-8 \
  -d build/device/classes @build/device/sources.txt
python3 tools/check-cldc.py build/device/classes
cp -R build/device/classes/. build/device/preverified/
if [ -d resources ]; then cp -R resources/. build/device/preverified/; fi
"$JAR" cfm build/device/FroyoGBA.jar META-INF/MANIFEST.MF -C build/device/preverified .
cp FroyoGBA.jad build/device/FroyoGBA.jad
sed -e '/^MIDlet-Jar-Size:/d' -e '/^MIDlet-Jar-URL:/d' build/device/FroyoGBA.jad > build/device/FroyoGBA.jad.tmp
mv build/device/FroyoGBA.jad.tmp build/device/FroyoGBA.jad
SIZE=$(wc -c < build/device/FroyoGBA.jar | tr -d ' ')
printf 'MIDlet-Jar-URL: FroyoGBA.jar\nMIDlet-Jar-Size: %s\n' "$SIZE" >> build/device/FroyoGBA.jad
echo "CLDC-targeted JAR created at build/device/FroyoGBA.jar"
