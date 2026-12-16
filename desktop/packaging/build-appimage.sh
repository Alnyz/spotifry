#!/usr/bin/env bash
# Builds desktop/build/appimage/Spotifry-<version>-x86_64.AppImage from the app folder Gradle makes.
# Needs a JDK with jpackage (21 or newer), curl, strip (binutils) and zip. The listener also needs mpv installed.
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
root="$here/../.."
cd "$root"

version="$(sed -n 's/.*packageVersion = "\(.*\)".*/\1/p' desktop/build.gradle.kts)"
./gradlew :desktop:createReleaseDistributable

app="desktop/build/compose/binaries/main-release/app/spotifry"
out="desktop/build/appimage"
dir="$out/AppDir"
rm -rf "$dir"; mkdir -p "$dir/usr"
cp -r "$app"/. "$dir/usr/"
# smaller download: no debug symbols in the native libraries (Java's, Skia's), and only SQLite's Linux x64 part, not its
# Windows, Mac and ARM ones
find "$dir" -name '*.so' -exec strip --strip-unneeded {} +
for j in "$dir"/usr/lib/app/sqlite-bundled-jvm-*.jar; do zip -qd "$j" 'natives/linux_arm64/*' 'natives/windows_x64/*' 'natives/osx_*'; done

# a startup cache (Java's AOT cache): a short run records what the app loads, then it is stored ready to use, which halves
# the time to the first window. It must be made last, from these exact files: a file changed afterwards turns it off. It
# needs a screen; without one the AppImage is built without it and starts as before.
train() {
  local data; data="$(mktemp -d)"; mkdir -p "$data/spotifry"
  # a copy of this computer's library without the bot's token or the songs, so the run opens Home as a user would
  local lib="${XDG_DATA_HOME:-$HOME/.local/share}/spotifry"
  [ -d "$lib" ] && find "$lib" -maxdepth 1 -type f ! -name discord-bot.token ! -name '*.lck' -exec cp {} "$data/spotifry/" \;
  XDG_DATA_HOME="$data" SPOTIFRY_MPV_ARGS="--ao=null" JAVA_TOOL_OPTIONS="-XX:AOTMode=record -XX:AOTConfiguration=$out/app.aotconf" \
    "$dir/usr/bin/spotifry" > "$out/train.log" 2>&1 &
  local pid=$!
  sleep 20; kill "$pid"; wait "$pid" || true
  JAVA_TOOL_OPTIONS="-XX:AOTMode=create -XX:AOTConfiguration=$out/app.aotconf -XX:AOTCache=$dir/usr/lib/spotifry.aot" \
    "$dir/usr/bin/spotifry" >> "$out/train.log" 2>&1
  rm -rf "$data" "$out/app.aotconf"
  [ -s "$dir/usr/lib/spotifry.aot" ] && echo 'java-options=-XX:AOTCache=$APPDIR/../spotifry.aot' >> "$dir/usr/lib/app/spotifry.cfg"
}
train || echo "No startup cache (see $out/train.log)"

cat > "$dir/AppRun" <<'RUN'
#!/bin/sh
here="$(dirname "$(readlink -f "$0")")"
exec "$here/usr/bin/spotifry" "$@"
RUN
chmod +x "$dir/AppRun"

cat > "$dir/spotifry.desktop" <<'DESKTOP'
[Desktop Entry]
Type=Application
Name=Spotifry
Comment=Music from YouTube, with no ads and no skip limit
Exec=spotifry
Icon=spotifry
Categories=AudioVideo;Audio;Player;
Terminal=false
# the window's class, so a dock or taskbar can match the open window to this entry and its icon
StartupWMClass=com-spotifry-desktop-MainKt
DESKTOP
cp "$here/spotifry.png" "$dir/spotifry.png"
cp "$here/spotifry.png" "$dir/.DirIcon"

# fixed releases of the tool and of the runtime it puts in front of the app, checked before use
tool="$out/appimagetool-1.9.1-x86_64.AppImage"
runtime="$out/runtime-20251108-x86_64"
[ -f "$tool" ] || curl -L --fail -o "$tool" "https://github.com/AppImage/appimagetool/releases/download/1.9.1/appimagetool-x86_64.AppImage"
[ -f "$runtime" ] || curl -L --fail -o "$runtime" "https://github.com/AppImage/type2-runtime/releases/download/20251108/runtime-x86_64"
sha256sum -c - > /dev/null <<SUMS || { echo "appimagetool or its runtime is not the expected file"; rm -f "$tool" "$runtime"; exit 1; }
ed4ce84f0d9caff66f50bcca6ff6f35aae54ce8135408b3fa33abfc3cb384eb0  $tool
2fca8b443c92510f1483a883f60061ad09b46b978b2631c807cd873a47ec260d  $runtime
SUMS
chmod +x "$tool"
# --appimage-extract-and-run: works without FUSE
# zstd at its strongest with 1 MB blocks packs about 4 MB tighter than the default
ARCH=x86_64 "$tool" --appimage-extract-and-run --runtime-file "$runtime" --mksquashfs-opt -b --mksquashfs-opt 1M --mksquashfs-opt -Xcompression-level --mksquashfs-opt 19 "$dir" "$out/Spotifry-$version-x86_64.AppImage"
echo "Built $out/Spotifry-$version-x86_64.AppImage"
