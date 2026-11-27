#!/bin/sh
# Build a self-contained macOS ARM64 .app for W3AndroidEngine.
# Requires: JAVA_HOME pointing at an arm64 JDK 17 (Corretto 17 works).
# Usage: scripts/package-macos.sh [output-dir]
# The app bundles a jlink'd runtime, the engine fat jar and the default assets.
# No game data is bundled: the launcher asks for the player's own W3 folder.
set -eu

HERE=$(cd "$(dirname "$0")" && pwd)
ROOT=$(cd "$HERE/.." && pwd)
JH=${JAVA_HOME:-}
if [ -z "$JH" ]; then
  echo "JAVA_HOME must point to an arm64 JDK 17" >&2
  exit 1
fi
OUT=${1:-"$ROOT/dist"}
NAME="W3AndroidEngine.app"
APP="$OUT/$NAME"
JAR="$ROOT/desktop/build/libs/desktop-1.0.jar"
ASSETS="$ROOT/core/assets"

echo "==> Preparing $APP"
if [ -e "$APP" ]; then
  mv "$APP" "$OUT/W3AndroidEngine.app.old.$(date +%s)"
fi
mkdir -p "$APP/Contents/MacOS" "$APP/Contents/Resources/engine"

echo "==> jlink runtime (arm64, java.se + jdk.unsupported)"
"$JH/bin/jlink" \
  --add-modules java.se,jdk.unsupported,jdk.crypto.ec,jdk.unsupported.desktop,java.prefs \
  --strip-debug --no-man-pages --no-header-files --compress=2 \
  --output "$APP/Contents/Resources/runtime"

echo "==> Copying the engine jar"
cp "$JAR" "$APP/Contents/Resources/engine/warsmash.jar"

echo "==> Copying default assets (no personal data)"
# The engine's own UI definitions (SmashFrameDef.toc etc.) live in the source
# tree's top-level resources/, reached in development as ../../resources from
# core/assets. Copy that folder into the app data directory and point the
# default ini at it with a plain relative name, so a packaged launch finds it.
mkdir -p "$APP/Contents/Resources/engine/engine-resources"
cp -R "$ROOT/resources/." "$APP/Contents/Resources/engine/engine-resources/"
sed 's|Path01="\.\.\\..\\resources"|Path01="engine-resources"|; s/^Path02="\."$/Path02="."/' \
  "$ASSETS/warsmash.ini" > "$APP/Contents/Resources/engine/warsmash.ini"
# A clean user ini with no data sources yet: the launcher asks for the player's
# own game folder on first run and fills DataSources in. Classic TFT settings
# (MaxPlayers=16, GameVersion=1) are kept so a chosen MPQ folder just works.
cat > "$APP/Contents/Resources/engine/warsmash.user.ini" <<'INI'
[DataSources]
// No game data yet. On first run the launcher shows the "choose a game folder"
// page; picking a Classic MPQ folder replaces this section with MPQ sources.
Count=1
Type00=CASC
Path00="NOT_CONFIGURED"

[Emulator]
// Classic TFT has 12 team colours; 28 is for the 24-player patches.
MaxPlayers=16
GameVersion=1
CatchCursor=1
FixFlatFilesTilesetLoading=0
EnableMusic=1
LoadUnitsFromWorldEditData=0
CrashOnIncompatible132Features=0
InputHotkeyMode=1
AbilityCompatibility=Aloc,ANpa
INI
cp -R "$ASSETS/resources" "$APP/Contents/Resources/engine/resources"
for dir in abilityBehaviors abilityBehaviors_compatibility LanMaps; do
  [ -d "$ASSETS/$dir" ] && cp -R "$ASSETS/$dir" "$APP/Contents/Resources/engine/$dir"
done
[ -f "$ASSETS/ui-textures.lst" ] && cp "$ASSETS/ui-textures.lst" "$APP/Contents/Resources/engine/ui-textures.lst"
# The conventional folder the launcher auto-detects: the player drops their own
# Classic MPQs here. Include a note so an empty install explains itself.
mkdir -p "$APP/Contents/Resources/engine/Warcraft III"
cat > "$APP/Contents/Resources/engine/Warcraft III/把魔兽争霸MPQ放这里.txt" <<'NOTE'
把你的《魔兽争霸3：冰封王座》经典版（1.27 等）的 MPQ 文件复制到这个文件夹，
然后启动 W3 Engine，程序会自动识别，无需任何设置。需要的文件：

  War3.mpq
  War3x.mpq
  War3xlocal.mpq
  War3Patch.mpq

注意：本程序不包含游戏数据，请只使用你自己合法拥有的游戏文件。
NOTE
# Strip the player's own configuration and runtime data from the jar: only the
# player's future choices belong in the writable data folder.
if command -v zip >/dev/null 2>&1; then
  (cd "$APP/Contents/Resources/engine" && zip -dq warsmash.jar \
    'warsmash.user.ini' 'Logs/*' 'Save/*' 'Replay/*' 'texture-cache/*' 2>/dev/null || true)
fi

cat > "$APP/Contents/MacOS/launch" <<'LAUNCH'
#!/bin/sh
set -eu
APP_ROOT=$(cd "$(dirname "$0")/../.." && pwd)
RES="$APP_ROOT/Contents/Resources"
DATA="$HOME/Library/Application Support/W3AndroidEngine"
mkdir -p "$DATA"
# Copy the engine's default assets on first run. Later runs keep the player's
# own warsmash.user.ini, saves and logs in this writable folder.
if [ ! -f "$DATA/warsmash.ini" ]; then
  cp -R "$RES/engine/." "$DATA/"
fi
cd "$DATA"
# Do not force -ini: the launcher prefers warsmash.user.ini, which it writes when
# the player picks a game folder. Forcing warsmash.ini would ignore that choice.
exec "$RES/runtime/bin/java" -Xmx2g \
  -Djava.library.path="$DATA/natives" \
  -jar "$RES/engine/warsmash.jar" -window "$@"
LAUNCH
chmod +x "$APP/Contents/MacOS/launch"

cat > "$APP/Contents/Info.plist" <<'PLIST'
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
<plist version="1.0">
<dict>
  <key>CFBundleName</key><string>W3AndroidEngine Apple Silicon</string>
  <key>CFBundleDisplayName</key><string>W3 Engine</string>
  <key>CFBundleIdentifier</key><string>com.w3androidengine.applesilicon</string>
  <key>CFBundleVersion</key><string>1.0</string>
  <key>CFBundlePackageType</key><string>APPL</string>
  <key>CFBundleExecutable</key><string>launch</string>
  <key>LSMinimumSystemVersion</key><string>11.0</string>
  <key>NSHighResolutionCapable</key><true/>
</dict>
</plist>
PLIST

echo "==> Done: $APP"
du -sh "$APP"
