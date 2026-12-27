#!/bin/sh
set -eu
: "${WTK_HOME:?Set WTK_HOME to a Java ME SDK / Wireless Toolkit installation}"
JAVAC="${JAVAC:-javac}"
JAR="${JAR:-jar}"
PREVERIFY="${PREVERIFY:-$WTK_HOME/bin/preverify}"
CLDC="$WTK_HOME/lib/cldcapi11.jar"
MIDP="$WTK_HOME/lib/midpapi20.jar"
[ -f "$CLDC" ] || { echo "Missing $CLDC" >&2; exit 2; }
[ -f "$MIDP" ] || { echo "Missing $MIDP" >&2; exit 2; }
[ -x "$PREVERIFY" ] || { echo "Missing executable $PREVERIFY" >&2; exit 2; }
rm -rf build/device
mkdir -p build/device/classes build/device/preverified
find src/com -name '*.java' > build/device/sources.txt
"$JAVAC" -source 1.3 -target 1.1 -bootclasspath "$CLDC:$MIDP" -d build/device/classes @build/device/sources.txt
"$PREVERIFY" -classpath "$CLDC:$MIDP" -d build/device/preverified build/device/classes
if [ -f resources/game.gba ]; then cp resources/game.gba build/device/preverified/game.gba; fi
"$JAR" cfm build/device/FroyoGBA.jar META-INF/MANIFEST.MF -C build/device/preverified .
cp FroyoGBA.jad build/device/FroyoGBA.jad
sed -e '/^MIDlet-Jar-Size:/d' -e '/^MIDlet-Jar-URL:/d' build/device/FroyoGBA.jad > build/device/FroyoGBA.jad.tmp
mv build/device/FroyoGBA.jad.tmp build/device/FroyoGBA.jad
SIZE=$(wc -c < build/device/FroyoGBA.jar | tr -d ' ')
printf 'MIDlet-Jar-URL: FroyoGBA.jar\nMIDlet-Jar-Size: %s\n' "$SIZE" >> build/device/FroyoGBA.jad
echo "Device-targeted JAR created at build/device/FroyoGBA.jar"
