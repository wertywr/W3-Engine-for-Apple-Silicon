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
# The default ini targets the later 24-player patches (MaxPlayers=28). This app only reads Classic 1.27 MPQs,
# whose archives have no TeamColor16.blp: falling back to 28 crashes the game while a map loads.
sed 's|Path01="\.\.\\..\\resources"|Path01="engine-resources"|; s/^Path02="\."$/Path02="."/; s/^MaxPlayers=28$/MaxPlayers=16/' \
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
把你的《魔兽争霸3：冰封王座》经典版（1.27 等）的 4 个 MPQ 文件复制到这个文件夹，
然后重新启动 W3 Engine，程序会自动识别，全屏直接进入中文主菜单，无需任何设置。

需要的文件（文件名大小写不限）：
  WAR3.MPQ          （有的版本写作 War3.mpq）
  War3x.mpq
  War3xlocal.mpq
  War3Patch.mpq

只放这 4 个即可。不要把 Patch127.mpq、patch.mpq、zhCN.mpq 或 Movies
文件夹里的动画 MPQ 一起拷进来，它们会覆盖字体和路径导致报错。
请复制文件本身（合计约 1GB），不要用替身/软链接。
程序只读取本文件夹，不会到下载目录或其他位置去找游戏文件。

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
# No -window either: the launcher starts fullscreen and goes straight to the
# main menu once game data is found.
exec "$RES/runtime/bin/java" -Xmx2g \
  -Djava.library.path="$DATA/natives" \
  -jar "$RES/engine/warsmash.jar" "$@"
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
  <key>CFBundleVersion</key><string>0.0.1</string>
  <key>CFBundleShortVersionString</key><string>0.0.1</string>
  <key>CFBundlePackageType</key><string>APPL</string>
  <key>CFBundleExecutable</key><string>launch</string>
  <key>LSMinimumSystemVersion</key><string>11.0</string>
  <key>NSHighResolutionCapable</key><true/>
</dict>
</plist>
PLIST

echo "==> Done: $APP"
du -sh "$APP"

echo "==> Building DMG"
STAGE="$OUT/.dmg-stage"
DMG="$OUT/W3AndroidEngine.dmg"
mkdir -p "$STAGE"
# Bulk deletes are off limits; park the previous staged copy aside like the app above.
if [ -e "$STAGE/$NAME" ]; then
  mv "$STAGE/$NAME" "$OUT/W3AndroidEngine.app.old.$(date +%s)"
fi
cp -R "$APP" "$STAGE/$NAME"
cat > "$STAGE/安装说明.txt" <<'NOTE'
W3 Engine for Apple Silicon —— Mac 原生魔兽争霸 III 启动器
========================================================

重要说明
--------
本程序只是一个“启动器/引擎”，它本身不包含任何《魔兽争霸 III》的游戏资源
（地图、模型、音效、MPQ 文件等都不在安装包里）。你必须使用你自己合法
拥有的游戏文件。本项目基于开源项目 nikoltu/W3AndroidEngine 二次开发，
遵循 GNU AGPL-3.0 许可证开源。

安装与使用
----------
1. 把左边的 W3AndroidEngine.app 拖到“应用程序”（或其他位置）。
2. 首次打开若提示“无法验证开发者”，请右键点击 app → 打开（本程序未签名）。
3. 打开一次：程序全屏启动；此时还没有游戏数据，会停在数据页面。
   同时会自动创建数据目录：
       ~/Library/Application Support/W3AndroidEngine/
   里面的 “Warcraft III” 文件夹就是放游戏文件的地方（另有说明文件）。
4. 退出程序，把你自己的经典版（1.27 等）4 个 MPQ 文件复制到那个
   “Warcraft III” 文件夹里。请复制文件本身，不要用替身/软链接：

       WAR3.MPQ          （有的版本写作 War3.mpq，大小写不限）
       War3x.mpq
       War3xlocal.mpq
       War3Patch.mpq

   只放这 4 个即可。不要一起拷入 Patch127.mpq、patch.mpq、zhCN.mpq
   或 Movies 文件夹里的动画 MPQ，它们会覆盖字体和路径导致报错。
5. 重新打开 W3AndroidEngine.app：程序自动识别这 4 个 MPQ，
   全屏直接进入简体中文主菜单，无需任何设置或按钮。

程序只会读取上面这个 “Warcraft III” 文件夹里的 MPQ，不会去扫描下载目录、
“应用程序”或其他任何位置找游戏文件。没有放入文件时会停在数据页面
（也可以在那里由你自己手动指定另一个文件夹）。
界面默认为简体中文，可在“选项”里切换语言。

系统要求：Apple Silicon（M1/M2/M3…）Mac，macOS 11 或更高。无需安装 Java。
NOTE
rm -f "$DMG"
hdiutil create -volname "W3 Engine" -srcfolder "$STAGE" -ov -format UDZO "$DMG" >/dev/null
echo "==> Done: $DMG"
du -sh "$DMG"
