#!/bin/bash
# Builds one zip per animation with its iOS and Android code, for sharing with the team.
# Run it again after changing an animation: the app shares the zips in NusukMotion/Packages.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
IOS="$ROOT/NusukMotion"
AND="$ROOT/android/app/src/main"
OUT="$IOS/Packages"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT
mkdir -p "$OUT"

package() {  # name, swift file, kotlin file, asset name pattern, drawable name pattern
  local name="$1" dir="$WORK/$1-animation"
  mkdir -p "$dir/ios" "$dir/android"
  if [ -n "$4" ]; then mkdir -p "$dir/ios/Assets.xcassets" "$dir/android/drawable"; fi
  cp "$IOS/$2" "$IOS/NusukTokens.swift" "$dir/ios/"
  if [ -n "$4" ]; then cp -R "$IOS"/Assets.xcassets/$4.imageset "$dir/ios/Assets.xcassets/"; fi
  cp "$AND/java/sa/nusuk/motion/$3" "$AND/java/sa/nusuk/designlanguage/NusukTokens.kt" "$dir/android/"
  if [ -n "$5" ]; then cp "$AND"/res/drawable/$5.xml "$dir/android/drawable/"; fi
  cat > "$dir/README.md" <<TXT
# $name animation

ios/      SwiftUI view and the Nusuk DL tokens it reads. Image assets, if any, are in Assets.xcassets: add them to your asset catalog.
android/  Jetpack Compose composable and the Nusuk DL tokens. Drawables, if any, are in drawable: put them in res/drawable.

The Kotlin files use the package sa.nusuk.motion and its R class: change both to your module's.
TXT
  # A GIF preview, when one has been exported to Exports/.
  local lower; lower="$(echo "$name" | tr '[:upper:]' '[:lower:]')"
  if ls "$ROOT/Exports/$lower"*.gif >/dev/null 2>&1; then
    mkdir -p "$dir/preview"; cp "$ROOT/Exports/$lower"*.gif "$dir/preview/"
    printf '\npreview/  The animation as a GIF, to see it without building.\n' >> "$dir/README.md"
  fi
  rm -f "$OUT/$name-animation.zip"
  (cd "$WORK" && zip -qr "$OUT/$name-animation.zip" "$name-animation" -x '*.DS_Store')
}

package Kaaba     KaabaTawafView.swift    KaabaTawaf.kt    'TawafNames*' 'tawaf_names_*'
cp -R "$IOS/Assets.xcassets/Kaaba.imageset" "$WORK/Kaaba-animation/ios/Assets.xcassets/"
(cd "$WORK" && zip -qr "$OUT/Kaaba-animation.zip" Kaaba-animation/ios/Assets.xcassets/Kaaba.imageset)
# The signature is drawn in code: it has no image assets.
package Signature SignatureDrawView.swift SignatureDraw.kt '' ''
# The bookmark hint's layers are PNGs: they go in res/drawable-nodpi on Android.
package Bookmark  BookmarkHintView.swift  BookmarkHint.kt  'Bookmark*' ''
mkdir -p "$WORK/Bookmark-animation/android/drawable-nodpi"
cp "$AND"/res/drawable-nodpi/bookmark_*.png "$WORK/Bookmark-animation/android/drawable-nodpi/"
rmdir "$WORK/Bookmark-animation/android/drawable"
cat >> "$WORK/Bookmark-animation/README.md" <<TXT

Bookmark: the four layers are PNG exports of the Figma screens (light theme, Arabic), at 2x.
It rests on the bookmarked verse at the end for 5 seconds, then repeats. A tap pauses and resumes it.
On Android put android/drawable-nodpi/*.png in res/drawable-nodpi.
If the screens change in Figma, export them again; nothing in the code needs to change
unless the verse, the chip or the close button moved (see the Spec at the bottom of each file).
TXT
(cd "$WORK" && rm -f "$OUT/Bookmark-animation.zip" && zip -qr "$OUT/Bookmark-animation.zip" Bookmark-animation -x '*.DS_Store')
# The Quran settings animation has one PNG with all its artwork.
package Quran-settings QuranSettingsView.swift QuranSettings.kt 'QuranSettings*' ''
mkdir -p "$WORK/Quran-settings-animation/android/drawable-nodpi"
cp "$AND"/res/drawable-nodpi/quran_settings_art.png "$WORK/Quran-settings-animation/android/drawable-nodpi/"
rmdir "$WORK/Quran-settings-animation/android/drawable"
cat >> "$WORK/Quran-settings-animation/README.md" <<TXT

Quran settings: the picture is 354 x 406. In the "Check out new features" sheet it replaces the 354 x 320 space, and the
Bilal and text above it: take those two out of the sheet, or they show twice.
It rests on Bilal and the text at the end for 4 seconds, then repeats. A tap pauses and resumes it.
On a dark sheet the page and its cards stay light, and the words take the sheet's text colour. iOS reads the colour
scheme around the view. Android follows the system: pass dark = true or false if your app has its own switch.
All the artwork is one PNG, cut from the Figma vectors (light theme, Arabic). The rectangles at the bottom
of each code file say where each piece is, so the PNG and the code go together.
On Android put android/drawable-nodpi/*.png in res/drawable-nodpi.
The Quran words are whole pieces of the Mushaf artwork: do not replace them with typed text.
TXT
(cd "$WORK" && rm -f "$OUT/Quran-settings-animation.zip" && zip -qr "$OUT/Quran-settings-animation.zip" Quran-settings-animation -x '*.DS_Store')
ls -l "$OUT"
